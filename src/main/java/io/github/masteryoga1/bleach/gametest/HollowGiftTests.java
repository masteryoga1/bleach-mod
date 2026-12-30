package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.DevourEvents;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowGift;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowPowers;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the powers a Hollow player has eaten ({@link HollowGifts}): how they are won, called and kept, and what each does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HollowGiftTests {
    /** In the field, facing south. */
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 3.5);
    private static final String GIFT = "message.bleach.gift.";

    private HollowGiftTests() {
    }

    /** A mock Hollow of this form with 900 reiryoku, on its feet, that has eaten so many of each of these kinds, and hears what it is told. */
    private static Player hollow(GameTestHelper helper, HollowTier tier, List<Component> told, int eaten, HollowGift... gifts) {
        Player player = NamedEspadaSupport.soul(helper.getLevel(), GameType.SURVIVAL, SoulState.HOLLOW, 900.0F, helper.absoluteVec(SPOT), told);
        SoulData data = soul(player);
        data.setTier(PowerPath.HOLLOW, tier.tier());
        HollowBody.setSatiety(data, 90.0F);
        for (HollowGift gift : gifts) {
            HollowGifts.give(player, data, gift, eaten);
        }
        HollowBody.reconcile(player, data);
        player.setHealth(player.getMaxHealth());
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        told.clear();
        return player;
    }

    private static Player bearer(GameTestHelper helper, HollowGift gift) {
        return hollow(helper, HollowTier.ADJUCHAS, new ArrayList<>(), HollowGifts.needed(), gift);
    }

    private static SoulData soul(Player player) {
        return player.getData(SoulAttachments.SOUL);
    }

    private static double cero(Player player) {
        return HollowCero.damage(soul(player), HollowTier.of(soul(player)));
    }

    private static void eat(Player player, HollowKind kind, int times) {
        for (int i = 0; i < times; i++) {
            DevourEvents.reward(player, soul(player), new DevourLogic.Meal(DevourLogic.Prey.HOLLOW, kind, 10.0F, 5.0F, 1, 0, true),
                    player.level().getGameTime());
        }
    }

    private static boolean press(GameTestHelper helper, Player player) {
        return HollowGifts.press(player, soul(player), HollowPlayerTests.now(helper));
    }

    private static void refused(GameTestHelper helper, Player player, List<Component> told, String why) {
        float had = soul(player).reiryoku();
        told.clear();
        helper.assertTrue(!press(helper, player) && soul(player).reiryoku() == had && !told.isEmpty()
                && GateTests.says(told.getLast(), why, -1), "not refused with " + why + " but told " + told);
    }

    /** The tenth of a kind gives its power, after its part; the first is taken up, a kind without one gives none, and all is saved. */
    @GameTest(template = "field")
    public static void tenOfAKindGiveItsPower(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        Player player = hollow(helper, HollowTier.ADJUCHAS, told, 0);
        SoulData data = soul(player);
        int needed = HollowGifts.needed();
        eat(player, HollowKind.SPIDER, needed - 1);
        helper.assertTrue(HollowGifts.won(data).isEmpty() && HollowGifts.borne(data) == null
                && GateTests.says(told.getLast(), GIFT + "stirs", -1), "nine spiders told " + told.getLast());
        eat(player, HollowKind.SPIDER, 1);
        helper.assertTrue(HollowGifts.borne(data) == HollowGift.WEB && told.stream().anyMatch(line -> GateTests.says(line, GIFT + "won", -1)),
                "ten spiders gave " + HollowGifts.borne(data) + ", and told " + told);
        eat(player, HollowKind.GILLIAN, needed);
        eat(player, HollowKind.BAT, needed);
        helper.assertTrue(HollowGifts.won(data).equals(List.of(HollowGift.WEB, HollowGift.SCREECH)) && HollowGifts.borne(data) == HollowGift.WEB,
                "it has " + HollowGifts.won(data) + " and bears " + HollowGifts.borne(data));
        helper.assertTrue(HollowGifts.strength(data, HollowGift.WEB) == 1.0F, "a new one is strong already");
        HollowGifts.take(player, data, HollowGift.SCREECH);
        var tag = HollowProgress.CODEC.encodeStart(NbtOps.INSTANCE, data.hollow()).getOrThrow();
        HollowProgress read = HollowProgress.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(read.equals(data.hollow()) && read.powers().gift().equals(Optional.of(HollowGift.SCREECH)), "read again it is " + read.powers());
        eat(player, HollowKind.SPIDER, needed * 2);
        HollowPlayerTests.assertClose(helper, HollowGifts.strength(data, HollowGift.WEB), 1.5, "the strength after thirty");
        HollowBody.purify(data);
        helper.assertTrue(HollowGifts.won(data).isEmpty() && data.hollow().powers().equals(HollowPowers.NONE), "a purified soul kept a power");
        helper.succeed();
    }

    /** It is refused, and nothing is paid, without one, below an Adjuchas, with bound arms, while it rests and without reiryoku. */
    @GameTest(template = "field")
    public static void aPowerIsRefusedForNothing(GameTestHelper helper) {
        List<Component> told = new ArrayList<>();
        refused(helper, hollow(helper, HollowTier.VASTO_LORDE, told, 0), told, GIFT + "none");
        refused(helper, hollow(helper, HollowTier.GILLIAN, told, 10, HollowGift.SCREECH), told, GIFT + "low");
        Player player = hollow(helper, HollowTier.ADJUCHAS, told, 10, HollowGift.SCREECH);
        SoulData data = soul(player);
        player.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertTrue(BakudoEffect.bound(player), "its arms are free");
        float full = data.reiryoku();
        helper.assertTrue(!press(helper, player) && data.reiryoku() == full, "it screeched with bound arms");
        player.removeEffect(ModEffects.BAKUDO_BOUND);
        helper.assertTrue(press(helper, player), "refused with " + told);
        HollowPlayerTests.assertClose(helper, full - data.reiryoku(), HollowGifts.cost(data, HollowGift.SCREECH), "what a call costs");
        refused(helper, player, told, GIFT + "rests");
        HollowGifts.give(player, data, HollowGift.QUAKE, 10);
        data.setReiryoku(5.0F);
        refused(helper, player, told, GIFT + "reiryoku");
        data.setReiryoku(full);
        player.setOnGround(false);
        refused(helper, player, told, GIFT + "ground");
        HollowGifts.give(player, data, HollowGift.STING, 10);
        refused(helper, player, told, "message.bleach.aspect.nobody");
        helper.succeed();
    }

    /** The one looked at and those close by are hurt a little and held; one further off is not. */
    @GameTest(template = "field")
    public static void aWebHoldsThoseCloseTogether(GameTestHelper helper) {
        Player player = bearer(helper, HollowGift.WEB);
        Husk foe = WhirlTests.husk(helper, 8.5, 10.5), beside = WhirlTests.husk(helper, 10.5, 11.0), far = WhirlTests.husk(helper, 14.5, 10.5);
        helper.assertTrue(press(helper, player), "no web");
        HollowPlayerTests.assertClose(helper, 100.0 - foe.getHealth(), cero(player) * HollowGift.WEB.share(), "the web's harm");
        helper.assertTrue(BakudoEffect.held(foe) && BakudoEffect.held(beside), "they are not held");
        helper.assertTrue(!BakudoEffect.held(far) && far.getHealth() == 100.0F && !BakudoEffect.held(player), "it caught one it should not");
        helper.succeed();
    }

    /** Whoever is before it is hurt, slowed and thrown back; one behind it, or behind a wall, is not. */
    @GameTest(template = "field")
    public static void aScreechThrowsBackAllBeforeIt(GameTestHelper helper) {
        Player player = bearer(helper, HollowGift.SCREECH);
        Husk foe = WhirlTests.husk(helper, 7.5, 9.5), other = WhirlTests.husk(helper, 10.5, 10.5), behind = WhirlTests.husk(helper, 8.5, 1.0);
        for (int y = 2; y <= 5; y++) {
            for (int x = 4; x <= 6; x++) {
                helper.setBlock(x, y, 7, Blocks.STONE);
            }
        }
        Husk walled = WhirlTests.husk(helper, 5.0, 9.5);
        helper.assertTrue(press(helper, player), "no screech");
        for (Husk each : List.of(foe, other)) {
            HollowPlayerTests.assertClose(helper, 100.0 - each.getHealth(), cero(player) * HollowGift.SCREECH.share(), "the screech's harm");
            helper.assertTrue(each.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && each.getDeltaMovement().z > 0.3, "it flies at " + each.getDeltaMovement());
        }
        helper.assertTrue(behind.getHealth() == 100.0F && walled.getHealth() == 100.0F, "it hurt one that is not before it");
        helper.succeed();
    }

    /** One that nothing can harm, as behind a shield, is not dazed or thrown either. */
    @GameTest(template = "field")
    public static void aScreechThatHurtsNobodyThrowsNobody(GameTestHelper helper) {
        Player player = bearer(helper, HollowGift.SCREECH);
        Husk foe = WhirlTests.husk(helper, 8.5, 9.5);
        foe.setInvulnerable(true);
        helper.assertTrue(press(helper, player), "no screech");
        helper.assertTrue(!foe.hasEffect(MobEffects.WEAKNESS) && foe.getDeltaMovement().horizontalDistance() < 0.1, "it was thrown back unhurt");
        helper.succeed();
    }

    /** One foe is struck hard and poisoned, and the more of its kind were eaten the harder; one out of reach is not. */
    @GameTest(template = "field")
    public static void aStingGoesDeep(GameTestHelper helper) {
        Player player = bearer(helper, HollowGift.STING);
        Husk far = WhirlTests.husk(helper, 8.5, 15.5);
        helper.assertTrue(!press(helper, player) && far.getHealth() == 100.0F, "it stung one so far away");
        Husk foe = WhirlTests.husk(helper, 8.5, 8.5);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        foe.setHealth(1_000.0F);
        helper.assertTrue(press(helper, player), "no sting");
        double once = cero(player) * HollowGift.STING.share();
        HollowPlayerTests.assertClose(helper, 1_000.0 - foe.getHealth(), once, "the sting's harm");
        helper.assertTrue(far.getHealth() == 100.0F, "it went through two");
        foe.setHealth(1_000.0F);
        foe.invulnerableTime = 0;
        HollowGifts.give(player, soul(player), HollowGift.STING, HollowGifts.needed() * 3);
        helper.assertTrue(press(helper, player), "no second sting");
        HollowPlayerTests.assertClose(helper, 1_000.0 - foe.getHealth(), once * 1.5, "the harm after thirty");
        helper.succeed();
    }

    /** The ground breaks open outwards over some ticks: each on it is struck once and thrown up, and none beside or above it. */
    @GameTest(template = "field")
    public static void aQuakeRunsAlongTheGround(GameTestHelper helper) {
        Player player = bearer(helper, HollowGift.QUAKE);
        SoulData data = soul(player);
        Husk near = WhirlTests.husk(helper, 8.5, 6.0), far = WhirlTests.husk(helper, 8.5, 12.5), aside = WhirlTests.husk(helper, 14.5, 4.0);
        for (Husk each : List.of(near, far, aside)) {
            each.setOnGround(true);
        }
        helper.assertTrue(press(helper, player), "no quake");
        helper.assertTrue(near.getHealth() == 100.0F, "it was there at once");
        double harm = cero(player) * HollowGift.QUAKE.share();
        boolean thrown = false;
        for (int i = 0; i < 30; i++) {
            player.tickCount = 1;
            HollowBody.tickBody(player, data, HollowPlayerTests.now(helper) + i);
            thrown |= near.getDeltaMovement().y > 0.3;
            helper.assertTrue(i > 1 || far.getHealth() == 100.0F, "it was out there at once");
        }
        helper.assertTrue(thrown, "it threw nobody up");
        HollowPlayerTests.assertClose(helper, 100.0 - near.getHealth(), harm, "the near one's harm");
        HollowPlayerTests.assertClose(helper, 100.0 - far.getHealth(), harm, "the far one's harm");
        helper.assertTrue(aside.getHealth() == 100.0F, "it struck one aside");
        // One on the floor below is not on the ground that breaks.
        player.moveTo(player.getX(), player.getY() + 4.0, player.getZ());
        player.setOnGround(true);
        HollowGifts.give(player, data, HollowGift.QUAKE, 10);
        far.setHealth(100.0F);
        helper.assertTrue(press(helper, player), "no second quake");
        for (int i = 0; i < 30; i++) {
            player.tickCount = 1;
            HollowBody.tickBody(player, data, HollowPlayerTests.now(helper) + i);
        }
        helper.assertTrue(far.getHealth() == 100.0F, "it struck one on the floor below");
        helper.succeed();
    }
}
