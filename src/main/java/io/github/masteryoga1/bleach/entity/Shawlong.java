package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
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
 * Shawlong Koufang, Arrancar 11, first among Grimmjow's Fracción: tall and gaunt, a long black braid, half a helm of bone, and
 * never a rude word. He cuts, and thrusts from further off than one would think. Released, Tijereta, he is an earwig in a
 * shell, five blades to each hand: he shuts both hands on his foe as a pair of shears, sends five cuts out in a fan, and
 * takes hold with the pincers of his tail.
 */
public class Shawlong extends Raider {
    public static final Art TAJO = new Art("tajo", true, false, 14, 8, 3, 0.0, 3.7, 6.0F),
            PUNTA = new Art("punta", true, false, 14, 7, 5, 2.0, 6.0, 6.0F),
            CINCO = new Art("cinco", false, true, 20, 9, 7, 3.0, 13.0, 7.0F),
            COLA = new Art("cola", false, true, 16, 9, 8, 2.0, 7.0, 4.0F),
            TIJERAS = new Art("tijeras", false, true, 16, 8, 4, 0.0, 4.6, 10.0F);
    private static final List<Art> ARTS = List.of(COLA, CINCO, TIJERAS, PUNTA, TAJO);
    public static final Row ROW = row("shawlong", 11, 1100.0F, BossEvent.BossBarColor.PURPLE, "tijereta", 0xC9C2B0);
    /** How large he is, how wide the five cuts lie from one another, in degrees, and how far they go. */
    public static final double SIZE = 1.1;
    public static final float APART = 18.0F;
    private static final double GOES = 14.0;
    private static final int HELD = 35;
    private static final DustParticleOptions CUT = new DustParticleOptions(new Vector3f(0.92F, 0.9F, 0.8F), 1.0F);

    public Shawlong(EntityType<? extends Shawlong> type, Level level) {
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

    /** Where the one of the five cuts goes about that way, from his right to his left. */
    public static Vec3 cut(Vec3 way, int one) {
        return way.yRot((float) Math.toRadians(APART * (one - 2)));
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == COLA ? SoundEvents.SPIDER_AMBIENT : SoundEvents.ARMOR_EQUIP_IRON.value(), getSoundSource(),
                    1.2F, art.sealed() ? 0.9F : 0.6F, false);
        }
        if (art == CINCO) { // Where each will go.
            Vec3 from = chest();
            for (int one = 0; one < 5; one++) {
                Vec3 at = from.add(cut(flat(getForward()), one).scale(1.0 + ticks * 0.15));
                SpiritSenses.particles(server, CUT, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == TAJO) {
            cuts(server, art, ticks, way, 4.2, 90.0F, 0.6F, 1.1F);
        } else if (ticks != 0) {
            return;
        }
        if (art == PUNTA) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_STRONG, getSoundSource(), 1.2F, 1.4F, false);
            Vec3 from = chest();
            trail(server, CUT, from.add(way), line(server, art, BLOW, from, way, 6.8, 0.3, 0.4F, foe -> false));
        } else if (art == CINCO) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.5F, 0.6F, false);
            Vec3 from = chest();
            for (int one = 0; one < 5; one++) {
                trail(server, CUT, from, line(server, art, BLOW, from, cut(way, one), GOES, 0.35, 0.6F, foe -> false));
            }
        } else if (art == TIJERAS) {
            SpiritSenses.play(this, SoundEvents.SHEEP_SHEAR, getSoundSource(), 2.0F, 0.5F, false);
            for (LivingEntity foe : sweep(server, art, BLOW, flat(way), 5.0, 100.0F, 0.3F)) {
                SpiritSenses.particles(server, ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getY(0.6), foe.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
            }
        } else if (art == COLA) {
            SpiritSenses.play(this, SoundEvents.IRON_TRAPDOOR_CLOSE, getSoundSource(), 1.5F, 0.8F, false);
            Vec3 from = chest(), pulls = flat(way).scale(-0.5);
            for (LivingEntity foe : sweep(server, art, BLOW, flat(way), 7.8, 30.0F, 0.0F)) {
                trail(server, CUT, from, foe.getBoundingBox().getCenter());
                foe.setDeltaMovement(pulls);
                foe.hurtMarked = true;
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HELD, 5), this);
            }
        }
    }
}
