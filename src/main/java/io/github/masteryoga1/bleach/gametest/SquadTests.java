package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.SquadPagePayload;
import io.github.masteryoga1.bleach.squad.FlagCanvas;
import io.github.masteryoga1.bleach.squad.FlagPattern;
import io.github.masteryoga1.bleach.squad.FlagStamp;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadCheer;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.squad.Squads;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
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
}
