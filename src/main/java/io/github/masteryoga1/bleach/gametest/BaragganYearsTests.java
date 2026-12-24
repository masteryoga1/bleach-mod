package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.TouchOfYearsGoal;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the years Baraggan's hand lays on a soul, and for what it does him to have them back. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class BaragganYearsTests extends NamedEspadaSupport {
    private BaragganYearsTests() {
    }

    /** Tells his touch at this foe, which then stands this far off, so many degrees round: what it takes, 22 ticks on. */
    private static float touched(GameTestHelper helper, Baraggan his, LivingEntity foe, double off, float round) {
        Goal touch = YammyFistTests.goal(his, TouchOfYearsGoal.class);
        foe.moveTo(his.position().add(0.0, 0.0, 2.4));
        foe.invulnerableTime = 0;
        float had = foe.getHealth();
        touch.start();
        foe.moveTo(his.position().add(Vec3.directionFromRotation(0.0F, round).scale(off)));
        for (int tick = 1; tick <= 22; tick++) {
            helper.assertTrue(his.act() == Baraggan.TOUCHES && foe.getHealth() == had, "before tick " + tick + " he does "
                    + his.act() + ", and it has " + foe.getHealth());
            touch.tick();
        }
        helper.assertTrue(his.act() == Baraggan.STANDS, "after 22 ticks he does " + his.act());
        return had - foe.getHealth();
    }

    private static void carries(GameTestHelper helper, LivingEntity soul, int years, float ceiling, float health) {
        helper.assertTrue(YearsEffect.of(soul) == years && soul.getMaxHealth() == ceiling && soul.getHealth() == health,
                years + " years: " + YearsEffect.of(soul) + ", " + soul.getHealth() + " of " + soul.getMaxHealth());
    }

    /**
     * He may touch one 2.4 off, not 2.6; one that steps back past 3 or round his side is spared. One 2.9 before him loses
     * what an iron breastplate leaves of 4, and some pace, and is told, once. Whole, it is held to 14 of 20. Every 4 seconds
     * a year goes, a tenth of its ceiling coming back and none of its health; and for these he does not walk to it in his
     * ring. Six are five; milk and a totem lift none. In a batch of its own, as he hunts. Kills: a touch untold, or that
     * follows; years that go at once or never, or leave a ceiling behind; health handed back; a sixth year; a cure.
     */
    @GameTest(template = "field", batch = "baraggan_years", timeoutTicks = 400)
    public static void yearsFallOffOneByOne(GameTestHelper helper) {
        Baraggan his = espadaWithGoals(helper, ModEntities.BARAGGAN.get(), 8, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 8.5, 10.0);
        soul.getFoodData().setFoodLevel(10); // Too hungry to mend by itself.
        soul.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        Vec3 stood = his.position();
        helper.onEachTick(() -> his.setTarget(soul));
        // Newly joined, a soul is hurt by nothing for 60 ticks.
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, soul.tickCount > 61, "newly joined"))
                .thenExecute(() -> {
            for (double off : new double[] {2.4, 2.6}) {
                soul.moveTo(stood.add(0.0, 0.0, off));
                helper.assertTrue(YammyFistTests.goal(his, TouchOfYearsGoal.class).canUse() == off < 2.5, "from " + off);
            }
            helper.assertTrue(touched(helper, his, soul, 3.2, 0.0F) + touched(helper, his, soul, 2.0, 80.0F) == 0.0F
                    && YearsEffect.of(soul) == 0, "one that stepped back or round was touched");
            double pace = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
            soul.setHealth(10.0F);
            float harm = touched(helper, his, soul, 2.9, 0.0F);
            helper.assertTrue(harm > 3.2F && harm < 3.5F && soul.getLastDamageSource().is(Baraggan.TOUCH_DAMAGE)
                    && YearsEffect.of(soul) == 3, "it lost " + harm + " by " + soul.getLastDamageSource());
            HollowPlayerTests.assertClose(helper, soul.getAttributeValue(Attributes.MOVEMENT_SPEED), pace * 0.85, "its pace");
            soul.removeEffect(ModEffects.YEARS);
            soul.setHealth(20.0F);
            touched(helper, his, soul, 2.4, 0.0F);
            carries(helper, soul, 3, 14.0F, 14.0F);
            helper.assertTrue(TravelTests.said(soul).stream().filter("message.bleach.baraggan.years"::equals).count() == 1,
                    "touched twice it was told " + TravelTests.said(soul));
            soul.moveTo(stood.add(0.0, 0.0, 5.5));
            his.setNoAi(false);
        }).thenExecuteAfter(70, () -> carries(helper, soul, 3, 14.0F, 14.0F)).thenExecuteAfter(80, () -> {
            carries(helper, soul, 2, 16.0F, 14.0F);
            helper.assertTrue(his.position().distanceTo(stood) < 0.1, "he walked to it, to " + his.position());
            his.setNoAi(true); // 8 seconds with none within his axe's reach would bring his Sonído.
        }).thenExecuteAfter(20, () -> carries(helper, soul, 1, 18.0F, 14.0F)).thenExecuteAfter(80, () -> {
            carries(helper, soul, 0, 20.0F, 14.0F);
            YearsEffect.give(soul, 3, his);
            YearsEffect.give(soul, 3, his);
            soul.removeEffectsCuredBy(EffectCures.MILK);
            soul.removeEffectsCuredBy(EffectCures.PROTECTED_BY_TOTEM);
            carries(helper, soul, 5, 10.0F, 10.0F);
        }).thenSucceed();
    }

    private static float loses(Baraggan his, Player soul) {
        his.setHealth(his.getMaxHealth());
        strike(his, soul, 60.0F);
        return his.getMaxHealth() - his.getHealth();
    }

    /**
     * With two of his years on a soul its blow is a blow. With four he loses the blow and 20 whole, by that soul's hand, to
     * a Quincy a 28th of him under Blut Arterie as to his equal. It carries none then, and he chokes 50 ticks, in which a
     * blow from outside his ring lands and four years more stay where they are. One that fells him gives nothing back; and
     * years that fell him leave him choking no more. Kills: a gift cut by Hierro, reiatsu or the blow's own immunity, raised
     * by Blut, or credited to none; given at two, or twice; a ring that stays open; a choke that never ends, or outlives his
     * fall.
     */
    @GameTest(template = "field", timeoutTicks = 80)
    public static void yearsAreGivenBack(GameTestHelper helper) {
        Baraggan his = espada(helper, ModEntities.BARAGGAN.get(), 4, 2, 4);
        Baraggan struck = espada(helper, ModEntities.BARAGGAN.get(), 8, 2, 4);
        Baraggan undone = espada(helper, ModEntities.BARAGGAN.get(), 12, 2, 4);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, struck, undone));
        Vec3 near = his.position().add(0.0, 0.0, 2.0), far = his.position().add(0.0, 0.0, 9.0);
        Player equal = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 2_800.0F, near, new ArrayList<>());
        Player small = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.HUMAN, 100.0F, near, new ArrayList<>());
        SoulData arterie = QuincyTests.quincy(Bloodline.ECHT, 2, 100.0F);
        arterie.setQuincy(arterie.quincy().withBlut(BlutMode.ARTERIE));
        small.setData(SoulAttachments.SOUL, arterie);
        float plain = 0.0F;
        for (Player each : List.of(small, equal)) {
            his.setAct(Baraggan.STANDS, 0.0F);
            YearsEffect.give(each, 2, his);
            plain = loses(his, each);
            helper.assertTrue(plain > 0.0F && YearsEffect.of(each) == 2 && his.act() == Baraggan.STANDS, "with two it took "
                    + plain + ", and he does " + his.act());
            YearsEffect.give(each, 2, his);
            float all = loses(his, each);
            DamageSource last = his.getLastDamageSource();
            helper.assertTrue(Math.abs(all - plain - 20.0F) < 0.05F && last.is(Baraggan.RETURNED_DAMAGE)
                    && last.getEntity() == each && YearsEffect.of(each) == 0 && his.act() == Baraggan.CHOKES,
                    "with four it took " + all + ", where a blow takes " + plain + ", by " + last);
            YearsEffect.give(each, 4, his);
            each.moveTo(far);
            all = loses(his, each);
            helper.assertTrue(Math.abs(all - plain) < 0.05F && YearsEffect.of(each) == 4, "choking he lost " + all);
        }
        for (Baraggan felled : List.of(struck, undone)) {
            felled.release(0); // His fall is his last form's, whose Hierro takes more off a blow.
            equal.moveTo(felled.position().add(0.0, 0.0, 2.0));
            equal.removeEffect(ModEffects.YEARS);
            plain = loses(felled, equal);
            YearsEffect.give(equal, 4, felled);
            felled.setHealth(felled.floor() + (felled == struck ? 1.0F : plain + 10.0F));
            helper.assertTrue(strike(felled, equal, 60.0F) && felled.isBeaten() && YearsEffect.of(equal) == (felled == struck
                    ? 4 : 0), "felled by " + felled.getLastDamageSource() + ", it carries " + YearsEffect.of(equal));
        }
        equal.moveTo(far);
        helper.startSequence().thenExecuteAfter(48, () -> helper.assertTrue(his.act() == Baraggan.CHOKES
                && undone.act() == Baraggan.STANDS, "after 48 ticks he does " + his.act() + ", the fallen " + undone.act()))
                .thenExecuteAfter(4, () -> helper.assertTrue(his.act() == Baraggan.STANDS && loses(his, equal) == 0.0F,
                        "52 ticks on he does " + his.act() + ", or his ring is shut")).thenSucceed();
    }
}
