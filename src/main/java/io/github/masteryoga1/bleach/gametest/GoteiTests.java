package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for service in the Gotei 13: a member's record, who may hold one and until when, and the operator's command. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GoteiTests {
    /** A record with every field set, and set to what no other field has. */
    private static final ShinigamiProgress.Gotei FULL = new ShinigamiProgress.Gotei(6, 9, 1,
            new Order("quarry", 5, 2, 7), 41L, 3, 37L, 40L, "hunt", false);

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
        helper.assertTrue(each.equals(new ShinigamiProgress(true, 1L, 2L, 3.0F, 4L, 5L, 6L, 7, hollow, kido, gates, FULL)),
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
        for (int bad : new int[] {-1, 1, 2, 21}) {
            assertReads(helper, saved, "seat", IntTag.valueOf(bad), with(6, 0, 1, FULL.order()));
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
    private static SoulData member(ShinigamiProgress.Gotei record) {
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
            IntStream.concat(IntStream.of(0), IntStream.rangeClosed(3, 20)).forEach(seat -> {
                String words = Gotei.label(division, seat).getString();
                helper.assertTrue(!words.contains("bleach") && places.add(words), id + " " + seat + " is called " + words);
            });
        }
        helper.assertTrue(Division.of(0) == null && Division.of(14) == null && Division.named("zero") == null
                && places.contains("Sixth Division, Ninth Seat"), "a fourteenth division, or no such seat in " + places);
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
        assertSays(helper, "seat" + all + " sixth 2", "gotei.no_seat");
        assertSays(helper, "seat" + all + " sixth 1", "gotei.no_seat");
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

    /** A joined player with this soul and this tag. */
    private static ServerPlayer join(GameTestHelper helper, SoulData soul, String tag) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 1.5));
        player.setData(SoulAttachments.SOUL, soul);
        player.addTag(tag);
        return player;
    }

    /** Asserts that {@code /bleach gotei} said one line for each of these keys, all with words, and no other; gives them. */
    private static List<Component> assertSays(GameTestHelper helper, String command, String... keys) {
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

    // ---- Who may serve, and until when ----

    /**
     * Only a Shinigami serves, a Visored among them, and only while its power is its own: one that lent it away serves again
     * once it is back, and one whose Hollow holds its body once it lets go. Every other soul is told what it is.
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

    /**
     * The soul screen has a member's place and nothing for a soul in no division. With the ranks off it has nothing for
     * anyone, a member turned Hollow keeps its record, and the command refuses and changes none.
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
            Gotei.keep(mock, hollow);
            assertSays(helper, "seat @a[tag=bleach_gotei_off] first 0", "gotei.off");
            assertSays(helper, "leave @a[tag=bleach_gotei_off]", "gotei.off");
            assertPlaces(helper, souls, 609, 100, 0, 609);
            helper.assertTrue(souls.stream().allMatch(soul -> Gotei.screenLine(soul) == null), "a rank shows");
        });
        helper.assertTrue(Gotei.screenLine(none) == null
                        && Gotei.screenLine(seated).getString().equals("Sixth Division, Ninth Seat")
                        && Gotei.screenLine(unseated).getString().equals("First Division, unseated member"),
                "the soul screen has " + souls.stream().map(Gotei::screenLine).toList());
        helper.succeed();
    }
}
