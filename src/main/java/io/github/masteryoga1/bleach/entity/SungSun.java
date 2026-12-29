package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Cyan Sung-Sun, Arrancar 56, the polite and sharp-tongued one of Harribel's Tres Bestias. Sealed, Anaconda is a sai hidden
 * in a long sleeve, out and back before it is seen. Released she is a snake from the waist down, with another in each sleeve:
 * they strike far, one after the other, and coil about who comes near.
 */
public class SungSun extends Bestia {
    public static final Art SAI = new Art("sai", true, false, 10, 7, 2, 0.0, 5.0, 5.0F),
            SERPIENTES = new Art("serpientes", false, true, 16, 24, 5, 2.0, 11.0, 6.0F),
            ABRAZO = new Art("abrazo", false, true, 13, 10, 6, 0.0, 3.0, 4.0F);
    private static final List<Art> ARTS = List.of(ABRAZO, SERPIENTES, SAI);
    public static final Row ROW = row("sung_sun", 56, 900.0F, BossEvent.BossBarColor.PINK, "anaconda", 0xE79BB4);
    /** When her second snake strikes, and how long before that its aim is fixed, in ticks. */
    public static final int SECOND = 12, FIXED = 6;
    /** How long who is caught in her coils can hardly move, in ticks. */
    public static final int COILED = 30;

    public SungSun(EntityType<? extends SungSun> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected Vec3 place() {
        return new Vec3(-4.0, 0.0, 3.0);
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == SAI ? SoundEvents.WOOL_STEP : SoundEvents.CAT_HISS, getSoundSource(), 0.8F, 0.7F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == SAI && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_CRIT, getSoundSource(), 0.8F, 1.6F, false);
            thrusts(server, art, way, 5.5, 0.35);
        } else if (art == SERPIENTES) {
            LivingEntity foe = getTarget();
            if (ticks == SECOND - FIXED && foe != null) {
                reaim(foe.getBoundingBox().getCenter().subtract(chest()));
            }
            if (ticks == 0 || ticks == SECOND && !armless()) { // Her second is her left arm.
                harmed().clear();
                SpiritSenses.play(this, SoundEvents.EVOKER_FANGS_ATTACK, getSoundSource(), 1.0F, ticks == 0 ? 1.2F : 1.0F, false);
                thrusts(server, art, way, 12.0, 0.45);
            }
        } else if (art == ABRAZO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.SLIME_SQUISH, getSoundSource(), 1.0F, 0.6F, false);
            for (LivingEntity foe : sweep(server, art, BLOW, flat(way), 3.6, 200.0F, 0.0F)) {
                foe.setDeltaMovement(Vec3.ZERO);
                foe.hurtMarked = true;
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, COILED, 5), this);
                SpiritSenses.particles(server, ParticleTypes.SQUID_INK, foe.getX(), foe.getY(0.5), foe.getZ(), 6, 0.4, 0.4, 0.4, 0.0);
            }
        }
    }

    /** Straight that way till something stops it, drawn as far. */
    private void thrusts(ServerLevel server, Art art, Vec3 way, double range, double radius) {
        Vec3 from = chest(), to = line(server, art, BLOW, from, way, range, radius, 0.3F, foe -> false);
        setSpan(Math.max(1.0, to.distanceTo(from)));
    }
}
