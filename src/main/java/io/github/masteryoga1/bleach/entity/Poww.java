package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Choe Neng Poww, Arrancar 25, of Baraggan's Fracción: a bald giant, slow, calm and sorry for the small things he breaks. He
 * shoves with a palm and stamps on the ground. Released, Calderón, he is a whale upon two legs and grows half as large again:
 * one arm sweeps all before him away, his breath blows down who stands before him, and he throws himself down on who is far.
 */
public class Poww extends Vasallo {
    public static final Art PALMADA = new Art("palmada", true, false, 16, 7, 4, 0.0, 4.0, 7.0F),
            PISOTON = new Art("pisoton", true, false, 22, 9, 8, 0.0, 5.0, 8.0F),
            BRAZO = new Art("brazo", false, true, 18, 9, 4, 0.0, 5.5, 8.0F),
            SOPLO = new Art("soplo", false, true, 28, 14, 10, 3.0, 12.0, 5.0F),
            PLANCHA = new Art("plancha", false, true, 22, 32, 10, 4.0, 16.0, 11.0F);
    private static final List<Art> ARTS = List.of(PLANCHA, SOPLO, BRAZO, PISOTON, PALMADA);
    public static final Row ROW = row("poww", 25, 1050.0F, BossEvent.BossBarColor.GREEN, "calderon", 0x5B7F96);
    /** How large he is, sealed and released. */
    public static final double SIZE = 1.5, GREAT = 1.9;
    /** How far his breath goes, and over how wide an arc, in degrees. */
    public static final double BREATH = 13.0;
    public static final float ARC = 36.0F;

    public Poww(EntityType<? extends Poww> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected boolean atHisLeft() {
        return true;
    }

    @Override
    protected double size() {
        return isReleased() ? GREAT : SIZE;
    }

    @Override
    protected boolean giant() {
        return true;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art == SOPLO ? SoundEvents.BREEZE_INHALE : SoundEvents.RAVAGER_STEP, getSoundSource(), 2.0F, 0.5F, false);
        }
        if (art == SOPLO) { // The air goes to him from where his breath will go.
            Vec3 way = flat(getForward()), at = chest().add(way.scale(BREATH * (1.0 - ticks / (double) art.tell())));
            SpiritSenses.particles(server, ParticleTypes.CLOUD, at.x, at.y + 0.4, at.z, 3, 0.8, 0.5, 0.8, 0.0);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PALMADA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.5F, 0.6F, false);
            sweep(server, art, BLOW, flat(way), 5.0, 80.0F, 2.0F);
        } else if (art == PISOTON && ticks == 0) {
            breaks(server, art, position(), 5.0, 0.6F, 0.5, 0.7F);
        } else if (art == BRAZO) {
            cuts(server, art, ticks, way, 7.0, 200.0F, 2.0F, 0.5F);
        } else if (art == SOPLO && ticks < 10) {
            if (ticks == 0) {
                SpiritSenses.play(this, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), getSoundSource(), 2.0F, 0.5F, false);
            }
            Vec3 at = chest().add(flat(way).scale(1.5 + ticks * 1.2));
            double wide = 0.3 + ticks * 0.35;
            SpiritSenses.particles(server, ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, 14, wide, 0.5, wide, 0.1);
            toss(sweep(server, art, SPIRIT, flat(way), BREATH * (ticks + 1) / 10.0, ARC, 2.6F), 0.4);
        } else if (art == PLANCHA && leaps(art, ticks, 26, 0.72, 0.5)) {
            breaks(server, art, position(), 5.0, 0.9F, 0.4, 0.5F);
        }
    }
}
