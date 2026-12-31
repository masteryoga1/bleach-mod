package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The textures of clothes that were given a look of their own at a closet ({@link ClothesLook}), made as they are first seen: from the
 * garment's own, the art script's sheet of what on it is cloth, what edge and how the light falls there, and the chosen picture's sheet.
 * A garment with no such sheet, or of another mod, keeps its own. And the clothes as items, whose cloth and edges are tinted.
 */
public final class ClothesTextures {
    /** So many looks are kept at once, more than are ever seen together; the one longest unseen makes room for the next. */
    private static final int KEPT = 192;
    private static final String WORN = "textures/models/armor/";
    static final ResourceLocation COAT = BleachMod.id(WORN + "coat.png");
    /** What a pixel of a parts sheet is: some other thing, which keeps its colours, cloth, or edge. */
    private static final int CLOTH = 128, EDGE = 255;
    /** No light and no shade, on a parts sheet, and what light and shade turn a colour towards: the art script's. */
    private static final int EVEN = 128, DAWN = 0xFFFAEC, DUSK = 0x22263E;
    /** A picture with no colour chosen shows light on dark cloth and dark on light. */
    private static final int LIGHT_INK = 0xF4F0E6, DARK_INK = 0x1E1E28;
    /** A worn sheet is this many units wide, whatever its pixels: a sleeve's and a leg's sides begin at 20 down and are 12 long. */
    private static final int UNITS = 64, SIDES = 20, END = 32;
    private static final int LEGS_END = 16, BODY_END = 40, ARMS_END = 56;
    /** How many units of a sleeve and of a trouser leg are left when they are cut short. */
    private static final int SHORT_SLEEVE = 5, SHORT_LEG = 7;
    /** How many pixels are torn off each column of a hem, over and over. */
    private static final int[] RAGS = {0, 2, 5, 3, 1, 4, 7, 5, 2, 0, 3, 6, 4, 1, 3, 1};

    /** The colours each garment was sewn in, its cloth's and its edges', for its item and the closet's page. */
    private record Sewn(int cloth, int edge) {
    }

    private record Key(ResourceLocation own, Item garment, ClothesLook look) {
    }

    /** A texture's pixels, as red, green and blue behind how solid each is. */
    private record Sheet(int wide, int high, int[] pixels) {
        /** The pixel in the place of this one of another sheet, whose pixels may be larger or smaller and which may go on below this one, where there is nothing. */
        int at(int x, int y, Sheet as) {
            int row = y * wide / as.wide;
            return row < high ? pixels[row * wide + x * wide / as.wide] : 0;
        }
    }

    private static final Map<Key, ResourceLocation> MADE = new LinkedHashMap<>(64, 0.75F, true);
    private static final Map<ResourceLocation, Optional<Sheet>> SHEETS = new HashMap<>();
    @Nullable
    private static Map<Item, Sewn> sewn;

    private ClothesTextures() {
    }

    // ---- As it was sewn ----

    private static Sewn sewn(Item garment) {
        if (sewn == null) {
            sewn = new LinkedHashMap<>();
            sew(0x1A1A1A, 0xF0F0EC, ModItems.SHIHAKUSHO_KOSODE);
            sew(0x1A1A1A, 0x343438, ModItems.SHIHAKUSHO_HAKAMA);
            sew(0xF0F0EC, 0xC4A064, ModItems.WARAJI);
            sew(0xF2F2EE, 0x2C4EA0, ModItems.ACADEMY_KOSODE);
            sew(0xF2F2EE, 0xAA282E, ModItems.ACADEMY_KOSODE_RED);
            sew(0x2C4EA0, 0x203A7C, ModItems.ACADEMY_HAKAMA);
            sew(0xAA282E, 0x801C22, ModItems.ACADEMY_HAKAMA_RED);
            sew(0xF4F6FA, 0x2854AA, ModItems.QUINCY_TUNIC, ModItems.QUINCY_TROUSERS, ModItems.QUINCY_SHOES);
            sew(0xF0F0EC, 0x222228, ModItems.WANDENREICH_CAP, ModItems.WANDENREICH_COAT, ModItems.WANDENREICH_TROUSERS, ModItems.WANDENREICH_BOOTS);
            sew(0xF2F2EE, 0x1E1E22, ModItems.ARRANCAR_JACKET, ModItems.ARRANCAR_HAKAMA);
            sew(0x1E1E22, 0xF2F2EE, ModItems.ARRANCAR_ZORI);
        }
        return sewn.getOrDefault(garment, new Sewn(0xFFFFFF, 0xFFFFFF));
    }

    @SafeVarargs
    private static void sew(int cloth, int edge, Supplier<? extends Item>... garments) {
        for (Supplier<? extends Item> garment : garments) {
            sewn.put(garment.get(), new Sewn(cloth, edge));
        }
    }

