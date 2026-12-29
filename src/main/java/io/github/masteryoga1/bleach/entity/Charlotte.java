package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Charlotte Chuhlhourne, Arrancar 20, of Baraggan's Fracción: tall, broad, in waves of purple hair, and in no doubt that
 * nobody alive is as beautiful. He cuts with a slim sword and comes down on who stands off with a leap whose name is longer
 * than it. Released, Reina de Rosas, queen of a court of roses, he has black thorns shut on where his foe stood, White Rose,
 * and a Cero of his own, whose name is longer still.
 */
public class Charlotte extends Vasallo {
    public static final Art TAJO = new Art("tajo", true, false, 16, 8, 3, 0.0, 3.6, 7.0F),
            GUILLOTINA = new Art("guillotina", true, true, 20, 20, 9, 2.5, 12.0, 9.0F),
            ROSA = new Art("rosa_blanca", false, true, 26, 10, 9, 0.0, 12.0, 6.0F),
            CERO = new Art("cero_glamoroso", false, true, 28, 10, 11, 3.0, 16.0, 10.0F);
    private static final List<Art> ARTS = List.of(ROSA, CERO, GUILLOTINA, TAJO);
    public static final Row ROW = row("charlotte", 20, 1000.0F, BossEvent.BossBarColor.PINK, "reina_de_rosas", 0xC86BD8);
    /** How far about her foe the thorns shut, and how long they hold it, in ticks; how far his Cero goes. */
    public static final double THORNS = 3.0, REACH = 18.0;
    public static final int HELD = 50;
    /** How long before they shut their place is fixed, in ticks: long enough to run out of them. */
    public static final int GROW = 16;
    private static final DustParticleOptions ROSE = new DustParticleOptions(new Vector3f(0.78F, 0.42F, 0.85F), 1.4F),
            BRIAR = new DustParticleOptions(new Vector3f(0.12F, 0.05F, 0.14F), 1.6F);

    /** Where the thorns shut. Server side. */
    private Vec3 spot = Vec3.ZERO;

    public Charlotte(EntityType<? extends Charlotte> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected boolean atHisLeft() {
        return false;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == TAJO ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.AMETHYST_BLOCK_CHIME,
                    getSoundSource(), 1.2F, 0.8F, false);
            if (art != TAJO) {
                names(server, art.name());
            }
        }
        if (art == ROSA) {
            LivingEntity foe = getTarget();
            if (foe != null && ticks < art.tell() - GROW || ticks == 0) {
                spot = foe == null ? position() : foe.position();
            }
            for (int i = 0; i < 10; i++) {
                double at = (i + ticks * 0.3) * Math.PI / 5.0;
                SpiritSenses.particles(server, BRIAR, spot.x + THORNS * Math.cos(at), spot.y + 0.1, spot.z + THORNS * Math.sin(at),
                        1, 0.05, 0.05, 0.05, 0.0);
            }
        } else if (art == CERO) {
            Vec3 at = chest().add(flat(getForward()).scale(1.2));
            SpiritSenses.particles(server, ROSE, at.x, at.y, at.z, 1 + ticks / 4, 0.25, 0.25, 0.25, 0.0);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == TAJO) {
            cuts(server, art, ticks, way, 4.1, 70.0F, 0.6F, 1.1F);
        } else if (art == GUILLOTINA && leaps(art, ticks, 16, 0.56, 1.0)) {
            breaks(server, art, position(), 3.0, 0.8F, 0.0, 1.2F);
        } else if (art == ROSA && ticks == 0) {
            shuts(server, art);
        } else if (art == CERO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.BEACON_POWER_SELECT, getSoundSource(), 1.5F, 1.6F, false);
            Vec3 from = chest(), to = line(server, art, BLOW, from, way, REACH, 0.7, 0.9F, foe -> false);
            setSpan(Math.max(1.0, to.distanceTo(from)));
            trail(server, ROSE, from, to);
            SpiritSenses.particles(server, ParticleTypes.HEART, to.x, to.y, to.z, 6, 0.6, 0.6, 0.6, 0.0);
        }
    }

    /** The thorns shut: all within are pricked, held where they are, and see nothing. */
    private void shuts(ServerLevel server, Art art) {
        SpiritSenses.play(this, SoundEvents.SWEET_BERRY_BUSH_PLACE, getSoundSource(), 2.0F, 0.6F, false);
        for (int i = 0; i < 24; i++) {
            double at = i * Math.PI / 12.0, up = i % 4 * 0.7;
            SpiritSenses.particles(server, BRIAR, spot.x + THORNS * Math.cos(at), spot.y + up, spot.z + THORNS * Math.sin(at),
                    4, 0.2, 0.4, 0.2, 0.0);
        }
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WITHER_ROSE.defaultBlockState()),
                spot.x, spot.y + 1.0, spot.z, 60, THORNS * 0.4, 0.8, THORNS * 0.4, 0.1);
        for (LivingEntity foe : sweep(server, art, BLOW, spot.add(0.0, 0.8, 0.0), flat(getForward()), THORNS, 360.0F, 0.0F)) {
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HELD, 4), this);
            foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, HELD), this);
        }
    }
}
