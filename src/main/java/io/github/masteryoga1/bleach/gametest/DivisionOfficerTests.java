package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.DivisionOfficer.Person;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.item.ShihakushoItem;
import io.github.masteryoga1.bleach.network.OpenDialoguePayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BankaiRecord;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the divisions' officers: the division a summon gives one, what cannot touch him, how he greets each soul, whom he
 * takes into his division and lets go, that he offers nothing else, and what he says of his division; and for the
 * Captain-Commander, one of them with a name.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DivisionOfficerTests {
    private static final Vec3 SPOT = new Vec3(1.5, 1.0, 1.5);

    private DivisionOfficerTests() {
    }

    /** The lang key of these of an officer's words, or of the Captain-Commander's, which must be there. */
    private static String words(GameTestHelper helper, DivisionOfficer officer, String last) {
        String key = "screen.bleach.dialogue." + (officer.person() == Person.NOBODY ? "officer." : "commander.") + last;
        helper.assertTrue(Language.getInstance().has(key), key + " has no words");
        return key;
    }

    /**
     * Every division's number in a summon's data gives its own officer, by name too. No number, or one that is no
     * division's, 262 among them though its lowest byte is 6, gives the First's. The number of one with a name gives him, by
     * that name and in his own division whatever the data says of one, and no other number does. None can be hurt, though
     * the data does not say so, and each has his division and who he is in the data he gives back.
     */
    @GameTest(template = "empty")
    public static void aSummonNamesHisDivision(GameTestHelper helper) {
        for (Division division : Division.values()) {
            assertSummons(helper, "{Division:" + division.number() + "}", division, Person.NOBODY);
        }
        for (String data : List.of("{}", "{Division:0}", "{Division:14}", "{Division:-1}", "{Division:262}",
                "{Division:\"sixth\"}")) {
            assertSummons(helper, data, Division.FIRST, Person.NOBODY);
        }
        assertSummons(helper, "{Person:1}", Division.FIRST, Person.YAMAMOTO);
        assertSummons(helper, "{Person:1,Division:6}", Division.FIRST, Person.YAMAMOTO);
        assertSummons(helper, "{Person:2}", Division.EIGHTH, Person.KYORAKU);
        assertSummons(helper, "{Person:3,Division:6}", Division.THIRTEENTH, Person.UKITAKE);
        for (int number : new int[] {0, 4, -1, 257}) {
            assertSummons(helper, "{Division:6,Person:" + number + "}", Division.SIXTH, Person.NOBODY);
        }
        helper.succeed();
    }

    /** Asserts that {@code /summon} with this data brings one officer, this one, and takes him away again. */
    private static void assertSummons(GameTestHelper helper, String data, Division division, Person person) {
        Vec3 at = helper.absoluteVec(SPOT);
        // From a source that stands there, as a number of the field's may be past ten million, and so written with an E.
        List<Component> said = GateTests.run(helper.getLevel().getServer().createCommandSourceStack().withPosition(at),
                "summon bleach:division_officer ~ ~ ~ " + data);
        List<DivisionOfficer> come = helper.getLevel().getEntitiesOfClass(DivisionOfficer.class,
                new AABB(at, at).inflate(0.5));
        try {
            helper.assertTrue(come.size() == 1, data + " brought " + come.size() + " officers, and said "
                    + said.stream().map(Component::getString).toList());
            DivisionOfficer officer = come.get(0);
            String name = officer.getName().getString(), title = switch (person) {
                case NOBODY -> "Officer of the " + division.displayName().getString();
                case YAMAMOTO -> "Captain-Commander Yamamoto";
                case KYORAKU -> "Shunsui Kyōraku";
                case UKITAKE -> "Jūshirō Ukitake";
            };
            CompoundTag saved = officer.saveWithoutId(new CompoundTag());
            helper.assertTrue(officer.division() == division && officer.person() == person && name.equals(title)
                            && officer.isInvulnerable() && saved.getInt("Division") == division.number()
                            && saved.getInt("Person") == person.ordinal(),
                    data + " brought " + name + ", invulnerable: " + officer.isInvulnerable() + ", for the " + division);
        } finally {
            QuincyArtsTests.discardAll(come);
        }
    }

    /**
     * He is a spirit in the Shihakushō. No blow, a creative player's too, fall, blast, fire or magic harms him; nothing
     * moves, leads, binds or hunts him, and a soul's art passes him by. Set down turned, his body and head face that way
     * too. He can strike, is never saved though he counts as one to save, and the void and {@code /kill} take him.
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void nothingHarmsMovesOrHuntsHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityType<DivisionOfficer> type = ModEntities.DIVISION_OFFICER.get();
        ChunkPos chunk = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        ShakonmakuTests.Cleanup held = ShakonmakuTests.hold(helper, level, chunk.x, chunk.z);
        DivisionOfficer officer = helper.spawn(type, SPOT);
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(1.8, 1.0, 1.5));
        held.atEnd(() -> TravelTests.discard(officer, husk));
        ServerPlayer creative = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(2.5, 1.0, 1.5));
        helper.assertTrue(type.is(SoulLogic.SPIRITS) && ShihakushoItem.isFullSet(officer),
                "the unaware could see the officer, or he is not in the Shihakushō");
        DamageSources sources = level.damageSources();
        for (DamageSource source : List.of(sources.mobAttack(husk), sources.playerAttack(creative), sources.generic(),
                sources.fall(), sources.explosion(null, null), sources.lava(), sources.magic(), sources.wither())) {
            helper.assertFalse(officer.hurt(source, 1000.0F), "the officer was hurt by " + source.getMsgId());
        }
        Vec3 at = officer.position();
        officer.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
        helper.assertTrue(officer.yBodyRot == 90.0F && officer.getYHeadRot() == 90.0F, "set down facing 90, his body faces "
                + officer.yBodyRot + " and his head " + officer.getYHeadRot());
        officer.knockback(5.0, 1.0, 0.0);
        husk.push(officer);
        officer.setDeltaMovement(1.0, 0.5, 0.0);
        helper.assertTrue(!officer.isPushable() && !officer.isPushedByFluid()
                        && officer.getPistonPushReaction() == PushReaction.IGNORE && !officer.canUsePortal(false)
                        && !officer.canChangeDimensions(level, level) && !officer.canBeLeashed()
                        && !officer.startRiding(husk, true) && !officer.removeWhenFarAway(1.0E6)
                        && officer.requiresCustomPersistence(),
                "the officer can be pushed, led, carried off or despawned");
        helper.assertTrue(!officer.canBeSeenAsEnemy() && !HollowLogic.isPrey(officer) && !ArrancarNpcLogic.isPrey(officer)
                && DevourLogic.preyOf(officer) == null && !TargetingConditions.forCombat().test(husk, officer),
                "the officer can be hunted");
        helper.assertTrue(!SpiritProjectiles.mayStrike(creative, officer) && !KidoLogic.mayBind(creative, officer),
                "a soul's art may strike the officer, or a Bakudō bind him");
        helper.assertTrue(officer.shouldBeSaved() && !officer.save(new CompoundTag()),
                "the officer would be saved, or left behind when his chunk unloads");
        helper.assertTrue(officer.doHurtTarget(husk) && husk.getHealth() < husk.getMaxHealth(), "his blow did nothing");
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            helper.assertTrue(officer.isAlive() && officer.getHealth() == officer.getMaxHealth()
                    && officer.position().distanceToSqr(at) < 1.0E-6, "the officer was harmed or moved, to "
                    + officer.position());
            helper.assertTrue(officer.hurt(sources.fellOutOfWorld(), 4.0F), "the void does not reach the officer");
            officer.kill();
            helper.assertFalse(officer.isAlive(), "/kill did not kill the officer");
        }).thenSucceed();
    }

    /**
     * One who comes to an officer: how he greets it, the view it is shown, and its place once it has asked him for everything
     * there is, as its division's number times 100 and its seat.
     */
    private record Visitor(SoulData soul, String greeting, DialogueView view, int place) {
    }

    /**
     * He greets each soul by what it is, a member by its division, his Third Seat by it, and with the ranks off as any other
     * Shinigami, whom he then offers nothing. Only a Shinigami whose power and body are its own may join or move, a Visored
     * too, and only his own member may leave, which one asking does not do. Nothing else they ask for is done: a Plus gets no
     * Konsō, a Rukongai soul no place at the Academy, a student no lesson, a Shinigami no Asauchi, a Hollow no cleansing.
     */
    @GameTest(template = "empty")
    public static void heTakesInOnlyWhoMayServe(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        long now = helper.getLevel().getGameTime();
        SoulData own = member(Division.SIXTH), lender = member(Division.SIXTH);
        ShinigamiLogic.lend(lender, now);
        DialogueView nothing = DialogueView.OFFICER;
        List<Visitor> visitors = List.of(
                new Visitor(ShinigamiTests.soul(SoulState.HUMAN,
                        (float) (double) BleachConfig.get(BleachConfig.AWARENESS_THRESHOLD)), "living", nothing, 0),
                new Visitor(QuincyTests.quincy(Bloodline.ECHT, 1, 40.0F), "quincy", nothing, 0),
                new Visitor(ShinigamiTests.substitute(60.0F), "substitute", nothing, 0),
                new Visitor(ShinigamiTests.soul(SoulState.PLUS, 40.0F), "plus", nothing, 0),
                new Visitor(ShinigamiTests.soul(SoulState.RUKONGAI, 40.0F), "soul", nothing, 0),
                new Visitor(ShinigamiTests.student(40.0F), "student", nothing, 0),
                new Visitor(ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F), "shinigami", DialogueView.OFFICER_JOIN, 600),
                new Visitor(visored(helper, ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F)), "shinigami",
                        DialogueView.OFFICER_JOIN, 600),
                new Visitor(seized(helper, now), "shinigami", nothing, 0),
                new Visitor(own, "own", DialogueView.OFFICER_OWN, 609),
                new Visitor(member(Division.SIXTH, 3), "third", DialogueView.OFFICER_OWN, 603),
                new Visitor(member(Division.SECOND, 3), "other", DialogueView.OFFICER_OTHER, 603),
                new Visitor(lender, "own", nothing, 609),
                new Visitor(member(Division.SECOND), "other", DialogueView.OFFICER_OTHER, 609),
                new Visitor(ShinigamiTests.soul(SoulState.HOLLOW, 40.0F), "hollow", nothing, 0),
                new Visitor(ShinigamiTests.soul(SoulState.ARRANCAR, 40.0F), "hollow", nothing, 0));
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                officer.greeting(own).equals("shinigami") && officer.viewFor(own, now) == nothing,
                "with the ranks off a member is greeted by its rank, or may leave"));
        assertGreets(helper, officer, visitors);
        helper.succeed();
    }

    /**
     * Asserts that he greets each of these so, in words that are there, and does nothing it asks him for but take it into his
     * division, where its view offers that; then takes him away.
     */
    private static void assertGreets(GameTestHelper helper, DivisionOfficer officer, List<Visitor> visitors) {
        long now = helper.getLevel().getGameTime();
        try {
            visitors.forEach(each -> {
                SoulData soul = each.soul();
                String who = "a " + soul.state() + " he should greet as " + each.greeting();
                Player visitor = helper.makeMockPlayer(GameType.SURVIVAL);
                visitor.setPos(officer.position().add(1.0, 0.0, 0.0));
                visitor.setData(SoulAttachments.SOUL, soul);
                DialogueView view = officer.viewFor(visitor, soul, now);
                String key = officer.speechKey(view, soul);
                helper.assertTrue(key.equals(words(helper, officer, each.greeting())) && view == each.view(),
                        who + " is told " + key + " in " + view);
                Tag before = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow();
                ShinigamiProgress.Gotei record = Gotei.record(soul);
                for (NpcAction action : NpcAction.values()) {
                    officer.perform(visitor, action);
                }
                assertPlace(helper, soul, each.place());
                if (NpcAction.JOIN_DIVISION.allowedIn(view)) {
                    // The rest of it must be as it was. Only a new member is handed anything, its Denreishinki.
                    Gotei.setRecord(soul, record);
                }
                helper.assertTrue(SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow().equals(before)
                        && visitor.getInventory().isEmpty() != (view == DialogueView.OFFICER_JOIN),
                        "he did something for " + who);
            });
        } finally {
            officer.discard();
        }
    }

    /**
     * The Captain-Commander, in the haori of the First's captain, which his officer has not, greets each soul in words of his
     * own: by what it is, or a Shinigami first by what sets it apart, that it is a captain, a Visored, or a Third Seat or a
     * lieutenant with no Bankai, and else by its division. He offers a member his test and nobody anything else, and does
     * nothing these ask for. He tells one whom the test is for what it takes, and nobody more. A bout is asked of the officer
     * near him though he is nearer.
     */
    @GameTest(template = "empty")
    public static void theCommanderHasAWordForEach(GameTestHelper helper) {
        DivisionOfficer commander = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        commander.setPerson(Person.YAMAMOTO);
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), new Vec3(1.5, 1.0, 2.8));
        SoulData captain = member(Division.SIXTH, 1), third = member(Division.SECOND, 3);
        third.setZanpakuto(third.zanpakuto().withBankai(BankaiRecord.NONE.reached(1L, Component.literal("its name"))));
        try {
            helper.assertTrue(new DivisionPosts.Post(Division.FIRST, 1).equals(
                    GoteiLook.token(commander.goteiLook(), commander)) && officer.goteiLook() == 0,
                    "he shows the token " + commander.goteiLook() + ", and his officer " + officer.goteiLook());
            ServerPlayer visitor = visitor(helper, member(Division.FIRST));
            assertTells(helper, commander, visitor);
            Gotei.setRecord(SoulLogic.get(visitor), Gotei.record(captain).at(Division.SECOND, 3));
            assertTells(helper, commander, visitor, "test");
            helper.assertTrue(Bout.officerNear(visitor) == officer, "a bout is asked of " + Bout.officerNear(visitor));
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                    commander.greeting(captain).equals("shinigami"), "with the ranks off he greets a captain as one"));
        } finally {
            officer.discard();
        }
        DialogueView view = DialogueView.COMMANDER, test = DialogueView.COMMANDER_TEST;
        assertGreets(helper, commander, List.of(
                new Visitor(ShinigamiTests.soul(SoulState.HUMAN,
                        (float) (double) BleachConfig.get(BleachConfig.AWARENESS_THRESHOLD)), "living", view, 0),
                new Visitor(QuincyTests.quincy(Bloodline.ECHT, 1, 40.0F), "quincy", view, 0),
                new Visitor(ShinigamiTests.substitute(60.0F), "substitute", view, 0),
                new Visitor(ShinigamiTests.soul(SoulState.PLUS, 40.0F), "plus", view, 0),
                new Visitor(ShinigamiTests.soul(SoulState.RUKONGAI, 40.0F), "soul", view, 0),
                new Visitor(ShinigamiTests.student(40.0F), "student", view, 0),
                new Visitor(ShinigamiTests.soul(SoulState.HOLLOW, 40.0F), "hollow", view, 0),
                new Visitor(ShinigamiTests.soul(SoulState.ARRANCAR, 40.0F), "hollow", view, 0),
                new Visitor(ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F), "shinigami", view, 0),
                new Visitor(member(Division.FIRST), "own", test, 109),
                new Visitor(member(Division.SECOND, 4), "other", test, 204),
                new Visitor(member(Division.FIRST, 3), "senior", test, 103),
                new Visitor(member(Division.SECOND, 2), "senior", test, 202),
                new Visitor(third, "other", test, 203),
                new Visitor(visored(helper, member(Division.SECOND, 3)), "visored", test, 203),
                new Visitor(visored(helper, member(Division.SIXTH, 1)), "captain", test, 601),
                new Visitor(captain, "captain", test, 601)));
        helper.succeed();
    }

    /** A Shinigami in the Ninth Seat of this division. */
    private static SoulData member(Division division) {
        return member(division, 9);
    }

    private static SoulData member(Division division, int seat) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(division, seat));
        return soul;
    }

    /** This Shinigami, made a Visored. */
    private static SoulData visored(GameTestHelper helper, SoulData soul) {
        long now = helper.getLevel().getGameTime();
        VisoredLogic.setRecord(soul, VisoredLogic.record(soul).withRootedAt(now - 1L).withSubduedAt(now));
        helper.assertTrue(VisoredLogic.isVisored(soul), "there is no Visored");
        return soul;
    }

    /** A Shinigami in no division whose Hollow has its body. */
    private static SoulData seized(GameTestHelper helper, long now) {
        Player host = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        SoulData soul = SoulLogic.get(host);
        VisoredLogic.setRecord(soul, VisoredLogic.record(soul).withRootedAt(now - 1L));
        helper.assertTrue(VisoredEvents.startTakeover(host, soul, false, now), "the Hollow did not seize its host");
        return soul;
    }

    /** Asserts a soul's place, as its division's number times 100 and its seat. */
    private static void assertPlace(GameTestHelper helper, SoulData soul, int place) {
        ShinigamiProgress.Gotei record = Gotei.record(soul);
        helper.assertTrue(record.division() * 100 + record.seat() == place,
                "a soul that should be in " + place + " has " + record);
    }

    /**
     * A member moves again on the tenth day after its last move and not on the ninth, when he says how long is left. It keeps
     * its seat, and its next wait is counted from that day.
     */
    @GameTest(template = "empty")
    public static void aMemberMovesOnceInTenDays(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        SoulData soul = member(Division.SECOND);
        ServerPlayer visitor = visitor(helper, soul);
        long day = KidoLogic.lessonDay(helper.getLevel().getGameTime(), helper.getLevel().getDayTime());
        try {
            Gotei.setRecord(soul, Gotei.record(soul).movedOn(day - 9L));
            assertWaits(helper, officer, visitor, 1);
            assertPlace(helper, soul, 209);
            Gotei.setRecord(soul, Gotei.record(soul).movedOn(day - 10L));
            officer.perform(visitor, NpcAction.JOIN_DIVISION);
            assertPlace(helper, soul, 609);
            officer.setDivision(Division.TENTH);
            assertWaits(helper, officer, visitor, 10);
            assertPlace(helper, soul, 609);
        } finally {
            officer.discard();
        }
        helper.succeed();
    }

    /** A joined player with this soul, beside the officer. */
    private static ServerPlayer visitor(GameTestHelper helper, SoulData soul) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(2.5, 1.0, 1.5));
        visitor.setData(SoulAttachments.SOUL, soul);
        return visitor;
    }

    /** Asserts that he turns away a member that asks to move, with this many days left to wait. */
    private static void assertWaits(GameTestHelper helper, DivisionOfficer officer, ServerPlayer visitor, int days) {
        String told = assertAnswers(helper, officer, visitor, NpcAction.JOIN_DIVISION, "wait");
        helper.assertTrue(told.contains(" " + days + " more "), "one with " + days + " days to wait is told " + told);
    }

    /**
     * What cannot be had back takes two askings in one talk: a member's leaving, and a lieutenant's move, which empties its
     * post. The first he answers with a question, in the same view. A second press at once is the first one's double, and one
     * in a new talk is a first again. Once it is done the soul is told so in chat.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void leavingTakesTwoAskings(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        SoulData soul = member(Division.SIXTH);
        ServerPlayer visitor = visitor(helper, soul);
        helper.startSequence().thenExecute(() -> {
            assertAnswers(helper, officer, visitor, NpcAction.LEAVE_DIVISION, "sure.leave");
            assertAnswers(helper, officer, visitor, NpcAction.LEAVE_DIVISION, "sure.leave");
        }).thenExecuteAfter(25, () -> {
            officer.interact(visitor, InteractionHand.MAIN_HAND);
            String told = assertAnswers(helper, officer, visitor, NpcAction.LEAVE_DIVISION, "sure.leave");
            helper.assertTrue(told.contains("Ninth Seat"), "one who would lose the Ninth Seat is told " + told);
            assertPlace(helper, soul, 609);
        }).thenExecuteAfter(25, () -> {
            officer.perform(visitor, NpcAction.LEAVE_DIVISION);
            assertPlace(helper, soul, 0);
            helper.assertTrue(DutyTests.said(visitor, "message.bleach.gotei.left").size() == 1,
                    "it was not told that it left");
            asLieutenant(visitor, soul, () -> {
                String told = assertAnswers(helper, officer, visitor, NpcAction.JOIN_DIVISION, "sure.move");
                helper.assertTrue(told.contains("Lieutenant of the Second Division"), "a lieutenant is told " + told);
                assertPlace(helper, soul, 202);
            });
        }).thenExecuteAfter(25, () -> asLieutenant(visitor, soul, () -> {
            officer.perform(visitor, NpcAction.JOIN_DIVISION);
            assertPlace(helper, soul, 603);
            helper.assertTrue(DivisionPosts.get(visitor.server).postOf(visitor.getUUID()) == null
                    && DutyTests.said(visitor, "message.bleach.gotei.moved").size() == 1,
                    "the lieutenant that moved has its post still, or was not told");
            officer.discard();
        })).thenSucceed();
    }

    /**
     * Asked for a bout he crosses blades with a member that may have one, and opens no dialogue for it. Any other he tells
     * in his dialogue what it lacks, and how many orders are still to do, in the view it has now: one, too, that was moved to
     * another division since he offered it. To a Third Seat he names who has the lieutenant's post, a player or canon's own.
     * The Captain-Commander does not answer that, but asked for his test says why not in the same way, and names the captain.
     * The two who watch the test answer nothing.
     */
    @GameTest(template = "empty")
    public static void heCrossesBladesOrSaysWhyNot(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        SoulData soul = member(Division.SIXTH, 4);
        ServerPlayer visitor = visitor(helper, soul);
        long day = KidoLogic.lessonDay(helper.getLevel().getGameTime(), helper.getLevel().getDayTime());
        DivisionPosts posts = DivisionPosts.get(visitor.server);
        UUID hana = UUID.randomUUID();
        try {
            Gotei.setRecord(soul, Gotei.record(soul).at(Division.SIXTH, 3));
            posts.take(new DivisionPosts.Post(Division.SIXTH, 2), hana, "Hana", BossLedger.now(visitor.server));
            String held = assertAnswers(helper, officer, visitor, NpcAction.RANK_BOUT, "bout.held");
            helper.assertTrue(held.contains("Hana's") && held.contains("Hana serves"), "of a held post he says " + held);
            KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> {
                String canon = assertAnswers(helper, officer, visitor, NpcAction.RANK_BOUT, "bout.canon");
                helper.assertTrue(canon.contains("Abarai"), "of canon's lieutenant he says " + canon);
            });
            posts.release(hana);
            Gotei.setRecord(soul, Gotei.record(soul).at(Division.SIXTH, 4));
            for (int left = 2; left > 0; left--) {
                String told = assertAnswers(helper, officer, visitor, NpcAction.RANK_BOUT, "bout.orders");
                helper.assertTrue(told.contains(" " + left + " more "), "one with " + left + " orders to do is told " + told);
                Gotei.setRecord(soul, Gotei.record(soul).withServed());
            }
            assertAnswers(helper, officer, visitor, NpcAction.RANK_BOUT, "bout.no_blade");
            visitor.setItemInHand(InteractionHand.OFF_HAND, ZanpakutoTests.asauchi());
            int before = TestPlayers.dialogues(visitor).size();
            officer.perform(visitor, NpcAction.RANK_BOUT);
            helper.assertTrue(officer.foe() == visitor && TestPlayers.dialogues(visitor).size() == before
                    && Bout.end(visitor, Bout.End.LOST) && Gotei.record(soul).boutDay() == day,
                    "he did not cross blades with a member that may ask, or not for today");
            assertAnswers(helper, officer, visitor, NpcAction.RANK_BOUT, "bout.day_spent");
            Gotei.setRecord(soul, Gotei.record(soul).at(Division.SECOND, 4));
            assertAnswers(helper, officer, visitor, NpcAction.RANK_BOUT, "bout.stranger");
            officer.setPerson(Person.YAMAMOTO);
            officer.perform(visitor, NpcAction.RANK_BOUT);
            helper.assertTrue(TestPlayers.dialogues(visitor).size() == before + 2, "the Captain-Commander answered for him");
            assertAnswers(helper, officer, visitor, NpcAction.CAPTAIN_TEST, "bout.low_seat");
            Gotei.setRecord(soul, Gotei.record(soul).at(Division.SECOND, 3));
            KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> {
                String canon = assertAnswers(helper, officer, visitor, NpcAction.CAPTAIN_TEST, "bout.canon");
                helper.assertTrue(canon.contains("Soi Fon"), "of canon's captain he says " + canon);
            });
            int shown = TestPlayers.dialogues(visitor).size();
            for (Person witness : List.of(Person.KYORAKU, Person.UKITAKE)) {
                officer.setPerson(witness);
                officer.perform(visitor, NpcAction.CAPTAIN_TEST);
                helper.assertTrue(!officer.interact(visitor, InteractionHand.MAIN_HAND).consumesAction()
                        && TestPlayers.dialogues(visitor).size() == shown, witness + " talks to a soul");
            }
        } finally {
            Bout.end(visitor, Bout.End.CALLED_OFF);
            posts.release(hana);
            officer.discard();
        }
        helper.succeed();
    }

    /**
     * Runs this with the soul lieutenant of the Second, on the server's own register, and takes it out of its division again:
     * other tests that run beside this one list that register, so no post is held there from tick to tick.
     */
    private static void asLieutenant(ServerPlayer visitor, SoulData soul, Runnable body) {
        DivisionPosts posts = DivisionPosts.get(visitor.server);
        Gotei.place(visitor, soul, posts, Division.SECOND, 2, BossLedger.now(visitor.server));
        try {
            body.run();
        } finally {
            Gotei.leave(visitor, soul, posts);
        }
    }

    /** Asserts that he answers this asking in his dialogue, opened again, with this key's line alone, and gives its words. */
    private static String assertAnswers(GameTestHelper helper, DivisionOfficer officer, ServerPlayer visitor,
                                        NpcAction action, String key) {
        return assertTells(helper, officer, visitor, () -> officer.perform(visitor, action), key).get(0).getString();
    }

    /** Canon's captain and lieutenant of each division in the war with the Arrancar, as our notes have them. */
    private static final List<String> LEADERS = List.of("Yamamoto/Sasakibe", "Soi Fon/Ōmaeda", "/Kira", "Unohana/Kotetsu",
            "/Hinamori", "Kuchiki/Abarai", "Komamura/Iba", "Kyōraku/Ise", "/Hisagi", "Hitsugaya/Matsumoto",
            "Zaraki/Kusajishi", "Mayuri/Nemu", "Ukitake/");

    /**
     * Under his greeting each division's officer says what his division does, no two alike, and names its captain and its
     * lieutenant: canon's, or nobody where canon leaves the post empty. Of the captains only the First's is in. A player who
     * holds a post is named in their place, unless canon's holders keep their posts or the ranks are off. A Hollow is told
     * none of it.
     */
    @GameTest(template = "empty")
    public static void everyDivisionHasItsWords(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        DivisionPosts posts = DivisionPosts.get(helper.getLevel().getServer());
        UUID captain = UUID.randomUUID();
        try {
            ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(2.5, 1.0, 1.5));
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.PLUS, 40.0F));
            Set<String> duties = new HashSet<>();
            for (Division division : Division.values()) {
                officer.setDivision(division);
                String[] leaders = LEADERS.get(division.ordinal()).split("/", 2);
                List<Component> notes = assertTells(helper, officer, visitor, "duty." + division.getSerializedName(),
                        leaders[0].isEmpty() ? "captain.none" : division == Division.FIRST ? "captain.in" : "captain.war",
                        leaders[1].isEmpty() ? "lieutenant.none" : "lieutenant.named");
                helper.assertTrue(duties.add(notes.get(0).getString()), division + " says what another does");
                for (int seat : new int[] {1, 2}) {
                    String told = notes.get(seat).getString();
                    helper.assertTrue(told.contains(leaders[seat - 1]),
                            "of post " + seat + " the " + division + "'s officer says " + told);
                }
            }
            officer.setDivision(Division.SIXTH);
            for (int seat : new int[] {1, 2}) {
                posts.take(new DivisionPosts.Post(Division.SIXTH, seat), captain, "someone", 0L);
                String told = assertTells(helper, officer, visitor, "duty.sixth", seat == 1 ? "captain.named" : "captain.war",
                        "lieutenant.named").get(seat).getString();
                helper.assertTrue(told.contains("someone"), "of a player in post " + seat + " he says " + told);
                for (ModConfigSpec.BooleanValue key : List.of(BleachConfig.CANON_POSTS, BleachConfig.GOTEI_ENABLED)) {
                    KidoTests.withConfig(key, key == BleachConfig.CANON_POSTS, () -> helper.assertFalse(assertTells(helper,
                            officer, visitor, "duty.sixth", "captain.war", "lieutenant.named").get(seat).getString()
                            .contains("someone"), "a player is named in a post it has no right to"));
                }
            }
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HOLLOW, 40.0F));
            assertTells(helper, officer, visitor);
        } finally {
            posts.release(captain);
            officer.discard();
        }
        helper.succeed();
    }

    /**
     * After what his division does and who leads it he tells a Shinigami how it stands with him: that there is a place for
     * it, what it would come as from another division, that its power or its body must be its own first, that its post in
     * his own division lies open, a week and more unserved, or how his Third Seat may win the lieutenant's, unless canon's
     * holder keeps it. He tells it to no one else, nor with the ranks off. One that joins is told so in chat.
     */
    @GameTest(template = "empty")
    public static void heSaysHowAShinigamiStands(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        DivisionPosts posts = DivisionPosts.get(helper.getLevel().getServer());
        long now = helper.getLevel().getGameTime(), old = now - 168L * ArrancarRoster.TICKS_PER_HOUR - 1L;
        SoulData lender = member(Division.SIXTH);
        ShinigamiLogic.lend(lender, now);
        ServerPlayer visitor = visitor(helper, lender);
        try {
            assertStands(helper, officer, visitor, "lent");
            visitor.setData(SoulAttachments.SOUL, seized(helper, now));
            assertStands(helper, officer, visitor, "held");
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F));
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> assertStands(helper, officer, visitor, null));
            assertStands(helper, officer, visitor, "join");
            officer.perform(visitor, NpcAction.JOIN_DIVISION);
            helper.assertTrue(DutyTests.said(visitor, "message.bleach.gotei.joined").size() == 1,
                    "one that joined was not told so once");
            assertStands(helper, officer, visitor, null);
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.substitute(60.0F));
            assertStands(helper, officer, visitor, null);
            SoulData soul = member(Division.SECOND);
            visitor.setData(SoulAttachments.SOUL, soul);
            assertStands(helper, officer, visitor, "move");
            Gotei.place(visitor, soul, posts, Division.SECOND, 2, old);
            assertStands(helper, officer, visitor, "move.post");
            Gotei.place(visitor, soul, posts, Division.SIXTH, 2, now);
            assertStands(helper, officer, visitor, null);
            Gotei.place(visitor, soul, posts, Division.SIXTH, 2, old);
            assertStands(helper, officer, visitor, "open");
            Gotei.place(visitor, soul, posts, Division.SIXTH, 3, now);
            assertStands(helper, officer, visitor, "badge");
            KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> assertStands(helper, officer, visitor, null));
            Gotei.place(visitor, soul, posts, Division.ELEVENTH, 3, now);
            officer.setDivision(Division.ELEVENTH);
            assertTells(helper, officer, visitor, "duty.eleventh", "captain.war", "lieutenant.named", "badge.eleventh");
        } finally {
            Gotei.leave(visitor, SoulLogic.get(visitor), posts);
            officer.discard();
        }
        helper.succeed();
    }

    /** Asserts that the Sixth's officer ends his notes for this visitor with the line of this key, or, for null, none. */
    private static void assertStands(GameTestHelper helper, DivisionOfficer officer, ServerPlayer visitor,
                                     @Nullable String key) {
        String[] keys = {"duty.sixth", "captain.war", "lieutenant.named", key};
        assertTells(helper, officer, visitor, key == null ? Arrays.copyOf(keys, 3) : keys);
    }

    /** Asserts that using him opens his dialogue with the notes of these keys, all with words, and no other; gives them. */
    private static List<Component> assertTells(GameTestHelper helper, DivisionOfficer officer, ServerPlayer visitor,
                                               String... keys) {
        return assertTells(helper, officer, visitor, () -> officer.interact(visitor, InteractionHand.MAIN_HAND), keys);
    }

    /** The same of whatever else opens it. */
    private static List<Component> assertTells(GameTestHelper helper, DivisionOfficer officer, ServerPlayer visitor,
                                               Runnable opens, String... keys) {
        int before = TestPlayers.dialogues(visitor).size();
        opens.run();
        List<OpenDialoguePayload> shown = TestPlayers.dialogues(visitor);
        helper.assertTrue(shown.size() == before + 1 && shown.get(before).entityId() == officer.getId()
                && shown.get(before).view() == officer.viewFor(SoulLogic.get(visitor), officer.level().getGameTime()),
                "using the officer opened " + shown);
        List<Component> notes = shown.get(before).notes();
        boolean same = notes.size() == keys.length;
        for (int i = 0; same && i < keys.length; i++) {
            same = GateTests.says(notes.get(i), words(helper, officer, keys[i]), -1);
        }
        helper.assertTrue(same, "the " + officer.division() + "'s officer tells a " + SoulLogic.get(visitor).state() + " "
                + notes + ", not " + List.of(keys));
        return notes;
    }
}
