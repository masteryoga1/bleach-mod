package io.github.masteryoga1.bleach.gametest;

import com.mojang.authlib.GameProfile;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.ClothesLook;
import io.github.masteryoga1.bleach.closet.Extra;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AcademyInstructor;
import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for service in the Gotei 13: a member's record, moving, who may hold one and until when, the register of posts, and
 * the operator's command. A register is each test's own, but for the command's, which is the server's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GoteiTests {
    /** A record with every field set, and set to what no other field has. */
    private static final ShinigamiProgress.Gotei FULL = new ShinigamiProgress.Gotei(6, 9, 1,
            new Order("quarry", 5, 2, 7), 41L, 3, 37L, 40L, "hunt", false);
    /** The Bankai that put no coat on their owner, whom a post's token stays on. */
    private static final Set<BankaiLook> COATLESS =
            Set.of(BankaiLook.NONE, BankaiLook.SENBONZAKURA_KAGEYOSHI, BankaiLook.DAIGUREN_HYORINMARU, BankaiLook.TEKKEN_TACHIKAZE);
    /** When the first look at a mock is taken. */
    private static final long NOW = 1_000_000_000L;

    private GoteiTests() {
    }

    // ---- The record ----

    /**
     * Every field of a member's record outlives a save, a copy to its owner's client and a change to anything beside it. An
     * older save has no division, and a bad value is none on its own and takes only what hangs on it.
     */
    @GameTest(template = "empty")
    public static void aSeatOutlivesTheSave(GameTestHelper helper) {
        CompoundTag saved = (CompoundTag) SoulData.CODEC.encodeStart(NbtOps.INSTANCE, member(FULL)).getOrThrow();
        SoulData loaded = SoulData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(Gotei.record(loaded).equals(FULL) && Gotei.record(loaded.forClient()).equals(FULL),
                "the record came back as " + Gotei.record(loaded));
        ShinigamiProgress.Visored hollow = ShinigamiProgress.Visored.NONE.withLosses(8);
        ShinigamiProgress.Kido kido = ShinigamiProgress.Kido.NONE.withLessonDay(9L);
        ShinigamiProgress.Gates gates = ShinigamiProgress.Gates.NONE.withUntil(2, 10L);
        ShinigamiProgress each = ShinigamiProgress.NONE.withGotei(FULL).withEnrolled(true).withAsauchiIssuedAt(1L)
                .withPowerLentUntil(2L).withLentReiryoku(3.0F).withGavePowerAt(4L).withWoundedMetAt(5L).withKonsoDay(6L)
                .withKonsoRewards(7).withVisored(hollow).withKido(kido).withGates(gates);
        helper.assertTrue(each.equals(new ShinigamiProgress(true, 1L, 2L, 3.0F, 4L, 5L, 6L, 7, hollow, kido, gates, FULL, 0)),
                "changes beside the record left " + each);
        Order none = Order.NONE;
        helper.assertTrue(FULL.at(Division.TENTH, 5).equals(with(10, 5, 0, none)),
                "a new seat left " + FULL.at(Division.TENTH, 5));

        CompoundTag old = saved.copy();
        old.getCompound("shinigami").remove("gotei");
        helper.assertTrue(Gotei.record(SoulData.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow())
                .equals(ShinigamiProgress.Gotei.NONE), "an older save has a division");
        for (Tag bad : List.of(IntTag.valueOf(-1), IntTag.valueOf(0), IntTag.valueOf(14), StringTag.valueOf("sixth"))) {
            assertReads(helper, saved, "division", bad, with(0, 0, 0, none));
        }
        for (int seat : new int[] {-1, 21, 1, 2}) {
            assertReads(helper, saved, "seat", IntTag.valueOf(seat), with(6, Gotei.isPost(seat) ? seat : 0, 1, FULL.order()));
        }
        assertReads(helper, saved, "served", IntTag.valueOf(-1), with(6, 9, 0, FULL.order()));
        assertReads(helper, saved, "order", StringTag.valueOf("quarry"), with(6, 9, 1, none));
        assertReads(helper, saved, "order", order(" ", 5, 2), with(6, 9, 1, none));
        assertReads(helper, saved, "order", order("quarry", 0, 2), with(6, 9, 1, none));
        assertReads(helper, saved, "order", order("quarry", 5, 6), with(6, 9, 1, new Order("quarry", 5, 5, 0)));
        helper.succeed();
    }

    /** {@link #FULL} in another place, with this service and order. */
    private static ShinigamiProgress.Gotei with(int division, int seat, int served, Order order) {
        return new ShinigamiProgress.Gotei(division, seat, served, order, 41L, 3, 37L, 40L, "hunt", false);
    }

    /** An order as a save has it. */
    private static CompoundTag order(String kind, int need, int done) {
        CompoundTag order = new CompoundTag();
        order.putString("kind", kind);
        order.putInt("need", need);
        order.putInt("done", done);
        return order;
    }

    /** Asserts that this save, with this instead under one key of the member's record, still loads, and reads so. */
    private static void assertReads(GameTestHelper helper, CompoundTag saved, String key, Tag bad,
                                    ShinigamiProgress.Gotei expected) {
        CompoundTag changed = saved.copy();
        changed.getCompound("shinigami").getCompound("gotei").put(key, bad);
        ShinigamiProgress.Gotei read = Gotei.record(SoulData.CODEC.parse(NbtOps.INSTANCE, changed).getOrThrow());
        helper.assertTrue(read.equals(expected), key + " " + bad + " read as " + read + ", not " + expected);
    }

    /** A Shinigami with this record. */
    static SoulData member(ShinigamiProgress.Gotei record) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        Gotei.setRecord(soul, record);
        return soul;
    }

    /** Every division answers to its number and its id and lives in its own barracks, and every place in one has words. */
    @GameTest(template = "empty")
    public static void everySeatHasItsWords(GameTestHelper helper) {
        Set<String> places = new HashSet<>();
        for (Division division : Division.values()) {
            String id = division.getSerializedName();
            helper.assertTrue(Division.of(division.number()) == division && Division.named(id) == division
                            && Division.named(Integer.toString(division.number())) == division
                            && division.site().template().getPath().equals("barracks/" + id),
                    id + " is not found by its number or its id, or lives at " + division.site());
            IntStream.rangeClosed(0, 20).forEach(seat -> {
                String words = Gotei.label(division, seat).getString();
                helper.assertTrue(!words.contains("bleach") && places.add(words), id + " " + seat + " is called " + words);
            });
        }
        helper.assertTrue(Division.of(0) == null && Division.of(14) == null && Division.named("zero") == null
                && places.containsAll(Set.of("Sixth Division, Ninth Seat", "Lieutenant of the Sixth Division",
                "Captain of the Sixth Division")), "a fourteenth division, or no such seat in " + places);
        helper.succeed();
    }

    // ---- The operator's command ----

    /**
     * {@code /bleach gotei seat} gives a Shinigami, one whose power is lent away too, a place by its division's id or number
     * and says how many it seated. It refuses every other soul, saying why, and a seat or a division there is not.
     * {@code leave} takes out whoever is in a division, a Hollow too, and fails when nobody is.
     */
    @GameTest(template = "empty")
    public static void theCommandSeatsAndTakesOut(GameTestHelper helper) {
        List<SoulData> souls = List.of(ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F),
                ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F), ShinigamiTests.soul(SoulState.HOLLOW, 200.0F),
                ShinigamiTests.student(60.0F), ShinigamiTests.substitute(60.0F), ShinigamiTests.soul(SoulState.PLUS, 60.0F));
        ShinigamiLogic.lend(souls.get(1), HollowPlayerTests.now(helper));
        souls.forEach(soul -> join(helper, soul, "bleach_gotei_command"));
        String all = " @a[tag=bleach_gotei_command]";
        String[] said = {"gotei.seat.success", "gotei.hollow", "gotei.student", "gotei.substitute", "gotei.not_shinigami"};
        assertSays(helper, "seat" + all + " sixth 9", said);
        assertPlaces(helper, souls, 609, 609, 0, 0, 0, 0);
        assertSays(helper, "seat" + all + " sixth 2", "gotei.one_player");
        assertSays(helper, "seat" + all + " sixth 1", "gotei.one_player");
        assertSays(helper, "seat" + all + " 14 9", "unknown_division");
        assertPlaces(helper, souls, 609, 609, 0, 0, 0, 0);
        String told = assertSays(helper, "seat" + all + " 13 0", said).stream().map(Component::getString)
                .collect(Collectors.joining("\n"));
        helper.assertTrue(told.contains("Thirteenth Division, unseated member for 2 "), "the command said " + told);
        assertPlaces(helper, souls, 1300, 1300, 0, 0, 0, 0);
        Gotei.setRecord(souls.get(2), FULL);
        assertSays(helper, "leave" + all, "gotei.leave.success");
        assertPlaces(helper, souls, 0, 0, 0, 0, 0, 0);
        assertSays(helper, "leave" + all, "gotei.no_member");
        helper.succeed();
    }

    /**
     * {@code /bleach gotei seat} gives a post to one soul, on the server's own register, and names whoever held it, who is a
     * Third Seat at the next look. The First's captaincy is refused to all, and {@code leave} empties the post. A mock and
     * another mod's fake player never reach that register, whatever their records say.
     */
    @GameTest(template = "empty")
    public static void theCommandGivesAPost(GameTestHelper helper) {
        List<SoulData> souls = List.of(member(ShinigamiProgress.Gotei.NONE), member(ShinigamiProgress.Gotei.NONE));
        ServerPlayer first = join(helper, souls.get(0), "bleach_gotei_first");
        ServerPlayer next = join(helper, souls.get(1), "bleach_gotei_next");
        String seatFirst = "seat @a[tag=bleach_gotei_first] ", seatNext = "seat @a[tag=bleach_gotei_next] ";
        DivisionPosts posts = DivisionPosts.get(helper.getLevel().getServer());
        try {
            assertSays(helper, seatFirst + "sixth 2", "gotei.seat.success");
            // Given it again, nobody is put out of it.
            assertSays(helper, seatFirst + "sixth 2", "gotei.seat.success");
            helper.assertTrue(posts.postOf(first.getUUID()).equals(new DivisionPosts.Post(Division.SIXTH, 2))
                    && Gotei.screenLine(souls.get(0)).getString().equals("Lieutenant of the Sixth Division"),
                    "the register has " + posts.postOf(first.getUUID()) + ", the screen " + Gotei.screenLine(souls.get(0)));
            assertSays(helper, seatNext + "sixth 2", "gotei.seat.success", "gotei.seat.before");
            Gotei.keep(first, souls.get(0));
            assertPlaces(helper, souls, 603, 602);
            helper.assertTrue(DutyTests.said(first, "message.bleach.gotei.post.lost").size() == 1
                    && posts.postOf(first.getUUID()) == null, "the one put out of the post was not told, or holds it still");
            assertSays(helper, seatNext + "first 1", "gotei.closed");
            assertPlaces(helper, souls, 603, 602);
            assertSays(helper, "leave @a[tag=bleach_gotei_next]", "gotei.leave.success");
            helper.assertTrue(posts.postOf(next.getUUID()) == null, "one who left its division holds its post still");
            ServerPlayer machine = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "machine"));
            for (Player each : List.of(machine, helper.makeMockPlayer(GameType.SURVIVAL))) {
                Gotei.keep(each, member(FULL.at(Division.SIXTH, 2)));
                helper.assertTrue(posts.postOf(each.getUUID()) == null, each + " has a post on the server's register");
            }
        } finally {
            posts.release(first.getUUID());
            posts.release(next.getUUID());
        }
        helper.succeed();
    }

    /**
     * {@code /bleach gotei list} names the holder of each post and says which lie open; of one division it lists both posts.
     * One long unserved is not said to be open where canon keeps it from every player. {@code vacate} empties the post of a
     * soul that is here or away. Both refuse a division there is not and rest with the ranks off, and {@code seat} refuses a
     * post that canon's holder keeps. A real player's service reaches the server's own register.
     */
    @GameTest(template = "empty")
    public static void theCommandListsAndVacates(GameTestHelper helper) {
        SoulData soul = member(ShinigamiProgress.Gotei.NONE);
        ServerPlayer player = join(helper, soul, "bleach_gotei_holder");
        DivisionPosts posts = DivisionPosts.get(helper.getLevel().getServer());
        DivisionPosts.Post post = new DivisionPosts.Post(Division.SIXTH, 2);
        long now = BossLedger.now(helper.getLevel().getServer()), old = now - 168L * ArrancarRoster.TICKS_PER_HOUR - 1L;
        UUID absent = UUID.randomUUID();
        String seat = "seat @a[tag=bleach_gotei_holder] sixth ", lieutenant = "Lieutenant of the Sixth Division: test-player";
        try {
            assertSays(helper, "list", "gotei.list.empty");
            assertSays(helper, seat + "2", "gotei.seat.success");
            posts.take(new DivisionPosts.Post(Division.NINTH, 1), absent, "someone", old);
            assertLists(helper, "list", lieutenant,
                    "Captain of the Ninth Division: someone (unserved for over 168 hours, so open to another)");
            assertLists(helper, "list 6", "Captain of the Sixth Division: nobody", lieutenant);
            posts.take(post, player.getUUID(), "test-player", old);
            KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> {
                assertSays(helper, seat + "1", "gotei.closed");
                assertLists(helper, "list sixth", "Captain of the Sixth Division: its own holder, and no player", lieutenant);
            });
            posts.take(post, player.getUUID(), "test-player", now - 5L);
            Gotei.served(player);
            helper.assertTrue(posts.holder(post).servedAt() == now, "a player's service was noted as " + posts.holder(post));

            for (String command : List.of("list", "list sixth", "vacate sixth lieutenant")) {
                KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> assertSays(helper, command, "gotei.off"));
            }
            assertSays(helper, "list 14", "unknown_division");
            assertSays(helper, "vacate 14 captain", "unknown_division");
            assertSays(helper, "vacate ninth captain", "gotei.vacate.success");
            assertSays(helper, "vacate ninth captain", "gotei.vacate.empty");
            assertSays(helper, "vacate sixth lieutenant", "gotei.vacate.success");
            Gotei.keep(player, soul);
            assertPlaces(helper, List.of(soul), 603);
            assertSays(helper, "list", "gotei.list.empty");
        } finally {
            posts.release(player.getUUID());
            posts.release(absent);
        }
        helper.succeed();
    }

    /** Asserts that {@code /bleach gotei} said these lines and no other, in this order. */
    private static void assertLists(GameTestHelper helper, String command, String... lines) {
        List<String> said = GateTests.run(helper.getLevel(), "bleach gotei " + command).stream().map(Component::getString)
                .toList();
        helper.assertTrue(said.equals(List.of(lines)), command + " said " + said);
    }

    /** A joined player with this soul and this tag. */
    static ServerPlayer join(GameTestHelper helper, SoulData soul, String tag) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 1.5));
        player.setData(SoulAttachments.SOUL, soul);
        player.addTag(tag);
        return player;
    }

    /** Asserts that {@code /bleach gotei} said one line for each of these keys, all with words, and no other; gives them. */
    static List<Component> assertSays(GameTestHelper helper, String command, String... keys) {
        List<Component> said = GateTests.run(helper.getLevel(), "bleach gotei " + command);
        helper.assertTrue(said.size() == keys.length && Stream.of(keys).map(key -> "commands.bleach." + key).allMatch(key ->
                        Language.getInstance().has(key) && said.stream().anyMatch(line -> GateTests.says(line, key, -1))),
                command + " said " + said.stream().map(Component::getString).toList());
        return said;
    }

    /** Asserts each soul's place, as its division's number times 100 and its seat. */
    private static void assertPlaces(GameTestHelper helper, List<SoulData> souls, Integer... places) {
        List<Integer> held = souls.stream().map(Gotei::record).map(each -> each.division() * 100 + each.seat()).toList();
        helper.assertTrue(held.equals(List.of(places)), "the souls hold " + held + ", not " + List.of(places));
    }

    // ---- The posts ----

    /** A mock Shinigami, which only a test's own register ever has, and what it was told. */
    private record Mock(Player player, UUID id, SoulData soul, List<Component> told) {
    }

    /** A mock Shinigami with this place in its record. */
    private static Mock mock(GameTestHelper helper, Division division, int seat) {
        List<Component> told = new ArrayList<>();
        Player player = NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 200.0F,
                helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)), told);
        Gotei.setRecord(SoulLogic.get(player), FULL.at(division, seat));
        return new Mock(player, player.getUUID(), SoulLogic.get(player), told);
    }

    /** Three looks at each of these, in this order, by this register. */
    private static void look(DivisionPosts posts, Mock... mocks) {
        for (int i = 0; i < 3; i++) {
            for (Mock mock : mocks) {
                Gotei.keep(mock.player(), mock.soul(), posts, NOW + 20L * i);
            }
        }
    }

    /**
     * Asserts this soul's place, as its division's number times 100 and its seat, that the register has it as that post, or
     * in none, and every line it was ever told, each once and in this order.
     */
    private static void assertHolds(GameTestHelper helper, DivisionPosts posts, Mock mock, int place, String... told) {
        assertPlaces(helper, List.of(mock.soul()), place);
        DivisionPosts.Post post = Gotei.isPost(place % 100)
                ? new DivisionPosts.Post(Division.of(place / 100), place % 100) : null;
        helper.assertTrue(Objects.equals(posts.postOf(mock.id()), post)
                        && (post == null || posts.holder(post).id().equals(mock.id())),
                "the register has " + posts.postOf(mock.id()) + " as the post of one in " + place);
        List<String> lines = mock.told().stream().map(Component::getString).toList();
        helper.assertTrue(lines.size() == told.length && IntStream.range(0, told.length).allMatch(i ->
                        !lines.get(i).contains("bleach")
                                && GateTests.says(mock.told().get(i), "message.bleach.gotei." + told[i], -1)),
                "one in " + place + " was told " + lines + ", not " + List.of(told));
    }

    /** The register's posts as it saves them. */
    private static ListTag rows(GameTestHelper helper, DivisionPosts posts) {
        return posts.save(new CompoundTag(), helper.getLevel().registryAccess()).getList("posts", Tag.TAG_COMPOUND);
    }

    /** A register read from a save of these posts. */
    private static DivisionPosts read(GameTestHelper helper, ListTag rows) {
        CompoundTag saved = new CompoundTag();
        saved.put("posts", rows);
        return DivisionPosts.load(saved, helper.getLevel().registryAccess());
    }

    /**
     * A division has one lieutenant and one captain. Of two souls whose records claim one post the first looked at holds it,
     * and the other is a Third Seat of that division, told so once. Looks that change nothing leave nothing to save.
     */
    @GameTest(template = "empty")
    public static void aPostHasOneHolder(GameTestHelper helper) {
        DivisionPosts posts = new DivisionPosts();
        Mock first = mock(helper, Division.SIXTH, 2), second = mock(helper, Division.SIXTH, 2);
        Mock captain = mock(helper, Division.SIXTH, 1), ninth = mock(helper, Division.NINTH, 2);
        Mock seated = mock(helper, Division.SIXTH, 9);
        Mock[] all = {first, second, captain, ninth, seated};
        look(posts, all);
        helper.assertTrue(posts.isDirty(), "three posts taken left nothing to be saved");
        posts.setDirty(false);
        look(posts, all);
        helper.assertFalse(posts.isDirty(), "looks that changed nothing left the register to be saved");
        assertHolds(helper, posts, first, 602);
        assertHolds(helper, posts, second, 603, "post.lost");
        assertHolds(helper, posts, captain, 601);
        assertHolds(helper, posts, ninth, 902);
        assertHolds(helper, posts, seated, 609);
        helper.assertTrue(second.told().get(0).getString().contains(" Lieutenant of the Sixth Division"),
                "the second was told " + second.told());
        helper.succeed();
    }

    /**
     * The register comes back from its save as it was. A row that cannot be read, or is there twice, is an empty post, and
     * its holder's record fills it again. A row that stands puts its holder's record right, whatever that says, and tells it
     * once. The First's captaincy is nobody's, by the record or by a row.
     */
    @GameTest(template = "empty")
    public static void thePostsHeal(GameTestHelper helper) {
        DivisionPosts posts = new DivisionPosts();
        Mock captain = mock(helper, Division.SIXTH, 1), lieutenant = mock(helper, Division.SIXTH, 2);
        Mock ninth = mock(helper, Division.NINTH, 2), tenth = mock(helper, Division.TENTH, 1);
        look(posts, captain, lieutenant, ninth, tenth);
        ListTag rows = rows(helper, posts);
        DivisionPosts loaded = read(helper, rows.copy());
        for (Mock each : List.of(captain, lieutenant, ninth, tenth)) {
            DivisionPosts.Holder holder = loaded.holder(posts.postOf(each.id()));
            helper.assertTrue(new DivisionPosts.Holder(each.id(), "test-mock-player", NOW).equals(holder),
                    "a post came back from its save as " + holder);
        }

        Mock commander = mock(helper, Division.FIRST, 1);
        rows.addAll(List.of(row(ninth.id(), 8, 1), row(UUID.randomUUID(), 9, 2), row(UUID.randomUUID(), 9, 3),
                row(commander.id(), 1, 1)));
        rows.getCompound(0).putString("id", "x");
        rows.getCompound(1).putInt("division", 14);
        DivisionPosts damaged = read(helper, rows);
        helper.assertTrue(rows(helper, damaged).size() == 3 && !damaged.isDirty(),
                "the damaged file read as " + rows(helper, damaged));
        Gotei.setRecord(ninth.soul(), ShinigamiProgress.Gotei.NONE);
        Gotei.setRecord(tenth.soul(), FULL);
        look(damaged, captain, lieutenant, ninth, tenth, commander);
        assertHolds(helper, damaged, captain, 601);
        assertHolds(helper, damaged, lieutenant, 602);
        assertHolds(helper, damaged, ninth, 902, "post.restored");
        assertHolds(helper, damaged, tenth, 1001, "post.restored");
        assertHolds(helper, damaged, commander, 103, "post.lost");
        helper.succeed();
    }

    /** One post as the register saves it. */
    private static CompoundTag row(UUID id, int division, int seat) {
        CompoundTag row = new CompoundTag();
        row.putUUID("id", id);
        row.putInt("division", division);
        row.putInt("seat", seat);
        return row;
    }

    /**
     * A post is given up with the place: by one who takes another post, a seat below, or leaves the division, and by one who
     * is no Shinigami any more, who loses its record too, is told once and has neither back once a blade has freed it.
     */
    @GameTest(template = "empty")
    public static void aPostGoesWithItsHolder(GameTestHelper helper) {
        DivisionPosts posts = new DivisionPosts();
        Mock soul = mock(helper, Division.SIXTH, 9);
        int[][] places = {{6, 1}, {10, 2}, {10, 9}, {10, 1}, {6, 0}, {6, 2}};
        for (int[] place : places) {
            Gotei.place(soul.player(), soul.soul(), posts, Division.of(place[0]), place[1], NOW);
            look(posts, soul);
            assertHolds(helper, posts, soul, place[0] * 100 + place[1]);
            helper.assertTrue(rows(helper, posts).size() == (Gotei.isPost(place[1]) ? 1 : 0),
                    "a post was left behind on the way to " + place[0] + " " + place[1]);
        }
        Gotei.leave(soul.player(), soul.soul(), posts);
        look(posts, soul);
        assertHolds(helper, posts, soul, 0);
        Gotei.place(soul.player(), soul.soul(), posts, Division.SIXTH, 2, NOW);
        SoulLogic.changeState(soul.soul(), SoulState.HOLLOW);
        look(posts, soul);
        assertHolds(helper, posts, soul, 0, "ended");
        HollowBody.purify(soul.soul());
        SoulLogic.changeState(soul.soul(), SoulState.SHINIGAMI);
        look(posts, soul);
        assertHolds(helper, posts, soul, 0, "ended");
        helper.succeed();
    }

    /**
     * One put out of a post while it is away, by another who takes it or by an operator, is a Third Seat on its return and
     * told so once, though the post is empty by then and the server was stopped in between.
     */
    @GameTest(template = "empty")
    public static void oneStruckStaysOutOfItsPost(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        DivisionPosts posts = new DivisionPosts();
        Mock replaced = mock(helper, Division.SIXTH, 1), vacated = mock(helper, Division.NINTH, 2);
        Mock next = mock(helper, Division.SIXTH, 9);
        look(posts, replaced, vacated);
        Gotei.place(next.player(), next.soul(), posts, Division.SIXTH, 1, NOW);
        Gotei.leave(next.player(), next.soul(), posts);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.NINTH, 2);
        helper.assertTrue(posts.vacate(post).id().equals(vacated.id()) && posts.vacate(post) == null,
                "a post was not vacated, or was twice");
        CompoundTag saved = posts.save(new CompoundTag(), registries);
        saved.getList("struck", Tag.TAG_INT_ARRAY).add(new IntArrayTag(new int[3]));
        DivisionPosts later = DivisionPosts.load(saved, registries);
        look(later, replaced, vacated);
        assertHolds(helper, later, replaced, 603, "post.lost");
        assertHolds(helper, later, vacated, 903, "post.lost");
        helper.succeed();
    }

    /**
     * A post is open while nobody holds it, or once its holder has not served for more than {@code post_hours}, whatever
     * times a damaged file or another world's clock gave. It stays its holder's all the same. Coming back does not count as
     * service, though the holder's name is noted, and serving does.
     */
    @GameTest(template = "empty")
    public static void aPostIsKeptByServing(GameTestHelper helper) {
        DivisionPosts posts = new DivisionPosts();
        Mock soul = mock(helper, Division.SIXTH, 2);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.SIXTH, 2);
        helper.assertTrue(posts.open(post, NOW), "a post nobody holds is not open");
        long hour = ArrancarRoster.TICKS_PER_HOUR, week = 168L * hour, end = Long.MAX_VALUE - 1L;
        // The hours a post is kept, when its holder last served, the time now, and 1 if it is open then.
        long[][] table = {{168, NOW, NOW + week, 0}, {168, NOW, NOW + week + 1L, 1}, {1, NOW, NOW + hour, 0},
                {1, NOW, NOW + hour + 1L, 1}, {0, NOW, end, 0}, {168, end - 1L, end, 0}, {168, Long.MIN_VALUE, NOW, 1},
                {168, NOW + week, NOW, 0}, {168, NOW + week + 1L, NOW, 1}, {168, Long.MAX_VALUE, NOW, 1}};
        for (long[] row : table) {
            KidoTests.withConfig(BleachConfig.POST_HOURS, (int) row[0], () -> {
                posts.take(post, soul.id(), "an old name", row[1]);
                helper.assertTrue(posts.open(post, row[2]) == (row[3] == 1L) && posts.postOf(soul.id()) != null,
                        "wrongly open, shut or emptied: " + Arrays.toString(row));
            });
        }
        posts.take(post, soul.id(), "an old name", NOW);
        long later = NOW + week + hour;
        Gotei.keep(soul.player(), soul.soul(), posts, later);
        helper.assertTrue(posts.holder(post).equals(new DivisionPosts.Holder(soul.id(), "test-mock-player", NOW))
                && posts.open(post, later), "its holder came back, and the register has " + posts.holder(post));
        posts.served(soul.id(), later);
        assertHolds(helper, posts, soul, 602);
        helper.assertFalse(posts.open(post, later), "a post is open though its holder has just served");
        posts.setDirty(false);
        posts.served(UUID.randomUUID(), later);
        helper.assertFalse(posts.isDirty(), "the service of one without a post left the register to be saved");
        helper.succeed();
    }

    /**
     * A player may hold every post but the First's captaincy. Under {@code canon_posts} only the four that canon leaves empty
     * are left to players, and one who holds another is a Third Seat at the next look, told so once. One that only its record
     * gives a closed post is never entered in the register.
     */
    @GameTest(template = "empty")
    public static void canonsHoldersMayKeepTheirPosts(GameTestHelper helper) {
        DivisionPosts posts = new DivisionPosts();
        Mock sixth = mock(helper, Division.SIXTH, 1), ninth = mock(helper, Division.NINTH, 1);
        look(posts, sixth, ninth);
        helper.assertTrue(free().size() == 25 && !free().contains(101), "a player may hold " + free());
        KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> {
            helper.assertTrue(free().equals(List.of(301, 501, 901, 1302)), "canon leaves players " + free());
            look(posts, sixth, ninth);
        });
        assertHolds(helper, posts, sixth, 603, "post.lost");
        assertHolds(helper, posts, ninth, 901);
        Mock first = mock(helper, Division.FIRST, 1);
        Gotei.keep(first.player(), first.soul(), posts, NOW);
        assertHolds(helper, posts, first, 103, "post.lost");
        helper.succeed();
    }

    /** The posts a player may hold now, each as its division's number times 100 and its seat. */
    private static List<Integer> free() {
        return Stream.of(Division.values()).flatMap(division -> Stream.of(1, 2)
                .filter(seat -> !Gotei.closed(new DivisionPosts.Post(division, seat)))
                .map(seat -> division.number() * 100 + seat)).toList();
    }

    // ---- Joining, moving and leaving ----

    /**
     * A member moves with its seat; a post stays behind, empty, and its holder comes as a Third Seat. An order still out ends
     * there, and {@code move_days} are counted from that day, though not past a clock set back. One that never moved may at
     * any time. Whoever leaves keeps the days its record counts by, that one too, and nothing else. Each is told once.
     */
    @GameTest(template = "empty")
    public static void aMoveKeepsTheSeatButNotThePost(GameTestHelper helper) {
        DivisionPosts posts = new DivisionPosts();
        Mock seated = mock(helper, Division.SIXTH, 9), holder = mock(helper, Division.SIXTH, 2);
        SoulData graduate = member(ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 0));
        Gotei.setRecord(seated.soul(), FULL);
        look(posts, seated, holder);
        for (Mock each : List.of(seated, holder)) {
            Gotei.move(each.player(), each.soul(), posts, Division.TENTH, 50L, NOW);
        }
        look(posts, seated, holder);
        assertHolds(helper, posts, seated, 1009, "moved");
        assertHolds(helper, posts, holder, 1003, "moved");
        helper.assertTrue(rows(helper, posts).isEmpty() && Gotei.record(seated.soul()).equals(new ShinigamiProgress.Gotei(
                10, 9, 0, Order.NONE, 41L, 3, 50L, 40L, "hunt", false)), "a move left " + Gotei.record(seated.soul()));
        // move_days, the day it is, and the days left to wait.
        for (int[] row : new int[][] {{10, 50, 10}, {10, 59, 1}, {10, 60, 0}, {10, 49, 0}, {0, 50, 0}}) {
            KidoTests.withConfig(BleachConfig.MOVE_DAYS, row[0], () -> helper.assertTrue(
                    Gotei.moveWait(seated.soul(), row[1]) == row[2] && Gotei.moveWait(graduate, row[1]) == 0L,
                    "of " + Arrays.toString(row) + " it waits " + Gotei.moveWait(seated.soul(), row[1])));
        }
        Gotei.place(holder.player(), holder.soul(), posts, Division.TENTH, 2, NOW);
        for (Mock each : List.of(seated, holder)) {
            Gotei.resign(each.player(), each.soul(), posts);
            look(posts, each);
            assertHolds(helper, posts, each, 0, "moved", "left");
        }
        helper.assertTrue(Gotei.record(seated.soul()).equals(new ShinigamiProgress.Gotei(
                0, 0, 0, Order.NONE, 41L, 3, 50L, 40L, "", true)), "leaving left " + Gotei.record(seated.soul()));
        Gotei.join(seated.player(), seated.soul(), posts, Division.SIXTH, NOW);
        helper.assertTrue(Gotei.moveWait(seated.soul(), 52L) == 8L, "leaving and joining again took the wait away");
        helper.succeed();
    }

    /**
     * A Shinigami of no division, one whose power is lent away too, has a row on its soul screen that sends it to the halls,
     * and the Academy's instructor tells it where they stand. A member has its place on that row and the instructor's plain
     * word, and no other soul has either, nor anyone with the ranks off.
     */
    @GameTest(template = "empty")
    public static void aGraduateIsToldWhereTheHallsStand(GameTestHelper helper) {
        AcademyInstructor instructor = ModEntities.ACADEMY_INSTRUCTOR.get().create(helper.getLevel());
        long now = HollowPlayerTests.now(helper);
        SoulData lender = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        ShinigamiLogic.lend(lender, now);
        Map<SoulData, Boolean> souls = new LinkedHashMap<>(Map.of(lender, true, member(FULL), false,
                ShinigamiTests.student(60.0F), false, ShinigamiTests.substitute(60.0F), false));
        for (SoulState state : SoulState.values()) {
            souls.put(ShinigamiTests.soul(state, 200.0F), state == SoulState.SHINIGAMI);
        }
        for (boolean on : new boolean[] {true, false}) {
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, on, () -> souls.forEach((soul, graduate) -> {
                Component row = Gotei.screenLine(soul);
                String key = instructor.speechKey(instructor.viewFor(soul, now), soul);
                boolean told = row != null && GateTests.says(row, "screen.bleach.soul.gotei.none", -1);
                helper.assertTrue(told == (on && graduate) && key.endsWith(".graduate") == told
                        && Language.getInstance().has(key) && (row == null || !row.getString().contains("bleach")),
                        "a " + soul.state() + " in " + Gotei.record(soul).division() + " reads " + row + " and hears " + key);
            }));
        }
        helper.succeed();
    }

    // ---- Who may serve, and until when ----

    /**
     * Only a Shinigami serves, a Visored among them, and only while its power is its own: one that lent it away serves again
     * once it is back, and one whose Hollow holds its body once it lets go. Every other soul is told what it is. A
     * lieutenant's post shows on whoever may serve now, and on nobody else, its record there all the while.
     */
    @GameTest(template = "empty")
    public static void onlyAShinigamiServes(GameTestHelper helper) {
        long now = HollowPlayerTests.now(helper);
        for (SoulState state : SoulState.values()) {
            assertServes(helper, ShinigamiTests.soul(state, 200.0F), now, state == SoulState.SHINIGAMI, switch (state) {
                case SHINIGAMI -> null;
                case HOLLOW, ARRANCAR -> "hollow";
                default -> "not_shinigami";
            });
        }
        assertServes(helper, ShinigamiTests.student(60.0F), now, false, "student");
        assertServes(helper, ShinigamiTests.substitute(60.0F), now, false, "substitute");
        SoulData lender = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        ShinigamiLogic.lend(lender, now);
        assertServes(helper, lender, now, false, null);
        assertServes(helper, lender, lender.shinigami().powerLentUntil(), true, null);
        Player host = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        SoulData held = SoulLogic.get(host);
        VisoredLogic.setRecord(held, VisoredLogic.record(held).withRootedAt(now - 1L));
        helper.assertTrue(VisoredEvents.startTakeover(host, held, false, now), "the Hollow did not seize its host");
        assertServes(helper, held, now, false, null);
        VisoredEvents.endTakeover(host, held, VisoredEvents.TakeoverEnd.REMOVED, now);
        VisoredLogic.setRecord(held, VisoredLogic.record(held).withSubduedAt(now));
        helper.assertTrue(VisoredLogic.isVisored(held), "the host is no Visored");
        assertServes(helper, held, now, true, null);
        helper.succeed();
    }

    private static void assertServes(GameTestHelper helper, SoulData soul, long now, boolean may, @Nullable String outsider) {
        helper.assertTrue(Gotei.mayServe(soul, now) == may && Objects.equals(Gotei.outsider(soul), outsider), "a "
                + soul.state() + " that should " + (may ? "" : "not ") + "serve is kept out as " + Gotei.outsider(soul));
        Gotei.setRecord(soul, FULL.at(Division.SIXTH, 2));
        helper.assertTrue(GoteiLook.of(soul, now) == (may ? 62 : 0), "a " + soul.state() + " that may " + (may ? "" : "not ")
                + "serve shows its post as " + GoteiLook.of(soul, now));
    }

    /**
     * A member stays one while it is a Shinigami, through a death too. Once it is a Hollow the next look at it takes the
     * whole record and says so, and the looks after that say nothing more. A blade that frees it gives none of it back.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theMaskEndsService(GameTestHelper helper) {
        SoulData soul = member(FULL);
        ServerPlayer member = join(helper, soul, "bleach_gotei_mask");
        helper.assertTrue(Gotei.record(SoulLogic.afterDeath(soul)).equals(FULL), "a death took the member's record");
        // Three looks each time: one is taken every 20 ticks of the player's own.
        helper.startSequence().thenExecuteAfter(61, () -> {
            helper.assertTrue(Gotei.record(soul).equals(FULL) && ended(member) == 0,
                    "a Shinigami's record became " + Gotei.record(soul) + ", and it was told so " + ended(member) + " times");
            SoulLogic.hollowfy(member, soul);
        }).thenExecuteAfter(61, () -> {
            helper.assertTrue(Gotei.record(soul).equals(ShinigamiProgress.Gotei.NONE) && ended(member) == 1,
                    "a Hollow's record is " + Gotei.record(soul) + ", and it was told so " + ended(member) + " times");
            HollowBody.purify(soul);
            Gotei.keep(member, soul);
            helper.assertTrue(Gotei.division(soul) == null && ended(member) == 1, "the soul set free is a member again");
        }).thenSucceed();
    }

    /** How many times this player has been told that its service ended. */
    private static int ended(ServerPlayer player) {
        return DutyTests.said(player, "message.bleach.gotei.ended").size();
    }

    // ---- What others see of a post ----

    /**
     * Whoever sees a soul is sent its post, and nothing of a lesser seat, or of any place while the ranks are off. What the
     * soul's data alone tells has no post, as only the server knows whether it may show.
     */
    @GameTest(template = "empty")
    public static void onlyAPostShows(GameTestHelper helper) {
        for (int seat = 0; seat <= 20; seat++) {
            SoulData soul = member(FULL.at(Division.SIXTH, seat));
            Player player = ZanpakutoTests.mock(helper, soul);
            DivisionPosts.Post post = Gotei.isPost(seat) ? new DivisionPosts.Post(Division.SIXTH, seat) : null;
            DivisionPosts.Post shown = GoteiLook.post(SoulAppearance.of(player, soul).goteiLook());
            helper.assertTrue(Objects.equals(shown, post) && SoulAppearance.of(soul).goteiLook() == 0,
                    "a soul in seat " + seat + " shows " + shown + ", or a post by its data alone");
            KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> helper.assertTrue(
                    SoulAppearance.of(player, soul).goteiLook() == 0, "a soul shows a post with the ranks off"));
        }
        helper.succeed();
    }

    /**
     * Each of the 26 posts goes to other clients as a number of its own, beside the rest of the look, and comes back as that
     * post. No other number is a post, so one that is none draws nothing.
     */
    @GameTest(template = "empty")
    public static void everyPostHasItsNumber(GameTestHelper helper) {
        SoulAppearance plain = new SoulAppearance(SoulState.SHINIGAMI, 0.5F, true, 3, BlutMode.OFF, 5, 6);
        helper.assertTrue(plain.goteiLook() == 0 && GoteiLook.post(0) == null, "a look made without a post has one");
        for (Division division : Division.values()) {
            for (int seat = 1; seat <= 2; seat++) {
                DivisionPosts.Post post = new DivisionPosts.Post(division, seat);
                SoulAppearance sent = plain.withGoteiLook(GoteiLook.number(post));
                ByteBuf buffer = Unpooled.buffer();
                try {
                    SoulAppearance.STREAM_CODEC.encode(buffer, sent);
                    SoulAppearance read = SoulAppearance.STREAM_CODEC.decode(buffer);
                    helper.assertTrue(read.equals(sent) && post.equals(GoteiLook.post(read.goteiLook()))
                            && read.withHollowLook(9).goteiLook() == sent.goteiLook(), post + " came back as " + read);
                } finally {
                    buffer.release();
                }
            }
        }
        helper.assertTrue(IntStream.range(-200, 2_000).filter(number -> GoteiLook.post(number) != null).count() == 26,
                "a number that is no post's is one");
        helper.succeed();
    }

    /**
     * A post's token is on view over the Shihakushō's top alone, whatever else its holder puts on its chest, and never under
     * a Bankai's coat, pelt or robe. A Bankai that wears nothing there leaves it.
     */
    @GameTest(template = "empty")
    public static void aTokenGoesOverTheGarbAlone(GameTestHelper helper) {
        ItemStack top = new ItemStack(ModItems.SHIHAKUSHO_KOSODE.get());
        DivisionPosts.Post post = new DivisionPosts.Post(Division.SIXTH, 2);
        int number = GoteiLook.number(post);
        for (BankaiLook look : BankaiLook.values()) {
            helper.assertTrue(Objects.equals(GoteiLook.token(number, top, look), COATLESS.contains(look) ? post : null),
                    "in " + look + " the token is " + GoteiLook.token(number, top, look));
        }
        for (ItemStack other : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_CHESTPLATE),
                new ItemStack(ModItems.ACADEMY_KOSODE.get()), new ItemStack(ModItems.QUINCY_TUNIC.get()))) {
            helper.assertTrue(GoteiLook.token(number, other, BankaiLook.NONE) == null, "the token shows over " + other);
        }
        helper.assertTrue(GoteiLook.token(0, top, BankaiLook.NONE) == null, "a soul with no post has a token");
        helper.succeed();
    }

    /**
     * A captain's haori makes room for the coat, pelt or robe of the Bankai in his sword hand, and is back once the blade is
     * out of it. In a Bankai that puts nothing there he keeps it. A coat from a closet, or an elytra in the top's place, puts it away.
     */
    @GameTest(template = "empty")
    public static void theHaoriHidesUnderABankaisCoat(GameTestHelper helper) {
        SoulData soul = member(FULL.at(Division.TENTH, 1));
        Player captain = ZanpakutoTests.mock(helper, soul);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.TENTH, 1);
        int number = SoulAppearance.of(captain, soul).goteiLook();
        captain.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SHIHAKUSHO_KOSODE.get()));
        for (BankaiLook look : BankaiLook.values()) {
            ItemStack blade = ZanpakutoTests.asauchi();
            blade.set(ModComponents.ZANPAKUTO_BLADE.get(), new ZanpakutoBlade(Optional.of(captain.getUUID()), "",
                    Optional.empty(), ZanpakutoStage.BANKAI, false, 0));
            blade.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(look.model()));
            captain.setItemInHand(InteractionHand.MAIN_HAND, blade);
            captain.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            DivisionPosts.Post shown = GoteiLook.token(number, captain);
            helper.assertTrue(BankaiLook.worn(captain) == look
                    && Objects.equals(shown, COATLESS.contains(look) ? post : null), "in " + look + " the haori is " + shown);
            captain.setItemInHand(InteractionHand.OFF_HAND, blade);
            captain.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertTrue(post.equals(GoteiLook.token(number, captain)), look + " out of hand keeps the haori off");
        }
        captain.getItemBySlot(EquipmentSlot.CHEST).set(ModComponents.CLOTHES_LOOK.get(), ClothesLook.PLAIN.withExtra(Extra.SCARF, 1));
        helper.assertTrue(post.equals(GoteiLook.token(number, captain)), "a scarf from a closet keeps the haori off");
        captain.getItemBySlot(EquipmentSlot.CHEST).set(ModComponents.CLOTHES_LOOK.get(), ClothesLook.PLAIN.withExtra(Extra.COAT, 1));
        helper.assertTrue(GoteiLook.token(number, captain) == null, "the haori shows under a coat from a closet");
        captain.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        helper.assertTrue(GoteiLook.token(number, captain) == null, "the haori shows with an elytra in the top's place");
        helper.succeed();
    }

    /** Every division's captain has a haori of his own to wear, shipped with the mod: thirteen, and no two alike. */
    @GameTest(template = "empty")
    public static void thirteenCoatsThirteenNumbers(GameTestHelper helper) {
        Set<ByteBuffer> coats = new HashSet<>();
        for (Division division : Division.values()) {
            helper.assertTrue(coats.add(ByteBuffer.wrap(BankaiFormTests.asset(helper, GoteiLook.haori(division).getPath()))),
                    "the " + division + "'s haori is another division's");
        }
        helper.assertTrue(coats.size() == 13, coats.size() + " haori");
        helper.succeed();
    }

    /**
     * The soul screen has a member's place. With the ranks off it has nothing for anyone, a member turned Hollow keeps its
     * record, and the command refuses and changes none.
     */
    @GameTest(template = "empty")
    public static void theRanksRestWhenTheyAreOff(GameTestHelper helper) {
        SoulData seated = member(FULL), unseated = member(ShinigamiProgress.Gotei.NONE.at(Division.FIRST, 0));
        SoulData none = member(ShinigamiProgress.Gotei.NONE), hollow = member(FULL);
        SoulLogic.changeState(hollow, SoulState.HOLLOW);
        join(helper, seated, "bleach_gotei_off");
        Player mock = ZanpakutoTests.mock(helper, hollow);
        List<SoulData> souls = List.of(seated, unseated, none, hollow);
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> {
            Gotei.keep(mock, hollow, new DivisionPosts(), NOW);
            assertSays(helper, "seat @a[tag=bleach_gotei_off] first 0", "gotei.off");
            assertSays(helper, "leave @a[tag=bleach_gotei_off]", "gotei.off");
            assertPlaces(helper, souls, 609, 100, 0, 609);
            helper.assertTrue(souls.stream().allMatch(soul -> Gotei.screenLine(soul) == null), "a rank shows");
        });
        helper.assertTrue(Gotei.screenLine(seated).getString().equals("Sixth Division, Ninth Seat")
                        && Gotei.screenLine(unseated).getString().equals("First Division, unseated member"),
                "the soul screen has " + souls.stream().map(Gotei::screenLine).toList());
        helper.succeed();
    }
}
