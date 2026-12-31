package io.github.masteryoga1.bleach.closet;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;

/**
 * What a closet does, for nothing and as often as a player likes: it changes the look of the mod's clothes that the player has on, shows
 * clothes out of its bag over its armour, and keeps looks to put on again. The server's side of its page, and what the page does at once.
 */
public final class Closet {
    /** Where clothes are worn, from the top down. */
    public static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    static final StreamCodec<ByteBuf, EquipmentSlot> SLOT_CODEC = ByteBufCodecs.idMapper(index -> SLOTS.get(Mth.clamp(index, 0, SLOTS.size() - 1)), SLOTS::indexOf);
    /** In place of a place in the bag: armour is to be seen as it is, or not at all. */
    public static final int ARMOUR = -1, NOTHING = -2;
    /** How much further than a hand reaches a player may step away with the page open. */
    private static final double LEEWAY = 4.0;

    /** A look for what is worn here. */
    public record Piece(EquipmentSlot slot, ClothesLook look) {
        static final StreamCodec<ByteBuf, Piece> STREAM_CODEC = StreamCodec.composite(SLOT_CODEC, Piece::slot, ClothesLook.STREAM_CODEC, Piece::look, Piece::new);
    }

    /** What is to be seen over the armour worn here: the garment in this place of the bag, or {@link #ARMOUR} or {@link #NOTHING}. */
    public record Over(EquipmentSlot slot, int from) {
        static final StreamCodec<ByteBuf, Over> STREAM_CODEC = StreamCodec.composite(SLOT_CODEC, Over::slot, ByteBufCodecs.VAR_INT, Over::from, Over::new);
    }

    /** What a page asks for: covers, then looks; and a place to keep the whole look in, and one to put a look on from, each -1 for none. */
    public record Act(List<Over> covers, List<Piece> looks, int keep, int wear) {
        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = StreamCodec.composite(Over.STREAM_CODEC.apply(ByteBufCodecs.list(SLOTS.size())), Act::covers,
                Piece.STREAM_CODEC.apply(ByteBufCodecs.list(SLOTS.size())), Act::looks, ByteBufCodecs.VAR_INT, Act::keep, ByteBufCodecs.VAR_INT, Act::wear, Act::new);

        public static Act looks(List<Piece> looks) {
            return new Act(List.of(), looks, -1, -1);
        }

        public static Act covers(List<Over> covers) {
            return new Act(covers, List.of(), -1, -1);
        }

        public static Act keep(int place) {
            return new Act(List.of(), List.of(), place, -1);
        }

        public static Act wear(int place) {
            return new Act(List.of(), List.of(), -1, place);
        }
    }

    private Closet() {
    }

    // ---- What is worn, and what is seen of it ----

    /** Whether this is one of the mod's garments. */
    public static boolean isClothes(ItemStack stack) {
        return stack.is(BleachTags.CLOTHES);
    }

    /** Whether this garment, or armour, is worn here. */
    public static boolean goesOn(ItemStack stack, EquipmentSlot slot) {
        return stack.getItem() instanceof Equipable worn && worn.getEquipmentSlot() == slot;
    }

    /** Whether this, worn here, is armour, or wings, that clothes can be seen over. */
    public static boolean isArmour(ItemStack stack, EquipmentSlot slot) {
        return (stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ElytraItem) && goesOn(stack, slot) && !isClothes(stack) && BleachConfig.get(BleachConfig.OVER_ARMOUR);
    }

    /** What others see of this where it is worn: itself, unless it is armour with clothes over it, or hidden. */
    public static ItemStack seen(ItemStack worn) {
        Cover cover = worn.get(ModComponents.COVER);
        return cover == null || !BleachConfig.get(BleachConfig.OVER_ARMOUR) ? worn : cover.over(worn);
    }

    /** What others see worn here. */
    public static ItemStack seen(LivingEntity wearer, EquipmentSlot slot) {
        return seen(wearer.getItemBySlot(slot));
    }

    /** What wings are drawn of this where it is worn: clothes over an elytra go under its wings, and only a hidden one has none. */
    public static ItemStack wings(ItemStack worn) {
        return Cover.HIDDEN.equals(worn.get(ModComponents.COVER)) && BleachConfig.get(BleachConfig.OVER_ARMOUR) ? ItemStack.EMPTY : worn;
    }

    /** Whether clothes are seen of this, whose look a closet can change: a garment, or armour with one over it. */
    public static boolean dresses(ItemStack worn) {
        return isClothes(seen(worn));
    }

    /** How it was made its wearer's own, or {@link ClothesLook#PLAIN}. */
    public static ClothesLook look(ItemStack stack) {
        return stack.getOrDefault(ModComponents.CLOTHES_LOOK, ClothesLook.PLAIN);
    }

    // ---- What changes it, on the server as on the page ----

