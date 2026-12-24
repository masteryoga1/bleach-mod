package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Nnoitra's arms, released: how one is cut and comes back, and when the two he hid come out. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NnoitraArmTests extends NamedEspadaSupport {
    private NnoitraArmTests() {
    }

    /** The blow of a soul this far to his left as he faces south, out of his reach and strong enough that all of it lands. */
    private static DamageSource blow(GameTestHelper helper, Nnoitra his, double left) {
        Player striker = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 800.0F,
                his.position().add(left, 0.0, 3.0), new ArrayList<>());
        return striker.damageSources().playerAttack(striker);
    }

    /** The arms he has, by their places in the table: the upper right 0, then left, the lower two and the hidden two. */
    private static List<Integer> arms(Nnoitra his) {
        return IntStream.range(0, 6).filter(i -> his.has(Nnoitra.Arm.values()[i])).boxed().toList();
    }

    /** Strikes him so, and after it he has these arms. */
    private static void leaves(GameTestHelper helper, Nnoitra his, DamageSource blow, Integer... arms) {
        helper.assertTrue(strike(his, blow, 10.0F) && arms(his).equals(List.of(arms)),
                "a blow never landed, or he has " + arms(his) + " after it, not " + List.of(arms));
    }

    /**
     * Test A1. Before he raises them a blow takes no arm. Then, all up, nor does one his pause swallows, nor thorns, nor any
     * with {@code nnoitra_arm_seconds} at 0; a soul's from his right takes the upper right and its next none, another's art
     * from his left the upper left. His foe misses the first two strokes and the third hurts it. A third soul then takes none
     * on his right, where none is up, but the last on his left, whose stroke never comes. His last is never taken. With both
     * his right ones gone his left sweeps. Kills: a cut at any time, or by a refused blow; the wrong side; two for one soul;
     * a stroke without its arm; an art ended by a missing one; a fallen arm cut, or his last; a sweep by an arm not there.
     */
    @GameTest(template = "field", timeoutTicks = 70)
    public static void aBlowTakesAnArmAndItsStroke(GameTestHelper helper) {
        ScythesTests.Stand stand = ScythesTests.Stand.of(helper, 8);
        Nnoitra his = stand.his();
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, stand.foe()));
        DamageSource right = blow(helper, his, -6.0), third = blow(helper, his, -6.0);
        his.release(0);
        leaves(helper, his, right, 0, 1, 2, 3);
        his.setLastHurtByMob(stand.foe());
        int[] tick = {0};
        helper.startSequence().thenExecuteFor(50, () -> {
            stand.tick(helper, ++tick[0]);
            if (tick[0] == 1) {
                helper.assertTrue(his.raises(Nnoitra.Arm.UPPER_RIGHT) && !his.hurt(right, 10.0F), "none is up, or a blow in"
                        + " his pause landed");
                leaves(helper, his, his.damageSources().thorns(right.getEntity()), 0, 1, 2, 3);
                KidoTests.withConfig(BleachConfig.NNOITRA_ARM_SECONDS, 0, () -> leaves(helper, his, right, 0, 1, 2, 3));
                leaves(helper, his, right, 1, 2, 3);
                leaves(helper, his, right, 1, 2, 3);
                Player left = (Player) blow(helper, his, 6.0).getEntity();
                leaves(helper, his, left.damageSources().indirectMagic(left, left), 2, 3);
            } else if (tick[0] == 45) {
                leaves(helper, his, third, 2, 3);
                third.getEntity().setPos(his.position().add(6.0, 0.0, 3.0));
                leaves(helper, his, third, 2);
            }
        }).thenExecute(() -> {
            helper.assertTrue(stand.hurt().equals(List.of(40)), "his foe was hurt on " + stand.hurt());
            his.setWinds(Nnoitra.SCYTHES);
            leaves(helper, his, right, 2);
            his.setWinds(Nnoitra.SWEEP);
            boolean by = his.raisesArm(true) && !his.raisesArm(false);
            his.setArms(0b101);
            helper.assertTrue(by && his.raisesArm(false) && !his.raisesArm(true), "he sweeps with an arm he has not");
        }).thenSucceed();
    }

    /**
     * Test A2. Cut on ticks 1 and 11 for 2 seconds, not their 10, his upper right arm and his upper left are each gone 40
     * ticks. Cut again by the same soul at his next strokes, for 1 second, the right one is not back while his scythes are
     * up, and is once they are down. Kills: one clock for all; an arm gone for good, or back too soon; a soul cutting once.
     */
    @GameTest(template = "field", timeoutTicks = 110)
    public static void hisArmsGrowAgain(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 7);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        DamageSource right = blow(helper, his, -6.0), left = blow(helper, his, 6.0);
        helper.assertTrue(BleachConfig.NNOITRA_ARM_SECONDS.getDefault() == 10, "an arm's seconds are not 10");
        his.release(0);
        int[] tick = {0}, gone = {0, 0};
        helper.startSequence().thenExecuteFor(90, () -> {
            int now = ++tick[0];
            if (now == 1 || now == 11 || now == 60) {
                his.setWinds(Nnoitra.SCYTHES);
                KidoTests.withConfig(BleachConfig.NNOITRA_ARM_SECONDS, now == 60 ? 1 : 2, () -> helper.assertTrue(
                        strike(his, now == 11 ? left : right, 10.0F) && !arms(his).contains(now == 11 ? 1 : 0), "no cut"));
            }
            gone[0] += arms(his).contains(0) ? 0 : 1;
            gone[1] += arms(his).contains(1) ? 0 : 1;
            helper.assertTrue(now != 59 || Math.abs(gone[0] - 40) < 2 && Math.abs(gone[1] - 40) < 2,
                    "his arms were gone " + gone[0] + " and " + gone[1] + " ticks, not 40");
            helper.assertTrue(now != 85 || arms(his).equals(List.of(1, 2, 3)), "among his strokes he has " + arms(his));
            if (now < 60 || now == 85) {
                his.setWinds(Nnoitra.NOTHING);
            }
        }).thenExecute(() -> helper.assertTrue(arms(his).equals(List.of(0, 1, 2, 3)), "at last he has " + arms(his)))
                .thenSucceed();
    }

    /**
     * Test A3. Over four tenths of his health, or under it with his scythes up, he has the arms he had. Under it with none up
     * he has six, the one cut back, no health more and no art for 2 seconds, and his line is heard. Healed, cut and brought
     * under it again he is still short of that arm. Then a foe before him is hurt by all strokes but that arm's, one behind
     * him by the third and fourth, behind his right shoulder by the third, straight to his left by the second and by one of
     * the two fourth. He falls at a tenth. Kills: a heal; a stage that ends his strokes, comes twice or lets an art begin;
     * the hidden pair out before it, on the wrong side or in another turn.
     */
    @GameTest(template = "field", timeoutTicks = 130)
    public static void sixArmsOnce(GameTestHelper helper) {
        List<Vec3> spots = List.of(new Vec3(0.0, 0.0, 3.0), new Vec3(0.0, 0.0, -2.0), new Vec3(-3.0, 0.0, -1.3),
                new Vec3(3.0, 0.0, 0.0));
        List<List<Integer>> due = List.of(List.of(30, 40, 50), List.of(40, 50), List.of(40), List.of(30, 50));
        List<ScythesTests.Stand> stands = spots.stream().map(spot -> ScythesTests.Stand.of(helper, 8)).toList();
        Nnoitra first = stands.getFirst().his();
        GrimmjowFallTests.Ends.atEnd(helper, () -> stands.forEach(stand -> sweep(helper, stand.his(), stand.foe())));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 1.5, 13.5);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 800.0F));
        DamageSource blow = soul.damageSources().playerAttack(soul);
        stands.forEach(stand -> stand.his().release(0));
        float whole = first.getMaxHealth(), under = whole * 0.39F;
        helper.assertTrue(first.mayArt(stands.getFirst().foe()), "released, he may begin no art");
        first.setWinds(Nnoitra.SCYTHES);
        leaves(helper, first, blow, 1, 2, 3);
        stands.forEach(stand -> stand.his().setHealth(stand.his() == first ? under : whole * 0.41F));
        int[] tick = {0};
        helper.startSequence().thenExecuteAfter(3, () -> stands.forEach(stand -> {
            helper.assertTrue(arms(stand.his()).size() == (stand.his() == first ? 3 : 4), "too soon " + arms(stand.his()));
            stand.his().setWinds(Nnoitra.NOTHING);
            stand.his().setHealth(under);
        })).thenExecuteAfter(2, () -> {
            stands.forEach(stand -> {
                stand.his().setLastHurtByMob(stand.foe());
                helper.assertTrue(arms(stand.his()).size() == 6 && stand.his().getHealth() == under
                        && !stand.his().mayArt(stand.foe()), "under it he has " + arms(stand.his()) + " and "
                        + stand.his().getHealth() + " health, not " + under + ", or may begin an art");
            });
            first.setHealth(whole);
            first.setWinds(Nnoitra.SCYTHES);
            leaves(helper, first, blow, 1, 2, 3, 4, 5);
            first.setWinds(Nnoitra.NOTHING);
            first.setHealth(under);
            first.setLastHurtByMob(stands.getFirst().foe());
        }).thenIdle(40).thenExecuteFor(50, () -> {
            tick[0]++;
            for (int i = 0; i < stands.size(); i++) {
                stands.get(i).tick(helper, tick[0]);
                if (tick[0] == 1) {
                    stands.get(i).foe().setPos(first.position().add(spots.get(i)));
                }
            }
        }).thenExecute(() -> {
            List<List<Integer>> hurt = stands.stream().map(ScythesTests.Stand::hurt).toList();
            helper.assertTrue(hurt.equals(due) && said(TestPlayers.chat(soul), first.line("six")) == 1,
                    "from " + spots + " they were hurt on " + hurt + ", or his line was not heard once");
            first.setHealth(first.floor() + 1.0F);
            helper.assertTrue(strike(first, soul, FELLING) && first.isBeaten()
                    && Math.abs(first.getHealth() - whole * 0.1F) < 1.0E-3, "he is not beaten at " + first.getHealth());
        }).thenSucceed();
    }
}
