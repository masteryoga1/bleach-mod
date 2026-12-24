package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.TailGoal;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Ulquiorra's tail: whom it meets as it goes round him, and when it weighs each. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TailTests extends NamedEspadaSupport {
    /** 3 off him: at his left, before him, at his right and behind him, as he faces south; so in the order it comes round. */
    private static final List<Vec3> ROUND = List.of(new Vec3(3.0, 0.0, 0.0), new Vec3(0.0, 0.0, 3.0),
            new Vec3(-3.0, 0.0, 0.0), new Vec3(0.0, 0.0, -3.0));

    private TailTests() {
    }

    /** How high a common jump begun on this tick has a soul on that one: up by 0.42, then 0.08 less and 0.98 of it a tick. */
    private static double leapt(int begun, int tick) {
        double up = 0.0, pace = 0.42;
        for (int at = begun; at <= tick; at++) {
            up = Math.max(0.0, up + pace);
            pace = (pace - 0.08) * 0.98;
        }
        return up;
    }

    /**
     * Whether his tail, drawn back and gone round, strikes this husk, so far off him and, on each tick of his art, so high
     * over his feet: once, for 10 less its armour, and thrown nowhere.
     */
    private static boolean meets(GameTestHelper helper, Ulquiorra his, Husk near, Vec3 off, IntToDoubleFunction up) {
        Goal tail = YammyFistTests.goal(his, TailGoal.class);
        near.setHealth(near.getMaxHealth());
        near.setDeltaMovement(Vec3.ZERO);
        tail.start();
        for (int tick = 0; tick < 30; tick++) {
            near.setPos(his.position().add(off).add(0.0, up.applyAsDouble(tick), 0.0));
            near.invulnerableTime = 0;
            tail.tick();
        }
        float lost = near.getMaxHealth() - near.getHealth();
        DamageSource source = near.getLastDamageSource();
        helper.assertTrue(!his.windingUp() && near.getDeltaMovement().equals(Vec3.ZERO) && (lost == 0.0F
                || lost > 9.0F && lost <= 10.0F && source != null && source.is(TailGoal.DAMAGE)),
                "one " + off + " off lost " + lost + " and flies " + near.getDeltaMovement() + ", or his tail is out yet");
        return lost > 0.0F;
    }

    /**
     * Test W1. He may begin in his Segunda Etapa, not in Murciélago, at a foe 4.9 off, not 5.1, nor 1.5 over him. On the
     * floor, or 0.4 up, a husk 3 off is struck on each side of him, and one 4.7 off; one 0.6 up, 4.9 off or behind a block of
     * stone is spared. A leap begun 5 ticks before it comes, or 1, clears it on every side; one begun 6 before is down too
     * soon behind him, one begun as it comes is too late at his left, and one begun as it is drawn back clears nothing. A
     * shield raised to him stops it; raised away from him it does not. Kills: a leap weighed as it is drawn back, or for all
     * at once; no leap; an arc; a longer round; one struck twice or thrown; a tail in the wrong form; another reach or harm;
     * a wall or a shield ignored.
     */
    @GameTest(template = "field", batch = "ulquiorra", timeoutTicks = 40)
    public static void hisTailSparesWhoLeaps(GameTestHelper helper) {
        SekkisekiTests.Restore built = SekkisekiTests.Restore.on(helper);
        Husk near = MenosTests.husk(helper, 8, 11);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 900.0F, near.position(),
                new ArrayList<>());
        Ulquiorra his = DiveTests.his(helper, 8, 8, foe, near);
        his.setNoAi(true);
        Goal tail = YammyFistTests.goal(his, TailGoal.class);
        his.release(0);
        helper.assertFalse(tail.canUse(), "in Murciélago he has a tail");
        his.release(0);
        for (double[] at : new double[][] {{5.1, 0.0}, {4.0, 1.5}, {4.9, 0.0}}) {
            foe.setPos(his.position().add(0.0, at[1], at[0]));
            helper.assertTrue(tail.canUse() == (at[0] == 4.9), "he is wrong at a foe " + at[0] + " off, " + at[1] + " up");
        }
        for (Vec3 side : ROUND) {
            helper.assertTrue(meets(helper, his, near, side, tick -> 0.0) && meets(helper, his, near, side, tick -> 0.4)
                    && !meets(helper, his, near, side, tick -> 0.6), "it is wrong at one who stands " + side + " off");
        }
        helper.assertTrue(meets(helper, his, near, new Vec3(0.0, 0.0, -4.7), tick -> 0.0)
                && !meets(helper, his, near, new Vec3(0.0, 0.0, -4.9), tick -> 0.0), "it reaches too far or not far enough");
        // On which tick of his art, the first being 0, a leap is begun, and on how many sides it clears it: it comes on 13.
        for (int[] leap : new int[][] {{0, 0}, {7, 3}, {8, 4}, {12, 4}, {13, 3}}) {
            long clear = ROUND.stream().filter(side -> !meets(helper, his, near, side, tick -> leapt(leap[0], tick))).count();
            helper.assertTrue(clear == leap[1], "a leap on tick " + leap[0] + " clears it on " + clear + " sides");
        }
        built.fill(7, 2, 7, 9, 2, 7, Blocks.STONE);
        helper.assertFalse(meets(helper, his, near, ROUND.get(3), tick -> 0.0), "it goes through stone");
        near.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        GrimmjowKitTests.face(near, 180.0F);
        near.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(near.isBlocking() && !meets(helper, his, near, ROUND.get(1), tick -> 0.0),
                    "a shield raised to him does not stop it, or none is raised");
            GrimmjowKitTests.face(near, 0.0F);
            helper.assertTrue(near.isBlocking() && meets(helper, his, near, ROUND.get(1), tick -> 0.0),
                    "a shield raised away from him stops it, or none is raised");
            helper.succeed();
        });
    }
}