    /** Gives it this look, as far as a piece worn here can have it; and says whether that changed anything. */
    public static boolean dress(ItemStack worn, EquipmentSlot slot, ClothesLook look) {
        ClothesLook fitting = look.fitting(slot);
        if (!dresses(worn) || fitting.equals(look(worn))) {
            return false;
        }
        if (fitting.isPlain()) {
            worn.remove(ModComponents.CLOTHES_LOOK);
        } else {
            worn.set(ModComponents.CLOTHES_LOOK, fitting);
        }
        return true;
    }

    /** Shows this garment, or nothing, over the armour worn here, in this look; or, for null, the armour as it is. */
    private static void cover(ItemStack armour, EquipmentSlot slot, @Nullable Cover cover, ClothesLook look) {
        armour.remove(ModComponents.CLOTHES_LOOK);
        if (cover == null) {
            armour.remove(ModComponents.COVER);
        } else {
            armour.set(ModComponents.COVER, cover);
            dress(armour, slot, look);
        }
    }

    /** Does this to the armour this player has on, if it has the garment in its bag, which stays there; and says whether it was done. */
    public static boolean cover(Player player, Over over) {
        ItemStack armour = player.getItemBySlot(over.slot());
        if (!isArmour(armour, over.slot())) {
            return false;
        }
        if (over.from() < 0) {
            cover(armour, over.slot(), over.from() == NOTHING ? Cover.HIDDEN : null, ClothesLook.PLAIN);
            return true;
        }
        ItemStack garment = over.from() < Inventory.INVENTORY_SIZE ? player.getInventory().getItem(over.from()) : ItemStack.EMPTY;
        if (!isClothes(garment) || !goesOn(garment, over.slot())) {
            return false;
        }
        cover(armour, over.slot(), Cover.of(garment.getItem()), look(garment));
        return true;
    }

    /** The whole look this player has now. */
    public static Outfits.Outfit outfit(Player player) {
        Map<EquipmentSlot, Outfits.Part> parts = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack worn = player.getItemBySlot(slot), seen = seen(worn);
            if (isClothes(seen) || isArmour(worn, slot)) {
                parts.put(slot, new Outfits.Part(seen.isEmpty() ? Cover.HIDDEN : Cover.of(seen.getItem()), look(seen)));
            }
        }
        return new Outfits.Outfit(parts);
    }

    /** Puts a kept look on again: its colours, pictures and cuts on the clothes this player wears, whichever they are, and all of it over its armour. */
    public static void wear(Player player, Outfits.Outfit outfit) {
        outfit.parts().forEach((slot, part) -> {
            ItemStack worn = player.getItemBySlot(slot);
            boolean clothes = part.garment().isClothes();
            if (isArmour(worn, slot)) {
                // Whatever armour was seen then, it is this that is seen now.
                cover(worn, slot, clothes || part.garment().equals(Cover.HIDDEN) ? part.garment() : null, part.look());
            } else if (clothes) {
                dress(worn, slot, part.look());
            }
        });
    }

    // ---- The server's side of the page ----

    /** Whether there is a closet here, and this player is by it. */
    public static boolean isBy(Player player, BlockPos closet) {
        return player.isAlive() && !player.isSpectator() && player.canInteractWithBlock(closet, LEEWAY) && player.level().getBlockState(closet).is(ModBlocks.CLOSET.get());
    }

    /** Opens the page of the closet here for this player. */
    public static void open(ServerPlayer player, BlockPos closet) {
        BleachNetwork.sendCloset(player, closet, player.getData(SoulAttachments.OUTFITS), true);
    }

    /** Does what a player's page asks for, unless it has gone from the closet: then its game, which showed the new look at once, is told how things are. */
    public static void act(ServerPlayer player, BlockPos closet, Act act) {
        if (!isBy(player, closet)) {
            player.inventoryMenu.sendAllDataToRemote();
            return;
        }
        Outfits.Outfit before = outfit(player);
        act.covers().forEach(over -> cover(player, over));
        act.looks().forEach(piece -> dress(player.getItemBySlot(piece.slot()), piece.slot(), piece.look()));
        Outfits outfits = player.getData(SoulAttachments.OUTFITS);
        if (act.wear() >= 0 && act.wear() < Outfits.PLACES) {
            wear(player, outfits.kept().get(act.wear()));
        }
        Outfits.Outfit now = outfit(player);
        if (act.keep() >= 0 && act.keep() < Outfits.PLACES) {
            outfits = outfits.with(act.keep(), now);
            player.setData(SoulAttachments.OUTFITS, outfits);
            BleachNetwork.sendCloset(player, closet, outfits, false);
        }
        // Clothes with a look of their own, or over armour. What was so before it came here was marked then.
        if (!now.equals(before) && SLOTS.stream().map(player::getItemBySlot).anyMatch(worn -> dresses(worn) && (!isClothes(worn) || !look(worn).isPlain()))) {
            Milestones.grant(player, Milestones.CLOSET);
        }
    }
}
