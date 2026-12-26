package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.SpiderHollow;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.network.KidoKeyPayload;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.Duty;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.JinzenLogic;
import io.github.masteryoga1.bleach.soul.KidoEvents;
import io.github.masteryoga1.bleach.soul.KidoHeal;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.MaskFragments;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the divisions' duties: which falls of a Hollow each counts, and what those count that ask for none, how often
 * one comes, what a joined member's own deeds bring it, and when it is sent Hollows for one. {@link OrderTests} has what
 * every order shares.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DutyOfDivisionTests {
    /** High over every test about, so that nobody of theirs stands near the Hollow that falls. */
    private static final Vec3 ALOFT = new Vec3(1.5, 140.0, 1.5);

    private DutyOfDivisionTests() {
    }

    /**
     * One table of falls, each with every duty it counts for and no other: by hand, by a blade in each of its forms, by Kidō
     * and by every art there is, from before and from behind, hurt or not, by day and by night, alone and in company.
     */
    @GameTest(template = "empty")
    public static void eachDivisionJudgesAFall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Hollow hollow = ModEntities.SPIDER_HOLLOW.get().create(level);
        hollow.setPos(helper.absoluteVec(ALOFT));
        hollow.yBodyRot = 0.0F;
        Vec3 before = hollow.position().add(0.0, 0.0, 2.0);
        Player member = NamedEspadaSupport.soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, 200.0F, before,
                new ArrayList<>());
        DamageSource swing = level.damageSources().playerAttack(member);
        long hurt = level.getGameTime();
        helper.assertTrue(member.hurt(level.damageSources().magic(), 1.0F), "nothing hurt the member");

        // A blow from before by day, not ten seconds after that hurt, with nobody near: each fall below differs in one thing.
        Duty.Fall plain = new Duty.Fall(member, hollow, swing, false, hurt + 199L);
        assertCounts(helper, "to a bare hand", plain, Duty.SECOND);
        HollowTests.arm(member, Items.IRON_SWORD);
        assertCounts(helper, "to an iron sword", plain);
        member.setPos(hollow.position().add(0.0, 0.0, -2.0));
        assertCounts(helper, "to one from behind", plain, Duty.SECOND);
        member.setPos(before);
        assertCounts(helper, "to a member long unhurt", new Duty.Fall(member, hollow, swing, false, hurt + 200L), Duty.THIRD);
        assertCounts(helper, "by night", new Duty.Fall(member, hollow, swing, true, hurt + 199L), Duty.TENTH);
        Hollow there = ModEntities.SPIDER_HOLLOW.get().create(LasNochesTests.hueco(helper));
        there.setPos(hollow.position());
        there.yBodyRot = 0.0F;
        assertCounts(helper, "in Hueco Mundo", new Duty.Fall(member, there, swing, true, hurt + 199L));

        assertBlade(helper, plain, "nameless", ZanpakutoTests.asauchi(), Duty.SIXTH, Duty.ELEVENTH);
        ItemStack sealing = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU).getMainHandItem();
        assertBlade(helper, plain, "sealed", sealing, Duty.SIXTH, Duty.ELEVENTH);
        ItemStack constant = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU).getMainHandItem();
        for (ZanpakutoStage stage : List.of(ZanpakutoStage.SHIKAI, ZanpakutoStage.BANKAI)) {
            ZanpakutoItem.setStage(sealing, ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZABIMARU), stage);
            assertBlade(helper, plain, "in " + stage, sealing, Duty.ELEVENTH);
            ZanpakutoItem.setStage(constant, ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZANGETSU), stage);
            assertBlade(helper, plain, "constant, in " + stage, constant,
                    stage == ZanpakutoStage.SHIKAI ? new Duty[] {Duty.SIXTH, Duty.ELEVENTH} : new Duty[] {Duty.ELEVENTH});
        }

        // With a sealed blade in hand and with none, as either would count for a blow of its own.
        List<Holder<DamageType>> arts = new ArrayList<>();
        level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getTagOrEmpty(BleachTags.PURIFIES).forEach(arts::add);
        helper.assertTrue(arts.size() > 9, "the arts that purify are " + arts);
        arts.add(type(level, "cero"));
        for (Item held : List.of(ModItems.ASAUCHI.get(), Items.AIR)) {
            HollowTests.arm(member, held);
            for (Holder<DamageType> art : arts) {
                assertCounts(helper, "to " + art, new Duty.Fall(member, hollow, new DamageSource(art, member), false,
                        hurt + 199L));
            }
            assertCounts(helper, "to a Kidō", new Duty.Fall(member, hollow, new DamageSource(type(level, "hado"), member),
                    false, hurt + 199L), Duty.FIFTH);
        }

        HollowTests.arm(member, Items.IRON_SWORD);
        Entity villager = helper.spawn(EntityType.VILLAGER, ALOFT);
        assertNear(helper, plain, villager, 15.0, Duty.SEVENTH);
        assertNear(helper, plain, villager, 17.0);
        villager.discard();
        PlusSpirit plus = helper.spawn(ModEntities.PLUS.get(), ALOFT);
        assertNear(helper, plain, plus, 15.0, Duty.SEVENTH);
        plus.startDeparture(PlusSpirit.RISING);
        assertNear(helper, plain, plus, 15.0);
        plus.discard();
        ServerPlayer other = TestPlayers.join(helper, GameType.SURVIVAL, ALOFT.add(0.0, 2.0, 0.0));
        assertCounts(helper, "beside another player", plain, Duty.SEVENTH);
        HollowTests.arm(other, Items.IRON_SWORD);
        assertCounts(helper, "to that one, never hurt", new Duty.Fall(other, hollow, swing, false, hurt), Duty.THIRD);
        other.setGameMode(GameType.SPECTATOR);
        assertCounts(helper, "beside a spectator", plain);
        helper.succeed();
    }

    private static Holder<DamageType> type(ServerLevel level, String id) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id(id)));
    }

    /** Asserts that a Hollow that fell so counts for just these duties, in the order of their divisions. */
    private static void assertCounts(GameTestHelper helper, String how, Duty.Fall fall, Duty... duties) {
        List<Duty> counts = Stream.of(Duty.values()).filter(duty -> duty.judge(fall)).toList();
        helper.assertTrue(counts.equals(List.of(duties)), "a Hollow that falls " + how + " counts for " + counts + ", not "
                + List.of(duties));
    }

    /** The same of this fall with this blade in the member's hand. */
    private static void assertBlade(GameTestHelper helper, Duty.Fall fall, String form, ItemStack blade, Duty... duties) {
        fall.member().setItemInHand(InteractionHand.MAIN_HAND, blade);
        assertCounts(helper, "to a blade that is " + form, fall, duties);
    }

    /** The same of this fall with this one so many blocks above the Hollow, and so in the same chunk. */
    private static void assertNear(GameTestHelper helper, Duty.Fall fall, Entity one, double off, Duty... duties) {
        one.setPos(fall.hollow().position().add(0.0, off, 0.0));
        assertCounts(helper, off + " blocks from " + one, fall, duties);
    }

    /**
     * A member's first order is its division's duty, and so is every second one after it, whether the last was done or taken
     * back. Those between are never of one kind twice running. The Fourth's comes once a member can cast Kaidō, and the
     * Tenth's, while the clock is stopped by day, once a night can.
     */
    @GameTest(template = "empty")
    public static void theDutyComesEverySecondTime(GameTestHelper helper) {
        assertTakes(helper, Division.FIRST, Orders.Deed.SPOKEN, 2, Stat.ZANJUTSU);
        assertTakes(helper, Division.SECOND, Orders.Deed.FELLED, 3, Stat.HAKUDA);
        assertTakes(helper, Division.THIRD, Orders.Deed.FELLED, 3, Stat.ZANJUTSU);
        assertTakes(helper, Division.FOURTH, Orders.Deed.MENDED, 40, Stat.KIDO);
        assertTakes(helper, Division.FIFTH, Orders.Deed.FELLED, 3, Stat.KIDO);
        assertTakes(helper, Division.SIXTH, Orders.Deed.FELLED, 3, Stat.ZANJUTSU);
        assertTakes(helper, Division.SEVENTH, Orders.Deed.FELLED, 3, Stat.HAKUDA);
        assertTakes(helper, Division.EIGHTH, Orders.Deed.RESTED, 1, Stat.ZANJUTSU);
        assertTakes(helper, Division.NINTH, Orders.Deed.GATE, 4, Stat.HOHO);
        assertTakes(helper, Division.TENTH, Orders.Deed.FELLED, 3, Stat.ZANJUTSU);
        assertTakes(helper, Division.ELEVENTH, Orders.Deed.FELLED, 4, Stat.ZANJUTSU);
        assertTakes(helper, Division.TWELFTH, Orders.Deed.CRACKED, 3, Stat.KIDO);
        assertTakes(helper, Division.THIRTEENTH, Orders.Deed.SENT_ON, 4, Stat.HOHO);

        Player novice = member(helper, Division.FOURTH, new ArrayList<>());
        SoulData unread = SoulLogic.get(novice);
        for (int kido : new int[] {2, 3}) {
            unread.setLevel(Stat.KIDO, kido);
            Orders.ask(novice, kido, kido * 100L);
            helper.assertTrue(Gotei.record(unread).order().kind().equals("duty_fourth") == (kido == 3),
                    "at Kidō " + kido + " a member of the Fourth has " + Gotei.record(unread));
            Orders.drop(unread);
        }

        ServerLevel level = helper.getLevel();
        Player player = member(helper, Division.TENTH, new ArrayList<>());
        SoulData soul = SoulLogic.get(player);
        GameRules.BooleanValue clock = level.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean was = clock.get();
        try {
            clock.set(false, level.getServer());
            Orders.ask(player, 1L, 100L);
            boolean given = Gotei.record(soul).order().kind().equals("duty_tenth");
            helper.assertTrue(given == level.isNight(), "with the clock stopped the Tenth's " + Gotei.record(soul));
            Orders.drop(soul);
            clock.set(true, level.getServer());
            Orders.ask(player, 2L, 200L);
            // The next one, whichever hour this runs at: its duty at last, or the one after it.
            helper.assertTrue(given != Gotei.record(soul).order().kind().equals("duty_tenth"),
                    "with the clock running the Tenth's " + Gotei.record(soul));
        } finally {
            clock.set(was, level.getServer());
        }
        helper.succeed();
    }

    /** A new mock member of this division, with no seat, which keeps what it is told. */
    private static Player member(GameTestHelper helper, Division division, List<Component> told) {
        Player player = NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 200.0F,
                helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)), told);
        Gotei.setRecord(SoulLogic.get(player), ShinigamiProgress.Gotei.NONE.at(division, 0));
        return player;
    }

    /**
     * Has a new member of this division, at Kidō 3, take an order on each of eight days, and asserts what each is: this many
     * of its duty's deeds, and the art that trains. A duty's whole rule comes with it.
     */
    private static void assertTakes(GameTestHelper helper, Division division, Orders.Deed deed, int need, Stat art) {
        List<Component> told = new ArrayList<>();
        Player player = member(helper, division, told);
        SoulData soul = SoulLogic.get(player);
        soul.setLevel(Stat.KIDO, 3);
        String id = "duty_" + division.getSerializedName(), common = "";
        for (int day = 0; day < 8; day++) {
            told.clear();
            Orders.ask(player, day, day * 100L);
            Order order = Gotei.record(soul).order();
            String said = told.get(0).getString();
            if (day % 2 == 0) {
                String rule = Component.translatable("order.bleach." + id + ".rule").getString();
                helper.assertTrue(order.equals(new Order(id, need, 0, 0)) && told.size() == 1 && said.endsWith(rule),
                        "on day " + day + " a member of " + division + " takes " + order + ", told " + said);
            } else {
                // With no seat there are the hunt and Konsō alone, so each comes after the other.
                helper.assertTrue(List.of("hunt", "konso").contains(order.kind()) && !order.kind().equals(common),
                        "on day " + day + " a member of " + division + " takes " + order + " after " + common);
                common = order.kind();
            }
            helper.assertFalse(said.contains("bleach."), "an order has no words: " + said);
            if (day == 0) {
                helper.assertTrue(Duty.of(division).deed() == deed, division + "'s duty is another deed's");
                int level = soul.level(art), xp = soul.xp(art);
                Orders.finish(player, soul);
                helper.assertTrue(soul.level(art) > level || soul.xp(art) > xp, division + "'s duty left " + art
                        + " as it was");
            } else {
                Orders.drop(soul);
            }
        }
    }

    /**
     * A joined member's own deeds reach its duty by the real door. For the Fifth a Hollow counts that a Kidō brings down, but
     * not one that the sword brings down, which it is told of once, nor one that dies of a fall. The Sixth, the Tenth and the
     * Thirteenth count by their own rules. While the ranks are off nothing is said.
     */
    @GameTest(template = "field")
    public static void aRealFallReachesItsDuty(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 8.5));
        SoulData soul = KidoTests.shinigami(400.0F, 3);
        player.setData(SoulAttachments.SOUL, soul);
        Consumer<SpiderHollow> sword = hollow -> hollow.hurt(level.damageSources().playerAttack(player), 1000.0F);
        HollowTests.arm(player, ModItems.ASAUCHI.get());

        giveDuty(helper, player, Division.FIFTH);
        KidoTests.withConfig(BleachConfig.GOTEI_ENABLED, false,
                () -> assertFells(helper, player, "with the ranks off", sword, 0, 0));
        assertFells(helper, player, "by the sword", sword, 0, 1);
        assertFells(helper, player, "by the sword again", sword, 0, 1);
        assertFells(helper, player, "by Byakurai", hollow -> {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, hollow.getBoundingBox().getCenter());
            KidoLogic.Refusal refusal = KidoEvents.cast(player, KidoTests.spells(helper).get(KidoSpell.BYAKURAI),
                    KidoLogic.Form.NAME, level.getGameTime(), 1.0);
            helper.assertTrue(refusal == null, "Byakurai was refused: " + refusal);
        }, 1, 1);
        assertFells(helper, player, "by a fall", hollow -> hollow.hurt(level.damageSources().fall(), 1000.0F), 1, 1);

        giveDuty(helper, player, Division.SIXTH);
        assertFells(helper, player, "by a sealed sword", sword, 1, 1);
        HollowTests.arm(player, Items.IRON_SWORD);
        assertFells(helper, player, "by an iron one", sword, 1, 2);
        giveDuty(helper, player, Division.TENTH);
        int night = level.isNight() ? 1 : 0;
        assertFells(helper, player, "at this hour", sword, night, 3 - night);
        giveDuty(helper, player, Division.THIRTEENTH);
        assertFells(helper, player, "for the Thirteenth", sword, 0, 3 - night);
        ShinigamiEvents.konsoPlus(player, HollowPlayerTests.placed(helper, ModEntities.PLUS.get(), 4, 8));
        helper.assertTrue(Gotei.record(soul).order().done() == 1, "a Plus sent on left " + Gotei.record(soul));
        helper.succeed();
    }

    /**
     * The duties that ask for no Hollow's fall, deed by deed. The First's: the same officer twice counts once, one's own not
     * at all, and it trains the weakest art. The Fourth's: whoever was struck last counts nothing, nor does a body at full
     * health, oneself by half, and half a point is kept for the next. The Eighth's: three minutes, for which the world inside
     * stays open past its two, and no roof; a sitting broken off counts nothing towards the next. The Ninth's: a gate twice
     * once, from either side and from above, and in no other world. The Twelfth's: a mask twice once, and no practice
     * Hollow's.
     */
    @GameTest(template = "empty")
    public static void wordHealthRestAndRounds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(), seireitei = SiteTests.soul(helper);
        long now = level.getGameTime();
        ServerPlayer envoy = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(0.5, 1.0, 1.5));
        SoulData unschooled = KidoTests.shinigami(200.0F, 1);
        unschooled.setLevel(Stat.ZANJUTSU, 1);
        unschooled.setLevel(Stat.HAKUDA, 1);
        envoy.setData(SoulAttachments.SOUL, unschooled);
        giveDuty(helper, envoy, Division.FIRST);
        DivisionOfficer officer = helper.spawn(ModEntities.DIVISION_OFFICER.get(), new Vec3(1.5, 1.0, 1.5));
        int[] spoken = {0, 1, 1, -1};
        List<Division> halls = List.of(Division.FIRST, Division.SECOND, Division.SECOND, Division.THIRTEENTH);
        for (int i = 0; i < spoken.length; i++) {
            officer.setDivision(halls.get(i));
            officer.interact(envoy, InteractionHand.MAIN_HAND);
            assertDone(helper, envoy, "a word with the officer of the " + halls.get(i), spoken[i]);
        }
        officer.discard();
        helper.assertTrue(unschooled.level(Stat.HOHO) == 1, "word carried left the weakest art as it was");

        Player healer = KidoTests.caster(helper, GameType.SURVIVAL, KidoTests.shinigami(600.0F, KidoHeal.SELF_LEVEL));
        healer.setPos(helper.absoluteVec(new Vec3(0.5, 1.0, 0.5)));
        Player patient = member(helper, Division.SIXTH, new ArrayList<>());
        giveDuty(helper, healer, Division.FOURTH);
        assertMends(helper, healer, patient, 10.0F, now, 4);
        healer.setLastHurtMob(patient);
        assertMends(helper, healer, patient, 10.0F, now + 20L, 4);
        assertMends(helper, healer, healer, 10.0F, now + 40L, 5);
        healer.setLastHurtMob(officer);
        assertMends(helper, healer, patient, 19.5F, now + 60L, 5);
        assertMends(helper, healer, patient, 20.0F, now + 80L, 5);
        assertMends(helper, healer, patient, 19.5F, now + 100L, 6);

        List<Component> told = new ArrayList<>();
        Player sitter = member(helper, Division.EIGHTH, told);
        giveDuty(helper, sitter, Division.EIGHTH);
        assertSits(helper, sitter, now, 3_599L, true, 0);
        assertSits(helper, sitter, now + 4_000L, 3_599L, true, 0);
        assertSits(helper, sitter, now + 8_000L, 3_600L, false, -1);
        assertSits(helper, sitter, now + 12_000L, 2_400L, false, -1);
        String shutIn = "message.bleach.order.open_sky";
        helper.assertFalse(OrderTests.keys(told).contains(shutIn), "under the open sky a member was told of a roof");
        // In the ground, where no light from above has ever come.
        sitter.setPos(sitter.getX(), level.getMinBuildHeight() + 1.0, sitter.getZ());
        giveDuty(helper, sitter, Division.EIGHTH);
        assertSits(helper, sitter, now + 16_000L, 3_600L, false, 0);
        helper.assertTrue(OrderTests.keys(told).contains(shutIn), "a member that sat down under a roof was told nothing");

        Player walker = NamedEspadaSupport.soul(seireitei, GameType.SURVIVAL, SoulState.SHINIGAMI, 200.0F, Vec3.ZERO, told);
        Player astray = member(helper, Division.NINTH, told);
        giveDuty(helper, walker, Division.NINTH);
        giveDuty(helper, astray, Division.NINTH);
        double[][] rounds = {{0.5, 0.5, 0}, {493.5, 0.5, 1}, {516.5, 0.5, 1}, {0.5, 541.5, 1}, {0.5, 539.5, 2},
                {-515.5, 0.5, 3}, {0.5, -515.5, -1}};
        for (double[] stop : rounds) {
            for (Player each : List.of(walker, astray)) {
                each.setPos(stop[0], stop[1] == -515.5 ? 200.0 : 72.0, stop[1]);
                Orders.rounds(each);
            }
            assertDone(helper, walker, "coming to " + walker.position(), (int) stop[2]);
            assertDone(helper, astray, "coming to the like place in the Human World", 0);
        }

        Player cracker = member(helper, Division.TWELFTH, told);
        giveDuty(helper, cracker, Division.TWELFTH);
        List<Hollow> masks = Stream.generate(() -> (Hollow) ModEntities.SPIDER_HOLLOW.get().create(level)).limit(4).toList();
        masks.get(1).makePractice(UUID.randomUUID(), now);
        int[] cracked = {1, 1, 1, 2, -1}, struck = {0, 0, 1, 2, 3};
        for (int i = 0; i < struck.length; i++) {
            MaskFragments.onFreshCrack(cracker, masks.get(struck[i]), now + i);
            assertDone(helper, cracker, "blow " + i + " to a mask", cracked[i]);
        }
        helper.succeed();
    }

    /** Asserts that this left a member's duty with so many done, or, for -1, finished and gone. */
    private static void assertDone(GameTestHelper helper, Player member, String after, int done) {
        ShinigamiProgress.Gotei record = Gotei.record(SoulLogic.get(member));
        helper.assertTrue(done < 0 ? record.order().equals(Order.NONE) && record.served() == 1
                : record.order().need() > 0 && record.order().done() == done, after + " left " + record + ", not " + done);
    }

    /** Has this healer give this one, itself or another, one pulse of Kaidō at this health, and asserts its duty then. */
    private static void assertMends(GameTestHelper helper, Player healer, Player patient, float health, long now, int done) {
        patient.setHealth(health);
        KidoLogic.Refusal refusal = KidoHeal.begin(healer, patient == healer ? null : patient,
                KidoTests.spells(helper).get(KidoSpell.KAIDO), now);
        helper.assertTrue(refusal == null, "Kaidō was refused: " + refusal);
        KidoEvents.onKey(healer, KidoKeyPayload.KidoKey.RELEASE, Optional.empty(), now + 1L);
        assertDone(helper, healer, "Kaidō that healed " + (patient == healer ? "itself" : "another") + " from " + health
                + " to " + patient.getHealth(), done);
    }

    /**
     * Has this member settle into Jinzen, sit so long after its world opened and get up. Asserts whether that world was
     * still open then, and its duty.
     */
    private static void assertSits(GameTestHelper helper, Player member, long now, long ticks, boolean open, int done) {
        SoulData soul = SoulLogic.get(member);
        ItemStack blade = ZanpakutoTests.asauchi();
        member.setOnGround(true);
        member.setShiftKeyDown(true);
        JinzenLogic.begin(member, soul, now);
        JinzenLogic.tick(member, soul, blade, 1, now);
        JinzenLogic.open(member, soul, now);
        JinzenLogic.tick(member, soul, blade, 100, now + ticks);
        BlockPos eyes = BlockPos.containing(member.getEyePosition());
        String sat = "a sitting of " + ticks + " ticks, the sky " + (member.level().canSeeSky(eyes) ? "open" : "shut out");
        helper.assertTrue((soul.jinzen() != null) == open, sat + ", " + (open ? "closed" : "left open") + " its world");
        assertDone(helper, member, sat, done);
        JinzenLogic.end(member, soul);
    }

    /** Puts this player in the Ninth Seat of that division with its duty out. */
    private static void giveDuty(GameTestHelper helper, Player player, Division division) {
        SoulData soul = SoulLogic.get(player);
        Gotei.setRecord(soul, ShinigamiProgress.Gotei.NONE.at(division, 9));
        helper.assertTrue(Orders.giveDuty(player, soul), division + " has no duty");
    }

    /**
     * Has a Spider Hollow brought down so, near death already. Asserts how many the member's duty counts then, and how often
     * the member has been told in all why a Hollow did not.
     */
    private static void assertFells(GameTestHelper helper, ServerPlayer player, String how, Consumer<SpiderHollow> blow,
                                    int done, int told) {
        SpiderHollow spider = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 4, 8);
        spider.setHealth(0.1F);
        blow.accept(spider);
        Order order = Gotei.record(SoulLogic.get(player)).order();
        int said = DutyTests.said(player, "message.bleach.order.not_so").size();
        helper.assertTrue(spider.isDeadOrDying() && order.done() == done && said == told, "a Hollow brought down " + how
                + " left " + order + ", not " + done + " done, with " + said + " told why not, not " + told);
        spider.discard();
    }

    /**
     * A duty brings its Hollows as a hunt does, at any hour, the Twelfth's too, but the Tenth's by night alone: by day it
     * says to wait. One that asks for no Hollow and no Plus brings none, and sends nobody back from Soul Society for them.
     */
    @GameTest(template = "field", batch = "order_duty", timeoutTicks = 400)
    public static void theTenthsHollowsComeByNight(GameTestHelper helper) {
        // No Quincy Hunter follows a tear, and is left about.
        OrderTests.onHeldGround(helper, player -> ShriekerComingTests.inPlay(helper.getLevel(),
                () -> KidoTests.withConfig(BleachConfig.HUNTER_ENABLED, false, () -> {
                    long now = helper.getLevel().getGameTime();
                    giveDuty(helper, player, Division.TENTH);
                    boolean came = comes(player, now, false);
                    List<String> said = OrderTests.keys(TestPlayers.actionBar(player));
                    helper.assertTrue(!came && said.stream().filter("message.bleach.order.night"::equals).count() == 1L,
                            "by day the Tenth's duty brought " + (came ? "Hollows" : "nothing") + " and said " + said);
                    helper.assertTrue(comes(player, now, true), "by night the Tenth's duty brought nothing");
                    OrderTests.clearAway(player);
                    giveDuty(helper, player, Division.SIXTH);
                    helper.assertTrue(comes(player, now + 1_200L, false), "by day the Sixth's duty brought nothing");
                    OrderTests.clearAway(player);
                    giveDuty(helper, player, Division.TWELFTH);
                    helper.assertTrue(comes(player, now + 2_400L, false), "the Twelfth's duty brought nothing");
                    OrderTests.clearAway(player);
                    for (Division quiet : List.of(Division.FIRST, Division.FOURTH, Division.EIGHTH, Division.NINTH)) {
                        giveDuty(helper, player, quiet);
                        came = comes(player, now + 3_600L, true);
                        try {
                            player.setServerLevel(SiteTests.soul(helper));
                            came |= comes(player, now + 3_600L, true);
                        } finally {
                            player.setServerLevel(helper.getLevel());
                        }
                        said = OrderTests.keys(TestPlayers.actionBar(player));
                        helper.assertTrue(!came && !said.contains("message.bleach.order.human_world"),
                                quiet + "'s duty brought " + (came ? "something" : "nothing") + " and said " + said);
                    }
                })));
    }

    /** Whether this member's order brings it something at this hour, in a few tries as open ground is sought at random. */
    private static boolean comes(ServerPlayer player, long now, boolean night) {
        boolean came = false;
        for (int i = 0; i < 5 && !came; i++) {
            came = Orders.call(player, SoulLogic.get(player), now, night);
        }
        return came;
    }
}
