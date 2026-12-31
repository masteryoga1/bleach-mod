package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.TrophyBlock;
import io.github.masteryoga1.bleach.block.TrophyBlockEntity;
import io.github.masteryoga1.bleach.entity.BazzB;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.trophy.Trophies;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.TrophyRecord;
import io.github.masteryoga1.bleach.trophy.WonBy;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the trophies: each is whole, is handed to all who won it, once, and keeps its winner's name wherever it goes. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TrophyTests {
    private TrophyTests() {
    }

    /** How many of this trophy are in the bag. */
    private static int held(ServerPlayer player, Trophy trophy) {
        return player.getInventory().countItem(trophy.item());
    }

    private static ItemStack inBag(ServerPlayer player, Trophy trophy) {
        return player.getInventory().items.stream().filter(stack -> stack.is(trophy.item())).findFirst().orElse(ItemStack.EMPTY);
    }

    private static long told(ServerPlayer player, String key) {
        return TestPlayers.chat(player).stream().filter(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals("message.bleach.trophy." + key)).count();
    }

    /** Each has its advancement, its block that may stand, its item, and words for all of them. */
    @GameTest(template = "empty")
    public static void eachIsWhole(GameTestHelper helper) {
        Language words = Language.getInstance();
        for (Trophy trophy : Trophy.values()) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(BleachMod.id(trophy.id())) != null, trophy.id() + " is no advancement");
            TrophyBlock block = ModBlocks.TROPHIES.get(trophy).get();
            helper.assertTrue(block.trophy() == trophy && block.asItem() == trophy.item() && block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState()) != null,
                    trophy.id() + "'s block or item is another's");
            for (Component said : List.of(block.getName(), trophy.how(), trophy.group().title())) {
                helper.assertTrue(words.has(((TranslatableContents) said.getContents()).getKey()), "no words for " + said);
            }
            helper.assertTrue(trophy.item().components().has(DataComponents.FIRE_RESISTANT), trophy.id() + " burns");
        }
        helper.succeed();
    }

    /** It comes with the advancement, once, away from the hands and with its winner's name; where there is no room, not at all. */
    @GameTest(template = "field")
    public static void theFirstIsHandedOver(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5);
        Milestones.grant(one, Milestones.GRAND_FISHER);
        ItemStack won = inBag(one, Trophy.GRAND_FISHER);
        WonBy by = won.get(ModComponents.WON_BY);
        helper.assertTrue(held(one, Trophy.GRAND_FISHER) == 1 && one.getMainHandItem().isEmpty() && told(one, "won") == 1, "handed " + won + ", " + TestPlayers.chat(one));
        helper.assertTrue(by != null && by.name().equals("test-player") && Math.abs(by.at() - System.currentTimeMillis() / 1000L) < 600, "won by " + by);
        Milestones.grant(one, Milestones.GRAND_FISHER);
        helper.assertTrue(held(one, Trophy.GRAND_FISHER) == 1 && one.getData(SoulAttachments.TROPHIES).has(Trophy.GRAND_FISHER), "handed twice, or not noted");
        // The hand is the last place, and is left alone.
        for (int slot = 0; slot < one.getInventory().items.size(); slot++) {
            if (slot != one.getInventory().selected && one.getInventory().getItem(slot).isEmpty()) {
                one.getInventory().setItem(slot, new ItemStack(Items.DIRT));
            }
        }
        Milestones.grant(one, Milestones.SHRIEKER);
        helper.assertTrue(held(one, Trophy.SHRIEKER) == 0 && told(one, "won.waits") == 1 && Trophies.isWon(one, Trophy.SHRIEKER)
                && !one.getData(SoulAttachments.TROPHIES).has(Trophy.SHRIEKER), "where did it go with a full bag?");
        helper.succeed();
    }

    /** In a duel nothing is handed over: all in the bag there is lost at its end. Nor to the dead. */
    @GameTest(template = "field")
    public static void noneIsLost(GameTestHelper helper) {
        ServerPlayer guest = FriendsTests.soul(helper, 4.5, 4.5), dead = FriendsTests.soul(helper, 6.5, 4.5);
        CompoundTag note = new CompoundTag();
        note.putBoolean("note", true);
        guest.setData(SoulAttachments.BEFORE_DUEL, note);
        Milestones.grant(guest, Milestones.BANKAI);
        guest.removeData(SoulAttachments.BEFORE_DUEL);
        dead.setHealth(0.0F);
        Milestones.grant(dead, Milestones.BANKAI);
        dead.setHealth(20.0F);
        for (ServerPlayer soul : List.of(guest, dead)) {
            helper.assertTrue(held(soul, Trophy.BANKAI) == 0 && soul.getData(SoulAttachments.TROPHIES).equals(TrophyRecord.NONE) && told(soul, "won.waits") == 1, "handed where it is lost");
        }
        helper.succeed();
    }

    /** All who had a part in a foe's fall win its trophy, friend or stranger. */
    @GameTest(template = "field")
    public static void allWhoFoughtHaveOne(GameTestHelper helper) {
        ServerPlayer killer = FriendsTests.soul(helper, 4.5, 4.5), striker = FriendsTests.soul(helper, 6.5, 4.5), idle = FriendsTests.soul(helper, 8.5, 4.5);
        BazzB knight = SternritterTests.knight(helper, ModEntities.BAZZ_B.get(), new Vec3(12.5, 2.0, 12.5));
        knight.hurt(striker.damageSources().playerAttack(striker), 1.0F);
        knight.setHealth(0.0F);
        knight.die(killer.damageSources().playerAttack(killer));
        knight.discard();
        helper.assertTrue(held(killer, Trophy.BAZZ_B) == 1 && held(striker, Trophy.BAZZ_B) == 1 && held(idle, Trophy.BAZZ_B) == 0, "who has one?");
        helper.succeed();
    }

    /** Put up, it faces its owner and says who won it; saved, blown up or taken down, it still does. */
    @GameTest(template = "field")
    public static void itKeepsItsName(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5);
        BlockPos floor = helper.absolutePos(new BlockPos(4, 1, 7)), at = floor.above();
        try {
            ItemStack trophy = Trophies.stack(one, Trophy.CROWN);
            WonBy by = trophy.get(ModComponents.WON_BY);
            trophy.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
            one.setItemInHand(InteractionHand.MAIN_HAND, trophy);
            one.gameMode.useItemOn(one, one.level(), one.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false));
            BlockState stands = one.level().getBlockState(at);
            helper.assertTrue(stands.is(ModBlocks.TROPHIES.get(Trophy.CROWN).get()) && stands.getValue(TrophyBlock.FACING) == Direction.NORTH, "there is " + stands);
            helper.assertTrue(one.getMainHandItem().isEmpty() && DangaiTests.earned(one, Milestones.TROPHY), "put up, and nothing came of it");
            helper.assertTrue(one.level().getBlockEntity(at) instanceof TrophyBlockEntity stood && by.equals(stood.wonBy())
                    && stood.saveCustomOnly(one.registryAccess()).contains("won_by"), "it forgot who won it");
            one.gameMode.useItemOn(one, one.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            helper.assertTrue(TestPlayers.actionBar(one).toString().contains("message.bleach.trophy.look"), "it says nothing: " + TestPlayers.actionBar(one));
            one.level().explode(null, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 4.0F, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            helper.assertTrue(one.level().getBlockState(at) == stands, "a blast broke it");
            one.gameMode.destroyBlock(at);
            List<ItemEntity> dropped = one.level().getEntities(EntityType.ITEM, new net.minecraft.world.phys.AABB(at).inflate(1.0), item -> item.getItem().is(Trophy.CROWN.item()));
            helper.assertTrue(dropped.size() == 1 && by.equals(dropped.getFirst().getItem().get(ModComponents.WON_BY))
                    && dropped.getFirst().getItem().getHoverName().getString().equals("Mine"), "taken down: " + dropped);
            dropped.forEach(ItemEntity::discard);
        } finally {
            one.level().removeBlock(at, false);
        }
        helper.succeed();
    }
}
