package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Franceska Mila Rose, Arrancar 55, the strong one of Harribel's Tres Bestias. Leona is a broad sword, which she brings down
 * on who stands before her. Released she is a lioness in armour: she leaps on who stands far off, so that the ground breaks
 * where she lands, and roars, so that all about her are thrown back and weak.
 */
public class MilaRose extends Bestia {
    public static final Art TAJO = new Art("tajo", true, true, 17, 8, 3, 0.0, 3.8, 8.0F),
            SALTO = new Art("salto", false, true, 14, 20, 7, 3.0, 13.0, 9.0F),
            RUGIDO = new Art("rugido", false, true, 14, 8, 10, 0.0, 5.0, 3.0F);
    private static final List<Art> ARTS = List.of(RUGIDO, SALTO, TAJO);
    public static final Row ROW = row("mila_rose", 55, 950.0F, BossEvent.BossBarColor.GREEN, "leona", 0xE8C25A);
    /** How long her leap takes, unless she comes down sooner, and how far about her the ground breaks. */
    public static final int LEAP = 15;
    public static final double BREAKS = 4.0;
    /** How long her roar weakens, in ticks. */
    public static final int WEAK = 100;

    /** Whether she has come down from the leap going on. Server side. */
    private boolean down;

    public MilaRose(EntityType<? extends MilaRose> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected Vec3 place() {
        return new Vec3(-5.0, 0.0, 0.0);
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == TAJO ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.RAVAGER_AMBIENT,
                    getSoundSource(), 1.2F, art == RUGIDO ? 0.8F : 1.2F, false);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == TAJO && ticks < 3) {
            if (ticks == 0) {
                SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.2F, 0.6F, false);
            }
            sweep(server, art, BLOW, flat(way), 4.3, 60.0F, 0.8F);
        } else if (art == SALTO) {
            leaps(server, ticks, way);
        } else if (art == RUGIDO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.RAVAGER_ROAR, getSoundSource(), 2.0F, 1.1F, false);
            SpiritSenses.particles(server, ParticleTypes.SONIC_BOOM, getX(), getY() + 1.2, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            for (LivingEntity foe : sweep(server, art, BLOW, flat(way), 6.0, 360.0F, 1.6F)) {
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAK), this);
            }
        }
    }

    /** Up, and down on where her foe stood; and as she lands, or once it is time she had, all about her are struck. */
    private void leaps(ServerLevel server, int ticks, Vec3 way) {
        if (ticks == 0) {
            down = false;
            LivingEntity foe = getTarget();
            double far = foe == null ? 6.0 : Math.min(SALTO.far(), foe.position().subtract(position()).horizontalDistance());
            dash(way, Math.max(0.0, far - 1.5) / 8.1, 0.52); // The air slows her: 14 ticks carry her 8.1 times her speed.
            SpiritSenses.play(this, SoundEvents.GOAT_LONG_JUMP, getSoundSource(), 1.2F, 0.7F, false);
        }
        fallDistance = 0.0F;
        if (!down && ticks > 3 && (onGround() || ticks >= LEAP)) {
            down = true;
            setDeltaMovement(Vec3.ZERO);
            SpiritSenses.play(this, SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 1.2F, 1.0F, false);
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.QUARTZ_BLOCK.defaultBlockState()),
                    getX(), getY() + 0.1, getZ(), 60, BREAKS * 0.4, 0.1, BREAKS * 0.4, 0.2);
            sweep(server, SALTO, BLOW, flat(way), BREAKS, 360.0F, 0.9F);
        }
    }
}
