package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.StampGoal;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.YammyFistGoal;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Bala;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what answers a soul under Ira and one who stands off from him: his stamp, and the Bala he throws. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class StampTests extends NamedEspadaSupport {
    private StampTests() {
    }

    /** Goes on with this art so often, and asserts that he does this then, and has harmed neither of these. */
    private static void on(GameTestHelper helper, Yammy his, Goal art, int ticks, byte act, LivingEntity one,
                           LivingEntity other) {
        IntStream.range(0, ticks).forEach(i -> art.tick());
        float harm = YammyFistTests.lost(one) + YammyFistTests.lost(other);
        helper.assertTrue(his.act() == act && harm == 0.0F, ticks + " ticks on he does " + his.act() + ", not " + act
                + ", or did " + harm + " to who is spared");
    }

    /** Asserts that his stamp did this one its 12, less its armour, and throws it straight up: under 2 blocks, below 0.54. */
    private static void stamped(GameTestHelper helper, LivingEntity foe, String where) {
        var source = foe.getLastDamageSource();
        Vec3 thrown = foe.getDeltaMovement();
        float harm = YammyFistTests.lost(foe);
        helper.assertTrue(source != null && source.is(Yammy.STAMP_DAMAGE) && harm > 11.5F && harm <= 12.0F
                && thrown.y > 0.45 && thrown.y < 0.54 && thrown.horizontalDistance() < 1.0E-6, "his stamp did " + harm
                + " to one " + where + ", by " + source + ", thrown " + thrown);
    }

    /**
     * Test Y11. The man does not stamp. Ira may at a foe 4.8 off, not 5.2, in the air 5.8, not 6.2, and 9.5 up, not 10.5. He
     * does so before his fist, dust 6 about him from the first tick. On the 40th he strikes one 5.8 off, not one 6.2. A blow
     * while his fist sticks and two as he rears put him on his back before the 40th, and nobody is struck. Angry, he rears
     * as long, three leave him up, and he strikes one at his middle and one 9 up. Kills: the man's stamp; another reach,
     * ring, tell or harm; his fist first; a push across; blows not counted, counted afresh or angry; one that lands as he
     * falls; a tell his anger shortens; one along the floor alone. Under open sky, for the field's roof hides the highest.
     */
    @GameTest(template = "field", timeoutTicks = 300, skyAccess = true)
    public static void theStampSparesWhoRunsOrTipsHim(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 11), near = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, near));
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 15.0, 15.0);
        striker.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 3_000.0F));
        Vec3 stood = his.position();
        Goal fist = YammyFistTests.goal(his, YammyFistGoal.class);
        WrappedGoal stamp = his.goalSelector.getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof StampGoal)
                .findFirst().orElseThrow();
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        YammyFistTests.stand(foe, stood, 0.0, 3.0);
        helper.assertTrue(fist.canUse() && !stamp.canUse(), "the man has no fist, or stamps");
        his.release(0);
        helper.startSequence().thenExecuteAfter(2, () -> {
            for (double[] at : new double[][] {{5.2, 0}, {4.8, 0}, {6.2, 5}, {5.8, 5}, {3, 10.5}, {3, 9.5}, {3, 0}}) {
                YammyFistTests.stand(foe, stood.add(0.0, at[1], 0.0), 0.0, at[0]);
                helper.assertTrue(stamp.canUse() == (at[0] < (at[1] == 5.0 ? 6.0 : 5.0) && at[1] < 10.0), "at a foe "
                        + at[0] + " off and " + at[1] + " up he may stamp: " + stamp.canUse());
            }
            helper.assertTrue(fist.canUse(), "at a foe 3 off his fist may not begin, so that nothing comes before it");
            TestPlayers.watchEffects(striker);
            his.goalSelector.tick();
            var motes = GranReyCeroTests.dust(TestPlayers.takeEffects(striker));
            helper.assertTrue(motes.size() == 48 && motes.stream().allMatch(at -> Math.abs(at.subtract(stood)
                    .horizontalDistance() - 6.0) < 0.05), "about " + stood + " his ring is " + motes);
            on(helper, his, stamp, 38, Yammy.STAMP, foe, near);
            his.setLastHurtByMob(near);
            YammyFistTests.stand(foe, stood, 5.8, 0.0);
            YammyFistTests.stand(near, stood, -6.2, 0.0);
            on(helper, his, stamp, 1, Yammy.NOTHING, near, near);
            stamped(helper, foe, "5.8 off");
            stamp.stop();
            his.setAct(Yammy.DRIVEN, stood.add(0.0, 0.0, 4.0));
            strike(his, striker, 40.0F);
            YammyFistTests.stand(foe, stood, 0.0, 0.0);
            stamp.start();
            strike(his, striker, 40.0F);
            on(helper, his, stamp, 39, Yammy.STAMP, foe, near);
            KidoTests.withConfig(BleachConfig.YAMMY_DOWN_TICKS, 10, () -> strike(his, striker, 40.0F));
            helper.assertFalse(stamp.isRunning(), "on his back he stamps yet");
            on(helper, his, stamp, 1, Yammy.DOWN, foe, near);
        }).thenExecuteAfter(10, () -> {
            stamp.start();
            IntStream.range(0, 3).forEach(i -> strike(his, striker, 40.0F));
            his.setLastHurtByMob(near);
            YammyFistTests.stand(foe, stood, 0.0, 0.0);
            YammyFistTests.stand(near, stood.add(0.0, 9.0, 0.0), 3.0, 0.0);
            on(helper, his, stamp, 39, Yammy.STAMP, foe, near);
            stamp.tick();
            stamped(helper, foe, "at his middle");
            stamped(helper, near, "9 up");
        }).thenSucceed();
    }

    /**
     * Tells his Bala at this foe, then stands it 2.7 to one side of the ring's middle and the other 2.3 to the other. Asserts
     * that on the 24th tick he throws it, spares that foe and is free, and that it did the other this much, less its armour,
     * and came this far from him or a little less.
     */
    private static void thrown(GameTestHelper helper, Yammy his, LivingEntity foe, LivingEntity near, float harm,
                               double far) {
        Goal fist = YammyFistTests.goal(his, YammyFistGoal.class);
        Vec3 stood = his.position(), place = stood.add(12.0, 0.0, 0.0);
        YammyFistTests.stand(foe, place, 0.0, 0.0);
        fist.start();
        on(helper, his, fist, 23, Yammy.THROWN, foe, foe);
        helper.assertTrue(his.ring() != null && his.ring().distanceTo(place) < 0.05, "his ring is at " + his.ring());
        YammyFistTests.stand(foe, place, 0.0, 2.7);
        YammyFistTests.stand(near, place, 0.0, -2.3);
        on(helper, his, fist, 1, Yammy.NOTHING, foe, foe);
        CeroBeam line = helper.getLevel().getEntitiesOfClass(CeroBeam.class, helper.getBounds()).get(0);
        double ends = line.getX() + line.reach().x - stood.x;
        line.discard();
        float did = YammyFistTests.lost(near);
        helper.assertTrue(did >= 0.95F * harm && did <= harm && ends > far - 0.6 && ends < far + 0.01 && line.colour()
                == Bala.COLOUR && !fist.canContinueToUse(), "it did " + did + ", not " + harm + ", and came to " + ends);
    }

    /**
     * Test Y12. As Ira his Cero is half as wide again as the man's, and black at heart. At a foe 6 off he tells his fist, at
     * one 12 off, where the man does nothing, a Bala, to a ring where it stood. It does 10 to one 2.3 from there, none to one
     * 2.7, and he is free. The Dankū of a soul of 4,000 stops it and stands, one of 500 shatters; stone stops it, whole.
     * Kills: the man's Cero on Ira, or Ira's on him; a Bala at his feet, or the man's; a fist at 12; a ring that follows;
     * another ring, harm or tell; a fist that sticks; a Bala no wall stops, or every one; a broken block.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void farFromHimHisBalaComesToTheRing(GameTestHelper helper) {
        Yammy his = espadaWithGoals(helper, ModEntities.YAMMY.get(), 3, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 15, 8), near = MenosTests.husk(helper, 15, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe, near));
        Goal fist = YammyFistTests.goal(his, YammyFistGoal.class);
        CeroBeam.Spec man = his.ceroSpec();
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        helper.assertFalse(fist.canUse(), "at a foe 12 off the man begins something");
        his.release(0);
        helper.startSequence().thenExecuteAfter(2, () -> {
            CeroBeam.Spec dark = his.ceroSpec();
            helper.assertTrue(dark.radius() == 1.5F * man.radius() && dark.chargeTicks() == man.chargeTicks()
                    && CeroBeam.core(dark.colour()) == CeroBeam.BLACK_CORE && CeroBeam.core(man.colour()) == CeroBeam.HOT_CORE
                    && dark.colour() != CeroBeam.OSCURAS_EDGE, "his Cero is " + dark + ", the man's " + man);
            helper.assertTrue(fist.canUse(), "at a foe 12 off he throws no Bala");
            YammyFistTests.stand(foe, his.position(), 6.0, 0.0);
            fist.start();
            on(helper, his, fist, 0, Yammy.FIST, foe, near);
            fist.stop();
            his.setLastHurtByMob(near);
            thrown(helper, his, foe, near, 10.0F, 12.0);
            DankuWall wall = CeroOscurasTests.wall(helper, 4_000.0F);
            wall.setPos(his.position().add(9.0, 0.0, 0.0));
            thrown(helper, his, foe, near, 0.0F, 9.0);
            helper.assertTrue(wall.standing(), "his Bala broke the Dankū of 4,000");
            wall.discard();
            wall = CeroOscurasTests.wall(helper, 500.0F);
            wall.setPos(his.position().add(9.0, 0.0, 0.0));
            thrown(helper, his, foe, near, 10.0F, 12.0);
            helper.assertTrue(wall.isRemoved(), "the Dankū of 500 stands");
            SekkisekiTests.Restore.on(helper).fill(10, 2, 4, 10, 6, 12, Blocks.STONE);
            thrown(helper, his, foe, near, 0.0F, 6.5);
            helper.assertTrue(!helper.getBlockState(new BlockPos(15, 1, 8)).isAir() && BlockPos.betweenClosedStream(10, 2, 4,
                    10, 6, 12).allMatch(at -> helper.getBlockState(at).is(Blocks.STONE)), "a block broke");
        }).thenSucceed();
    }
}
