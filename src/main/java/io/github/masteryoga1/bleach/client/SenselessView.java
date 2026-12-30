package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.util.TriState;

/**
 * What a player without senses ({@link io.github.masteryoga1.bleach.soul.SenselessEffect}) has left on his own screen: what he
 * could touch, and beyond that black; no sound, and nobody's name. Vanilla's blindness, which comes with it, hides the sky.
 */
final class SenselessView {
    /** From where the black begins, and where nothing is left, in blocks. */
    private static final float NEAR = 0.4F, FAR = 2.8F;

    private SenselessView() {
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, SenselessView::onFogColour);
        bus.addListener(EventPriority.LOWEST, SenselessView::onFog);
        bus.addListener(SenselessView::onNameTag);
        bus.addListener(SenselessView::onSound);
    }

    private static boolean senseless() {
        return Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasEffect(ModEffects.SENSELESS);
    }

    private static void onFogColour(ViewportEvent.ComputeFogColor event) {
        if (senseless()) {
            event.setRed(0.0F);
            event.setGreen(0.0F);
            event.setBlue(0.0F);
        }
    }

    private static void onFog(ViewportEvent.RenderFog event) {
        if (senseless()) {
            event.setNearPlaneDistance(NEAR);
            event.setFarPlaneDistance(FAR);
            event.setCanceled(true); // Only so are the two kept.
        }
    }

    private static void onNameTag(RenderNameTagEvent event) {
        if (senseless()) {
            event.setCanRender(TriState.FALSE);
        }
    }

    /** All but what the game itself sounds, such as a button. */
    private static void onSound(PlaySoundEvent event) {
        if (event.getSound() != null && event.getOriginalSound().getSource() != SoundSource.MASTER && senseless()) {
            event.setSound(null);
        }
    }
}
