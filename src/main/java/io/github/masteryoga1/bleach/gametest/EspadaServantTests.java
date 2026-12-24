package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.EspadaServant;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Szayelaporro's two servants, Lumina and Verona, and how he mends himself by them. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class EspadaServantTests extends NamedEspadaSupport {
    private EspadaServantTests() {
    }

    /**
     * Test E3. He is given Lumina and Verona, {@code szayelaporro_seal} off too, and never a third: spirits of 30 health,
     * never saved, that no vehicle takes, no Pesquisa feels and neither his blow nor his Cero harms. Both come after him
     * across the field. A soul cuts Verona down for no item, orb, training, growth or kill, and he is given no other.
     * Lumina goes with him, and another's two at his fall. Kills: a third, or one made again; one that stays where it was
     * set, outlives him or his fall, or is his to strike; training or a kill for one.
     */
    @GameTest(template = "field", batch = "seal_engine", timeoutTicks = 300)
    public static void hisTwoFollowHimAndGoWithHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Szayelaporro body = espada(helper, ModEntities.SZAYELAPORRO.get(), 3, 2, 3);
        Szayelaporro beaten = espada(helper, ModEntities.SZAYELAPORRO.get(), 3, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, body, beaten));
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 12.5, 3.5);
        Vec3 at = body.position(), heel = at.add(1.0, 0.0, 0.0);
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_SEAL, false, () -> body.furnish(level, at, 6.0, heel, heel));
        List<EspadaServant> two = his(body);
        helper.assertTrue(two.size() == 2 && !two.get(0).isVerona() && two.get(1).isVerona()
                && body.furnish(level, at, 6.0, heel, heel) != null && his(body).equals(two), "he has " + his(body));
        EspadaServant lumina = two.get(0), verona = two.get(1);
        for (EspadaServant each : two) {
            helper.assertTrue(each.getHealth() == 30.0F && each.getType().is(SoulLogic.SPIRITS)
                    && !each.getType().canSerialize() && !each.startRiding(soul, true)
                    && !Pesquisa.senses(soul, each, level.getGameTime()) && !CeroBeam.mayStrike(body, each)
                    && !each.hurt(body.damageSources().mobAttack(body), 20.0F), "one was made wrong: " + each);
        }
        beaten.furnish(level, beaten.position(), 6.0, beaten.position(), beaten.position());
        List<EspadaServant> others = his(beaten);
        body.moveTo(helper.absoluteVec(new Vec3(12.5, 2.0, 12.5)));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(lumina.distanceTo(body) < 4.0F
                && verona.distanceTo(body) < 4.0F, "one did not follow him: " + two)).thenExecute(() -> {
            int trained = SoulLogic.get(soul).xp(Stat.HAKUDA);
            float grown = SoulLogic.get(soul).maxReiryoku();
            for (int i = 0; i < 60 && verona.isAlive(); i++) {
                verona.invulnerableTime = 0;
                verona.hurt(soul.damageSources().playerAttack(soul), 5.0F);
            }
            helper.assertTrue(!verona.isAlive() && SoulLogic.get(soul).xp(Stat.HAKUDA) == trained && SoulLogic.get(soul)
                    .maxReiryoku() == grown && soul.getStats().getValue(Stats.CUSTOM, Stats.MOB_KILLS) == 0, "it was a gain");
            helper.assertTrue(others.size() == 2 && fell(beaten, soul.damageSources().playerAttack(soul)), "he never fell");
        }).thenIdle(3).thenExecute(() -> {
            body.furnish(level, at, 6.0, heel, heel);
            helper.assertTrue(verona.isRemoved() && his(body).equals(List.of(lumina)) && others.stream()
                    .allMatch(Entity::isRemoved) && level.getEntities(verona, verona.getBoundingBox().inflate(4.0),
                    each -> each instanceof ItemEntity || each instanceof ExperienceOrb).isEmpty(),
                    "one was made again, left something or outlived his fall");
            body.discard();
        }).thenIdle(3).thenExecute(() -> helper.assertTrue(lumina.isRemoved(), "Lumina outlived him")).thenSucceed();
    }

    /**
     * Test E4. Sealed, at 7 tenths of his health and with a foe, he calls Lumina, and the soul that struck him hears it. She
     * is a light half way to his hand at 20 ticks; at 40, and not before, she is gone and he has 40 more. His wait over from
     * that call, he draws in Verona, who leaves him a point short of whole. He calls none over 7 tenths, with no foe, held by
     * a Bakudō or released, and his release frees one on its way. Kills: a heal as he calls, to whole or of another size; a
     * light that jumps or falls short; Verona first or at once; any of those gates.
     */
    @GameTest(template = "field", batch = "seal_engine", timeoutTicks = 200)
    public static void heDrawsAServantInToMend(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 13.5, 3.5);
        Husk foe = MenosTests.husk(helper, 13, 8);
        Szayelaporro body = espadaWithGoals(helper, ModEntities.SZAYELAPORRO.get(), 3, 2, 8), released = releasable(helper);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, foe, body, released));
        WrappedGoal mend = mend(body, foe, soul), other = mend(released, foe, soul);
        EspadaServant lumina = his(body).get(0), verona = his(body).get(1), hers = his(released).get(0);
        float whole = body.getMaxHealth(), low = body.getHealth();
        body.setHealth(low + 1.0F);
        helper.assertFalse(mend.canUse(), "over 7 tenths of his health he would call one");
        body.setHealth(low);
        body.setTarget(null);
        helper.assertFalse(mend.canUse(), "with no foe he would call one");
        body.setTarget(foe);
        body.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, 100));
        helper.assertFalse(mend.canUse(), "held by a Bakudō he would call one");
        body.removeEffect(ModEffects.BAKUDO_HELD);
        lumina.moveTo(helper.absoluteVec(new Vec3(9.5, 2.0, 8.5)));
        helper.assertTrue(mend.canUse() && other.canUse(), "at 7 tenths of his health, with a foe, he would call none");
        Vec3 from = lumina.getBoundingBox().getCenter();
        long began = helper.getLevel().getGameTime();
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_MEND_SECONDS, 3,
                () -> List.of(mend, other).forEach(WrappedGoal::start));
        helper.assertTrue(lumina.isLight() && !verona.isLight() && hers.isLight()
                && said(TestPlayers.chat(soul), body.line("mend_lumina")) == 2, "the two did not each call Lumina aloud");
        released.release(0);
        released.setHealth(low);
        helper.assertTrue(!hers.isLight() && hers.isAlive(), "his release left a light on its way");
        IntStream.range(0, 20).forEach(n -> mend.tick());
        Vec3 half = from.lerp(body.hand(body.getMainArm().getOpposite(), 1.0F), 0.5);
        helper.assertTrue(lumina.getBoundingBox().getCenter().distanceTo(half) < 0.01, "half way she is not at " + half);
        IntStream.range(0, 19).forEach(n -> mend.tick());
        helper.assertTrue(lumina.isLight() && body.getHealth() == low, "he mended before she reached him");
        mend.tick();
        helper.assertTrue(lumina.isRemoved() && body.getHealth() == low + 40.0F && !mend.canContinueToUse(),
                "she reached him and he is at " + body.getHealth() + ", from " + low);
        mend.stop();
        body.setHealth(low);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(mend.canUse(), "no second call")).thenExecute(() -> {
            helper.assertTrue(helper.getLevel().getGameTime() - began == 60L && released.mayArt(foe) && !other.canUse()
                    && BleachConfig.SZAYELAPORRO_MEND_SECONDS.getDefault() == 15, "his wait is wrong, or he calls released");
            KidoTests.withConfig(BleachConfig.SZAYELAPORRO_MEND_TICKS, 5, mend::start);
            helper.assertTrue(verona.isLight() && said(TestPlayers.chat(soul), body.line("mend_verona")) == 1, "no Verona");
            body.setHealth(whole - 10.0F);
            IntStream.range(0, 5).forEach(n -> mend.tick());
            helper.assertTrue(verona.isRemoved() && body.getHealth() == whole - 1.0F, "Verona left " + body.getHealth());
        }).thenSucceed();
    }

    /**
     * Test E5. His own blow does nothing to the light. A soul's, however hard, makes it Lumina again, unharmed, and he mends
     * nothing: his wait has begun, and it is Verona he calls after it, whom a Bakudō on his arms frees. Then he calls neither
     * again, though both live. Kills: a light that a blow harms, ends or passes through; a heal all the same, or no wait; one
     * called twice; a light his bound arms leave on its way.
     */
    @GameTest(template = "field", batch = "seal_engine", timeoutTicks = 200)
    public static void aBlowOnTheLightFreesIt(GameTestHelper helper) {
        ServerPlayer soul = joined(helper, GameType.SURVIVAL, 13.5, 3.5);
        Husk foe = MenosTests.husk(helper, 13, 8);
        Szayelaporro body = espadaWithGoals(helper, ModEntities.SZAYELAPORRO.get(), 3, 2, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, foe, body));
        WrappedGoal mend = mend(body, foe, soul);
        EspadaServant lumina = his(body).get(0), verona = his(body).get(1);
        float low = body.getHealth();
        long began = helper.getLevel().getGameTime();
        KidoTests.withConfig(BleachConfig.SZAYELAPORRO_MEND_SECONDS, 3, mend::start);
        helper.assertTrue(!lumina.hurt(body.damageSources().mobAttack(body), 20.0F) && lumina.isLight(), "he freed her");
        helper.assertTrue(lumina.hurt(soul.damageSources().playerAttack(soul), 500.0F) && !lumina.isLight()
                && lumina.getHealth() == 30.0F && !lumina.isNoGravity(), "a soul's blow left her at " + lumina.getHealth());
        IntStream.range(0, 40).forEach(n -> mend.tick());
        helper.assertTrue(body.getHealth() == low && lumina.isAlive() && !mend.canContinueToUse() && !mend.canUse(),
                "freed, she mended him to " + body.getHealth() + ", or he would call one at once");
        mend.stop();
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(mend.canUse(), "no second call")).thenExecute(() -> {
            KidoTests.withConfig(BleachConfig.SZAYELAPORRO_MEND_SECONDS, 1, mend::start);
            helper.assertTrue(helper.getLevel().getGameTime() - began == 60L && verona.isLight() && !lumina.isLight(),
                    "he did not call Verona alone, or not when his wait was over");
            body.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            IntStream.range(0, 40).forEach(n -> mend.tick());
            helper.assertTrue(!verona.isLight() && verona.isAlive() && body.getHealth() == low, "his arms bound, he mended");
            body.removeEffect(ModEffects.BAKUDO_BOUND);
            body.setLastHurtByMob(foe);
        }).thenIdle(41).thenExecute(() -> helper.assertTrue(lumina.isAlive() && verona.isAlive() && body.mayArt(foe)
                && !mend.canUse(), "he would call one a second time")).thenSucceed();
    }

    /** A still Szayelaporro with his goals, in the field's far corner, whose row alone has a release, at half his health. */
    private static Szayelaporro releasable(GameTestHelper helper) {
        Szayelaporro body = QuincyTests.still(new Szayelaporro(ModEntities.SZAYELAPORRO.get(), helper.getLevel()) {
            @Override
            protected Row row() {
                return new Row(ROW.seat(), ROW.origin(), ROW.maxReiryoku(), ROW.health(), ROW.colour(), ROW.releasedColour(),
                        ROW.ground(), ROW.look(), List.of(0.5F), ROW.releasedHealth(), ROW.numbers(), ROW.granReyCero());
            }
        });
        body.moveTo(helper.absoluteVec(new Vec3(3.5, 2.0, 13.5)));
        body.setUp(ArrancarRank.NONE, helper.getLevel().getRandom(), ArrancarNpc.NEVER);
        helper.getLevel().addFreshEntity(body);
        return body;
    }

    /** This one's mending, at 7 tenths of his health, his two beside him, this soul's blow on him and then this foe's. */
    private static WrappedGoal mend(Szayelaporro body, Husk foe, ServerPlayer soul) {
        Vec3 at = body.position(), heel = at.add(1.0, 0.0, 0.0);
        body.furnish(soul.serverLevel(), at, 6.0, heel, heel);
        strike(body, soul, 60.0F);
        body.setTarget(foe);
        body.setLastHurtByMob(foe);
        body.setHealth(body.getMaxHealth() * Szayelaporro.MendGoal.SHARE);
        return body.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof Szayelaporro.MendGoal).findFirst().orElseThrow();
    }

    /** This one's servants, Lumina before Verona. */
    private static List<EspadaServant> his(Szayelaporro body) {
        return body.level().getEntitiesOfClass(EspadaServant.class, body.getBoundingBox().inflate(16.0),
                each -> each.owner() == body).stream().sorted(Comparator.comparing(EspadaServant::isVerona)).toList();
    }
}
