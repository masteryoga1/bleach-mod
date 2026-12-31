package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * What a Visored's Hollow can do while it is out whole ({@link FullHollow}), as Ichigo's did against Ulquiorra (Ch. 349,
 * 350): a Cero from between its horns, stronger and sooner gathered than the mask's ({@link HollowCero#spec}); Sonído in
 * place of Shunpo, which comes out behind the foe it is aimed at ({@link #step}); a roar that throws back what stands about
 * it ({@link #roar}, sneak and the Cero key); and Cero Creciente, the Cero loosed with a full Getsuga Tenshō as one
 * ({@link #creciente}). Only its host uses them: while it does as it likes, it is told so.
 */
public final class FullHollowArts {
    public static final ResourceKey<DamageType> ROAR_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("full_hollow_roar"));
    private static final CeroBeam.Kind ROAR = new CeroBeam.Kind(ROAR_DAMAGE, true, Integer.MAX_VALUE);
    private static final String MESSAGE = "message.bleach.full_hollow.";
    /** Below this length a push has no way of its own to go. */
    private static final double FLAT_EPSILON = 1.0E-4;
    private static final double ROAR_LIFT = 0.35;
    private static final int ROAR_RINGS = 3, ROAR_POINTS = 24;

    /** What came of a roar. Every one but {@link #ROARED} is told in grey. */
    public enum Roar {
        ROARED, WILD, HELD, LIQUID, BUSY, ROAR_RESTING, ROAR_WEAK;

        /** {@code message.bleach.full_hollow.<name>}. */
        public String messageKey() {
            return MESSAGE + name().toLowerCase(Locale.ROOT);
        }
    }

    private FullHollowArts() {
    }

    // ---- Sonído ----

    /** How far its Sonído goes, in blocks: its Shunpo's reach, further. */
    public static double reach(Player player, SoulData data) {
        return FlashStep.distanceFor(player, data) * BleachConfig.get(BleachConfig.FULL_HOLLOW_SONIDO_DISTANCE);
    }

    /** Ticks from one to the next: a share of its Shunpo's. */
    public static int restTicks(SoulData data) {
        return (int) Math.ceil(ShinigamiLogic.flashStepCooldownTicks(data) * BleachConfig.get(BleachConfig.FULL_HOLLOW_SONIDO_REST));
    }

    /**
     * The flash step key in the whole form: Sonído, at Shunpo's cost, whatever Hohō its host has. Steered ahead or not at
     * all while a foe within reach is looked at, it comes out behind that one if there is room, facing it; else it goes the
     * way it is steered.
     */
    static void step(ServerPlayer player, SoulData data, float forward, float left, long now) {
        if (now - data.lastFlashStepAt < restTicks(data)) {
            return;
        }
        float cost = FlashStep.costFor(player, data);
        if (data.reiryoku() - cost < 0.5F) {
            FlashStep.refuse(player, "message.bleach.flash_step.too_weak");
            return;
        }
        double reach = reach(player, data);
        if (reach < FlashStep.MIN_DISTANCE) {
            FlashStep.refuse(player, "message.bleach.flash_step.weighed_down");
            return;
        }
        boolean onFooting = ReishiFooting.isActive(player);
        boolean grounded = player.onGround() && !onFooting;
        Vec3 start = player.position();
        LivingEntity foe = forward >= 0.0F && left == 0.0F ? BankaiArts.lookedAt(player, reach) : null;
        FlashStep.DashPath path = foe != null && CeroBeam.mayStrike(player, foe) && Senka.leads(player, foe)
                ? Senka.behind(player, foe) : null;
        if (path == null) {
            foe = null;
            path = FlashStep.sweepFor(player, FlashStep.direction(player.getYRot(), player.getXRot(), forward, left, !grounded),
                    reach, grounded, onFooting);
            if (!FlashStep.reachable(start, path.end())) {
                FlashStep.refuse(player, "message.bleach.flash_step.blocked");
                return;
            }
        }
        SoulLogic.trySpend(player, data, cost);
        Sonido.stepped(data, now);
        SoulLogic.addStatXp(player, data, Stat.HOHO, BleachConfig.get(BleachConfig.SHUNPO_HOHO_XP));
        ServerLevel level = player.serverLevel();
        Sonido.effects(level, start, path.end());
        FlashStep.land(player, data, path, onFooting, grounded);
        if (foe != null) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES,
                    new Vec3(foe.getX(), Math.min(player.getEyeY(), foe.getEyeY()), foe.getZ()));
        }
    }

    // ---- The roar ----

    /** Sneak and the Cero key in the whole form: it roars, or its host is told why not. */
    public static Roar roar(Player player, SoulData data, long now) {
        Roar result = tryRoar(player, data, now);
        if (result != Roar.ROARED) {
            player.displayClientMessage((result == Roar.ROAR_RESTING
                    ? Component.translatable(result.messageKey(), Math.max(1L, VisoredLogic.secondsUntil(data.roarReadyAt, now)))
                    : Component.translatable(result.messageKey())).withStyle(ChatFormatting.GRAY), true);
        }
        return result;
    }

    private static Roar tryRoar(Player player, SoulData data, long now) {
        if (FullHollow.wild(data)) {
            return Roar.WILD;
        }
        if (Negacion.held(player)) {
            return Roar.HELD;
        }
        if (player.hasEffect(ModEffects.LIQUID)) {
            return Roar.LIQUID;
        }
        if (HollowCero.charging(data) || data.isGathering() || !player.isAlive() || player.isSpectator()
                || !(player.level() instanceof ServerLevel level)) {
            return Roar.BUSY;
        }
        if (now < data.roarReadyAt) {
            return Roar.ROAR_RESTING;
        }
        float cost = (float) (BleachConfig.get(BleachConfig.FULL_HOLLOW_ROAR_COST) * data.maxReiryoku());
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            return Roar.ROAR_WEAK;
        }
        data.setReiryoku(data.reiryoku() - cost);
        data.roarReadyAt = now + BleachConfig.get(BleachConfig.FULL_HOLLOW_ROAR_COOLDOWN_SECONDS) * 20L;
        double radius = BleachConfig.get(BleachConfig.FULL_HOLLOW_ROAR_RADIUS);
        Vec3 from = player.getEyePosition();
        float harm = roarDamage(data);
        for (LivingEntity each : BankaiArts.within(level, player, from, radius)) {
            // Struck first: a blow pushes a little of its own, and the roar's push is the last word.
            BankaiArts.strike(level, player, each, ROAR, from, harm);
            throwBack(player, each);
            int ticks = BleachConfig.get(BleachConfig.FULL_HOLLOW_ROAR_SLOW_SECONDS) * 20;
            if (each.isAlive() && ticks > 0) {
                each.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1), player);
            }
        }
        turnShots(level, player, from, radius);
        SpiritSenses.play(player, SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 2.0F, 0.5F, false);
        SpiritSenses.play(player, SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1.2F, 1.4F, false);
        SpiritSenses.particles(level, ParticleTypes.SONIC_BOOM, player.getX(), player.getY(0.6), player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        for (int ring = 1; ring <= ROAR_RINGS; ring++) {
            double out = radius * ring / ROAR_RINGS;
            for (int i = 0; i < ROAR_POINTS; i++) {
                double turn = Math.PI * 2.0 * i / ROAR_POINTS;
                SpiritSenses.particles(level, ParticleTypes.CLOUD, player.getX() + out * Math.cos(turn), player.getY(0.4),
                        player.getZ() + out * Math.sin(turn), 1, 0.1, 0.1, 0.1, 0.02);
            }
        }
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.FULL_HOLLOW_ROAR);
        }
        return Roar.ROARED;
    }

    /** The harm of a roar: a share of the form's own Cero's. */
    public static float roarDamage(SoulData data) {
        return (float) (HollowCero.damage(data, HollowTier.GILLIAN) * BleachConfig.get(BleachConfig.FULL_HOLLOW_ROAR_DAMAGE));
    }

    private static void throwBack(Player player, LivingEntity each) {
        Vec3 away = each.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
        if (away.lengthSqr() < FLAT_EPSILON) {
            away = player.getLookAngle().multiply(1.0, 0.0, 1.0);
        }
        if (away.lengthSqr() >= FLAT_EPSILON) {
            each.knockback(BleachConfig.get(BleachConfig.FULL_HOLLOW_ROAR_PUSH), -away.x, -away.z);
            each.push(0.0, ROAR_LIFT * (1.0 - each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
            each.hurtMarked = true;
        }
    }

    /**
     * Arrows and the like in the air about it, not its host's own or a friend's, fly back the way they came. Not a Getsuga Tenshō, which is
     * no thing thrown: it cuts on, and only forward of where it was swung.
     */
    private static void turnShots(ServerLevel level, Player player, Vec3 from, double radius) {
        List<Projectile> shots = level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(radius),
                shot -> !(shot instanceof GetsugaTensho) && shot.getOwner() != player && !Friends.spares(player, shot.getOwner()) && shot.getDeltaMovement().lengthSqr() > FLAT_EPSILON
                        && shot.position().distanceToSqr(from) <= radius * radius);
        for (Projectile shot : shots) {
            shot.setDeltaMovement(shot.getDeltaMovement().scale(-1.0));
            shot.hurtMarked = true;
        }
    }

    // ---- Cero Creciente ----

    /**
     * A Getsuga Tenshō loosed fully gathered in the whole form takes the Cero with it, if the Cero has had its rest and can
     * be paid for: both go out at once, as Cero Creciente (Ch. 676). Null, and only the Getsuga goes, if not.
     */
    @Nullable
    static CeroBeam creciente(Player player, SoulData data, float charge, long now) {
        if (charge < 1.0F || !FullHollow.in(data) || FullHollow.wild(data) || !HollowCero.ready(player, data, now)
                || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        CeroBeam beam = CeroBeam.charge(level, player, HollowCero.spec(data, HollowTier.GILLIAN));
        if (beam == null) {
            return null;
        }
        beam.fireNow();
        if (!beam.isFired()) {
            return null;
        }
        HollowCero.pay(data, now);
        // The crescent is right behind, and does its whole harm too.
        CeroBeam.Shot shot = beam.lastShot();
        if (shot != null) {
            shot.struck().forEach(each -> each.invulnerableTime = 0);
        }
        ShikaiEvents.speak(player, Component.translatable("speech.bleach.cero_creciente"));
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.CERO_CRECIENTE);
        }
        return beam;
    }
}
