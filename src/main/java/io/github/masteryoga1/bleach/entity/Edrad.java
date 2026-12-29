package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Edrad Liones, Arrancar 13, of Grimmjow's Fracción: a broad giant with a red crest of hair and a visor of bone, who likes
 * nothing better than a foe who hits hard. He punches, and runs his foe down. Released, Volcánica, his arms are two volcanoes:
 * he throws the fire of one straight on, has the ground burst under his foe, and brings both down at once.
 */
public class Edrad extends Raider {
    public static final Art PUNO = new Art("puno", true, false, 14, 7, 3, 0.0, 3.8, 7.0F),
            CARGA = new Art("carga", true, false, 18, 14, 7, 2.5, 11.0, 7.0F),
            LLAMARADA = new Art("llamarada", false, true, 18, 9, 5, 3.0, 13.0, 6.0F),
            ERUPCION = new Art("erupcion", false, true, 26, 10, 9, 2.0, 13.0, 8.0F),
            MARTILLAZO = new Art("martillazo", false, true, 18, 9, 5, 0.0, 4.6, 9.0F);
    private static final List<Art> ARTS = List.of(ERUPCION, LLAMARADA, MARTILLAZO, CARGA, PUNO);
    public static final Row ROW = row("edrad", 13, 1000.0F, BossEvent.BossBarColor.YELLOW, "volcanica", 0xE0602C);
    /** How large he is. */
    public static final double SIZE = 1.2;
    /** How far about its place the ground bursts, and how long before that its place is fixed, in ticks. */
    public static final double BURSTS = 2.6;
    public static final int FIXED = 14;
    /** How long who his fire meets burns, in seconds. */
    private static final float BURNS = 3.0F;

    public Edrad(EntityType<? extends Edrad> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected double size() {
        return SIZE;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.RAVAGER_STEP : SoundEvents.BLAZE_BURN, getSoundSource(), 2.0F, 0.6F, false);
        }
        if (art == ERUPCION) {
            Vec3 at = marks(art, ticks, FIXED);
            for (int i = 0; i < 8; i++) {
                double turn = (i + ticks * 0.2) * Math.PI / 4.0;
                SpiritSenses.particles(server, i % 2 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE, at.x + BURSTS * Math.cos(turn),
                        at.y + 0.1, at.z + BURSTS * Math.sin(turn), 1, 0.05, 0.0, 0.05, 0.0);
            }
            SpiritSenses.particles(server, ParticleTypes.LAVA, at.x, at.y + 0.1, at.z, ticks % 4 == 0 ? 2 : 0, 0.8, 0.0, 0.8, 0.0);
        } else if (!art.sealed()) {
            SpiritSenses.particles(server, ParticleTypes.FLAME, getX(), getY(0.7), getZ(), 2, 0.7, 0.2, 0.7, 0.02);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PUNO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.5F, 0.8F, false);
            sweep(server, art, BLOW, flat(way), 4.4, 70.0F, 1.6F);
        } else if (art == CARGA && ticks < 11) {
            rushes(server, art, way, 0.85, 2.9, 1.5F, 0.25);
        } else if (art == LLAMARADA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.FIRECHARGE_USE, getSoundSource(), 2.0F, 0.6F, false);
            Vec3 from = chest(), to = line(server, art, SPIRIT, from, way, 15.0, 0.8, 0.8F, foe -> false);
            for (int i = 0; i < 40; i++) {
                Vec3 at = from.lerp(to, i / 40.0);
                SpiritSenses.particles(server, ParticleTypes.FLAME, at.x, at.y, at.z, 4, 0.25, 0.25, 0.25, 0.02);
            }
            burn(harmed());
        } else if (art == ERUPCION && ticks == 0) {
            Vec3 at = spot();
            SpiritSenses.play(this, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 2.0F, 0.7F, false);
            for (int up = 0; up < 5; up++) {
                SpiritSenses.particles(server, ParticleTypes.FLAME, at.x, at.y + up, at.z, 25, BURSTS * 0.35, 0.4, BURSTS * 0.35, 0.05);
            }
            SpiritSenses.particles(server, ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 20, 1.0, 0.2, 1.0, 0.0);
            List<LivingEntity> met = sweep(server, art, SPIRIT, at.add(0.0, 0.8, 0.0), flat(getForward()), BURSTS, 360.0F, 0.0F);
            toss(met, 0.7);
            burn(met);
        } else if (art == MARTILLAZO && ticks == 0) {
            Vec3 at = position().add(flat(way).scale(2.4));
            breaks(server, art, at, 3.4, 1.2F, 0.3, 0.6F);
            SpiritSenses.particles(server, ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 12, 1.0, 0.1, 1.0, 0.0);
        }
    }

    private static void burn(List<LivingEntity> met) {
        met.forEach(foe -> foe.igniteForSeconds(BURNS));
    }
}
