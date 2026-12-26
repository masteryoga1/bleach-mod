package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.registry.ModComponents;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Fullbring as it happens in the world: the bond with a cherished object growing a minute at a time, and the
 * Fullbring awakening when it is whole. The rules are in {@link FullbringLogic}.
 */
public final class FullbringEvents {
    /** How often the bond grows: once a minute. */
    private static final int CARRY_TICKS = 1200;
    private static final int TITLE_FADE_IN = 10;
    private static final int TITLE_STAY = 50;
    private static final int TITLE_FADE_OUT = 20;

    private FullbringEvents() {
    }

    /** Registers the Fullbring's listeners on the NeoForge event bus. */
    public static void register(IEventBus bus) {
        bus.addListener(FullbringEvents::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || !SoulLogic.hasSoul(player)) {
            return;
        }
        if (player.tickCount % CARRY_TICKS == 0) {
            carry(player, SoulLogic.get(player));
        }
    }

    /**
     * One minute of a Fullbringer holding or wearing what it cherishes. The bond on the object
     * {@link FullbringLogic#pick} chooses grows by a minute, a new bond starting on an object that had none and a
     * whole bond given up for another object starting again (see {@link FullbringLogic#grown});
     * halfway the Fullbringer feels it; once whole the object is the one the soul cherishes, which awakens the
     * Fullbring the first time and otherwise only moves the soul's bond to it.
     *
     * @return the stack whose bond grew, or {@link ItemStack#EMPTY}
     */
    public static ItemStack carry(ServerPlayer player, SoulData data) {
        if (!FullbringLogic.canBond(data)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = FullbringLogic.pick(player, data);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        FullbringBond bond = FullbringLogic.bond(stack).orElse(null);
        if (bond == null) {
            bond = FullbringBond.start(player.getUUID(), UUID.randomUUID());
            // One object, one soul: a bonded object no longer stacks with others like it.
            stack.set(DataComponents.MAX_STACK_SIZE, 1);
        } else if (FullbringLogic.isAwakened(data) && FullbringLogic.isCherished(data, bond)) {
            return ItemStack.EMPTY;
        }
        int need = FullbringLogic.bondMinutes();
        int minutes = Math.min(need, FullbringLogic.grown(data, bond) + 1);
        stack.set(ModComponents.FULLBRING_BOND.get(), bond.withMinutes(minutes));
        if (minutes < need) {
            if (minutes == need / 2) {
                player.sendSystemMessage(Component.translatable("message.bleach.fullbring.stirs",
                        stack.getHoverName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            return stack;
        }
        data.setFullbring(data.fullbring().withCherished(bond.id()));
        if (FullbringLogic.isAwakened(data)) {
            player.sendSystemMessage(Component.translatable("message.bleach.fullbring.rebound",
                    stack.getHoverName()).withStyle(ChatFormatting.AQUA));
        } else {
            awaken(player, data, stack);
        }
        return stack;
    }

    /**
     * The first whole bond awakens the Fullbring: the first tier, more reiryoku, a title, a sound and a word
     * in chat.
     */
    private static void awaken(ServerPlayer player, SoulData data, ItemStack stack) {
        data.setTier(PowerPath.FULLBRING, 1);
        SoulLogic.grow(data, BleachConfig.get(BleachConfig.FULLBRING_AWAKEN_GROWTH));
        SpiritSenses.play(player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F, false);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(TITLE_FADE_IN, TITLE_STAY, TITLE_FADE_OUT));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("title.bleach.fullbring.subtitle")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.bleach.fullbring")));
        player.sendSystemMessage(Component.translatable("message.bleach.fullbring.awakened", stack.getHoverName())
                .withStyle(ChatFormatting.AQUA));
    }
}
