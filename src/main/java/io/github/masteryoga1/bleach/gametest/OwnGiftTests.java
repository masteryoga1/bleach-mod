package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.AspectLogic;
import io.github.masteryoga1.bleach.soul.DeathAspect;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowGift;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowPowers;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.OwnGift;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.OwnPower;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SegundaEtapa;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what a Hollow that its player made up can do ({@link OwnGift}): its move, what that is made of, and the shape of its Cero. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class OwnGiftTests {
    private static final String OWN = "message.bleach.own_gift.", GIFT = "message.bleach.gift.";
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);

    private OwnGiftTests() {
    }

    private static HollowDesign doing(SwordDesign.Element element, HollowDesign.Move move, HollowDesign.Cero cero) {
        return HollowDesign.PLAIN.doing(new HollowDesign.Arts(element, move, cero));
    }

    private static SoulData soul(Player player) {
        return player.getData(SoulAttachments.SOUL);
    }

    private static String make(Player player, HollowDesign design) {
        return OwnHollows.make(player, soul(player), Optional.of(design));
    }

    /** A mock Hollow of this form that made up one which does this, and can again at once. */
    private static Player hollow(GameTestHelper helper, HollowTier tier, List<Component> told, SwordDesign.Element element, HollowDesign.Move move, HollowGift... gifts) {
        Player player = HollowGiftTests.hollow(helper, tier, told, 10, gifts);
        helper.assertTrue(make(player, doing(element, move, HollowDesign.Cero.EVEN)) == null, "it may not be made");
        told.clear();
        return player;
    }

    private static boolean press(GameTestHelper helper, Player player) {
        return OwnGift.press(player, soul(player), HollowPlayerTests.now(helper));
    }

    private static void refused(GameTestHelper helper, Player player, List<Component> told, String why) {
        float had = soul(player).reiryoku();
        told.clear();
        helper.assertTrue(!press(helper, player) && soul(player).reiryoku() == had && !told.isEmpty() && GateTests.says(told.getLast(), why, -1),
                "not refused with " + why + " but told " + told);
    }

    /** What a whole move of this soul's may do at the most. */
    private static double most(Player player, HollowDesign.Move move) {
        return HollowCero.damage(soul(player), HollowTier.of(soul(player))) * move.share;
    }

    // ---- What is kept ----

    /** What it does is saved and sent with the design; one from before it did anything, or with a part unknown, reads as the plain one. */
    @GameTest(template = "empty")
    public static void whatAHollowDoesIsKept(GameTestHelper helper) {
        HollowDesign one = doing(SwordDesign.Element.SHADOW, HollowDesign.Move.BREATH, HollowDesign.Cero.LONG);
        CompoundTag saved = (CompoundTag) HollowDesign.CODEC.encodeStart(NbtOps.INSTANCE, one).getOrThrow();
        ByteBuf wire = Unpooled.buffer();
        HollowDesign.STREAM_CODEC.encode(wire, one);
        helper.assertTrue(HollowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one) && HollowDesign.STREAM_CODEC.decode(wire).equals(one)
                && wire.readableBytes() == 0, "it changed on its way");
        saved.getCompound("arts").putString("move", "teapot");
        helper.assertTrue(HollowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(one.with(HollowDesign.Move.CLAWS)), "an unknown move spoils more");
        saved.remove("arts");
        helper.assertTrue(HollowDesign.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().arts().equals(HollowDesign.Arts.PLAIN), "an old one does something else");
        for (SwordDesign.Part part : List.of(SwordDesign.Element.ICE, HollowDesign.Move.ROAR, HollowDesign.Cero.QUICK, HollowDesign.Mask.CAT)) {
            helper.assertTrue(one.with(part).has(part) && !one.has(part), "it does not take " + part);
        }
        SoulData data = ZanpakutoTests.soul(SoulState.HOLLOW, 500.0F);
        CompoundTag before = (CompoundTag) HollowPowers.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow().powers()).getOrThrow();
        before.remove("own");
        helper.assertTrue(HollowPowers.CODEC.parse(NbtOps.INSTANCE, before).getOrThrow().equals(HollowPowers.NONE), "an old save reads as another");
        HollowPowers powers = HollowPowers.NONE.withOwn(new OwnPower(Optional.of(one.arts()), 77L, true, 99L, 40));
        data.setHollow(data.hollow().withDesign(Optional.of(one)).withPowers(powers));
        HollowProgress read = HollowProgress.CODEC.parse(NbtOps.INSTANCE, HollowProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow()).getOrThrow()).getOrThrow();
        helper.assertTrue(read.equals(data.hollow()) && read.powers().own().equals(powers.own()), "it came back as " + read.powers());
        helper.succeed();
    }

    /** Every move, kind of Cero and element has a name of its own, and words for what it does. */
    @GameTest(template = "empty")
    public static void allAHollowDoesHasWords(GameTestHelper helper) {
        for (SwordDesign.Part[] kind : List.<SwordDesign.Part[]>of(HollowDesign.Move.values(), HollowDesign.Cero.values(), SwordDesign.Element.values())) {
            Set<String> names = new HashSet<>();
            for (SwordDesign.Part part : kind) {
                helper.assertTrue(Language.getInstance().has(part.key()) && names.add(Language.getInstance().getOrDefault(part.key())), "no name of its own: " + part.key());
                helper.assertTrue(part instanceof SwordDesign.Element || Language.getInstance().has(part.key() + ".desc"), "no words for " + part.key());
            }
        }
        for (HollowDesign.Move move : HollowDesign.Move.values()) {
            helper.assertTrue(move.share <= BleachConfig.get(BleachConfig.GIFT_STING.share()) && move.cost >= 0.1F && move.seconds >= 12, move + " is more than what a Hollow may eat");
        }
        for (HollowDesign.Cero cero : HollowDesign.Cero.values()) {
            helper.assertTrue(cero.harm / Math.max(1.0F, cero.gather) <= 1.0F && cero.harm * cero.width <= 1.3F && cero.width * cero.reach <= 1.0F, cero + " is better than the plain one");
        }
        helper.succeed();
    }

    /** What it does may change only so many minutes after the last time, its looks and its name at any time; and it is the same one that comes back. */
    @GameTest(template = "field")
    public static void aHollowKeepsItsPowerForAWhile(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Player player = hollow(helper, HollowTier.ADJUCHAS, told, SwordDesign.Element.ICE, HollowDesign.Move.ROAR);
        HollowDesign one = soul(player).hollow().design().orElseThrow();
        helper.assertTrue("rests".equals(make(player, one.with(HollowDesign.Move.CLAWS))) && "rests".equals(make(player, one.with(HollowDesign.Cero.HEAVY)))
                && soul(player).hollow().design().equals(Optional.of(one)), "it does another thing already");
        helper.assertTrue(make(player, one.with(HollowDesign.Mask.CAT).called("Neko", "Purr")) == null, "its looks may not change");
        OwnHollows.make(player, soul(player), Optional.empty());
        helper.assertTrue(!OwnGift.awake(soul(player)) && !press(helper, player), "let go, it still does something");
        helper.assertTrue("rests".equals(make(player, one.with(HollowDesign.Move.CLAWS))) && make(player, one) == null, "the old one may not come back");
        long until = 1200L * BleachConfig.get(BleachConfig.OWN_HOLLOW_WAIT_MINUTES);
        HollowPowers powers = soul(player).hollow().powers();
        soul(player).setHollow(soul(player).hollow().withPowers(powers.withOwn(new OwnPower(powers.own().arts(), HollowPlayerTests.now(helper) - until, true, 0L, 0))));
        helper.assertTrue(make(player, one.with(HollowDesign.Move.CLAWS)) == null, "it may still not change");
        OwnHollows.rested(soul(player));
        helper.assertTrue(make(player, one) == null, "the command does not let it change");
        helper.succeed();
    }

    // ---- The key ----

    /** Nothing is paid for a move below an Adjuchas, with bound arms, while it rests, without reiryoku, or in the air for what needs the ground. */
    @GameTest(template = "field")
    public static void anOwnMoveIsRefusedForNothing(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        refused(helper, hollow(helper, HollowTier.GILLIAN, told, SwordDesign.Element.ICE, HollowDesign.Move.ROAR), told, OWN + "low");
        Player player = hollow(helper, HollowTier.ADJUCHAS, told, SwordDesign.Element.ICE, HollowDesign.Move.SPIKES);
        SoulData data = soul(player);
        float full = data.reiryoku();
        player.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertTrue(!press(helper, player) && data.reiryoku() == full, "its bound arms did it");
        player.removeEffect(ModEffects.BAKUDO_BOUND);
        player.setOnGround(false);
        refused(helper, player, told, GIFT + "ground");
        player.setOnGround(true);
        data.setReiryoku(5.0F);
        refused(helper, player, told, GIFT + "reiryoku");
        data.setReiryoku(full);
        helper.assertTrue(press(helper, player), "refused with " + told);
        HollowPlayerTests.assertClose(helper, full - data.reiryoku(), data.maxReiryoku() * 0.1, "what it costs");
        refused(helper, player, told, GIFT + "going");
        for (int i = 1; i < 30; i++) {
            player.tickCount = 1;
            HollowBody.tickBody(player, data, HollowPlayerTests.now(helper) + i);
        }
        refused(helper, player, told, OWN + "rests");
        helper.succeed();
    }

    /** Sneaking, the key goes from the last power it ate to its own and on to the first; all of them rest together. */
    @GameTest(template = "field")
    public static void theKeyGoesOnToTheOwnMove(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 900.0F);
        player.setData(SoulAttachments.SOUL, data);
        data.setTier(PowerPath.HOLLOW, HollowTier.ADJUCHAS.tier());
        HollowGifts.give(player, data, HollowGift.WEB, 10);
        HollowGifts.give(player, data, HollowGift.SCREECH, 10);
        HollowBody.reconcile(player, data);
        data.setReiryoku(data.maxReiryoku());
        helper.assertTrue(!OwnGift.taken(data), "one that made none has a move");
        helper.assertTrue(make(player, doing(SwordDesign.Element.LIGHT, HollowDesign.Move.ROAR, HollowDesign.Cero.EVEN)) == null && OwnGift.taken(data), "it is not taken up");
        List<Object> seen = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            sneaks(player);
            seen.add(OwnGift.taken(data) ? "own" : HollowGifts.borne(data));
        }
        helper.assertTrue(seen.equals(List.of(HollowGift.WEB, HollowGift.SCREECH, "own", HollowGift.WEB)), "the key goes through " + seen);
        AdvancedArt.onKey(player); // The web meets nobody, so the one after it is the screech.
        sneaks(player);
        AdvancedArt.onKey(player);
        long now = HollowPlayerTests.now(helper);
        helper.assertTrue(HollowGifts.borne(data) == HollowGift.SCREECH && OwnGift.readyAt(data) > now && data.hollow().powers().own().readyAt() <= now, "its own does not wait for " + data.hollow().powers());
        sneaks(player);
        float had = data.reiryoku();
        AdvancedArt.onKey(player);
        helper.assertTrue(OwnGift.taken(data) && data.reiryoku() == had && SchriftTests.said(player).equals(OWN + "rests"), "two at once, told " + SchriftTests.said(player));
        data.setHollow(data.hollow().withPowers(data.hollow().powers().called(now, 0)));
        AdvancedArt.onKey(player);
        helper.assertTrue(data.reiryoku() < had && data.hollow().powers().giftReadyAt() > now, "the others do not wait for its own");
        helper.succeed();
    }

    private static void sneaks(ServerPlayer player) {
        player.setShiftKeyDown(true);
        AdvancedArt.onKey(player);
        player.setShiftKeyDown(false);
    }

    /** An Arrancar has it in its release alone, beside what its seats gave, and they rest together. */
    @GameTest(template = "field")
    public static void anArrancarHasItReleased(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = soul(player);
        SoulLogic.initialize(data);
        SoulLogic.changeState(data, SoulState.HUMAN);
        ArrancarEvents.become(player, data, HollowTier.ADJUCHAS, false);
        data.setMaxReiryoku(1000.0F);
        data.setReiryoku(1000.0F);
        helper.assertTrue(make(player, doing(SwordDesign.Element.STONE, HollowDesign.Move.ROAR, HollowDesign.Cero.EVEN)) == null && OwnGift.taken(data), "it has none");
        AdvancedArt.onKey(player);
        helper.assertTrue(SchriftTests.said(player).equals(OWN + "sealed") && data.reiryoku() == 1000.0F, "sealed, it is told " + SchriftTests.said(player));
        long now = HollowPlayerTests.now(helper);
        ResurreccionEvents.release(player, data, now);
        data.setReiryoku(1000.0F);
        Husk foe = WhirlTests.husk(helper, 8.5, 6.5);
        AdvancedArt.onKey(player);
        helper.assertTrue(data.reiryoku() < 1000.0F && foe.getHealth() < 100.0F, "released, it is told " + SchriftTests.said(player));
        SegundaEtapa.hold(player, data, 6);
        sneaks(player);
        helper.assertTrue(!OwnGift.taken(data) && AspectLogic.borne(data).orElse(null) == DeathAspect.DESTRUCTION && AspectLogic.record(data).readyAt() > now, "the seat's does not wait: " + AspectLogic.record(data));
        sneaks(player);
        helper.assertTrue(OwnGift.taken(data), "its own is lost");
        helper.succeed();
    }

    /** A Visored calls on it with the mask on, sneaking; without the mask there is none, and it ends with the mask. */
    @GameTest(template = "field")
    public static void aVisoredHasItMasked(GameTestHelper helper) {
        Player bare = VisoredHoldTests.visored(helper, 900.0F, 0L);
        make(bare, doing(SwordDesign.Element.ICE, HollowDesign.Move.ROAR, HollowDesign.Cero.EVEN));
        helper.assertTrue(!OwnGift.awake(soul(bare)) && !press(helper, bare), "it has one without its mask");
        bare.discard();
        Player player = VisoredHoldTests.masked(helper, 900.0F, 0L);
        SoulData data = soul(player);
        player.moveTo(helper.absoluteVec(SPOT));
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        make(player, doing(SwordDesign.Element.ICE, HollowDesign.Move.BREATH, HollowDesign.Cero.EVEN));
        data.setReiryoku(data.maxReiryoku());
        Husk foe = WhirlTests.husk(helper, 8.5, 6.5);
        helper.assertTrue(press(helper, player), "it has none with its mask");
        long now = HollowPlayerTests.now(helper);
        for (int i = 1; i <= 20; i++) {
            VisoredEvents.tick(player, data, now + i);
        }
        double some = 100.0 - foe.getHealth();
        helper.assertTrue(some > 0.0 && some < most(player, HollowDesign.Move.BREATH), "its breath did " + some);
        VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.TAKEN_OFF, now + 20L);
        foe.invulnerableTime = 0;
        for (int i = 21; i <= 50; i++) {
            VisoredEvents.tick(player, data, now + i);
        }
        HollowPlayerTests.assertClose(helper, 100.0 - foe.getHealth(), some, "what it did without the mask");
        // A move that goes on as the soul loses its powers ends there, and is not in the way of the next.
        player.discard();
        Player other = VisoredHoldTests.masked(helper, 900.0F, 0L);
        make(other, doing(SwordDesign.Element.ICE, HollowDesign.Move.BREATH, HollowDesign.Cero.EVEN));
        helper.assertTrue(press(helper, other), "the other has none");
        SoulLogic.changeState(soul(other), SoulState.HUMAN);
        soul(other).setTier(PowerPath.SHINIGAMI, 0);
        VisoredEvents.tick(other, soul(other), now + 1L);
        SoulLogic.changeState(soul(other), SoulState.HOLLOW);
        soul(other).setTier(PowerPath.HOLLOW, HollowTier.ADJUCHAS.tier());
        OwnHollows.rested(soul(other));
        soul(other).setReiryoku(soul(other).maxReiryoku());
        helper.assertTrue(press(helper, other), "its old breath is in the way");
        helper.succeed();
    }

    // ---- The moves ----

    /** Each move does what its page says to whoever is before it, in all, and nothing to one far behind. */
    @GameTest(template = "field")
    public static void eachMoveDoesItsShare(GameTestHelper helper) {
        for (HollowDesign.Move move : HollowDesign.Move.values()) {
            Player player = hollow(helper, HollowTier.ADJUCHAS, new ArrayList<>(), SwordDesign.Element.ICE, move);
            SoulData data = soul(player);
            Husk foe = WhirlTests.husk(helper, 8.5, 6.0), far = WhirlTests.husk(helper, 1.5, 14.5);
            foe.setOnGround(true);
            foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
            far.setOnGround(true);
            helper.assertTrue(press(helper, player), "no " + move);
            long now = HollowPlayerTests.now(helper);
            for (int i = 1; i <= 60; i++) {
                player.tickCount = 1;
                player.setOnGround(move != HollowDesign.Move.CRASH || i > 12);
                HollowBody.tickBody(player, data, now + i);
            }
            double did = 100.0 - foe.getHealth(), most = most(player, move);
            helper.assertTrue(did > most * 0.99 && did < most * 1.01, move + " did " + did + " of " + most);
            helper.assertTrue(far.getHealth() == 100.0F, move + " struck one far off");
            helper.assertTrue(foe.hasEffect(ModEffects.RIME), move + " left no ice");
            List.of(player, foe, far).forEach(Entity::discard);
        }
        helper.succeed();
    }

    /** What it is made of goes on at its foe by itself: fire bites a little, a few times, and then is out. */
    @GameTest(template = "field", timeoutTicks = 120)
    public static void aHollowsFireBurnsOn(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, SPOT);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 900.0F);
        player.setData(SoulAttachments.SOUL, data);
        data.setTier(PowerPath.HOLLOW, HollowTier.ADJUCHAS.tier());
        HollowBody.reconcile(player, data);
        data.setReiryoku(data.maxReiryoku());
        make(player, doing(SwordDesign.Element.FIRE, HollowDesign.Move.ROAR, HollowDesign.Cero.EVEN));
        Husk foe = WhirlTests.husk(helper, 8.5, 6.5);
        helper.assertTrue(press(helper, player), "no roar");
        double first = 100.0 - foe.getHealth(), share = most(player, HollowDesign.Move.ROAR);
        HollowPlayerTests.assertClose(helper, first, share, "what the roar did");
        helper.runAfterDelay(60, () -> {
            double burnt = 100.0 - foe.getHealth() - first;
            helper.assertTrue(burnt > 0.0 && burnt < share * 0.25, "it burnt for " + burnt + " after " + first);
            helper.succeed();
        });
    }

    // ---- The Cero ----

    /** Its Cero has the shape and the colour it was given; not a Gillian's, nor one of a soul that made none, and none breaks more blocks. */
    @GameTest(template = "field")
    public static void anOwnCeroHasItsShape(GameTestHelper helper) {
        Player player = HollowGiftTests.hollow(helper, HollowTier.ADJUCHAS, new ArrayList<>(), 10);
        SoulData data = soul(player);
        CeroBeam.Spec plain = HollowCero.spec(data, HollowTier.ADJUCHAS);
        helper.assertTrue(HollowCero.shaped(data, HollowTier.ADJUCHAS).equals(plain), "one that made none has a Cero of its own");
        for (HollowDesign.Cero shape : HollowDesign.Cero.values()) {
            OwnHollows.rested(data);
            make(player, doing(SwordDesign.Element.ICE, HollowDesign.Move.ROAR, shape).in(1, 2, 3, 0xABCDEF));
            CeroBeam.Spec own = HollowCero.shaped(data, HollowTier.ADJUCHAS);
            HollowPlayerTests.assertClose(helper, own.damage(), plain.damage() * shape.harm, shape + "'s harm");
            HollowPlayerTests.assertClose(helper, own.radius(), plain.radius() * shape.width, shape + "'s width");
            HollowPlayerTests.assertClose(helper, own.range(), plain.range() * shape.reach, shape + "'s reach");
            helper.assertTrue(own.maxBlocks() == plain.maxBlocks() && own.breaksBlocks() == plain.breaksBlocks() && own.knockback() == plain.knockback()
                    && (own.colour() & 0xFFFFFF) == 0xABCDEF && Math.abs(own.chargeTicks() - plain.chargeTicks() * shape.gather) <= 1.0F, shape + " is " + own);
            helper.assertTrue(HollowCero.spec(data, HollowTier.ADJUCHAS).equals(plain), "what else asks for its Cero gets another");
        }
        data.setTier(PowerPath.HOLLOW, HollowTier.GILLIAN.tier());
        helper.assertTrue(HollowCero.shaped(data, HollowTier.GILLIAN).equals(HollowCero.spec(data, HollowTier.GILLIAN)), "a Gillian's Cero is its own");
        helper.succeed();
    }
}
