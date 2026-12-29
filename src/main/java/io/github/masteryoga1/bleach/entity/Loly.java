package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.joml.Vector3f;

/**
 * Loly Aivirrne, Arrancar 33, who keeps Orihime's cell and is jealous of her: long black hair in two tails, a mask over her
 * left eye, brave only against the weak. She kicks, and stabs. Released, Escolopendra, her arms are two centipedes, whose
 * poison melts what it touches: she lashes far out with one, and has a pool of it seethe where her foe stood.
 */
public class Loly extends Warden {
    public static final Art PATADA = new Art("patada", true, false, 14, 7, 3, 0.0, 3.3, 5.0F),
            PUNALADA = new Art("punalada", true, false, 14, 10, 5, 2.0, 7.0, 6.0F),
            LATIGO = new Art("latigo", false, true, 16, 9, 4, 1.5, 7.6, 6.0F),
            VENENO = new Art("veneno", false, true, 22, 40, 9, 2.0, 12.0, 4.0F);
    private static final List<Art> ARTS = List.of(VENENO, LATIGO, PUNALADA, PATADA);
    public static final Row ROW = row("loly", 33, 700.0F, BleachConfig.CELL_WARDENS_HEALTH, BossEvent.BossBarColor.PINK,
            BossEvent.BossBarColor.GREEN, EspadaGround.LOLY, "escolopendra", 0x9A7BB8);
    /** How far about its place her pool seethes, how long before that its place is fixed, and from one burn to the next, in ticks. */
    public static final double POOL = 2.6;
    public static final int FIXED = 12, EVERY = 12;
    /** How long who her poison touches is poisoned, in ticks. */
    private static final int POISONED = 80;
    private static final DustParticleOptions POISON = new DustParticleOptions(new Vector3f(0.55F, 0.25F, 0.65F), 1.3F);

    public Loly(EntityType<? extends Loly> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected double size() {
        return 0.92;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.PLAYER_ATTACK_WEAK : SoundEvents.SPIDER_AMBIENT, getSoundSource(),
                    1.2F, 0.7F, false);
        }
        if (art == VENENO) {
            seethes(server, marks(art, ticks, FIXED), 4);
        } else if (art == LATIGO) {
            SpiritSenses.particles(server, POISON, getX(), getY(0.6), getZ(), 1, 0.5, 0.3, 0.5, 0.0);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PATADA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.2F, 1.2F, false);
            sweep(server, art, BLOW, flat(way), 3.8, 70.0F, 1.2F);
        } else if (art == PUNALADA && ticks < 7) {
            rushes(server, art, way, 0.75, 2.6, 0.4F, 0.0);
        } else if (art == LATIGO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.LEASH_KNOT_BREAK, getSoundSource(), 1.5F, 0.6F, false);
            Vec3 from = chest();
            for (int side = -2; side <= 2; side++) {
                trail(server, POISON, from.add(flat(way)), from.add(flat(way).yRot((float) Math.toRadians(11.0 * side)).scale(7.8)));
            }
            poison(sweep(server, art, BLOW, flat(way), 8.2, 45.0F, 0.3F));
        } else if (art == VENENO && ticks <= 3 * EVERY) {
            seethes(server, spot(), 10);
            if (ticks % EVERY == 0) {
                harmed().clear();
                SpiritSenses.play(this, SoundEvents.LAVA_EXTINGUISH, getSoundSource(), 0.8F, 0.7F, false);
                poison(sweep(server, art, SPIRIT, spot().add(0.0, 0.6, 0.0), flat(getForward()), POOL, 360.0F, 0.0F));
            }
        }
    }

    private void seethes(ServerLevel server, Vec3 at, int many) {
        SpiritSenses.particles(server, POISON, at.x, at.y + 0.15, at.z, many, POOL * 0.45, 0.05, POOL * 0.45, 0.0);
        SpiritSenses.particles(server, ParticleTypes.WITCH, at.x, at.y + 0.1, at.z, many / 4, POOL * 0.4, 0.0, POOL * 0.4, 0.0);
    }

    private void poison(List<LivingEntity> met) {
        met.forEach(foe -> foe.addEffect(new MobEffectInstance(MobEffects.POISON, POISONED), this));
    }
}
