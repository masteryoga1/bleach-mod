package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.item.ShihakushoItem;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/** Tests for the divisions' officers: the division a summon gives one, what cannot touch him, and that he offers nothing. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DivisionOfficerTests {
    private static final Vec3 SPOT = new Vec3(1.5, 1.0, 1.5);

    private DivisionOfficerTests() {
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
     * Whatever soul comes to him, his dialogue has no button, and nothing it asks for anyway is done: a Plus gets no Konsō,
     * a Rukongai soul no place at the Academy, a student no lesson, a Shinigami no Asauchi, a Hollow no cleansing.
     */
    @GameTest(template = "empty")
    public static void heOffersNobodyAnything(GameTestHelper helper) {
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), SPOT);
        try {
            for (SoulData soul : List.of(ShinigamiTests.soul(SoulState.PLUS, 40.0F),
                    ShinigamiTests.soul(SoulState.RUKONGAI, 40.0F), ShinigamiTests.student(40.0F),
                    ShinigamiTests.soul(SoulState.SHINIGAMI, 40.0F), ShinigamiTests.substitute(60.0F),
                    ShinigamiTests.soul(SoulState.HOLLOW, 40.0F))) {
                Player visitor = helper.makeMockPlayer(GameType.SURVIVAL);
                visitor.setPos(officer.position().add(1.0, 0.0, 0.0));
                visitor.setData(SoulAttachments.SOUL, soul);
                DialogueView view = officer.viewFor(visitor, soul, helper.getLevel().getGameTime());
                helper.assertTrue(NpcAction.offeredIn(view).isEmpty(), "a " + soul.state() + " is offered "
                        + NpcAction.offeredIn(view));
                Tag before = SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow();
                for (NpcAction action : NpcAction.values()) {
                    officer.perform(visitor, action);
                }
                helper.assertTrue(SoulData.CODEC.encodeStart(NbtOps.INSTANCE, soul).getOrThrow().equals(before)
                        && visitor.getInventory().isEmpty(), "the officer did something for a " + soul.state());
            }
        } finally {
            officer.discard();
        }
        helper.succeed();
    }
}
