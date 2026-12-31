package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.ClothesLook.Cut;
import io.github.masteryoga1.bleach.closet.ClothesLook.Picture;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The closet: what it gives a look to, how that look is kept, and whom it obeys. How it stands and falls is {@link FurnitureTests}'. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ClosetTests {
    private static final ClothesLook LOOK = new ClothesLook(0xE03C3C, 0x16161A, Picture.FLAMES, 0xF4E040, Cut.TORN);

    private ClosetTests() {
    }

    /** Every piece of the mod's clothes takes a look, is saved with it and sent with it, and can be made as it was; armour takes none. */
    @GameTest(template = "empty")
    public static void allClothesAreDressed(GameTestHelper helper) {
        List<Item> clothes = BuiltInRegistries.ITEM.stream().filter(item -> item.builtInRegistryHolder().is(BleachTags.CLOTHES)).toList();
        helper.assertTrue(clothes.size() == 17, "clothes are " + clothes);
        for (Item each : clothes) {
            EquipmentSlot slot = ((ArmorItem) each).getEquipmentSlot();
            ItemStack stack = new ItemStack(each), sewn = stack.copy();
            helper.assertTrue(Closet.look(stack).isPlain() && !Closet.dress(stack, slot, ClothesLook.PLAIN), each + " does not begin as it was sewn");
            helper.assertTrue(Closet.dress(stack, slot, LOOK) && Closet.look(stack).equals(LOOK.fitting(slot)) && !Closet.dress(stack, slot, LOOK), each + " looks " + Closet.look(stack));
            CompoundTag saved = (CompoundTag) stack.save(helper.getLevel().registryAccess());
            RegistryFriendlyByteBuf sent = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            ItemStack.STREAM_CODEC.encode(sent, stack);
            helper.assertTrue(ItemStack.matches(stack, ItemStack.parseOptional(helper.getLevel().registryAccess(), saved)) && ItemStack.matches(stack, ItemStack.STREAM_CODEC.decode(sent)),
                    each + " comes back otherwise");
            helper.assertTrue(Closet.dress(stack, slot, ClothesLook.PLAIN) && ItemStack.matches(stack, sewn), each + " is never again as it was sewn");
        }
        ItemStack iron = new ItemStack(Items.IRON_CHESTPLATE);
        helper.assertTrue(!Closet.dress(iron, EquipmentSlot.CHEST, LOOK) && !iron.has(ModComponents.CLOTHES_LOOK), "armour was dressed");
        helper.succeed();
    }

    /** What a piece cannot have it does not get: only a top loses its sleeves, only a top and trousers are cut; and a colour is needed for no picture. */
    @GameTest(template = "empty")
    public static void aLookFitsWhereItIsWorn(GameTestHelper helper) {
        for (Cut cut : Cut.values()) {
            for (EquipmentSlot slot : Closet.SLOTS) {
                boolean fits = cut == Cut.WHOLE || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS && cut != Cut.BARE;
                helper.assertTrue(LOOK.withCut(cut).fitting(slot).equals(LOOK.withCut(fits ? cut : Cut.WHOLE)), cut + " on the " + slot);
            }
        }
        helper.assertTrue(LOOK.withPicture(Picture.NONE).ink() == ClothesLook.OWN && new ClothesLook(-7, 0x7F112233, Picture.NONE, 5, Cut.WHOLE).equals(ClothesLook.PLAIN.withEdge(0x112233)),
                "colours are kept as they come");
        helper.succeed();
    }

    /** A look from a later version, with a picture this one does not know, is read as far as it is known, and the clothes stay. */
    @GameTest(template = "empty")
    public static void anUnknownPictureIsNone(GameTestHelper helper) {
        ClothesLook read = ClothesLook.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"cloth\": 255, \"picture\": \"of_tomorrow\", \"ink\": 4, \"edge\": \"red\", \"cut\": \"zigzag\"}")).getOrThrow();
        helper.assertTrue(read.equals(ClothesLook.PLAIN.withCloth(255)), "it was read as " + read);
        helper.succeed();
    }

    /** The closet obeys whoever stands by it, and only about what it asks for; it leaves armour alone; and it is marked once the clothes are the player's own. */
    @GameTest(template = "field")
    public static void itObeysWhoStandsByIt(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.SHIHAKUSHO_KOSODE.toStack());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.SHIHAKUSHO_HAKAMA.toStack());
        BlockPos spot = new BlockPos(4, 2, 4), at = helper.absolutePos(spot);
        List<Closet.Piece> pieces = List.of(new Closet.Piece(EquipmentSlot.HEAD, LOOK), new Closet.Piece(EquipmentSlot.CHEST, LOOK), new Closet.Piece(EquipmentSlot.FEET, LOOK));
        Closet.act(player, at, pieces);
        helper.assertTrue(Closet.look(player.getItemBySlot(EquipmentSlot.CHEST)).isPlain(), "there is no closet, and it was dressed");
        helper.setBlock(spot, ModBlocks.CLOSET.get());
        Closet.act(player, at, List.of(new Closet.Piece(EquipmentSlot.CHEST, ClothesLook.PLAIN)));
        helper.assertFalse(Milestones.has(player, Milestones.CLOSET), "it was marked with nothing changed");
        Closet.act(player, at, pieces);
        helper.assertTrue(Closet.look(player.getItemBySlot(EquipmentSlot.CHEST)).equals(LOOK), "the kosode was not dressed");
        helper.assertTrue(ItemStack.matches(player.getItemBySlot(EquipmentSlot.HEAD), new ItemStack(Items.IRON_HELMET)) && player.getItemBySlot(EquipmentSlot.FEET).isEmpty()
                && Closet.look(player.getItemBySlot(EquipmentSlot.LEGS)).isPlain(), "it changed what it was not asked to, or cannot");
        helper.assertTrue(Milestones.has(player, Milestones.CLOSET), "it was not marked");
        player.setPos(player.position().add(0.0, 0.0, -30.0));
        helper.assertFalse(Closet.isBy(player, at), "it is by the closet from afar");
        Closet.act(player, at, List.of(new Closet.Piece(EquipmentSlot.CHEST, ClothesLook.PLAIN)));
        helper.assertTrue(Closet.look(player.getItemBySlot(EquipmentSlot.CHEST)).equals(LOOK), "it was changed from afar");
        helper.succeed();
    }
}
