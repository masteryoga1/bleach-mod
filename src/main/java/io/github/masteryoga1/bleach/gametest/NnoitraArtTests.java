package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GreatSweepGoal;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.NnoitraArts;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how Nnoitra fights sealed: the skin that learns each soul, the sweep with its clear ring, his blow, his boot. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class NnoitraArtTests extends NamedEspadaSupport {
    private static final float BLOW = 40.0F;

    private NnoitraArtTests() {
    }

    /** Asserts that this blow does him what this much of this other does with his skin off, which teaches it nothing. */
    private static void does(GameTestHelper helper, Nnoitra his, DamageSource source, float amount, DamageSource other,
                             float bare) {
        his.setHealth(300.0F);
        strike(his, source, amount);
        float left = his.getHealth();
        his.setHealth(300.0F);
        KidoTests.withConfig(BleachConfig.NNOITRA_SKIN_FIRST_SHARE, 1.0, () -> strike(his, other, bare));
        helper.assertTrue(left < 300.0F && Math.abs(left - his.getHealth()) < 1.0E-3F, "a blow of " + amount + " by "
                + source + " left him at " + left + ", not the " + his.getHealth() + " of " + bare + " past his skin");
    }

    /**
     * Test S1. A soul's blows by hand do a quarter, a half, three quarters, all and all of what they do with no skin. A
     * second begins at a quarter then: its swing short of full takes its step and wins none, and one that his pause after
     * the first's blow swallows wins its own. A fist does a quarter with its Hakuda in it. Whole again, he forgets at
     * the next blow: an arrow, a cone and a blow nothing stops are whole at once, and like a bound soul's win no step. Each
     * fight tells a soul once. With a wait of 1 second a step is kept 19 ticks and not 20. Kills: one count for all, or
     * none; a step never forgotten; a short, a swallowed or a refused blow miscounted; arts slowed; the skin asked before
     * Hakuda.
     */
    @GameTest(template = "field", timeoutTicks = 60)
    public static void hisSkinLearnsEachBlade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        List<Component> told = new ArrayList<>();
        Player first = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, his.position(), told);
        Player second = soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, his.position(), new ArrayList<>());
        DamageSource blade = level.damageSources().playerAttack(first), other = level.damageSources().playerAttack(second);
        for (float share : new float[] {0.25F, 0.5F, 0.75F, 1.0F, 1.0F}) {
            does(helper, his, blade, BLOW, blade, BLOW * share);
        }
        does(helper, his, other, BLOW, blade, BLOW * 0.25F);
        does(helper, his, other, 0.5F, blade, 0.25F);
        does(helper, his, other, BLOW, blade, BLOW * 0.5F);
        helper.assertTrue(strike(his, first, BLOW) && !his.hurt(other, BLOW), "his pause did not swallow the second's blow");
        does(helper, his, other, BLOW, blade, BLOW);
        ServerPlayer fist = joined(helper, GameType.SURVIVAL, 8.5, 10.5);
        SoulLogic.get(fist).setLevel(Stat.HAKUDA, 40);
        does(helper, his, fist.damageSources().playerAttack(fist), 1.0F, blade,
                (1.0F + SoulLogic.hakudaBonus(SoulLogic.get(fist))) * 0.25F);

        his.setHealth(his.getMaxHealth());
        strike(his, first, 0.5F);
        for (DamageSource art : List.of(level.damageSources().arrow(new Arrow(EntityType.ARROW, level), first),
                CeroBeam.sourceOf(level, first, null, new CeroBeam.Kind(KidoEvents.HADO, true, 1)),
                CeroBeam.sourceOf(level, first, null, new CeroBeam.Kind(DamageTypes.GENERIC_KILL, true, 1)))) {
            does(helper, his, art, BLOW, art, BLOW);
        }
        first.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertFalse(strike(his, first, BLOW), "a bound soul's blow landed");
        first.removeEffect(ModEffects.BAKUDO_BOUND);
        does(helper, his, blade, BLOW, blade, BLOW * 0.25F);
        helper.assertTrue(told.stream().filter(line -> GateTests.says(line, his.line("skin"), -1)).count() == 2
                        && BleachConfig.NNOITRA_SKIN_SECONDS.getDefault() == 8,
                "in two fights the soul was told " + told + ", or his skin's wait is not 8 seconds by default");
        helper.startSequence().thenExecuteAfter(19, () -> KidoTests.withConfig(BleachConfig.NNOITRA_SKIN_SECONDS, 1,
                        () -> does(helper, his, blade, BLOW, blade, BLOW * 0.5F)))
                .thenExecuteAfter(20, () -> KidoTests.withConfig(BleachConfig.NNOITRA_SKIN_SECONDS, 1,
                        () -> does(helper, his, blade, BLOW, blade, BLOW * 0.25F))).thenSucceed();
    }

    /** Stands this husk, whole and past its pause, this far east and south of him. */
    private static void stand(Nnoitra his, Husk foe, double east, double south) {
        foe.moveTo(his.getX() + east, his.getY(), his.getZ() + south);
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
    }

    /** Asserts whether his sweep, brought round south, meets his foe stood there. */
    private static void meets(GameTestHelper helper, Nnoitra his, Husk foe, double east, double south, boolean met) {
        stand(his, foe, east, south);
        helper.assertTrue(NnoitraArts.sweep(his, new Vec3(0.0, 0.0, 1.0)).contains(foe) == met,
                "his sweep met his foe " + east + " east and " + south + " south of him: " + !met);
    }

    /**
     * Test S2. He may begin his sweep at a foe 4 blocks off, not 1.5 or 6.5. For 15 ticks he strikes nothing, one arm up,
     * his gold motes all from 2.5 to 5.5 blocks off; on the 16th his foe takes 10 less its armour and flies from him and up.
     * One who steps in as the next is told is spared, and nothing falls of one his arms are bound in. A sweep meets one 5.4
     * off, one a little behind his side, and none behind him, 7 off, behind stone or behind a shield raised to him. Kills:
     * the ring dropped, from the tell too, or weighed as it begins; an arc of a half or a whole turn; another reach or
     * wind-up; both arms raised; no wall; no throw; a shield or a Bakudō that turns nothing.
     */
    @GameTest(template = "field", timeoutTicks = 40)
    public static void hisSweepSparesWhoStepsIn(GameTestHelper helper) {
        Nnoitra his = espadaWithGoals(helper, ModEntities.NNOITRA.get(), 8, 2, 6);
        Husk foe = MenosTests.husk(helper, 8, 10);
        ServerPlayer seer = joined(helper, GameType.CREATIVE, 1.5, 1.5);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        his.setTarget(foe);
        his.setLastHurtByMob(foe);
        Goal goal = his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(GreatSweepGoal.class::isInstance).findFirst().orElseThrow();
        for (double off : new double[] {1.5, 6.5, 4.0}) {
            stand(his, foe, 0.0, off);
            helper.assertTrue(goal.canUse() == (off == 4.0), "at a foe " + off + " off he may begin: " + goal.canUse());
        }
        TestPlayers.watchEffects(seer);
        goal.start();
        IntStream.range(0, 15).forEach(i -> goal.tick());
        List<Vec3> motes = GranReyCeroTests.dust(TestPlayers.takeEffects(seer));
        helper.assertTrue(foe.getHealth() == foe.getMaxHealth() && his.raisesArm(true) && !his.raisesArm(false)
                        && !motes.isEmpty() && motes.stream().allMatch(at -> Math.abs(at.subtract(his.position())
                        .horizontalDistance() - 4.0) < 1.51),
                "15 ticks in his foe is at " + foe.getHealth() + ", his arm is not up alone, or his motes are at " + motes);
        goal.tick();
        DamageSource source = foe.getLastDamageSource();
        Vec3 thrown = foe.getDeltaMovement();
        helper.assertTrue(source != null && source.is(Nnoitra.SWEEP_DAMAGE) && foe.getHealth() < foe.getMaxHealth() - 9.0F
                        && thrown.z > 0.7 && thrown.y > 0.45 && !his.windingUp(),
                "on the 16th his foe was left at " + foe.getHealth() + " by " + source + " and thrown " + thrown);
        stand(his, foe, 0.0, 4.0);
        goal.start();
        goal.tick();
        foe.moveTo(his.getX(), his.getY(), his.getZ() + 1.5);
        IntStream.range(1, 16).forEach(i -> goal.tick());
        foe.moveTo(his.getX(), his.getY(), his.getZ() + 4.0);
        goal.start();
        his.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        IntStream.range(0, 16).forEach(i -> goal.tick());
        his.removeEffect(ModEffects.BAKUDO_BOUND);
        helper.assertTrue(foe.getHealth() == foe.getMaxHealth() && !his.windingUp(),
                "his sweep struck his foe, stepped in or before his bound arms, or his arm is still up");
        meets(helper, his, foe, 0.0, 5.4, true);
        meets(helper, his, foe, 3.5, -1.0, true);
        meets(helper, his, foe, 0.0, -4.0, false);
        meets(helper, his, foe, 0.0, 7.0, false);
        SekkisekiTests.Restore.on(helper).fill(7, 2, 8, 9, 4, 8, Blocks.STONE);
        meets(helper, his, foe, 0.0, 4.0, false);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        GrimmjowKitTests.face(foe, 90.0F);
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(foe.isBlocking(), "his foe is not holding its shield up");
            meets(helper, his, foe, 4.0, 0.0, false);
            helper.succeed();
        });
    }

    /** Test S3. His plain blow does 0.6 of a creature's of his strength. Kills: his share dropped, or read elsewhere. */
    @GameTest(template = "field")
    public static void upCloseHeUsesHisHand(GameTestHelper helper) {
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 2, 6);
        Husk foe = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, foe));
        helper.assertTrue(his.doHurtTarget(foe), "his blow did not land");
        float left = foe.getHealth();
        stand(his, foe, 0.0, 2.0);
        foe.hurt(his.damageSources().mobAttack(his), (float) (his.getAttribute(Attributes.ATTACK_DAMAGE).getValue() * 0.6));
        HollowPlayerTests.assertClose(helper, left, foe.getHealth(), "his foe's health after his plain blow");
        helper.succeed();
    }

    /** Asserts how fast this foe, stood still this far south of him, flies on as his plain blow lands: 0.8 with his boot. */
    private static void flies(GameTestHelper helper, Nnoitra his, Husk foe, double south, double fast, String what) {
        stand(his, foe, 0.0, south);
        foe.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(his.doHurtTarget(foe), "his blow did not land " + what);
        HollowPlayerTests.assertClose(helper, foe.getDeltaMovement().z, fast, "his foe's pace " + what);
    }

    /**
     * Test S4. On a floor 3 high his blow throws a foe 2 blocks off at 0.4, and no more where a wall or a drop is under 4
     * blocks behind it, nor where a Bakudō holds it or it is mounted, nor from 2.6 off; and one never knocked back stands.
     * None of those costs him his wait: his boot follows his next blow, at 0.8, at a slant past a stone beside its way, but
     * not the one at once after, nor one 79 ticks on; one 80 on, yes; and none of his released. One whose ground ends 5.5
     * blocks off boots a foe 1 block off, not 2. Kills: no boot, or a harder; the wait dropped, longer, shorter or begun by a
     * boot withheld; the wall, the drop, his ground, the bind, the mount, the ring or his form not asked; only half the way
     * asked, or all the square about it.
     */
    @GameTest(template = "field", timeoutTicks = 120)
    public static void hisBootFollowsHisBlow(GameTestHelper helper) {
        SekkisekiTests.Restore floor = SekkisekiTests.Restore.on(helper);
        floor.fill(6, 2, 5, 12, 4, 13, Blocks.STONE);
        Nnoitra his = espada(helper, ModEntities.NNOITRA.get(), 8, 5, 6);
        Nnoitra freed = espada(helper, ModEntities.NNOITRA.get(), 6, 5, 6);
        Nnoitra bounded = new Nnoitra(ModEntities.NNOITRA.get(), helper.getLevel()) {
            @Override
            public boolean mayLand(ServerLevel server, Vec3 end) {
                return end.z < getZ() + 5.5;
            }
        };
        bounded.moveTo(his.position());
        Husk foe = MenosTests.husk(helper, 8, 14);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, freed, foe));
        flies(helper, bounded, foe, 2.0, 0.4, "off his ground");
        flies(helper, bounded, foe, 1.0, 0.8, "on his ground");
        floor.fill(8, 5, 12, 8, 6, 12, Blocks.STONE);
        flies(helper, his, foe, 2.0, 0.4, "towards a wall");
        floor.fill(8, 5, 12, 8, 6, 12, Blocks.AIR);
        floor.fill(6, 2, 12, 10, 4, 13, Blocks.AIR);
        flies(helper, his, foe, 2.0, 0.4, "towards a drop");
        floor.fill(6, 2, 12, 10, 4, 13, Blocks.STONE);
        foe.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 100));
        flies(helper, his, foe, 2.0, 0.4, "held");
        foe.removeEffect(ModEffects.BAKUDO_HELD);
        flies(helper, his, foe, 2.6, 0.4, "from past his ring");
        foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        flies(helper, his, foe, 2.0, 0.0, "never knocked back");
        foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0);
        foe.startRiding(freed, true);
        flies(helper, his, foe, 2.0, 0.4, "mounted");
        foe.stopRiding();
        floor.fill(12, 5, 8, 12, 5, 8, Blocks.STONE);
        stand(his, foe, 1.0, 1.0);
        foe.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(his.doHurtTarget(foe), "his blow did not land at a slant");
        HollowPlayerTests.assertClose(helper, foe.getDeltaMovement().horizontalDistance(), 0.8, "his foe's pace at a slant");
        flies(helper, his, foe, 2.0, 0.4, "at once after");
        helper.startSequence().thenExecuteAfter(79, () -> flies(helper, his, foe, 2.0, 0.4, "79 ticks after"))
                .thenExecuteAfter(1, () -> {
                    flies(helper, his, foe, 2.0, 0.8, "80 ticks after");
                    freed.release(0);
                    flies(helper, freed, foe, 2.0, 0.4, "from him released");
                }).thenSucceed();
    }
}
