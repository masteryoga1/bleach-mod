package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An Adjuchas's or a Vasto Lorde's leap, on the flash step key: it is no Sonído, which is an Arrancar's, but the spring of
 * the beast it still is, as Grimmjow's was among the Menos. It ends at the throat of the foe looked at, if there is one in
 * reach, and its claws strike whoever is on the way.
 */
public final class Pounce {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hollow_pounce"));
    /** The room left between it and the foe it leaps at. */
    private static final double SHORT = 0.4;
    /** How much higher or lower a foe may stand for the leap to run along the ground. */
    private static final double LEVEL = 1.5;
    /** How far past its own sides the claws reach on the way. */
    private static final double CLAWS = 0.4;
    private static final double PUSH = 0.5, THROW = 0.25;

    private Pounce() {
    }

    /** Whether this soul leaps: a Hollow that is an Adjuchas or a Vasto Lorde. */
    public static boolean knows(SoulData data) {
        return HollowPlayerLogic.isHollow(data) && HollowTier.of(data).ordinal() >= HollowTier.ADJUCHAS.ordinal();
    }

    private static boolean vasto(SoulData data) {
        return HollowTier.of(data) == HollowTier.VASTO_LORDE;
    }

    // ---- Numbers ----

    /** How far it leaps, in blocks: its form's reach, and more for its reiryoku, up to the most; a quarter less for each level of Slowness. */
    public static double reach(Player player, SoulData data) {
        double reach = Math.min(BleachConfig.get(BleachConfig.POUNCE_MAX_DISTANCE),
                BleachConfig.get(vasto(data) ? BleachConfig.POUNCE_VASTO_DISTANCE : BleachConfig.POUNCE_DISTANCE)
                        + BleachConfig.get(BleachConfig.POUNCE_DISTANCE_PER_ROOT) * Math.sqrt(Math.max(0.0F, data.maxReiryoku())));
        MobEffectInstance slowness = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return slowness == null ? reach : reach * Math.max(0.0, 1.0 - 0.25 * (slowness.getAmplifier() + 1));
    }

    public static float cost(SoulData data) {
        return (float) Math.max(1.0, BleachConfig.get(BleachConfig.POUNCE_COST) * data.maxReiryoku());
    }

    public static int restTicks(SoulData data) {
        return BleachConfig.get(vasto(data) ? BleachConfig.POUNCE_VASTO_REST : BleachConfig.POUNCE_REST);
    }

    /** What it does to each it strikes: a share of a blow by its hand, with its Hakuda if the hand is bare. */
    public static float harm(Player player, SoulData data) {
        double blow = player.getAttributeValue(Attributes.ATTACK_DAMAGE)
                + (player.getMainHandItem().isEmpty() ? SoulLogic.hakudaBonus(data) : 0.0F);
        return (float) (blow * BleachConfig.get(vasto(data) ? BleachConfig.POUNCE_VASTO_SHARE : BleachConfig.POUNCE_SHARE));
    }

    // ---- The leap ----

