package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.Sogyo;
import io.github.masteryoga1.bleach.soul.WeightEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What one of those who lead the divisions has going on in a fight besides its arts ({@link CaptainArt}): the butterfly Soi Fon
 * has left on her foe, how heavy Kira has made his, and what Ukitake has caught and not yet given back.
 */
public final class CaptainStyle {
    /** How long the butterfly of the first sting stays, and Wabisuke's weight, in ticks, and how many weights there are at most. */
    public static final int BUTTERFLY = 300, WEIGHT = 120, MOST_WEIGHTS = 3;
    /** The share of a shot of reiryoku or fire that still reaches Ukitake. */
    public static final float PASSES = 0.4F;
    private static final DustParticleOptions BUTTERFLY_DUST = new DustParticleOptions(Vec3.fromRGB24(0x181018).toVector3f(), 1.0F);

    private final Captain captain;
    private long stungUntil;
    private boolean caught, weighed;

    CaptainStyle(Captain captain) {
        this.captain = captain;
    }

    /** Each tick while the two fight. */
    void tick(ServerLevel level) {
        Player foe = captain.foe();
        if (stung() && captain.tickCount % 4 == 0) {
            // It sits on the breast of whom she has stung.
            Vec3 at = foe.position().add(Vec3.directionFromRotation(0.0F, foe.yBodyRot).scale(0.35));
            level.sendParticles(BUTTERFLY_DUST, at.x, foe.getY() + 1.2, at.z, 3, 0.12, 0.08, 0.12, 0.0);
        }
        if (caught && captain.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, captain.getX(), captain.getY() + 1.2, captain.getZ(), 3, 0.5, 0.4, 0.5, 0.05);
        }
    }

    // ---- Soi Fon ----

    /** Whether a butterfly of hers sits on her foe now. */
    public boolean stung() {
        return now() < stungUntil;
    }

    /** She has stung her foe: the first leaves the butterfly there, and the second takes it away. */
    void sting(ServerLevel level) {
        boolean second = stung();
        stungUntil = second ? 0L : now() + BUTTERFLY;
        Player foe = captain.foe();
        level.playSound(null, foe.blockPosition(), second ? SoundEvents.TOTEM_USE : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, second ? 0.6F : 1.6F);
        show(second ? "second" : "stung", ChatFormatting.GOLD);
    }

    // ---- Kira ----

    /** His foe weighs twice what it did, and twice that, and twice that. */
    void weigh() {
        Player foe = captain.foe();
        int weights = Math.min(WeightEffect.of(foe) + 1, MOST_WEIGHTS);
        foe.forceAddEffect(new MobEffectInstance(ModEffects.WEIGHT, WEIGHT, weights - 1, false, false, true), captain);
        if (!weighed) {
            weighed = true;
            show("heavy", ChatFormatting.GRAY);
        }
    }

    // ---- Ukitake ----

    /** Whether he has something of his foe's to give back. */
    public boolean caught() {
        return caught;
    }

    void givesBack() {
        caught = false;
    }

    /** What a blow of its foe's that would do this much does to it. */
    float taken(ServerLevel level, DamageSource source, float harm) {
        if (captain.person() != Person.UKITAKE || !Sogyo.isShot(source)) {
            return harm;
        }
        if (!caught) {
            caught = true;
            show("caught", ChatFormatting.AQUA);
        }
        level.playSound(null, captain.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 0.8F, 1.7F);
        return harm * PASSES;
    }

    // ---- Words ----

    private void show(String line, ChatFormatting colour) {
        XcutionStyle.show(captain.foe(), Component.translatable(captain.stageWords() + line).withStyle(colour),
                Component.translatable(captain.stageWords() + line + ".under"), 40);
    }

    private long now() {
        return captain.level().getGameTime();
    }
}
