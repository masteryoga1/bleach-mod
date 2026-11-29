package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Grimmjow's own kit sealed: the blade he catches bare-handed, and his Cero and Bala from his free hand. Each
 * Grimmjow is still and without free will, and every body and beam a test leaves goes as it ends, passed or failed;
 * the souls are mocks, never added to a level, but for one joined soul, which leaves the server as the test ends.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GrimmjowKitTests {
    /** A blow that takes at least 1 health at the defaults, as in his fall's tests. */
    private static final float BLOW = 20.0F;
    /** A soul of more reiryoku than his 2,000, whose blade he never catches. */
    private static final float STRONGER = 3_000.0F;
    /** Past his hand's wait of 60 ticks, with room to spare. */
    private static final int READY_AGAIN = 65;
    private static final double NEAR = 1.0E-3;

    private GrimmjowKitTests() {
    }

    // ---- Helpers ----

    /** Turns this body, its head and its gaze to this yaw, level, this tick and the last, as if it had stood so. */
    private static void face(LivingEntity body, float yaw) {
        body.setYRot(yaw);
        body.yRotO = yaw;
        body.setYBodyRot(yaw);
        body.yBodyRotO = yaw;
        body.setYHeadRot(yaw);
        body.yHeadRotO = yaw;
        body.setXRot(0.0F);
        body.xRotO = 0.0F;
    }

    /** A Shinigami of this reiryoku in survival at this spot in the field, holding this; never joined. Its lines, kept. */
    private static Player striker(GameTestHelper helper, float maxReiryoku, double x, double z, ItemStack held,
                                  List<Component> told) {
        Player player = GrimmjowGroundTests.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, maxReiryoku,
                helper.absoluteVec(new Vec3(x, 2.0, z)), told);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    /** A blow of {@link #BLOW} of this source on him made whole, past his last blow's immunity: whether it took health. */
    private static boolean lands(Grimmjow grimmjow, DamageSource source) {
        grimmjow.setHealth(grimmjow.getMaxHealth());
        return GrimmjowFallTests.strike(grimmjow, source, BLOW) && grimmjow.getHealth() < grimmjow.getMaxHealth();
    }

    /** This soul's own blow, with what it holds. */
    private static DamageSource blade(Player soul) {
        return soul.damageSources().playerAttack(soul);
    }

    /** Whether this soul is where it was, never thrown. */
    private static boolean unthrown(Player soul) {
        return soul.getDeltaMovement().lengthSqr() == 0.0 && !soul.hurtMarked;
    }

    private static long caught(List<Component> told) {
        return told.stream().filter(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals(Grimmjow.CAUGHT)).count();
    }

    private static void assertNear(GameTestHelper helper, Vec3 actual, Vec3 expected, String what) {
        helper.assertTrue(actual.distanceTo(expected) < NEAR, what + " is at " + actual + ", not " + expected);
    }

    // ---- K1. The catch ----

    /**
     * Test K1. At a chance of 1 he catches a soul's full swing of a sword from in front: it takes nothing, its soul is thrown
     * back away from him and told so once, and the next blade, inside his hand's 3 seconds, lands. Even at 1 these land: a
     * blade from behind or 90 degrees aside, a fist, a stronger soul's blade, an arrow, thorns or a soul's blow through
     * another body, a blade on his bound arms, a joined soul's blade swung uncharged, a half swing, and a blade inside his
     * immunity after a blow; at 0, every blade. His hand ready again, he catches even the blow that would fell him; beaten
     * (another of him, whose hand is ready), he catches nothing. Kills: the front clause (behind or aside caught), the blade,
     * source, direct body, reiryoku, bound, charge, full swing or immunity clause dropped (that blow caught), the chance
     * ignored, no wait, the throw missing, unmarked or towards him, no line or one to the wrong soul, the catch after the
     * blow lands (health lost), a wait that never ends, and the beaten clause.
     */
    @GameTest(template = "field", batch = "grimmjow_catch", timeoutTicks = 200)
    public static void heCatchesABladeFromInFrontNowAndThen(GameTestHelper helper) {
        Grimmjow grimmjow = GrimmjowFallTests.grimmjow(helper, 4, 2, 4);
        // Three blocks south of the front soul, facing it: the one beaten at the end, his hand never used.
        Grimmjow fallen = GrimmjowFallTests.grimmjow(helper, 4, 2, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> GrimmjowFallTests.sweep(helper, grimmjow, fallen));
        face(grimmjow, 0.0F);
        face(fallen, 180.0F);
        ServerLevel level = helper.getLevel();
        List<Component> told = new ArrayList<>(), others = new ArrayList<>();
        // He faces south: these stand three blocks before him, one three behind and one three to his left.
        Player front = striker(helper, GrimmjowFallTests.STRIKER, 4.5, 7.5, new ItemStack(Items.IRON_SWORD), told);
        Player behind = striker(helper, GrimmjowFallTests.STRIKER, 4.5, 1.5, new ItemStack(Items.IRON_SWORD), others);
        Player side = striker(helper, GrimmjowFallTests.STRIKER, 7.5, 4.5, new ItemStack(Items.IRON_SWORD), others);
        Player fist = striker(helper, GrimmjowFallTests.STRIKER, 5.5, 7.5, ItemStack.EMPTY, others);
        Player stronger = striker(helper, STRONGER, 3.5, 7.5, new ItemStack(Items.IRON_SWORD), others);
        // A joined soul two blocks before him, whose charge the server keeps; a mock's is never read.
        ServerPlayer spent = GrimmjowFallTests.joined(helper, GameType.SURVIVAL, 4.5, 6.5);
        spent.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        // Never added: what the arrow and the blow through another body are struck with.
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> {
            for (Player soul : List.of(behind, side, fist, stronger)) {
                helper.assertTrue(lands(grimmjow, blade(soul)),
                        "at a chance of 1 he caught a blow from behind, aside, a fist or a stronger soul's blade");
            }
            for (DamageSource source : List.of(level.damageSources().arrow(arrow, front), level.damageSources().thorns(front),
                    new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                            .getHolderOrThrow(DamageTypes.PLAYER_ATTACK), arrow, front))) {
                helper.assertTrue(lands(grimmjow, source), "at a chance of 1 he caught " + source.getMsgId());
            }
            spent.resetAttackStrengthTicker();
            helper.assertTrue(lands(grimmjow, blade(spent)), "at a chance of 1 he caught a blade swung uncharged");
            grimmjow.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            helper.assertTrue(lands(grimmjow, blade(front)), "with his arms bound he caught a blade");
            grimmjow.removeEffect(ModEffects.BAKUDO_BOUND);
        });
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 0.0,
                () -> helper.assertTrue(lands(grimmjow, blade(front)), "at a chance of 0 he caught a blade"));
        KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> {
            float half = 0.8F * (float) front.getAttributeValue(Attributes.ATTACK_DAMAGE);
            GrimmjowFallTests.strike(grimmjow, blade(front), half);
            helper.assertTrue(unthrown(front) && caught(told) == 0, "he caught a blade swung at " + half);
            helper.assertTrue(lands(grimmjow, blade(behind)), "a blade from behind did not land");
            grimmjow.hurt(blade(front), BLOW);
            helper.assertTrue(unthrown(front) && caught(told) == 0, "inside his immunity after a blow he caught a blade");
            helper.assertFalse(lands(grimmjow, blade(front)), "at a chance of 1 a blade from in front landed on him");
            helper.assertTrue(front.getDeltaMovement().z > 0.5 && front.hurtMarked && caught(told) == 1
                            && caught(others) == 0,
                    "the caught blade's soul was thrown " + front.getDeltaMovement() + ", marked " + front.hurtMarked
                            + ", and told " + caught(told) + " times, or another soul was told");
            helper.assertTrue(lands(grimmjow, blade(front)), "inside his hand's 3 seconds he caught a second blade");
        });
        helper.startSequence()
                .thenIdle(READY_AGAIN)
                .thenExecute(() -> KidoTests.withConfig(BleachConfig.GRIMMJOW_CATCH_CHANCE, 1.0, () -> {
                    grimmjow.setHealth(grimmjow.floor() + 1.0F);
                    helper.assertFalse(GrimmjowFallTests.strike(grimmjow, blade(front), GrimmjowFallTests.FELLING)
                                    || grimmjow.isBeaten() || caught(told) != 2,
                            "his hand ready again, he did not catch the blade that would fell him");
                    helper.assertTrue(GrimmjowFallTests.fell(fallen, blade(fist)) && fallen.isBeaten(),
                            "the fist did not fell him");
                    front.setDeltaMovement(Vec3.ZERO);
                    front.hurtMarked = false;
                    helper.assertFalse(GrimmjowFallTests.strike(fallen, blade(front), BLOW) || !unthrown(front)
                                    || caught(told) != 2,
                            "beaten, a blade landed on him, or he caught it and threw its soul " + front.getDeltaMovement());
                }))
                .thenSucceed();
    }

    // ---- H1. His free hand ----

    /**
     * Test H1. His Cero gathers in his free hand, his left, ahead and to that side of the way his head turns, south and
     * west; a left-handed one's in his right. Short of a wall it stays out of the block, and a Cero charged there starts
     * at it. A Número's gathers ahead of its eyes, and short of a wall as before. Kills: {@code ceroMuzzle} not
     * overridden (the old point), the side's sign, the main arm not opposed, {@code shortOfWall} not applied to his hand
     * or moving a Número's muzzle, with a wall or without, and the beam not from the muzzle.
     */
    @GameTest(template = "field")
    public static void hisCeroGathersInHisFreeHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Grimmjow grimmjow = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.GRIMMJOW.get(), 4, 2, 4));
        ArrancarNpc numero = QuincyTests.still(helper.spawnWithNoFreeWill(ModEntities.ARRANCAR.get(), 10, 2, 4));
        CeroBeam[] beam = new CeroBeam[1];
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            TravelTests.discard(beam[0]);
            GrimmjowFallTests.sweep(helper, grimmjow, numero);
        });
        grimmjow.setUp(ArrancarRank.NONE, level.getRandom(), ArrancarNpc.NEVER);
        numero.setUp(new ArrancarRank(34, 0), level.getRandom(), ArrancarNpc.NEVER);
        double size = grimmjow.getScale();
        face(grimmjow, 0.0F);
        Vec3 eye = grimmjow.getEyePosition(1.0F);
        assertNear(helper, grimmjow.ceroMuzzle(1.0F), eye.add(new Vec3(0.35, -0.45, 0.5).scale(size)),
                "facing south, his Cero");
        assertNear(helper, grimmjow.hand(HumanoidArm.RIGHT, 1.0F), eye.add(new Vec3(-0.35, -0.45, 0.5).scale(size)),
                "facing south, his blade's hand");
        face(grimmjow, 90.0F);
        assertNear(helper, grimmjow.ceroMuzzle(1.0F), eye.add(new Vec3(-0.5, -0.45, 0.35).scale(size)),
                "facing west, his Cero");
        grimmjow.setLeftHanded(true);
        assertNear(helper, grimmjow.ceroMuzzle(1.0F), eye.add(new Vec3(-0.5, -0.45, -0.35).scale(size)),
                "facing west and left-handed, his Cero");
        grimmjow.setLeftHanded(false);
        face(numero, 0.0F);
        Vec3 numeroEye = numero.getEyePosition(1.0F);
        assertNear(helper, numero.ceroMuzzle(1.0F), numeroEye.add(0.0, 0.0, 0.6 * numero.getScale()), "a Número's Cero");
        // Stone half a block before its eyes: it gathers 0.1 short of the stone's face, as the old rule put it.
        helper.setBlock(new BlockPos(10, 3, 5), Blocks.STONE);
        assertNear(helper, numero.ceroMuzzle(1.0F), numeroEye.add(0.0, 0.0, 0.4), "a Número's Cero before a wall");

        // A block where his left hand would be: his Cero stays out of it, nearer his eyes.
        helper.setBlock(new BlockPos(4, 3, 5), Blocks.STONE);
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 2.0, 4.7));
        grimmjow.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        face(grimmjow, 0.0F);
        Vec3 near = grimmjow.getEyePosition(1.0F), hand = grimmjow.hand(HumanoidArm.LEFT, 1.0F);
        Vec3 muzzle = grimmjow.ceroMuzzle(1.0F);
        helper.assertTrue(!level.getBlockState(BlockPos.containing(hand)).isAir()
                        && level.getBlockState(BlockPos.containing(muzzle)).isAir()
                        && muzzle.distanceTo(near) < hand.distanceTo(near) - 0.05,
                "with a wall at his hand his Cero gathers at " + muzzle + ", his hand being at " + hand);
        beam[0] = CeroBeam.charge(level, grimmjow, grimmjow.ceroSpec());
        helper.assertTrue(beam[0] != null, "no Cero gathered");
        assertNear(helper, beam[0].position(), muzzle, "the Cero charged");
        beam[0].discard();
        helper.succeed();
    }
}
