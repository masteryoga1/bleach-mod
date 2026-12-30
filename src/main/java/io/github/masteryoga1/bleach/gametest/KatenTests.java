package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShikaiEvents.GatherResult;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Katen Kyōkotsu's games, played by a mock whose ticks and steps are given it one by one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KatenTests {
    private KatenTests() {
    }

    /** The key's answer, whole, sneaking as said, and what it cost him, in tenths. */
    private static List<Object> press(Player his, boolean sneaks) {
        SoulData data = SoulLogic.get(his);
        data.setReiryoku(data.maxReiryoku());
        his.setShiftKeyDown(sneaks);
        GatherResult result = ShikaiEvents.gather(his);
        his.setShiftKeyDown(false);
        return List.of(result, Math.round(10.0F * (data.maxReiryoku() - data.reiryoku())));
    }

    /** Turns him, who looks east, up or down to the middle of this one. */
    private static void looksAt(Player his, Husk foe) {
        Vec3 way = foe.getBoundingBox().getCenter().subtract(his.getEyePosition());
        his.setXRot((float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
        his.xRotO = his.getXRot();
    }

    /** Each tick, counted from the press, in which one of these lost something, with what each did, in tenths; he goes as he is pushed. */
    private static List<String> run(GameTestHelper helper, Player his, int first, int last, List<Husk> foes) {
        long now = helper.getLevel().getGameTime();
        List<String> log = new ArrayList<>();
        for (int tick = first; tick <= last; tick++) {
            ShikaiEvents.tickArt(helper.getLevel(), his, SoulLogic.get(his), now + tick);
            his.setPos(his.position().add(his.getDeltaMovement()));
            List<Integer> lost = foes.stream().map(WhirlTests::lost).toList();
            if (lost.stream().anyMatch(each -> each != 0)) {
                log.add(tick + "=" + lost);
            }
        }
        return log;
    }

    /**
     * The top runs up a step to the first husk in its way, stands there and cuts it four times, and the one beside it, but
     * not one further on; it holds them, and throws an arrow off. It costs 6%, and there is no other while it spins. Kills:
     * one that runs through, or stops at a step; a cut each tick; one that holds nobody or lets arrows by.
     */
    @GameTest(template = "field")
    public static void theTopShutsThemIn(GameTestHelper helper) {
        for (int x = 4; x < 16; x++) {
            for (int z = 6; z < 11; z++) {
                helper.setBlock(x, 2, z, Blocks.STONE);
            }
        }
        List<Husk> foes = List.of(WhirlTests.husk(helper, 8.0, 8.0), WhirlTests.husk(helper, 8.0, 9.2),
                WhirlTests.husk(helper, 12.0, 8.0));
        foes.forEach(foe -> foe.setPos(foe.position().add(0.0, 1.0, 0.0)));
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, 1.5);
        GrimmjowKitTests.face(his, -90.0F);
        List<Object> log = new ArrayList<>(List.of(press(his, false), run(helper, his, 0, 6, foes)));
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        arrow.setPos(foes.getFirst().position().add(1.0, 1.0, 0.0));
        arrow.setDeltaMovement(-1.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(arrow);
        log.addAll(List.of(press(his, false).getFirst(), run(helper, his, 7, 60, foes), arrow.getDeltaMovement().x > 0.0,
                foes.stream().map(foe -> foe.hasEffect(ModEffects.BAKUDO_HELD)).toList(), press(his, false).getFirst()));
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.GATHERING, 306), List.of("5=[91, 91, 0]"),
                GatherResult.COOLDOWN, List.of("16=[91, 91, 0]", "27=[91, 91, 0]", "38=[91, 91, 0]"), true,
                List.of(true, true, false), GatherResult.COOLDOWN)), "the top gave " + log);
        helper.succeed();
    }

    /**
     * From 3 blocks over the husk he looks at, he comes down on it for 0.8 and 0.25 a block, and on one beside it for half,
     * and has not fallen; from 7 it is 2 at the most. Shadow tag on the way ends the leap. Kills: one that is as hard from anywhere, or has no end; one that
     * strikes from up there, or hurts him.
     */
    @GameTest(template = "field")
    public static void theHigherOneComesDown(GameTestHelper helper) {
        List<Object> log = new ArrayList<>();
        for (double up : List.of(3.0, 7.0)) {
            List<Husk> foes = List.of(WhirlTests.husk(helper, 7.0, 8.0), WhirlTests.husk(helper, 7.0, 9.6));
            Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, 2.0);
            his.setPos(his.position().add(0.0, up, 0.0));
            his.setOnGround(false);
            his.fallDistance = 5.0F;
            looksAt(his, foes.getFirst());
            log.addAll(List.of(press(his, false).getFirst(), run(helper, his, 0, 10, foes), his.fallDistance,
                    his.position().distanceTo(foes.getFirst().position()) < 2.0));
            foes.forEach(Husk::discard);
        }
        Husk under = WhirlTests.husk(helper, 7.0, 8.0), aside = WhirlTests.husk(helper, 9.0, 8.0);
        aside.setPos(aside.position().add(0.0, 2.0, 0.0));
        aside.yBodyRot = 90.0F;
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, 2.0);
        his.setPos(his.position().add(0.0, 2.5, 0.0));
        his.setOnGround(false);
        looksAt(his, under);
        log.addAll(List.of(press(his, false).getFirst(), run(helper, his, 0, 0, List.of(under, aside))));
        looksAt(his, aside);
        log.addAll(List.of(press(his, true).getFirst(), run(helper, his, 1, 30, List.of(under, aside)),
                his.position().distanceTo(aside.position()) < 3.0));
        GatherResult yes = GatherResult.GATHERING;
        helper.assertTrue(log.equals(List.of(yes, List.of("3=[404, 202]"), 0.0F, true, yes, List.of("4=[521, 261]"), 0.0F, true,
                yes, List.of(), yes, List.of("1=[0, 313]"), true)),
                "the leap gave " + log);
        helper.succeed();
    }

    /**
     * He is out of the husk's shadow at its back, and stabs it, for 8%, and the top may spin meanwhile; not again for 8
     * seconds, not of one that floats 5 blocks up, and not with nobody looked at. With a wall at its back he comes up beside
     * it. Kills: a stab from where he was; one that waits on the top; a shadow with no ground; a wall he is put into.
     */
    @GameTest(template = "field")
    public static void heStepsOutOfItsShadow(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 9.0, 8.0), floats = WhirlTests.husk(helper, 6.0, 8.0);
        floats.setPos(floats.position().add(0.0, 5.0, 0.0));
        List<Object> log = new ArrayList<>();
        for (boolean walled : List.of(false, true)) {
            Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, 1.5);
            foe.setYRot(90.0F);
            foe.yBodyRot = 90.0F;
            if (walled) {
                helper.setBlock(new BlockPos(10, 2, 8), Blocks.STONE);
                helper.setBlock(new BlockPos(10, 3, 8), Blocks.STONE);
            } else {
                GrimmjowKitTests.face(his, 90.0F);
                log.add(press(his, true));
                GrimmjowKitTests.face(his, -90.0F);
                looksAt(his, floats);
                log.add(press(his, true));
                GrimmjowKitTests.face(his, -90.0F);
                log.add(press(his, false).getFirst());
            }
            log.addAll(List.of(press(his, true), WhirlTests.lost(foe)));
            Vec3 at = his.position().subtract(foe.position());
            log.addAll(List.of(at.x > 0.9, Math.abs(at.z) > 0.9, press(his, true).getFirst()));
        }
        GatherResult yes = GatherResult.GATHERING, wait = GatherResult.COOLDOWN;
        helper.assertTrue(log.equals(List.of(List.of(GatherResult.NOBODY, 0), List.of(GatherResult.NO_SHADOW, 0), yes,
                List.of(yes, 408), 313, true, false, wait, List.of(yes, 408), 313, false, true, wait)),
                "the shadow gave " + log);
        helper.succeed();
    }

    /** With a pane at its back and at both sides, or lava, he has no way out of its shadow; and held fast he neither sinks nor leaps. */
    @GameTest(template = "field")
    public static void noShadowLeadsThroughGlass(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 9.5, 8.5);
        foe.setYRot(90.0F);
        foe.yBodyRot = 90.0F;
        for (BlockPos at : List.of(new BlockPos(10, 2, 8), new BlockPos(9, 2, 7), new BlockPos(9, 2, 9))) {
            helper.setBlock(at, Blocks.IRON_BARS);
            helper.setBlock(at.above(), Blocks.IRON_BARS);
        }
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, 2.0);
        his.setPos(his.position().add(0.0, 0.0, 0.5));
        List<Object> log = new ArrayList<>(List.of(press(his, true).getFirst()));
        foe.setPos(foe.position().add(-3.0, 0.0, 0.0));
        his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 100));
        log.add(press(his, true).getFirst());
        his.setPos(his.position().add(0.0, 4.0, 0.0));
        looksAt(his, foe);
        log.add(press(his, false).getFirst());
        his.removeEffect(ModEffects.BAKUDO_HELD);
        his.setPos(his.position().add(0.0, -4.0, 0.0));
        BlockPos behind = helper.absolutePos(new BlockPos(7, 2, 8));
        List<BlockPos> about = List.of(behind, behind.offset(-1, 0, 1), behind.offset(-1, 0, -1));
        about.forEach(at -> helper.getLevel().setBlock(at, Blocks.LAVA.defaultBlockState(), 2));
        GrimmjowKitTests.face(his, -90.0F);
        log.add(press(his, true).getFirst());
        about.forEach(at -> helper.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2));
        GrimmjowKitTests.face(his, -90.0F);
        log.add(press(his, true).getFirst());
        helper.assertTrue(log.equals(List.of(GatherResult.NO_SHADOW, GatherResult.HELD, GatherResult.HELD,
                GatherResult.NO_SHADOW, GatherResult.GATHERING)), "the bars gave " + log);
        helper.succeed();
    }

    /** In a shut room with no light there is no shadow to step out of; with a torch in it there is. */
    @GameTest(template = "field")
    public static void thereAreNoShadowsInTheDark(GameTestHelper helper) {
        for (BlockPos at : BlockPos.betweenClosed(1, 2, 5, 10, 6, 11)) {
            if (at.getX() == 1 || at.getX() == 10 || at.getY() == 6 || at.getZ() == 5 || at.getZ() == 11) {
                helper.setBlock(at, Blocks.STONE);
            }
        }
        Husk foe = WhirlTests.husk(helper, 7.0, 8.0);
        Player his = WhirlTests.wielder(helper, ZanpakutoSpirits.KATEN_KYOKOTSU, 3.0);
        List<Object> log = new ArrayList<>();
        ToIntFunction<LivingEntity> light = body -> // Worked out on another thread.
                helper.getLevel().getMaxLocalRawBrightness(BlockPos.containing(body.getEyePosition()));
        helper.startSequence().thenIdle(5).thenWaitUntil(() -> GateTests.patiently(helper,
                light.applyAsInt(his) == 0 && light.applyAsInt(foe) == 0, "it is not dark")).thenExecute(() -> {
            log.add(press(his, true).getFirst());
            helper.setBlock(5, 2, 10, Blocks.GLOWSTONE);
        }).thenIdle(20).thenWaitUntil(() -> GateTests.patiently(helper,
                light.applyAsInt(his) > 5 && light.applyAsInt(foe) > 5, "it is not light")).thenExecute(() -> {
            log.addAll(List.of(press(his, true).getFirst(), foe.getHealth() < 100.0F));
            helper.assertTrue(log.equals(List.of(GatherResult.NO_SHADOW, GatherResult.GATHERING, true)), "the dark gave " + log);
        }).thenSucceed();
    }

    /**
     * A blow of 10 of his does 12.5 from a block over the husk, 10 from as high and 8 from a block under it, and the husk's
     * on him the same way round, but not what it shoots at him. Another's Shikai does 10 from anywhere. Kills: a rule for one side alone; one of any blade's.
     */
    @GameTest(template = "field")
    public static void theHigherOneWins(GameTestHelper helper) {
        Husk foe = WhirlTests.husk(helper, 8.0, 8.0);
        foe.setPos(foe.position().add(0.0, 3.0, 0.0));
        List<List<Integer>> log = new ArrayList<>();
        for (var spirit : List.of(ZanpakutoSpirits.KATEN_KYOKOTSU, ZanpakutoSpirits.WABISUKE)) {
            Player his = WhirlTests.wielder(helper, spirit, 6.5);
            his.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
            his.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10.0);
            his.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
            for (double over : List.of(1.0, 0.0, -1.0)) {
                his.setPos(foe.position().add(-1.5, over, 0.0));
                his.attack(foe);
                his.setHealth(100.0F);
                his.invulnerableTime = 0;
                his.hurt(foe.damageSources().mobAttack(foe), 10.0F);
                int blow = Math.round(1000.0F - 10.0F * his.getHealth());
                his.setHealth(100.0F);
                his.invulnerableTime = 0;
                his.hurt(CeroBeam.sourceOf(helper.getLevel(), foe, null, new CeroBeam.Kind(KidoEvents.HADO, true, 1)), 10.0F);
                log.add(List.of(WhirlTests.lost(foe), blow, Math.round(1000.0F - 10.0F * his.getHealth())));
            }
        }
        helper.assertTrue(log.equals(List.of(List.of(125, 47, 59), List.of(100, 59, 59), List.of(80, 74, 59),
                List.of(100, 59, 59), List.of(100, 59, 59), List.of(100, 59, 59))), "the higher one gave " + log);
        helper.succeed();
    }

    /** A blow of the nameless blade at a Hollow from ground a block higher leads to her, one from beside it or in a leap not. */
    @GameTest(template = "field")
    public static void highGroundLeadsToHer(GameTestHelper helper) {
        SoulData data = ZanpakutoTests.soul(SoulState.SHINIGAMI, 40.0F);
        Player soul = ZanpakutoTests.mock(helper, data);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        SpiderHollow hollow = helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), 8, 2, 8);
        long now = helper.getLevel().getGameTime();
        List<Integer> log = new ArrayList<>();
        for (int blow = 0; blow < 4; blow++) {
            soul.setPos(hollow.position().add(-1.5, blow == 0 ? 0.0 : 1.0, 0.0));
            soul.setOnGround(blow != 1);
            ZanpakutoEvents.onHollowCut(soul, hollow, soul.damageSources().playerAttack(soul), now + blow);
            log.add(data.zanpakuto().affinity(Nature.HEIGHT));
        }
        helper.assertTrue(log.equals(List.of(0, 0, 1, 1)), "the blows gave " + log);
        helper.succeed();
    }
}
