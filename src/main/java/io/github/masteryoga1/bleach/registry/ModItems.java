package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.DivisionBannerBlock;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.CajaNegacion;
import io.github.masteryoga1.bleach.festival.FestivalMask;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.food.Dish;
import io.github.masteryoga1.bleach.garden.Bonsai;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.hunt.Curio;
import io.github.masteryoga1.bleach.item.AcademyUniformItem;
import io.github.masteryoga1.bleach.item.ArrancarUniformItem;
import io.github.masteryoga1.bleach.item.CameraItem;
import io.github.masteryoga1.bleach.item.ChainOfHellItem;
import io.github.masteryoga1.bleach.item.CurioItem;
import io.github.masteryoga1.bleach.item.DenreishinkiItem;
import io.github.masteryoga1.bleach.item.DishItem;
import io.github.masteryoga1.bleach.item.EmptyGintoItem;
import io.github.masteryoga1.bleach.item.FestivalMaskItem;
import io.github.masteryoga1.bleach.item.FestivalPosterItem;
import io.github.masteryoga1.bleach.item.FireworkShellItem;
import io.github.masteryoga1.bleach.item.GardenCropItem;
import io.github.masteryoga1.bleach.item.GigaiItem;
import io.github.masteryoga1.bleach.item.GintoItem;
import io.github.masteryoga1.bleach.item.HellButterflyItem;
import io.github.masteryoga1.bleach.item.HollowBaitItem;
import io.github.masteryoga1.bleach.item.HotPotItem;
import io.github.masteryoga1.bleach.item.KoiBucketItem;
import io.github.masteryoga1.bleach.item.OkenItem;
import io.github.masteryoga1.bleach.item.PictureItem;
import io.github.masteryoga1.bleach.item.QuincyCrossItem;
import io.github.masteryoga1.bleach.item.QuincyGarbItem;
import io.github.masteryoga1.bleach.item.SanreiGloveItem;
import io.github.masteryoga1.bleach.item.SeeleSchneiderItem;
import io.github.masteryoga1.bleach.item.ShihakushoItem;
import io.github.masteryoga1.bleach.item.ShineiyakuItem;
import io.github.masteryoga1.bleach.item.SledItem;
import io.github.masteryoga1.bleach.item.SnowDollItem;
import io.github.masteryoga1.bleach.item.SoulCandyItem;
import io.github.masteryoga1.bleach.item.SparklerItem;
import io.github.masteryoga1.bleach.item.SpiritFishItem;
import io.github.masteryoga1.bleach.item.SpiritRodItem;
import io.github.masteryoga1.bleach.item.SquadFlagItem;
import io.github.masteryoga1.bleach.item.StarCookieItem;
import io.github.masteryoga1.bleach.item.StillSilverItem;
import io.github.masteryoga1.bleach.item.SubstituteBadgeItem;
import io.github.masteryoga1.bleach.item.SunKeyItem;
import io.github.masteryoga1.bleach.item.TemariItem;
import io.github.masteryoga1.bleach.item.TenshintaiItem;
import io.github.masteryoga1.bleach.item.TreasureMapItem;
import io.github.masteryoga1.bleach.item.WarDeclarationItem;
import io.github.masteryoga1.bleach.item.WateringCanItem;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.story.DreamJar;
import io.github.masteryoga1.bleach.trophy.Trophy;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's items. The creative tab lists them all, in this order. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BleachMod.MODID);

    /**
     * The nameless blade every Shinigami starts with, issued by the Academy and formed for a new
     * Substitute: an iron-tier katana that never breaks. Carried long enough it takes on its wielder's
     * soul, and once they learn its name it becomes their own zanpakutō, with the spirit's name, look
     * and Shikai. See {@link ZanpakutoItem}.
     */
    public static final DeferredItem<ZanpakutoItem> ASAUCHI = ITEMS.register("asauchi",
            () -> new ZanpakutoItem(Tiers.IRON, new Item.Properties()
                    .attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F))
                    .component(DataComponents.UNBREAKABLE, new Unbreakable(false))));

    /** The Shihakushō: black kosode, hakama, and waraji over tabi. See {@link ShihakushoItem}. */
    public static final DeferredItem<ShihakushoItem> SHIHAKUSHO_KOSODE = ITEMS.register("shihakusho_kosode",
            () -> new ShihakushoItem(ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<ShihakushoItem> SHIHAKUSHO_HAKAMA = ITEMS.register("shihakusho_hakama",
            () -> new ShihakushoItem(ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<ShihakushoItem> WARAJI = ITEMS.register("waraji",
            () -> new ShihakushoItem(ArmorItem.Type.BOOTS));

    /**
     * The Shin'ō Academy's uniform: a white kosode trimmed in blue or red and a hakama of that colour, each trim its own
     * item, which the Tailoring Table turns into the other. See {@link AcademyUniformItem}.
     */
    public static final DeferredItem<AcademyUniformItem> ACADEMY_KOSODE = ITEMS.register("academy_kosode",
            () -> new AcademyUniformItem(ArmorItem.Type.CHESTPLATE, false, ModItems.ACADEMY_KOSODE_RED));
    public static final DeferredItem<AcademyUniformItem> ACADEMY_KOSODE_RED = ITEMS.register("academy_kosode_red",
            () -> new AcademyUniformItem(ArmorItem.Type.CHESTPLATE, true, ModItems.ACADEMY_KOSODE));
    public static final DeferredItem<AcademyUniformItem> ACADEMY_HAKAMA = ITEMS.register("academy_hakama",
            () -> new AcademyUniformItem(ArmorItem.Type.LEGGINGS, false, ModItems.ACADEMY_HAKAMA_RED));
    public static final DeferredItem<AcademyUniformItem> ACADEMY_HAKAMA_RED = ITEMS.register("academy_hakama_red",
            () -> new AcademyUniformItem(ArmorItem.Type.LEGGINGS, true, ModItems.ACADEMY_HAKAMA));

    public static final DeferredItem<BlockItem> TAILORING_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.TAILORING_TABLE);
    public static final DeferredItem<BlockItem> SEKKISEKI = ITEMS.registerSimpleBlockItem(ModBlocks.SEKKISEKI);
    public static final DeferredItem<BlockItem> WHITE_SAND = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_SAND);
    public static final DeferredItem<BlockItem> WHITE_SANDSTONE = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_SANDSTONE);
    public static final DeferredItem<BlockItem> SMOOTH_WHITE_SANDSTONE =
            ITEMS.registerSimpleBlockItem(ModBlocks.SMOOTH_WHITE_SANDSTONE);
    public static final DeferredItem<BlockItem> HUECO_QUARTZ = ITEMS.registerSimpleBlockItem(ModBlocks.HUECO_QUARTZ);
    public static final DeferredItem<BlockItem> HUECO_QUARTZ_BRICKS =
            ITEMS.registerSimpleBlockItem(ModBlocks.HUECO_QUARTZ_BRICKS);
    public static final DeferredItem<BlockItem> LAS_NOCHES_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.LAS_NOCHES_STONE);
    public static final DeferredItem<BlockItem> LAS_NOCHES_TILES = ITEMS.registerSimpleBlockItem(ModBlocks.LAS_NOCHES_TILES);
    public static final DeferredItem<BlockItem> LAS_NOCHES_TRIM = ITEMS.registerSimpleBlockItem(ModBlocks.LAS_NOCHES_TRIM);
    public static final DeferredItem<BlockItem> LAS_NOCHES_SKY = ITEMS.registerSimpleBlockItem(ModBlocks.LAS_NOCHES_SKY);
    public static final DeferredItem<BlockItem> LAS_NOCHES_SCREEN = ITEMS.registerSimpleBlockItem(ModBlocks.LAS_NOCHES_SCREEN);
    public static final DeferredItem<BlockItem> WHITE_PLASTER = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_PLASTER);
    public static final DeferredItem<BlockItem> BLACK_PLASTER = ITEMS.registerSimpleBlockItem(ModBlocks.BLACK_PLASTER);
    public static final DeferredItem<BlockItem> WHITE_PLASTER_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_PLASTER_STAIRS);
    public static final DeferredItem<BlockItem> WHITE_PLASTER_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_PLASTER_SLAB);
    public static final DeferredItem<BlockItem> WHITE_PLASTER_WALL = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_PLASTER_WALL);
    public static final DeferredItem<BlockItem> BLACK_PLASTER_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.BLACK_PLASTER_STAIRS);
    public static final DeferredItem<BlockItem> BLACK_PLASTER_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.BLACK_PLASTER_SLAB);
    public static final DeferredItem<BlockItem> BLACK_PLASTER_WALL = ITEMS.registerSimpleBlockItem(ModBlocks.BLACK_PLASTER_WALL);
    public static final DeferredItem<BlockItem> ROOF_TILES = ITEMS.registerSimpleBlockItem(ModBlocks.ROOF_TILES);
    public static final DeferredItem<BlockItem> ROOF_TILE_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.ROOF_TILE_STAIRS);
    public static final DeferredItem<BlockItem> ROOF_TILE_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.ROOF_TILE_SLAB);
    public static final DeferredItem<BlockItem> ROOF_TILE_WALL = ITEMS.registerSimpleBlockItem(ModBlocks.ROOF_TILE_WALL);
    public static final DeferredItem<BlockItem> SHOJI = ITEMS.registerSimpleBlockItem(ModBlocks.SHOJI);
    /** The shōji door's item, which sets both halves down, as a door's does. */
    public static final DeferredItem<DoubleHighBlockItem> SHOJI_DOOR = ITEMS.register("shoji_door",
            () -> new DoubleHighBlockItem(ModBlocks.SHOJI_DOOR.get(), new Item.Properties()));
    public static final DeferredItem<DoubleHighBlockItem> SLIDING_DOOR = ITEMS.register("sliding_door",
            () -> new DoubleHighBlockItem(ModBlocks.SLIDING_DOOR.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TATAMI = ITEMS.registerSimpleBlockItem(ModBlocks.TATAMI);
    public static final DeferredItem<BlockItem> CUSHION = ITEMS.registerSimpleBlockItem(ModBlocks.CUSHION);
    public static final DeferredItem<BlockItem> PAPER_LANTERN = ITEMS.registerSimpleBlockItem(ModBlocks.PAPER_LANTERN);
    public static final DeferredItem<BlockItem> LOW_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.LOW_TABLE);
    public static final DeferredItem<BlockItem> SWORD_RACK = ITEMS.registerSimpleBlockItem(ModBlocks.SWORD_RACK);
    public static final DeferredItem<DoubleHighBlockItem> ARCADE_MACHINE = ITEMS.register("arcade_machine",
            () -> new DoubleHighBlockItem(ModBlocks.ARCADE_MACHINE.get(), new Item.Properties()));
    public static final DeferredItem<DoubleHighBlockItem> CLOSET = ITEMS.register("closet", () -> new DoubleHighBlockItem(ModBlocks.CLOSET.get(), new Item.Properties()));
    /** A ball for the little spirits to fetch. */
    public static final DeferredItem<TemariItem> TEMARI = ITEMS.register("temari", () -> new TemariItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final DeferredItem<BlockItem> TROPHY_SHELF = ITEMS.registerSimpleBlockItem(ModBlocks.TROPHY_SHELF);
    public static final DeferredItem<BlockItem> STOVE = ITEMS.registerSimpleBlockItem(ModBlocks.STOVE);
    public static final DeferredItem<DoubleHighBlockItem> FRIDGE = ITEMS.register("fridge", () -> new DoubleHighBlockItem(ModBlocks.FRIDGE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> COUNTER = ITEMS.registerSimpleBlockItem(ModBlocks.COUNTER);
    /** What is cooked on the stove. */
    public static final Map<Dish, DeferredItem<DishItem>> DISHES = new EnumMap<>(Dish.class);

    static {
        for (Dish dish : Dish.values()) {
            DISHES.put(dish, ITEMS.register(dish.getSerializedName(), () -> new DishItem(dish)));
        }
    }

    public static final DeferredItem<HotPotItem> HOT_POT = ITEMS.register("hot_pot", () -> new HotPotItem(ModBlocks.HOT_POT.get()));
    public static final DeferredItem<StarCookieItem> STAR_COOKIE = ITEMS.register("star_cookie", StarCookieItem::new);

    /** What spirit fish bite for, and each of them. */
    public static final DeferredItem<SpiritRodItem> SPIRIT_ROD = ITEMS.register("spirit_rod", SpiritRodItem::new);
    public static final Map<SpiritFish, DeferredItem<SpiritFishItem>> SPIRIT_FISH = new EnumMap<>(SpiritFish.class);

    static {
        for (SpiritFish fish : SpiritFish.values()) {
            SPIRIT_FISH.put(fish, ITEMS.register(fish.getSerializedName(), () -> new SpiritFishItem(fish)));
        }
    }

    public static final DeferredItem<BlockItem> FISH_TANK = ITEMS.registerSimpleBlockItem(ModBlocks.FISH_TANK);

    /** The festival's: a rocket, which bursts into what is written on it, the tube it goes up from, and a sparkler. */
    public static final DeferredItem<FireworkShellItem> FIREWORK_SHELL = ITEMS.register("firework_shell", FireworkShellItem::new);
    public static final DeferredItem<BlockItem> FIREWORK_TUBE = ITEMS.registerSimpleBlockItem(ModBlocks.FIREWORK_TUBE);
    public static final DeferredItem<SparklerItem> SPARKLER = ITEMS.register("sparkler", SparklerItem::new);

    public static final DeferredItem<FestivalPosterItem> FESTIVAL_POSTER = ITEMS.register("festival_poster", FestivalPosterItem::new);
    /** Has it snow on the town. */
    public static final DeferredItem<SnowDollItem> SNOW_DOLL = ITEMS.register("snow_doll", SnowDollItem::new);
    /** A sled to put down and ride. */
    public static final DeferredItem<SledItem> SLED = ITEMS.register("sled", SledItem::new);
    /** Takes pictures, which are kept in an album. */
    public static final DeferredItem<CameraItem> CAMERA = ITEMS.register("camera", CameraItem::new);
    /** One of its pictures on paper, to hang on a wall. */
    public static final DeferredItem<PictureItem> PICTURE = ITEMS.register("picture", PictureItem::new);

    /** The map of a treasure hunt, and the little treasures there are to find. */
    public static final DeferredItem<TreasureMapItem> TREASURE_MAP = ITEMS.register("treasure_map", TreasureMapItem::new);
    public static final Map<Curio, DeferredItem<CurioItem>> CURIOS = new EnumMap<>(Curio.class);

    static {
        for (Curio curio : Curio.values()) {
            CURIOS.put(curio, ITEMS.register(curio.getSerializedName(), () -> new CurioItem(curio)));
        }
    }
    /** What is eaten there. */
    public static final DeferredItem<Item> CANDY_APPLE = snack("candy_apple", 4, 0.4F), COTTON_CANDY = snack("cotton_candy", 2, 0.2F), TAKOYAKI = snack("takoyaki", 6, 0.6F);

    private static DeferredItem<Item> snack(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible().build()));
    }

    /** What its games bring, and what its prize stall gives for that: masks. */
    public static final DeferredItem<Item> FESTIVAL_TICKET = ITEMS.registerSimpleItem("festival_ticket");
    public static final Map<FestivalMask, DeferredItem<FestivalMaskItem>> FESTIVAL_MASKS = new EnumMap<>(FestivalMask.class);

    static {
        for (FestivalMask mask : FestivalMask.values()) {
            FESTIVAL_MASKS.put(mask, ITEMS.register(mask.item(), FestivalMaskItem::new));
        }
    }

    public static final DeferredItem<BlockItem> RED_FESTIVAL_LANTERN = ITEMS.registerSimpleBlockItem(ModBlocks.RED_FESTIVAL_LANTERN), WHITE_FESTIVAL_LANTERN = ITEMS.registerSimpleBlockItem(ModBlocks.WHITE_FESTIVAL_LANTERN),
            GOLDFISH_BOWL = ITEMS.registerSimpleBlockItem(ModBlocks.GOLDFISH_BOWL);
    public static final DeferredItem<SquadFlagItem> SQUAD_FLAG = ITEMS.register("squad_flag", () -> new SquadFlagItem(ModBlocks.SQUAD_FLAG.get(), ModBlocks.SQUAD_WALL_FLAG.get(), new Item.Properties().stacksTo(16))),
            GIANT_SQUAD_FLAG = ITEMS.register("giant_squad_flag", () -> new SquadFlagItem(ModBlocks.GIANT_SQUAD_FLAG.get(), ModBlocks.GIANT_SQUAD_WALL_FLAG.get(), new Item.Properties().stacksTo(16)));
    /** What the garden's plants give, each its own seed. */
    public static final Map<GardenPlant, DeferredItem<GardenCropItem>> GARDEN_CROPS = new EnumMap<>(GardenPlant.class);

    static {
        for (GardenPlant plant : GardenPlant.values()) {
            GARDEN_CROPS.put(plant, ITEMS.register(plant.item(), () -> new GardenCropItem(plant, ModBlocks.GARDEN_PLANTS.get(plant).get())));
        }
    }

    public static final DeferredItem<WateringCanItem> WATERING_CAN = ITEMS.register("watering_can", WateringCanItem::new);
    /** The blocks of the garden's trees. */
    public static final Map<GardenTree, DeferredItem<BlockItem>> SAPLINGS = new EnumMap<>(GardenTree.class), LEAVES = new EnumMap<>(GardenTree.class), FALLEN_LEAVES = new EnumMap<>(GardenTree.class);

    static {
        for (GardenTree tree : GardenTree.values()) {
            SAPLINGS.put(tree, ITEMS.registerSimpleBlockItem(ModBlocks.SAPLINGS.get(tree)));
            LEAVES.put(tree, ITEMS.registerSimpleBlockItem(ModBlocks.LEAVES.get(tree)));
            FALLEN_LEAVES.put(tree, ITEMS.registerSimpleBlockItem(ModBlocks.FALLEN_LEAVES.get(tree)));
        }
    }

    public static final DeferredItem<BlockItem> WISTERIA_BLOSSOMS = ITEMS.registerSimpleBlockItem(ModBlocks.WISTERIA_BLOSSOMS);
    /** A garden's ornaments. */
    public static final DeferredItem<BlockItem> STONE_LANTERN = ITEMS.registerSimpleBlockItem(ModBlocks.STONE_LANTERN), BAMBOO_FOUNTAIN = ITEMS.registerSimpleBlockItem(ModBlocks.BAMBOO_FOUNTAIN),
            RED_BRIDGE = ITEMS.registerSimpleBlockItem(ModBlocks.RED_BRIDGE), STEPPING_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.STEPPING_STONE), RAKED_SAND = ITEMS.registerSimpleBlockItem(ModBlocks.RAKED_SAND);
    public static final Map<Bonsai, DeferredItem<BlockItem>> BONSAI = new EnumMap<>(Bonsai.class);

    static {
        ModBlocks.BONSAI.forEach((bonsai, block) -> BONSAI.put(bonsai, ITEMS.registerSimpleBlockItem(block)));
    }

    /** What Mugi gives for the chapters of the story adventure. */
    public static final Map<DreamJar, DeferredItem<BlockItem>> DREAM_JARS = new EnumMap<>(DreamJar.class);

    static {
        ModBlocks.DREAM_JARS.forEach((jar, block) -> DREAM_JARS.put(jar, ITEMS.registerSimpleBlockItem(block)));
    }

    /** What a garden's pond has in it. */
    public static final DeferredItem<KoiBucketItem> KOI_BUCKET = ITEMS.register("koi_bucket", KoiBucketItem::new);
    public static final DeferredItem<PlaceOnWaterBlockItem> PINK_LOTUS = ITEMS.register("pink_lotus", () -> new PlaceOnWaterBlockItem(ModBlocks.PINK_LOTUS.get(), new Item.Properties())),
            WHITE_LOTUS = ITEMS.register("white_lotus", () -> new PlaceOnWaterBlockItem(ModBlocks.WHITE_LOTUS.get(), new Item.Properties()));

    /** The division banner's item: the First's, unless its block state names another division. */
    public static final DeferredItem<BlockItem> DIVISION_BANNER = ITEMS.register("division_banner",
            () -> new BlockItem(ModBlocks.DIVISION_BANNER.get(), new Item.Properties()
                    .component(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                            .with(DivisionBannerBlock.DIVISION, DivisionBannerBlock.Division.FIRST))));
    public static final DeferredItem<BlockItem> GREAT_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.GREAT_GATE);
    /** The wicket's item, which sets both halves down, as a door's does. */
    public static final DeferredItem<DoubleHighBlockItem> WICKET = ITEMS.register("wicket",
            () -> new DoubleHighBlockItem(ModBlocks.WICKET.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> HELL_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.HELL_STONE);
    public static final DeferredItem<BlockItem> BLACK_IRON = ITEMS.registerSimpleBlockItem(ModBlocks.BLACK_IRON);
    public static final DeferredItem<BlockItem> SILBERN_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.SILBERN_STONE);
    public static final DeferredItem<BlockItem> SILBERN_STONE_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.SILBERN_STONE_STAIRS);
    public static final DeferredItem<BlockItem> SILBERN_STONE_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.SILBERN_STONE_SLAB);
    public static final DeferredItem<BlockItem> SILBERN_TILES = ITEMS.registerSimpleBlockItem(ModBlocks.SILBERN_TILES);
    public static final DeferredItem<BlockItem> SILBERN_PILLAR = ITEMS.registerSimpleBlockItem(ModBlocks.SILBERN_PILLAR);
    public static final DeferredItem<BlockItem> SILBERN_CREST = ITEMS.registerSimpleBlockItem(ModBlocks.SILBERN_CREST);
    public static final DeferredItem<BlockItem> REIOKYU_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.REIOKYU_STONE);
    public static final DeferredItem<BlockItem> REIOKYU_STONE_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.REIOKYU_STONE_STAIRS);
    public static final DeferredItem<BlockItem> REIOKYU_STONE_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.REIOKYU_STONE_SLAB);
    public static final DeferredItem<BlockItem> REIOKYU_TILES = ITEMS.registerSimpleBlockItem(ModBlocks.REIOKYU_TILES);
    public static final DeferredItem<BlockItem> REIOKYU_PILLAR = ITEMS.registerSimpleBlockItem(ModBlocks.REIOKYU_PILLAR);
    public static final DeferredItem<BlockItem> REIOKYU_CREST = ITEMS.registerSimpleBlockItem(ModBlocks.REIOKYU_CREST);

    /** The soul pager every Shinigami carries. See {@link DenreishinkiItem}. */
    public static final DeferredItem<DenreishinkiItem> DENREISHINKI = ITEMS.register("denreishinki",
            () -> new DenreishinkiItem(new Item.Properties().stacksTo(1)));

    /** The Hell Butterfly that guides a Shinigami through a Senkaimon. See {@link HellButterflyItem}. */
    public static final DeferredItem<HellButterflyItem> HELL_BUTTERFLY = ITEMS.register("hell_butterfly",
            () -> new HellButterflyItem(new Item.Properties().stacksTo(1)));

    /**
     * The silver cross handed down in Quincy families. In Quincy hands it draws the Heilig Bogen, a bow
     * of reishi; to anyone else it is only silver. See {@link QuincyCrossItem}.
     */
    public static final DeferredItem<QuincyCrossItem> QUINCY_CROSS = ITEMS.register("quincy_cross",
            () -> new QuincyCrossItem(new Item.Properties().stacksTo(1)));

    /** The white Quincy garb, trimmed in blue: tunic, trousers and shoes. See {@link QuincyGarbItem}. */
    public static final DeferredItem<QuincyGarbItem> QUINCY_TUNIC = ITEMS.register("quincy_tunic",
            () -> new QuincyGarbItem(ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<QuincyGarbItem> QUINCY_TROUSERS = ITEMS.register("quincy_trousers",
            () -> new QuincyGarbItem(ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<QuincyGarbItem> QUINCY_SHOES = ITEMS.register("quincy_shoes",
            () -> new QuincyGarbItem(ArmorItem.Type.BOOTS));

    /**
     * The Wandenreich uniform, white with black bands: cap, coat, trousers and boots. The coat,
     * trousers and boots count as Quincy garb, mixed with the white garb or not; the cap is only for
     * the look. See {@link QuincyGarbItem}.
     */
    public static final DeferredItem<QuincyGarbItem> WANDENREICH_CAP = ITEMS.register("wandenreich_cap",
            () -> new QuincyGarbItem(ModArmorMaterials.WANDENREICH, ArmorItem.Type.HELMET));
    public static final DeferredItem<QuincyGarbItem> WANDENREICH_COAT = ITEMS.register("wandenreich_coat",
            () -> new QuincyGarbItem(ModArmorMaterials.WANDENREICH, ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<QuincyGarbItem> WANDENREICH_TROUSERS = ITEMS.register("wandenreich_trousers",
            () -> new QuincyGarbItem(ModArmorMaterials.WANDENREICH, ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<QuincyGarbItem> WANDENREICH_BOOTS = ITEMS.register("wandenreich_boots",
            () -> new QuincyGarbItem(ModArmorMaterials.WANDENREICH, ArmorItem.Type.BOOTS));

    /**
     * The white Arrancar uniform: a jacket with a black sash, a hakama, and zōri over black tabi. Only for
     * the look. See {@link ArrancarUniformItem}.
     */
    public static final DeferredItem<ArrancarUniformItem> ARRANCAR_JACKET = ITEMS.register("arrancar_jacket",
            () -> new ArrancarUniformItem(ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<ArrancarUniformItem> ARRANCAR_HAKAMA = ITEMS.register("arrancar_hakama",
            () -> new ArrancarUniformItem(ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<ArrancarUniformItem> ARRANCAR_ZORI = ITEMS.register("arrancar_zori",
            () -> new ArrancarUniformItem(ArmorItem.Type.BOOTS));

    /**
     * The Sanrei Glove, handed down to a Quincy of the third tier: worn, it fights every draw until a
     * week of training masters it, and torn off it burns the power out in Letzt Stil. Wearing it puts
     * it on the soul, not in a slot. See {@link SanreiGloveItem}.
     */
    public static final DeferredItem<SanreiGloveItem> SANREI_GLOVE = ITEMS.register("sanrei_glove",
            () -> new SanreiGloveItem(new Item.Properties().stacksTo(1)));

    /**
     * A Seele Schneider hilt. In a restored Quincy's main hand it forms a blade of reishi; in the
     * other hand it is loosed from Ginrei Kojaku. See {@link SeeleSchneiderItem}.
     */
    public static final DeferredItem<SeeleSchneiderItem> SEELE_SCHNEIDER = ITEMS.register("seele_schneider",
            () -> new SeeleSchneiderItem(new Item.Properties().stacksTo(16)));

    /** A silver tube waiting to be filled with reishi. See {@link EmptyGintoItem}. */
    public static final DeferredItem<EmptyGintoItem> EMPTY_GINTO = ITEMS.register("empty_ginto",
            () -> new EmptyGintoItem(new Item.Properties().stacksTo(16)));

    /** A Gintō full of stored reishi, broken to cast a spell, even with the power sealed. See {@link GintoItem}. */
    public static final DeferredItem<GintoItem> GINTO = ITEMS.register("ginto",
            () -> new GintoItem(new Item.Properties().stacksTo(16)));

    /**
     * A shard of a Hollow's mask, knocked loose by a player's fresh crack (see
     * {@link io.github.masteryoga1.bleach.soul.MaskFragments}). Its only use is Hollow Bait, so it
     * needs no class of its own, only a line of tooltip.
     */
    public static final DeferredItem<Item> MASK_FRAGMENT = ITEMS.register("mask_fragment",
            () -> new Item(new Item.Properties().stacksTo(64)) {
                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                            TooltipFlag flag) {
                    tooltip.add(Component.translatable("tooltip.bleach.mask_fragment").withStyle(ChatFormatting.GRAY));
                }
            });

    /** A mask fragment, a filled Gintō and bone meal: crushed, it draws Hollows. See {@link HollowBaitItem}. */
    public static final DeferredItem<HollowBaitItem> HOLLOW_BAIT = ITEMS.register("hollow_bait",
            () -> new HollowBaitItem(new Item.Properties().stacksTo(16)));

    /** A Soul Candy, or Gikongan: eaten, it knocks the soul out of its body. See {@link SoulCandyItem}. */
    public static final DeferredItem<SoulCandyItem> SOUL_CANDY = ITEMS.register("soul_candy",
            () -> new SoulCandyItem(new Item.Properties().stacksTo(16)));

    /** Shin'eiyaku: a black pill that brings a stolen Bankai back. See {@link ShineiyakuItem}. */
    public static final DeferredItem<ShineiyakuItem> SHINEIYAKU = ITEMS.register("shineiyaku",
            () -> new ShineiyakuItem(new Item.Properties().stacksTo(16)));

    /** An arrowhead of still silver, which shuts the eyes of The Almighty. See {@link StillSilverItem}. */
    public static final DeferredItem<StillSilverItem> STILL_SILVER = ITEMS.register("still_silver",
            () -> new StillSilverItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    /** A gigai, folded: a body for a soul that has none. See {@link GigaiItem}. */
    public static final DeferredItem<GigaiItem> GIGAI = ITEMS.register("gigai",
            () -> new GigaiItem(new Item.Properties().stacksTo(1)));

    /** A Substitute Shinigami's badge. See {@link SubstituteBadgeItem}. */
    public static final DeferredItem<SubstituteBadgeItem> SUBSTITUTE_BADGE = ITEMS.register("substitute_badge",
            () -> new SubstituteBadgeItem(new Item.Properties().stacksTo(1)));

    /** A Tenshintai, folded, to be set down as the doll. See {@link TenshintaiItem}. */
    public static final DeferredItem<TenshintaiItem> TENSHINTAI = ITEMS.register("tenshintai",
            () -> new TenshintaiItem(new Item.Properties().stacksTo(1)));

    /**
     * An Arrancar's zanpakutō: the torn piece of its mask, become a sealed blade that holds its Hollow power.
     * An iron-tier katana that never breaks, forged for one soul only: an older copy crumbles, and a lost one
     * forms again (see {@link io.github.masteryoga1.bleach.soul.ArrancarEvents}). It has no Shikai and is
     * no Shinigami's blade, so it stays out of the zanpakutō tag. One from the creative tab belongs to nobody
     * and is a plain katana.
     */
    public static final DeferredItem<SwordItem> ARRANCAR_BLADE = ITEMS.register("arrancar_blade",
            () -> new SwordItem(Tiers.IRON, new Item.Properties()
                    .attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F))
                    .component(DataComponents.UNBREAKABLE, new Unbreakable(false))) {
                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                            TooltipFlag flag) {
                    tooltip.add(Component.translatable("tooltip.bleach.arrancar_blade").withStyle(ChatFormatting.GRAY));
                }
            });

    /**
     * The Espada's cube: used on a creature with a Hollow hole, from behind, it shuts it away
     * ({@link CajaNegacion#use}). Every seated Espada is given one, and it crumbles in anyone else's hands (see
     * {@link io.github.masteryoga1.bleach.soul.EspadaLedger}), so it needs no class of its own.
     */
    public static final DeferredItem<Item> CAJA_NEGACION = ITEMS.register("caja_negacion",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON)) {
                @Override
                public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                              InteractionHand hand) {
                    // An empty main hand already gave a pledged Fracción the click (its status or dismiss); the
                    // client cannot tell it is pledged, so it sends the off hand's turn too, which must not close on it.
                    if (hand == InteractionHand.OFF_HAND && player.getMainHandItem().isEmpty()
                            && target instanceof ArrancarNpc npc && npc.isPledged()) {
                        return InteractionResult.PASS;
                    }
                    return CajaNegacion.useCube(player, target);
                }

                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                            TooltipFlag flag) {
                    tooltip.add(Component.translatable("tooltip.bleach.caja_negacion").withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredItem<DeferredSpawnEggItem> ACADEMY_INSTRUCTOR_SPAWN_EGG = ITEMS.register(
            "academy_instructor_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.ACADEMY_INSTRUCTOR, 0x1A1A1A, 0xF2F2F2, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> WOUNDED_SHINIGAMI_SPAWN_EGG = ITEMS.register(
            "wounded_shinigami_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.WOUNDED_SHINIGAMI, 0x1A1A1A, 0x8B1A1A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> DUTY_SHINIGAMI_SPAWN_EGG = ITEMS.register(
            "duty_shinigami_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.DUTY_SHINIGAMI, 0x1A1A1A, 0x4A6FA5, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> QUINCY_ELDER_SPAWN_EGG = ITEMS.register(
            "quincy_elder_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.QUINCY_ELDER, 0xF2F2F2, 0x2E4A8A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> QUINCY_HUNTER_SPAWN_EGG = ITEMS.register(
            "quincy_hunter_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.QUINCY_HUNTER, 0xF2F2F2, 0x3A6FD8, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SPIDER_HOLLOW_SPAWN_EGG = ITEMS.register(
            "spider_hollow_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SPIDER_HOLLOW, 0x1E1C22, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> HEXAPODUS_SPAWN_EGG = ITEMS.register(
            "hexapodus_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.HEXAPODUS, 0x68745C, 0xD6782A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> HOUND_HOLLOW_SPAWN_EGG = ITEMS.register(
            "hound_hollow_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.HOUND_HOLLOW, 0x2A282E, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SERPENT_HOLLOW_SPAWN_EGG = ITEMS.register(
            "serpent_hollow_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SERPENT_HOLLOW, 0x28342C, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BAT_HOLLOW_SPAWN_EGG = ITEMS.register(
            "bat_hollow_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.BAT_HOLLOW, 0x3A3040, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BRUTE_HOLLOW_SPAWN_EGG = ITEMS.register(
            "brute_hollow_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.BRUTE_HOLLOW, 0x4A3A34, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SCORPION_HOLLOW_SPAWN_EGG = ITEMS.register(
            "scorpion_hollow_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SCORPION_HOLLOW, 0x8A7A5C, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SAND_LIZARD_SPAWN_EGG = ITEMS.register(
            "sand_lizard_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SAND_LIZARD, 0xD8CDB0, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> FISHBONE_D_SPAWN_EGG = ITEMS.register(
            "fishbone_d_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.FISHBONE_D, 0x464E5A, 0xEAE6DA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> PLUS_SPAWN_EGG = ITEMS.register(
            "plus_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.PLUS, 0xB4C8D8, 0x6E6E6E, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ARRANCAR_SPAWN_EGG = ITEMS.register(
            "arrancar_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.ARRANCAR, 0xF0F0EC, 0x1A1A1A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> KISUKE_URAHARA_SPAWN_EGG = ITEMS.register(
            "kisuke_urahara_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.KISUKE_URAHARA, 0x2E5A3A, 0xEDEDE0, new Item.Properties()));
    /** A link of the chain that held a sinner in Hell, left as the ground takes it back. */
    public static final DeferredItem<Item> HELL_LINK = ITEMS.registerSimpleItem("hell_link");
    /** Links of Hell on a hook of black iron. See {@link ChainOfHellItem}. */
    public static final DeferredItem<ChainOfHellItem> CHAIN_OF_HELL = ITEMS.register("chain_of_hell",
            () -> new ChainOfHellItem(new Item.Properties().durability(400).fireResistant()));
    /** Off the leader of the Wandenreich's patrols. See {@link WarDeclarationItem}. */
    public static final DeferredItem<WarDeclarationItem> WAR_DECLARATION = ITEMS.register("war_declaration",
            () -> new WarDeclarationItem(new Item.Properties().stacksTo(16)));

    /** The Sun Key, off the Wandenreich, which opens the way into the Schatten Bereich. See {@link SunKeyItem}. */
    public static final DeferredItem<SunKeyItem> SUN_KEY = ITEMS.register("sun_key",
            () -> new SunKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** The Ōken, from the Royal Guard, which calls a Tenchūren down. See {@link OkenItem}. */
    public static final DeferredItem<OkenItem> OKEN = ITEMS.register("oken",
            () -> new OkenItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final DeferredItem<DeferredSpawnEggItem> SOLDAT_SPAWN_EGG = ITEMS.register(
            "soldat_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SOLDAT, 0xF0F0EC, 0x2854AA, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BAZZ_B_SPAWN_EGG = ITEMS.register(
            "bazz_b_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.BAZZ_B, 0xF0F0EC, 0xE0567A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BAMBIETTA_SPAWN_EGG = ITEMS.register(
            "bambietta_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.BAMBIETTA, 0xF0F0EC, 0x2A2A34, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> AS_NODT_SPAWN_EGG = ITEMS.register(
            "as_nodt_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.AS_NODT, 0xF0F0EC, 0x3C1E50, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MASK_DE_MASCULINE_SPAWN_EGG = ITEMS.register(
            "mask_de_masculine_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.MASK_DE_MASCULINE, 0xF0F0EC, 0xFFD23C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CANDICE_SPAWN_EGG = ITEMS.register(
            "candice_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.CANDICE, 0xF0F0EC, 0xA8E86A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ASKIN_SPAWN_EGG = ITEMS.register(
            "askin_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.ASKIN, 0xF0F0EC, 0xC85AC8, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GREMMY_SPAWN_EGG = ITEMS.register(
            "gremmy_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.GREMMY, 0xF0F0EC, 0xF2DC8C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> LILLE_BARRO_SPAWN_EGG = ITEMS.register(
            "lille_barro_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.LILLE_BARRO, 0xF0F0EC, 0x2F5A46, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> PERNIDA_SPAWN_EGG = ITEMS.register(
            "pernida_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.PERNIDA, 0xF0F0EC, 0x8C2434, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GERARD_SPAWN_EGG = ITEMS.register(
            "gerard_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.GERARD, 0xF0F0EC, 0xE2B04C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> HASCHWALTH_SPAWN_EGG = ITEMS.register(
            "haschwalth_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.HASCHWALTH, 0xF0F0EC, 0xE8D48C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> YHWACH_SPAWN_EGG = ITEMS.register(
            "yhwach_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.YHWACH, 0x1A1216, 0x8C1020, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> KOI_SPAWN_EGG = ITEMS.register(
            "koi_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.KOI, 0xF6F2EA, 0xE0482C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> TOGABITO_SPAWN_EGG = ITEMS.register(
            "togabito_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.TOGABITO, 0x4A4246, 0x8C1E14, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> KUSHANADA_SPAWN_EGG = ITEMS.register(
            "kushanada_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.KUSHANADA, 0xC9BFA8, 0x26242A, new Item.Properties()));

    /** The trophies, which no fire burns. */
    public static final Map<Trophy, DeferredItem<BlockItem>> TROPHIES = new EnumMap<>(Trophy.class);

    static {
        ModBlocks.TROPHIES.forEach((trophy, block) -> TROPHIES.put(trophy,
                ITEMS.registerSimpleBlockItem(block, new Item.Properties().rarity(trophy.rarity()).fireResistant())));
    }

    private ModItems() {
    }
}
