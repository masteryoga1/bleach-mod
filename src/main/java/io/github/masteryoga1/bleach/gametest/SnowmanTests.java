package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Snowman;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Big balls of snow and snowmen: how they are packed, rolled, stacked and dressed, and that nobody loses what one wears. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SnowmanTests {
    private SnowmanTests() {
    }

    private static void floor(GameTestHelper helper, boolean snow) {
        for (BlockPos at : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(14, 1, 14))) {
            helper.setBlock(at, snow ? Blocks.SNOW_BLOCK : Blocks.STONE);
        }
    }

    private static Snowman ball(GameTestHelper helper, double x, double z) {
        return helper.spawn(ModEntities.SNOWMAN.get(), new Vec3(x, 2.0, z));
    }

    private static void put(Snowman snowman, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        snowman.interact(player, InteractionHand.MAIN_HAND);
    }

    /** A stack of snowballs and one more reach into the snow make a big one, and whoever walks against it rolls it along, and it grows; rolled into another it is a snowman. */
    @GameTest(template = "field", batch = "snowman", timeoutTicks = 200)
    public static void aBallRollsAndGrows(GameTestHelper helper) {
        floor(helper, true);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 8.5));
        player.setYRot(-90.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 15));
        player.setShiftKeyDown(true);
        BlockPos snow = helper.absolutePos(new BlockPos(4, 1, 8));
        helper.assertTrue(SnowPlay.scoops(player, snow, Direction.UP), "there is no snow to take");
        Vec3 at = helper.absoluteVec(new Vec3(4.4, 2.0, 8.5));
        SnowPlay.take(player, at);
        helper.assertTrue(player.getMainHandItem().getCount() == 16 && helper.getEntities(ModEntities.SNOWMAN.get()).isEmpty(), "fifteen make " + player.getMainHandItem());
        SnowPlay.take(player, at);
        player.setShiftKeyDown(false);
        List<Snowman> made = helper.getEntities(ModEntities.SNOWMAN.get());
        helper.assertTrue(player.getMainHandItem().isEmpty() && made.size() == 1 && made.getFirst().isBall(), "a whole stack makes " + made + " and leaves " + player.getMainHandItem());
        Snowman first = made.getFirst(), other = ball(helper, 10.5, 8.5);
        float small = first.sizes().getFirst();
        double from = first.getX();
        double[] far = {0.0};
        float[] big = {0.0F};
        helper.onEachTick(() -> {
            if (!first.isRemoved() && helper.getTick() > 3) {
                // As a player walks.
                player.setPos(player.getX() + 0.15, player.getY(), player.getZ());
                far[0] = first.getX() - from;
                big[0] = first.sizes().getFirst();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(first.isRemoved() && !other.isRemoved(), "they have not met; it is " + far[0] + " away");
            List<Float> sizes = other.sizes();
            helper.assertTrue(sizes.size() == 2 && sizes.get(0) >= sizes.get(1) * 1.2F && far[0] > 3.5 && big[0] > small + 0.1F, "after " + far[0] + " blocks it grew to " + big[0] + ", and both make " + sizes);
            helper.assertTrue(other.getBbHeight() > sizes.get(0) * 1.3F && other.canBeCollidedWith() && !other.isBall(), "two balls are no snowman");
        });
    }

    /** Three are the most, the biggest lowest, and it stays where it is. */
    @GameTest(template = "field", batch = "snowman")
    public static void threeBallsAreTheMost(GameTestHelper helper) {
        floor(helper, true);
        Snowman one = ball(helper, 4.5, 8.5);
        for (int more = 0; more < 2; more++) {
            one.take(ball(helper, 10.5, 8.5));
        }
        List<Float> sizes = one.sizes();
        helper.assertTrue(sizes.size() == Snowman.BALLS && sizes.get(0) > sizes.get(1) && sizes.get(1) > sizes.get(2), "three make " + sizes);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.1, 2.0, 8.5));
        Vec3 before = one.position();
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(one.position().multiply(1.0, 0.0, 1.0).distanceTo(before.multiply(1.0, 0.0, 1.0)) < 0.01 && player.isAlive(), "it is pushed from " + before + " to " + one.position());
            helper.succeed();
        });
    }

    /** Whoever pushes it says where it goes, but not through a wall, not from far off, and not of a snowman. */
    @GameTest(template = "field", batch = "snowman")
    public static void whoeverPushesItLeadsIt(GameTestHelper helper) {
        floor(helper, true);
        for (int z = 6; z <= 10; z++) {
            helper.setBlock(new BlockPos(9, 2, z), Blocks.STONE);
            helper.setBlock(new BlockPos(9, 3, z), Blocks.STONE);
        }
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 8.5)), far = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(14.5, 2.0, 2.5));
        Snowman ball = ball(helper, 5.5, 8.5), man = ball(helper, 5.5, 5.5);
        man.take(ball(helper, 12.5, 12.5));
        Vec3 from = ball.position(), stood = man.position();
        ball.rolledBy(far, from.x + 1.0, from.z);
        man.rolledBy(player, from.x + 1.0, from.z);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(ball.position().subtract(from).horizontalDistance() < 0.01 && man.position().subtract(stood).horizontalDistance() < 0.01, "somebody far off rolls it, or a snowman is rolled");
            ball.rolledBy(player, from.x + 1.2, from.z);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(Math.abs(ball.getX() - from.x - 1.2) < 0.01 && ball.sizes().getFirst() > Snowman.FIRST, "it went " + (ball.getX() - from.x) + " and is " + ball.sizes());
            ball.rolledBy(player, Double.NaN, from.z);
            player.setPos(player.getX() + 1.5, player.getY(), player.getZ());
            ball.rolledBy(player, from.x + 4.4, from.z);
        });
        helper.runAfterDelay(8, () -> ball.rolledBy(player, from.x + 4.4, from.z));
        helper.runAfterDelay(11, () -> {
            helper.assertTrue(ball.getBoundingBox().maxX <= helper.absoluteVec(new Vec3(9.0, 2.0, 8.5)).x + 0.01, "it is rolled through a wall, to " + helper.relativeVec(ball.position()));
            helper.succeed();
        });
    }

    /** What is in the hand goes where it belongs, once; a bare hand that crouches has its own things back and nobody else's; whoever made it can knock it over, and then all is given back. */
    @GameTest(template = "field", batch = "snowman", timeoutTicks = 200)
    public static void itIsDressedAndGivesAllBack(GameTestHelper helper) {
        floor(helper, true);
        ServerPlayer maker = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 8.5)), friend = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 11.5));
        ItemStack balls = new ItemStack(Items.SNOWBALL, 16);
        maker.setItemInHand(InteractionHand.MAIN_HAND, balls);
        helper.assertTrue(Snowman.pack(maker, helper.absoluteVec(new Vec3(8.5, 2.0, 8.5))) == null, "there is no room for a ball");
        Snowman man = helper.getEntities(ModEntities.SNOWMAN.get()).getFirst();
        put(man, maker, new ItemStack(Items.CARROT, 2));
        helper.assertTrue(!man.has(Snowman.NOSE) && maker.getMainHandItem().getCount() == 2, "a ball has a nose");
        man.take(ball(helper, 12.5, 8.5));
        put(man, maker, new ItemStack(Items.CARROT, 2));
        put(man, maker, maker.getMainHandItem());
        helper.assertTrue(man.has(Snowman.NOSE) && maker.getMainHandItem().getCount() == 1, "it has two noses, or none; left are " + maker.getMainHandItem());
        put(man, maker, new ItemStack(Items.CHARCOAL, 3));
        put(man, maker, maker.getMainHandItem());
        put(man, maker, maker.getMainHandItem());
        helper.assertTrue(man.has(Snowman.EYES) && man.has(Snowman.MOUTH) && man.has(Snowman.BUTTONS) && maker.getMainHandItem().isEmpty(), "three coals make no face");
        put(man, maker, new ItemStack(Items.IRON_SHOVEL));
        helper.assertTrue(man.held().isEmpty() && !maker.getMainHandItem().isEmpty(), "it holds a shovel without an arm");
        put(man, maker, new ItemStack(Items.STICK, 2));
        put(man, maker, maker.getMainHandItem());
        put(man, maker, new ItemStack(Items.IRON_SHOVEL));
        helper.assertTrue(man.held().is(Items.IRON_SHOVEL) && !man.isWhole() && !Milestones.has(friend, Milestones.SNOWMAN), "its arm holds " + man.held());
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.setDamageValue(7);
        put(man, friend, helmet);
        helper.assertTrue(man.hat().is(Items.DIAMOND_HELMET) && man.isWhole() && friend.getMainHandItem().isEmpty(), "it wears " + man.hat());
        helper.assertTrue(Milestones.has(friend, Milestones.SNOWMAN) && Milestones.has(maker, Milestones.SNOWMAN), "nobody has made a snowman");
        put(man, maker, new ItemStack(Items.RED_CARPET));
        helper.assertTrue(man.scarf() == DyeColor.RED, "its scarf is " + man.scarf());

        // As a world saves it.
        CompoundTag saved = new CompoundTag();
        helper.assertTrue(man.save(saved), "it is not saved");
        Snowman read = new Snowman(ModEntities.SNOWMAN.get(), helper.getLevel());
        read.load(saved);
        helper.assertTrue(read.isWhole() && read.sizes().equals(man.sizes()) && read.hat().getDamageValue() == 7 && read.held().is(Items.IRON_SHOVEL) && read.scarf() == DyeColor.RED && read.has(Snowman.BUTTONS),
                "a world that is saved has another");

        maker.setShiftKeyDown(true);
        put(man, maker, ItemStack.EMPTY);
        helper.assertTrue(man.scarf() == null && maker.getInventory().countItem(Items.RED_CARPET) == 1, "the last thing does not come back");
        put(man, maker, ItemStack.EMPTY);
        helper.assertTrue(man.held().isEmpty() && man.hat().is(Items.DIAMOND_HELMET) && maker.getInventory().countItem(Items.DIAMOND_HELMET) == 0, "somebody else's helmet is taken");
        maker.setShiftKeyDown(false);

        // Who only puts a head on it has not made it.
        Snowman head = ball(helper, 12.5, 12.5);
        head.setPos(friend.position().add(0.3, 0.0, 0.0));
        head.rolledBy(friend, head.getX(), head.getZ());
        man.take(head);
        for (int blow = 0; blow < 5; blow++) {
            man.hurt(friend.damageSources().playerAttack(friend), 5.0F);
        }
        helper.assertTrue(!man.isRemoved(), "anybody can knock it over");
        for (int blow = 0; blow < 3; blow++) {
            helper.assertTrue(!man.isRemoved(), "it falls at blow " + blow);
            man.hurt(maker.damageSources().playerAttack(maker), 1.0F);
        }
        ServerLevel level = helper.getLevel();
        SnowMark mark = SnowMark.get(level.getServer().overworld());
        helper.assertTrue(man.isRemoved() && mark.owes(friend.getUUID()) == 1 && mark.owes(maker.getUUID()) == 6, "it owes " + mark.owes(friend.getUUID()) + " and " + mark.owes(maker.getUUID()));
        SnowMark again = SnowMark.load(mark.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        helper.assertTrue(again.owes(friend.getUUID()) == 1 && again.owes(maker.getUUID()) == 6, "a world that is saved forgets whose it was");
        mark.deliver(level.getServer());
        mark.deliver(level.getServer());
        helper.assertTrue(friend.getInventory().countItem(Items.DIAMOND_HELMET) == 1 && maker.getInventory().countItem(Items.CHARCOAL) == 3 && maker.getInventory().countItem(Items.STICK) == 2
                && mark.owes(maker.getUUID()) == 0 && mark.owes(friend.getUUID()) == 0, "not all is back, or some of it twice");
        helper.succeed();
    }

    /** Where no snow lies it melts away, and nobody's scarf with it. */
    @GameTest(template = "field", batch = "snowman", timeoutTicks = 900)
    public static void itMeltsWhereItIsWarm(GameTestHelper helper) {
        floor(helper, false);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 8.5));
        Snowman man = ball(helper, 10.5, 8.5);
        man.take(ball(helper, 12.5, 8.5));
        put(man, player, new ItemStack(Items.BLUE_CARPET));
        helper.succeedWhen(() -> {
            helper.assertTrue(man.isRemoved(), "it is still " + man.sizes());
            SnowMark mark = SnowMark.get(helper.getLevel().getServer().overworld());
            helper.assertTrue(mark.owes(player.getUUID()) == 1 || player.getInventory().countItem(Items.BLUE_CARPET) == 1, "its scarf melted too");
            mark.deliver(helper.getLevel().getServer());
            helper.assertTrue(player.getInventory().countItem(Items.BLUE_CARPET) == 1, "its scarf is not back");
        });
    }

    /** All it says has words. */
    @GameTest(template = "empty")
    public static void snowmenHaveTheirWords(GameTestHelper helper) {
        List<String> missing = List.of("hint", "ball", "crowd", "no_room", "wants", "want.nose", "want.eyes", "want.mouth", "want.buttons", "want.arm", "want.scarf", "want.hat", "whole", "hello", "not_yours", "not_made",
                "wobbles", "back").stream().map(line -> "message.bleach.snowman." + line).filter(key -> !Language.getInstance().has(key)).toList();
        helper.assertTrue(missing.isEmpty() && Language.getInstance().has("entity.bleach.snowman"), "no words for " + missing);
        helper.succeed();
    }
}
