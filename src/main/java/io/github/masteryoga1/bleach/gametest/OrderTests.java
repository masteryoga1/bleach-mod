package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.Menos;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ArrancarNpcEvents;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for a division's orders: what counts towards one, what ending it brings, how far orders raise a member, what the
 * Denreishinki answers whoever asks it for one, which kinds each seat is given and what it is paid, and what an order
 * brings to its member.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OrderTests {
    /** Further than a Plus is sought (40), so every column that may be tried ticks, and than any creature here is put. */
    private static final double REACH = 44.0;
    /** Past the 32 blocks within which an order counts what is near, but well within what the caps count. */
    private static final double FAR = 36.0;
    private static final int TIMEOUT = 400;
    /** How long after what an order brought the next may come, by the config's 60 seconds. */
    private static final long WAIT = 1_200L;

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
    static List<String> keys(List<Component> lines) {
        return lines.stream().map(line -> line.getContents() instanceof TranslatableContents words
                ? words.getKey() : line.getString()).toList();
    }

    /**
     * An order ends with the last Hollow it asks for, and one more counts nothing. Two raise a new member to the Twentieth
     * Seat, one each from there to the Tenth, which waits for the sword's name, and two each to the Fourth. Orders alone lead
     * no further, but still count in every seat above; five of them earn a Third Seat a bout for the lieutenant's post or the
     * captain's test, and a lieutenant the test, but nothing for a post that canon's holder keeps.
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
            serve(helper, player, told, 4, "top.more");
            serve(helper, player, told, 4, "top");
            Gotei.setRecord(soul, Gotei.record(soul).at(Division.SIXTH, 3));
            for (int served = 1; served <= 6; served++) {
                serve(helper, player, told, 3, served < 5 ? "badge_or_haori.more" : "badge_or_haori");
            }
            KidoTests.withConfig(BleachConfig.CANON_POSTS, true, () -> serve(helper, player, told, 3));
            for (int seat = 2; seat >= 1; seat--) {
                Gotei.setRecord(soul, Gotei.record(soul).at(Division.SIXTH, seat));
                serve(helper, player, told, seat, seat == 2 ? new String[] {"haori.more"} : new String[0]);
                helper.assertTrue(Gotei.record(soul).served() == 1, "an order in the " + seat + ". seat did not count");
            }
        });
        helper.succeed();
    }

    /**
     * Gives this member a hunt and brings down one Hollow more than it asks for. Asserts the seat it has then, and that it
     * was told of the order, of each Hollow but the last, of the end and its pay, and then this and nothing else.
     */
    private static void serve(GameTestHelper helper, Player player, List<Component> told, int seat, String... then) {
        SoulData soul = SoulLogic.get(player);
        told.clear();
        Orders.give(player, soul, Orders.Kind.HUNT);
        for (int i = 0; i < 5; i++) {
            Orders.deed(player, Orders.Deed.FELLED, 1);
        }
        List<String> expected = Stream.concat(Stream.of("taken", "counted", "counted", "counted", "finished", "paid"),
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
        assertKind(helper, told, Orders.Kind.MARKED, Orders.Deed.MARKED, 1, Stat.ZANJUTSU);
        assertKind(helper, told, Orders.Kind.MENOS, Orders.Deed.MENOS, 1, Stat.ZANJUTSU);
        assertKind(helper, told, Orders.Kind.HUECO_MUNDO, Orders.Deed.HUECO_MUNDO, 3, Stat.ZANJUTSU);

        Player player = member(helper, 9, told);
        SoulData soul = SoulLogic.get(player);
        ShinigamiProgress.Gotei.Order unknown = new ShinigamiProgress.Gotei.Order("quarry", 1, 0, 0);
        Gotei.setRecord(soul, Gotei.record(soul).withOrder(unknown));
        Stream.of(Orders.Deed.values()).forEach(deed -> Orders.deed(player, deed, 1));
        helper.assertTrue(!Orders.finish(player, soul) && Gotei.record(soul).order().equals(unknown)
                && Orders.screenLine(soul) == null, "an order of no known kind left " + Gotei.record(soul));

        Orders.give(player, soul, Orders.Kind.HUNT);
        Orders.deed(player, Orders.Deed.FELLED, 1);
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> Orders.deed(player, Orders.Deed.FELLED, 1));
        ShinigamiLogic.lend(soul, helper.getLevel().getGameTime());
        Orders.deed(player, Orders.Deed.FELLED, 1);
        helper.assertTrue(Gotei.record(soul).order().done() == 1, "an order that should wait is " + Gotei.record(soul));
        String line = Orders.screenLine(soul).getString();
        helper.assertTrue(line.equals("Order: bring down 4 Hollows (3 to go)"), "the soul screen says " + line);
        helper.succeed();
    }

    /**
     * The harder kinds are given from the Fifteenth Seat, the Tenth and the Fifth up, and none that the server or the
     * member's reiryoku keeps from being done. A Menos of either kind ends an order for one. An order in Hueco Mundo counts
     * the Arrancar brought down there, an Espada too, and the Adjuchas, but no Gillian and nobody anywhere else.
     */
    @GameTest(template = "empty")
    public static void harderOrdersByTheSeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(), hueco = LasNochesTests.hueco(helper);
        Player player = member(helper, 0, new ArrayList<>());
        SoulData soul = SoulLogic.get(player);
        soul.setMaxReiryoku(300.0F);
        Orders.Kind hunt = Orders.Kind.HUNT, konso = Orders.Kind.KONSO, marked = Orders.Kind.MARKED,
                menos = Orders.Kind.MENOS, there = Orders.Kind.HUECO_MUNDO;
        // As the test server is.
        assertGiven(helper, player, 1, "", "with mob spawning off", hunt, konso);
        // With room for a Menos, whatever other tests have about.
        ShriekerComingTests.inPlay(level, () -> KidoTests.withConfig(BleachConfig.MENOS_MAX_ALIVE, 32,
                () -> KidoTests.withConfig(BleachConfig.MENOS_SPACING, 0, () -> {
                    List.of(0, 20, 16).forEach(seat -> assertGiven(helper, player, seat, "", "", hunt, konso));
                    List.of(15, 11).forEach(seat -> assertGiven(helper, player, seat, "", "", hunt, konso, marked));
                    List.of(10, 6).forEach(seat -> assertGiven(helper, player, seat, "", "", hunt, konso, marked, menos));
                    List.of(5, 3, 2, 1).forEach(seat ->
                            assertGiven(helper, player, seat, "", "", hunt, konso, marked, menos, there));
                    assertGiven(helper, player, 5, "marked", "after a marked one", hunt, konso, menos, there);
                    KidoTests.withConfig(BleachConfig.ORDER_TEAR_SECONDS, 0,
                            () -> assertGiven(helper, player, 5, "", "where orders bring nothing", hunt, konso, there));
                    KidoTests.withConfig(BleachConfig.GARGANTA_ARRIVALS, false,
                            () -> assertGiven(helper, player, 5, "", "where no tear opens", hunt, konso, there));
                    KidoTests.withConfig(BleachConfig.MENOS_ARRIVAL_SHARE, 0.0,
                            () -> assertGiven(helper, player, 5, "", "where no Menos comes", hunt, konso, marked, there));
                    KidoTests.withConfig(BleachConfig.MENOS_MAX_ALIVE, 0,
                            () -> assertGiven(helper, player, 5, "", "with no room for a Menos", hunt, konso, marked, there));
                    KidoTests.withConfig(BleachConfig.HUECO_MUNDO_RESIDENTS, 0, () -> {
                        assertGiven(helper, player, 5, "", "with no Número", hunt, konso, marked, menos, there);
                        KidoTests.withConfig(BleachConfig.MENOS_MAX_ALIVE, 0,
                                () -> assertGiven(helper, player, 5, "", "with no Menos either", hunt, konso, marked));
                        KidoTests.withConfig(BleachConfig.HUECO_MUNDO_NATURAL_SPAWNS, false,
                                () -> assertGiven(helper, player, 5, "", "with none there", hunt, konso, marked, menos));
                    });
                    soul.setMaxReiryoku(299.0F);
                    assertGiven(helper, player, 5, "", "too weak for a Menos", hunt, konso, marked, there);
                })));

        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 1));
        Orders.give(player, soul, menos);
        assertFells(helper, player, ModEntities.SPIDER_HOLLOW.get().create(level), new Order("menos", 1, 0, 0), 0);
        assertFells(helper, player, ModEntities.GILLIAN.get().create(level), Order.NONE, 1);
        Orders.give(player, soul, menos);
        assertFells(helper, player, ModEntities.ADJUCHAS.get().create(level), Order.NONE, 2);
        Orders.give(player, soul, there);
        assertFells(helper, player, ModEntities.ARRANCAR.get().create(level), new Order("hueco_mundo", 3, 0, 0), 2);
        assertFells(helper, player, ModEntities.ADJUCHAS.get().create(level), new Order("hueco_mundo", 3, 0, 0), 2);
        assertFells(helper, player, ModEntities.GILLIAN.get().create(hueco), new Order("hueco_mundo", 3, 0, 0), 2);
        assertFells(helper, player, ModEntities.ARRANCAR.get().create(hueco), new Order("hueco_mundo", 3, 1, 0), 2);
        assertFells(helper, player, ModEntities.GRIMMJOW.get().create(hueco), new Order("hueco_mundo", 3, 2, 0), 2);
        assertFells(helper, player, ModEntities.ADJUCHAS.get().create(hueco), Order.NONE, 3);

        // Each kind has its words, and a marked Hollow one of eight names, whatever the order's number.
        Set<String> lines = new HashSet<>();
        for (Orders.Kind kind : List.of(hunt, konso, menos, there)) {
            Orders.give(player, soul, kind);
            lines.add(Orders.screenLine(soul).getString());
        }
        for (int number = -8; number < 8; number++) {
            Gotei.setRecord(soul, Gotei.record(soul).withOrder(new Order("marked", 1, 0, number)));
            lines.add(Orders.screenLine(soul).getString());
        }
        helper.assertTrue(lines.size() == 12 && lines.stream().noneMatch(line -> line.contains("bleach.")),
                "the orders are written " + lines);
        helper.succeed();
    }

    /** Asserts the kinds a member in this seat may be given here, when the one it took last was of this kind. */
    private static void assertGiven(GameTestHelper helper, Player player, int seat, String last, String when,
                                    Orders.Kind... kinds) {
        SoulData soul = SoulLogic.get(player);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, seat).withTaken(1L, last));
        List<Orders.Kind> given = Orders.open(player, soul);
        helper.assertTrue(given.equals(List.of(kinds)), "seat " + seat + " is given " + given + " " + when + ", not "
                + List.of(kinds));
    }

    /**
     * Has this member bring this creature down, in the world or only made for one, by what its death calls. Asserts the order
     * the member has out then, and how many it has finished.
     */
    private static void assertFells(GameTestHelper helper, Player player, LivingEntity fallen, Order out, int served) {
        DamageSource blow = player.damageSources().playerAttack(player);
        if (fallen instanceof ArrancarNpc npc) {
            ArrancarNpcEvents.onSlain(npc, blow);
        } else {
            CommonHooks.onLivingDeath(fallen, blow);
        }
        ShinigamiProgress.Gotei record = Gotei.record(SoulLogic.get(player));
        helper.assertTrue(record.order().equals(out) && record.served() == served, fallen + " brought down in "
                + fallen.level().dimension().location() + " left " + record + ", not " + out + " and " + served + " served");
    }

    /**
     * A finished order pays its member by the seat it was done in, not the one it brings: into the pack, what does not fit
     * at its feet, and all of it there when it is dead. With the pay off it brings nothing, and nothing is said of it.
     */
    @GameTest(template = "empty")
    public static void everySeatHasItsPay(GameTestHelper helper) {
        ServerPlayer player = GoteiTests.join(helper, GoteiTests.member(ShinigamiProgress.Gotei.NONE), "bleach_order_pay");
        SoulData soul = SoulLogic.get(player);
        soul.setZanpakuto(SoulLogic.get(ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU)).zanpakuto());
        int[][] pays = {{0, 1}, {20, 1}, {11, 1}, {10, 2}, {4, 2}, {3, 3}, {2, 4}, {1, 5}};
        for (int[] pay : pays) {
            assertPays(helper, player, pay[0], pay[1], 0);
        }
        KidoTests.withConfig(BleachConfig.ORDER_PAY, false, () -> assertPays(helper, player, 1, 0, 0));

        player.getInventory().clearContent();
        Collections.fill(player.getInventory().items, new ItemStack(Items.IRON_SWORD));
        player.getInventory().items.set(20, new ItemStack(Items.EMERALD, 62));
        assertPays(helper, player, 1, 2, 3);
        player.getInventory().clearContent();
        player.setHealth(0.0F);
        assertPays(helper, player, 1, 0, 5);
        player.setHealth(player.getMaxHealth());
        // Before its next tick, which would enter a post in the server's register.
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE);
        helper.succeed();
    }

    /** Asserts how many emeralds an order finished in this seat puts in this player's pack and at its feet, and says so. */
    private static void assertPays(GameTestHelper helper, ServerPlayer player, int seat, int pack, int feet) {
        SoulData soul = SoulLogic.get(player);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, seat));
        int had = player.getInventory().countItem(Items.EMERALD);
        int said = DutyTests.said(player, "message.bleach.order.paid").size();
        Orders.give(player, soul, Orders.Kind.HUNT);
        Orders.finish(player, soul);
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(1.0), item -> item.getItem().is(Items.EMERALD));
        int lying = dropped.stream().mapToInt(item -> item.getItem().getCount()).sum();
        QuincyArtsTests.discardAll(dropped);
        int got = player.getInventory().countItem(Items.EMERALD) - had;
        List<Component> told = DutyTests.said(player, "message.bleach.order.paid").stream().skip(said).toList();
        boolean right = pack + feet == 0 ? told.isEmpty()
                : told.size() == 1 && told.get(0).getString().endsWith(" " + (pack + feet) + ".");
        helper.assertTrue(got == pack && lying == feet && right, "an order in seat " + seat + " put " + got
                + " emeralds in the pack and " + lying + " at the feet, not " + pack + " and " + feet + ", told " + told);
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
     * The order it finishes keeps its post served. Whoever has a seat or a post has its advancement.
     */
    @GameTest(template = "empty")
    public static void whatAPlayerDoesCounts(GameTestHelper helper) {
        SoulData soul = GoteiTests.member(ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 0));
        ServerPlayer player = GoteiTests.join(helper, soul, "bleach_order_deeds");
        Milestones.check(player, soul);
        helper.assertFalse(HellGateTests.done(player, "seated"), "a member with no seat is seated");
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
            Milestones.check(player, soul);
            helper.assertTrue(HellGateTests.done(player, "seated") && HellGateTests.done(player, "lieutenant")
                    && !HellGateTests.done(player, "captain"), "a lieutenant has not the advancements of its place");
            Gotei.place(player, soul, posts, post.division(), ShinigamiProgress.Gotei.CAPTAIN, now);
            Milestones.check(player, soul);
            helper.assertTrue(HellGateTests.done(player, "captain"), "a captain has no advancement for its place");
        } finally {
            posts.release(player.getUUID());
        }
        for (int seat = 4; seat >= 3; seat--) {
            SoulData risen = GoteiTests.member(ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, seat));
            ServerPlayer member = GoteiTests.join(helper, risen, "bleach_order_risen");
            Milestones.check(member, risen);
            helper.assertTrue(HellGateTests.done(member, "third_seat") == (seat == 3)
                    && !HellGateTests.done(member, "lieutenant"), "the advancements and the " + seat + ". seat do not agree");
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
     * {@code /bleach gotei order} gives a member each kind of order, or its division's duty, over the one it has out, ends
     * that one as finished, or takes it back and counts nothing. It refuses a soul in no division, one with no order out, and
     * with the ranks off.
     */
    @GameTest(template = "empty")
    public static void theCommandGivesAndEndsOrders(GameTestHelper helper) {
        SoulData soul = GoteiTests.member(ShinigamiProgress.Gotei.NONE);
        GoteiTests.join(helper, soul, "bleach_order");
        String order = "order @a[tag=bleach_order] ";
        GoteiTests.assertSays(helper, order + "hunt", "gotei.no_member");
        GoteiTests.assertSays(helper, order + "duty", "gotei.no_member");
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9));
        GoteiTests.assertSays(helper, order + "done", "gotei.order.none");
        GoteiTests.assertSays(helper, order + "drop", "gotei.order.none");
        for (Orders.Kind kind : Orders.Kind.values()) {
            GoteiTests.assertSays(helper, order + kind.getSerializedName(), "gotei.order.given");
            helper.assertTrue(Gotei.record(soul).order().kind().equals(kind.getSerializedName()),
                    "given " + kind + ", a member has " + Gotei.record(soul));
        }
        GoteiTests.assertSays(helper, order + "duty", "gotei.order.given");
        helper.assertTrue(Gotei.record(soul).order().kind().equals("duty_sixth"),
                "given the Sixth's duty, a member has " + Gotei.record(soul));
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

    // ---- The pager ----

    /** Asserts that this member's asking, on this day and at this time, is answered with the line of this key alone. */
    private static void assertAnswers(GameTestHelper helper, Player player, List<Component> told, long day, long now,
                                      String key) {
        told.clear();
        Orders.ask(player, day, now);
        helper.assertTrue(keys(told).equals(List.of("message.bleach.order." + key)), "asked on day " + day + " at " + now
                + " the pager says " + keys(told) + ", not " + key + ", with " + Gotei.record(SoulLogic.get(player)));
    }

    /**
     * A member takes three orders a day and never one kind twice running. One given up is spent, and a new day brings three
     * more. A server that gives none a day says so.
     */
    @GameTest(template = "empty")
    public static void theDaysOrdersRunOut(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Player player = member(helper, 9, told);
        SoulData soul = SoulLogic.get(player);
        String last = "";
        long now = 0L;
        for (long day = 7L; day < 9L; day++) {
            for (int order = 0; order < 3; order++, now += 100L) {
                assertAnswers(helper, player, told, day, now, "taken");
                String kind = Gotei.record(soul).order().kind();
                helper.assertTrue(!kind.equals(last), "on day " + day + " " + kind + " came twice running");
                last = kind;
                assertAnswers(helper, player, told, day, now + 10L, "running");
                if (order == 1) {
                    assertAnswers(helper, player, told, day, now + 40L, "given_up");
                } else {
                    Orders.finish(player, soul);
                }
            }
            assertAnswers(helper, player, told, day, now, "day_spent");
        }
        KidoTests.withConfig(BleachConfig.ORDERS_A_DAY, 0, () -> assertAnswers(helper, player, told, 9L, 0L, "off"));
        helper.succeed();
    }

    /**
     * Asking again within three seconds of hearing how an order stands gives it up. A key held down, which asks every 12
     * ticks, never does, nor does asking later, or about a new order when it was the last one that was heard of. Nor does a
     * key still held once an order is given up take the next.
     */
    @GameTest(template = "empty")
    public static void askingAgainGivesItUp(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Player player = member(helper, 9, told);
        assertAnswers(helper, player, told, 1L, 100L, "taken");
        for (long now = 112L; now < 200L; now += 12L) {
            assertAnswers(helper, player, told, 1L, now, "running");
        }
        // The last of those was at 196.
        assertAnswers(helper, player, told, 1L, 257L, "running");
        assertAnswers(helper, player, told, 1L, 317L, "given_up");
        told.clear();
        for (long now = 329L; now < 360L; now += 12L) {
            Orders.ask(player, 1L, now);
        }
        helper.assertTrue(told.isEmpty() && Gotei.record(SoulLogic.get(player)).takenOn(1L) == 1,
                "the key that gave an order up, still held, is told " + keys(told));
        // The last of those was at 353.
        assertAnswers(helper, player, told, 1L, 373L, "taken");
        assertAnswers(helper, player, told, 1L, 383L, "running");
        Orders.finish(player, SoulLogic.get(player));
        assertAnswers(helper, player, told, 1L, 393L, "taken");
        assertAnswers(helper, player, told, 1L, 413L, "running");
        assertAnswers(helper, player, told, 1L, 433L, "given_up");
        helper.succeed();
    }

    /**
     * Used while sneaking, the pager gives a member an order, and tells one whose power is lent away, a soul in no division
     * and anyone while the ranks are off why there is none. To a Human it is static, and used without sneaking it is what it
     * was.
     */
    @GameTest(template = "empty")
    public static void thePagerAnswersWhoeverAsks(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Player member = member(helper, 9, told), lender = member(helper, 9, told), stranger = member(helper, 9, told);
        ShinigamiLogic.lend(SoulLogic.get(lender), helper.getLevel().getGameTime());
        Gotei.setRecord(SoulLogic.get(stranger), ShinigamiProgress.Gotei.NONE);
        Player human = NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.HUMAN, 20.0F,
                stranger.position(), told);
        String order = "message.bleach.order.";
        helper.assertFalse(press(member, told, false).startsWith(order), "the pager gave an order unasked");
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false, () -> assertPress(helper, member, told, order + "off"));
        assertPress(helper, member, told, order + "taken");
        assertPress(helper, lender, told, order + "asleep");
        assertPress(helper, stranger, told, order + "no_division");
        assertPress(helper, human, told, "message.bleach.denreishinki.static");
        helper.succeed();
    }

    private static void assertPress(GameTestHelper helper, Player player, List<Component> told, String key) {
        String said = press(player, told, true);
        helper.assertTrue(said.equals(key), "a sneaking press said " + said + ", not " + key);
    }

    /** Uses a pager in this player's hand, sneaking or not, and gives the keys of what it says. */
    private static String press(Player player, List<Component> told, boolean sneaks) {
        told.clear();
        player.setShiftKeyDown(sneaks);
        HollowTests.arm(player, ModItems.DENREISHINKI.get());
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        return String.join(", ", keys(told));
    }

    /**
     * Any division's officer hands a member that has no pager one, and only one, but none to a Shinigami of no division. A
     * real player's sneaking press on it gives an order of that day's, and a second at once does nothing.
     */
    @GameTest(template = "empty")
    public static void anOfficerHandsAMemberItsPager(GameTestHelper helper) {
        SoulData soul = GoteiTests.member(ShinigamiProgress.Gotei.NONE);
        ServerPlayer player = GoteiTests.join(helper, soul, "bleach_order_pager");
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), new Vec3(1.5, 1.0, 0.5));
        officer.setDivision(Division.SECOND);
        try {
            officer.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getInventory().isEmpty(), "he handed something to a soul in no division");
            Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9));
            officer.interact(player, InteractionHand.MAIN_HAND);
            officer.interact(player, InteractionHand.MAIN_HAND);
        } finally {
            officer.discard();
        }
        ItemStack pager = player.getMainHandItem();
        helper.assertTrue(pager.is(ModItems.DENREISHINKI.get())
                        && player.getInventory().countItem(ModItems.DENREISHINKI.get()) == 1,
                "a member that has no pager was handed " + player.getInventory().items);
        player.setShiftKeyDown(true);
        player.gameMode.useItem(player, helper.getLevel(), pager, InteractionHand.MAIN_HAND);
        player.gameMode.useItem(player, helper.getLevel(), pager, InteractionHand.MAIN_HAND);
        long day = KidoLogic.lessonDay(helper.getLevel().getGameTime(), helper.getLevel().getDayTime());
        helper.assertTrue(Gotei.record(soul).takenOn(day) == 1
                        && DutyTests.said(player, "message.bleach.order.taken").size() == 1
                        && !keys(TestPlayers.actionBar(player)).contains("message.bleach.order.running"),
                "two presses at once said " + keys(TestPlayers.chat(player)) + " and " + keys(TestPlayers.actionBar(player)));
        helper.succeed();
    }

    // ---- What an order brings ----

    /**
     * A hunt opens a tear near its member the first time it is looked at, with Hollows in it and never a Menos, though every
     * natural tear for so strong a soul would bring one, and the next a minute later, though no natural one could come yet.
     */
    @GameTest(template = "field", batch = "order_hollows", timeoutTicks = TIMEOUT)
    public static void anOrderBringsItsHollows(GameTestHelper helper) {
        whatAnOrderBrings(helper, Orders.Kind.HUNT, Orders.Deed.FELLED, ModEntities.SPIDER_HOLLOW.get(), 4);
    }

    /** An order for Konsō does the same with Pluses, one at a time, and its member's Denreishinki says where each is. */
    @GameTest(template = "field", batch = "order_pluses", timeoutTicks = TIMEOUT)
    public static void anOrderBringsItsPluses(GameTestHelper helper) {
        whatAnOrderBrings(helper, Orders.Kind.KONSO, Orders.Deed.SENT_ON, ModEntities.PLUS.get(), 3);
    }

    /**
     * An order for a marked Hollow brings one of double health, under its own name, which is saved with it. No other counts,
     * nor another's marked one. While it lives, however far off, no more come. Slain by another it is called again.
     */
    @GameTest(template = "field", batch = "order_marked", timeoutTicks = TIMEOUT)
    public static void theMarkedOneIsTheOneThatCounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A second between two tears, so that both can have opened long enough ago to drop what they hold.
        onHeldGround(helper, player -> ShriekerComingTests.inPlay(level, () -> KidoTests.withConfig(
                BleachConfig.ORDER_TEAR_SECONDS, 1, () -> {
            Orders.give(player, SoulLogic.get(player), Orders.Kind.MARKED);
            Order order = Gotei.record(SoulLogic.get(player)).order();
            long then = level.getGameTime() - GargantaRift.DROP_AGE;
            Hollow marked = assertBringsMarked(helper, player, order, then - 20L);
            marked.setPos(player.position().add(FAR, 0.0, 0.0));
            assertBringsNothing(helper, player, then, "with its marked Hollow about");

            Hollow other = another(marked), plain = another(marked);
            other.markFor(player.getUUID(), order.state() + 1, marked.getCustomName());
            CompoundTag bare = plain.saveWithoutId(new CompoundTag());
            assertFells(helper, player, other, order, 0);
            other.markFor(UUID.randomUUID(), order.state(), marked.getCustomName());
            assertFells(helper, player, other, order, 0);
            other.markFor(player.getUUID(), order.state(), marked.getCustomName());
            other.load(bare);
            assertFells(helper, player, other, order, 0);

            assertFells(helper, member(helper, 9, new ArrayList<>()), marked, Order.NONE, 0);
            marked.setHealth(0.0F);
            Hollow again = assertBringsMarked(helper, player, order, then);
            Hollow loaded = another(again);
            loaded.load(again.saveWithoutId(new CompoundTag()));
            helper.assertTrue(again.getType() == marked.getType() && again.getCustomName().equals(marked.getCustomName())
                    && loaded.getCustomName().equals(marked.getCustomName()) && loaded.getHealth() == again.getHealth(),
                    "after " + marked + " came " + again + ", loaded as " + loaded);
            assertFells(helper, player, loaded, Order.NONE, 1);
        })));
    }

    /** Another Hollow of this one's kind and size, made but not in the world. */
    private static Hollow another(Hollow hollow) {
        Hollow made = (Hollow) hollow.getType().create(hollow.level());
        made.applySpawnStats(hollow.level().getDifficulty(), (float) hollow.getAttributeBaseValue(Attributes.SCALE));
        return made;
    }

    /** Asserts that this member's order brings its marked Hollow alone, named and of double health; gives it, dropped. */
    private static Hollow assertBringsMarked(GameTestHelper helper, ServerPlayer player, Order order, long now) {
        GargantaRift tear = assertCalls(helper, player, now).get(0);
        helper.assertTrue(tear.pending().isEmpty(), "with a marked Hollow come " + tear.pending());
        // It opened long enough ago to drop what it holds at once.
        tear.tick();
        tear.discard();
        List<Hollow> come = helper.getLevel().getEntitiesOfClass(Hollow.class, player.getBoundingBox().inflate(REACH),
                hollow -> hollow.isAlive() && player.getUUID().equals(hollow.drawer()));
        helper.assertTrue(come.size() == 1 && come.get(0).isMarkedFor(player.getUUID(), order.state()),
                "for " + order + " came " + come);
        Hollow marked = come.get(0);
        float plain = another(marked).getMaxHealth();
        helper.assertTrue(marked.isCustomNameVisible() && Math.abs(marked.getMaxHealth() - 2.0F * plain) < 0.01F
                && marked.getHealth() == marked.getMaxHealth(), marked + " has " + marked.getHealth() + " of "
                + marked.getMaxHealth() + " health, where another its size has " + plain);
        return marked;
    }

    /**
     * An order for a Menos brings one at once and no pack: a Gillian to the Sixth Seat, whatever the server's share of
     * Adjuchas, and to the Fifth by that share. It waits while the server has no room for one, or another is near.
     */
    @GameTest(template = "field", batch = "order_menos", timeoutTicks = TIMEOUT)
    public static void anOrderBringsItsMenos(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        onHeldGround(helper, player -> ShriekerComingTests.inPlay(level, () -> KidoTests.withConfig(
                BleachConfig.MENOS_ADJUCHAS_SHARE, 1.0, () -> KidoTests.withConfig(BleachConfig.MENOS_MAX_ALIVE, 32, () -> {
                    SoulData soul = SoulLogic.get(player);
                    long now = level.getGameTime();
                    Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 6));
                    Orders.give(player, soul, Orders.Kind.MENOS);
                    KidoTests.withConfig(BleachConfig.MENOS_MAX_ALIVE, 0,
                            () -> assertBringsNothing(helper, player, now, "with no room for a Menos"));
                    // Whatever other tests have about, but for the one it brings.
                    KidoTests.withConfig(BleachConfig.MENOS_SPACING, 0, () -> assertCalls(helper, player, now));
                    List<Menos> come = level.getEntitiesOfClass(Menos.class, player.getBoundingBox().inflate(REACH),
                            menos -> player.getUUID().equals(menos.drawer()));
                    helper.assertTrue(come.size() == 1 && come.get(0).kind() == HollowKind.GILLIAN,
                            "to the Sixth Seat came " + come);
                    assertBringsNothing(helper, player, now + WAIT, "with its Menos near");

                    clearAway(player);
                    Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 5));
                    Orders.give(player, soul, Orders.Kind.MENOS);
                    KidoTests.withConfig(BleachConfig.MENOS_SPACING, 0, () -> {
                        List<HollowKind> pending = assertCalls(helper, player, now + WAIT).get(0).pending();
                        helper.assertTrue(pending.equals(List.of(HollowKind.ADJUCHAS)), "to the Fifth Seat come " + pending);
                    });
                }))));
    }

    /**
     * Asserts all that keeps an order of this kind from bringing anything, one after another, then what it brings when
     * nothing does.
     *
     * @param asked what the order asks for
     * @param cap   how many of those may be about before no more come
     */
    private static void whatAnOrderBrings(GameTestHelper helper, Orders.Kind kind, Orders.Deed deed,
                                          EntityType<? extends Mob> asked, int cap) {
        ServerLevel level = helper.getLevel();
        onHeldGround(helper, player -> {
            long now = level.getGameTime();
            Orders.give(player, SoulLogic.get(player), kind);
            // As the test server is.
            assertBringsNothing(helper, player, now, "with mob spawning off");
            // Every natural tear for this soul would bring a Menos, and no Quincy follows an order's.
            ShriekerComingTests.inPlay(level, () -> KidoTests.withConfig(BleachConfig.MENOS_ARRIVAL_SHARE, 1.0,
                    () -> KidoTests.withConfig(BleachConfig.HUNTER_ENABLED, false, () -> {
                        assertKeptAway(helper, player, kind, now);
                        Mob last = assertEnoughAbout(helper, player, deed, asked, cap, now);
                        assertBrings(helper, player, kind, now);
                        clearAway(player, last);
                        assertBringsNothing(helper, player, now + WAIT - 1L, "before the wait was over");
                        assertBrings(helper, player, kind, now + WAIT);
                    })));
        });
    }

    /**
     * Runs this for a joined member in the Ninth Seat, strong and with a pager, and passes. All of it in the one tick after
     * the ground about is shown to tick, as it changes the server's settings, and once the world is a few seconds old.
     */
    static void onHeldGround(GameTestHelper helper, Consumer<ServerPlayer> body) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 8.5));
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 800.0F);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(Division.SIXTH, 9));
        player.setData(SoulAttachments.SOUL, soul);
        player.getInventory().add(new ItemStack(ModItems.DENREISHINKI.get()));
        Vec3 start = player.position();
        List<ChunkPos> forced = HollowBaitTests.forceAround(level, start, REACH);
        Runnable clear = () -> {
            clearAway(player);
            forced.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
            forced.clear();
        };
        helper.runAtTickTime(TIMEOUT - 10, () -> {
            clear.run();
            helper.fail("the ground around the member never started ticking in time");
        });
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper,
                        HollowBaitTests.allTicking(level, start, REACH) && level.getGameTime() > 60L,
                        "the ground around the member never started ticking"))
                .thenExecute(HollowBaitTests.orClear(() -> {
                    clearAway(player);
                    body.accept(player);
                    clear.run();
                }, clear))
                .thenSucceed();
    }

    /** Asserts that an order brings nothing for as long as the member, the world or the server is not as it asks. */
    private static void assertKeptAway(GameTestHelper helper, ServerPlayer player, Orders.Kind kind, long now) {
        SoulData soul = SoulLogic.get(player);
        ServerLevel level = helper.getLevel();
        Orders.drop(soul);
        assertBringsNothing(helper, player, now, "with no order out");
        Orders.give(player, soul, kind);
        KidoTests.withConfig(BleachConfig.ORDER_TEAR_SECONDS, 0,
                () -> assertBringsNothing(helper, player, now, "with order_tear_seconds at 0"));
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false,
                () -> assertBringsNothing(helper, player, now, "with the ranks off"));
        ShinigamiProgress own = soul.shinigami();
        soul.setShinigami(own.withPowerLentUntil(now + 100L));
        assertBringsNothing(helper, player, now, "while the member's power is lent away");
        soul.setShinigami(own);
        player.setGameMode(GameType.CREATIVE);
        assertBringsNothing(helper, player, now, "in creative");
        player.setGameMode(GameType.SURVIVAL);
        try {
            player.setServerLevel(player.server.getLevel(BleachWorlds.SOUL_SOCIETY));
            assertBringsNothing(helper, player, now, "in the Soul Society", "human_world");
        } finally {
            player.setServerLevel(level);
        }
        Vec3 at = player.position();
        player.setPos(at.add(0.0, 60.0, 0.0));
        assertBringsNothing(helper, player, now, "high in the air", "open_ground");
        assertBringsNothing(helper, player, now + WAIT - 1L, "still up there, within the minute");
        assertBringsNothing(helper, player, now + WAIT, "still up there, a minute on", "open_ground");
        player.setPos(at);
    }

    /**
     * Asserts that an order brings nothing with as many about as the cap allows, though none of them is near, nor with one
     * near when it asks for one more only. Leaves that one, no longer near.
     */
    private static Mob assertEnoughAbout(GameTestHelper helper, ServerPlayer player, Orders.Deed deed,
                                         EntityType<? extends Mob> asked, int cap, long now) {
        List<Mob> about = new ArrayList<>();
        for (int i = 0; i < cap; i++) {
            about.add(helper.spawn(asked, new Vec3(8.5 + FAR, 2.0, 8.5)));
        }
        assertBringsNothing(helper, player, now, "with " + cap + " about");
        Mob last = about.remove(0);
        QuincyArtsTests.discardAll(about);
        Orders.deed(player, deed, Gotei.record(SoulLogic.get(player)).order().need() - 1);
        Vec3 far = last.position();
        last.setPos(player.position().add(3.0, 0.0, 0.0));
        assertBringsNothing(helper, player, now, "with the last one it asks for near");
        last.setPos(far);
        return last;
    }

    /** Asserts that this member's order brings nothing now, and that the member is told this of it, or nothing. */
    private static void assertBringsNothing(GameTestHelper helper, ServerPlayer player, long now, String when,
                                            String... told) {
        int before = TestPlayers.actionBar(player).size();
        boolean came = Orders.call(player, SoulLogic.get(player), now);
        List<String> said = keys(TestPlayers.actionBar(player)).stream().skip(before).toList();
        helper.assertTrue(!came && said.equals(Stream.of(told).map(key -> "message.bleach.order." + key).toList()),
                "an order " + when + (came ? " brought something" : " brought nothing") + " and said " + said);
    }

    /**
     * Asserts that this member's order brings it something now, in a few tries as open ground is sought at random. Gives its
     * tear, one at most, which starts the natural ones' wait over.
     */
    private static List<GargantaRift> assertCalls(GameTestHelper helper, ServerPlayer player, long now) {
        SoulData soul = SoulLogic.get(player);
        boolean came = false;
        for (int i = 0; i < 5 && !came; i++) {
            came = Orders.call(player, soul, now);
        }
        helper.assertTrue(came, "an order brought nothing at " + now + ", saying " + keys(TestPlayers.actionBar(player)));
        List<GargantaRift> tears = BossLedgerTests.riftsFor(player.server, player);
        helper.assertTrue(tears.isEmpty() || tears.size() == 1 && soul.hunt().lastArrivalAt() == now, "at " + now + " came "
                + tears + ", which left the natural ones' wait at " + soul.hunt().lastArrivalAt());
        return tears;
    }

    /** Asserts that this member's hunt or order for Konsō brings it just that now. */
    private static void assertBrings(GameTestHelper helper, ServerPlayer player, Orders.Kind kind, long now) {
        List<GargantaRift> tears = assertCalls(helper, player, now);
        List<PlusSpirit> pluses = helper.getLevel().getEntitiesOfClass(PlusSpirit.class,
                player.getBoundingBox().inflate(REACH), PlusSpirit::isAmbient);
        if (kind == Orders.Kind.HUNT) {
            helper.assertTrue(pluses.isEmpty() && tears.size() == 1 && !tears.get(0).pending().isEmpty()
                            && tears.get(0).pending().stream().noneMatch(HollowKind::isMenos),
                    "a hunt brought " + pluses + " and " + tears.stream().map(GargantaRift::pending).toList());
            return;
        }
        helper.assertTrue(tears.isEmpty() && pluses.size() == 1, "an order for Konsō brought " + pluses + " and " + tears);
        Vec3 way = pluses.get(0).position().subtract(player.position());
        List<Component> bar = TestPlayers.actionBar(player);
        Component expected = Component.translatable("message.bleach.denreishinki.plus",
                Component.translatable(ShinigamiLogic.compassKey(way.x, way.z)),
                ShinigamiLogic.roundedDistance(way.horizontalDistance(), 5L));
        helper.assertTrue(bar.get(bar.size() - 1).equals(expected), "a Plus came at " + way + " and the pager says "
                + bar.get(bar.size() - 1));
    }

    /** Takes away every tear, Hollow and Plus about this player, those other tests left too, but these. */
    static void clearAway(ServerPlayer player, Entity... but) {
        QuincyArtsTests.discardAll(player.serverLevel().getEntitiesOfClass(Entity.class,
                player.getBoundingBox().inflate(80.0), entity -> (entity instanceof GargantaRift || entity instanceof Hollow
                        || entity instanceof PlusSpirit) && !List.of(but).contains(entity)));
    }
}
