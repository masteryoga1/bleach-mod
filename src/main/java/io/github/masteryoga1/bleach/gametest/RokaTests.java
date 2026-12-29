package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Roka;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.world.BystanderKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of Roka: what her thread mends and what ends it, the ward she nurses in, and her keeper. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RokaTests extends NamedEspadaSupport {
    private RokaTests() {
    }

    private static Roka roka(GameTestHelper helper) {
        Roka her = helper.spawn(ModEntities.ROKA.get(), new Vec3(8.5, 2.0, 8.5));
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her));
        return her;
    }

    /** A soul of 5 health, with little reiryoku left, two blocks from her. */
    private static ServerPlayer hurt(GameTestHelper helper, double x) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, x, 6.5);
        soul.getFoodData().setFoodLevel(10); // It mends by nothing else.
        SoulLogic.get(soul).setReiryoku(10.0F);
        soul.setHealth(5.0F);
        return soul;
    }

    private static void ticks(Roka her, int count) {
        for (int i = 0; i < count; i++) {
            her.tick();
        }
    }

    /**
     * Test RO1. Her thread mends a soul a little each second and draws out what ails it one thing after another, two souls at
     * once, till they are whole; no reiryoku, and nothing that does it good is lost; and as often as it asks.
     */
    @GameTest(template = "field")
    public static void herThreadMends(GameTestHelper helper) {
        Roka her = roka(helper);
        ServerPlayer one = hurt(helper, 8.5), two = hurt(helper, 6.5);
        float mends = (float) (double) BleachConfig.get(BleachConfig.ROKA_MENDS), reiryoku = SoulLogic.get(one).reiryoku();
        one.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20000));
        one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20000));
        one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20000));
        helper.assertTrue(her.interact(one, InteractionHand.MAIN_HAND).consumesAction() && her.mends(one) && her.mends() && !her.mends(two),
                "asked, she lays no thread on it");
        her.asked(two);
        ticks(her, Roka.DRAWS);
        int seconds = Roka.DRAWS / Roka.MENDS;
        helper.assertTrue(one.getHealth() == 5.0F + mends * seconds && two.getHealth() == one.getHealth(), "they have " + one.getHealth()
                + " and " + two.getHealth() + " after " + seconds + " seconds");
        helper.assertTrue(one.hasEffect(MobEffects.WEAKNESS) != one.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && one.hasEffect(MobEffects.MOVEMENT_SPEED),
                "it is left with " + one.getActiveEffects());
        ticks(her, 20 * 20);
        helper.assertTrue(!her.mends() && one.getHealth() == one.getMaxHealth() && two.getHealth() == two.getMaxHealth()
                && one.getActiveEffects().size() == 1 && SoulLogic.get(one).reiryoku() == reiryoku && DangaiTests.earned(one, "roka"),
                "it has " + one.getHealth() + " health, " + one.getActiveEffects() + " and " + SoulLogic.get(one).reiryoku() + " reiryoku");
        her.asked(one);
        helper.assertTrue(!her.mends(one), "she mends one who is whole");
        one.setHealth(5.0F);
        her.asked(one);
        helper.assertTrue(her.mends(one), "she does it only once");
        helper.succeed();
    }

    /** Test RO2. Her thread is off a soul that walks too far or is struck by somebody, and off no other for that. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void itSnaps(GameTestHelper helper) {
        Roka her = roka(helper);
        ServerPlayer one = hurt(helper, 8.5), two = hurt(helper, 6.5);
        NamedEspada foe = espada(helper, ModEntities.LOLY.get(), 13, 2, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        helper.runAfterDelay(80, () -> { // A soul that has just joined cannot be hurt.
            her.asked(one);
            her.asked(two);
            Vec3 near = one.position();
            one.setPos(her.position().add(Roka.NEAR + 1.0, 0.0, 0.0));
            her.tick();
            helper.assertTrue(!her.mends(one) && her.mends(two), "it is on her thread still, or the other off it");
            one.setPos(near);
            two.setHealth(two.getMaxHealth() - 1.0F);
            helper.assertTrue(two.hurt(foe.damageSources().mobAttack(foe), 1.0F), "it is not struck");
            her.tick();
            helper.assertTrue(!her.mends(two) && !her.mends(), "struck, it is on her thread still");
            her.asked(two);
            her.tick();
            helper.assertTrue(her.mends(two), "she takes it back no more");
            helper.succeed();
        });
    }

    /** Test RO3. The ward: a way in at its door to her and on past her, room to stand by each of eight beds, and its lamps. */
    @GameTest(template = "empty")
    public static void aWardOfEightBeds(GameTestHelper helper) {
        HuecoMundoPlan.Palace ward = HuecoMundoPlan.Palace.WING;
        int y = HuecoMundoPlan.LEVEL_Y, west = HuecoMundoPlan.MEDICAL_WING.minX(), north = HuecoMundoPlan.MEDICAL_WING.minZ();
        for (int z = north; z < north + 24; z++) {
            BlockPos at = new BlockPos(west + 13, y, z);
            helper.assertTrue(FraccionTests.clear(ward, at) && ward.at(at.getX(), y - 1, z) != null, "no way at " + at.toShortString());
        }
        helper.assertTrue(FraccionTests.clear(ward, BlockPos.containing(HuecoMundoPlan.ROKA_POST)), "something stands where she does");
        List<BlockPos> pillows = new ArrayList<>();
        int lamps = 0;
        for (BlockPos at : BlockPos.betweenClosed(west, y, north, west + 27, y + 7, north + 27)) {
            HuecoMundoPlan.Hall hall = ward.at(at.getX(), at.getY(), at.getZ());
            lamps += hall == HuecoMundoPlan.Hall.LAMP ? 1 : 0;
            if (hall == HuecoMundoPlan.Hall.CUSHION) {
                pillows.add(at.immutable());
                int in = at.getX() < west + 14 ? 1 : -1;
                helper.assertTrue(ward.at(at.getX() + in, y, at.getZ()) == HuecoMundoPlan.Hall.SLAB
                        && FraccionTests.clear(ward, at.offset(3 * in, 0, 0)), "no bed, or no room by it, at " + at.toShortString());
            }
        }
        helper.assertTrue(pillows.size() == 2 * 8 && lamps >= 8, pillows.size() + " blocks of pillow and " + lamps + " lamps");
        helper.succeed();
    }

    /** Test RO4. Her keeper sets her down on a floor and nowhere else, puts her back, and has only one of her. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void sheIsKeptInHerWard(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, made.toArray(new Entity[0])));
        Vec3 post = helper.absoluteVec(new Vec3(8.5, 4.0, 8.5));
        FormerEspadaTests.onShownField(helper, () -> {
            helper.assertTrue(BystanderKeeper.roka(helper.getLevel(), post) == null, "she stands on nothing");
            helper.setBlock(new BlockPos(8, 3, 8), Blocks.STONE);
            Roka her = BystanderKeeper.roka(helper.getLevel(), post);
            helper.assertTrue(her != null && her.position().equals(post), "she is not there");
            made.add(her);
            her.setPos(post.add(3.0, 0.0, 0.0));
            helper.assertTrue(BystanderKeeper.roka(helper.getLevel(), post) == her && her.position().equals(post), "she is not put back");
            helper.succeed();
        });
    }
}
