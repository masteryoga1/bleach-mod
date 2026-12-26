package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for a division's orders: what counts towards one, what ending it brings, and how far orders raise a member. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OrderTests {
    private OrderTests() {
    }

    /** A mock member of the Sixth in this seat, which keeps what it is told, on its action bar or in chat. */
    private static Player member(GameTestHelper helper, int seat, List<Component> told) {
        Player player = NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 200.0F,
                helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)), told);
        Gotei.setRecord(SoulLogic.get(player), ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, seat));
        return player;
    }

    /** The lang keys of these lines, in order. */
    private static List<String> keys(List<Component> lines) {
        return lines.stream().map(line -> line.getContents() instanceof TranslatableContents words
                ? words.getKey() : line.getString()).toList();
    }

    /**
     * An order ends with the last Hollow it asks for, and one more counts nothing. Two raise a new member to the Twentieth
     * Seat, one each from there to the Tenth, which waits for the sword's name, and two each to the Fourth. Orders alone lead
     * no further, but still count in every seat above.
     */
    @GameTest(template = "empty")
    public static void anOrderRunsToItsEnd(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Player player = member(helper, 0, told);
        SoulData soul = SoulLogic.get(player);
        // Without xp no line about a new level comes between.
        KidoTests.withConfig(BleachConfig.ORDER_XP, 0, () -> {
            for (int seat = 20; seat >= 4; seat--) {
                if (seat == 10) {
                    serve(helper, player, told, 11, "nameless");
                    serve(helper, player, told, 11, "nameless");
                    soul.setZanpakuto(SoulLogic.get(ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU)).zanpakuto());
                }
                if (seat == 20 || seat < 10) {
                    serve(helper, player, told, seat == 20 ? 0 : seat + 1, "more");
                }
                serve(helper, player, told, seat, "risen");
                helper.assertTrue(Gotei.record(soul).served() == 0, "the " + seat + ". seat began with orders served");
            }
            serve(helper, player, told, 4, "top");
            for (int seat = 3; seat >= 1; seat--) {
                Gotei.setRecord(soul, Gotei.record(soul).at(Division.SIXTH, seat));
                serve(helper, player, told, seat);
                helper.assertTrue(Gotei.record(soul).served() == 1, "an order in the " + seat + ". seat did not count");
            }
        });
        helper.succeed();
    }

    /**
     * Gives this member a hunt and brings down one Hollow more than it asks for. Asserts the seat it has then, and that it
     * was told of the order, of each Hollow but the last, of the end, and then this and nothing else.
     */
    private static void serve(GameTestHelper helper, Player player, List<Component> told, int seat, String... then) {
        SoulData soul = SoulLogic.get(player);
        told.clear();
        Orders.give(player, soul, Orders.Kind.HUNT);
        for (int i = 0; i < 5; i++) {
            Orders.deed(player, Orders.Deed.FELLED, 1);
        }
        List<String> expected = Stream.concat(Stream.of("taken", "counted", "counted", "counted", "finished"),
                Stream.of(then)).map(key -> "message.bleach.order." + key).toList();
        helper.assertTrue(keys(told).equals(expected) && Gotei.record(soul).seat() == seat,
                "an order left " + Gotei.record(soul) + ", told " + keys(told) + ", not seat " + seat + ", told " + expected);
    }

    /**
     * Each kind counts its own deed and no other, as many as it asks, and trains its own art. While the member's power is
     * lent away or the ranks are off, nothing counts and the order waits. One of a kind this version does not know is none.
     */
    @GameTest(template = "empty")
    public static void anOrderCountsOnlyWhatItAsks(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        assertKind(helper, told, Orders.Kind.HUNT, Orders.Deed.FELLED, 4, Stat.ZANJUTSU);
        assertKind(helper, told, Orders.Kind.KONSO, Orders.Deed.SENT_ON, 3, Stat.HOHO);

        Player player = member(helper, 9, told);
        SoulData soul = SoulLogic.get(player);
        ShinigamiProgress.Gotei.Order unknown = new ShinigamiProgress.Gotei.Order("quarry", 1, 0, 0);
        Gotei.setRecord(soul, Gotei.record(soul).withOrder(unknown));
        Stream.of(Orders.Deed.values()).forEach(deed -> Orders.deed(player, deed, 1));
        helper.assertTrue(!Orders.finish(player, soul) && Gotei.record(soul).order().equals(unknown),
                "an order of no known kind left " + Gotei.record(soul));

        Orders.give(player, soul, Orders.Kind.HUNT);
        Orders.deed(player, Orders.Deed.FELLED, 1);
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> Orders.deed(player, Orders.Deed.FELLED, 1));
        ShinigamiLogic.lend(soul, helper.getLevel().getGameTime());
        Orders.deed(player, Orders.Deed.FELLED, 1);
        helper.assertTrue(Gotei.record(soul).order().done() == 1, "an order that should wait is " + Gotei.record(soul));
        helper.succeed();
    }

    /** Asserts that an order of this kind ends with this many of this deed, whatever else is done, and trains this art. */
    private static void assertKind(GameTestHelper helper, List<Component> told, Orders.Kind kind, Orders.Deed deed, int need,
                                   Stat art) {
        Player player = member(helper, 9, told);
        SoulData soul = SoulLogic.get(player);
        Orders.give(player, soul, kind);
        for (int done = 0; done < need; done++) {
            for (Orders.Deed other : Orders.Deed.values()) {
                if (other != deed) {
                    Orders.deed(player, other, need);
                }
            }
            helper.assertTrue(Gotei.record(soul).order().done() == done && Gotei.record(soul).served() == 0,
                    kind + " after " + done + " of its deeds is " + Gotei.record(soul));
            Orders.deed(player, deed, 1);
        }
        helper.assertTrue(Gotei.record(soul).order().kind().isEmpty() && Gotei.record(soul).served() == 1,
                kind + " did not end with its last deed: " + Gotei.record(soul));
        // The first level takes 20 of the 40 xp.
        for (Stat stat : Stat.values()) {
            helper.assertTrue(soul.level(stat) == (stat == art ? 1 : 0) && soul.xp(stat) == (stat == art ? 20 : 0),
                    kind + " left " + stat + " at level " + soul.level(stat) + " with " + soul.xp(stat) + " xp");
        }
    }

    /**
     * What a player really does counts: a Hollow it purifies, one it slays and a Plus it sends on, but no practice Hollow.
     * The order it finishes keeps its post served.
     */
    @GameTest(template = "empty")
    public static void whatAPlayerDoesCounts(GameTestHelper helper) {
        SoulData soul = GoteiTests.member(ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 0));
        ServerPlayer player = GoteiTests.join(helper, soul, "bleach_order_deeds");
        DivisionPosts posts = DivisionPosts.get(player.server);
        DivisionPosts.Post post = new DivisionPosts.Post(Division.SIXTH, ShinigamiProgress.Gotei.LIEUTENANT);
        long now = BossLedger.now(player.server);
        try {
            Gotei.place(player, soul, posts, post.division(), post.seat(), now - 5L);
            Orders.give(player, soul, Orders.Kind.HUNT);
            bringDown(helper, player, ModItems.ASAUCHI.get(), true, 0);
            bringDown(helper, player, ModItems.ASAUCHI.get(), false, 1);
            bringDown(helper, player, Items.IRON_SWORD, false, 2);
            bringDown(helper, player, Items.IRON_SWORD, false, 3);
            helper.assertTrue(posts.holder(post).servedAt() == now - 5L, "a post was served by an order still out");
            bringDown(helper, player, ModItems.ASAUCHI.get(), false, 0);
            helper.assertTrue(Gotei.record(soul).served() == 1 && posts.holder(post).servedAt() == now,
                    "a hunt finished left " + Gotei.record(soul) + " and its post " + posts.holder(post));

            Orders.give(player, soul, Orders.Kind.KONSO);
            boolean sent = ShinigamiEvents.konsoPlus(player, HollowPlayerTests.placed(helper, ModEntities.PLUS.get(), 1, 1));
            helper.assertTrue(sent && Gotei.record(soul).order().done() == 1, "a Plus sent on left " + Gotei.record(soul));
        } finally {
            posts.release(player.getUUID());
        }
        helper.succeed();
    }

    /** Kills a Spider Hollow with one blow of this in the player's hand, and asserts how many its order has counted then. */
    private static void bringDown(GameTestHelper helper, ServerPlayer player, Item weapon, boolean practice, int done) {
        SpiderHollow spider = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 1, 2);
        if (practice) {
            spider.makePractice(player.getUUID(), helper.getLevel().getGameTime());
        }
        HollowTests.arm(player, weapon);
        spider.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        ShinigamiProgress.Gotei.Order order = Gotei.record(SoulLogic.get(player)).order();
        helper.assertTrue(spider.isDeadOrDying() && order.done() == done, "a Hollow brought down with " + weapon
                + (practice ? " in a trial" : "") + " left " + order + ", not " + done + " done");
    }

    /**
     * {@code /bleach gotei order} gives a member each kind of order, over the one it has out, ends that one as finished, or
     * takes it back and counts nothing. It refuses a soul in no division and one with no order out, and with the ranks off.
     */
    @GameTest(template = "empty")
    public static void theCommandGivesAndEndsOrders(GameTestHelper helper) {
        SoulData soul = GoteiTests.member(ShinigamiProgress.Gotei.NONE);
        GoteiTests.join(helper, soul, "bleach_order");
        String order = "order @a[tag=bleach_order] ";
        GoteiTests.assertSays(helper, order + "hunt", "gotei.no_member");
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9));
        GoteiTests.assertSays(helper, order + "done", "gotei.order.none");
        GoteiTests.assertSays(helper, order + "drop", "gotei.order.none");
        for (Orders.Kind kind : Orders.Kind.values()) {
            GoteiTests.assertSays(helper, order + kind.getSerializedName(), "gotei.order.given");
            helper.assertTrue(Gotei.record(soul).order().kind().equals(kind.getSerializedName()),
                    "given " + kind + ", a member has " + Gotei.record(soul));
        }
        GoteiTests.assertSays(helper, order + "drop", "gotei.order.drop");
        helper.assertTrue(Gotei.record(soul).equals(ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9)),
                "an order taken back left " + Gotei.record(soul));
        GoteiTests.assertSays(helper, order + "konso", "gotei.order.given");
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false,
                () -> GoteiTests.assertSays(helper, order + "done", "gotei.off"));
        GoteiTests.assertSays(helper, order + "done", "gotei.order.done");
        helper.assertTrue(Gotei.record(soul).order().kind().isEmpty() && Gotei.record(soul).served() == 1,
                "an order ended as finished left " + Gotei.record(soul));
        helper.succeed();
    }
}
