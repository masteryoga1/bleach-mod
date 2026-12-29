package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * One of Harribel's Tres Bestias, three who quarrel all day and fight as one: once one of them releases, all do. The blow
 * that would beat the first of them beside her two sisters, all three released, has them give their left arms instead, once
 * a fight, for {@link Ayon}; while it stands they stand back, and one-armed they fight on after.
 */
public abstract class Bestia extends Fraccion {
    /** How long after the one before her the next of them releases, in ticks. */
    public static final int IN_TURN = 12;
    /** Her state once she has given her left arm. */
    public static final int ARMLESS = 1;

    /** Whether the blow landing on her now has them make Ayon as it ends. Server side. */
    private boolean gives;

    protected Bestia(EntityType<? extends Bestia> type, Level level) {
        super(type, level);
    }

    /** The row of one of them, beside Harribel. */
    protected static Row row(String id, int number, float maxReiryoku, BossEvent.BossBarColor colour, String blade, int bladeColour) {
        return row(id, number, maxReiryoku, BleachConfig.HARRIBEL_BESTIAS_HEALTH, colour, BossEvent.BossBarColor.RED,
                EspadaGround.HARRIBEL, blade, bladeColour);
    }

    @Override
    protected String milestone() {
        return Milestones.TRES_BESTIAS;
    }

    /** Whether she has given her left arm. Both sides. */
    public boolean armless() {
        return state() == ARMLESS;
    }

    /** She gives it, and says so. Server side. */
    void givesArm(ServerLevel server) {
        if (isAlive() && !isRemoved() && !isBeaten()) {
            setState(ARMLESS);
            setLastHurtByMob(null); // What struck her is Ayon's to fight now.
            say(hearers(server), "quimera");
            SpiritSenses.play(this, SoundEvents.WARDEN_SONIC_CHARGE, getSoundSource(), 1.0F, 1.4F, false);
        }
    }

    /** She drops what she is at and stands still so long, untouched, while they make it. Server side. */
    void gathers(int ticks) {
        stopAll();
        holdsFor(ticks);
    }

    /** Those of the three who stand by this master. */
    private static List<Bestia> three(NamedEspada hers) {
        return hers.retinue.standing().stream().filter(Bestia.class::isInstance).map(Bestia.class::cast).toList();
    }

    /** The first of the three that would be beaten is not, if all are there and released and have not made it yet. */
    @Override
    protected boolean evades(ServerLevel server) {
        NamedEspada hers = master();
        gives = hers != null && !hers.retinue.has(ModEntities.AYON.get()) && three(hers).size() == 3
                && three(hers).stream().allMatch(NamedEspada::isReleased);
        return gives;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean landed = super.hurt(source, amount);
        NamedEspada hers = gives ? master() : null;
        gives = false;
        if (hers != null && level() instanceof ServerLevel server) {
            Ayon.make(server, hers, this, three(hers));
        }
        return landed;
    }

    /** While Ayon stands she holds back, as her master does. */
    @Override
    protected boolean leads() {
        NamedEspada hers = armless() ? master() : null;
        return super.leads() || hers != null && hers.retinue.standing().stream().anyMatch(Ayon.class::isInstance);
    }

    /** Nor is her bar shown then, as no screen has room for five. */
    @Override
    protected boolean fights() {
        return super.fights() && !leads();
    }

    /** The others who stand by their master still sealed release too, one after another. */
    @Override
    public void release(int untouchableTicks) {
        boolean first = !isReleased();
        super.release(untouchableTicks);
        NamedEspada hers = first && isReleased() ? master() : null;
        int turn = 0;
        for (Fraccion sister : hers == null ? List.<Fraccion>of() : hers.retinue.standing()) {
            if (sister != this && sister instanceof Bestia && !sister.isReleased()) {
                sister.releaseIn(IN_TURN * ++turn);
            }
        }
    }
}
