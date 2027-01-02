package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.DivisionBannerBlock;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.item.FireworkShellItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BleachMod.MODID);

    /** One tab holding every item this mod registers, in registration order (see {@link #fill}). */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BLEACH = TABS.register("bleach",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.bleach"))
                    .icon(() -> ModItems.ASAUCHI.get().getDefaultInstance())
                    .displayItems(ModCreativeTabs::fill)
                    .build());

    /** A second tab with only what can be set down, so that whoever builds a house finds it all together (see {@link #fillBuilding}). */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BUILDING = TABS.register("building",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.bleach.building"))
                    .icon(() -> ModItems.SHOJI_DOOR.get().getDefaultInstance())
                    .withTabsBefore(BLEACH.getKey())
                    .displayItems(ModCreativeTabs::fillBuilding)
                    .build());

    private ModCreativeTabs() {
    }

    /**
     * Lists every item this mod registers, in registration order, with the division banner once for each division and
     * the firework once for each kind, in order, and without the picture. It reads only the item registry and writes only to the output it is given.
     */
    public static void fill(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        for (DeferredHolder<Item, ? extends Item> item : ModItems.ITEMS.getEntries()) {
            if (item.get() == ModItems.DIVISION_BANNER.get()) {
                for (DivisionBannerBlock.Division division : DivisionBannerBlock.Division.values()) {
                    output.accept(DivisionBannerBlock.stack(division));
                }
            } else if (item.get() == ModItems.FIREWORK_SHELL.get()) {
                for (Firework kind : Firework.values()) {
                    output.accept(FireworkShellItem.of(kind, 1));
                }
            } else if (item.get() != ModItems.PICTURE.get()) {
                // A picture is printed from an album: one without is an empty sheet.
                output.accept(item.get());
            }
        }
    }

    /** Lists the blocks among them, in the same order. */
    public static void fillBuilding(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        fill(parameters, (stack, visibility) -> {
            if (stack.getItem() instanceof BlockItem) {
                output.accept(stack, visibility);
            }
        });
    }
}