    /** The colour of this garment's cloth, chosen or its own. */
    static int cloth(ItemStack garment, ClothesLook look) {
        return look.cloth() != ClothesLook.OWN ? look.cloth() : sewn(garment.getItem()).cloth();
    }

    static int edge(ItemStack garment, ClothesLook look) {
        return look.edge() != ClothesLook.OWN ? look.edge() : sewn(garment.getItem()).edge();
    }

    /** The colour of the picture on it, chosen or one that shows on its cloth. */
    static int ink(ItemStack garment, ClothesLook look) {
        return look.ink() != ClothesLook.OWN ? look.ink() : isLight(cloth(garment, look)) ? DARK_INK : LIGHT_INK;
    }

    private static boolean isLight(int colour) {
        return 0.3 * (colour >> 16 & 0xFF) + 0.59 * (colour >> 8 & 0xFF) + 0.11 * (colour & 0xFF) > 110.0;
    }

    /** The sheet of a picture, white and grey on nothing, which lies on a worn sheet as it is. */
    static ResourceLocation picture(ClothesLook.Picture picture) {
        return BleachMod.id(WORN + "closet/picture/" + picture.getSerializedName() + ".png");
    }

    static void onItemColours(RegisterColorHandlersEvent.Item event) {
        sewn(ModItems.WARAJI.get());
        event.register((stack, layer) -> switch (layer) {
            case 0 -> 0xFF000000 | cloth(stack, Closet.look(stack));
            case 1 -> 0xFF000000 | edge(stack, Closet.look(stack));
            default -> -1;
        }, sewn.keySet().toArray(Item[]::new));
    }

    /** Tells an item's model whether it was given colours of its own, by which it is drawn in tinted parts. Run on the main thread. */
    static void addProperties() {
        sewn(ModItems.WARAJI.get());
        for (Item garment : sewn.keySet()) {
            ItemProperties.register(garment, BleachMod.id("dressed"), (stack, level, holder, seed) -> {
                ClothesLook look = Closet.look(stack);
                return look.cloth() != ClothesLook.OWN || look.edge() != ClothesLook.OWN ? 1.0F : 0.0F;
            });
        }
    }

