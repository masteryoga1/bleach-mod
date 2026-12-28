package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Shunkō: what calling it up costs and does, its blows and their shock, and all that ends or refuses it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ShunkoTests {
    private ShunkoTests() {
    }

    private static SoulData soul(int hakuda, int kido) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        soul.setLevel(Stat.HAKUDA, hakuda);
        soul.setLevel(Stat.KIDO, kido);
        return soul;
    }

    private static ServerPlayer placed(GameTestHelper helper, SoulData data) {
        ServerPlayer soul = SoulFormTests.joined(helper, data);
        Vec3 at = helper.absoluteVec(SoulFormTests.HERE);
        soul.teleportTo(at.x, at.y, at.z);
        soul.setOnGround(true);
        return soul;
    }

    private static boolean on(ServerPlayer soul) {
        return (SoulAppearance.of(soul, SoulLogic.get(soul)).bodyLook() & BodyRecord.LOOK_SHUNKO) != 0;
    }

    /** Presses the key: whether it is held now. */
    private static boolean press(ServerPlayer soul) {
        AdvancedArt.onKey(soul);
        return on(soul);
    }

    /**
     * Called up, it costs 6% and throws back who stands within 3 blocks, unhurt; it takes 1.5% a second at Hakuda 25, gives
     * a sixth more speed or so, and lets nothing refill. Let go, all of that ends, and it rests for five seconds.
     */
    @GameTest(template = "field", batch = "shunko", timeoutTicks = 200)
    public static void itIsCalledUpAndLetGo(GameTestHelper helper) {
        ServerPlayer soul = placed(helper, soul(25, 15));
        SoulData data = SoulLogic.get(soul);
        Husk near = WhirlTests.husk(helper, 8.25, 6.5), far = WhirlTests.husk(helper, 8.25, 4.0);
        double pace = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(SoulEvents.mayRegenerate(soul, data) && press(soul), "it did not come: " + TestPlayers.actionBar(soul));
        HollowPlayerTests.assertClose(helper, data.reiryoku(), 188.0, "what is left once called");
        helper.assertTrue(near.getDeltaMovement().z < -0.2 && near.getHealth() == 100.0F
                && far.getDeltaMovement().horizontalDistance() < 0.01, "it threw " + near.getDeltaMovement() + " and "
                + far.getDeltaMovement());
        HollowPlayerTests.assertClose(helper, soul.getAttributeValue(Attributes.MOVEMENT_SPEED), 1.15 * pace, "its pace");
        helper.assertFalse(SoulEvents.mayRegenerate(soul, data), "its reiryoku refills meanwhile");
        int from = soul.tickCount;
        helper.runAfterDelay(40, () -> {
            HollowPlayerTests.assertClose(helper, 188.0 - data.reiryoku(), (soul.tickCount - from) * 200.0 * 0.015 / 20.0,
                    "what " + (soul.tickCount - from) + " ticks took");
            helper.assertTrue(!press(soul) && soul.getAttributeValue(Attributes.MOVEMENT_SPEED) == pace, "it was not let go");
            helper.assertFalse(press(soul), "it came back without a rest");
        });
        helper.runAfterDelay(145, () -> {
            helper.assertTrue(press(soul), "it never came back: " + TestPlayers.actionBar(soul));
            data.setReiryoku(0.6F);
        });
        helper.runAfterDelay(155, () -> {
            helper.assertFalse(on(soul), "it is held on nothing");
            helper.succeed();
        });
    }

    /**
     * A bare blow strikes half again as hard, and half of that goes on into whoever stands behind, pressed close or not, and
     * not beside. What golden hearts soak counts too.
     */
    @GameTest(template = "field", batch = "shunko", timeoutTicks = 60)
    public static void itsBlowsGoThrough(GameTestHelper helper) {
        ServerPlayer soul = placed(helper, soul(25, 15));
        Husk struck = WhirlTests.husk(helper, 8.25, 5.5), behind = WhirlTests.husk(helper, 8.25, 3.5),
                close = WhirlTests.husk(helper, 8.25, 4.8), beside = WhirlTests.husk(helper, 11.0, 5.5), beyond = WhirlTests.husk(helper, 8.25, 1.2);
        struck.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4.0);
        struck.setAbsorptionAmount(4.0F);
        helper.assertTrue(press(soul), "it did not come: " + TestPlayers.actionBar(soul));
        helper.runAfterDelay(12, () -> {
            Vec3 at = helper.absoluteVec(new Vec3(8.25, 2.0, 7.5));
            soul.teleportTo(at.x, at.y, at.z);
            soul.attack(struck);
        });
        helper.runAfterDelay(16, () -> {
            HollowPlayerTests.assertClose(helper, 104.0 - struck.getHealth(), 1.5 * 7.25, "what the blow took");
            HollowPlayerTests.assertClose(helper, 100.0 - behind.getHealth(), 0.75 * 7.25, "what its shock took");
            HollowPlayerTests.assertClose(helper, 100.0 - close.getHealth(), 0.75 * 7.25, "what it took of the one close by");
            helper.assertTrue(Stream.of(beside, beyond).allMatch(each -> each.getHealth() == 100.0F),
                    "it struck one beside or beyond: " + beside.getHealth() + ", " + beyond.getHealth());
            helper.succeed();
        });
    }

    /** A Dankū that would hold a Getsuga of the soul's holds the shock too. */
    @GameTest(template = "field", batch = "shunko", timeoutTicks = 60)
    public static void aDankuHoldsItsShock(GameTestHelper helper) {
        ServerPlayer soul = placed(helper, soul(25, 15));
        Husk struck = WhirlTests.husk(helper, 8.25, 5.5), behind = WhirlTests.husk(helper, 8.25, 3.5);
        helper.assertTrue(press(soul), "it did not come: " + TestPlayers.actionBar(soul));
        helper.runAfterDelay(12, () -> {
            DankuWall wall = DankuWall.raise(helper.getLevel(), soul, KidoTests.spells(helper).getOrThrow(KidoSpell.DANKU), 100.0F,
                    helper.getLevel().getGameTime());
            Vec3 between = helper.absoluteVec(new Vec3(8.25, 2.0, 4.5));
            wall.setPos(between);
            Vec3 at = helper.absoluteVec(new Vec3(8.25, 2.0, 7.5));
            soul.teleportTo(at.x, at.y, at.z);
            soul.attack(struck);
        });
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(struck.getHealth() < 100.0F && behind.getHealth() == 100.0F,
                    "the blow left " + struck.getHealth() + " and, behind the wall, " + behind.getHealth());
            helper.succeed();
        });
    }

    /** Unlearned, bound, or with something in hand, it does not come and costs nothing; and a soul that no longer knows it loses it. */
    @GameTest(template = "field", batch = "shunko", timeoutTicks = 60)
    public static void whatKeepsItAway(GameTestHelper helper) {
        ServerPlayer soul = placed(helper, soul(25, 14));
        SoulData data = SoulLogic.get(soul);
        helper.assertFalse(press(soul), "it came at Kidō 14");
        data.setLevel(Stat.KIDO, 15);
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertFalse(press(soul), "it came to a hand with a stick");
        soul.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        soul.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
        helper.assertFalse(press(soul), "it came to bound arms");
        soul.removeEffect(ModEffects.BAKUDO_BOUND);
        helper.assertTrue(data.reiryoku() == 200.0F && press(soul), "it cost " + (200.0F - data.reiryoku())
                + " not to come, or did not: " + TestPlayers.actionBar(soul));
        data.setLevel(Stat.KIDO, 14);
        double swift = soul.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.runAfterDelay(2, () -> {
            helper.assertFalse(on(soul), "it is held by a soul that does not know it");
            SoulFormTests.stood(helper, soul, soul(25, 15));
            helper.assertTrue(press(soul), "it did not come to the soul made anew");
            SoulFormTests.stood(helper, soul, soul(25, 15));
        });
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(!on(soul) && soul.getAttributeValue(Attributes.MOVEMENT_SPEED) < swift, "a new soul kept its speed");
            helper.succeed();
        });
    }
}
