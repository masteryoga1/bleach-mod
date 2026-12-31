package io.github.masteryoga1.bleach.closet;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a closet does: it changes the look of the mod's clothes that a player has on, for nothing and as often as it likes. The server's side of its page. */
public final class Closet {
    /** Where clothes are worn, from the top down. */
    public static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    /** How much further than a hand reaches a player may step away with the page open. */
    private static final double LEEWAY = 4.0;

    /** A look for what is worn here. */
    public record Piece(EquipmentSlot slot, ClothesLook look) {
        public static final StreamCodec<ByteBuf, Piece> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.idMapper(index -> SLOTS.get(Mth.clamp(index, 0, SLOTS.size() - 1)), SLOTS::indexOf), Piece::slot, ClothesLook.STREAM_CODEC, Piece::look, Piece::new);
    }

    private Closet() {
    }

    /** Whether a closet can change this. */
    public static boolean dresses(ItemStack stack) {
        return stack.is(BleachTags.CLOTHES);
    }

    /** How it was made its wearer's own, or {@link ClothesLook#PLAIN}. */
    public static ClothesLook look(ItemStack stack) {
        return stack.getOrDefault(ModComponents.CLOTHES_LOOK, ClothesLook.PLAIN);
    }

    /** Gives it this look, as far as a piece worn here can have it; and says whether that changed anything. */
    public static boolean dress(ItemStack stack, EquipmentSlot slot, ClothesLook look) {
        ClothesLook fitting = look.fitting(slot);
        if (!dresses(stack) || fitting.equals(look(stack))) {
            return false;
        }
        if (fitting.isPlain()) {
            stack.remove(ModComponents.CLOTHES_LOOK);
        } else {
            stack.set(ModComponents.CLOTHES_LOOK, fitting);
        }
        return true;
    }

    /** Whether there is a closet here, and this player is by it. */
    public static boolean isBy(Player player, BlockPos closet) {
        return player.isAlive() && !player.isSpectator() && player.canInteractWithBlock(closet, LEEWAY) && player.level().getBlockState(closet).is(ModBlocks.CLOSET.get());
    }

    /** Opens the page of the closet here for this player. */
    public static void open(ServerPlayer player, BlockPos closet) {
        BleachNetwork.sendCloset(player, closet);
    }

    /** Does what a player's page asks for, unless it has gone from the closet: then its game, which showed the new look at once, is told how things are. */
    public static void act(ServerPlayer player, BlockPos closet, List<Piece> pieces) {
        if (!isBy(player, closet)) {
            player.inventoryMenu.sendAllDataToRemote();
            return;
        }
        boolean own = false;
        for (Piece piece : pieces) {
            ItemStack worn = player.getItemBySlot(piece.slot());
            own |= dress(worn, piece.slot(), piece.look()) && !look(worn).isPlain();
        }
        if (own) {
            Milestones.grant(player, Milestones.CLOSET);
        }
    }
}
