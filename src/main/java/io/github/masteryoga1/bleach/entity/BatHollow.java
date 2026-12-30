package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * A Bat Hollow: a small, frail Hollow that is mostly ears and wings. It flutters round its prey just out of reach, dives
 * at its face, and blinds whoever it strikes for a moment. It is low, its mask by its prey's eyes, for a short while after
 * each dive: that is when a blade finds it.
 */
public class BatHollow extends FlyingHollow {
    public static final int FLAP_TICKS = 8;
    private static final double FLYING_SPEED = 0.32;
    private static final HollowFlightGoal.Style FLIGHT = new HollowFlightGoal.Style(3.6, 3.2, 1.2, 1.8, 16, 24);
    /** How far past its body its wings and ears reach, in blocks, so it is still drawn while only a wing is in view. */
    private static final double WING_REACH = 0.8;

    public BatHollow(EntityType<? extends BatHollow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(HollowKind.BAT, FLYING_SPEED);
    }

    @Override
    public HollowKind kind() {
        return HollowKind.BAT;
    }

    @Override
    HollowFlightGoal.Style flight() {
        return FLIGHT;
    }

    @Override
    boolean marks(LivingEntity struck) {
        return !(struck instanceof Player player) || HollowLogic.blinds(SoulLogic.get(player), level().getGameTime());
    }

    @Override
    public int flapTicks() {
        return FLAP_TICKS;
    }

    @Override
    protected void playFlap() {
        flap(0.25F, 1.6F);
    }

    @Override
    protected SoundEvent swoopSound() {
        return ModSounds.BAT_HOLLOW_SWOOP.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.BAT_HOLLOW_AMBIENT.get();
    }

    /** Its own cry reaches the shimmer band faintly, as every Hollow's do. */
    @Override
    protected boolean screams(SoundEvent sound) {
        return super.screams(sound) || sound == ModSounds.BAT_HOLLOW_AMBIENT.get();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(WING_REACH, 0.5, WING_REACH);
    }
}
