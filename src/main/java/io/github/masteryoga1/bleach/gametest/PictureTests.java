package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.camera.AlbumPage;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.Picture;
import io.github.masteryoga1.bleach.camera.PictureCode;
import io.github.masteryoga1.bleach.camera.PictureFrame;
import io.github.masteryoga1.bleach.camera.PictureStore;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.camera.Prints;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.WallPicture;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for pictures on paper ({@link Prints}) and on walls ({@link WallPicture}): what one costs, where it fits, and that it is the same one again when it comes off. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class PictureTests {
    private PictureTests() {
    }

    /** A new picture in this one's album. */
    private static Photo photo(GameTestHelper helper, UUID holder, boolean tall) {
        Photo photo = new Photo(UUID.randomUUID(), "Us", "Me", 2L, tall);
        store(helper).add(photo, holder, PictureCode.write(new Picture(tall, new int[Picture.LONG * Picture.SHORT])));
        return photo;
    }

    private static PictureStore store(GameTestHelper helper) {
        return PictureStore.get(helper.getLevel().getServer());
    }

    /** A wall of stone this wide and high, its foot on the ground and its face to the south, at z 2. */
    private static void wall(GameTestHelper helper, int wide, int high) {
        for (int x = 0; x < wide; x++) {
            for (int y = 0; y < high; y++) {
                helper.setBlock(1 + x, 2 + y, 2, Blocks.STONE);
            }
        }
    }

    private static InteractionResult use(GameTestHelper helper, ServerPlayer player, int x, int y) {
        BlockPos at = helper.absolutePos(new BlockPos(x, y, 2));
        return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.0, 0.5), Direction.SOUTH, at, false)));
    }

    private static List<WallPicture> hung(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(WallPicture.class, AABB.encapsulatingFullBlocks(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(8, 8, 8))));
    }

    /** One in an album is printed on a piece of paper, and nobody prints one that is not in its own. */
    @GameTest(template = "empty")
    public static void paperMakesAPicture(GameTestHelper helper) {
        ServerPlayer owner = FriendsTests.soul(helper, 4.0, 4.0), other = FriendsTests.soul(helper, 6.0, 4.0);
        Photo photo = photo(helper, owner.getUUID(), false);
        try {
            Album.act(owner, AlbumPage.Act.PRINT, photo.id());
            helper.assertTrue(owner.getInventory().countItem(ModItems.PICTURE.get()) == 0, "it was printed on nothing");
            owner.getInventory().add(new ItemStack(Items.PAPER, 3));
            other.getInventory().add(new ItemStack(Items.PAPER, 3));
            Album.act(owner, AlbumPage.Act.PRINT, photo.id());
            Album.act(owner, AlbumPage.Act.PRINT, photo.id());
            Album.act(other, AlbumPage.Act.PRINT, photo.id());
            helper.assertTrue(owner.getInventory().countItem(Items.PAPER) == 1 && owner.getInventory().countItem(ModItems.PICTURE.get()) == 2, "two prints left " + owner.getInventory().countItem(Items.PAPER) + " paper");
            helper.assertTrue(other.getInventory().countItem(Items.PAPER) == 3 && other.getInventory().countItem(ModItems.PICTURE.get()) == 0, "somebody printed a picture of another's album");
            ItemStack print = owner.getInventory().items.stream().filter(stack -> stack.is(ModItems.PICTURE)).findFirst().orElseThrow();
            helper.assertTrue(print.getCount() == 2 && Print.of(print).equals(new Print(photo, PictureFrame.PAPER)) && print.getHoverName().getString().equals("Us"), "another picture was printed: " + Print.of(print));
        } finally {
            store(helper).remove(photo.id());
        }
        helper.succeed();
    }

    /** It hangs two blocks wide where the wall has room and one where it has not, grows only as far as the wall goes, and comes off as it was. */
    @GameTest(template = "field")
    public static void aPictureHangsWhereItFits(GameTestHelper helper) {
        ServerPlayer owner = FriendsTests.soul(helper, 4.0, 5.0);
        Photo photo = photo(helper, owner.getUUID(), false);
        try {
            wall(helper, 5, 4);
            owner.setItemInHand(InteractionHand.MAIN_HAND, Prints.stack(photo, PictureFrame.PAPER).copyWithCount(3));
            helper.assertTrue(use(helper, owner, 3, 3).consumesAction() && hung(helper).size() == 1 && owner.getMainHandItem().getCount() == 2, "nothing hangs, or it cost " + (3 - owner.getMainHandItem().getCount()));
            helper.assertTrue(DangaiTests.earned(owner, Milestones.PICTURE_WALL), "nothing came of a first picture on a wall");
            WallPicture picture = hung(helper).getFirst();
            helper.assertTrue(picture.size() == 2 && picture.wide() == 2.0F && picture.high() == 1.5F && picture.survives(), "it is " + picture.wide() + " wide");
            helper.assertTrue(use(helper, owner, 3, 3) == InteractionResult.CONSUME && hung(helper).size() == 1 && owner.getMainHandItem().getCount() == 2, "two hang in one place");
            owner.moveTo(helper.absoluteVec(new Vec3(3.5, 2.0, 4.5)));
            Prints.act(owner, picture.getId(), PrintPage.Act.BIGGER);
            helper.assertTrue(picture.size() == 3, "it did not grow: " + picture.size());
            Prints.act(owner, picture.getId(), PrintPage.Act.BIGGER);
            helper.assertTrue(picture.size() == 4 && picture.survives(), "it did not grow to four: " + picture.size());
            Prints.act(owner, picture.getId(), PrintPage.Act.BIGGER);
            helper.assertTrue(picture.size() == WallPicture.LARGEST, "there is a size above the largest");
            Prints.act(owner, picture.getId(), PrintPage.Act.SMALLER);
            Prints.act(owner, picture.getId(), PrintPage.Act.SMALLER);
            Prints.act(owner, picture.getId(), PrintPage.Act.SMALLER);
            Prints.act(owner, picture.getId(), PrintPage.Act.SMALLER);
            helper.assertTrue(picture.size() == 1, "it is no smaller than " + picture.size());
            // Another beside it: now there is no room to grow to that side.
            helper.assertTrue(use(helper, owner, 4, 3).consumesAction() && hung(helper).size() == 2, "no second one fits beside it");
            Prints.act(owner, picture.getId(), PrintPage.Act.BIGGER);
            WallPicture second = hung(helper).stream().filter(other -> other != picture).findFirst().orElseThrow();
            helper.assertTrue(picture.survives() && second.survives(), "one grew into the other");
            Prints.act(owner, picture.getId(), PrintPage.Act.FRAME);
            helper.assertTrue(picture.print().frame() == PictureFrame.WOOD && second.print().frame() == PictureFrame.PAPER, "its frame is " + picture.print().frame());
            picture.hurt(helper.getLevel().damageSources().playerAttack(owner), 1.0F);
            List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, picture.getBoundingBox().inflate(2.0));
            helper.assertTrue(picture.isRemoved() && dropped.size() == 1 && dropped.getFirst().getItem().getCount() == 1 && Print.of(dropped.getFirst().getItem()).equals(new Print(photo, PictureFrame.WOOD)), "it did not come off as it was");
        } finally {
            store(helper).remove(photo.id());
        }
        helper.succeed();
    }

    /** One that stands is as high as one that lies is wide; on a wall one block wide it is small; on the ground or under a ceiling none hangs. */
    @GameTest(template = "field")
    public static void smallWallsHaveSmallPictures(GameTestHelper helper) {
        ServerPlayer owner = FriendsTests.soul(helper, 4.0, 5.0);
        Photo photo = photo(helper, owner.getUUID(), true);
        try {
            wall(helper, 1, 1);
            owner.setItemInHand(InteractionHand.MAIN_HAND, Prints.stack(photo, PictureFrame.GOLD));
            BlockPos block = helper.absolutePos(new BlockPos(1, 2, 2));
            helper.assertTrue(owner.getMainHandItem().useOn(new UseOnContext(owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(block), Direction.UP, block, false))) == InteractionResult.PASS, "it lies on the ground");
            use(helper, owner, 1, 2);
            WallPicture picture = hung(helper).getFirst();
            helper.assertTrue(picture.size() == 1 && picture.high() == 1.0F && picture.wide() == 0.75F && owner.getMainHandItem().isEmpty(), "it is " + picture.wide() + " by " + picture.high());
            CompoundTag saved = new CompoundTag();
            picture.saveWithoutId(saved);
            WallPicture again = new WallPicture(ModEntities.WALL_PICTURE.get(), helper.getLevel());
            again.load(saved);
            helper.assertTrue(again.print().equals(picture.print()) && again.size() == 1 && again.getDirection() == Direction.SOUTH && again.getPos().equals(picture.getPos()) && again.getBoundingBox().equals(picture.getBoundingBox()), "it was saved otherwise");
            again.load(new CompoundTag());
            helper.assertTrue(again.print() == null && again.size() == 1, "of nothing there came something");
            helper.setBlock(1, 2, 2, Blocks.AIR);
            helper.assertTrue(!picture.survives(), "it hangs on nothing");
        } finally {
            store(helper).remove(photo.id());
        }
        helper.succeed();
    }

    /** Who sees a friend's picture may put it into its own album, and then has it though the friend throws it away; who may not build may do that and no more. */
    @GameTest(template = "field")
    public static void aFriendKeepsIt(GameTestHelper helper) {
        ServerPlayer owner = FriendsTests.soul(helper, 4.0, 5.0), friend = TestPlayers.join(helper, GameType.ADVENTURE, new Vec3(3.5, 2.0, 4.5));
        PictureStore store = store(helper);
        Photo photo = photo(helper, owner.getUUID(), false);
        try {
            wall(helper, 4, 3);
            owner.setItemInHand(InteractionHand.MAIN_HAND, Prints.stack(photo, PictureFrame.RED));
            use(helper, owner, 2, 2);
            WallPicture picture = hung(helper).getFirst();
            Prints.act(friend, picture.getId(), PrintPage.Act.FRAME);
            Prints.act(friend, picture.getId(), PrintPage.Act.BIGGER);
            helper.assertTrue(picture.print().frame() == PictureFrame.RED && picture.size() == 2, "who may not build changed it");
            KidoTests.withConfig(BleachConfig.ALBUM_PICTURES, 1, () -> {
                Photo own = photo(helper, friend.getUUID(), false);
                Prints.act(friend, picture.getId(), PrintPage.Act.KEEP);
                helper.assertTrue(store.count(friend.getUUID()) == 1, "a full album took one more");
                store.forget(friend.getUUID(), own.id());
            });
            Prints.act(friend, picture.getId(), PrintPage.Act.KEEP);
            Album.act(owner, AlbumPage.Act.FORGET, photo.id());
            helper.assertTrue(store.has(friend.getUUID(), photo.id()) && !store.has(owner.getUUID(), photo.id()), "the friend did not keep it");
            friend.moveTo(helper.absoluteVec(new Vec3(3.5, 2.0, 30.0)));
            Album.act(friend, AlbumPage.Act.FORGET, photo.id());
            helper.assertTrue(store.photo(photo.id()) == null && picture.print() != null, "it is still there, or fell off the wall for it");
            Prints.act(owner, picture.getId(), PrintPage.Act.KEEP);
            helper.assertTrue(store.count(owner.getUUID()) == 0, "one that is gone was kept");
        } finally {
            store.remove(photo.id());
        }
        helper.succeed();
    }

    /** One in the hand is framed there, only by who holds it; and who looks after the server can take one away for everybody. */
    @GameTest(template = "empty")
    public static void aHeldOneIsFramedInTheHand(GameTestHelper helper) {
        ServerPlayer owner = FriendsTests.soul(helper, 4.0, 5.0);
        Photo photo = photo(helper, owner.getUUID(), false);
        Prints.act(owner, PrintPage.IN_HAND, PrintPage.Act.FRAME);
        owner.setItemInHand(InteractionHand.OFF_HAND, Prints.stack(photo, PictureFrame.BONE));
        Prints.act(owner, PrintPage.IN_HAND, PrintPage.Act.BIGGER);
        Prints.act(owner, PrintPage.IN_HAND, PrintPage.Act.FRAME);
        helper.assertTrue(Print.of(owner.getOffhandItem()).equals(new Print(photo, PictureFrame.PAPER)), "its frame is " + Print.of(owner.getOffhandItem()).frame());
        helper.assertTrue(photo.equals(Prints.before(owner).photo()) && Album.remove(owner.server, photo.id()) && !Album.remove(owner.server, photo.id()) && store(helper).count(owner.getUUID()) == 0, "it was not taken away");
        helper.succeed();
    }

    /** All that is told of one comes over, and every frame has its name. */
    @GameTest(template = "empty")
    public static void everyFrameHasAName(GameTestHelper helper) {
        for (PictureFrame frame : PictureFrame.values()) {
            helper.assertTrue(Language.getInstance().has("picture_frame.bleach." + frame.getSerializedName()), frame + " has no name");
            Print print = new Print(new Photo(UUID.randomUUID(), "", "Me", 1L, true), frame);
            RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            PrintPage.Board board = new PrintPage.Board(PrintPage.IN_HAND, print, true, Optional.of(Component.literal("x")));
            PrintPage.Board.STREAM_CODEC.encode(wire, board);
            helper.assertTrue(PrintPage.Board.STREAM_CODEC.decode(wire).equals(board) && !wire.isReadable(), "the page came over otherwise");
            ItemStack stack = Prints.stack(print.photo(), frame);
            helper.assertTrue(ItemStack.matches(ItemStack.parseOptional(helper.getLevel().registryAccess(), (CompoundTag) stack.save(helper.getLevel().registryAccess())), stack), "it was saved otherwise");
        }
        helper.succeed();
    }
}
