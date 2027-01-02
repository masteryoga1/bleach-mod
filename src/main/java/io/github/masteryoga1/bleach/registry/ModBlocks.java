package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.ArcadeMachineBlock;
import io.github.masteryoga1.bleach.block.BambooFountainBlock;
import io.github.masteryoga1.bleach.block.BonsaiBlock;
import io.github.masteryoga1.bleach.block.ClosetBlock;
import io.github.masteryoga1.bleach.block.CounterBlock;
import io.github.masteryoga1.bleach.block.CushionBlock;
import io.github.masteryoga1.bleach.block.DivisionBannerBlock;
import io.github.masteryoga1.bleach.block.DreamJarBlock;
import io.github.masteryoga1.bleach.block.EmperorsCupBlock;
import io.github.masteryoga1.bleach.block.FallenLeavesBlock;
import io.github.masteryoga1.bleach.block.FestivalLanternBlock;
import io.github.masteryoga1.bleach.block.FestivalLightBlock;
import io.github.masteryoga1.bleach.block.FireworkTubeBlock;
import io.github.masteryoga1.bleach.block.FishTankBlock;
import io.github.masteryoga1.bleach.block.FridgeBlock;
import io.github.masteryoga1.bleach.block.GardenCropBlock;
import io.github.masteryoga1.bleach.block.GardenLeavesBlock;
import io.github.masteryoga1.bleach.block.GardenSaplingBlock;
import io.github.masteryoga1.bleach.block.GoldfishBowlBlock;
import io.github.masteryoga1.bleach.block.HotPotBlock;
import io.github.masteryoga1.bleach.block.KoryuBlock;
import io.github.masteryoga1.bleach.block.LotusBlock;
import io.github.masteryoga1.bleach.block.LowTableBlock;
import io.github.masteryoga1.bleach.block.PaperLanternBlock;
import io.github.masteryoga1.bleach.block.RakedSandBlock;
import io.github.masteryoga1.bleach.block.RedBridgeBlock;
import io.github.masteryoga1.bleach.block.ReiokyuDaisBlock;
import io.github.masteryoga1.bleach.block.ReishiFootingBlock;
import io.github.masteryoga1.bleach.block.RicePlantBlock;
import io.github.masteryoga1.bleach.block.ScreenBlock;
import io.github.masteryoga1.bleach.block.SlidingDoorBlock;
import io.github.masteryoga1.bleach.block.SteppingStoneBlock;
import io.github.masteryoga1.bleach.block.StoneLanternBlock;
import io.github.masteryoga1.bleach.block.SquadFlagBlock;
import io.github.masteryoga1.bleach.block.StoveBlock;
import io.github.masteryoga1.bleach.block.SunGateBlock;
import io.github.masteryoga1.bleach.block.SwordRackBlock;
import io.github.masteryoga1.bleach.block.TailoringTableBlock;
import io.github.masteryoga1.bleach.block.TrophyBlock;
import io.github.masteryoga1.bleach.block.TrophyShelfBlock;
import io.github.masteryoga1.bleach.block.WicketBlock;
import io.github.masteryoga1.bleach.block.WisteriaBlossomsBlock;
import io.github.masteryoga1.bleach.garden.Bonsai;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.story.DreamJar;
import io.github.masteryoga1.bleach.trophy.Trophy;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BleachMod.MODID);

    public static final DeferredBlock<TailoringTableBlock> TAILORING_TABLE = BLOCKS.register("tailoring_table",
            () -> new TailoringTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM)));
    /** Hardened reishi under a player's feet. It has no item: only reishi footing places it. */
    public static final DeferredBlock<ReishiFootingBlock> REISHI_FOOTING = BLOCKS.register("reishi_footing",
            () -> new ReishiFootingBlock(ReishiFootingBlock.footingProperties()));
    /** Sekkiseki, the pale stone of the Seireiheki: no survival tool, blast, Wither or dragon breaks it. */
    public static final DeferredBlock<Block> SEKKISEKI = BLOCKS.registerSimpleBlock("sekkiseki",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F).isValidSpawn((state, level, pos, type) -> false));
    /** The Kōryū, the Dangai's walls of current: no collision, unbreakable, and no item, as only the lanes place it. */
    public static final DeferredBlock<KoryuBlock> KORYU = BLOCKS.register("koryu",
            () -> new KoryuBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission()
                    .forceSolidOn().strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> KoryuBlock.LIGHT).emissiveRendering((state, level, pos) -> true)
                    .isValidSpawn((state, level, pos, type) -> false)));
    /** The colour of the dust white sand sheds when nothing holds it up: bone white, a shade warm. */
    public static final int WHITE_SAND_DUST = 0xECE9E0;
    /** Hueco Mundo's white sand, which falls as sand does. */
    public static final DeferredBlock<ColoredFallingBlock> WHITE_SAND = BLOCKS.register("white_sand",
            () -> new ColoredFallingBlock(new ColorRGBA(WHITE_SAND_DUST), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW).instrument(NoteBlockInstrument.SNARE).strength(0.5F).sound(SoundType.SAND)));
    /** White sand pressed to stone, as sandstone is sand pressed. */
    public static final DeferredBlock<Block> WHITE_SANDSTONE = BLOCKS.registerSimpleBlock("white_sandstone",
            sandstone(0.8F, 0.8F));
    public static final DeferredBlock<Block> SMOOTH_WHITE_SANDSTONE = BLOCKS.registerSimpleBlock("smooth_white_sandstone",
            sandstone(2.0F, 6.0F));
    /** Hueco quartz, a white mineral laid as a pillar along an axis, as the quartz pillar is. */
    public static final DeferredBlock<RotatedPillarBlock> HUECO_QUARTZ = BLOCKS.register("hueco_quartz",
            () -> new RotatedPillarBlock(quartz()));
    public static final DeferredBlock<Block> HUECO_QUARTZ_BRICKS =
            BLOCKS.registerSimpleBlock("hueco_quartz_bricks", quartz());
    /** Las Noches' white stone, of its wall and towers: a fortress's, harder than any art carves at its defaults. */
    public static final DeferredBlock<Block> LAS_NOCHES_STONE = BLOCKS.registerSimpleBlock("las_noches_stone",
            lasNoches(MapColor.QUARTZ));
    /** Its white tiles, of the dome and the courses that cap a wall or a tower. */
    public static final DeferredBlock<Block> LAS_NOCHES_TILES = BLOCKS.registerSimpleBlock("las_noches_tiles",
            lasNoches(MapColor.QUARTZ));
    /** Its dark trim, the band under the top of a wall or a tower. */
    public static final DeferredBlock<Block> LAS_NOCHES_TRIM = BLOCKS.registerSimpleBlock("las_noches_trim",
            lasNoches(MapColor.COLOR_BLACK));
    /** Its sky, lining the dome's inner face and ringing the halls' floor: the fullest light, drawn unshaded. */
    public static final DeferredBlock<Block> LAS_NOCHES_SKY = BLOCKS.registerSimpleBlock("las_noches_sky",
            lasNoches(MapColor.COLOR_LIGHT_BLUE).lightLevel(state -> 15).emissiveRendering((state, level, pos) -> true));
    /** A screen of its control rooms, set in a wall of its stone, that shows what goes on in its halls. */
    public static final DeferredBlock<ScreenBlock> LAS_NOCHES_SCREEN = BLOCKS.register("las_noches_screen",
            () -> new ScreenBlock(lasNoches(MapColor.COLOR_PURPLE).lightLevel(state -> 10)));
    /** Seireitei's white plaster, the walls of its halls and barracks: stone-like, as white concrete is. */
    public static final DeferredBlock<Block> WHITE_PLASTER = BLOCKS.registerSimpleBlock("white_plaster",
            plaster(MapColor.SNOW));
    /** Black plaster, for the dark base of a white wall. */
    public static final DeferredBlock<Block> BLACK_PLASTER = BLOCKS.registerSimpleBlock("black_plaster",
            plaster(MapColor.COLOR_GRAY));
    /** Both plasters cut to stairs, slabs and walls: steps, plinths, and the low walls about a yard. */
    public static final DeferredBlock<StairBlock> WHITE_PLASTER_STAIRS = BLOCKS.register("white_plaster_stairs",
            () -> new StairBlock(WHITE_PLASTER.get().defaultBlockState(), plaster(MapColor.SNOW)));
    public static final DeferredBlock<SlabBlock> WHITE_PLASTER_SLAB = BLOCKS.register("white_plaster_slab",
            () -> new SlabBlock(plaster(MapColor.SNOW)));
    public static final DeferredBlock<WallBlock> WHITE_PLASTER_WALL = BLOCKS.register("white_plaster_wall",
            () -> new WallBlock(plaster(MapColor.SNOW).forceSolidOn()));
    public static final DeferredBlock<StairBlock> BLACK_PLASTER_STAIRS = BLOCKS.register("black_plaster_stairs",
            () -> new StairBlock(BLACK_PLASTER.get().defaultBlockState(), plaster(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<SlabBlock> BLACK_PLASTER_SLAB = BLOCKS.register("black_plaster_slab",
            () -> new SlabBlock(plaster(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<WallBlock> BLACK_PLASTER_WALL = BLOCKS.register("black_plaster_wall",
            () -> new WallBlock(plaster(MapColor.COLOR_GRAY).forceSolidOn()));
    /** Dark fired roof tiles in overlapping courses, as hard as bricks. */
    public static final DeferredBlock<Block> ROOF_TILES = BLOCKS.registerSimpleBlock("roof_tiles",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(2.0F, 6.0F).sound(SoundType.DEEPSLATE_TILES));
    public static final DeferredBlock<StairBlock> ROOF_TILE_STAIRS = BLOCKS.register("roof_tile_stairs",
            () -> new StairBlock(ROOF_TILES.get().defaultBlockState(),
                    BlockBehaviour.Properties.ofFullCopy(ROOF_TILES.get())));
    public static final DeferredBlock<SlabBlock> ROOF_TILE_SLAB = BLOCKS.register("roof_tile_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(ROOF_TILES.get())));
    /** Roof tiles as a wall, for the ridge along a roof's top. */
    public static final DeferredBlock<WallBlock> ROOF_TILE_WALL = BLOCKS.register("roof_tile_wall",
            () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(ROOF_TILES.get()).forceSolidOn()));
    /** Shōji, paper on a wooden lattice: a pane that joins panes, walls and full faces as glass does, and takes water. */
    public static final DeferredBlock<IronBarsBlock> SHOJI = BLOCKS.register("shoji", () -> new IronBarsBlock(paper(1.0F)));
    /** The shōji door's set: opened by hand, by redstone and by a wind charge, with bamboo's sounds. */
    public static final BlockSetType SHOJI_SET = new BlockSetType("bleach:shoji", true, true, true,
            BlockSetType.PressurePlateSensitivity.EVERYTHING, SoundType.BAMBOO_WOOD, SoundEvents.BAMBOO_WOOD_DOOR_CLOSE,
            SoundEvents.BAMBOO_WOOD_DOOR_OPEN, SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE, SoundEvents.BAMBOO_WOOD_TRAPDOOR_OPEN,
            SoundEvents.BAMBOO_WOOD_PRESSURE_PLATE_CLICK_OFF, SoundEvents.BAMBOO_WOOD_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_OFF, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON);
    /**
     * The shōji door, a shōji panel hung as a door: it swings on its hinge as any door does. Its set is registered as
     * the block is made, on the one thread NeoForge registers blocks on, as the set's map is not safe to share.
     */
    public static final DeferredBlock<DoorBlock> SHOJI_DOOR = BLOCKS.register("shoji_door",
            () -> new DoorBlock(BlockSetType.register(SHOJI_SET), paper(2.0F).pushReaction(PushReaction.DESTROY)));
    /** The sliding shōji door, of the shōji door's own set. */
    public static final DeferredBlock<SlidingDoorBlock> SLIDING_DOOR = BLOCKS.register("sliding_door",
            () -> new SlidingDoorBlock(SHOJI_SET, paper(2.0F).pushReaction(PushReaction.DESTROY)));
    /** Tatami, a straw mat laid as a block, its weave turned along the look of whoever laid it. */
    public static final DeferredBlock<GlazedTerracottaBlock> TATAMI = BLOCKS.register("tatami",
            () -> new GlazedTerracottaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.BANJO).strength(0.5F).sound(SoundType.GRASS).ignitedByLava()));
    /** A round paper lantern, as bright as a lantern, to hang or to stand. */
    public static final DeferredBlock<PaperLanternBlock> PAPER_LANTERN = BLOCKS.register("paper_lantern",
            () -> new PaperLanternBlock(paper(0.5F).mapColor(MapColor.COLOR_YELLOW).forceSolidOn().lightLevel(state -> 15).pushReaction(PushReaction.DESTROY)));
    /** A cushion for the floor, to sit on. */
    public static final DeferredBlock<CushionBlock> CUSHION = BLOCKS.register("cushion",
            () -> new CushionBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.3F).sound(SoundType.WOOL)
                    .noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)));
    /** A low table, with one thing on it. */
    public static final DeferredBlock<LowTableBlock> LOW_TABLE = BLOCKS.register("low_table", () -> new LowTableBlock(display(MapColor.COLOR_BROWN)));
    /** A lacquered rack for two swords. */
    public static final DeferredBlock<SwordRackBlock> SWORD_RACK = BLOCKS.register("sword_rack", () -> new SwordRackBlock(display(MapColor.COLOR_BLACK)));
    /** A shelf for four trophies, or anything else. */
    public static final DeferredBlock<TrophyShelfBlock> TROPHY_SHELF = BLOCKS.register("trophy_shelf", () -> new TrophyShelfBlock(display(MapColor.COLOR_BROWN)));
    /** Yukio's arcade machine, two blocks high, by which one goes to the Hollow arena. */
    public static final DeferredBlock<ArcadeMachineBlock> ARCADE_MACHINE = BLOCKS.register("arcade_machine",
            () -> new ArcadeMachineBlock(display(MapColor.COLOR_PURPLE).lightLevel(state -> state.getValue(ArcadeMachineBlock.HALF) == DoubleBlockHalf.UPPER ? 9 : 0)
                    .pushReaction(PushReaction.BLOCK)));
    /** A closet, two blocks high, where one gives one's clothes their look. */
    public static final DeferredBlock<ClosetBlock> CLOSET = BLOCKS.register("closet", () -> new ClosetBlock(display(MapColor.COLOR_BROWN).pushReaction(PushReaction.BLOCK)));
    /** A clay stove with an iron pot, on which the mod's dishes are cooked. */
    public static final DeferredBlock<StoveBlock> STOVE = BLOCKS.register("stove", () -> new StoveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
            .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(2.0F, 6.0F).noOcclusion().forceSolidOn()
            .lightLevel(state -> state.getValue(StoveBlock.PHASE).isHot() ? StoveBlock.LIGHT : 0)));
    /** A fridge, two blocks high, whose things a stove near it cooks with. */
    public static final DeferredBlock<FridgeBlock> FRIDGE = BLOCKS.register("fridge", () -> new FridgeBlock(display(MapColor.SNOW).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    /** A kitchen counter, with one thing on it. */
    public static final DeferredBlock<CounterBlock> COUNTER = BLOCKS.register("counter", () -> new CounterBlock(display(MapColor.COLOR_BROWN)));
    /** A hot pot on its burner, for friends to eat of. */
    public static final DeferredBlock<HotPotBlock> HOT_POT = BLOCKS.register("hot_pot", () -> new HotPotBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
            .strength(0.5F).sound(SoundType.DECORATED_POT).noOcclusion().lightLevel(state -> 5).pushReaction(PushReaction.DESTROY)));
    /** Paper tubes out of which a festival's rockets go up. */
    public static final DeferredBlock<FireworkTubeBlock> FIREWORK_TUBE = BLOCKS.register("firework_tube", () -> new FireworkTubeBlock(display(MapColor.COLOR_RED).strength(0.5F)
            .lightLevel(state -> state.getValue(FireworkTubeBlock.ROCKET) > 0 ? 8 : 0).pushReaction(PushReaction.DESTROY)));
    /** The light of a festival's lanterns, in the air; only Festival lays it, and it goes out by itself. */
    public static final DeferredBlock<FestivalLightBlock> FESTIVAL_LIGHT = BLOCKS.register("festival_light",
            () -> new FestivalLightBlock(BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().air().lightLevel(state -> 14)));
    /** Paper lanterns as the festival's are, for a house; and two goldfish won there, in their bowl. */
    public static final DeferredBlock<FestivalLanternBlock> RED_FESTIVAL_LANTERN = BLOCKS.register("red_festival_lantern", () -> lantern(MapColor.COLOR_RED)),
            WHITE_FESTIVAL_LANTERN = BLOCKS.register("white_festival_lantern", () -> lantern(MapColor.SAND));
    /** A squad's flag on a pole, and the same hung on a wall: small ones, and giant ones. */
    public static final DeferredBlock<SquadFlagBlock> SQUAD_FLAG = BLOCKS.register("squad_flag", () -> new SquadFlagBlock(SquadFlagBlock.Size.SMALL, flag())),
            SQUAD_WALL_FLAG = BLOCKS.register("squad_wall_flag", () -> new SquadFlagBlock.Wall(SquadFlagBlock.Size.SMALL, flag())),
            GIANT_SQUAD_FLAG = BLOCKS.register("giant_squad_flag", () -> new SquadFlagBlock(SquadFlagBlock.Size.GIANT, flag())),
            GIANT_SQUAD_WALL_FLAG = BLOCKS.register("giant_squad_wall_flag", () -> new SquadFlagBlock.Wall(SquadFlagBlock.Size.GIANT, flag()));
    public static final DeferredBlock<GoldfishBowlBlock> GOLDFISH_BOWL = BLOCKS.register("goldfish_bowl", () -> new GoldfishBowlBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WATER)
            .strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.DESTROY)));

    /** A tank for spirit fish; those that touch are one. */
    public static final DeferredBlock<FishTankBlock> FISH_TANK = BLOCKS.register("fish_tank", () -> new FishTankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WATER)
            .strength(0.5F).sound(SoundType.GLASS).noOcclusion().forceSolidOn().lightLevel(state -> 10).isValidSpawn(Blocks::never).isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false)));

    /** A garden's trees: as saplings, those in pots too, their leaves, and the leaves on the ground. */
    public static final Map<GardenTree, DeferredBlock<GardenSaplingBlock>> SAPLINGS = new EnumMap<>(GardenTree.class);
    public static final Map<GardenTree, DeferredBlock<FlowerPotBlock>> POTTED_SAPLINGS = new EnumMap<>(GardenTree.class);
    public static final Map<GardenTree, DeferredBlock<GardenLeavesBlock>> LEAVES = new EnumMap<>(GardenTree.class);
    public static final Map<GardenTree, DeferredBlock<FallenLeavesBlock>> FALLEN_LEAVES = new EnumMap<>(GardenTree.class);

    static {
        for (GardenTree tree : GardenTree.values()) {
            DeferredBlock<GardenSaplingBlock> sapling = BLOCKS.register(tree.sapling(), () -> new GardenSaplingBlock(tree, BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_SAPLING).mapColor(tree.colour())));
            SAPLINGS.put(tree, sapling);
            POTTED_SAPLINGS.put(tree, BLOCKS.register(tree.potted(), () -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, sapling, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_CHERRY_SAPLING))));
            LEAVES.put(tree, BLOCKS.register(tree.leaves(), () -> new GardenLeavesBlock(tree, BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES).mapColor(tree.colour()))));
            // What is built over them takes their place, as with grass: a tree drops some where one may want to build.
            FALLEN_LEAVES.put(tree, BLOCKS.register(tree.fallen(), () -> new FallenLeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.PINK_PETALS).mapColor(tree.colour()).replaceable())));
        }
    }

    /** What hangs down from a wisteria, or from a beam. */
    public static final DeferredBlock<WisteriaBlossomsBlock> WISTERIA_BLOSSOMS = BLOCKS.register("wisteria_blossoms",
            () -> new WisteriaBlossomsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.PINK_PETALS).mapColor(GardenTree.WISTERIA.colour())));
    /** Lotus flowers, for a pond. */
    public static final DeferredBlock<LotusBlock> PINK_LOTUS = BLOCKS.register("pink_lotus", ModBlocks::lotus), WHITE_LOTUS = BLOCKS.register("white_lotus", ModBlocks::lotus);
    /** A garden's ornaments: a lantern of stone, a bamboo fountain that knocks, sand with lines, stones to step on, a bridge, and tiny trees. */
    public static final DeferredBlock<StoneLanternBlock> STONE_LANTERN = BLOCKS.register("stone_lantern", () -> new StoneLanternBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(SoundType.STONE).noOcclusion().lightLevel(state -> 14)));
    public static final DeferredBlock<BambooFountainBlock> BAMBOO_FOUNTAIN = BLOCKS.register("bamboo_fountain", () -> new BambooFountainBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
            .strength(1.0F).sound(SoundType.BAMBOO_WOOD).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<RakedSandBlock> RAKED_SAND = BLOCKS.register("raked_sand", () -> new RakedSandBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.SNARE).strength(0.5F).sound(SoundType.SAND)));
    public static final DeferredBlock<SteppingStoneBlock> STEPPING_STONE = BLOCKS.register("stepping_stone", () -> new SteppingStoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM).strength(1.0F, 6.0F).sound(SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<RedBridgeBlock> RED_BRIDGE = BLOCKS.register("red_bridge", () -> new RedBridgeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
            .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    public static final Map<Bonsai, DeferredBlock<BonsaiBlock>> BONSAI = new EnumMap<>(Bonsai.class);

    static {
        for (Bonsai bonsai : Bonsai.values()) {
            BONSAI.put(bonsai, BLOCKS.register(bonsai.block(), () -> new BonsaiBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).instabreak().sound(SoundType.DECORATED_POT).noOcclusion().pushReaction(PushReaction.DESTROY))));
        }
    }

    /** A jar of dreams for each chapter of the story adventure. */
    public static final Map<DreamJar, DeferredBlock<DreamJarBlock>> DREAM_JARS = new EnumMap<>(DreamJar.class);

    static {
        for (DreamJar jar : DreamJar.values()) {
            DREAM_JARS.put(jar, BLOCKS.register(jar.block(), () -> new DreamJarBlock(jar, BlockBehaviour.Properties.of().mapColor(jar.map()).strength(0.3F).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> 12).pushReaction(PushReaction.DESTROY))));
        }
    }

    /** What grows in a garden. */
    public static final Map<GardenPlant, DeferredBlock<GardenCropBlock>> GARDEN_PLANTS = new EnumMap<>(GardenPlant.class);

    static {
        for (GardenPlant plant : GardenPlant.values()) {
            BlockBehaviour.Properties green = BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY);
            GARDEN_PLANTS.put(plant, BLOCKS.register(plant.block(), () -> plant == GardenPlant.RICE ? new RicePlantBlock(green) : new GardenCropBlock(plant, green)));
        }
    }

    private static BlockBehaviour.Properties flag() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.6F).sound(SoundType.WOOD).noCollission().ignitedByLava().pushReaction(PushReaction.DESTROY);
    }

    private static FestivalLanternBlock lantern(MapColor colour) {
        return new FestivalLanternBlock(BlockBehaviour.Properties.of().mapColor(colour).strength(0.3F).sound(SoundType.WOOL).noOcclusion().lightLevel(state -> 15).pushReaction(PushReaction.DESTROY));
    }

    /** A division's banner: cloth hung on the side of a block, as a wall banner is, with cloth's colour and sound. */
    public static final DeferredBlock<DivisionBannerBlock> DIVISION_BANNER = BLOCKS.register("division_banner",
            () -> new DivisionBannerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).forceSolidOn()
                    .instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).sound(SoundType.WOOL)
                    .ignitedByLava().pushReaction(PushReaction.DESTROY)));
    /**
     * A great gate of the Seireiheki, faced in Sekkiseki: as hard as the wall and as deaf to arts, and no piston moves
     * it. It drops nothing; only GateState lays it.
     */
    public static final DeferredBlock<Block> GREAT_GATE = BLOCKS.registerSimpleBlock("great_gate",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false));
    /**
     * The wicket through a gate house's right-hand pier: a dark wooden door that nothing breaks, opened by hand but not
     * from the Rukongai's side by a soul the gates bar.
     */
    public static final DeferredBlock<WicketBlock> WICKET = BLOCKS.register("wicket",
            () -> new WicketBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .instrument(NoteBlockInstrument.BASS).strength(-1.0F, 3600000.0F).noOcclusion().noLootTable()
                    .pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false)));
    /** Hell's rock, near black with a red grain: fire on it never goes out. As hard as deepslate. */
    public static final DeferredBlock<Block> HELL_STONE = BLOCKS.registerSimpleBlock("hell_stone",
            BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_HYPHAE).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(3.0F, 6.0F).sound(SoundType.NETHER_BRICKS));
    /** The black iron of Hell's great chains, which no blast breaks, nor the Wither. */
    public static final DeferredBlock<Block> BLACK_IRON = BLOCKS.registerSimpleBlock("black_iron",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops().strength(12.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK));
    /** Silbern stone, pale with frost, that the Schatten Bereich is built of; its paving, its pillars and its crest. */
    public static final DeferredBlock<Block> SILBERN_STONE = BLOCKS.registerSimpleBlock("silbern_stone", silbern());
    public static final DeferredBlock<StairBlock> SILBERN_STONE_STAIRS = BLOCKS.register("silbern_stone_stairs",
            () -> new StairBlock(SILBERN_STONE.get().defaultBlockState(), silbern()));
    public static final DeferredBlock<SlabBlock> SILBERN_STONE_SLAB = BLOCKS.register("silbern_stone_slab",
            () -> new SlabBlock(silbern()));
    public static final DeferredBlock<Block> SILBERN_TILES = BLOCKS.registerSimpleBlock("silbern_tiles", silbern());
    public static final DeferredBlock<RotatedPillarBlock> SILBERN_PILLAR = BLOCKS.register("silbern_pillar",
            () -> new RotatedPillarBlock(silbern()));
    public static final DeferredBlock<Block> SILBERN_CREST = BLOCKS.registerSimpleBlock("silbern_crest", silbern());
    /** The Gate of the Sun's light, the way out of the Schatten Bereich: no collision, unbreakable, and no item. */
    public static final DeferredBlock<SunGateBlock> SUN_GATE = BLOCKS.register("sun_gate",
            () -> new SunGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).noCollission().forceSolidOn()
                    .strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.BLOCK).noOcclusion()
                    .lightLevel(state -> 15).emissiveRendering((state, level, pos) -> true)
                    .isValidSpawn((state, level, pos, type) -> false)));
    /** The golden cup of the emperor's blood, beside his throne in Silbern: unbreakable, and no item. */
    public static final DeferredBlock<EmperorsCupBlock> EMPERORS_CUP = BLOCKS.register("emperors_cup",
            () -> new EmperorsCupBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F)
                    .noLootTable().pushReaction(PushReaction.BLOCK).noOcclusion().lightLevel(state -> 7).sound(SoundType.METAL)
                    .isValidSpawn((state, level, pos, type) -> false)));
    /** Reiōkyū stone, white with a vein of gold, that the Soul King Palace is built of; its paving, red pillars and crest. */
    public static final DeferredBlock<Block> REIOKYU_STONE = BLOCKS.registerSimpleBlock("reiokyu_stone", reiokyu(MapColor.QUARTZ));
    public static final DeferredBlock<StairBlock> REIOKYU_STONE_STAIRS = BLOCKS.register("reiokyu_stone_stairs",
            () -> new StairBlock(REIOKYU_STONE.get().defaultBlockState(), reiokyu(MapColor.QUARTZ)));
    public static final DeferredBlock<SlabBlock> REIOKYU_STONE_SLAB = BLOCKS.register("reiokyu_stone_slab",
            () -> new SlabBlock(reiokyu(MapColor.QUARTZ)));
    public static final DeferredBlock<Block> REIOKYU_TILES = BLOCKS.registerSimpleBlock("reiokyu_tiles", reiokyu(MapColor.QUARTZ));
    public static final DeferredBlock<RotatedPillarBlock> REIOKYU_PILLAR = BLOCKS.register("reiokyu_pillar",
            () -> new RotatedPillarBlock(reiokyu(MapColor.COLOR_RED)));
    public static final DeferredBlock<Block> REIOKYU_CREST = BLOCKS.registerSimpleBlock("reiokyu_crest", reiokyu(MapColor.GOLD));
    /** A dais of the Soul King Palace, that throws a soul to another island: unbreakable, and no item. */
    public static final DeferredBlock<ReiokyuDaisBlock> REIOKYU_DAIS = BLOCKS.register("reiokyu_dais",
            () -> new ReiokyuDaisBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F)
                    .noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> 12)
                    .isValidSpawn((state, level, pos, type) -> false)));

    /** The trophies, a block each: quick to take down by hand, and no blast breaks one. */
    public static final Map<Trophy, DeferredBlock<TrophyBlock>> TROPHIES = new EnumMap<>(Trophy.class);

    static {
        for (Trophy trophy : Trophy.values()) {
            TROPHIES.put(trophy, BLOCKS.register(trophy.block(), () -> new TrophyBlock(trophy, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(0.3F, 3600000.0F).noLootTable().noOcclusion().forceSolidOn()
                    .pushReaction(PushReaction.BLOCK).sound(SoundType.WOOD).isValidSpawn((state, level, pos, type) -> false))));
        }
    }

    private ModBlocks() {
    }

    /** What the Soul King Palace's stone is like: as hard as Silbern's, and strong against blasts. */
    private static BlockBehaviour.Properties reiokyu(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(2.0F, 12.0F).sound(SoundType.CALCITE);
    }

    /** What stone of the Schatten Bereich is like: a little harder than stone bricks, and it rings as calcite does. */
    private static BlockBehaviour.Properties silbern() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.ICE).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(2.0F, 8.0F).sound(SoundType.CALCITE);
    }

    /** What furniture that shows things is like: wood, but neither fire nor water takes it, or what is on it would be lost. */
    private static BlockBehaviour.Properties display(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASS).strength(1.5F).sound(SoundType.WOOD).noOcclusion().forceSolidOn();
    }

    /** Lets fire take the paper, cloth and straw blocks and what grows, with vanilla's odds for their kin, and a flower pot the saplings. Run on the main thread. */
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // As it does with any fish in a bucket.
            DispenserBlock.registerBehavior(ModItems.KOI_BUCKET.get(), DispenserBlock.DISPENSER_REGISTRY.get(Items.COD_BUCKET));
            FireBlock fire = (FireBlock) Blocks.FIRE;
            // Paper and cloth catch and burn as wool does; straw as a hay bale does.
            fire.setFlammable(SHOJI.get(), 30, 60);
            fire.setFlammable(SHOJI_DOOR.get(), 30, 60);
            fire.setFlammable(DIVISION_BANNER.get(), 30, 60);
            fire.setFlammable(SLIDING_DOOR.get(), 30, 60);
            fire.setFlammable(PAPER_LANTERN.get(), 30, 60);
            fire.setFlammable(CUSHION.get(), 30, 60);
            fire.setFlammable(TATAMI.get(), 60, 20);
            fire.setFlammable(WISTERIA_BLOSSOMS.get(), 60, 100);
            for (GardenTree tree : GardenTree.values()) {
                fire.setFlammable(LEAVES.get(tree).get(), 30, 60);
                fire.setFlammable(FALLEN_LEAVES.get(tree).get(), 60, 100);
                ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(SAPLINGS.get(tree).getId(), POTTED_SAPLINGS.get(tree));
            }
        });
    }

    /** White sandstone's properties, as sandstone's are, at this hardness and blast resistance. */
    private static BlockBehaviour.Properties sandstone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(hardness, resistance);
    }

    /** Hueco quartz's properties, as the quartz block's are. */
    private static BlockBehaviour.Properties quartz() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(0.8F);
    }

    private static LotusBlock lotus() {
        return new LotusBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD).randomTicks());
    }

    /** Las Noches' properties: stone of this colour on a map, a little harder than stone and as strong against blasts. */
    private static BlockBehaviour.Properties lasNoches(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(3.5F, 9.0F);
    }

    /** Plaster's properties, as white concrete's are, in this colour on a map. */
    private static BlockBehaviour.Properties plaster(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(1.8F);
    }

    /** Shōji's properties and its door's: paper on thin wood, at this hardness, lit by lava. */
    private static BlockBehaviour.Properties paper(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).instrument(NoteBlockInstrument.BASS)
                .strength(hardness).sound(SoundType.BAMBOO_WOOD).noOcclusion().ignitedByLava();
    }
}
