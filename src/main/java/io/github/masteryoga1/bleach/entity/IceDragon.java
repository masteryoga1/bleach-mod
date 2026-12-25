package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Hyōrinmaru's dragon of ice: a {@link Dart} that bursts wherever it {@link Dart#ended ends}, at a creature, stone, a Dankū
 * that holds or the end of its time, but not undone by Sekkiseki. Whom it meets takes its whole harm, or a shield does;
 * all others it may strike near there, half. Its cold goes only on whom the ice has harmed.
 */
public final class IceDragon {
    /** How far about its end it bursts, in blocks. */
    private static final float BURST = 1.5F;
    /** His ice, for a shot of one creature: his chain's too. */
    public static final CeroBeam.Kind KIND = new CeroBeam.Kind(Dart.Kind.ICE_DRAGON.damage(), true, 1);

    private IceDragon() {
    }

    /** Looses it from there, that way, for this much harm, to lay so many coats on whom it meets and one on the others. */
    public static void loose(ServerLevel level, LivingEntity wielder, Vec3 from, Vec3 way, float harm, int coats) {
        Dart dragon = Dart.aimed(level, Dart.Kind.ICE_DRAGON, wielder, from, way, harm);
        dragon.ended = (at, met, hurt) -> {
            List<LivingEntity> chilled = CeroBeam.blastAt(level, wielder, dragon, at, BURST, harm * 0.5F, KIND,
                    met == null ? List.of() : List.of(met));
            if (hurt) {
                chilled.add(met);
            }
            chilled.removeIf(each -> !each.isAlive());
            if (!wielder.isRemoved()) { // As a drawn-out dragon is once this very blow has won it the fight.
                chilled.forEach(each -> RimeEffect.lay(each, each == met ? coats : 1, wielder));
            }
            SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 48, 0.5, 0.5, 0.5, 0.1);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.3F, false);
        };
        level.addFreshEntity(dragon);
    }
}
