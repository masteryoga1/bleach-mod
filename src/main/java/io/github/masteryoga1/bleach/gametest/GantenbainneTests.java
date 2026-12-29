package io.github.masteryoga1.bleach.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Gantenbainne;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of how Gantenbainne fights, sealed and with his arms as dragons, and of his hall in Tres Cifras. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GantenbainneTests extends NamedEspadaSupport {
    private GantenbainneTests() {
    }

    /** Test G1. Sealed, all three of his blows land on one who stands before him, and none on one who stepped aside. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heStrikesThreeTimes(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> strikesThreeTimes(helper));
    }

    private static void strikesThreeTimes(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.GANTENBAINNE.get(), Gantenbainne.CIENTOS);
        LivingEntity foe = MenosTests.husk(helper, 8, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        helper.assertTrue(Math.abs(body.getScale() * 1.8F - 2.0F) < 0.01F, "he is " + body.getScale() + " times as tall");
        helper.assertFalse(DordoniTests.struck(body, Gantenbainne.CIENTOS, foe, 1.0, 3.0, FormerEspada.LOCK_TICKS), "he turns after one");
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 2.0);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Gantenbainne.CIENTOS);
        goal.start();
        ticks(goal, Gantenbainne.CIENTOS.tell() - 1);
        for (int blow = 0; blow < 3; blow++) {
            foe.invulnerableTime = 0;
            float before = foe.getHealth();
            ticks(goal, 1);
            helper.assertTrue(foe.getHealth() < before, "blow " + blow + " missed");
            before = foe.getHealth();
            if (blow < 2) {
                ticks(goal, Gantenbainne.CIENTOS_EVERY - 1);
            }
            helper.assertTrue(foe.getHealth() == before, "he strikes between his blows");
        }
        goal.stop();
        helper.succeed();
    }

    private static void ticks(FormerEspada.ArtGoal goal, int count) {
        for (int i = 0; i < count; i++) {
            goal.tick();
        }
    }

    /** Test G2. His roar strikes one 13 off through another before it, not who stepped aside, and is not for one near. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisDragonsRoarFar(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> dragonsRoarFar(helper));
    }

    private static void dragonsRoarFar(GameTestHelper helper) {
        FormerEspada body = FormerEspadaTests.ready(helper, ModEntities.GANTENBAINNE.get(), Gantenbainne.RUGIDO);
        LivingEntity foe = MenosTests.husk(helper, 8, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        HarribelArtsTests.stand(foe, body.position(), 0.0, 0.0, 3.0);
        FormerEspadaTests.foe(body, foe);
        helper.assertTrue(!FormerEspadaTests.goal(body, Gantenbainne.RUGIDO).canUse()
                && FormerEspadaTests.goal(body, Gantenbainne.DIOS).canUse(), "near, he roars, or does not breathe fire");
        helper.assertFalse(DordoniTests.struck(body, Gantenbainne.RUGIDO, foe, 12.0, 2.0, FormerEspada.LOCK_TICKS), "it is not stepped from");
        helper.assertTrue(DordoniTests.struck(body, Gantenbainne.RUGIDO, foe, 12.0, 0.0, 1), "it misses one who stands");
        helper.succeed();
    }

    /**
     * Test G3. Struck of late, he shuts his plates: no blow from before them harms him and its soul is told to go round, one
     * from behind him does; and as they open both fists strike who still stands there. Unstruck, he never shuts them.
     */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisPlatesShutBeforeHim(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> platesShutBeforeHim(helper));
    }

    private static void platesShutBeforeHim(GameTestHelper helper) {
        Gantenbainne body = (Gantenbainne) FormerEspadaTests.ready(helper, ModEntities.GANTENBAINNE.get(), Gantenbainne.CAPARAZON);
        List<Component> told = new ArrayList<>();
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER,
                body.position().add(0.0, 0.0, 3.0), told);
        helper.getLevel().addFreshEntity(foe);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, foe));
        body.setTarget(foe);
        body.setLastHurtByMob(null);
        FormerEspada.ArtGoal goal = FormerEspadaTests.goal(body, Gantenbainne.CAPARAZON);
        helper.assertFalse(goal.canUse(), "unstruck, he hides");
        FormerEspadaTests.foe(body, foe);
        helper.assertTrue(goal.canUse(), "struck, he does not shut them");
        goal.start();
        ticks(goal, Gantenbainne.CAPARAZON.tell() - 1);
        helper.assertTrue(strike(body, foe, 3.0F), "they are shut as they are told");
        body.invulnerableTime = 0;
        ticks(goal, 2);
        helper.assertTrue(!strike(body, foe, 3.0F) && told.stream().anyMatch(line ->
                GateTests.says(line, "message.bleach.gantenbainne.shut", -1)), "a blow from the front gets in, or nobody is told");
        foe.setPos(body.position().add(0.0, 0.0, -2.0));
        ticks(goal, 5);
        helper.assertTrue(strike(body, foe, 3.0F), "he turns with who goes round him, or is covered behind");
        foe.setPos(body.position().add(0.0, 0.0, 3.0));
        float before = foe.getHealth();
        ticks(goal, Gantenbainne.SHUT - 7);
        helper.assertTrue(foe.getHealth() == before, "he strikes with his plates shut");
        ticks(goal, 2);
        body.invulnerableTime = 0;
        helper.assertTrue(foe.getHealth() < before && strike(body, foe, 3.0F), "they do not open with a blow, or stay shut");
        goal.stop();
        helper.succeed();
    }

    /** Test G4. His hall: a gate at either end, a terrace on either side with slabs up to it, and a clear floor between. */
    @GameTest(template = "empty")
    public static void hisHallHasTwoGates(GameTestHelper helper) {
        HuecoMundoPlan.Palace hall = HuecoMundoPlan.Palace.GANTENBAINNE;
        int y = HuecoMundoPlan.LEVEL_Y, pillars = 0, slabs = 0;
        for (BlockPos cell : BlockPos.betweenClosed(-35, y, 68, -8, y, 95)) {
            int x = cell.getX(), z = cell.getZ();
            double along = Math.abs(x + 0.5 + 21.0), across = Math.abs(z + 0.5 - 82.0);
            HuecoMundoPlan.Hall there = hall.at(x, y, z);
            helper.assertTrue(there == null || hall.at(x, y - 1, z) != null, "something at " + x + ", " + z + " stands on sand");
            helper.assertTrue(along > 12.0 || across > 8.0 || there == null && hall.at(x, y - 1, z) != null, "his floor is not clear");
            slabs += there == HuecoMundoPlan.Hall.SLAB ? 1 : 0;
            if (there != null && across < 8.0) {
                pillars++;
                helper.assertTrue(hall.at(x, y + 6, z) == HuecoMundoPlan.Hall.BONE, "a gate has no beam");
            }
        }
        helper.assertTrue(pillars == 4 && slabs == 48, pillars + " pillars and " + slabs + " slabs");
        helper.succeed();
    }
}
