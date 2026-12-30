package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.gametest.SilbernTests.Stand;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.soul.ChainEvents;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SchattenTravel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.TravelRecord;
import io.github.masteryoga1.bleach.soul.WahrweltTravel;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.WahrweltPlan;
import io.github.masteryoga1.bleach.world.WahrweltPlan.Ground;
import io.github.masteryoga1.bleach.world.gen.Silbern;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Wahrwelt: the world and its type, its star and its castle as they are laid, and the ways into it and out of it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class WahrweltTests {
    private static final int GROUND = WahrweltPlan.GROUND_Y;

    private WahrweltTests() {
    }

    static ServerLevel wahrwelt(GameTestHelper helper) {
        ServerLevel wahrwelt = helper.getLevel().getServer().getLevel(BleachWorlds.WAHRWELT);
        helper.assertTrue(wahrwelt != null, "the test server has no Wahrwelt");
        return wahrwelt;
    }

    @GameTest(template = "empty")
    public static void wahrweltTypeAndWorld(GameTestHelper helper) {
        ServerLevel wahrwelt = wahrwelt(helper);
        helper.assertTrue(BleachWorlds.isSpiritWorld(BleachWorlds.WAHRWELT) && wahrwelt.dimensionTypeRegistration().is(BleachWorlds.WAHRWELT_TYPE)
                        && wahrwelt.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                        && generator.generatorSettings().is(BleachWorlds.WAHRWELT_NOISE),
                "Wahrwelt is no spirit world made from its files");
        DimensionType type = wahrwelt.dimensionType();
        helper.assertTrue(!type.ultraWarm() && !type.natural() && !type.hasSkyLight() && !type.hasCeiling() && type.coordinateScale() == 1.0
                        && type.fixedTime().equals(OptionalLong.of(18_000L)) && !type.bedWorks() && !type.hasRaids() && type.minY() == 0
                        && type.height() == 336 && type.effectsLocation().equals(BleachMod.id("wahrwelt")),
                "Wahrwelt is not a world of endless dusk, 336 blocks high");
        helper.assertTrue(QuincyLogic.dimensionDensity(BleachWorlds.WAHRWELT) == QuincyLogic.dimensionDensity(BleachWorlds.REIOKYU),
                "the reishi there is " + QuincyLogic.dimensionDensity(BleachWorlds.WAHRWELT) + " as dense as in the Human World");
        // Throws on a feature order cycle, as the first chunk decorated there would.
        wahrwelt.getChunkSource().getGenerator().validate();
        TravelRecord record = TravelRecord.NONE.withWahrwelt(GlobalPos.of(BleachWorlds.SCHATTEN_BEREICH, new BlockPos(1, 75, -27)));
        helper.assertTrue(TravelRecord.CODEC.parse(NbtOps.INSTANCE, TravelRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record)
                && record.withPalace(GlobalPos.of(BleachWorlds.SOUL_SOCIETY, BlockPos.ZERO)).wahrwelt().equals(record.wahrwelt()), "the way back is not kept");
        helper.succeed();
    }

    /** It is a star of five points, the same to both sides of its south point, and every district stands well inside it. */
    @GameTest(template = "empty")
    public static void wahrweltPlanHolds(GameTestHelper helper) {
        int points = 0, columns = 0;
        boolean land = WahrweltPlan.ground(-1, 0) == Ground.NONE;
        // Once round, farther out than the notches: five times land begins.
        for (int step = 0; step <= 720; step++) {
            double angle = Math.PI * 2.0 * step / 720.0;
            boolean here = WahrweltPlan.edge((int) Math.floor(Math.sin(angle) * 90.0), (int) Math.floor(Math.cos(angle) * 90.0)) > 0.0;
            if (here && !land && step > 0) {
                points++;
            }
            land = here;
        }
        helper.assertTrue(points == 5 || points == 4 && land, "it has " + points + " points");
        for (int x = -WahrweltPlan.POINT; x < WahrweltPlan.POINT; x++) {
            for (int z = -WahrweltPlan.POINT; z < WahrweltPlan.POINT; z++) {
                int hangs = WahrweltPlan.hangs(x, z);
                boolean none = WahrweltPlan.ground(x, z) == Ground.NONE;
                columns += none ? 0 : 1;
                helper.assertTrue(none == (hangs == 0) && none == (WahrweltPlan.ground(-1 - x, z) == Ground.NONE) && GROUND - hangs - 8 > WahrweltPlan.FALL_Y,
                        "at " + x + ", " + z + " lies " + WahrweltPlan.ground(x, z) + " with " + hangs + " under it");
            }
        }
        helper.assertTrue(columns > 15_000 && columns < 30_000, "it has " + columns + " columns");
        for (WahrweltPlan.District district : WahrweltPlan.DISTRICTS) {
            for (int x : new int[] {district.x(), district.x() + SchattenPlan.LOT - 1}) {
                for (int z : new int[] {district.z(), district.z() + SchattenPlan.LOT - 1}) {
                    helper.assertTrue(WahrweltPlan.edge(x, z) > 1.5 && WahrweltPlan.radius(x, z) > WahrweltPlan.KEEP + WahrweltPlan.WAY + 4 && district.holds(x, z),
                            district + " has its corner " + x + ", " + z + " off the island or in the castle");
                }
            }
        }
        helper.succeed();
    }

    /** From where a soul lands every room of the castle and every district can be walked to, and what is laid there holds. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void wahrweltCanBeWalked(GameTestHelper helper) {
        ServerLevel wahrwelt = wahrwelt(helper);
        // All in one tick: a chunk asked for is let go again with the next.
        for (int x = -8; x < 8; x++) {
            for (int z = -8; z < 8; z++) {
                wahrwelt.getChunk(x, z);
            }
        }
        Map<String, BlockPos> goals = new LinkedHashMap<>();
        goals.put("the gate", new BlockPos(0, GROUND, WahrweltPlan.GATE));
        goals.put("the Hall of Scales", new BlockPos(0, GROUND, 0));
        goals.put("its north end", new BlockPos(0, GROUND, -20));
        goals.put("the back door", new BlockPos(0, GROUND, -WahrweltPlan.KEEP - 3));
        goals.put("the terrace", new BlockPos(-31, GROUND + WahrweltPlan.TERRACE, 0));
        goals.put("the treasury", new BlockPos(5, GROUND + WahrweltPlan.TERRACE, 0));
        goals.put("the balcony", new BlockPos(0, GROUND + WahrweltPlan.THRONE, WahrweltPlan.UPPER + 2));
        goals.put("the throne hall", new BlockPos(8, GROUND + WahrweltPlan.THRONE, 0));
        goals.put("the throne", new BlockPos(0, GROUND + WahrweltPlan.THRONE + WahrweltPlan.DAIS_STEPS,
                -WahrweltPlan.DAIS - WahrweltPlan.DAIS_STEPS * WahrweltPlan.DAIS_STEP));
        for (WahrweltPlan.District district : WahrweltPlan.DISTRICTS) {
            goals.put("the district of " + district.kind(), new BlockPos(district.x() + 1, GROUND, district.z() + 1));
        }
        Set<Stand> reached = SilbernTests.walk(wahrwelt, new Stand(0, (int) WahrweltPlan.LANDING.z, GROUND * 2), (x, z) -> WahrweltPlan.edge(x, z) > 0.0);
        goals.forEach((name, at) -> helper.assertTrue(reached.contains(new Stand(at.getX(), at.getZ(), at.getY() * 2)),
                name + " cannot be walked to; " + reached.size() + " places can"));
        int chests = 0, lanterns = 0, light = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-WahrweltPlan.POINT, GROUND, -WahrweltPlan.POINT, WahrweltPlan.POINT - 1,
                GROUND + WahrweltPlan.UPPER_TOP, WahrweltPlan.POINT - 1)) {
            BlockState state = wahrwelt.getBlockState(pos);
            if (state.getBlock() instanceof LanternBlock || state.getBlock() instanceof CarpetBlock) {
                lanterns += state.getBlock() instanceof LanternBlock ? 1 : 0;
                helper.assertTrue(state.canSurvive(wahrwelt, pos), state + " at " + pos.toShortString() + " hangs from nothing or lies on nothing");
            } else if (state.is(ModBlocks.SUN_GATE.get())) {
                light++;
            } else if (state.is(Blocks.CHEST) && Math.hypot(pos.getX(), pos.getZ()) < WahrweltPlan.UPPER) {
                chests++;
                helper.assertTrue(wahrwelt.getBlockEntity(pos) instanceof ChestBlockEntity chest && Silbern.TREASURY_LOOT.equals(chest.getLootTable())
                        && wahrwelt.getBlockState(pos.above()).isAir(), "the chest at " + pos.toShortString() + " holds no treasure or does not open");
            }
        }
        helper.assertTrue(chests == 4 && lanterns >= 30 && light > 80, chests + " chests, " + lanterns + " lanterns, " + light + " blocks of the gate");
        helper.succeed();
    }

    /** The empty throne leads only one on that has beaten the three guards, and it comes back before it. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void theEmptyThroneLeadsOn(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH), wahrwelt = wahrwelt(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        Vec3 throne = WahrweltTravel.BEFORE_THRONE;
        ShakonmakuTests.hold(helper, shadow, 0, -2);
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(SchattenTravel.enter(soul), "the soul did not come into the shadow");
            soul.connection.teleport(throne.x, throne.y, throne.z, 0.0F, 0.0F);
            soul.serverLevel().getChunkSource().move(soul);
            soul.setShiftKeyDown(true);
        }).thenWaitUntil(() -> GateTests.patiently(helper, TestPlayers.actionBar(soul).stream().anyMatch(line -> line.toString().contains("message.bleach.wahrwelt.guarded")),
                "the soul is not told of the guards")).thenExecute(() -> {
            helper.assertTrue(!ShadowPool.near(shadow, throne) && !SchattenTravel.sink(soul, true) && soul.level() == shadow,
                    "one that has not beaten the guards went after their king");
            AdvancementHolder beaten = helper.getLevel().getServer().getAdvancements().get(WahrweltTravel.GUARDS_BEATEN);
            helper.assertTrue(beaten != null, "there is no such advancement");
            beaten.value().criteria().keySet().forEach(each -> soul.getAdvancements().award(beaten, each));
            helper.assertTrue(WahrweltTravel.mayFollow(soul), "who beat all three may not follow");
        }).thenWaitUntil(() -> GateTests.patiently(helper, soul.level() == wahrwelt, "the soul kneels in vain at " + TravelTests.where(soul))).thenExecuteAfter(5, () -> {
            helper.assertTrue(soul.position().closerThan(WahrweltPlan.LANDING, 3.0), "it came out at " + TravelTests.where(soul));
            helper.assertTrue(DangaiTests.earned(soul, "wahrwelt"), "coming there earned nothing");
            helper.assertFalse(ChainEvents.returnToDeathPoint(soul, GlobalPos.of(BleachWorlds.WAHRWELT, soul.blockPosition()), null), "it keeps its dead");
            soul.setShiftKeyDown(false);
            soul.setPortalCooldown(0);
            // In the middle of a column, as the sheet is.
            soul.setPos(Vec3.atBottomCenterOf(soul.blockPosition()));
            ModBlocks.SUN_GATE.get().defaultBlockState().entityInside(wahrwelt, soul.blockPosition(), soul);
            helper.assertTrue(soul.level() == shadow && soul.position().closerThan(throne, 2.5), "the gate let it out at " + TravelTests.where(soul));
        }).thenSucceed();
    }

    /** The command sends one there and lets it out where it came from; one that falls off comes down softly over Seireitei. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void whoFallsOffWahrweltComesDownSoftly(GameTestHelper helper) {
        ServerLevel wahrwelt = wahrwelt(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        soul.addTag("bleach_wahrwelt_soul");
        BlockPos left = soul.blockPosition();
        helper.startSequence().thenExecuteAfter(5, () -> {
            command(helper, "enter");
            helper.assertTrue(soul.level() == wahrwelt && soul.getData(SoulAttachments.TRAVEL).wahrwelt().isPresent(), "the soul was not sent");
            command(helper, "leave");
            helper.assertTrue(soul.level() == helper.getLevel() && soul.blockPosition().closerThan(left, 3.0), "it was let out at " + TravelTests.where(soul));
            command(helper, "enter");
            soul.connection.teleport(0.5, WahrweltPlan.FALL_Y - 2.0, 200.5, 0.0F, 0.0F);
        }).thenWaitUntil(() -> helper.assertTrue(soul.level().dimension() == BleachWorlds.SOUL_SOCIETY, "it falls for ever")).thenExecute(() ->
                helper.assertTrue(soul.hasEffect(MobEffects.SLOW_FALLING) && soul.getHealth() == soul.getMaxHealth(), "it falls hard")
        ).thenSucceed();
    }

    private static void command(GameTestHelper helper, String word) {
        GateTests.run(helper.getLevel().getServer().createCommandSourceStack(), "bleach wahrwelt @a[tag=bleach_wahrwelt_soul] " + word);
    }
}
