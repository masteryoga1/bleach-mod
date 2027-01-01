package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.ClothesLook.Cut;
import io.github.masteryoga1.bleach.closet.ClothesLook.Picture;
import io.github.masteryoga1.bleach.closet.Cover;
import io.github.masteryoga1.bleach.closet.Extra;
import io.github.masteryoga1.bleach.closet.Outfits;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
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
    private static final ClothesLook LOOK = new ClothesLook(0xE03C3C, 0x16161A, Picture.FLAMES, 0xF4E040, Cut.TORN, Map.of(Extra.STRAW_HAT, 0x2344A0, Extra.SCARF, 0xE03C3C));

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

    /** What a piece cannot have it does not get: only a top loses its sleeves and has extras, one in a place, only a top and trousers are cut; and a colour is needed for no picture. */
    @GameTest(template = "empty")
    public static void aLookFitsWhereItIsWorn(GameTestHelper helper) {
        for (Cut cut : Cut.values()) {
            for (EquipmentSlot slot : Closet.SLOTS) {
                boolean fits = cut == Cut.WHOLE || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS && cut != Cut.BARE;
                helper.assertTrue(LOOK.withCut(cut).fitting(slot).equals(LOOK.withCut(fits ? cut : Cut.WHOLE).withExtras(slot == EquipmentSlot.CHEST ? LOOK.extras() : Map.of())), cut + " on the " + slot);
            }
        }
        helper.assertTrue(LOOK.withPicture(Picture.NONE).ink() == ClothesLook.OWN && new ClothesLook(-7, 0x7F112233, Picture.NONE, 5, Cut.WHOLE, Map.of()).equals(ClothesLook.PLAIN.withEdge(0x112233)),
                "colours are kept as they come");
        ClothesLook dressed = LOOK.withExtra(Extra.BOW, 0xFFFFFF).withExtra(Extra.GLASSES, -1);
        helper.assertTrue(dressed.extras().equals(Map.of(Extra.BOW, 0xFFFFFF, Extra.GLASSES, Extra.GLASSES.colour(), Extra.SCARF, 0xE03C3C)) && dressed.without(Extra.BOW).extras().size() == 2,
                "a bow did not take the hat's place: " + dressed.extras());
        helper.succeed();
    }

    /** A look from a later version, with a picture this one does not know, is read as far as it is known, and the clothes stay. */
    @GameTest(template = "empty")
    public static void anUnknownPictureIsNone(GameTestHelper helper) {
        ClothesLook read = ClothesLook.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"cloth\": 255, \"picture\": \"of_tomorrow\", \"ink\": 4, \"edge\": \"red\", \"cut\": \"zigzag\", \"extras\": {\"jetpack\": 7, \"visor\": 9}}")).getOrThrow();
        helper.assertTrue(read.equals(ClothesLook.PLAIN.withCloth(255).withExtra(Extra.VISOR, 9)), "it was read as " + read);
        helper.succeed();
    }

    /** Clothes out of the bag are seen over armour, which stays what it was, and take colours there; and it can be seen again, with nothing left on it. */
    @GameTest(template = "field")
    public static void clothesGoOverArmour(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        BlockPos spot = new BlockPos(4, 2, 4), at = helper.absolutePos(spot);
        helper.setBlock(spot, ModBlocks.CLOSET.get());
        ItemStack helmet = new ItemStack(Items.IRON_HELMET), plate = new ItemStack(Items.IRON_CHESTPLATE), wings = new ItemStack(Items.ELYTRA);
        plate.setDamageValue(7);
        ItemStack kosode = ModItems.SHIHAKUSHO_KOSODE.toStack(), plateBefore = plate.copy();
        Closet.dress(kosode, EquipmentSlot.CHEST, LOOK);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.CHEST, plate);
        player.getInventory().setItem(20, kosode);
        player.getInventory().setItem(21, new ItemStack(Items.DIAMOND_CHESTPLATE));
        helper.assertTrue(Closet.seen(player, EquipmentSlot.CHEST) == plate && !Closet.dress(plate, EquipmentSlot.CHEST, LOOK), "bare armour is no clothes");
        Closet.act(player, at, Closet.Act.covers(List.of(new Closet.Over(EquipmentSlot.CHEST, 21), new Closet.Over(EquipmentSlot.HEAD, 20), new Closet.Over(EquipmentSlot.CHEST, 999), new Closet.Over(EquipmentSlot.LEGS, 20))));
        helper.assertTrue(ItemStack.matches(plate, plateBefore) && Closet.seen(helmet) == helmet, "it was covered with what is no garment for it");
        Closet.act(player, at, Closet.Act.covers(List.of(new Closet.Over(EquipmentSlot.CHEST, 20), new Closet.Over(EquipmentSlot.HEAD, Closet.NOTHING))));
        helper.assertTrue(ItemStack.matches(Closet.seen(player, EquipmentSlot.CHEST), kosode) && Closet.seen(player, EquipmentSlot.HEAD).isEmpty(), "seen over it is " + Closet.seen(player, EquipmentSlot.CHEST));
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE) && plate.getDamageValue() == 7 && player.getInventory().getItem(20) == kosode && Milestones.has(player, Milestones.CLOSET),
                "the armour, or the garment in the bag, is not what it was");
        helper.assertTrue(plate.getAttributeModifiers().equals(plateBefore.getAttributeModifiers()) && !plate.getAttributeModifiers().modifiers().isEmpty(), "under clothes it guards otherwise");
        CompoundTag saved = (CompoundTag) plate.save(helper.getLevel().registryAccess());
        helper.assertTrue(ItemStack.matches(ItemStack.parseOptional(helper.getLevel().registryAccess(), saved), plate), "it comes back otherwise");
        Closet.act(player, at, Closet.Act.looks(List.of(new Closet.Piece(EquipmentSlot.CHEST, ClothesLook.PLAIN.withCloth(0x2344A0)))));
        helper.assertTrue(Closet.look(Closet.seen(plate)).cloth() == 0x2344A0 && Closet.look(kosode).equals(LOOK), "the look over the armour did not change, or that in the bag did");
        plate.set(ModComponents.COVER, new Cover(BleachMod.id("of_tomorrow")));
        helper.assertTrue(Closet.seen(plate) == plate, "an unknown garment hides the armour");
        Closet.act(player, at, Closet.Act.covers(List.of(new Closet.Over(EquipmentSlot.CHEST, Closet.ARMOUR), new Closet.Over(EquipmentSlot.HEAD, Closet.ARMOUR))));
        helper.assertTrue(ItemStack.matches(plate, plateBefore) && ItemStack.matches(helmet, new ItemStack(Items.IRON_HELMET)), "something is left on the armour");
        player.setItemSlot(EquipmentSlot.CHEST, wings);
        Closet.act(player, at, Closet.Act.covers(List.of(new Closet.Over(EquipmentSlot.CHEST, 20))));
        helper.assertTrue(Closet.seen(wings).is(ModItems.SHIHAKUSHO_KOSODE.get()) && Closet.wings(wings) == wings, "wings bear no clothes, or clothes hide them");
        Closet.act(player, at, Closet.Act.covers(List.of(new Closet.Over(EquipmentSlot.CHEST, Closet.NOTHING))));
        helper.assertTrue(Closet.wings(wings).isEmpty(), "hidden wings are seen");
        helper.succeed();
    }

    /** A look kept in one of the places is put on again, over armour as on clothes, and is saved. */
    @GameTest(template = "field")
    public static void looksAreKept(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        BlockPos spot = new BlockPos(4, 2, 4), at = helper.absolutePos(spot);
        helper.setBlock(spot, ModBlocks.CLOSET.get());
        ItemStack kosode = ModItems.SHIHAKUSHO_KOSODE.toStack(), legs = new ItemStack(Items.IRON_LEGGINGS), boots = new ItemStack(Items.IRON_BOOTS), helmet = new ItemStack(Items.IRON_HELMET);
        player.setItemSlot(EquipmentSlot.CHEST, kosode);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.getInventory().setItem(20, ModItems.WARAJI.toStack());
        Closet.act(player, at, new Closet.Act(List.of(new Closet.Over(EquipmentSlot.FEET, 20), new Closet.Over(EquipmentSlot.HEAD, Closet.NOTHING)), List.of(new Closet.Piece(EquipmentSlot.CHEST, LOOK)), 1, -1));
        Outfits kept = player.getData(SoulAttachments.OUTFITS);
        helper.assertTrue(kept.kept().size() == Outfits.PLACES && kept.kept().get(0).parts().isEmpty() && kept.kept().get(1).parts().size() == 4, "kept is " + kept);
        helper.assertTrue(Outfits.CODEC.parse(JsonOps.INSTANCE, Outfits.CODEC.encodeStart(JsonOps.INSTANCE, kept).getOrThrow()).getOrThrow().equals(kept), "it comes back otherwise");
        Closet.act(player, at, new Closet.Act(List.of(new Closet.Over(EquipmentSlot.FEET, Closet.ARMOUR), new Closet.Over(EquipmentSlot.HEAD, Closet.ARMOUR), new Closet.Over(EquipmentSlot.LEGS, Closet.NOTHING)),
                List.of(new Closet.Piece(EquipmentSlot.CHEST, ClothesLook.PLAIN)), 7, -1));
        Closet.act(player, at, Closet.Act.wear(0));
        helper.assertTrue(player.getData(SoulAttachments.OUTFITS).equals(kept) && Closet.look(kosode).isPlain() && Closet.seen(boots) == boots, "a place that is none, or empty, did something");
        player.getInventory().setItem(20, ItemStack.EMPTY);
        Closet.act(player, at, Closet.Act.wear(1));
        helper.assertTrue(Closet.look(kosode).equals(LOOK) && Closet.seen(boots).is(ModItems.WARAJI.get()) && Closet.seen(helmet).isEmpty() && Closet.seen(legs) == legs, "the look kept was not put on");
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
        Closet.act(player, at, Closet.Act.looks(pieces));
        helper.assertTrue(Closet.look(player.getItemBySlot(EquipmentSlot.CHEST)).isPlain(), "there is no closet, and it was dressed");
        helper.setBlock(spot, ModBlocks.CLOSET.get());
        Closet.act(player, at, Closet.Act.looks(List.of(new Closet.Piece(EquipmentSlot.CHEST, ClothesLook.PLAIN))));
        helper.assertFalse(Milestones.has(player, Milestones.CLOSET), "it was marked with nothing changed");
        Closet.act(player, at, Closet.Act.looks(pieces));
        helper.assertTrue(Closet.look(player.getItemBySlot(EquipmentSlot.CHEST)).equals(LOOK), "the kosode was not dressed");
        helper.assertTrue(ItemStack.matches(player.getItemBySlot(EquipmentSlot.HEAD), new ItemStack(Items.IRON_HELMET)) && player.getItemBySlot(EquipmentSlot.FEET).isEmpty()
                && Closet.look(player.getItemBySlot(EquipmentSlot.LEGS)).isPlain(), "it changed what it was not asked to, or cannot");
        helper.assertTrue(Milestones.has(player, Milestones.CLOSET), "it was not marked");
        player.setPos(player.position().add(0.0, 0.0, -30.0));
        helper.assertFalse(Closet.isBy(player, at), "it is by the closet from afar");
        Closet.act(player, at, Closet.Act.looks(List.of(new Closet.Piece(EquipmentSlot.CHEST, ClothesLook.PLAIN))));
        helper.assertTrue(Closet.look(player.getItemBySlot(EquipmentSlot.CHEST)).equals(LOOK), "it was changed from afar");
        helper.succeed();
    }
}