    /** Says of armour what is seen in its place. */
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack armour = event.getItemStack(), seen = Closet.seen(armour);
        if (seen != armour) {
            event.getToolTip().add(1, (seen.isEmpty() ? Component.translatable("tooltip.bleach.closet.hidden") : Component.translatable("tooltip.bleach.closet.over", seen.getHoverName()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    static void onReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            MADE.values().forEach(Minecraft.getInstance().getTextureManager()::release);
            MADE.clear();
            SHEETS.clear();
        });
    }

    // ---- As it is worn ----

    /** What a coat of this colour is drawn with over a top of this look, with its edges and its picture. */
    static ResourceLocation coat(ClothesLook top, int colour) {
        ItemStack coat = ItemStack.EMPTY;
        ClothesLook look = new ClothesLook(colour, top.edge(), top.picture(), top.ink(), ClothesLook.Cut.WHOLE, Map.of());
        return of(coat, look, COAT, false);
    }

    /** What this garment is drawn with where it is worn, in place of its own texture. {@code legs}: on the inner sheet, which is that of trousers. */
    public static ResourceLocation of(ItemStack garment, ResourceLocation own, boolean legs) {
        return of(garment, Closet.look(garment), own, legs);
    }

    private static ResourceLocation of(ItemStack garment, ClothesLook dressed, ResourceLocation own, boolean legs) {
        // What is worn with it is not on the sheet.
        ClothesLook look = dressed.extras().isEmpty() ? dressed : dressed.withExtras(Map.of());
        if (look.isPlain() || !own.getPath().startsWith(WORN)) {
            return own;
        }
        Sheet flat = sheet(own), parts = sheet(own.withPath(path -> WORN + "closet/" + path.substring(WORN.length())));
        if (flat == null || parts == null) {
            return own;
        }
        Key key = new Key(own, garment.getItem(), look);
        ResourceLocation made = MADE.get(key);
        if (made == null) {
            made = make(garment, look, flat, parts, legs);
            MADE.put(key, made);
        }
        return made;
    }

    private static ResourceLocation make(ItemStack garment, ClothesLook look, Sheet flat, Sheet parts, boolean legs) {
        Sheet picture = look.picture() == ClothesLook.Picture.NONE ? null : sheet(picture(look.picture()));
        int[] from = cut(look.cut(), flat, legs);
        int ink = ink(garment, look);
        NativeImage image = new NativeImage(flat.wide, flat.high, true);
        for (int y = 0; y < flat.high; y++) {
            for (int x = 0; x < flat.wide; x++) {
                int source = from[y * flat.wide + x];
                if (source < 0) {
                    continue;
                }
                int colour = flat.pixels[source], part = parts.at(source % flat.wide, source / flat.wide, flat);
                int what = part >> 16 & 0xFF, chosen = what == CLOTH ? look.cloth() : what == EDGE ? look.edge() : ClothesLook.OWN;
                float light = ((part >> 8 & 0xFF) - EVEN) / 127.0F;
                if (chosen != ClothesLook.OWN) {
                    colour = colour & 0xFF000000 | lit(chosen, light);
                }
                int drawn = picture == null || what != CLOTH || colour >>> 24 == 0 ? 0 : picture.at(x, y, flat);
                if (drawn >>> 24 > 127) {
                    colour = colour & 0xFF000000 | lit(FastColor.ARGB32.multiply(0xFF000000 | ink, drawn | 0xFF000000), light);
                }
                image.setPixelRGBA(x, y, swapped(colour));
            }
        }
        return keep(image);
    }

    /** Where each pixel of a sheet cut like this comes from, or -1 where there is nothing left. */
    private static int[] cut(ClothesLook.Cut cut, Sheet flat, boolean legs) {
        int[] from = new int[flat.pixels.length];
        for (int each = 0; each < from.length; each++) {
            from[each] = each;
        }
        if (flat.wide < UNITS || flat.high < END * (flat.wide / UNITS)) {
            // A texture pack's sheet too small to cut stays whole.
            return from;
        }
        int unit = flat.wide / UNITS, left = (legs ? 0 : BODY_END) * unit, right = (legs ? LEGS_END : ARMS_END) * unit;
        switch (cut) {
            case WHOLE -> {
            }
            case BARE -> clear(from, flat, left, right, SIDES - 4, END, unit);
            case SHORT -> {
                int kept = (SIDES + (legs ? SHORT_LEG : SHORT_SLEEVE)) * unit;
                for (int x = left; x < right; x++) {
                    int hem = lowest(flat, x, unit);
                    // The hem goes up with the end of the sleeve, which is open below.
                    for (int row = 1; row <= 2 * unit && hem - row >= kept - row; row++) {
                        from[(kept - row) * flat.wide + x] = (hem - row) * flat.wide + x;
                    }
                }
                clear(from, flat, left, right, SIDES + (legs ? SHORT_LEG : SHORT_SLEEVE), END, unit);
                clear(from, flat, left + 8 * unit, left + 12 * unit, SIDES - 4, SIDES, unit);
            }
            case TORN -> {
                for (int x = legs ? 0 : LEGS_END * unit; x < right; x++) {
                    int hem = lowest(flat, x, unit), torn = RAGS[x * 2 / unit % RAGS.length] * unit / 2;
                    for (int y = Math.max(SIDES * unit, hem - torn); y < hem; y++) {
                        from[y * flat.wide + x] = -1;
                    }
                }
            }
        }
        return from;
    }

    private static void clear(int[] from, Sheet flat, int left, int right, int top, int bottom, int unit) {
        for (int y = top * unit; y < bottom * unit; y++) {
            for (int x = left; x < right; x++) {
                from[y * flat.wide + x] = -1;
            }
        }
    }

    /** The row under the last one of this column's side that has something on it. */
    private static int lowest(Sheet flat, int x, int unit) {
        int y = END * unit;
        while (y > SIDES * unit && flat.pixels[(y - 1) * flat.wide + x] >>> 24 == 0) {
            y--;
        }
        return y;
    }

    /** A colour in this much light, or, below 0, shade. */
    private static int lit(int colour, float light) {
        return FastColor.ARGB32.lerp(Math.min(1.0F, Math.abs(light)), colour, light < 0.0F ? DUSK : DAWN) & 0xFFFFFF;
    }

    /** Gives it to the game to draw with, under the name of the look longest unseen when there are enough. */
    private static ResourceLocation keep(NativeImage image) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        ResourceLocation name = BleachMod.id("closet/worn_" + MADE.size());
        if (MADE.size() >= KEPT) {
            Iterator<ResourceLocation> oldest = MADE.values().iterator();
            name = oldest.next();
            oldest.remove();
        }
        textures.register(name, new DynamicTexture(image));
        return name;
    }

    /** A picture of the game's keeps red and blue the other way round. */
    private static int swapped(int colour) {
        return FastColor.ABGR32.fromArgb32(colour);
    }

    @Nullable
    private static Sheet sheet(ResourceLocation name) {
        return SHEETS.computeIfAbsent(name, ClothesTextures::read).orElse(null);
    }

    private static Optional<Sheet> read(ResourceLocation name) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(name);
        if (resource.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
            int[] pixels = image.getPixelsRGBA();
            for (int each = 0; each < pixels.length; each++) {
                pixels[each] = swapped(pixels[each]);
            }
            return Optional.of(new Sheet(image.getWidth(), image.getHeight(), pixels));
        } catch (IOException broken) {
            BleachMod.LOGGER.warn("Clothes keep their own look, as {} cannot be read", name, broken);
            return Optional.empty();
        }
    }
}
