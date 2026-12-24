package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GemelosGoal;
import io.github.masteryoga1.bleach.entity.SonidoImage;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Zommari's Gemelos Sonído ({@link GemelosGoal}): whom the five strike and when, and what ends them. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GemelosTests extends NamedEspadaSupport {
    private GemelosTests() {
    }

    /**
     * Test Z6. He would not begin at a foe he does not hunt, at one 8.6 blocks off or with 0 seconds in the config, and two
     * places walled off leave three. Refused his step he shows no pose and leaves no image. Begun, he and four images stand
     * apart about the middle, turned to it, his arms raised, and on the 24th tick alone a husk there is struck once, for 10
     * less armour. In each image's fifth one is struck 3.3 blocks out, not 4 out, nor behind stone, nor with that image cut
     * down; with all four so, he alone still strikes the middle. Kills: any of those gates dropped; images before the step;
     * a place through stone; another wind-up or damage, or the harm of more than one of them; the reach read from him;
     * stone ignored; a cut image that strikes.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 20)
    public static void theFiveCloseOnWhoStays(GameTestHelper helper) {
        Zommari his = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 8, 2, 3);
        Husk near = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, his, near));
        Vec3 middle = near.position();
        // He hunts it, but it is not in the level, so no blow of his meets it.
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, middle, new ArrayList<>());
        GemelosGoal ring = ring(his);
        his.setLastHurtByMob(near);
        his.setTarget(near);
        helper.assertTrue(his.mayArt(near) && !ring.canUse(), "he would begin at a foe he does not hunt");
        his.setTarget(foe);
        foe.setPos(middle.add(0.0, 0.0, 3.6));
        helper.assertTrue(his.mayArt(foe) && !ring.canUse(), "he would begin at a foe 8.6 blocks off");
        foe.setPos(middle);
        KidoTests.withConfig(BleachConfig.ZOMMARI_GEMELOS_SECONDS, 0,
                () -> helper.assertFalse(ring.canUse(), "turned off he would begin"));
        ZommariImageTests.stone(helper, 11, 8, Blocks.STONE);
        ZommariImageTests.stone(helper, 6, 10, Blocks.STONE);
        Vec3[] places = GemelosGoal.places(helper.getLevel(), his, middle, 0.0);
        helper.assertTrue(places[0] == null && places[2] == null && Arrays.stream(places).filter(Objects::nonNull).count()
                == GemelosGoal.LEAST, "with the first and the third walled off: " + Arrays.toString(places));
        ZommariImageTests.stone(helper, 11, 8, Blocks.AIR);
        ZommariImageTests.stone(helper, 6, 10, Blocks.AIR);

        helper.assertTrue(ring.canUse(), "he would not begin");
        ring.start();
        helper.assertTrue(!his.windingUp() && !ring.canContinueToUse() && ZommariImageTests.images(his).isEmpty(),
                "with no step he raised his arms or left an image");
        // His AI on for this alone, as his step needs it.
        his.setNoAi(false);
        ring.start();
        his.setNoAi(true);
        List<SonidoImage> images = ZommariImageTests.images(his);
        List<Entity> five = new ArrayList<>(images);
        five.add(his);
        helper.assertTrue(images.size() == 4 && his.raisesArms(), "his arms raised or not, he left " + images);
        for (Entity one : five) {
            Vec3 in = middle.subtract(one.position());
            helper.assertTrue(Math.abs(in.length() - 3.0) < 0.3
                            && Vec3.directionFromRotation(0.0F, one.getYRot()).dot(in.normalize()) > 0.99
                            && five.stream().allMatch(other -> other == one || other.distanceTo(one) > 3.0),
                    one + " is " + in + " from the middle, turned " + one.getYRot() + ", among " + five);
        }
        for (int tick = 1; tick < 24; tick++) {
            ring.tick();
        }
        helper.assertTrue(his.windingUp() && near.getHealth() == near.getMaxHealth(), "they struck before the 24th tick");
        ring.tick();
        DamageSource source = near.getLastDamageSource();
        float lost = near.getMaxHealth() - near.getHealth();
        helper.assertTrue(!his.windingUp() && source != null && source.is(Zommari.GEMELOS_DAMAGE)
                        && !source.is(DamageTypeTags.BYPASSES_COOLDOWN) && source.getEntity() == his
                        && source.getDirectEntity() instanceof Marker && lost > 9.0F && lost <= 10.0F,
                "on the 24th tick the husk at the middle lost " + lost + " to " + source);

        // Still that tick, so the images stand: they strike anew for each case.
        for (SonidoImage image : images) {
            Vec3 out = image.position().subtract(middle);
            struck(helper, ring, near, middle.add(out.scale(1.1)), true);
            struck(helper, ring, near, middle.add(out.scale(4.0 / 3.0)), false);
        }
        Vec3 out = images.get(0).position().subtract(middle), half = middle.add(out.scale(0.5));
        BlockPos between = helper.relativePos(BlockPos.containing(middle.add(out.scale(0.75))));
        ZommariImageTests.stone(helper, between.getX(), between.getZ(), Blocks.STONE);
        struck(helper, ring, near, half, false);
        ZommariImageTests.stone(helper, between.getX(), between.getZ(), Blocks.AIR);
        struck(helper, ring, near, half, true);
        images.forEach(foe::attack);
        struck(helper, ring, near, half, false);
        struck(helper, ring, near, middle, true);
        helper.succeed();
    }

    /**
     * Test Z7. Three of him begin about one husk, and an image one left before goes at once. Three ticks on, one image cut
     * down, the art and the others stand. Then a blow harms the first, the second's arms are bound and the third lets his
     * foe go: each art is over, none strikes, and two ticks on no image is left. Kills: a sixth of him; an image's burst
     * that ends it; each of those ends left out, or striking, or leaving its images.
     */
    @GameTest(template = "field", batch = "zommari", timeoutTicks = 40)
    public static void strikingTheTrueOneEndsIt(GameTestHelper helper) {
        Zommari harmed = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 8, 2, 3);
        Zommari bound = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 3, 2, 8);
        Zommari alone = espadaWithGoals(helper, ModEntities.ZOMMARI.get(), 13, 2, 8);
        Husk near = MenosTests.husk(helper, 8, 8);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, harmed, bound, alone, near));
        List<Zommari> three = List.of(harmed, bound, alone);
        Player foe = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, STRIKER, near.position(),
                new ArrayList<>());
        SonidoImage before = SonidoImage.leave(harmed, harmed.position(), 0.0F, 1000);
        for (Zommari his : three) {
            his.setTarget(foe);
            helper.assertTrue(ring(his).canUse(), "he would not begin");
            his.setNoAi(false);
            ring(his).start();
            his.setNoAi(true);
        }
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            helper.assertTrue(before.isRemoved(), "there were six of him");
            foe.attack(ZommariImageTests.images(harmed).get(0));
        }).thenIdle(1).thenExecute(() -> {
            helper.assertTrue(three.stream().allMatch(his -> ring(his).canContinueToUse()
                    && ZommariImageTests.images(his).size() == (his == harmed ? 3 : 4)), "a cut image ended the art, or more"
                    + " went with it");
            helper.assertTrue(strike(harmed, foe, 20.0F) && !harmed.windingUp(), "harmed, he winds up on");
            bound.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            alone.setTarget(null);
            for (Zommari his : three) {
                his.setLastHurtByMob(near);
                for (int tick = 0; tick < 24; tick++) {
                    ring(his).tick();
                }
            }
            helper.assertTrue(three.stream().noneMatch(Zommari::windingUp) && near.getHealth() == near.getMaxHealth(),
                    "bound or with no foe he winds up on, or an art that was over struck");
        }).thenIdle(2).thenExecute(() -> helper.assertTrue(three.stream()
                .allMatch(his -> ZommariImageTests.images(his).isEmpty()), "an image outlived its art")).thenSucceed();
    }

    private static GemelosGoal ring(Zommari his) {
        return his.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(GemelosGoal.class::isInstance).map(GemelosGoal.class::cast).findFirst().orElseThrow();
    }

    /** Asserts whether the husk, whole and standing here, is struck as they close. */
    private static void struck(GameTestHelper helper, GemelosGoal ring, Husk near, Vec3 at, boolean met) {
        near.setPos(at);
        near.setHealth(near.getMaxHealth());
        near.invulnerableTime = 0;
        helper.assertTrue(ring.close().equals(met ? List.of(near) : List.of()), "at " + at + " it is struck: " + !met);
    }
}
