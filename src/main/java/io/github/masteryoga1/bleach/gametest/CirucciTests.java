package io.github.masteryoga1.bleach.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Cirucci;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of how Cirucci fights, sealed, winged and with her wings shed, and of her hall in Tres Cifras. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CirucciTests extends NamedEspadaSupport {
    private CirucciTests() {
    }

    /**
     * Test C1. Her disc strikes who stands 8 off as it goes, and again as it comes back, and not who steps two aside once
     * its aim is locked; who steps into its way after it has passed is struck as it returns.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void herDiscComesBack(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> discComesBack(helper));
    }

    private static void discComesBack(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.CIRUCCI.get(), Cirucci.DISCO);
        LivingEntity foe = MenosTests.husk(helper, 8, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        helper.assertTrue(DordoniTests.struck(body, Cirucci.DISCO, foe, 8.0, 0.0, 1), "it misses one who stands");
        helper.assertFalse(DordoniTests.struck(body, Cirucci.DISCO, foe, 8.0, 2.0, FormerEspada.LOCK_TICKS), "it is not stepped from");
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 8.0);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Cirucci.DISCO);
        goal.start();
        ticks(goal, Cirucci.DISCO.tell() - 1);
        HarribelArtsTests.stand(foe, body.position(), 2.0, 0.0, 8.0);
        ticks(goal, Cirucci.RETURN - 1);
        helper.assertTrue(foe.getHealth() == foe.getMaxHealth() && body.striking(), "it struck beside its way");
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 8.0);
        ticks(goal, 3);
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "it does not strike on its way back");
        goal.stop();
        helper.succeed();
    }

    private static void ticks(FormerEspada.ArtGoal goal, int count) {
        for (int i = 0; i < count; i++) {
            goal.tick();
        }
    }

    /**
     * Test C2. Of her ten blades none strikes who stands between two of their ways 11 off, and one does who stands in it;
     * who then stands in a way as she calls them back is struck from behind.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void herTenBladesLeaveGaps(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> tenBladesLeaveGaps(helper));
    }

    private static void tenBladesLeaveGaps(GameTestHelper helper) {
        Cirucci body = (Cirucci) FormerEspadaTests.ready(helper, ModEntities.CIRUCCI.get(), Cirucci.DISPERSION);
        LivingEntity foe = MenosTests.husk(helper, 14, 3);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        float way = Cirucci.aside(5);
        double off = 11.0 * Math.cos(way * Mth.DEG_TO_RAD), aside = 11.0 * Math.sin(way * Mth.DEG_TO_RAD);
        helper.assertTrue(Math.abs(Cirucci.aside(0) + Cirucci.FAN) < 0.01F && Math.abs(Cirucci.aside(9) - Cirucci.FAN) < 0.01F
                && Math.abs(Cirucci.aside(4) + way) < 0.01F, "they do not fan out evenly");
        BlockPos wall = BlockPos.containing(body.position().add(0.0, 1.0, 5.0));
        helper.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        FormerEspadaTests.foe(body, foe);
        body.strikes(helper.getLevel(), Cirucci.DISPERSION, 0, new Vec3(0.0, 0.0, 1.0));
        helper.getLevel().removeBlock(wall, false);
        helper.assertTrue(body.flown(4) < 5.0F && body.flown(0) > 7.0F, "a wall 5 off stops one at " + body.flown(4)
                + ", and one far aside flies " + body.flown(0));
        body.harmed().clear();
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Cirucci.DISPERSION);
        for (boolean back : new boolean[] {false, true}) {
            HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 11.0);
            FormerEspadaTests.foe(body, foe);
            goal.start();
            ticks(goal, Cirucci.DISPERSION.tell() - 1);
            if (!back) {
                HarribelArtsTests.stand(foe, body.position(), aside, 0.0, off);
            }
            ticks(goal, 3);
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() != back, back ? "the gap is struck" : "the way is not");
            if (back) {
                HarribelArtsTests.stand(foe, body.position(), aside, 0.0, off);
                ticks(goal, Cirucci.RECALL - 4);
                helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "it is struck before she calls");
                ticks(goal, 3);
                helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "her blades do not come back");
            }
            goal.stop();
        }
        helper.succeed();
    }

    /**
     * Test C3. No shield stops her wings, as one stops her disc. At 35% of her health she sheds them, is faster, and strikes
     * with her tail's blade alone; summoned anew she has them again.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void sheShedsHerWings(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> shedsHerWings(helper));
    }

    private static void shedsHerWings(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.CIRUCCI.get(), Cirucci.ALA_CORTADORA);
        FormerEspada winged = (FormerEspada) espadaWithGoals(helper, ModEntities.CIRUCCI.get(), 4, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 6);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, winged, foe));
        FormerEspadaTests.foe(body, foe);
        double pace = body.getAttributeValue(Attributes.MOVEMENT_SPEED);
        FormerEspada.ArtGoal tail = FormerEspadaTests.goal(body, Cirucci.GLADIADOR);
        FormerEspada.ArtGoal wings = FormerEspadaTests.goal(body, Cirucci.ALA_CORTADORA);
        helper.assertTrue(!tail.canUse() && wings.canUse() && body.state() == 0, "winged, she has the tail's blade already");
        body.setHealth(body.getMaxHealth() * Cirucci.SHEDS_AT);
        ((Cirucci) body).customServerAiStep();
        helper.assertTrue(body.state() == Cirucci.SHED && tail.canUse() && !wings.canUse()
                && body.getAttributeValue(Attributes.MOVEMENT_SPEED) > pace * 1.1, "at 35% she sheds nothing");
        helper.assertTrue(DordoniTests.struck(body, Cirucci.GLADIADOR, foe, 3.0, 0.0, 1), "her tail's blade strikes nothing");
        foe.discard();
        Player shielded = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                winged.position().add(0.0, 0.0, 4.0), new ArrayList<>());
        shielded.setYRot(180.0F);
        shielded.setYHeadRot(180.0F);
        shielded.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        helper.getLevel().addFreshEntity(shielded);
        shielded.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 8; i++) {
            shielded.tick();
        }
        for (FormerEspada.Art art : List.of(Cirucci.DISCO, Cirucci.ALA_CORTADORA)) {
            if (art.released()) {
                winged.release(0);
            }
            FormerEspadaTests.foe(winged, shielded);
            FormerEspada.ArtGoal goal = FormerEspadaTests.goal(winged, art);
            goal.start();
            ticks(goal, art.tell() + 2);
            goal.stop();
            helper.assertTrue(shielded.isBlocking() && shielded.getHealth() < shielded.getMaxHealth() == art.released(),
                    art + " left a shielded soul " + shielded.getHealth());
        }
        shielded.discard();
        helper.succeed();
    }

    /** Test C4. Her hall: a square floor whole about her post, a wall on each corner, and no way in shut. */
    @GameTest(template = "empty")
    public static void herHallHasFourCorners(GameTestHelper helper) {
        HuecoMundoPlan.Palace hall = HuecoMundoPlan.Palace.CIRUCCI;
        int y = HuecoMundoPlan.LEVEL_Y, walls = 0;
        for (BlockPos cell : BlockPos.betweenClosed(-98, y, 32, -71, y, 59)) {
            int x = cell.getX(), z = cell.getZ();
            double along = Math.abs(x + 0.5 + 84.0), across = Math.abs(z + 0.5 - 46.0);
            if (hall.at(x, y, z) != null) {
                walls++;
                helper.assertTrue(hall.at(x, y - 1, z) != null && Math.min(along, across) > 10.0, "a wall at " + x + ", " + z);
            }
            helper.assertTrue(Math.max(along, across) >= 10.0 || hall.at(x, y - 1, z) != null, "a gap in her floor");
        }
        helper.assertTrue(walls == 16, walls + " columns stand");
        helper.succeed();
    }
}
