package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.TiburonWater;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the water Harribel's drops leave. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelWaterTests extends NamedEspadaSupport {
    private HarribelWaterTests() {
    }

    /**
     * Test HW1. Field, one tick. Of three drops two miss and one strikes; each leaves a pool where her foe stood as it left,
     * and no block of water. It walks in one whole, dry, its breath and pace kept. None lies 3.1 under a drop; a ninth takes
     * the first's place; one goes at 20 seconds, the rest as she falls. Kills: one aim for three, or at its middle, or ahead;
     * an end not told; water that hurts, wets, pushes or slows, is in the air, too much, or outlasts its time or her.
     */
    @GameTest(template = "field", timeoutTicks = 20)
    public static void herWaterLiesWhereItFell(GameTestHelper helper) {
        Harribel her = espadaWithGoals(helper, ModEntities.HARRIBEL.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, her, foe));
        her.release(0);
        her.setTarget(foe);
        List<Vec3> stood = new ArrayList<>();
        Vec3 pace = new Vec3(0.2, 0.0, 0.0);
        foe.setDeltaMovement(pace);
        List<Integer> drops = HarribelArtsTests.volley(helper, her, foe, turn -> {
            stood.add(foe.position().add(0.0, 0.1, 0.0));
            foe.setPos(foe.position().add(turn < 2 ? 2.0 : 0.0, 0.0, 0.0));
        });
        List<TiburonWater> lying = TiburonWater.of(her);
        helper.assertTrue(drops.equals(List.of(-16, -26, 36)) && lying.size() == 3 && IntStream.range(0, 3)
                .allMatch(i -> lying.get(i).position().distanceTo(stood.get(i)) < 0.7), "drops " + drops + " left " + lying);
        helper.assertTrue(BlockPos.betweenClosedStream(helper.getBounds())
                .allMatch(at -> helper.getLevel().getFluidState(at).isEmpty()), "a drop left a block of water");
        Vec3 from = foe.position();
        double speed = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
        foe.setDeltaMovement(pace);
        IntStream.range(0, 30).peek(i -> lying.forEach(TiburonWater::tick)).forEach(i -> foe.baseTick());
        foe.move(MoverType.SELF, pace);
        helper.assertTrue(foe.position().distanceTo(from.add(pace)) < 1.0E-6 && !foe.isInWater()
                && foe.getDeltaMovement().distanceTo(pace) < 1.0E-6 && foe.getHealth() == foe.getMaxHealth()
                && foe.getAirSupply() == foe.getMaxAirSupply() && foe.getActiveEffects().isEmpty()
                && foe.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "one was not whole or free in a pool");
        Vec3 over = her.position().add(-4.0, 2.9, 4.0);
        IntStream.range(0, 5).forEach(i -> TiburonWater.lie(her, over));
        TiburonWater.lie(her, over.add(0.0, 0.2, 0.0));
        helper.assertTrue(TiburonWater.of(her).size() == 8 && !lying.get(0).isRemoved(), "not 8 pools from 8 low drops");
        TiburonWater.lie(her, over);
        helper.assertTrue(TiburonWater.of(her).size() == 8 && lying.get(0).isRemoved(), "a ninth took no first one's place");
        lying.get(1).tickCount = 399;
        lying.get(2).tickCount = 400;
        lying.forEach(TiburonWater::tick);
        helper.assertTrue(!lying.get(1).isRemoved() && lying.get(2).isRemoved(), "a pool lies more or less than 20 seconds");
        boolean fell = fell(her, her.damageSources().mobAttack(ModEntities.ARRANCAR.get().create(helper.getLevel())));
        TiburonWater.of(her).forEach(TiburonWater::tick);
        TiburonWater.lie(her, over);
        helper.assertTrue(fell && TiburonWater.of(her).isEmpty(), "her water outlasts her");
        helper.succeed();
    }
}
