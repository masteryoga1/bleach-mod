package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Nirgge Parduoc, Arrancar 27, of Baraggan's Fracción: a fat giant with a mammoth's tusks beside his mouth, who takes every
 * foe for an insect. He punches and runs his foe down. Released, Mamut, he is a mammoth upon two legs: his trunk throws who
 * is near into the air, he charges with his tusks, till a wall stops him and leaves him dazed, and he stamps so that the
 * ground heaves in three rings, one after another, under all who stand on it.
 */
public class Nirgge extends Vasallo {
    public static final Art PUNO = new Art("puno", true, false, 16, 7, 4, 0.0, 4.0, 7.0F),
            CARGA = new Art("carga", true, false, 20, 16, 8, 2.5, 12.0, 8.0F),
            TROMPA = new Art("trompa", false, true, 16, 9, 4, 0.0, 6.0, 8.0F),
            COLMILLADA = new Art("colmillada", false, true, 24, 24, 9, 3.0, 16.0, 11.0F),
            TEMBLOR = new Art("temblor", false, true, 24, 20, 10, 0.0, 8.0, 7.0F);
    private static final List<Art> ARTS = List.of(TEMBLOR, COLMILLADA, TROMPA, CARGA, PUNO);
    public static final Row ROW = row("nirgge", 27, 1050.0F, BossEvent.BossBarColor.WHITE, "mamut", 0x9A6A44);
    /** How large he is, sealed and released. */
    public static final double SIZE = 1.5, GREAT = 1.9;
    /** From one ring of his stamp to the next, in ticks, and how much further out it goes, in blocks. */
    public static final int EVERY = 7;
    public static final double WIDER = 3.0;
    /** How long a wall dazes him, in ticks, and his state while it does. */
    public static final int DAZED = 50, REELS = 1;

    /** Until when he is. Server side. */
    private long dazedUntil;
    /** Whether the charge going on has ended at a wall. Server side. */
    private boolean crashed;

    public Nirgge(EntityType<? extends Nirgge> type, Level level) {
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

    /** Whether a wall has dazed him, for now. Both sides. */
    public boolean dazed() {
        return state() == REELS;
    }

    /** Dazed, he does nothing at all. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || dazed();
    }

    @Override
    public void tick() {
        super.tick();
        if (dazed() && level() instanceof ServerLevel server) {
            if (server.getGameTime() >= dazedUntil) {
                setState(0);
            } else if (tickCount % 5 == 0) {
                SpiritSenses.particles(server, ParticleTypes.CRIT, getX(), getY(1.1), getZ(), 3, 0.6, 0.1, 0.6, 0.0);
            }
        }
    }

    @Override
    protected void tells(ServerLevel server, Art art, int ticks) {
        if (ticks == 0) {
            SpiritSenses.play(this, art.sealed() ? SoundEvents.RAVAGER_STEP : SoundEvents.RAVAGER_AMBIENT, getSoundSource(), 2.0F,
                    art.sealed() ? 0.6F : 0.8F, false);
        } else if ((art == CARGA || art == COLMILLADA) && ticks % 6 == 0) { // He scrapes the ground with a foot.
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.QUARTZ_BLOCK.defaultBlockState()),
                    getX(), getY() + 0.1, getZ(), 8, 0.4, 0.05, 0.4, 0.1);
        }
    }

    @Override
    protected void strikes(ServerLevel server, Art art, int ticks, Vec3 way) {
        if (art == PUNO && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.5F, 0.6F, false);
            sweep(server, art, BLOW, flat(way), 5.0, 70.0F, 1.6F);
        } else if (art == CARGA && ticks < 13) {
            rushes(server, art, way, 0.75, 3.0, 1.8F, 0.3);
        } else if (art == TROMPA && ticks == 0) {
            SpiritSenses.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.5F, 0.5F, false);
            toss(sweep(server, art, BLOW, flat(way), 7.2, 60.0F, 0.2F), 0.8);
        } else if (art == COLMILLADA && ticks < 20) {
            crashed &= ticks > 0;
            if (!crashed && horizontalCollision && ticks > 2 && harmed().isEmpty()) {
                crashes(server);
            } else if (!crashed) {
                rushes(server, art, way, 0.9, 3.4, 2.2F, 0.6);
            }
        } else if (art == TEMBLOR && ticks % EVERY == 0 && ticks <= 2 * EVERY) {
            heaves(server, art, WIDER * (ticks / EVERY + 1));
        }
    }

    /** A wall has met him, not his foe. */
    private void crashes(ServerLevel server) {
        crashed = true;
        dazedUntil = server.getGameTime() + DAZED;
        setState(REELS);
        setDeltaMovement(Vec3.ZERO);
        SpiritSenses.play(this, SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 2.0F, 0.5F, false);
        SpiritSenses.particles(server, ParticleTypes.CRIT, getX(), getY(1.0), getZ(), 30, 0.8, 0.3, 0.8, 0.3);
    }

    /** One ring of his stamp, whose far edge is this far off: whoever stands on the ground there is thrown up. */
    private void heaves(ServerLevel server, Art art, double far) {
        harmed().clear();
        SpiritSenses.play(this, SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 1.5F, 0.6F, false);
        Vec3 at = position();
        for (int i = 0; i < 8 * far; i++) {
            double turn = i * Math.PI / (4.0 * far), by = far - WIDER * 0.5;
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.QUARTZ_BLOCK.defaultBlockState()),
                    at.x + by * Math.cos(turn), at.y + 0.2, at.z + by * Math.sin(turn), 5, 0.4, 0.1, 0.4, 0.3);
        }
        toss(sweep(server, art, BLOW, at.add(0.0, 0.6, 0.0), flat(getForward()), far, 360.0F, 0.2F, foe -> !foe.onGround()
                || foe.position().subtract(at).horizontalDistance() + foe.getBbWidth() * 0.5 <= far - WIDER), 0.55);
    }
}
