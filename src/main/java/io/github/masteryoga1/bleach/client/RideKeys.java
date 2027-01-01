package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * The key that whistles for the beast a player rides (Left Alt: every letter has its work already). It counts as it comes up
 * again within a moment, still in the game: whoever goes to another window with Alt and Tab does not whistle.
 */
public final class RideKeys {
    public static final KeyMapping WHISTLE = new KeyMapping("key.bleach.ride", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, BleachClient.KEY_CATEGORY);
    private static final int TAP = 15;

    /** For how many ticks it has been down; or none. */
    private static int down;

    private RideKeys() {
    }

    /** Called every client tick. */
    static void tick(Minecraft minecraft) {
        boolean clicked = false;
        while (WHISTLE.consumeClick()) {
            clicked = true;
        }
        if (minecraft.player == null || minecraft.getConnection() == null || minecraft.screen != null || !minecraft.isWindowActive()) {
            down = 0;
            return;
        }
        if (WHISTLE.isDown()) {
            down++;
            return;
        }
        // A click only catches a tap too quick to see held.
        if (down > 0 && down <= TAP || down == 0 && clicked) {
            BleachNetwork.requestRide();
        }
        down = 0;
    }
}
