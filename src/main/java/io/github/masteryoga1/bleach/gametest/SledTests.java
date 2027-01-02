package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Sled;
import io.github.masteryoga1.bleach.entity.SnowHill;
import io.github.masteryoga1.bleach.item.SledItem;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowSlope;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Sleds, and the hill for them that stands by the town's river while it snows. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SledTests {
    private SledTests() {
    }

    /** The hill goes down without a step, all of its run lies on the grass of the bank, and it is there and gone with the snow. */
    @GameTest(template = "empty")
    public static void theHillIsWhole(GameTestHelper helper) {
        double x = (SnowSlope.WEST + SnowSlope.EAST) / 2.0, last = SnowSlope.HIGH;
        for (double z = SnowSlope.TOP; z >= SnowSlope.FOOT; z -= 0.1) {
            double high = SnowSlope.high(x, z);
            helper.assertTrue(high <= last && last - high < 0.06, "at " + z + " it goes from " + last + " to " + high);
            last = high;
        }
        helper.assertTrue(last < 0.01 && SnowSlope.high(x, SnowSlope.JUMP_TO) == SnowSlope.JUMP_HIGH && SnowSlope.high(x, SnowSlope.JUMP_TO - 0.01) == 0.0, "it ends at " + last);
        for (AABB part : SnowSlope.PARTS) {
            double most = SnowSlope.high(Math.min(part.getCenter().x, SnowSlope.EAST + (part.minZ >= SnowSlope.TOP ? 99.0 : -1.0)), part.getCenter().z);
            helper.assertTrue(Math.abs(part.maxY - SnowSlope.GRASS - most) < 0.01, "it bears at " + part.maxY + " and is drawn at " + most);
        }
        for (int z = (int) SnowSlope.FINISH; z < SnowSlope.SOUTH; z++) {
            for (int west = (int) SnowSlope.WEST; west < SnowSlope.EAST; west++) {
                helper.assertTrue(KarakuraPlan.ground(west, z) == SnowSlope.GRASS - 1, west + " " + z + " is no grass of the bank");
            }
        }
        for (SnowSlope.Flags two : SnowSlope.FLAGS) {
            helper.assertTrue(two.x() - SnowSlope.Flags.HALF > 16.0 && two.x() + SnowSlope.Flags.HALF < 28.0 && two.z() < SnowSlope.JUMP_TO && two.z() > SnowSlope.FINISH, two + " are not on the bank");
        }
        SnowSlope.WAITING.forEach(place -> helper.assertTrue(SnowSlope.high(place[0], place[1]) == SnowSlope.HIGH, "a sled does not wait on top"));
        helper.assertTrue(SnowSlope.grown(SnowSlope.GROWS) == 0.0F && SnowSlope.grown(SnowSlope.STANDS) == 1.0F && SnowSlope.grown(SnowSlope.SINKS) == 1.0F && SnowSlope.grown(SnowSlope.GONE) == 0.0F
                && SnowSlope.GONE < SnowCourse.END, "it does not come and go with the snow");
        List<String> missing = List.of("item.bleach.sled", "tooltip.bleach.sled", "entity.bleach.sled", "entity.bleach.snow_hill", "subtitles.bleach.snow.glide", "message.bleach.sled.no_hill", "message.bleach.sled.hint",
                "message.bleach.sled.time", "message.bleach.sled.done", "message.bleach.sled.done.missed", "message.bleach.sled.first", "message.bleach.sled.best", "message.bleach.sled.not_best", "message.bleach.sled.again")
                .stream().filter(key -> !Language.getInstance().has(key)).toList();
        helper.assertTrue(missing.isEmpty(), "no words for " + missing);
        helper.succeed();
    }

    /** It glides far over snow and is soon still on stone, and down a step it gets faster. */
    @GameTest(template = "field")
    public static void aSledGlidesOverSnow(GameTestHelper helper) {
        for (BlockPos at : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(14, 1, 14))) {
            helper.setBlock(at, at.getX() < 8 ? Blocks.SNOW_BLOCK : Blocks.STONE);
        }
        Sled snow = helper.spawn(ModEntities.SLED.get(), new Vec3(4.5, 2.0, 2.5)), stone = helper.spawn(ModEntities.SLED.get(), new Vec3(11.5, 2.0, 2.5));
        double from = snow.getZ();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(snow.onGround() && snow.getZ() == from, "it does not stand still");
            snow.setDeltaMovement(0.0, 0.0, 0.3);
            stone.setDeltaMovement(0.0, 0.0, 0.3);
        });
        helper.runAfterDelay(35, () -> {
            double far = snow.getZ() - from, dry = stone.getZ() - from;
            helper.assertTrue(far > 7.0 && dry > 0.5 && dry < 2.5, "over snow it glides " + far + ", over stone " + dry);
            helper.succeed();
        });
    }

    /** Two sit on it and a third does not, a dye paints it, and it is put down and picked up in its colour; one that is struck to pieces drops. */
    @GameTest(template = "field", batch = "sled")
    public static void aSledIsForTwo(GameTestHelper helper) {
        helper.setBlock(new BlockPos(8, 1, 8), Blocks.SNOW_BLOCK);
        List<ServerPlayer> friends = List.of(TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(7.5, 2.0, 6.5)), TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 6.5)),
                TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(9.5, 2.0, 6.5)));
        ServerPlayer first = friends.getFirst();
        ItemStack carried = new ItemStack(ModItems.SLED.get());
        helper.assertTrue(SledItem.paint(carried) == DyeColor.RED, "a new one is no red one");
        Sled sled = Sled.of(helper.getLevel(), helper.absoluteVec(new Vec3(8.5, 2.0, 8.5)), 0.0F, DyeColor.RED);
        helper.getLevel().addFreshEntity(sled);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LIME_DYE, 2));
        sled.interact(first, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.paint() == DyeColor.LIME && first.getMainHandItem().getCount() == 1 && !first.isPassenger(), "the dye does not take");
        first.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        friends.forEach(friend -> sled.interact(friend, InteractionHand.MAIN_HAND));
        helper.assertTrue(sled.getPassengers().size() == 2 && sled.getControllingPassenger() == first && !friends.getLast().isPassenger(), "on it sit " + sled.getPassengers());
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(3.5, 2.0, 3.5));
        helper.assertTrue(!pig.startRiding(sled), "a pig rides as well");
        helper.assertTrue(first.isInvulnerableTo(helper.getLevel().damageSources().inWall()) && !friends.getLast().isInvulnerableTo(helper.getLevel().damageSources().inWall()), "who rides into a tree is hurt by it");
        friends.getLast().setShiftKeyDown(true);
        sled.interact(friends.getLast(), InteractionHand.MAIN_HAND);
        helper.assertTrue(!sled.isRemoved(), "it is taken from under its riders");
        sled.ejectPassengers();
        CompoundTag saved = new CompoundTag();
        helper.assertTrue(sled.save(saved) && EntityType.create(saved, helper.getLevel()).map(read -> read instanceof Sled same && same.paint() == DyeColor.LIME && !same.isLent()).orElse(false), "a saved one is another");
        sled.interact(friends.getLast(), InteractionHand.MAIN_HAND);
        ItemStack back = friends.getLast().getMainHandItem();
        helper.assertTrue(sled.isRemoved() && back.is(ModItems.SLED.get()) && SledItem.paint(back) == DyeColor.LIME, "crouching has " + back);
        Sled other = Sled.of(helper.getLevel(), helper.absoluteVec(new Vec3(8.5, 2.0, 10.5)), 0.0F, DyeColor.PINK);
        helper.getLevel().addFreshEntity(other);
        for (int blow = 0; blow < 5 && !other.isRemoved(); blow++) {
            other.hurt(helper.getLevel().damageSources().playerAttack(first), 1.0F);
        }
        List<ItemEntity> dropped = helper.getEntities(EntityType.ITEM);
        helper.assertTrue(other.isRemoved() && dropped.size() == 1 && SledItem.paint(dropped.getFirst().getItem()) == DyeColor.PINK, "it drops " + dropped);
        helper.succeed();
    }

    /** Where the hill's town lies in {@link #aRideIsTimed}, so that the hill hangs in the air over the field. */
    private static BlockPos corner(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(-11, 100, -126));
    }

    private static void hold(ServerLevel level, BlockPos corner, boolean held) {
        ChunkPos.rangeClosed(new ChunkPos(corner.offset(0, 0, 48)), new ChunkPos(corner.offset(48, 0, 158))).forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, held));
    }

    @AfterBatch(batch = "sled_hill")
    public static void leaveNothing(ServerLevel level) {
        BlockPos corner = KarakuraTown.corner(level);
        if (corner != null) {
            hold(level, corner, false);
        }
        SnowMark.get(level).forget();
        KarakuraTown.found(level, null);
    }

    /**
     * The hill grows with the snow and lifts what stands there, sleds wait on it, whoever rides through all flags and the finish has a
     * time that the world keeps, and with the snow all of it goes. What is built in its place keeps it away.
     */
    @GameTest(template = "field", batch = "sled_hill", timeoutTicks = 900)
    public static void aRideIsTimed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = corner(helper);
        KarakuraTown.found(level, corner);
        hold(level, corner, true);
        SnowDay.begin(level, corner);
        SnowDay.skipTo(level, SnowCourse.COVERED);
        List<BlockPos> wall = BlockPos.betweenClosedStream(corner.offset(18, -4, 138), corner.offset(20, -2, 138)).map(BlockPos::immutable).toList();
        wall.forEach(at -> level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState()));
        helper.assertTrue(SnowHill.inTheWay(level, corner, SnowSlope.PARTS).size() == wall.size(), "in its way are " + SnowHill.inTheWay(level, corner, SnowSlope.PARTS));
        wall.forEach(at -> level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
        level.setBlockAndUpdate(wall.getFirst(), Blocks.BLUE_CARPET.defaultBlockState());
        helper.assertTrue(SnowHill.inTheWay(level, corner, SnowSlope.PARTS).isEmpty(), "a carpet is in its way");
        level.setBlockAndUpdate(wall.getFirst(), Blocks.AIR.defaultBlockState());

        Vec3 top = Vec3.atLowerCornerOf(corner).add(19.5, SnowSlope.GRASS + SnowSlope.HIGH, 139.5);
        Pig pig = EntityType.PIG.create(level);
        pig.setNoGravity(true);
        pig.setNoAi(true);
        pig.moveTo(top.x + 8.0, top.y - 4.0, top.z);
        level.addFreshEntity(pig);
        ServerPlayer rider = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(8.5, 2.0, 8.5));
        ServerPlayer late = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(7.5, 2.0, 8.5));
        Sled[] sled = {null};
        helper.onEachTick(() -> {
            if (SnowDay.on(level)) {
                SnowDay.tick(level);
            }
            Sled ridden = sled[0];
            if (ridden != null && rider.getVehicle() == ridden) {
                // As its rider's client says it goes: straight down, and from flag to flag.
                double z = ridden.getZ() - 0.8 - corner.getZ(), x = z > 107.0 ? 19.8 : z > 95.0 ? Mth.lerp((107.0 - z) / 12.0, 19.8, 22.8) : z > 82.0 ? Mth.lerp((95.0 - z) / 13.0, 22.8, 20.0) : 20.0;
                ridden.setPos(corner.getX() + x, corner.getY() + SnowSlope.GRASS + SnowSlope.high(x, z), corner.getZ() + z);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(SnowHill.in(level) != null, "no hill stands"))
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(Sled.class, AABB.ofSize(top, 8.0, 2.0, 8.0), Sled::isLent).size() == SnowSlope.WAITING.size(), "no sleds wait"))
                .thenExecute(() -> {
                    helper.assertTrue(Math.abs(pig.getY() - top.y) < 0.01, "a pig is left in the snow at " + (pig.getY() - top.y));
                    helper.assertTrue(SnowHill.floor(level, top.x, top.z) == top.y && Double.isNaN(SnowHill.floor(level, top.x, top.z - 50.0)), "its floor is at " + SnowHill.floor(level, top.x, top.z));
                    helper.assertTrue(!level.noCollision(rider, rider.getDimensions(rider.getPose()).makeBoundingBox(top.add(0.0, -0.1, 0.0))) && level.noCollision(rider, rider.getDimensions(rider.getPose()).makeBoundingBox(top.add(0.0, 0.01, 0.0))),
                            "nobody can stand on it");
                    pig.discard();
                    Sled waiting = level.getEntitiesOfClass(Sled.class, AABB.ofSize(top, 8.0, 2.0, 8.0), Sled::isLent).getFirst();
                    rider.teleportTo(top.x, top.y, top.z);
                    helper.assertTrue(waiting.interact(rider, InteractionHand.MAIN_HAND).consumesAction() && rider.getVehicle() == waiting, "nobody may ride it");
                    sled[0] = waiting;
                })
                .thenWaitUntil(() -> helper.assertTrue(sled[0].getZ() - corner.getZ() < 90.0, "it does not get to the last flags"))
                .thenExecute(() -> helper.assertTrue(late.startRiding(sled[0], true), "there is no room for one more"))
                .thenWaitUntil(() -> helper.assertTrue(Milestones.has(rider, Milestones.SLED), "the finish does not count"))
                .thenExecute(() -> {
                    List<SnowMark.Ride> rides = SnowMark.get(level).rides();
                    helper.assertTrue(Milestones.has(rider, Milestones.SLED_FLAGS) && rides.size() == 1 && rides.getFirst().name().equals(rider.getScoreboardName()) && rides.getFirst().took() > 60 && rides.getFirst().took() < 130,
                            "the best are " + rides);
                    SnowMark read = SnowMark.load(SnowMark.get(level).save(new CompoundTag(), level.registryAccess()), level.registryAccess());
                    helper.assertTrue(read.rides().equals(rides) && read.rode(rider, 20) == rides.getFirst().took() && read.rode(rider, 30) == 20 && read.rides().getFirst().took() == 20, "the world forgets them");
                    helper.assertTrue(late.getVehicle() == sled[0] && !Milestones.has(late, Milestones.SLED), "who got on halfway has come down all of it");
                    sled[0].ejectPassengers();
                    SnowDay.skipTo(level, SnowSlope.GONE - 5);
                })
                .thenWaitUntil(() -> helper.assertTrue(SnowHill.in(level) == null, "it is left when the snow goes"))
                .thenExecute(() -> SnowDay.end(level))
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(Sled.class, new AABB(corner).inflate(200.0)).isEmpty(), "lent sleds are left"))
                .thenSucceed();
    }
}
