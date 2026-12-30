package io.github.masteryoga1.bleach.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * A great power shakes whoever stands near it: the picture trembles for about half a second, the less the further off. Only the
 * picture does; where the player looks and aims stays as it was. How much is the player's to say, here
 * ({@link BleachClientConfig#cameraShake}) and with the game's own setting for distortion.
 */
final class PowerShake {
    /** How far a power of strength 1 is felt, in blocks, and how much further each more. */
    private static final double REACH = 8.0;
    private static final double REACH_PER_STRENGTH = 7.0;
    /** What a power of strength 1 is felt as right beside it, where 1 is the most there is. */
    private static final float FELT = 0.42F;
    /** The share of it that is left a tick later, and what is too little to show. */
    private static final float LASTS = 0.82F;
    private static final float LEAST = 0.02F;
    /** How far the picture turns at the most, in degrees: up and down, to the side, and over. */
    private static final float PITCH = 1.1F, YAW = 0.8F, ROLL = 0.9F;

    private static float shaking, shook;
    private static int ticks;

    private PowerShake() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(PowerShake::onClientTick);
        NeoForge.EVENT_BUS.addListener(PowerShake::onCamera);
    }

    /** A power of this strength went off here. */
    static void from(double x, double y, double z, float strength) {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double far = eye.distanceTo(new Vec3(x, y, z)) / (REACH + REACH_PER_STRENGTH * strength);
        if (far < 1.0) {
            shaking = Math.max(shaking, Math.min(1.0F, FELT * strength) * (float) (1.0 - far * far));
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
            shook = shaking;
            shaking = shaking < LEAST ? 0.0F : shaking * LASTS;
        }
    }

    private static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float much = Mth.lerp(partial, shook, shaking) * BleachClientConfig.cameraShake()
                * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (much > 0.0F) {
            float time = ticks % 1000 + partial;
            event.setPitch(event.getPitch() + much * PITCH * Mth.sin(time * 2.9F));
            event.setYaw(event.getYaw() + much * YAW * Mth.sin(time * 2.3F + 1.0F));
            event.setRoll(event.getRoll() + much * ROLL * Mth.sin(time * 1.9F + 2.0F));
        }
    }
}