    /**
     * The flash step key, steered this way. {@link FlashStep#perform} has already turned away one that cannot move at all.
     * Steered ahead or not at all with a foe looked at in reach, it leaps at that one; else the way it is steered.
     *
     * @return how many it struck, or -1 if it did not leap
     */
    public static int perform(ServerPlayer player, SoulData data, float forward, float left, long now) {
        if (now - data.lastFlashStepAt < restTicks(data) || !FlashStep.hasItself(player, data)) {
            return -1;
        }
        float cost = cost(data);
        if (data.reiryoku() - cost < 0.5F) {
            FlashStep.refuse(player, "message.bleach.pounce.too_weak");
            return -1;
        }
        double reach = reach(player, data);
        if (reach < FlashStep.MIN_DISTANCE) {
            FlashStep.refuse(player, "message.bleach.flash_step.weighed_down");
            return -1;
        }
        boolean onFooting = ReishiFooting.isActive(player);
        boolean grounded = player.onGround() && !onFooting;
        Vec3 start = player.position();
        // Bound arms still let it leap, but not strike.
        boolean armed = !AspectEvents.armsShut(player);
        LivingEntity foe = armed && forward >= 0.0F && left == 0.0F ? BankaiArts.lookedAt(player, reach + player.getBbWidth()) : null;
        if (foe != null && !SpiritProjectiles.mayStrike(player, foe)) {
            foe = null;
        }
        FlashStep.DashPath path = foe != null ? towards(player, foe, reach, grounded, onFooting) : null;
        // A ledge or a stream may keep it from a foe it sees: then it leaps as it would with none.
        if (path == null || !FlashStep.reachable(start, path.end()) && !beside(player.getBoundingBox(), foe)) {
            foe = null;
            path = FlashStep.sweepFor(player, FlashStep.direction(player.getYRot(), player.getXRot(), forward, left, !grounded),
                    reach, grounded, onFooting);
            if (!FlashStep.reachable(start, path.end())) {
                FlashStep.refuse(player, "message.bleach.pounce.blocked");
                return -1;
            }
        }
        SoulLogic.trySpend(player, data, cost);
        data.lastFlashStepAt = now;
        ServerLevel level = player.serverLevel();
        AABB from = player.getBoundingBox();
        if (path.end().distanceToSqr(start) > 1.0E-6) {
            FlashStep.land(player, data, path, onFooting, grounded);
        }
        Vec3 way = path.end().subtract(start);
        PowerLooks.one(level, PowerLooks.step(PowerTint.SONIDO), start, way);
        PowerLooks.one(level, PowerLooks.step(PowerTint.SONIDO), path.end(), way);
        SpiritSenses.play(player, ModSounds.HOLLOW_POUNCE.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        int struck = armed ? strike(level, player, data, from, from.move(way), foe) : 0;
        if (struck > 0) {
            Milestones.grant(player, Milestones.POUNCE);
        }
        return struck;
    }

    /**
     * The way to this foe's side: along the ground if it stands about as high, else straight up or down at it through the
     * air. It goes nowhere if it is there already.
     */
    private static FlashStep.DashPath towards(ServerPlayer player, LivingEntity foe, double reach, boolean grounded, boolean onFooting) {
        Vec3 middle = player.getBoundingBox().getCenter();
        AABB body = foe.getBoundingBox();
        Vec3 way = new Vec3(Mth.clamp(middle.x, body.minX, body.maxX), Mth.clamp(middle.y, body.minY, body.maxY),
                Mth.clamp(middle.z, body.minZ, body.maxZ)).subtract(middle);
        boolean run = grounded && body.minY - player.getY() <= LEVEL && player.getY() - body.minY <= LEVEL;
        if (run) {
            way = way.multiply(1.0, 0.0, 1.0);
        }
        double far = Math.min(reach, way.length() - player.getBbWidth() * 0.5 - SHORT);
        return far <= 0.0 ? new FlashStep.DashPath(player.position(), grounded)
                : FlashStep.sweepFor(player, way.normalize(), far, run, onFooting);
    }

    /** Whether its claws reach this foe from here. */
    private static boolean beside(AABB body, LivingEntity foe) {
        return foe.getBoundingBox().intersects(body.inflate(SHORT + 0.35));
    }

    /** Everyone it may strike between these two places of its body, and the foe it leapt at if it came near enough to that one. */
    private static int strike(ServerLevel level, Player player, SoulData data, AABB from, AABB to, @Nullable LivingEntity foe) {
        double side = player.getBbWidth() * 0.5 + CLAWS;
        List<LivingEntity> met = new ArrayList<>(SpiritProjectiles.metBetween(level, from.getCenter(), to.getCenter(), side,
                each -> each != player && SpiritProjectiles.mayStrike(player, each)));
        if (foe != null && !met.contains(foe) && beside(to, foe)) {
            met.add(foe);
        }
        DamageSource blow = player.damageSources().source(DAMAGE, player);
        float harm = harm(player, data);
        PowerTint tint = PowerTint.black(SoulKind.HOLLOW.colour());
        Vec3 way = to.getCenter().subtract(from.getCenter()).multiply(1.0, 0.0, 1.0);
        if (way.lengthSqr() < 1.0E-4) {
            way = player.getLookAngle().multiply(1.0, 0.0, 1.0);
        }
        int struck = 0;
        for (LivingEntity each : met) {
            if (!each.hurt(blow, harm)) {
                continue;
            }
            each.knockback(PUSH, -way.x, -way.z);
            each.push(0.0, THROW * (1.0 - each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
            each.hurtMarked = true;
            PowerLooks.cut(each, player, tint, 1.8F);
            PowerLooks.blast(level, each.getBoundingBox().getCenter(), tint, 1.3F);
            struck++;
        }
        return struck;
    }
}
