package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullHollowArts;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoLogic;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what a Visored's whole Hollow can do ({@link FullHollowArts}): its Cero, its Sonído, its roar, Cero Creciente. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FullHollowArtsTests {
    /** In the field, facing south. */
    private static final Vec3 SPOT = new Vec3(8.5, 2.0, 4.5);

    private FullHollowArtsTests() {
    }

    /** This soul made a Visored whose Hollow is out whole under its hand; no mask was ever worn long. */
    private static void whole(GameTestHelper helper, Player player) {
        long now = HollowPlayerTests.now(helper);
        SoulData data = SoulLogic.get(player);
        VisoredLogic.setRecord(data, VisoredLogic.record(data).withRootedAt(now - 24_000L).withSubduedAt(now - 1L));
        helper.assertTrue(FullHollow.enter(player, data, now) && FullHollow.in(data), "the whole Hollow did not come out");
    }

    private static Player wielder(GameTestHelper helper) {
        Player player = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU);
        SoulData data = SoulLogic.get(player);
        data.setMaxReiryoku(800.0F);
        data.setReiryoku(800.0F);
        Vec3 at = helper.absoluteVec(SPOT);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setOnGround(true);
        return player;
    }

    private static List<CeroBeam> beams(GameTestHelper helper, Player player) {
        return helper.getLevel().getEntitiesOfClass(CeroBeam.class, player.getBoundingBox().inflate(6.0),
                beam -> beam.owner() == player);
    }

    private static void end(GameTestHelper helper, Player player) {
        SoulData data = SoulLogic.get(player);
        HollowCero.cancel(player, data);
        VisoredEvents.endAll(player, data, HollowPlayerTests.now(helper));
        beams(helper, player).forEach(Entity::discard);
    }

    /** Twice the masked one's harm in half its time, however short a time masks were worn. */
    @GameTest(template = "field")
    public static void theCeroFromTheHorns(GameTestHelper helper) {
        Player player = wielder(helper);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        VisoredLogic.setRecord(data, VisoredLogic.record(data).withRootedAt(now - 24_000L).withSubduedAt(now - 1L));
        CeroBeam.Spec masked = HollowCero.spec(data, HollowTier.GILLIAN);
        float black = VisoredLogic.getsugaFactor(data);
        whole(helper, player);
        try {
            CeroBeam.Spec horns = HollowCero.spec(data, HollowTier.GILLIAN);
            HollowPlayerTests.assertClose(helper, horns.damage(), 2.0 * masked.damage(), "its harm");
            helper.assertTrue(horns.chargeTicks() == Math.round(masked.chargeTicks() / 2.0F), "it gathers for "
                    + horns.chargeTicks() + " ticks, the masked one " + masked.chargeTicks());
            HollowPlayerTests.assertClose(helper, black, 1.0, "the Getsuga Tenshō unmasked");
            HollowPlayerTests.assertClose(helper, VisoredLogic.getsugaFactor(data), 2.0, "the Getsuga Tenshō in the form");
            HollowCero.Refusal refusal = HollowCero.start(player, data, now);
            helper.assertTrue(refusal == null && HollowCero.charging(data), "the horns gathered none: " + refusal);
        } finally {
            end(helper, player);
        }
        helper.assertFalse(VisoredLogic.maskedCero(data), "out of the form it still has the Cero");
        helper.succeed();
    }

    /** What is near is hurt, slowed and thrown back, and an arrow turns round; what is far is not. Then it rests. */
    @GameTest(template = "field")
    public static void theRoar(GameTestHelper helper) {
        Player player = wielder(helper);
        SoulData data = SoulLogic.get(player);
        long now = HollowPlayerTests.now(helper);
        Husk near = WhirlTests.husk(helper, 8.5, 7.5), far = WhirlTests.husk(helper, 8.5, 14.5);
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        arrow.setPos(player.getX(), player.getY() + 1.0, player.getZ() + 4.0);
        arrow.setDeltaMovement(0.0, 0.0, -1.5);
        helper.getLevel().addFreshEntity(arrow);
        GetsugaTensho crescent = GetsugaTensho.launch(helper.getLevel(), far, player.position().add(0.0, 1.0, 5.0),
                new Vec3(0.0, 0.0, -1.0), 0.0F, 1.0F, 20, ItemStack.EMPTY, 0);
        whole(helper, player);
        try {
            float before = data.reiryoku();
            FullHollowArts.Roar roar = FullHollowArts.roar(player, data, now);
            helper.assertTrue(roar == FullHollowArts.Roar.ROARED, "it did not roar: " + roar);
            HollowPlayerTests.assertClose(helper, before - data.reiryoku(), 40.0, "what a roar costs at 800");
            HollowPlayerTests.assertClose(helper, 100.0 - near.getHealth(), FullHollowArts.roarDamage(data), "its harm");
            helper.assertTrue(near.getDeltaMovement().z > 0.5 && near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "one near was left at " + near.getDeltaMovement());
            helper.assertTrue(arrow.getDeltaMovement().z > 1.0, "the arrow flies on at " + arrow.getDeltaMovement());
            helper.assertTrue(crescent.getDeltaMovement().z < 0.0, "a Getsuga Tenshō turned round");
            helper.assertTrue(far.getHealth() == 100.0F && !far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it reached too far");
            helper.assertTrue(FullHollowArts.roar(player, data, now + 299L) == FullHollowArts.Roar.ROAR_RESTING
                    && FullHollowArts.roar(player, data, now + 300L) == FullHollowArts.Roar.ROARED, "it rests for another time");
            player.addEffect(new MobEffectInstance(ModEffects.LIQUID, 20));
            helper.assertTrue(FullHollowArts.roar(player, data, now + 1_000L) == FullHollowArts.Roar.LIQUID, "a puddle roared");
            player.removeEffect(ModEffects.LIQUID);
            data.setReiryoku(1.0F);
            helper.assertTrue(FullHollowArts.roar(player, data, now + 1_000L) == FullHollowArts.Roar.ROAR_WEAK,
                    "it roared with nothing to roar with");
            end(helper, player);
            // By itself it does not listen.
            VisoredLogic.setRecord(data, VisoredLogic.record(data).withMaskReadyAt(ShinigamiProgress.NEVER));
            helper.assertTrue(FullHollow.wake(player, data, now), "it did not come by itself");
            helper.assertTrue(FullHollowArts.roar(player, data, now + 1_000L) == FullHollowArts.Roar.WILD
                    && HollowCero.start(player, data, now + 1_000L) == HollowCero.Refusal.WILD, "it listened");
        } finally {
            end(helper, player);
            arrow.discard();
            crescent.discard();
        }
        helper.succeed();
    }

    /** A Getsuga Tenshō gathered in full takes a Cero with it; the next, while the Cero rests, goes alone. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void ceroCreciente(GameTestHelper helper) {
        Player player = wielder(helper);
        SoulData data = SoulLogic.get(player);
        Husk foe = WhirlTests.husk(helper, 8.5, 8.5);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        foe.setHealth(1_000.0F);
        whole(helper, player);
        ShikaiEvents.Result release = ShikaiEvents.release(player);
        helper.assertTrue(release == ShikaiEvents.Result.RELEASED, "Zangetsu's release gave " + release);
        ShikaiEvents.GatherResult gather = ShikaiEvents.gather(player);
        helper.assertTrue(gather == ShikaiEvents.GatherResult.GATHERING, "the Getsuga Tenshō did not gather: " + gather);
        helper.runAfterDelay(BleachConfig.get(BleachConfig.GETSUGA_FULL_CHARGE_TICKS) + 1L, () -> {
            try {
                float before = data.reiryoku();
                GetsugaTensho crescent = ShikaiEvents.fire(player);
                helper.assertTrue(crescent != null, "no Getsuga Tenshō");
                List<CeroBeam> beams = beams(helper, player);
                helper.assertTrue(beams.size() == 1 && beams.get(0).isFired(), "with it went " + beams);
                helper.assertTrue(before - data.reiryoku() > HollowCero.cost(data), "the Cero went for nothing");
                HollowCero.Refusal again = HollowCero.start(player, data, HollowPlayerTests.now(helper));
                helper.assertTrue(again == HollowCero.Refusal.COOLDOWN, "right after it a Cero gave " + again);
                float cero = 1_000.0F - foe.getHealth();
                HollowPlayerTests.assertClose(helper, cero, HollowCero.damage(data, HollowTier.GILLIAN), "the Cero's harm");
                float both = cero + ZanpakutoLogic.getsugaDamage(data, 1.0F);
                helper.runAfterDelay(10, () -> {
                    HollowPlayerTests.assertClose(helper, 1_000.0 - foe.getHealth(), both, "what the two did together");
                    helper.succeed();
                });
            } finally {
                end(helper, player);
            }
        });
    }

    /** Aimed at a foe it ends behind its back, looking at it, with no Hohō at all; aimed at none it goes further than Shunpo. */
    @GameTest(template = "field", batch = "full_hollow_sonido", timeoutTicks = 60)
    public static void itsSonido(GameTestHelper helper) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 400.0F);
        ServerPlayer player = SoulFormTests.joined(helper, soul);
        Husk foe = WhirlTests.husk(helper, 8.25, 4.0);
        Vec3 from = helper.absoluteVec(SoulFormTests.HERE);
        player.teleportTo(from.x, from.y, from.z);
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getEyePosition());
        player.setOldPosAndRot();
        player.yHeadRotO = player.getYHeadRot();
        Vec3 way = player.position().subtract(foe.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        foe.setYRot(yaw);
        foe.setYBodyRot(yaw);
        foe.setYHeadRot(yaw);
        foe.setOnGround(true);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue(data.level(Stat.HOHO) == 0, "it has some Hohō");
        whole(helper, player);
        try {
            helper.assertTrue(FullHollowArts.reach(player, data) > FlashStep.distanceFor(player, data) * 1.4, "it goes no further");
            FlashStep.perform(player, 0.0F, 0.0F);
            Vec3 to = foe.getEyePosition().subtract(player.getEyePosition());
            helper.assertTrue(player.position().subtract(foe.position()).dot(way) < 0.0 && to.horizontalDistance() < 1.6
                    && player.getLookAngle().dot(to.normalize()) > 0.8, "it ended at " + player.position() + " looking "
                    + player.getLookAngle() + ", the foe at " + foe.position() + "; " + TestPlayers.actionBar(player));
        } finally {
            end(helper, player);
        }
        helper.succeed();
    }
}
