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
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the divisions' officers: the division a summon gives one, what cannot touch him, how he greets each soul, that he
 * offers nothing, and what he says of his division.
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
     * He greets each soul by what it is, a member by whether it is one of his division's, and with the ranks off as any other
     * Shinigami. His dialogue has no button for any of them, and nothing they ask for anyway is done: a Plus gets no Konsō, a
     * Rukongai soul no place at the Academy, a student no lesson, a Shinigami no Asauchi, a Hollow no cleansing.
     */
    @GameTest(template = "empty")
    public static void heGreetsEachSoulAndOffersNothing(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        officer.setDivision(Division.SIXTH);
        SoulData own = member(Division.SIXTH);
        Map<SoulData, String> greetings = new LinkedHashMap<>();
        greetings.put(ShinigamiTests.soul(SoulState.HUMAN,
                (float) (double) BleachConfig.get(BleachConfig.AWARENESS_THRESHOLD)), "living");
        greetings.put(QuincyTests.quincy(Bloodline.ECHT, 1, 40.0F), "quincy");
        greetings.put(ShinigamiTests.substitute(60.0F), "substitute");
        greetings.put(ShinigamiTests.soul(SoulState.PLUS, 40.0F), "plus");
        greetings.put(ShinigamiTests.soul(SoulState.RUKONGAI, 40.0F), "soul");
        greetings.put(ShinigamiTests.student(40.0F), "student");
        greetings.put(ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F), "shinigami");
        greetings.put(own, "own");
        greetings.put(member(Division.SECOND), "other");
        greetings.put(ShinigamiTests.soul(SoulState.HOLLOW, 40.0F), "hollow");
        greetings.put(ShinigamiTests.soul(SoulState.ARRANCAR, 40.0F), "hollow");
        try {
            greetings.forEach((soul, greeting) -> {
                String who = "a " + soul.state() + " he should greet as " + greeting;
                Player visitor = helper.makeMockPlayer(GameType.SURVIVAL);
                visitor.setPos(officer.position().add(1.0, 0.0, 0.0));
                visitor.setData(SoulAttachments.SOUL, soul);
                DialogueView view = officer.viewFor(visitor, soul, helper.getLevel().getGameTime());
                String key = officer.speechKey(view, soul);
                helper.assertTrue(key.equals(words(helper, greeting)), who + " is told " + key);
                helper.assertTrue(view == DialogueView.OFFICER && NpcAction.offeredIn(view).isEmpty(), who + " is offered "
                        + NpcAction.offeredIn(view) + " in " + view);
                Tag before = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow();
                for (NpcAction action : NpcAction.values()) {
                    officer.perform(visitor, action);
                }
                helper.assertTrue(SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow().equals(before)
                        && visitor.getInventory().isEmpty(), "he did something for " + who);
            });
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                    officer.greeting(own).equals("shinigami"), "with the ranks off a member is greeted by its rank"));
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

    /**
     * Under his greeting each division's officer says what his division does, no two alike, and where its captain is: busy
     * with the war, or in the Third, the Fifth and the Ninth nowhere. A player who holds the captaincy is named, unless
     * canon's holders keep their posts or the ranks are off. A Hollow is told none of it.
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
                boolean vacant = Set.of(Division.THIRD, Division.FIFTH, Division.NINTH).contains(division);
                List<Component> notes = assertTells(helper, officer, visitor, "duty." + division.getSerializedName(),
                        vacant ? "captain.none" : "captain.war");
                helper.assertTrue(duties.add(notes.get(0).getString()), division + " says what another does");
            }
            officer.setDivision(Division.SIXTH);
            posts.take(new DivisionPosts.Post(Division.SIXTH, ShinigamiProgress.Gotei.CAPTAIN), captain, "someone", 0L);
            String told = assertTells(helper, officer, visitor, "duty.sixth", "captain.player").get(1).getString();
            helper.assertTrue(told.contains("someone"), "of a player who is captain he says " + told);
            KidoTests.withConfig(BleachConfig.CANON_POSTS, true,
                    () -> assertTells(helper, officer, visitor, "duty.sixth", "captain.war"));
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false,
                    () -> assertTells(helper, officer, visitor, "duty.sixth", "captain.war"));
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HOLLOW, 40.0F));
            assertTells(helper, officer, visitor);
        } finally {
            posts.release(captain);
            officer.discard();
        }
        helper.succeed();
    }

    /** Asserts that using him opens his dialogue with the notes of these keys, all with words, and no other; gives them. */
    private static List<Component> assertTells(GameTestHelper helper, DivisionOfficer officer, ServerPlayer visitor,
                                               String... keys) {
        int before = TestPlayers.dialogues(visitor).size();
        officer.interact(visitor, InteractionHand.MAIN_HAND);
        List<OpenDialoguePayload> shown = TestPlayers.dialogues(visitor);
        helper.assertTrue(shown.size() == before + 1 && shown.get(before).entityId() == officer.getId()
                && shown.get(before).view() == DialogueView.OFFICER, "using the officer opened " + shown);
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
