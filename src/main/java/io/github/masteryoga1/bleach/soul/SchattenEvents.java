package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.BedBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** What the Schatten Bereich does to those in it. */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class SchattenEvents {
    private SchattenEvents() {
    }

    /** The city is full of beds, and a bed used where none works bursts: there it only cannot be slept in. */
    @SubscribeEvent
    static void onBed(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().dimension() == BleachWorlds.SCHATTEN_BEREICH
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BedBlock) {
            event.setUseBlock(TriState.FALSE);
            if (!event.getLevel().isClientSide && event.getHand() == InteractionHand.MAIN_HAND) {
                event.getEntity().displayClientMessage(
                        Component.translatable("message.bleach.schatten.bed").withStyle(ChatFormatting.GRAY), true);
            }
        }
    }
}
