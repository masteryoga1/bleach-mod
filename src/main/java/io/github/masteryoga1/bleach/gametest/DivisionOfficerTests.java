package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.item.ShihakushoItem;
import io.github.masteryoga1.bleach.network.OpenDialoguePayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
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
 * takes into his division, that he offers nothing else, and what he says of his division.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DivisionOfficerTests {
    private static final Vec3 SPOT = new Vec3(1.5, 1.0, 1.5);

    private DivisionOfficerTests() {
    }

    /** The lang key of these of an officer's words, which must be there. */
    private static String words(GameTestHelper helper, String last) {
        String key = "screen.bleach.dialogue.officer." + last;
        helper.assertTrue(Language.getInstance().has(key), key + " has no words");
        return key;
    }

    /**
     * Every division's number in a summon's data gives its own officer, by name too. No number, or one that is no
     * division's, 262 among them though its lowest byte is 6, gives the First's. None can be hurt, though the data does not
     * say so, and each has his division in the data he gives back.
     */
    @GameTest(template = "empty")
    public static void aSummonNamesHisDivision(GameTestHelper helper) {
        for (Division division : Division.values()) {
            assertSummons(helper, "{Division:" + division.number() + "}", division);
        }
        for (String data : List.of("{}", "{Division:0}", "{Division:14}", "{Division:-1}", "{Division:262}",
                "{Division:\"sixth\"}")) {
            assertSummons(helper, data, Division.FIRST);
        }
        helper.succeed();
    }

    /** Asserts that {@code /summon} with this data brings one officer, of this division, and takes him away again. */
    private static void assertSummons(GameTestHelper helper, String data, Division division) {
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
            String name = officer.getName().getString();
            helper.assertTrue(officer.division() == division
                            && name.equals("Officer of the " + division.displayName().getString()) && officer.isInvulnerable()
                            && officer.saveWithoutId(new CompoundTag()).getInt("Division") == division.number(),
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
     * One who comes to the Sixth's officer: how he greets it, the view it is shown, and its place once it has asked him for
     * everything there is, as its division's number times 100 and its seat.
     */
    private record Visitor(SoulData soul, String greeting, DialogueView view, int place) {
    }

    /**
     * He greets each soul by what it is, a member by whether it is one of his division's, and with the ranks off as any other
     * Shinigami, whom he then offers nothing. Only a Shinigami in no division whose power and body are its own may join, a
     * Visored too. Nothing else they ask for is done: a Plus gets no Konsō, a Rukongai soul no place at the Academy, a
     * student no lesson, a Shinigami no Asauchi, a Hollow no cleansing.
     */
    @GameTest(template = "empty")
    public static void heTakesInOnlyWhoMayServe(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        long now = helper.getLevel().getGameTime();
        SoulData own = member(Division.SIXTH), lender = member(Division.SIXTH);
        SoulData visored = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        ShinigamiLogic.lend(lender, now);
        VisoredLogic.setRecord(visored, VisoredLogic.record(visored).withRootedAt(now - 1L).withSubduedAt(now));
        helper.assertTrue(VisoredLogic.isVisored(visored), "there is no Visored");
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
                new Visitor(visored, "shinigami", DialogueView.OFFICER_JOIN, 600),
                new Visitor(seized(helper, now), "shinigami", nothing, 0),
                new Visitor(own, "own", nothing, 609),
                new Visitor(lender, "own", nothing, 609),
                new Visitor(member(Division.SECOND), "other", nothing, 209),
                new Visitor(ShinigamiTests.soul(SoulState.HOLLOW, 40.0F), "hollow", nothing, 0),
                new Visitor(ShinigamiTests.soul(SoulState.ARRANCAR, 40.0F), "hollow", nothing, 0));
        try {
            visitors.forEach(each -> {
                SoulData soul = each.soul();
                String who = "a " + soul.state() + " he should greet as " + each.greeting();
                Player visitor = helper.makeMockPlayer(GameType.SURVIVAL);
                visitor.setPos(officer.position().add(1.0, 0.0, 0.0));
                visitor.setData(SoulAttachments.SOUL, soul);
                DialogueView view = officer.viewFor(visitor, soul, now);
                String key = officer.speechKey(view, soul);
                helper.assertTrue(key.equals(words(helper, each.greeting())) && view == each.view(),
                        who + " is told " + key + " in " + view);
                Tag before = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow();
                ShinigamiProgress.Gotei record = Gotei.record(soul);
                for (NpcAction action : NpcAction.values()) {
                    officer.perform(visitor, action);
                }
                assertPlace(helper, soul, each.place());
                if (NpcAction.JOIN_DIVISION.allowedIn(view)) {
                    // The rest of it must be as it was.
                    Gotei.setRecord(soul, record);
                }
                helper.assertTrue(SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow().equals(before)
                        && visitor.getInventory().isEmpty(), "he did something for " + who);
            });
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                    officer.greeting(own).equals("shinigami")
                            && officer.viewFor(ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F), now) == nothing,
                    "with the ranks off a member is greeted by its rank, or a Shinigami may join"));
        } finally {
            officer.discard();
        }
        helper.succeed();
    }

    /** A Shinigami in the Ninth Seat of this division. */
    private static SoulData member(Division division) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(division, 9));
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

    /** A joined player with this soul, beside the officer. */
    private static ServerPlayer visitor(GameTestHelper helper, SoulData soul) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(2.5, 1.0, 1.5));
        visitor.setData(SoulAttachments.SOUL, soul);
        return visitor;
    }

    /** Canon's captain and lieutenant of each division in the war with the Arrancar, as our notes have them. */
    private static final List<String> LEADERS = List.of("Yamamoto/Sasakibe", "Soi Fon/Ōmaeda", "/Kira", "Unohana/Kotetsu",
            "/Hinamori", "Kuchiki/Abarai", "Komamura/Iba", "Kyōraku/Ise", "/Hisagi", "Hitsugaya/Matsumoto",
            "Zaraki/Kusajishi", "Mayuri/Nemu", "Ukitake/");

    /**
     * Under his greeting each division's officer says what his division does, no two alike, and names its captain and its
     * lieutenant: canon's, or nobody where canon leaves the post empty. A player who holds one is named in their place,
     * unless canon's holders keep their posts or the ranks are off. A Hollow is told none of it.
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
                        leaders[0].isEmpty() ? "captain.none" : "captain.war",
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
     * it, or that its power or its body must be its own first. He tells it to no one else, nor with the ranks off. One that
     * joins is told so in chat.
     */
    @GameTest(template = "empty")
    public static void heSaysHowAShinigamiStands(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        long now = helper.getLevel().getGameTime();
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
        } finally {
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
        int before = TestPlayers.dialogues(visitor).size();
        officer.interact(visitor, InteractionHand.MAIN_HAND);
        List<OpenDialoguePayload> shown = TestPlayers.dialogues(visitor);
        helper.assertTrue(shown.size() == before + 1 && shown.get(before).entityId() == officer.getId()
                && shown.get(before).view() == officer.viewFor(SoulLogic.get(visitor), officer.level().getGameTime()),
                "using the officer opened " + shown);
        List<Component> notes = shown.get(before).notes();
        boolean same = notes.size() == keys.length;
        for (int i = 0; same && i < keys.length; i++) {
            same = GateTests.says(notes.get(i), words(helper, keys[i]), -1);
        }
        helper.assertTrue(same, "the " + officer.division() + "'s officer tells a " + SoulLogic.get(visitor).state() + " "
                + notes + ", not " + List.of(keys));
        return notes;
    }
}
