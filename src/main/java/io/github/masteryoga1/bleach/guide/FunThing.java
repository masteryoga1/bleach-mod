package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.festival.FestivalMask;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.story.DreamJar;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * What there is to do beside the big adventure, in the order of the page that shows it all ({@link FunBook}): of the games,
 * those anybody can play with bare hands come before the fights. Its words are
 * {@code guide.bleach.fun.<name>} and the same with {@code .how}. A new one needs those, a case in {@link FunBook}, and, if it
 * has a page of its own, one in the client's FunScreen.
 */
public enum FunThing {
    STORY("story", true, () -> ModItems.DREAM_JARS.get(DreamJar.PINK)),
    MISSION("missions", true, () -> Items.WRITABLE_BOOK),
    RACE("race", true, () -> Items.LEATHER_BOOTS),
    HIDE("hide", true, () -> ModItems.FESTIVAL_MASKS.get(FestivalMask.FOX)),
    HUNT("treasure", true, ModItems.TREASURE_MAP, "treasure_map"),
    ARENA("arena", true, ModItems.ARCADE_MACHINE, "arcade_machine"),
    TOURNAMENT("tournament", true, () -> ModItems.TROPHIES.get(Trophy.TOURNAMENT_GOLD)),
    PET("pets", true, ModItems.TEMARI, "temari"),
    RIDE("rides", true, () -> Items.SADDLE),
    FISH("fish", true, ModItems.SPIRIT_ROD, "spirit_rod", "fish_tank"),
    EMOTE("emote", true, () -> Items.JUKEBOX),
    CAMERA("album", true, ModItems.CAMERA, "camera"),
    SWORD("", false, ModItems.ASAUCHI),
    HOLLOW("", true, ModItems.MASK_FRAGMENT),
    BOW("", true, ModItems.QUINCY_CROSS),
    FULLBRING("", true, () -> Items.CLOCK),
    FESTIVAL("festival", false, ModItems.RED_FESTIVAL_LANTERN, "festival_poster", "firework_tube", "firework_shell_star", "sparkler"),
    SNOW("snow", true, () -> Items.SNOWBALL, "snow_doll"),
    COOK("", false, ModItems.STOVE, "stove", "fridge", "counter"),
    GARDEN("", false, () -> ModItems.GARDEN_CROPS.get(GardenPlant.STRAWBERRY), "rice", "daikon", "edamame", "strawberry", "tea_leaves", "watering_can", "maple_sapling", "ginkgo_sapling", "wisteria_sapling", "koi_bucket", "pink_lotus", "red_bridge", "stone_lantern", "bamboo_fountain", "stepping_stone", "raked_sand", "pine_bonsai"),
    CLOSET("", false, ModItems.CLOSET, "closet", "tailoring_table"),
    HOUSE("", false, ModItems.SHOJI_DOOR, "tatami", "shoji", "shoji_door", "sliding_door", "paper_lantern", "low_table", "cushion",
            "sword_rack", "white_plaster", "black_plaster", "roof_tiles"),
    TROPHY("", true, () -> ModItems.TROPHIES.get(Trophy.BANKAI), "trophy_shelf"),
    FRIENDS("friends", true, () -> Items.CAKE),
    SQUAD("squad", true, ModItems.SQUAD_FLAG, "squad_flag", "giant_squad_flag");

    public static final StreamCodec<ByteBuf, FunThing> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], FunThing::ordinal);

    private final String command;
    private final boolean page;
    private final Supplier<? extends ItemLike> icon;
    private final List<ResourceLocation> recipes;

    /**
     * @param command what one may type for it, without the slash, or empty
     * @param page    whether it has a page of its own to open
     * @param recipes what one builds or makes for it, by the names of the recipes
     */
    FunThing(String command, boolean page, Supplier<? extends ItemLike> icon, String... recipes) {
        this.command = command;
        this.page = page;
        this.icon = icon;
        this.recipes = Arrays.stream(recipes).map(BleachMod::id).toList();
    }

    private String key() {
        return "guide.bleach.fun." + name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable(key());
    }

    /** What it is. Where a key belongs to it, the words name that key as the player has it. */
    public Component how() {
        return switch (this) {
            case EMOTE, RIDE -> Component.translatable(key() + ".how", Component.keybind("key.bleach." + name().toLowerCase(Locale.ROOT)));
            default -> Component.translatable(key() + ".how");
        };
    }

    public String command() {
        return command;
    }

    public boolean hasPage() {
        return page;
    }

    public ItemStack icon() {
        return this == SWORD ? OwnSwords.shown(SwordDesign.PLAIN, true) : new ItemStack(icon.get());
    }

    public List<ResourceLocation> recipes() {
        return recipes;
    }
}
