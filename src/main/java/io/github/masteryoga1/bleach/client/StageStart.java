package io.github.masteryoga1.bleach.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

/** What a client does as a game begins that it has waited for. */
final class StageStart {
    private StageStart() {
    }

    /**
     * Shuts a page that was opened while it waited, or the game would begin under it. One that holds work of its own keeps it as it
     * is taken away ({@link Screen#removed}). What is being written to friends stays, and so does the game's menu.
     */
    static void shutPage() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen open = minecraft.screen;
        if (minecraft.player != null && open != null && !(open instanceof ChatScreen) && !open.isPauseScreen()) {
            minecraft.player.closeContainer();
        }
    }
}
