package io.github.masteryoga1.bleach.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Settings for this player's own client: how the controls behave and what the screen shows. Stored in
 * {@code bleach-client.toml}.
 */
public final class BleachClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue REISHI_FOOTING_ON_JUMP;
    public static final ModConfigSpec.BooleanValue HOLLOW_MASK_OVERLAY;
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    public static final ModConfigSpec.BooleanValue SHOW_FRIENDS;
    public static final ModConfigSpec.BooleanValue EMOTE_CAMERA;
    public static final ModConfigSpec.BooleanValue DANCE_MUSIC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        REISHI_FOOTING_ON_JUMP = builder
                .comment("Whether pressing jump while falling stands you on reishi footing, once you can use it.",
                        "The reishi footing key works either way.")
                .define("reishi_footing_on_jump", true);
        HOLLOW_MASK_OVERLAY = builder
                .comment("Whether a Hollow sees the edge of its mask around the screen in first person.")
                .define("hollow_mask_overlay", true);
        CAMERA_SHAKE = builder
                .comment("How much the screen shakes when a great power goes off nearby: 0 is not at all.",
                        "The game's own setting for distortion effects lessens it too.")
                .defineInRange("camera_shake", 1.0, 0.0, 1.0);
        SHOW_FRIENDS = builder
                .comment("Whether the top left corner shows how the friends on your team are, and where.")
                .define("show_friends", true);
        EMOTE_CAMERA = builder
                .comment("Whether you see yourself from outside while you strike a pose or dance.")
                .define("emote_camera", true);
        DANCE_MUSIC = builder
                .comment("Whether you hear music where players dance. It is as loud as jukeboxes are set.")
                .define("dance_music", true);
        SPEC = builder.build();
    }

    private BleachClientConfig() {
    }

    /** The setting, or its default before the config has loaded. */
    public static boolean footingOnJump() {
        return SPEC.isLoaded() ? REISHI_FOOTING_ON_JUMP.get() : REISHI_FOOTING_ON_JUMP.getDefault();
    }

    /** Whether to draw the mask's edge in first person, or the default before the config has loaded. */
    public static boolean maskOverlay() {
        return SPEC.isLoaded() ? HOLLOW_MASK_OVERLAY.get() : HOLLOW_MASK_OVERLAY.getDefault();
    }

    /** Whether to show how the friends are, or the default before the config has loaded. */
    public static boolean matesShown() {
        return SPEC.isLoaded() ? SHOW_FRIENDS.get() : SHOW_FRIENDS.getDefault();
    }

    /** Whether the camera steps out to look at a player that poses or dances, or the default before the config has loaded. */
    public static boolean emoteCamera() {
        return SPEC.isLoaded() ? EMOTE_CAMERA.get() : EMOTE_CAMERA.getDefault();
    }

    /** Whether there is music to a dance, or the default before the config has loaded. */
    public static boolean danceMusic() {
        return SPEC.isLoaded() ? DANCE_MUSIC.get() : DANCE_MUSIC.getDefault();
    }

    /** How much great powers shake the screen, from 0 to 1, or the default before the config has loaded. */
    public static float cameraShake() {
        return (SPEC.isLoaded() ? CAMERA_SHAKE.get() : CAMERA_SHAKE.getDefault()).floatValue();
    }
}
