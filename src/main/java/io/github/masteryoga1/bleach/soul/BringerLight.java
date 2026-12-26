package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Bringer Light, the Fullbringer's step: an awakened Fullbringer in its own body who cannot flash step pushes off the
 * soul of the ground under its feet and is carried a few blocks along it in an instant. It shares the flash step key
 * and the moment its cooldown counts from with Shunpo and Hirenkyaku, and the way Shunpo finds its path and lands (see
 * {@link FlashStep}), but only along the ground, and it is paid in reiryoku at a fixed share. The ground it pushes off
 * bursts under the feet where it began, and again where it ends. Each step masters the Fullbring a little more.
 */
public final class BringerLight {
    /** How many motes of the ground burst at each end of a step. */
    private static final int BURST = 12;

    private BringerLight() {
    }

    /**
     * Whether this soul is one Bringer Light may answer: an awakened Fullbringer in its own body. The flash step key
     * gives it to such a soul only if it cannot flash step (see {@link FlashStep#perform}), so one who has trained
     * Shunpo keeps it.
     */
    public static boolean answers(SoulData data) {
        return FullbringLogic.canRelease(data);
    }

    /**
     * How far a step goes, in blocks: the configured distance, a quarter shorter for each level of Slowness.
     *
     * @param slownessAmplifier the Slowness amplifier on the soul, or -1 for none
     */
    public static double distance(int slownessAmplifier) {
        return BleachConfig.get(BleachConfig.BRINGER_LIGHT_DISTANCE)
                * Math.max(0.0, 1.0 - 0.25 * (slownessAmplifier + 1));
    }

    /** What a step costs: a share of the soul's maximum reiryoku, at least 1. */
    public static float cost(SoulData data) {
        return (float) Math.max(1.0, data.maxReiryoku() * BleachConfig.get(BleachConfig.BRINGER_LIGHT_COST));
    }

    /**
     * The player pressed the flash step key while steering this way (each from -1 to 1, as the movement keys give
     * them), and {@link FlashStep#perform} chose Bringer Light. During the cooldown nothing happens; otherwise the
     * player is told why it cannot happen, or it does.
     */
    public static void perform(ServerPlayer player, SoulData data, float forward, float left) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now - data.lastFlashStepAt < BleachConfig.get(BleachConfig.BRINGER_LIGHT_COOLDOWN_TICKS)) {
            return;
        }
        if (player.hasEffect(ModEffects.GRITZ)) {
            FlashStep.refuse(player, "message.bleach.gritz.bound");
            return;
        }
        // It pushes off the soul of the ground under the feet, so there must be ground there to push off.
        if (!player.onGround() || ReishiFooting.isActive(player)) {
            FlashStep.refuse(player, "message.bleach.bringer_light.ground");
            return;
        }
        float cost = cost(data);
        if (data.reiryoku() - cost < 0.5F) {
            FlashStep.refuse(player, "message.bleach.bringer_light.too_weak");
            return;
        }
        MobEffectInstance slowness = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        double distance = distance(slowness != null ? slowness.getAmplifier() : -1);
        if (distance < FlashStep.MIN_DISTANCE) {
            FlashStep.refuse(player, "message.bleach.flash_step.weighed_down");
            return;
        }

        Vec3 start = player.position();
        Vec3 direction = FlashStep.direction(player.getYRot(), player.getXRot(), forward, left, false);
        FlashStep.DashPath path = FlashStep.sweepFor(player, direction, distance, true, false);
        if (!FlashStep.reachable(start, path.end())) {
            FlashStep.refuse(player, "message.bleach.flash_step.blocked");
            return;
        }

        // Read before the move: the ground under the feet is where the step pushes off from.
        BlockState ground = level.getBlockState(player.getOnPos());
        SoulLogic.trySpend(player, data, cost);
        data.lastFlashStepAt = now;
        FullbringEvents.train(player, data, FullbringEvents.BRINGER_LIGHT_MASTERY);
        Milestones.grant(player, Milestones.BRINGER_LIGHT);
        effects(level, ground, start);
        effects(level, ground, path.end());
        level.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F,
                1.4F);
        FlashStep.land(player, data, path, false, true);
    }

    /**
     * The ground's soul bursting under the feet, at either end of a step: motes of the block pushed off, or white ash
     * off air or a block with none.
     */
    public static void effects(ServerLevel level, BlockState ground, Vec3 feet) {
        if (ground.isAir() || ground.getRenderShape() == RenderShape.INVISIBLE) {
            level.sendParticles(ParticleTypes.WHITE_ASH, feet.x, feet.y + 0.1, feet.z, BURST, 0.3, 0.05, 0.3, 0.02);
        } else {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), feet.x, feet.y + 0.1, feet.z,
                    BURST, 0.3, 0.05, 0.3, 0.15);
        }
    }
}
