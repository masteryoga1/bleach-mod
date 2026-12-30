package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Giriko Kutsuzawa's Time Tells No Lies: he makes contracts with time ({@link TimePact}). One of them was for a body far
 * stronger than his own, and he calls it in once half his health is gone.
 */
public final class TimeTellsNoLies extends XcutionStyle {
    /** The share of his health at which he calls in his other body. */
    static final float GROWN_AT = 0.5F;
    private static final ResourceLocation BODY = BleachMod.id("bought_with_time");
    private static final double BIGGER = 0.5, STRONGER = 0.15;

    private boolean grown;
    /** The pact that runs, for a blow to break it. */
    @Nullable
    TimePact pact;

    TimeTellsNoLies(XcutionMember giriko) {
        super(giriko);
    }

    public boolean grown() {
        return grown;
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        if (!grown && member.getHealth() <= member.getMaxHealth() * GROWN_AT) {
            grown = true;
            member.getAttribute(Attributes.SCALE).addOrUpdateTransientModifier(
                    new AttributeModifier(BODY, BIGGER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            member.getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(
                    new AttributeModifier(BODY, STRONGER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            level.playSound(null, member.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.FLAME, member.getX(), member.getY() + 1.0, member.getZ(), 60, 0.6, 1.0, 0.6, 0.05);
            say("grown");
        }
    }

    @Override
    void struck() {
        if (pact != null) {
            pact.struck();
        }
    }
}
