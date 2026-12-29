package io.github.masteryoga1.bleach.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Dordoni;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of how Dordoni fights, and of his hall in Tres Cifras. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DordoniTests extends NamedEspadaSupport {
    private DordoniTests() {
    }

    /** Runs this art at the foe and has it step this far aside when this many ticks of its telling are left. */
    private static boolean struck(FormerEspada body, FormerEspada.Art art, LivingEntity foe, double off, double aside, int left) {
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, off);
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, art);
        goal.start();
        for (int i = 0; i < art.tell() + art.lasts(); i++) {
            if (i == art.tell() - left) {
                HarribelArtsTests.stand(foe, body.position(), aside, 0.0, off);
            }
            goal.tick();
        }
        goal.stop();
        return foe.getHealth() < foe.getMaxHealth();
    }

    /**
     * Test D1. The one bird strikes who stands 12 off, and who steps aside too soon, but not who steps two blocks aside once
     * its aim is locked; at one higher he looks up. The twin birds close in, so one who steps two blocks aside
     * is still caught from the side, one who steps five is not.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisBirdsAreSteppedAside(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> birdsAreSteppedAside(helper));
    }

    private static void birdsAreSteppedAside(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.DORDONI.get(), Dordoni.PICOTEAR);
        LivingEntity foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        helper.assertTrue(struck(body, Dordoni.PICOTEAR, foe, 12.0, 0.0, 1) && Math.abs(body.span() - 14.0F) < 0.6F,
                "it misses one who stands 12 off, or is drawn " + body.span() + " long");
        helper.assertTrue(struck(body, Dordoni.PICOTEAR, foe, 12.0, 2.0, 12), "its aim does not follow");
        helper.assertFalse(struck(body, Dordoni.PICOTEAR, foe, 12.0, 2.0, FormerEspada.LOCK_TICKS), "its aim is not locked");
        // One who stands higher is aimed up at, and a client is told so: his look does not level his gaze.
        HarribelArtsTests.stand(foe, body.position(), 0.0, 4.0, 6.0);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Dordoni.PICOTEAR);
        goal.start();
        goal.tick();
        body.getLookControl().tick();
        helper.assertTrue(body.getXRot() < -25.0F, "he looks " + body.getXRot() + " at one 4 over him");
        goal.stop();
        helper.assertTrue(struck(body, Dordoni.MELLIZOS, foe, 6.0, 2.0, FormerEspada.LOCK_TICKS), "the twins do not close in");
        helper.assertFalse(struck(body, Dordoni.MELLIZOS, foe, 4.0, 7.0, FormerEspada.LOCK_TICKS), "the twins come from all sides");
        helper.succeed();
    }

    /**
     * Test D2. Sealed, his kick throws him at a foe 6 off, off the ground; a shield takes it once, however long he flies; and
     * released he kicks so no more.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heLeapsAtAFoe(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> leapsAtAFoe(helper));
    }

    private static void leapsAtAFoe(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.DORDONI.get(), Dordoni.PATADA);
        LivingEntity foe = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        FormerEspadaTests.foe(body, foe);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Dordoni.PATADA);
        helper.assertTrue(goal.canUse() && !FormerEspadaTests.goal(body, Dordoni.PICOTEAR).canUse(), "sealed, he may not kick");
        goal.start();
        for (int i = 0; i < Dordoni.PATADA.tell(); i++) {
            goal.tick();
        }
        Vec3 way = body.getDeltaMovement();
        helper.assertTrue(way.z > 1.2 && way.y > 0.3 && Math.abs(way.x) < 0.01, "he leaps " + way);
        goal.stop();
        Player shielded = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                body.position().add(0.0, 0.0, 2.0), new ArrayList<>());
        shielded.setYRot(180.0F);
        shielded.setYHeadRot(180.0F);
        ItemStack shield = new ItemStack(Items.SHIELD);
        shielded.setItemInHand(InteractionHand.OFF_HAND, shield);
        helper.getLevel().addFreshEntity(shielded);
        shielded.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 8; i++) {
            shielded.tick();
        }
        FormerEspadaTests.foe(body, shielded);
        goal.start();
        for (int i = 0; i < Dordoni.PATADA.tell() + 3; i++) {
            goal.tick();
        }
        helper.assertTrue(shielded.isBlocking() && shielded.getHealth() == shielded.getMaxHealth() && shield.getDamageValue() == 10
                && body.harmed().contains(shielded), "his kick wore the shield by " + shield.getDamageValue());
        goal.stop();
        shielded.discard();
        body.release(0);
        helper.assertFalse(FormerEspadaTests.goal(body, Dordoni.PATADA).canUse(), "released, he would still kick");
        helper.succeed();
    }

    /**
     * Test D3. Released, his cyclones turn three arrows aside, telling who shot them, and not the fourth, and turn three
     * more once they have gathered; none while he strikes, and never a blade. Sealed, every arrow lands.
     */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void hisCyclonesTurnThreeArrows(GameTestHelper helper) {
        Dordoni body = (Dordoni) FormerEspadaTests.ready(helper, ModEntities.DORDONI.get(), Dordoni.PATADA);
        List<Component> told = new ArrayList<>();
        Player shooter = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                helper.absoluteVec(new Vec3(8.5, 2.0, 10.5)), told);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body));
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        DamageSource shot = helper.getLevel().damageSources().arrow(arrow, shooter);
        helper.assertTrue(strike(body, shot, 5.0F), "sealed, he turned an arrow");
        body.release(0);
        for (int i = 0; i < Dordoni.GUSTS; i++) {
            helper.assertFalse(strike(body, shot, 5.0F), "arrow " + i + " got through");
        }
        helper.assertTrue(strike(body, shot, 5.0F) && told.stream().anyMatch(line ->
                GateTests.says(line, "message.bleach.dordoni.spent", -1)), "the fourth was turned, or nobody was told: " + told);
        helper.runAfterDelay(Dordoni.GUST_REST + 5, () -> {
            helper.assertTrue(!strike(body, shot, 5.0F) && strike(body, shooter, 5.0F), "they did not gather, or turned a blade");
            body.show(Dordoni.PICOTEAR, false);
            helper.assertTrue(strike(body, shot, 5.0F), "he turned an arrow as he struck");
            helper.succeed();
        });
    }

    /** Test D4. His hall: a floor whole about his post, four pillars standing and four broken, none in the great tower. */
    @GameTest(template = "empty")
    public static void hisHallStandsHalfKickedDown(GameTestHelper helper) {
        HuecoMundoPlan.Palace hall = HuecoMundoPlan.Palace.DORDONI;
        int whole = 0, stumps = 0, y = HuecoMundoPlan.LEVEL_Y;
        for (BlockPos cell : BlockPos.betweenClosed(-64, y, 66, -37, y, 93)) {
            int x = cell.getX(), z = cell.getZ();
            boolean near = Math.hypot(x + 0.5 + 50.0, z + 0.5 - 80.0) < 11.0;
            if (hall.at(x, y, z) != null) {
                helper.assertTrue(hall.at(x, y - 1, z) != null, "a pillar at " + x + ", " + z + " stands on sand");
                if (hall.at(x, y + 5, z) != null) {
                    whole++;
                } else {
                    stumps++;
                }
            }
            helper.assertTrue(!near || hall.at(x, y, z) == null && hall.at(x, y - 1, z) != null, "his floor has a gap or a block");
        }
        helper.assertTrue(whole == 16 && stumps == 16, whole + " columns stand and " + stumps + " are broken");
        helper.succeed();
    }
}
