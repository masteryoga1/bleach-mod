package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.SquadFlagBlockEntity;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.SquadPagePayload;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.RacePage;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.squad.FlagCanvas;
import io.github.masteryoga1.bleach.squad.FlagPattern;
import io.github.masteryoga1.bleach.squad.FlagStamp;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadCheer;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadFlags;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadMark;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.squad.SquadPrize;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.squad.Squads;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Tests for squads: the flag and its tools, whose flag a team flies, the page and the cheer. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SquadTests {
    private SquadTests() {
    }

    /** How many dots of this flag have this colour. */
    private static int count(SquadFlag flag, int dye) {
        int count = 0;
        for (int at = 0; at < SquadFlag.DOTS; at++) {
            count += flag.dye(at % SquadFlag.WIDE, at / SquadFlag.WIDE) == dye ? 1 : 0;
        }
        return count;
    }

    /** What is painted stays so through a save and over the wire, whatever bytes come, and every pattern and picture is some of the flag and not all. */
    @GameTest(template = "empty")
    public static void aFlagIsKeptAsItIsPainted(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 40; i++) {
            SquadFlag flag = SquadFlag.surprise(random);
            Tag saved = SquadFlag.CODEC.encodeStart(NbtOps.INSTANCE, flag).getOrThrow();
            helper.assertTrue(SquadFlag.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(flag), "another flag came out of the save");
            var wire = Unpooled.buffer();
            SquadFlag.STREAM_CODEC.encode(wire, flag);
            helper.assertTrue(wire.readableBytes() == SquadFlag.BYTES && SquadFlag.STREAM_CODEC.decode(wire).equals(flag), "another flag came over the wire");
            helper.assertTrue(flag.colours(4).length >= 2 && new FlagCanvas(flag).flag().equals(flag), "a flag by chance shows nothing, or is another once taken in hand");
        }
        helper.assertTrue(SquadFlag.of(new byte[3]).equals(SquadFlag.PLAIN) && SquadFlag.of(new byte[999]).equals(SquadFlag.PLAIN), "too few or too many bytes made no flag");
        for (FlagPattern pattern : FlagPattern.values()) {
            FlagCanvas canvas = new FlagCanvas(SquadFlag.PLAIN);
            canvas.pattern(pattern, 3, 5);
            int inked = count(canvas.flag(), 5);
            helper.assertTrue(inked + count(canvas.flag(), 3) == SquadFlag.DOTS && (pattern == FlagPattern.PLAIN ? inked == 0 : inked > 60 && inked < SquadFlag.DOTS - 60), pattern + " inks " + inked);
        }
        for (FlagStamp stamp : FlagStamp.values()) {
            helper.assertTrue(stamp.shape().wide() <= 16 && stamp.shape().high() <= 16, stamp + " is too large for its place on the page");
            FlagCanvas canvas = new FlagCanvas(SquadFlag.PLAIN);
            canvas.stamp(stamp.shape(), 16, 10, 14);
            int whole = count(canvas.flag(), 14);
            canvas.pattern(FlagPattern.PLAIN, 0, 0);
            canvas.stamp(stamp.shape(), 0, 0, 14);
            helper.assertTrue(whole > 30 && count(canvas.flag(), 14) < whole, stamp + " has " + whole + " dots, or goes over the edge to the other side");
        }
        for (char sign = ' '; sign < 256; sign++) {
            boolean letter = sign >= '0' && sign <= '9' || sign >= 'a' && sign <= 'z' || sign >= 'A' && sign <= 'Z';
            helper.assertTrue(letter == (FlagStamp.letter(sign) != null), "the sign " + (int) sign);
        }
        helper.succeed();
    }

    /** The brush leaves no gap and stays on the flag, the mirror does both halves, and paint runs no further than its colour. */
    @GameTest(template = "empty")
    public static void theToolsPaintWhatTheyShould(GameTestHelper helper) {
        FlagCanvas canvas = new FlagCanvas(SquadFlag.PLAIN);
        canvas.line(0, 0, 31, 19, 1, 4, false);
        helper.assertTrue(count(canvas.flag(), 4) == 32 && canvas.dye(0, 0) == 4 && canvas.dye(31, 19) == 4, "a slanting stroke has gaps");
        // The stroke parts the flag in two: paint poured above it stays there.
        canvas.fill(31, 0, 9, false);
        helper.assertTrue(canvas.dye(20, 2) == 9 && canvas.dye(2, 18) == 0 && canvas.dye(0, 0) == 4, "the paint ran over the stroke");
        canvas.pattern(FlagPattern.PLAIN, 0, 0);
        canvas.line(1, 5, 1, 5, 3, 2, true);
        helper.assertTrue(count(canvas.flag(), 2) == 18 && canvas.dye(0, 4) == 2 && canvas.dye(31, 6) == 2 && canvas.dye(30, 5) == 2, "the mirror shows something else");
        canvas.line(0, 0, 0, 0, 4, 7, false);
        helper.assertTrue(count(canvas.flag(), 7) == 9, "a fat brush in the corner paints " + count(canvas.flag(), 7));
        helper.succeed();
    }

    private static SquadLook look(String name, int dye) {
        FlagCanvas canvas = new FlagCanvas(SquadFlag.PLAIN);
        canvas.pattern(FlagPattern.CROSS, 0, dye);
        return new SquadLook(name, canvas.flag());
    }

    private static String flies(ServerPlayer player) {
        Squad squad = Squads.flownBy(player);
        return squad == null ? null : squad.look().name();
    }

    /** One alone has its own; a team flies its leader's, or the first there is; and who leaves has its own back. */
    @GameTest(template = "field")
    public static void aTeamFliesOneFlag(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5), three = FriendsTests.soul(helper, 8.5, 4.5);
        helper.assertTrue(flies(one) == null && SquadPage.of(one, null).members().size() == 1, "a squad before it was made");
        SquadPage.make(two, look("Seconds", 4));
        helper.assertTrue("Seconds".equals(flies(two)) && flies(one) == null && DangaiTests.earned(two, Milestones.SQUAD) && !DangaiTests.earned(one, Milestones.SQUAD), "one alone has no squad of its own");
        FriendsTests.team(helper, one, two);
        FriendsTests.team(helper, one, three);
        helper.assertTrue("Seconds".equals(flies(one)) && "Seconds".equals(flies(three)), "a team whose leader has none does not fly the one it has");
        SquadPage.make(one, look("Firsts", 5));
        helper.assertTrue("Firsts".equals(flies(one)) && "Firsts".equals(flies(two)) && "Firsts".equals(flies(three)), "a team does not fly its leader's");
        SquadPage.Board board = SquadPage.of(two, null);
        helper.assertTrue(board.flies().orElseThrow().owner().equals(one.getUUID()) && board.own().orElseThrow().name().equals("Seconds") && board.members().size() == 3
                && board.members().getFirst().soul().equals(one.getUUID()) && board.members().stream().allMatch(SquadPage.Member::here), "the page says something else: " + board);
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        SquadPagePayload sent = new SquadPagePayload(board, true);
        SquadPagePayload.STREAM_CODEC.encode(wire, sent);
        helper.assertTrue(SquadPagePayload.STREAM_CODEC.decode(wire).equals(sent) && !wire.isReadable(), "the page changed on its way");
        Friends.get(two.server).leave(two.getUUID());
        helper.assertTrue("Seconds".equals(flies(two)) && "Firsts".equals(flies(three)), "who left took the wrong flag along");
        Squads.get(one.server).remove(one.getUUID());
        helper.assertTrue(flies(three) == null, "a squad that is gone still flies");
        Squads.get(one.server).remove(two.getUUID());
        helper.succeed();
    }

    private static BlockState putUp(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos against, Direction face) {
        BlockPos at = helper.absolutePos(against);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(at).relative(face, 0.5), face, at, false)));
        return helper.getLevel().getBlockState(at.relative(face));
    }

    /** A flag is whose squad's its bearer goes with, on a pole or a wall, and it keeps that when it is taken down, whoever puts it up again. */
    @GameTest(template = "field")
    public static void aFlagIsItsSquads(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 9.5, 4.5);
        ServerLevel level = helper.getLevel();
        SquadPage.make(one, look("Flyers", 6));
        ItemStack carried = ModItems.SQUAD_FLAG.toStack(3);
        carried.getItem().inventoryTick(carried, level, two, 0, false);
        helper.assertTrue(!carried.has(ModComponents.SQUAD), "a flag became that of a squad there is none of");
        carried.getItem().inventoryTick(carried, level, one, 0, false);
        helper.assertTrue(carried.get(ModComponents.SQUAD).owner().equals(one.getUUID()), "a flag in the bag did not become its bearer's squad's");
        BlockPos floor = new BlockPos(6, 1, 6), pole = floor.above(), wall = new BlockPos(6, 3, 9), hung = wall.north();
        helper.setBlock(wall, Blocks.STONE);
        // Put up by another, it is still the flag it was.
        BlockState standing = putUp(helper, two, carried.split(1), floor, Direction.UP);
        helper.assertTrue(standing.is(ModBlocks.SQUAD_FLAG.get()) && mark(helper, pole).owner().equals(one.getUUID()) && DangaiTests.earned(two, Milestones.SQUAD_FLAG), "a flag on a pole is " + standing);
        BlockState hangs = putUp(helper, one, ModItems.GIANT_SQUAD_FLAG.toStack(), wall, Direction.NORTH);
        helper.assertTrue(hangs.is(ModBlocks.GIANT_SQUAD_WALL_FLAG.get()) && hangs.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH && mark(helper, hung).owner().equals(one.getUUID()),
                "a flag on a wall is " + hangs);
        // Taken down it is the same flag, and it falls with what holds it.
        List<ItemStack> drops = Block.getDrops(hangs, level, helper.absolutePos(hung), level.getBlockEntity(helper.absolutePos(hung)));
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.GIANT_SQUAD_FLAG) && one.getUUID().equals(drops.getFirst().get(ModComponents.SQUAD).owner()), "taken down it gives " + drops);
        helper.setBlock(wall, Blocks.AIR);
        helper.assertTrue(helper.getBlockState(hung).isAir(), "a flag hangs on nothing");
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(hung)).inflate(3.0)).stream().anyMatch(item -> item.getItem().has(ModComponents.SQUAD)), "it fell, and is gone");
        // Who has no squad puts up a white one, which is that of the squad it makes then, and is told so.
        helper.setBlock(pole, Blocks.AIR);
        putUp(helper, two, ModItems.SQUAD_FLAG.toStack(), floor, Direction.UP);
        helper.assertTrue(mark(helper, pole).owner().equals(two.getUUID()), "a white flag is nobody's");
        SquadPage.make(two, look("Runners", 7));
        helper.assertTrue(Squads.get(two.server).of(mark(helper, pole).owner()).look().name().equals("Runners"), "a white flag did not become that of its owner's squad");
        SquadFlags.used(one, (SquadFlagBlockEntity) level.getBlockEntity(helper.absolutePos(pole)));
        helper.setBlock(pole, Blocks.AIR);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(floor)).inflate(8.0)).forEach(ItemEntity::discard);
        Squads.get(one.server).remove(one.getUUID());
        Squads.get(one.server).remove(two.getUUID());
        helper.succeed();
    }

    /** Badges are of the squad a player goes with now, where the player chose, and every change is told once. */
    @GameTest(template = "empty")
    public static void badgesGoWithTheSquad(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5);
        helper.assertTrue(!Badges.of(one).on(Badges.CHEST) && Badges.of(one).squad().isEmpty(), "a badge of no squad");
        SquadPage.make(one, look("Pins", 8));
        Badges.Worn first = Badges.of(one);
        helper.assertTrue(first.on(Badges.CHEST) && first.on(Badges.NAME) && !first.on(Badges.BACK) && first.squad().orElseThrow().equals(one.getUUID()), "who made a squad wears " + first);
        FriendsTests.team(helper, one, two);
        Badges.wear(two, Badges.BACK | Badges.ARM | 1 << 20);
        helper.assertTrue(Badges.of(two).equals(new Badges.Worn(Optional.of(one.getUUID()), Badges.BACK | Badges.ARM)) && two.getData(SoulAttachments.SQUAD_WORN).equals(Badges.of(two)), "a friend wears " + Badges.of(two));
        Friends.get(two.server).leave(two.getUUID());
        Badges.look(two);
        helper.assertTrue(two.getData(SoulAttachments.SQUAD_WORN).squad().isEmpty() && two.getData(SoulAttachments.SQUAD_WORN).where() == (Badges.BACK | Badges.ARM), "who left wears " + two.getData(SoulAttachments.SQUAD_WORN));
        KidoTests.withConfig(BleachConfig.SQUADS, false, () -> helper.assertTrue(Badges.of(one).squad().isEmpty(), "badges while squads are off"));
        Squads.get(one.server).remove(one.getUUID());
        helper.succeed();
    }

    /** What friends win goes to the one squad they go with, opens one thing after the other, and is kept through a new flag and a save. */
    @GameTest(template = "empty")
    public static void starsOpenTheExtras(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5);
        Squads squads = Squads.get(one.server);
        FlagStyle all = new FlagStyle(FlagStyle.Cut.TAIL, FlagStyle.Top.CROWN, true, true);
        SquadStars.earn(one, 5);
        helper.assertTrue(squads.of(one.getUUID()) == null, "stars for no squad");
        SquadPage.make(one, look("Stars", 8));
        SquadPage.style(one, all);
        helper.assertTrue(squads.of(one.getUUID()).style().equals(FlagStyle.PLAIN), "extras with no stars: " + squads.of(one.getUUID()).style());
        FriendsTests.team(helper, one, two);
        // A mission counts for one of them, and is done by the other.
        two.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HOLLOW, 900.0F));
        helper.assertTrue(Arrays.stream(Mission.values()).anyMatch(each -> Missions.give(two, SoulLogic.get(two), each)), "no mission for it");
        helper.assertTrue(Missions.finish(two, SoulLogic.get(two)) && squads.of(one.getUUID()).stars() == 1, "a mission gave " + squads.of(one.getUUID()).stars());
        Milestones.grant(two, Milestones.MENOS_GRANDE);
        SquadStars.earn(two, 1);
        SquadPage.style(two, all);
        helper.assertTrue(squads.of(one.getUUID()).stars() == 3 && squads.of(two.getUUID()) == null && squads.of(one.getUUID()).style().equals(FlagStyle.PLAIN), "two friends won " + squads.of(one.getUUID()));
        SquadPage.style(one, all);
        helper.assertTrue(squads.of(one.getUUID()).style().equals(new FlagStyle(FlagStyle.Cut.TAIL, FlagStyle.Top.BALL, false, false)), "three stars open " + squads.of(one.getUUID()).style());
        Badges.wear(two, Badges.CAPE);
        helper.assertTrue(!Badges.of(two).on(Badges.CAPE), "a cape for three stars");
        SquadStars.earn(two, SquadPrize.CAPE.stars() - 3);
        Badges.wear(two, Badges.CAPE);
        helper.assertTrue(Badges.of(two).on(Badges.CAPE) && !Milestones.has(two, Milestones.SQUAD_STARS), "no cape for " + squads.of(one.getUUID()).stars());
        SquadStars.earn(one, SquadPrize.CROWN.stars() - SquadPrize.CAPE.stars());
        helper.assertTrue(Milestones.has(one, Milestones.SQUAD_STARS) && Milestones.has(two, Milestones.SQUAD_STARS) && SquadPrize.next(squads.of(one.getUUID()).stars()) == null, "all the stars and no trophy for both");
        SquadPage.style(one, all);
        SquadPage.make(one, look("More Stars", 9));
        Squad now = squads.of(one.getUUID());
        helper.assertTrue(now.style().equals(all) && now.stars() == SquadPrize.CROWN.stars() && now.look().name().equals("More Stars"), "a new flag left " + now);
        Tag saved = Squad.CODEC.encodeStart(NbtOps.INSTANCE, now).getOrThrow();
        helper.assertTrue(Squad.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(now), "a save changed it");
        ((CompoundTag) saved).remove("stars");
        ((CompoundTag) saved).remove("style");
        helper.assertTrue(Squad.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(new Squad(now.owner(), now.by(), now.look())), "one from before there were stars is lost");
        KidoTests.withConfig(BleachConfig.SQUADS, false, () -> SquadStars.earn(one, 1));
        helper.assertTrue(squads.of(one.getUUID()).stars() == now.stars(), "stars while squads are off");
        squads.remove(one.getUUID());
        SquadPage.make(one, look("Fresh", 3));
        Badges.wear(two, Badges.ARM);
        helper.assertTrue(Badges.of(two).where() == Badges.ARM && two.getData(SoulAttachments.SQUAD_BADGES) == (Badges.ARM | Badges.CAPE), "the cape of another squad was forgotten");
        squads.remove(one.getUUID());
        helper.succeed();
    }

    /** Each thing can be put on and taken off again, needs just what its prize says, and no cut takes more than the end of the cloth. */
    @GameTest(template = "empty")
    public static void everyExtraGoesOnAndOff(GameTestHelper helper) {
        for (SquadPrize prize : SquadPrize.values()) {
            FlagStyle on = FlagStyle.PLAIN.with(prize);
            helper.assertTrue(prize == SquadPrize.CAPE || on.has(prize) && on.with(prize).equals(FlagStyle.PLAIN) && on.allowed(prize.stars()).equals(on) && on.allowed(prize.stars() - 1).equals(FlagStyle.PLAIN), "wrong: " + prize);
        }
        helper.assertTrue(SquadStars.ofBoss(Milestones.YAMMY) == SquadStars.BOSS && SquadStars.ofBoss(Milestones.INVASION) == SquadStars.BOSS && SquadStars.ofBoss(Milestones.SQUAD_STARS) == 0, "what a boss is worth");
        for (FlagStyle.Cut cut : FlagStyle.Cut.values()) {
            for (int y = 0; y < SquadFlag.HIGH; y++) {
                for (int x = 0; x < SquadFlag.WIDE - 10; x++) {
                    helper.assertTrue(cut.has(x, y), cut + " has no dot at " + x + ", " + y);
                }
            }
        }
        helper.succeed();
    }

    private static SquadMark mark(GameTestHelper helper, BlockPos at) {
        return ((SquadFlagBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at))).mark();
    }

    /** Squads are there after a save, names nobody may read are mended, and what can't be read is kept for a build that can. */
    @GameTest(template = "empty")
    public static void squadsAreKept(GameTestHelper helper) {
        UUID one = UUID.randomUUID(), two = UUID.randomUUID();
        Squads squads = new Squads();
        helper.assertTrue(squads.put(one, "Nova", look("Moon \u00a7cRabbits\u202e", 3)) && !squads.put(one, "Nova", look("Moon cRabbits", 3)) && squads.put(two, "Bolt", look("\u3164", 4)), "the same twice is no news");
        helper.assertTrue(squads.of(one).look().name().equals("Moon cRabbits") && squads.of(two).look().name().equals("Our Squad"), "called " + squads.of(one).look().name() + " and " + squads.of(two).look().name());
        CompoundTag saved = squads.save(new CompoundTag(), helper.getLevel().registryAccess());
        ListTag list = saved.getList("squads", Tag.TAG_COMPOUND);
        CompoundTag strange = new CompoundTag();
        strange.putString("from", "another build");
        list.add(strange);
        Squads read = Squads.factory().deserializer().apply(saved, helper.getLevel().registryAccess());
        helper.assertTrue(read.all().size() == 2 && read.of(one).equals(squads.of(one)) && read.of(two).equals(squads.of(two)), "a save lost a squad");
        helper.assertTrue(read.save(new CompoundTag(), helper.getLevel().registryAccess()).getList("squads", Tag.TAG_COMPOUND).contains(strange), "what could not be read was thrown away");
        read.called(one, "Nova2");
        helper.assertTrue(read.of(one).by().equals("Nova2") && read.of(one).look().equals(squads.of(one).look()), "its maker came back by another name and the squad is another");
        helper.succeed();
    }

    /** A cheer strikes a pose, needs a squad, and can't be had again at once. */
    @GameTest(template = "field")
    public static void aSquadCheers(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5);
        helper.assertTrue(SquadCheer.cheer(one) != null && Emotes.of(one) == null, "one cheered for no squad");
        SquadPage.make(one, look("Cheerers", 1));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(one.onGround(), "it never stood")).thenExecute(() -> {
            helper.assertTrue(SquadCheer.cheer(one) == null && Emotes.of(one) instanceof Emotes.Doing doing && doing.emote() == Emote.VICTORY, "no cheer");
            helper.assertTrue(SquadCheer.cheer(one) != null, "it cheers without end");
            Squads.get(one.server).remove(one.getUUID());
        }).thenSucceed();
    }

    /** Cheers anew at once, and tells whether the friend reads of it in a line, as a big name would lie over what it looks at. */
    private static boolean inALine(ServerPlayer one, ServerPlayer friend) {
        int before = TestPlayers.actionBar(friend).size();
        one.setData(SoulAttachments.SQUAD_CHEERED, -1000);
        Component why = SquadCheer.cheer(one);
        if (why != null) {
            throw new GameTestAssertException("no cheer: " + why.getString());
        }
        return TestPlayers.actionBar(friend).stream().skip(before).anyMatch(line -> line.getString().contains("Racers"));
    }

    /** A cheer covers no race, nor its last seconds; and nothing that is not put up there is lost, or opens a page. */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void aCheerHidesNoRace(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 2.5, 4.5), two = FriendsTests.soul(helper, 4.5, 4.5), late = FriendsTests.soul(helper, 6.5, 4.5);
        // As long as one has not come, the count is a long one.
        FriendsTests.team(helper, one, two, late);
        SquadPage.make(one, look("Racers", 1));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(one.onGround() && two.onGround(), "they never stood")).thenExecute(() -> {
            helper.assertTrue(!inALine(one, two), "the big name is not shown at home");
            helper.assertTrue(RacePage.start(one, RaceTrack.TOWERS, true) == null && RacePage.join(two, one) == null, "no race: " + Race.refusal(one));
            helper.assertTrue(!inALine(one, two), "the big name is not shown while they wait");
            ItemStack flag = new ItemStack(ModItems.SQUAD_FLAG.get(), 2);
            two.setItemInHand(InteractionHand.MAIN_HAND, flag);
            BlockPos under = two.blockPosition().below();
            InteractionResult put = two.gameMode.useItemOn(two, two.level(), flag, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(under).add(0.0, 0.5, 0.0), Direction.UP, under, false));
            // Anything else would have the client take one off the stack.
            helper.assertTrue(put == InteractionResult.PASS && flag.getCount() == 2 && !TestPlayers.actionBar(two).isEmpty(), "the flag is put up on a stage: " + put + ", " + flag);
            helper.assertTrue(Race.go(one), "it does not begin");
        }).thenExecuteAfter(2, () -> helper.assertTrue(!Race.of(one).running() && inALine(one, two), "the big name covers the count"))
        .thenWaitUntil(() -> helper.assertTrue(Race.of(one).running(), "it does not begin")).thenExecute(() -> {
            helper.assertTrue(inALine(one, two), "the big name covers the race");
            helper.assertTrue(XcutionGame.leave(one) && XcutionGame.leave(two), "they do not go home");
            Squads.get(one.server).remove(one.getUUID());
        }).thenSucceed();
    }
}
