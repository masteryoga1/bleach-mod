package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.soul.Sakasama;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The inverted world on the screen of the player who is in it ({@link Sakasama}): it hangs head down, and so left is right
 * there too, whether he walks or looks; and he steps back when he means to step forward. Who has turned the game's screen
 * distortion off sees it upright, and only his steps are the wrong way round, to the sides as well.
 */
final class SakasamaView {
    private SakasamaView() {
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, SakasamaView::onCamera);
        bus.addListener(SakasamaView::onInput);
    }

    private static boolean hangs() {
        return Minecraft.getInstance().options.screenEffectScale().get() > 0.0;
    }

    private static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (Sakasama.inverted(Minecraft.getInstance().player) && hangs()) {
            event.setRoll(event.getRoll() + 180.0F);
        }
    }

    private static void onInput(MovementInputUpdateEvent event) {
        if (!Sakasama.inverted(event.getEntity())) {
            return;
        }
        Input input = event.getInput();
        boolean up = input.up, left = input.left;
        input.forwardImpulse = -input.forwardImpulse;
        input.up = input.down;
        input.down = up;
        if (!hangs()) {
            input.leftImpulse = -input.leftImpulse;
            input.left = input.right;
            input.right = left;
        }
    }
}
