package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.HandOfTheClockGoal;
import io.github.masteryoga1.bleach.entity.NegacionLight;
import io.github.masteryoga1.bleach.entity.Respira;
import io.github.masteryoga1.bleach.entity.RespiraGoal;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Baraggan's Respira: how it is told, how it creeps, what stops it, and what it does to one who stands in it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RespiraTests extends NamedEspadaSupport {
    private RespiraTests() {
    }

    /**
     * Lets his breath out eastward from here after a soul so far east and south of him, and ticks it, all in this one tick,
     * until its head has settled, upon that soul, this asked after each: where its head was before each, from here.
     */
    private static List<Vec3> creeps(GameTestHelper helper, Baraggan his, Player soul, Vec3 from, double east, double south,
                                     Runnable each) {
        his.breath.clear();
        his.moveTo(from);
        soul.moveTo(from.add(east, 0.0, south));
        his.breath.goesOut(soul, -90.0F);
        List<Vec3> track = new ArrayList<>();
        while (!his.breath.heads.isEmpty()) {
            track.add(his.breath.heads.getFirst().at.subtract(from));
            his.breath.tick(helper.getLevel());
            each.run();
        }
        helper.assertTrue(track.getLast().subtract(east, 0.0, south).horizontalDistance() <= 1.0, "it went by " + track);
        return track;
    }

    /**
     * He draws it released, at one 19 off, not past 20, for 30 ticks, then it goes out before his feet. On open floor it goes
     * 0.1 a tick in his ring, 0.125 outside, turning by 3.5 degrees at most, and settles upon its soul; it goes round a
     * wall's end, not through it; from 3 up it goes down a step, not into a pit; and a Dankū holds it 40 ticks, nothing laid
     * behind, then is shattered. No block or item is changed, a husk in it carries no year, and the bed is there 13.9 seconds
     * on, gone at 14.1. Kills: a breath sealed or untold; a head as fast in his ring as outside; one that turns at once,
     * passes stone, stops at it or falls; a Dankū passed, or for ever; breath that wears; a bystander aged; a bed that stays.
     */
    @GameTest(template = "field", timeoutTicks = 320)
    public static void theBreathCreepsAndIsLeft(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 1, 2, 1);
        LivingEntity bystander = MenosTests.husk(helper, 5, 1);
        ItemEntity dropped = helper.spawnItem(Items.BREAD, 5.5F, 2.0F, 2.5F);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, bystander));
        Vec3 stood = his.position();
        Player soul = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, stood.add(5.0, 0.0, 0.0),
                new ArrayList<>());
        Goal draws = YammyFistTests.goal(his, RespiraGoal.class);
        his.setTarget(soul);
        helper.assertTrue(!draws.canUse(), "sealed, he draws breath");
        his.release(0);
        for (double up : new double[] {5.0, 9.0}) { // Across the whole field, and so far up: 19.1 off, then 20.5.
            soul.moveTo(stood.add(13.0, up, 13.0));
            helper.assertTrue(his.hasLineOfSight(soul) && draws.canUse() == up < 7.0, "at one " + his.distanceTo(soul));
        }
        soul.moveTo(stood.add(5.0, 0.0, 0.0));
        draws.start();
        for (int tick = 1; tick <= 30; tick++) {
            helper.assertTrue(his.act() == Baraggan.DRAWS && his.breath.heads.isEmpty(), "before tick " + tick);
            draws.tick();
        }
        helper.assertTrue(his.act() == Baraggan.STANDS && his.breath.heads.size() == 1 && his.breath.heads.getFirst().at
                .distanceTo(stood.add(1.5, 0.0, 0.0)) < 0.01, "30 ticks on he does " + his.act() + ", or it went out wrong");

        SekkisekiTests.Restore built = SekkisekiTests.Restore.on(helper);
        built.fill(8, 2, 0, 8, 4, 5, Blocks.STONE);
        List<Vec3> track = creeps(helper, his, soul, stood, 13.0, 3.0, () -> { });
        helper.assertTrue(track.stream().noneMatch(at -> at.x > 6.5 && at.x < 7.5 && at.z < 4.5 || Math.abs(at.y) > 0.01),
                "past a wall it went by " + track);
        built.fill(8, 2, 0, 8, 4, 5, Blocks.AIR);
        built.fill(0, 2, 0, 6, 4, 8, Blocks.STONE);
        built.fill(7, 2, 5, 8, 3, 8, Blocks.STONE);
        built.fill(9, 2, 0, 15, 3, 8, Blocks.STONE);
        track = creeps(helper, his, soul, stood.add(0.0, 3.0, 0.0), 12.0, 3.0, () -> { });
        helper.assertTrue(Math.abs(track.getLast().y + 1.0) < 0.01 && his.breath.bed.keySet().stream()
                .noneMatch(cell -> cell.getY() < stood.y + 1.9), "past a pit it went by " + track);
        built.fill(0, 2, 0, 15, 4, 8, Blocks.AIR);

        soul.moveTo(stood.add(11.0, 0.0, 0.0), 90.0F, 0.0F);
        DankuWall wall = DankuWall.raise(helper.getLevel(), soul, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 1.0F,
                helper.getLevel().getGameTime());
        track = creeps(helper, his, soul, stood, 11.0, 0.0, () -> helper.assertTrue(!wall.standing() || his.breath.bed
                .keySet().stream().noneMatch(cell -> cell.getX() + 0.5 >= wall.getX()), "breath lies behind a Dankū"));
        helper.assertTrue(track.size() - track.stream().distinct().count() == 40 && wall.isRemoved(), "it waited " + track);

        built.fill(3, 2, 4, 3, 2, 4, Blocks.MOSS_CARPET);
        track = creeps(helper, his, soul, stood, 8.0, 9.0, () -> { });
        for (int i = 1; i < track.size(); i++) { // It went out eastward.
            Vec3 last = i == 1 ? new Vec3(1.0, 0.0, 0.0) : track.get(i - 1).subtract(track.get(i - 2));
            Vec3 next = track.get(i).subtract(track.get(i - 1));
            helper.assertTrue(Math.abs(next.length() - (track.get(i - 1).length() <= 7.0 ? 0.1 : 0.125)) < 1.0E-3
                    && last.normalize().dot(next.normalize()) > Math.cos(Math.toRadians(3.6)), "tick " + i + " of " + track);
        }
        Set<BlockPos> bed = Set.copyOf(his.breath.bed.keySet());
        BlockPos moss = helper.absolutePos(new BlockPos(3, 2, 4));
        helper.assertTrue(bed.contains(moss) && bed.contains(dropped.blockPosition()) && his.breath.holds(bystander),
                "it laid " + bed);
        helper.startSequence().thenExecuteAfter(278, () -> helper.assertTrue(his.breath.bed.keySet().equals(bed)
                && YearsEffect.of(bystander) == 0 && helper.getLevel().getBlockState(moss).is(Blocks.MOSS_CARPET)
                && dropped.isAlive() && dropped.getItem().is(Items.BREAD), "13.9 seconds on there lie "
                + his.breath.bed.size() + " of " + bed.size() + ", or what lies in it is changed"))
                .thenExecuteAfter(4, () -> helper.assertTrue(his.breath.bed.isEmpty(), "it lies yet")).thenSucceed();
    }

    /**
     * A soul in iron, at half its health, stands in his breath: it carries a year more every 10 ticks and loses nothing; from
     * five on it carries no sixth, and loses a tenth of its whole health, 2 of 20 past its iron, every 20. A step out it
     * loses no more, though it carries the five 4 seconds yet; and with 1 heart left it lives five out. Given three more, its
     * blow clears every cell. Kills: harm from the first year, or by a share of the lowered ceiling; harm that iron lessens;
     * a sixth year; years or harm that go on outside; a gift that leaves the floor as it was.
     */
    @GameTest(template = "field", timeoutTicks = 420)
    public static void fiveYearsAndNoMoreOnceOut(GameTestHelper helper) {
        Baraggan his = espada(helper, ModEntities.BARAGGAN.get(), 8, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 10.0);
        soul.getFoodData().setFoodLevel(10); // Too hungry to mend by itself.
        soul.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        Vec3 stood = his.position();
        int[] in = {-1};
        helper.onEachTick(() -> {
            if (in[0] >= 0 && ++in[0] <= 91) {
                float has = 10.0F - 2.0F * Math.max(0, (in[0] - 50) / 20);
                helper.assertTrue(YearsEffect.of(soul) == Math.min(in[0] / 10, 5) && Math.abs(soul.getHealth() - has) < 0.01F
                        && (has == 10.0F || soul.getLastDamageSource().is(Baraggan.BREATH_DAMAGE)), in[0] + " ticks in it "
                        + "carries " + YearsEffect.of(soul) + " and has " + soul.getHealth());
            }
        });
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61, "newly joined"))
                .thenExecute(() -> {
            soul.moveTo(stood.add(0.0, 0.0, 3.0));
            soul.setHealth(10.0F);
            his.breath.goesOut(soul, 0.0F);
            in[0] = 0;
        }).thenExecuteAfter(91, () -> soul.moveTo(stood.add(5.0, 0.0, 2.0))).thenExecuteAfter(60, () -> {
            helper.assertTrue(YearsEffect.of(soul) == 5 && Math.abs(soul.getHealth() - 6.0F) < 0.01F, "out of it, it has "
                    + soul.getHealth());
            soul.setHealth(2.0F);
            KidoTests.withConfig(BleachConfig.BARAGGAN_YEARS_SECONDS, 1, () -> YearsEffect.give(soul, 5, his));
        }).thenExecuteAfter(102, () -> {
            helper.assertTrue(soul.getHealth() == 2.0F && YearsEffect.of(soul) == 0, "last it has " + soul.getHealth());
            YearsEffect.give(soul, 3, his);
            helper.assertTrue(!his.breath.bed.isEmpty() && strike(his, soul, 60.0F) && his.act() == Baraggan.CHOKES
                    && his.breath.bed.isEmpty(), "its years given back, there lie " + his.breath.bed.size());
        }).thenSucceed();
    }

    /** Begins this art of his and gives it so many ticks, all in this one. */
    private static void tells(Baraggan his, Class<? extends Goal> art, int ticks) {
        Goal goal = YammyFistTests.goal(his, art);
        goal.start();
        for (int tick = 0; tick < ticks; tick++) {
            goal.tick();
        }
    }

    /**
     * Over 0.4 of his released bar one breath goes out, and his axe leaves none. Under it he has said so, once; his axe
     * leaves it for 5 seconds on all 20 cells 3 to 4 from him, and no other; and two go out, one after each of two he fights,
     * though he is whole again. A gift clears it. Kills: a temper from the start, or that mends; two breaths after one of
     * two; a wake at his feet, with a gap in it, or that lies as long as his breath.
     */
    @GameTest(template = "field", timeoutTicks = 140)
    public static void hisTemperLeavesBreath(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 8);
        LivingEntity foe = MenosTests.husk(helper, 8, 13);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 3.5, 9.5);
        his.setTarget(foe);
        his.release(0);
        for (int times = 0; times < 2; times++) {
            his.setHealth(his.floor() + (his.getMaxHealth() - his.floor()) * (times == 0 ? 0.6F : 0.41F));
            strike(his, soul, 60.0F);
            tells(his, HandOfTheClockGoal.class, 60);
            tells(his, RespiraGoal.class, 30);
            helper.assertTrue(his.breath.bed.size() == 20 * times && said(TestPlayers.chat(soul), his.line("temper")) == times
                    && his.breath.heads.size() == 1 + times && his.breath.bed.keySet().stream().mapToDouble(
                    his.blockPosition()::distSqr).allMatch(off -> off >= 9.0 && off < 16.0), "at " + his.gauge()
                    + " of his bar " + his.breath.heads.size() + " go out, and his axe leaves " + his.breath.bed.keySet());
            his.breath.heads.clear();
        }
        helper.startSequence().thenExecuteAfter(98, () -> helper.assertTrue(his.breath.bed.size() == 20, "it cleared"))
                .thenExecuteAfter(5, () -> {
            helper.assertTrue(his.breath.bed.isEmpty(), "his axe's breath lies yet");
            his.setHealth(his.getMaxHealth());
            his.setLastHurtByMob(foe);
            tells(his, RespiraGoal.class, 30);
            List<Respira.Head> out = List.copyOf(his.breath.heads);
            while (!his.breath.heads.isEmpty()) {
                his.breath.tick(helper.getLevel());
            }
            helper.assertTrue(out.size() == 2 && out.get(0).at.distanceTo(foe.position()) <= 1.0
                    && out.get(1).at.distanceTo(soul.position()) <= 1.0, "of " + out.size() + " not one went to each");
            YearsEffect.give(soul, 3, his);
            helper.assertTrue(strike(his, soul, 60.0F) && his.breath.bed.isEmpty(), "a gift leaves it");
        }).thenSucceed();
    }

    /**
     * Beaten as his axe goes round and his breath lies, he drops both at once and is gone in 80 ticks, by no light, neither
     * struck nor moved; a husk and a pane in his axe's way are as they were, and nothing drops. Kills: a thrown axe that
     * strikes or breaks; breath that outlives him; an art, a push or a Negación that ends his going; one who never goes.
     */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void theAxeNeverArrives(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 2);
        LivingEntity foe = MenosTests.husk(helper, 8, 10);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        SekkisekiTests.Restore.on(helper).fill(8, 2, 8, 8, 3, 8, Blocks.GLASS);
        Vec3 stood = his.position();
        Player soul = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F, stood, new ArrayList<>());
        his.setTarget(foe);
        his.release(0);
        his.breath.goesOut(foe, 0.0F);
        his.breath.tick(helper.getLevel());
        tells(his, HandOfTheClockGoal.class, 20);
        helper.assertTrue(his.act() == Baraggan.TURNS && !his.breath.bed.isEmpty(), "he does " + his.act());
        his.setYRot(0.0F);
        helper.assertTrue(fell(his, soul.damageSources().playerAttack(soul)) && his.breath.heads.isEmpty()
                && his.breath.bed.isEmpty(), "he did not fall, or his breath lies yet");
        YammyFistTests.goal(his, HandOfTheClockGoal.class).tick();
        his.setNoAi(false);
        helper.onEachTick(() -> {
            his.setDeltaMovement(1.0, 0.0, 0.0);
            helper.assertTrue(his.isRemoved() || his.act() == Baraggan.GONE && !strike(his, soul, 60.0F)
                    && his.position().distanceTo(stood) < 0.01, "going, he does " + his.act() + " at " + his.position());
        });
        helper.startSequence().thenExecuteAfter(78, () -> helper.assertTrue(!his.isRemoved() && helper.getLevel()
                .getEntitiesOfClass(Entity.class, helper.getBounds(), each -> each instanceof ItemEntity
                || each instanceof NegacionLight).isEmpty(), "he is gone already, or a light or an item is there"))
                .thenExecuteAfter(4, () -> helper.assertTrue(his.isRemoved() && foe.getHealth() == foe.getMaxHealth()
                        && helper.getBlockState(new BlockPos(8, 2, 8)).is(Blocks.GLASS), "he is there, or his axe arrived"))
                .thenSucceed();
    }
}
