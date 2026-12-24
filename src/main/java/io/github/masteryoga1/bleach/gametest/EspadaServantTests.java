package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.EspadaServant;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.Comparator;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The test of Szayelaporro's two servants, Lumina and Verona. */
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

    /** This one's servants, Lumina before Verona. */
    private static List<EspadaServant> his(Szayelaporro body) {
        return body.level().getEntitiesOfClass(EspadaServant.class, body.getBoundingBox().inflate(16.0),
                each -> each.owner() == body).stream().sorted(Comparator.comparing(EspadaServant::isVerona)).toList();
    }
}
