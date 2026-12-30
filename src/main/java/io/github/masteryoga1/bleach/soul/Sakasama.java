package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * Sakasama no Sekai, the inverted world, in which {@link Sakanade} has whoever bears {@link InvertedEffect}. A creature in it
 * walks away from what it goes for, strikes behind itself, and shoots over its own shoulder; whoever raises a shield in it
 * stops what comes from behind, and nothing from before. A player's own client turns the world round for him, so he aims and
 * walks as he can, and his blows land where he sees them land.
 */
public final class Sakasama {
    /** How far behind itself a creature strikes, from its side. */
    private static final double BEHIND = 2.0;
    /** The key of the wariness of one who has just been in it. */
    private static final String WARY = "sakanade";
    /** Whether a blow is being turned round now: it is turned once. */
    private static boolean turning;

    private Sakasama() {
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGHEST, Sakasama::onIncomingDamage);
        bus.addListener(Sakasama::onJoin);
        bus.addListener(Sakasama::onShieldBlock);
    }

    /** Whether this body is in it: not one that the mist of Sakanade's Bankai has ({@link Fusagari#misted}). */
    public static boolean inverted(@Nullable LivingEntity body) {
        return body != null && body.hasEffect(ModEffects.INVERTED) && !Fusagari.misted(body);
    }

    /**
     * Has this body be in it for these seconds, or the share of them that its reiatsu leaves, as of a Bakudō. It fails on
     * whom no Bakudō of his would hold, and on one who has just been in it.
     */
    static boolean turn(Player wielder, LivingEntity each, double seconds, long now) {
        int ticks = SpiritArts.lasts(wielder, each, seconds);
        if (ticks == 0 || each instanceof InnerHollow || !KidoLogic.mayBind(wielder, each) || KidoLogic.wary(each, WARY, now)
                || !each.addEffect(new MobEffectInstance(ModEffects.INVERTED, ticks, 0, false, false, false), wielder)) {
            return false;
        }
        KidoLogic.markWary(each, WARY, now, ticks);
        return true;
    }

    /** The way a creature in it goes, which means to go this way. A player's client turns his own steps round. */
    public static Vec3 steps(LivingEntity body, Vec3 way) {
        return body instanceof Mob && inverted(body) ? way.reverse() : way;
    }

    /** A creature's own blow falls on nobody before it, but on who is nearest behind it, if anybody is. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (turning || !BakudoEffect.ownBlow(source) || !(source.getEntity() instanceof Mob mob) || !inverted(mob)) {
            return;
        }
        event.setCanceled(true);
        LivingEntity other = behind(mob, event.getEntity());
        if (other != null) {
            turning = true;
            try {
                other.hurt(source, meant(event));
            } finally {
                turning = false;
            }
        }
    }

    /** What this blow was before the difficulty weighed it for a player: {@link Player#hurt} weighs it for the next anew. */
    private static float meant(LivingIncomingDamageEvent event) {
        float amount = event.getAmount();
        if (!(event.getEntity() instanceof Player) || !event.getSource().scalesWithDifficulty()) {
            return amount;
        }
        return switch (event.getEntity().level().getDifficulty()) {
            case EASY -> Math.max(amount, 2.0F * amount - 2.0F);
            case HARD -> amount / 1.5F;
            default -> amount;
        };
    }

    /** Whom it may strike and who stands nearest it, on the side away from that one. */
    @Nullable
    private static LivingEntity behind(Mob mob, LivingEntity before) {
        Vec3 way = flat(mob, before);
        return SpiritProjectiles.creaturesIn(mob.level(), mob.getBoundingBox().inflate(BEHIND), each -> each != before
                        && !each.isSpectator() && SpiritProjectiles.mayStrike(mob, each) && flat(mob, each).dot(way) < -0.5)
                .stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    private static Vec3 flat(LivingEntity from, LivingEntity to) {
        return to.position().subtract(from.position()).multiply(1.0, 0.0, 1.0).normalize();
    }

    /** What a creature in it shoots goes the other way, as what it fires does ({@link #steps}). */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && !event.loadedFromDisk() && event.getEntity() instanceof Projectile shot
                && shot.tickCount == 0 && shot.getOwner() instanceof Mob mob && inverted(mob)) {
            shot.setDeltaMovement(shot.getDeltaMovement().reverse());
            shot.setYRot(shot.getYRot() + 180.0F);
            shot.setXRot(-shot.getXRot());
            shot.yRotO = shot.getYRot();
            shot.xRotO = shot.getXRot();
        }
    }

    /** A shield that is up in it keeps off what comes from behind, and nothing from before. */
    private static void onShieldBlock(LivingShieldBlockEvent event) {
        DamageSource source = event.getDamageSource();
        if (inverted(event.getEntity()) && event.getEntity().isBlocking() && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && source.getSourcePosition() != null
                && !(source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0)) {
            event.setBlocked(!event.getOriginalBlock());
        }
    }
}
