package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Tenchuren;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ChainEvents;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import io.github.masteryoga1.bleach.world.ReiokyuPlan.Dais;
import io.github.masteryoga1.bleach.world.ReiokyuPlan.Island;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Soul King Palace: the world and its type, its islands and daises, its blocks, and the ways about it and out of it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ReiokyuTests {
    private ReiokyuTests() {
    }

    static ServerLevel palace(GameTestHelper helper) {
        ServerLevel palace = helper.getLevel().getServer().getLevel(BleachWorlds.REIOKYU);
        helper.assertTrue(palace != null, "the test server has no Soul King Palace");
        return palace;
    }

    @GameTest(template = "empty")
    public static void reiokyuTypeAndWorld(GameTestHelper helper) {
        ServerLevel palace = palace(helper);
        helper.assertTrue(BleachWorlds.isSpiritWorld(BleachWorlds.REIOKYU) && palace.dimensionTypeRegistration().is(BleachWorlds.REIOKYU_TYPE)
                        && palace.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                        && generator.generatorSettings().is(BleachWorlds.REIOKYU_NOISE),
                "the Soul King Palace is no spirit world made from its files");
        DimensionType type = palace.dimensionType();
        helper.assertTrue(!type.ultraWarm() && !type.natural() && type.hasSkyLight() && !type.hasCeiling() && type.coordinateScale() == 1.0
                        && type.fixedTime().equals(OptionalLong.of(6_000L)) && type.bedWorks() && !type.hasRaids() && type.minY() == 0
                        && type.height() == 336 && type.effectsLocation().equals(BleachMod.id("reiokyu")),
                "the Soul King Palace is not a world of endless noon, 336 blocks high");
        helper.assertTrue(QuincyLogic.dimensionDensity(BleachWorlds.REIOKYU) == 2.5,
                "the reishi there is " + QuincyLogic.dimensionDensity(BleachWorlds.REIOKYU) + " as dense as in the Human World");
        // Throws on a feature order cycle, as the first chunk decorated there would.
        palace.getChunkSource().getGenerator().validate();
        helper.succeed();
    }

    /** Every dais has one that throws back, on the island it throws to; no two islands meet; and all of it fits in the world. */
    @GameTest(template = "empty")
    public static void reiokyuPlanHolds(GameTestHelper helper) {
        for (Dais dais : ReiokyuPlan.DAISES) {
            helper.assertTrue(dais.on().holds(dais.block().getX(), dais.block().getZ()) && Island.at(dais.stand()) == dais.on()
                    && ReiokyuPlan.dais(dais.block()) == dais, dais + " is not on its island");
            helper.assertTrue(dais.to() == null || dais.other().on() == dais.to() && dais.other().other() == dais, dais + " has none that throws back");
        }
        helper.assertTrue(ReiokyuPlan.DAISES.stream().filter(dais -> dais.to() == null).count() == 1, "there is not one way down");
        for (Island island : Island.values()) {
            helper.assertTrue(ReiokyuPlan.DAISES.stream().anyMatch(dais -> dais.to() == island), "no dais throws to " + island);
            helper.assertTrue(island.y - island.depth - 16 > ReiokyuPlan.FALL_Y && island.y < 260, island + " does not fit in the sky");
            for (Island other : Island.values()) {
                helper.assertTrue(other == island || Math.hypot(island.x - other.x, island.z - other.z) > island.radius + other.radius
                        || Math.abs(island.y - other.y) > 60, island + " meets " + other);
            }
            for (int x = -island.radius; x <= island.radius; x++) {
                int hangs = ReiokyuPlan.hangs(island, island.x + x, island.z);
                helper.assertTrue(hangs >= 4 && hangs <= island.depth + 16, island + " hangs " + hangs + " under column " + x);
            }
        }
        helper.assertTrue(Island.at(ReiokyuPlan.LANDING) == Island.APPROACH && Island.at(new Vec3(75.0, 100.0, 75.0)) == null, "a soul lands on no island");
        helper.succeed();
    }

    /** On each island every dais can be walked to from where a soul comes to it, and no way through the sky runs into rock. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void reiokyuCanBeWalked(GameTestHelper helper) {
        ServerLevel palace = palace(helper);
        int tick = 1;
        for (Island island : Island.values()) {
            helper.runAtTickTime(tick++, () -> walk(helper, palace, island));
        }
        helper.runAtTickTime(tick++, () -> {
            for (Dais dais : ReiokyuPlan.DAISES) {
                for (double way = 0.0; way <= 1.0; way += 0.01) {
                    Vec3 at = Tenchuren.at(dais.stand(), ReiokyuTravel.goal(dais), ReiokyuTravel.LIFT, way);
                    for (BlockPos in : BlockPos.betweenClosed(BlockPos.containing(at.add(-0.7, 0.2, -0.7)), BlockPos.containing(at.add(0.7, 3.4, 0.7)))) {
                        helper.assertTrue(palace.getBlockState(in).getCollisionShape(palace, in).isEmpty(),
                                "the way from " + dais + " runs into " + palace.getBlockState(in) + " at " + in.toShortString());
                    }
                }
            }
        });
        helper.runAtTickTime(tick, helper::succeed);
    }

    private static void walk(GameTestHelper helper, ServerLevel palace, Island island) {
        // All in one tick: a chunk asked for is let go again with the next.
        for (int x = (island.x - island.radius) >> 4; x <= (island.x + island.radius) >> 4; x++) {
            for (int z = (island.z - island.radius) >> 4; z <= (island.z + island.radius) >> 4; z++) {
                palace.getChunk(x, z);
            }
        }
        List<Dais> daises = ReiokyuPlan.DAISES.stream().filter(dais -> dais.on() == island).toList();
        Vec3 from = island == Island.APPROACH ? ReiokyuPlan.LANDING : daises.getFirst().stand();
        BlockPos start = BlockPos.containing(from);
        Set<SilbernTests.Stand> reached = SilbernTests.walk(palace, new SilbernTests.Stand(start.getX(), start.getZ(), start.getY() * 2), island::holds);
        for (Dais dais : daises) {
            BlockPos at = dais.block().above();
            helper.assertTrue(palace.getBlockState(dais.block()).is(ModBlocks.REIOKYU_DAIS.get())
                    && reached.contains(new SilbernTests.Stand(at.getX(), at.getZ(), at.getY() * 2)),
                    dais + " is not there or cannot be walked to; " + reached.size() + " places can");
        }
        BlockPos seat = ReiokyuPlan.SEATS.get(island);
        helper.assertTrue(seat == null || reached.contains(new SilbernTests.Stand(seat.getX(), seat.getZ(), seat.getY() * 2)),
                "the seat on " + island + " at " + seat + " cannot be walked to; " + reached.size() + " places can");
        int fallen = 0;
        for (SilbernTests.Stand stand : reached) {
            fallen += stand.halves() < (island.y - 1) * 2 && island.out(stand.x(), stand.z()) > island.radius - 4 ? 1 : 0;
        }
        assertWhole(helper, palace, island);
        helper.assertTrue(reached.size() > 900 && fallen == 0, "of " + reached.size() + " places on " + island + " " + fallen + " lie under its ground");
    }

    /** Nothing on this island hangs in the air, no water runs, every door and chest can be opened, and each hall has its light. */
    private static void assertWhole(GameTestHelper helper, ServerLevel palace, Island island) {
        int lanterns = 0, chests = 0;
        for (BlockPos pos : BlockPos.betweenClosed(island.x - island.radius, island.y - 20, island.z - island.radius,
                island.x + island.radius, Math.min(island.y + 100, palace.getMaxBuildHeight() - 1), island.z + island.radius)) {
            BlockState state = palace.getBlockState(pos);
            if (state.isAir() || state.isCollisionShapeFullBlock(palace, pos)) {
                continue;
            }
            helper.assertTrue(state.canSurvive(palace, pos), island + " has " + state + " at " + pos.toShortString() + " that does not hold there");
            if (state.getFluidState().is(FluidTags.WATER)) {
                for (Direction side : Direction.values()) {
                    BlockState next = palace.getBlockState(pos.relative(side));
                    helper.assertTrue(state.getFluidState().isSource() && (side == Direction.UP || next.getFluidState().isSource()
                            || !next.canBeReplaced(Fluids.WATER)), "the water at " + pos.toShortString() + " runs out to the " + side);
                }
            } else if (state.getBlock() instanceof LanternBlock) {
                // Those under a roof hang, those about the edge and the daises stand.
                lanterns += state.getValue(LanternBlock.HANGING) ? 1 : 0;
            } else if (state.is(Blocks.CHEST)) {
                chests++;
                helper.assertTrue(palace.getBlockEntity(pos) instanceof ChestBlockEntity chest && chest.getLootTable() != null
                        && chest.getLootTable().location().equals(BleachMod.id("chests/reiokyu_stores")) && palace.getBlockState(pos.above()).isAir(),
                        "the chest at " + pos.toShortString() + " holds nothing or does not open");
            }
        }
        helper.assertTrue(palace.getBlockState(Island.GREAT_PALACE.place(0, ReiokyuPlan.CRYSTAL_Y, ReiokyuPlan.KEEP_Z)).is(Blocks.LIGHT), "the great crystal is not in its hall");
        helper.assertTrue(lanterns >= 2
                && (chests > 0) == ReiokyuPlan.SEATS.containsKey(island), island + " has " + lanterns + " hanging lanterns and " + chests + " chests");
    }

    @GameTest(template = "empty")
    public static void reiokyuChestsAndSpringsHoldSomething(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("chests/reiokyu_stores")));
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST);
        for (long seed = 1; seed <= 40; seed++) {
            List<ItemStack> found = table.getRandomItems(params, seed);
            helper.assertTrue(found.size() >= 4 && found.stream().noneMatch(ItemStack::isEmpty), "a chest holds " + found);
        }
        for (ReiokyuPlan.Spring spring : List.of(ReiokyuPlan.WHITE_SPRING, ReiokyuPlan.BLOOD_SPRING)) {
            BlockPos middle = Island.KIRINDEN.place(spring.x(), -1, spring.z());
            helper.assertTrue(palace(helper).getBlockState(middle).is(Blocks.WATER) && spring.wets(middle) && spring.wets(middle.above())
                    && !spring.wets(middle.above(2)) && !spring.wets(middle.east(13)), "there is no spring about " + middle.toShortString());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reiokyuBlocksAreMadeAndMined(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        for (Block block : List.of(ModBlocks.REIOKYU_STONE.get(), ModBlocks.REIOKYU_STONE_STAIRS.get(), ModBlocks.REIOKYU_STONE_SLAB.get(),
                ModBlocks.REIOKYU_TILES.get(), ModBlocks.REIOKYU_PILLAR.get(), ModBlocks.REIOKYU_CREST.get())) {
            BlockState state = block.defaultBlockState();
            List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), at, null);
            helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0), new ItemStack(block)), block + " drops " + drops);
            helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.requiresCorrectToolForDrops()
                    && new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), block + " is not mined by a pickaxe");
        }
        helper.assertTrue(ModBlocks.REIOKYU_STONE_STAIRS.get().defaultBlockState().is(BlockTags.STAIRS)
                && ModBlocks.REIOKYU_STONE_SLAB.get().defaultBlockState().is(BlockTags.SLABS), "the palace's stairs or slab have no tag");
        BlockState dais = ModBlocks.REIOKYU_DAIS.get().defaultBlockState();
        helper.assertTrue(dais.getDestroySpeed(helper.getLevel(), at) < 0.0F && dais.getPistonPushReaction() == PushReaction.BLOCK
                && dais.is(BlockTags.WITHER_IMMUNE) && dais.is(BlockTags.DRAGON_IMMUNE)
                && Block.getDrops(dais, helper.getLevel(), at, null).isEmpty(), "a dais can be broken, pushed or taken");

        ItemLike stone = ModBlocks.REIOKYU_STONE.get(), slab = ModBlocks.REIOKYU_STONE_SLAB.get(), rock = Blocks.POLISHED_DIORITE, none = Blocks.AIR;
        SchattenTests.crafts(helper, new ItemStack(stone, 8), 3, rock, rock, rock, rock, Items.GOLD_NUGGET, rock, rock, rock, rock);
        SchattenTests.crafts(helper, new ItemStack(ModBlocks.REIOKYU_STONE_STAIRS.get(), 4), 3, stone, none, none, stone, stone, none, stone, stone, stone);
        SchattenTests.crafts(helper, new ItemStack(slab, 6), 3, stone, stone, stone);
        SchattenTests.crafts(helper, new ItemStack(ModBlocks.REIOKYU_TILES.get(), 4), 2, stone, stone, stone, stone);
        SchattenTests.crafts(helper, new ItemStack(ModBlocks.REIOKYU_PILLAR.get(), 2), 1, stone, stone);
        SchattenTests.crafts(helper, new ItemStack(ModBlocks.REIOKYU_CREST.get()), 1, slab, slab);
        SingleRecipeInput cut = new SingleRecipeInput(new ItemStack(stone));
        int made = helper.getLevel().getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, cut, helper.getLevel()).size();
        helper.assertTrue(made == 5, "a stonecutter makes " + made + " things of the palace's stone");
        helper.succeed();
    }

    /** A soul comes up on the approach; a dais throws it to a disc, whether it sneaks on the way or not; the way down leads back where it came from. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void reiokyuThrowsASoulFromIslandToIsland(GameTestHelper helper) {
        ServerLevel palace = palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        BlockPos left = soul.blockPosition();
        soul.addTag("bleach_reiokyu_soul");
        Dais out = ReiokyuPlan.DAISES.stream().filter(dais -> dais.to() == Island.KIRINDEN).findFirst().orElseThrow(), down = ReiokyuPlan.DAISES.getFirst();
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertFalse(ReiokyuTravel.leave(soul) || ReiokyuTravel.launch(soul, out.block()), "a soul not in the palace was thrown or let down");
            command(helper, "enter");
            helper.assertTrue(soul.level() == palace && soul.position().closerThan(ReiokyuPlan.LANDING, 2.0) && Direction.fromYRot(soul.getYRot()) == Direction.NORTH,
                    "the soul is not before the great stair but at " + TravelTests.where(soul));
            Vec3 stood = soul.position();
            command(helper, "enter");
            helper.assertTrue(soul.position().equals(stood), "a soul in the palace was sent there again");
            helper.assertFalse(ChainEvents.returnToDeathPoint(soul, GlobalPos.of(BleachWorlds.REIOKYU, soul.blockPosition()), null),
                    "a soul that died in the palace would go back there");
        }).thenWaitUntil(() -> GateTests.patiently(helper, palace.isPositionEntityTicking(soul.blockPosition()), "the approach never ticks")).thenExecuteAfter(5, () -> {
            helper.assertTrue(DangaiTests.earned(soul, "reiokyu"), "coming up to the palace earned nothing");
            stand(soul, out);
        }).thenWaitUntil(() -> GateTests.patiently(helper, palace.isPositionEntityTicking(soul.blockPosition()), "the dais never ticks"))
                // The pillar has only so much patience with ground that loads, and a test server's ticks are short.
                .thenWaitUntil(() -> GateTests.patiently(helper, ticksAllTheWay(palace, out), "the way over never ticks")).thenExecuteAfter(30, () -> {
            helper.assertTrue(soul.getVehicle() == null, "a soul that only stands on a dais was thrown");
            soul.setShiftKeyDown(true);
        // It goes on sneaking all the way.
        }).thenWaitUntil(() -> helper.assertTrue(soul.getVehicle() instanceof Tenchuren, "a soul that sneaks on a dais is not thrown"))
                .thenWaitUntil(() -> GateTests.patiently(helper, ticksAllTheWay(palace, out) && soul.getY() > Island.KIRINDEN.y + 6 || soul.getVehicle() == null, "it does not fly"))
                .thenExecute(() -> helper.assertTrue(soul.getVehicle() instanceof Tenchuren, "a sneaking soul fell out on the way"))
                .thenWaitUntil(() -> GateTests.patiently(helper, ticksAllTheWay(palace, out) && soul.getVehicle() == null, "it is never set down")).thenExecute(() ->
            helper.assertTrue(soul.level() == palace && soul.position().closerThan(out.other().stand(), 1.5) && soul.getHealth() == soul.getMaxHealth(),
                    "the soul thrown to the Kirinden is at " + TravelTests.where(soul))
        ).thenExecuteAfter(40, () -> {
            helper.assertTrue(soul.getVehicle() == null && soul.position().closerThan(out.other().stand(), 1.5), "a soul that never let go was thrown back");
            soul.setShiftKeyDown(false);
            // A hand on the dais does as well.
            soul.gameMode.useItemOn(soul, palace, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(out.other().block()), Direction.UP, out.other().block(), false));
            helper.assertTrue(soul.getVehicle() instanceof Tenchuren, "a dais used throws nobody");
        }).thenWaitUntil(() -> GateTests.patiently(helper, ticksAllTheWay(palace, out) && soul.getVehicle() == null && soul.position().closerThan(out.stand(), 1.5), "it is never thrown back"))
                .thenExecuteAfter(15, () -> {
            stand(soul, down);
        }).thenWaitUntil(() -> GateTests.patiently(helper, palace.isPositionEntityTicking(soul.blockPosition()), "the way down never ticks")).thenExecute(() -> {
            helper.assertTrue(ReiokyuTravel.launch(soul, down.block()), "the way down is shut");
        }).thenWaitUntil(() -> GateTests.patiently(helper, soul.level() != palace, "it is never let down")).thenExecute(() ->
            helper.assertTrue(soul.level() == helper.getLevel() && soul.blockPosition().closerThan(left, 3.0) && soul.getVehicle() == null,
                    "the soul let down is at " + TravelTests.where(soul))
        ).thenSucceed();
    }

    /** The Royal Guard sends one for a soul without an Ōken, which is given one up there; the Ōken calls the next. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 1200)
    public static void anOkenCallsOneDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(), palace = palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5)), bound = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        ItemStack oken = new ItemStack(ModItems.OKEN.get());
        BlockPos left = soul.blockPosition();
        helper.startSequence().thenExecuteAfter(5, () -> {
            bound.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 200));
            helper.assertFalse(ReiokyuTravel.call(bound), "a bound soul was heard");
            ReiokyuTravel.sendFor(List.of(soul));
            helper.assertTrue(pillars(soul) == 1, "for one soul came " + pillars(soul));
            helper.assertFalse(ReiokyuTravel.call(soul), "one was called where another comes down");
        }).thenExecuteAfter(Tenchuren.SKY_TICKS + 5, () -> {
            Tenchuren pillar = level.getEntitiesOfClass(Tenchuren.class, soul.getBoundingBox().inflate(8.0)).getFirst();
            helper.assertTrue(pillar.getY() == soul.getY() && pillar.getPassengers().isEmpty() && pillar.isPickable(), "it stands at " + pillar.position());
            helper.assertTrue(pillar.interact(bound, InteractionHand.MAIN_HAND) == InteractionResult.FAIL && pillar.getPassengers().isEmpty(), "it took up a bound soul");
            bound.removeAllEffects();
            helper.assertTrue(pillar.interact(bound, InteractionHand.MAIN_HAND) == InteractionResult.FAIL && pillar.getPassengers().isEmpty(), "it took up one it was not sent for");
            bound.discard();
            soul.connection.teleport(pillar.getX() + 1.5, pillar.getY(), pillar.getZ(), 0.0F, 0.0F);
            soul.setShiftKeyDown(true);
        }).thenWaitUntil(() -> GateTests.patiently(helper, soul.level() == palace, "it was not carried up but is at " + TravelTests.where(soul))).thenExecuteAfter(Tenchuren.EMPTY_TICKS + 5, () -> {
            helper.assertTrue(soul.position().closerThan(ReiokyuPlan.LANDING, 2.0) && soul.getInventory().countItem(ModItems.OKEN.get()) == 1
                    && soul.getVehicle() == null, "the soul is at " + TravelTests.where(soul) + " with " + soul.getInventory().countItem(ModItems.OKEN.get()) + " keys");
            helper.assertFalse(ReiokyuTravel.call(soul), "one was called in the palace");
            soul.getInventory().clearContent();
            ReiokyuTravel.sendFor(List.of(soul));
            helper.assertTrue(pillars(soul) == 0 && soul.getInventory().countItem(ModItems.OKEN.get()) == 1, "where none comes down it got no key");
            BlockPos back = soul.getData(SoulAttachments.TRAVEL).palace().orElseThrow().pos();
            helper.assertTrue(back.getY() == left.getY() && back.closerThan(left, 6.0), "it is to come back to " + back + ", not by " + left);
            helper.assertTrue(ReiokyuTravel.leave(soul) && soul.level() == level && soul.blockPosition().closerThan(left, 6.0), "the way down leads to " + TravelTests.where(soul));
            ReiokyuTravel.sendFor(List.of(soul));
            helper.assertTrue(pillars(soul) == 0, "one was sent for a soul with an Ōken");
            soul.setItemInHand(InteractionHand.OFF_HAND, oken);
            helper.assertTrue(soul.gameMode.useItem(soul, level, oken, InteractionHand.OFF_HAND).consumesAction() && pillars(soul) == 1
                    && soul.getCooldowns().isOnCooldown(ModItems.OKEN.get()) && oken.getCount() == 1, "the Ōken called " + pillars(soul));
        }).thenSucceed();
    }

    private static int pillars(ServerPlayer soul) {
        return soul.level().getEntitiesOfClass(Tenchuren.class, soul.getBoundingBox().inflate(16.0, Tenchuren.SKY + 8.0, 16.0)).size();
    }

    /** One that leaves the game on its way is saved on the dais it left; one that is sent elsewhere is let go, sneaking or not. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void whoLeavesOnTheWayIsLetGo(GameTestHelper helper) {
        ServerLevel palace = palace(helper);
        ServerPlayer gone = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5)), sent = TogabitoTests.soul(helper, new Vec3(6.5, 2.0, 4.5));
        Dais dais = ReiokyuPlan.DAISES.stream().filter(each -> each.to() == Island.ICHIBE).findFirst().orElseThrow();
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(ReiokyuTravel.enter(gone) && ReiokyuTravel.enter(sent), "the souls were not sent");
            stand(gone, dais);
            stand(sent, dais);
        }).thenWaitUntil(() -> GateTests.patiently(helper, ticksAllTheWay(palace, dais), "the way over never ticks")).thenExecute(() ->
            helper.assertTrue(ReiokyuTravel.launch(gone, dais.block()) && ReiokyuTravel.launch(sent, dais.block()), "the souls were not thrown")
        ).thenExecuteAfter(Tenchuren.BOARD_TICKS + 15, () -> {
            helper.assertTrue(gone.getVehicle() instanceof Tenchuren && gone.getY() > dais.stand().y + 5.0, "it is not on its way but at " + gone.position());
            Entity pillar = gone.getVehicle();
            Tenchuren.onLeave(gone);
            helper.assertTrue(gone.getVehicle() == null && gone.position().equals(dais.stand()) && pillar.isRemoved(),
                    "one that left would be saved at " + gone.position());
            pillar = sent.getVehicle();
            sent.setShiftKeyDown(true);
            helper.assertTrue(ReiokyuTravel.leave(sent) && sent.getVehicle() == null && sent.level() == helper.getLevel()
                    && pillar.getPassengers().isEmpty(), "one that sneaks as it is sent away is still in the pillar");
        }).thenSucceed();
    }

    /** Who falls off comes out of the clouds high over Seireitei, falling softly; who flies there does not fall. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void whoFallsOffComesDownOverSeireitei(GameTestHelper helper) {
        ServerLevel palace = palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        helper.startSequence().thenExecuteAfter(5, () -> helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent"))
                .thenExecuteAfter(5, () -> {
                    soul.getAbilities().mayfly = true;
                    soul.getAbilities().flying = true;
                    soul.connection.teleport(75.5, ReiokyuPlan.FALL_Y - 2.0, 75.5, 0.0F, 0.0F);
                }).thenExecuteAfter(5, () -> {
                    helper.assertTrue(soul.level() == palace, "one that flies under the palace fell");
                    soul.getAbilities().flying = false;
                }).thenWaitUntil(() -> helper.assertTrue(soul.level().dimension() == BleachWorlds.SOUL_SOCIETY, "it falls for ever")).thenExecute(() ->
                    helper.assertTrue(soul.hasEffect(MobEffects.SLOW_FALLING) && soul.getHealth() == soul.getMaxHealth()
                            && soul.serverLevel().canSeeSky(soul.blockPosition()), "the soul that fell is at " + TravelTests.where(soul) + " and falls hard")
                ).thenSucceed();
    }

    /** A giant fits no Tenchūren: one that sneaks on a dais hears so, and is not left to wonder. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void aGiantHearsWhyNoDaisThrowsIt(GameTestHelper helper) {
        ServerLevel palace = palace(helper);
        ServerPlayer giant = SchattenTests.giant(helper, new Vec3(4.5, 2.0, 4.5));
        Dais out = ReiokyuPlan.DAISES.stream().filter(dais -> dais.to() == Island.KIRINDEN).findFirst().orElseThrow();
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(ReiokyuTravel.enter(giant) && giant.level() == palace, "no giant came to the palace");
            stand(giant, out);
            giant.setShiftKeyDown(true);
        }).thenWaitUntil(() -> GateTests.patiently(helper, TestPlayers.actionBar(giant).stream().anyMatch(line -> line.toString().contains("message.bleach.menos.too_big")),
                "the giant is not told that it is too large"))
                .thenExecute(() -> helper.assertTrue(giant.getVehicle() == null, "a giant was thrown")).thenSucceed();
    }

    private static void stand(ServerPlayer soul, Dais dais) {
        Vec3 at = dais.stand();
        soul.connection.teleport(at.x, at.y, at.z, 0.0F, 0.0F);
        soul.setOnGround(true);
        // As its own step there would, so that the world about it loads.
        soul.serverLevel().getChunkSource().move(soul);
    }

    /** Has all the way from this dais loaded for a while, for a test server loads two chunks about a soul; whether all of it ticks. */
    private static boolean ticksAllTheWay(ServerLevel palace, Dais dais) {
        boolean ticks = true;
        for (double way = 0.0; way <= 1.0; way += 0.05) {
            BlockPos at = BlockPos.containing(Tenchuren.at(dais.stand(), dais.other().stand(), ReiokyuTravel.LIFT, way));
            palace.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(at), 3, dais.block());
            ticks &= palace.isPositionEntityTicking(at);
        }
        return ticks;
    }

    private static void command(GameTestHelper helper, String word) {
        GateTests.run(helper.getLevel().getServer().createCommandSourceStack(), "bleach palace @a[tag=bleach_reiokyu_soul] " + word);
    }
}
