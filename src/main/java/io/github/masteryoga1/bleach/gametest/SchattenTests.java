package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.SunGateBlock;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.soul.ChainEvents;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.MenosBody;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SchattenTravel;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.gen.SchattenHouses;
import io.github.masteryoga1.bleach.world.gen.Silbern;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Schatten Bereich: the world and its type, its ground at three seeds, the city's plan and houses, blocks, and who comes and goes. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SchattenTests {
    private static final long[] SEEDS = {0L, 4242L, 90210L};

    private SchattenTests() {
    }

    private static ServerLevel shadow(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        helper.assertTrue(shadow != null, "the test server has no Schatten Bereich");
        return shadow;
    }

    @GameTest(template = "empty")
    public static void schattenTypeAndWorld(GameTestHelper helper) {
        ServerLevel shadow = shadow(helper);
        helper.assertTrue(BleachWorlds.isSpiritWorld(BleachWorlds.SCHATTEN_BEREICH)
                        && shadow.dimensionTypeRegistration().is(BleachWorlds.SCHATTEN_BEREICH_TYPE)
                        && shadow.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                        && generator.generatorSettings().is(BleachWorlds.SCHATTEN_BEREICH_NOISE),
                "the Schatten Bereich is no spirit world made from its files");
        DimensionType type = shadow.dimensionType();
        helper.assertTrue(!type.ultraWarm() && !type.natural() && !type.hasSkyLight() && !type.hasCeiling()
                        && type.coordinateScale() == 1.0 && type.fixedTime().equals(OptionalLong.of(18_000L))
                        && !type.bedWorks() && !type.respawnAnchorWorks() && !type.hasRaids() && type.minY() == 0
                        && type.height() == 320 && type.effectsLocation().equals(BleachMod.id("schatten_bereich")),
                "the Schatten Bereich is not a cold world with no sky, day, bed or anchor, 320 blocks high");
        helper.assertTrue(QuincyLogic.dimensionDensity(BleachWorlds.SCHATTEN_BEREICH) == 2.0,
                "the reishi there is " + QuincyLogic.dimensionDensity(BleachWorlds.SCHATTEN_BEREICH) + " as dense as in the Human World");
        // Throws on a feature order cycle, as the first chunk decorated there would.
        shadow.getChunkSource().getGenerator().validate();
        helper.succeed();
    }

    /** The city's ground is level in every world, and beyond its wall the ice rises. */
    @GameTest(template = "empty")
    public static void schattenGroundIsLevelInTheWall(GameTestHelper helper) {
        NoiseBasedChunkGenerator generator =
                (NoiseBasedChunkGenerator) SoulSocietyTests.stem(helper, "schatten_bereich").generator();
        ServerLevel shadow = shadow(helper);
        for (long seed : SEEDS) {
            RandomState noise = SoulSocietyTests.noise(helper, BleachWorlds.SCHATTEN_BEREICH_NOISE, seed);
            int high = 0;
            for (int i = 0; i < 256; i++) {
                double angle = Math.PI * 2.0 * i / 256.0;
                int in = i * 97 % SchattenPlan.WALL_OUTER_RADIUS, out = 470 + i * 7;
                int x = (int) (Math.cos(angle) * in), z = (int) (Math.sin(angle) * in);
                int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, shadow, noise);
                helper.assertTrue(ground == SchattenPlan.GROUND_Y, "the city's ground at (" + x + ", " + z + ") is at " + ground);
                x = (int) (Math.cos(angle) * out);
                z = (int) (Math.sin(angle) * out);
                ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, shadow, noise);
                helper.assertTrue(ground > 30 && ground < 300, "the ground at (" + x + ", " + z + ") is at " + ground);
                high += ground > SchattenPlan.WALL_TOP_Y ? 1 : 0;
            }
            // By the noise's spread, not a bound.
            helper.assertTrue(high > 80, "of 256 columns beyond the wall at seed " + seed + " " + high + " rise over it");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void schattenPlanHolds(GameTestHelper helper) {
        Map<SchattenPlan.Kind, Integer> kinds = new EnumMap<>(SchattenPlan.Kind.class);
        for (int i = -14; i < 14; i++) {
            for (int j = -14; j < 14; j++) {
                SchattenPlan.Plot plot = SchattenPlan.plot(i, j);
                if (plot == null) {
                    continue;
                }
                kinds.merge(plot.kind(), 1, Integer::sum);
                helper.assertTrue(plot.equals(SchattenPlan.plot(i, j)), "plot (" + i + ", " + j + ") is not twice the same");
                for (int x : new int[] {plot.lotX(), plot.lotX() + SchattenPlan.LOT - 1}) {
                    for (int z : new int[] {plot.lotZ(), plot.lotZ() + SchattenPlan.LOT - 1}) {
                        helper.assertTrue(!SchattenPlan.inPrecinct(x, z) && Math.hypot(x, z) < SchattenPlan.RADIUS - 6,
                                "the lot at (" + x + ", " + z + ") lies in the palace's precinct or the wall");
                    }
                }
            }
        }
        for (SchattenPlan.Kind kind : SchattenPlan.Kind.values()) {
            helper.assertTrue(kinds.getOrDefault(kind, 0) >= 8, "the city has only " + kinds);
        }
        for (Direction gate : Direction.Plane.HORIZONTAL) {
            helper.assertTrue(SchattenPlan.gate(gate.getStepX() * 500.0 + 3.0, gate.getStepZ() * 500.0 + 3.0) == gate,
                    "a soul from the " + gate + " does not come in by the " + gate + " gate");
            for (int n = 0; n < SchattenPlan.LANDINGS; n++) {
                BlockPos at = BlockPos.containing(SchattenPlan.landing(gate, n));
                helper.assertTrue(SchattenPlan.ground(at.getX(), at.getZ()) == SchattenPlan.Ground.AVENUE
                        && !SchattenPlan.lamp(at.getX(), at.getZ()), "landing " + n + " at " + at + " is not on the bare avenue");
            }
        }
        helper.assertTrue(SchattenPlan.gateHalfWidth(0) == SchattenPlan.GATE_HALF_WIDTH
                && SchattenPlan.gateHalfWidth(SchattenPlan.GATE_HEIGHT - 1) >= 1 && SchattenPlan.gateHalfWidth(-1) == 0
                && SchattenPlan.gateHalfWidth(SchattenPlan.GATE_HEIGHT) == 0, "the gates' arch is not as high as it should be");
        helper.succeed();
    }

    /** One plot of each kind as the world lays it, a tick apart: nothing on it hangs in the air or is cut in half. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void schattenHousesAreWhole(GameTestHelper helper) {
        Map<SchattenPlan.Kind, SchattenPlan.Plot> first = new EnumMap<>(SchattenPlan.Kind.class);
        for (int ring = 0; ring < 40; ring++) {
            SchattenPlan.Plot plot = SchattenPlan.plot(ring % 5 - 2, 10 - ring / 5);
            if (plot != null) {
                first.putIfAbsent(plot.kind(), plot);
            }
        }
        helper.assertTrue(first.size() == SchattenPlan.Kind.values().length, "by the south gate stand only " + first.keySet());
        ServerLevel shadow = shadow(helper);
        int tick = 1;
        for (SchattenPlan.Plot plot : first.values()) {
            helper.runAtTickTime(tick++, () -> assertWhole(helper, shadow, plot));
        }
        helper.runAtTickTime(tick, helper::succeed);
    }

    private static void assertWhole(GameTestHelper helper, ServerLevel shadow, SchattenPlan.Plot plot) {
        int doors = 0, beds = 0, ladders = 0, chests = 0, snowIn = 0;
        BlockPos from = new BlockPos(plot.lotX() - 2, SchattenPlan.GROUND_Y - 1, plot.lotZ() - 2);
        for (BlockPos pos : BlockPos.betweenClosed(from, from.offset(SchattenPlan.LOT + 3, 80, SchattenPlan.LOT + 3))) {
            BlockState state = shadow.getBlockState(pos);
            Block block = state.getBlock();
            boolean held = true;
            if (block instanceof DoorBlock) {
                doors++;
                boolean lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
                BlockState other = shadow.getBlockState(lower ? pos.above() : pos.below());
                held = other.is(block) && other.getValue(DoorBlock.HALF) != state.getValue(DoorBlock.HALF)
                        && (!lower || shadow.getBlockState(pos.below()).isFaceSturdy(shadow, pos.below(), Direction.UP));
                // Both its sides are free to step through.
                for (Direction side : new Direction[] {state.getValue(DoorBlock.FACING), state.getValue(DoorBlock.FACING).getOpposite()}) {
                    held &= shadow.getBlockState(pos.relative(side)).getCollisionShape(shadow, pos.relative(side)).isEmpty();
                }
            } else if (block instanceof BedBlock) {
                beds++;
                Direction to = state.getValue(BedBlock.PART) == BedPart.FOOT ? state.getValue(BedBlock.FACING)
                        : state.getValue(BedBlock.FACING).getOpposite();
                BlockState other = shadow.getBlockState(pos.relative(to));
                held = other.is(block) && other.getValue(BedBlock.PART) != state.getValue(BedBlock.PART)
                        && other.getValue(BedBlock.FACING) == state.getValue(BedBlock.FACING);
            } else if (block instanceof LadderBlock || block instanceof LanternBlock) {
                ladders += block instanceof LadderBlock ? 1 : 0;
                held = state.canSurvive(shadow, pos);
            } else if (state.is(Blocks.CHEST)) {
                chests++;
                held = shadow.getBlockEntity(pos) instanceof ChestBlockEntity chest && chest.getLootTable() != null
                        && List.of(SchattenHouses.HOUSE_LOOT, SchattenHouses.BARRACKS_LOOT).contains(chest.getLootTable());
            } else if (state.is(Blocks.SNOW)) {
                snowIn += shadow.getBlockState(pos.below()).is(Blocks.SNOW_BLOCK) ? 0 : 1;
            }
            helper.assertTrue(held, plot + " has " + state + " at " + pos.toShortString() + " that does not hold there");
        }
        helper.assertTrue(snowIn == 0, plot + " has snow on " + snowIn + " of its floors");
        switch (plot.kind()) {
            case HOUSES -> helper.assertTrue(doors == 4 && beds >= 8 && ladders >= 8, plot + " has " + doors + " halves of doors, "
                    + beds + " of beds and " + ladders + " ladders");
            case TOWER -> helper.assertTrue(doors == 2 && ladders > 24, plot + " has " + doors + " halves of doors and " + ladders + " ladders");
            case HALL -> helper.assertTrue(chests == 1, plot + " has " + chests + " chests");
            case BARRACKS -> helper.assertTrue(chests == 2 && beds >= 10, plot + " has " + chests + " chests and " + beds + " halves of beds");
            default -> helper.assertTrue(doors + beds + chests == 0, plot + " is lived in");
        }
    }

    @GameTest(template = "empty")
    public static void schattenBlocksAreMadeAndMined(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        for (Block block : List.of(ModBlocks.SILBERN_STONE.get(), ModBlocks.SILBERN_STONE_STAIRS.get(), ModBlocks.SILBERN_STONE_SLAB.get(),
                ModBlocks.SILBERN_TILES.get(), ModBlocks.SILBERN_PILLAR.get(), ModBlocks.SILBERN_CREST.get())) {
            BlockState state = block.defaultBlockState();
            List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), at, null);
            helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0), new ItemStack(block)), block + " drops " + drops);
            helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.requiresCorrectToolForDrops()
                    && new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), block + " is not mined by a pickaxe");
        }
        helper.assertTrue(ModBlocks.SILBERN_STONE_STAIRS.get().defaultBlockState().is(BlockTags.STAIRS)
                && ModBlocks.SILBERN_STONE_SLAB.get().defaultBlockState().is(BlockTags.SLABS), "Silbern's stairs or slab have no tag");
        BlockState gate = ModBlocks.SUN_GATE.get().defaultBlockState();
        helper.assertTrue(gate.getDestroySpeed(helper.getLevel(), at) < 0.0F && gate.getPistonPushReaction() == PushReaction.BLOCK
                && gate.is(BlockTags.WITHER_IMMUNE) && gate.is(BlockTags.DRAGON_IMMUNE)
                && Block.getDrops(gate, helper.getLevel(), at, null).isEmpty(), "a Gate of the Sun can be broken, pushed or taken");

        ItemLike stone = ModBlocks.SILBERN_STONE.get(), slab = ModBlocks.SILBERN_STONE_SLAB.get();
        ItemLike bricks = Blocks.STONE_BRICKS, none = Blocks.AIR;
        crafts(helper, new ItemStack(stone, 8), 3, bricks, bricks, bricks, bricks, Blocks.PACKED_ICE, bricks, bricks, bricks, bricks);
        crafts(helper, new ItemStack(ModBlocks.SILBERN_STONE_STAIRS.get(), 4), 3, stone, none, none, stone, stone, none, stone, stone, stone);
        crafts(helper, new ItemStack(slab, 6), 3, stone, stone, stone);
        crafts(helper, new ItemStack(ModBlocks.SILBERN_TILES.get(), 4), 2, stone, stone, stone, stone);
        crafts(helper, new ItemStack(ModBlocks.SILBERN_PILLAR.get(), 2), 1, stone, stone);
        crafts(helper, new ItemStack(ModBlocks.SILBERN_CREST.get()), 1, slab, slab);
        SingleRecipeInput cut = new SingleRecipeInput(new ItemStack(stone));
        List<ItemStack> made = helper.getLevel().getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, cut, helper.getLevel()).stream()
                .map(recipe -> recipe.value().assemble(cut, helper.getLevel().registryAccess())).toList();
        helper.assertTrue(made.size() == 5, "a stonecutter makes " + made + " of Silbern's stone");
        helper.succeed();
    }

    /** Asserts that these, laid in rows this wide, make exactly this. */
    static void crafts(GameTestHelper helper, ItemStack expected, int wide, ItemLike... grid) {
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(wide, grid.length / wide, Arrays.stream(grid).map(ItemStack::new).toList());
        ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(ItemStack.matches(made, expected), Arrays.toString(grid) + " crafts " + made + ", not " + expected);
    }

    @GameTest(template = "empty")
    public static void schattenChestsHoldSomething(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (ResourceKey<LootTable> key : List.of(SchattenHouses.HOUSE_LOOT, SchattenHouses.BARRACKS_LOOT, Silbern.TREASURY_LOOT)) {
            LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                    .create(LootContextParamSets.CHEST);
            for (long seed = 1; seed <= 40; seed++) {
                List<ItemStack> found = table.getRandomItems(params, seed);
                helper.assertTrue(!found.isEmpty() && found.stream().noneMatch(ItemStack::isEmpty), key.location() + " holds " + found);
            }
        }
        helper.succeed();
    }

    /** The four gates stand in the wall, each a sheet of light across the way through it. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void schattenGatesStandInTheWall(GameTestHelper helper) {
        ServerLevel shadow = shadow(helper);
        for (Direction gate : Direction.Plane.HORIZONTAL) {
            // The same column of the wall on every side: 386 on from the centre line, and 387 back from it.
            int out = gate.getAxisDirection() == Direction.AxisDirection.POSITIVE ? SchattenPlan.GATE_RADIUS : SchattenPlan.GATE_RADIUS + 1;
            BlockPos in = BlockPos.ZERO.atY(SchattenPlan.GROUND_Y).relative(gate, out);
            Direction.Axis along = gate.getClockWise().getAxis();
            for (int up = 0; up < SchattenPlan.GATE_HEIGHT; up++) {
                BlockState state = shadow.getBlockState(in.above(up));
                helper.assertTrue(state.is(ModBlocks.SUN_GATE.get()) && state.getValue(SunGateBlock.AXIS) == along,
                        "the " + gate + " gate has " + state + " " + up + " over its sill");
            }
            for (int back = 1; back <= 8; back++) {
                helper.assertTrue(shadow.getBlockState(in.relative(gate.getOpposite(), back)).isAir()
                        && shadow.getBlockState(in.relative(gate.getOpposite(), back).below()).is(ModBlocks.SILBERN_TILES.get()),
                        "the way to the " + gate + " gate is not free and paved " + back + " before it");
            }
            helper.assertTrue(shadow.getBlockState(in.above(SchattenPlan.GATE_HEIGHT)).isCollisionShapeFullBlock(shadow, in.above(SchattenPlan.GATE_HEIGHT)),
                    "the " + gate + " gate is open over its arch");
        }
        helper.succeed();
    }

    /** A soul comes in on its gate's avenue; one that dies there stays out; the light of a gate lets it out where it came in. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void schattenTakesASoulAndLetsItOut(GameTestHelper helper) {
        ServerLevel shadow = shadow(helper);
        ServerPlayer soul = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 2.0, 1.5));
        ServerPlayer dead = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 2.0, 1.5));
        BlockPos left = soul.blockPosition();
        Direction gate = SchattenPlan.gate(soul.getX(), soul.getZ());
        soul.addTag("bleach_schatten_soul");
        helper.runAtTickTime(5, () -> {
            dead.setHealth(0.0F);
            helper.assertFalse(SchattenTravel.enter(dead) || dead.level() == shadow, "a dead soul was sent into the shadow");
            dead.setHealth(dead.getMaxHealth());
            command(helper, "enter");
            Vec3 landing = SchattenPlan.landing(gate, 0);
            helper.assertTrue(soul.level() == shadow && soul.position().closerThan(landing, 2.0)
                            && Direction.fromYRot(soul.getYRot()) == gate.getOpposite(),
                    "the soul is not by the " + gate + " gate looking at the palace but at " + TravelTests.where(soul));
            helper.assertFalse(ChainEvents.returnToDeathPoint(dead, GlobalPos.of(BleachWorlds.SCHATTEN_BEREICH, soul.blockPosition()),
                    null) || dead.level() == shadow, "a soul that died in the shadow went back there");
            Vec3 stood = soul.position();
            command(helper, "enter");
            helper.assertTrue(soul.position().equals(stood), "a soul in the shadow was sent there again");
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(DangaiTests.earned(soul, "schatten_bereich"), "coming into the shadow earned nothing");
            // A bed there does not burst as it would in the Nether.
            BlockPos bed = soul.blockPosition().east(2);
            shadow.setBlock(bed, Blocks.WHITE_BED.defaultBlockState(), Block.UPDATE_CLIENTS);
            soul.gameMode.useItemOn(soul, shadow, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(bed), Direction.UP, bed, false));
            boolean stands = shadow.getBlockState(bed).is(Blocks.WHITE_BED);
            shadow.setBlock(bed, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            helper.assertTrue(stands && !soul.isSleeping() && soul.getHealth() == soul.getMaxHealth(), "a bed in the shadow burst or was slept in");
            BlockState light = ModBlocks.SUN_GATE.get().defaultBlockState();
            BlockPos at = soul.blockPosition();
            soul.setPortalCooldown(0);
            // Its body beside the sheet is not in it.
            light.entityInside(shadow, at.relative(Direction.SOUTH), soul);
            helper.assertTrue(soul.level() == shadow, "a soul beside the light was let out");
            light.entityInside(shadow, BlockPos.containing(soul.position()), soul);
            helper.assertTrue(soul.level() == helper.getLevel().getServer().overworld()
                    && soul.blockPosition().closerThan(left, 3.0), "the soul let out of the shadow is at " + TravelTests.where(soul));
            // Out here the light leads nowhere.
            Vec3 stood = soul.position();
            soul.setPortalCooldown(0);
            light.entityInside(soul.level(), soul.blockPosition(), soul);
            helper.assertTrue(soul.level() == helper.getLevel().getServer().overworld() && soul.position().equals(stood),
                    "a Gate of the Sun outside the shadow moved a soul");
            helper.succeed();
        });
    }

    /** A Gillian, a giant that no portal takes, is let out by the light of a gate all the same. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theSunGateLetsAGiantOut(GameTestHelper helper) {
        ServerLevel shadow = shadow(helper);
        ServerPlayer giant = giant(helper, new Vec3(4.5, 2.0, 4.5));
        helper.runAtTickTime(20, () -> helper.assertTrue(SchattenTravel.enter(giant) && giant.level() == shadow, "no giant came into the shadow"));
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(MenosBody.isGiant(giant) && giant.isOnPortalCooldown(), "it is no giant that portals leave alone: scale "
                    + giant.getScale() + ", cooldown " + giant.getPortalCooldown());
            ModBlocks.SUN_GATE.get().defaultBlockState().entityInside(shadow, giant.blockPosition(), giant);
            helper.assertTrue(giant.level() == helper.getLevel(), "the light of the gate did not let the giant out");
            helper.succeed();
        });
    }

    /** One joined that plays in survival as a grown Gillian. */
    static ServerPlayer giant(GameTestHelper helper, Vec3 at) {
        ServerPlayer giant = TogabitoTests.soul(helper, at);
        SoulData data = SoulLogic.get(giant);
        SoulLogic.changeState(data, SoulState.HOLLOW);
        data.setTier(PowerPath.HOLLOW, HollowTier.GILLIAN.tier());
        data.setHollow(data.hollow().withEvolution(data.hollow().evolution().startedAt(HollowTier.GILLIAN.tier())));
        // As big at once as it would grow to be.
        giant.getAttribute(Attributes.SCALE).setBaseValue(HollowTier.GILLIAN.scale());
        giant.refreshDimensions();
        return giant;
    }

    private static void command(GameTestHelper helper, String word) {
        GateTests.run(helper.getLevel().getServer().createCommandSourceStack(),
                "bleach schatten @a[tag=bleach_schatten_soul] " + word);
    }
}
