package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.UtsusemiImage;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.KidoSmoke;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import java.util.Arrays;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Utsusemi: when a flash step leaves an image, whom it fools, and what ends it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class UtsusemiTests {
    private UtsusemiTests() {
    }

    private static SoulData soul(int hoho) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F);
        soul.setLevel(Stat.HOHO, hoho);
        return soul;
    }

    private static List<UtsusemiImage> images(ServerPlayer soul) {
        return soul.serverLevel().getEntitiesOfClass(UtsusemiImage.class, soul.getBoundingBox().inflate(24.0),
                image -> image.owner() == soul);
    }

    /** Steps as told, from {@link SoulFormTests#HERE} on. The reiryoku it paid, or -1 if it went nowhere. */
    private static float step(GameTestHelper helper, ServerPlayer soul, boolean sneaks) {
        Vec3 from = helper.absoluteVec(SoulFormTests.HERE);
        soul.teleportTo(from.x, from.y, from.z);
        soul.setOnGround(true);
        soul.setShiftKeyDown(sneaks);
        float before = SoulLogic.get(soul).reiryoku();
        FlashStep.perform(soul, 1.0F, 0.0F);
        soul.setShiftKeyDown(false);
        return soul.position().distanceTo(from) < 1.0 ? -1.0F : before - SoulLogic.get(soul).reiryoku();
    }

    /**
     * Only a step taken sneaking, from Hohō 15, leaves an image: where the soul stood, for twice the cost, and for three
     * seconds. The next step taken so within eight seconds is a plain one at a plain price, as is one the soul can pay only
     * the plain price of.
     */
    @GameTest(template = "field", batch = "utsusemi", timeoutTicks = 120)
    public static void aSneakingStepLeavesAnImage(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(14));
        HollowPlayerTests.assertClose(helper, step(helper, soul, true), ShinigamiLogic.flashStepCost(soul(14)), "Hohō 14's price");
        soul = SoulFormTests.stood(helper, soul, soul(15));
        double plain = ShinigamiLogic.flashStepCost(soul(15));
        HollowPlayerTests.assertClose(helper, step(helper, soul, false), plain, "a step's price unsneaking");
        SoulData poor = soul(15);
        poor.setReiryoku((float) plain * 1.8F);
        soul = SoulFormTests.stood(helper, soul, poor);
        HollowPlayerTests.assertClose(helper, step(helper, soul, true), plain, "a poor soul's price");
        helper.assertTrue(images(soul).isEmpty(), "one of the three plain steps left " + images(soul));

        ServerPlayer his = SoulFormTests.stood(helper, soul, soul(15));
        HollowPlayerTests.assertClose(helper, step(helper, his, true), 2.0 * plain, "the price with an image");
        helper.assertTrue(images(his).size() == 1
                && images(his).getFirst().position().distanceTo(helper.absoluteVec(SoulFormTests.HERE)) < 0.01,
                "it left " + images(his));
        UtsusemiImage image = images(his).getFirst();
        helper.assertFalse(image.hurt(his.damageSources().playerAttack(his), 5.0F), "its own soul struck it");
        helper.runAfterDelay(40, () -> {
            HollowPlayerTests.assertClose(helper, step(helper, his, true), plain, "a step's price within the wait");
            helper.assertTrue(images(his).equals(List.of(image)), "within the wait there stood " + images(his));
        });
        helper.runAfterDelay(63, () -> {
            helper.assertTrue(image.isRemoved(), "it still stands after " + image.tickCount + " ticks");
            helper.succeed();
        });
    }

    /**
     * Those after the soul go for its image, all but one far stronger; a blow bursts it and harms nobody, and half a second
     * later they can pick the soul out again.
     */
    @GameTest(template = "field", batch = "utsusemi", timeoutTicks = 60)
    public static void itFoolsThoseAfterItsSoul(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(15));
        Mob husk = WhirlTests.husk(helper, 4.5, 8.0);
        Mob hollow = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 4, 4);
        Hollow stronger = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 12, 4);
        stronger.soul().setMaxReiryoku(401.0F);
        Mob idle = WhirlTests.husk(helper, 12.5, 12.5);
        Hollow practice = HollowPlayerTests.placed(helper, ModEntities.SPIDER_HOLLOW.get(), 12, 8);
        practice.makePractice(soul.getUUID(), helper.getLevel().getGameTime());
        List.of(husk, hollow, stronger, practice).forEach(mob -> mob.setTarget(soul));
        step(helper, soul, true);
        UtsusemiImage image = images(soul).getFirst();
        List<LivingEntity> after = Arrays.asList(husk.getTarget(), hollow.getTarget(), stronger.getTarget(), practice.getTarget(),
                idle.getTarget());
        helper.assertTrue(after.equals(Arrays.asList(image, image, soul, image, null)), "they were after " + after);
        float health = soul.getHealth();
        helper.assertTrue(husk.doHurtTarget(image) && image.isRemoved(), "the husk's blow did not burst it");
        helper.assertTrue(husk.getTarget() == null && hollow.getTarget() == null && soul.getHealth() == health,
                "burst, it is still fought, or harmed its soul");
        helper.assertTrue(KidoSmoke.lost(husk, soul) && KidoSmoke.lost(hollow, soul) && !KidoSmoke.lost(stronger, soul),
                "as it burst they knew at once where its soul was");
        helper.runAfterDelay(11, () -> {
            helper.assertFalse(KidoSmoke.lost(husk, soul) || KidoSmoke.lost(hollow, soul), "they never find the soul again");
            helper.succeed();
        });
    }

    /** Its own soul's arrow flies on through the image. */
    @GameTest(template = "field", batch = "utsusemi", timeoutTicks = 60)
    public static void itsSoulShootsThroughIt(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(15));
        step(helper, soul, true);
        UtsusemiImage image = images(soul).getFirst();
        Vec3 way = image.position().subtract(soul.position()).normalize();
        Arrow arrow = new Arrow(helper.getLevel(), soul, new ItemStack(Items.ARROW), null);
        Vec3 from = image.position().add(0.0, 1.0, 0.0).subtract(way.scale(2.0));
        arrow.moveTo(from);
        arrow.setNoGravity(true);
        arrow.shoot(way.x, 0.0, way.z, 1.0F, 0.0F);
        helper.getLevel().addFreshEntity(arrow);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(arrow.position().subtract(image.position()).dot(way) > 1.0 && !image.isRemoved(),
                    "the arrow is at " + arrow.position() + ", the image at " + image.position());
            helper.succeed();
        });
    }

    /** Left to itself, a husk walks to the image and strikes it down well before its time is up. */
    @GameTest(template = "field", batch = "utsusemi", timeoutTicks = 100)
    public static void aHuskGoesForTheImage(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(15));
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(8.25, 2.0, 5.0));
        // On the ground from its first tick: in the air it finds no way, looks for one again only a second later, and may
        // stroll off before that.
        husk.setOnGround(true);
        husk.setTarget(soul);
        step(helper, soul, true);
        UtsusemiImage image = images(soul).getFirst();
        helper.succeedWhen(() -> helper.assertTrue(image.isRemoved() && image.tickCount < 58,
                "after " + image.tickCount + " ticks the husk is " + husk.distanceTo(image) + " from it"));
    }

    /** The rise that brings a Shinigami to Hohō 15 tells it of the art; no other rise does, nor the same one a Human's. */
    @GameTest(template = "field", batch = "utsusemi")
    public static void itIsLearnedAtItsLevel(GameTestHelper helper) {
        ServerPlayer soul = SoulFormTests.joined(helper, soul(13));
        for (int level = 14; level <= 16; level++) {
            SoulLogic.addStatXp(soul, SoulLogic.get(soul), Stat.HOHO, SoulData.xpToNextLevel(level - 1));
            helper.assertTrue(SoulLogic.get(soul).level(Stat.HOHO) == level
                    && told(soul) == (level >= 15 ? 1 : 0), "at Hohō " + level + " it was told " + TestPlayers.chat(soul));
        }
        SoulData human = ShinigamiTests.soul(SoulState.HUMAN, 200.0F);
        human.setLevel(Stat.HOHO, 14);
        SoulFormTests.stood(helper, soul, human);
        SoulLogic.addStatXp(soul, human, Stat.HOHO, SoulData.xpToNextLevel(14));
        helper.assertTrue(told(soul) == 1 && !AdvancedArt.UTSUSEMI.knownTo(human), "a Human learned it");
        helper.succeed();
    }

    private static long told(ServerPlayer soul) {
        return TestPlayers.chat(soul).stream()
                .filter(line -> GateTests.says(line, "message.bleach.advanced_art.utsusemi", -1)).count();
    }
}
