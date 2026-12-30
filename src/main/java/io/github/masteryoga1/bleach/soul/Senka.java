package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.TrainingDummy;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Senka, the flash blossom: a flash step round behind the foe the soul looks at, and two thrusts of its zanpakutō so close
 * together that they look like one. They go through the Saketsu and the Hakusui, the two places a soul's power comes from, so
 * whoever lives through them has little of it for a while ({@link SaketsuEffect}). The step goes no further than the soul's
 * Shunpo, and is held by all that holds that ({@link FlashStep}).
 */
public final class Senka {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("senka"));
    private static final int THRUSTS = 2;
    /** How far from the foe's back the soul comes to stand, in blocks. */
    private static final double GAP = 0.5;
    /** How far below a foe that stands on the ground the ground behind it may be, in blocks: a fall that hurts nobody. */
    private static final double LONGEST_DROP = 3.0;

    private Senka() {
    }

    /** What it costs: a share of maximum reiryoku. */
    static float cost(SoulData data) {
        return (float) (BleachConfig.get(BleachConfig.SENKA_COST_FRACTION) * data.maxReiryoku());
    }

    /** The key was pressed with a zanpakutō in hand. The first check that fails is told, and nothing is paid. */
    static void perform(ServerPlayer player, SoulData data) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (!FlashStep.isFree(player) || !FlashStep.mayShunpo(player, data, now)) {
            return;
        }
        if (!AdvancedArt.SENKA.knownTo(data)) {
            AdvancedArt.SENKA.tellUnlearned(player);
            return;
        }
        if (BakudoEffect.bound(player) || player.hasEffect(ModEffects.AMOR_ARM)) {
            FlashStep.refuse(player, ShikaiEvents.Result.BOUND.messageKey());
            return;
        }
        // A blade gone out as petals, ash or water stabs nobody until it is back.
        if (data.cast != null || data.isGathering()) {
            FlashStep.refuse(player, ShikaiEvents.Result.BUSY.messageKey());
            return;
        }
        if (now < data.senkaReadyAt) {
            FlashStep.refuse(player, "message.bleach.senka.resting", (data.senkaReadyAt - now + 19L) / 20L);
            return;
        }
        if (data.reiryoku() - cost(data) < ZanpakutoLogic.RESERVE) {
            FlashStep.refuse(player, "message.bleach.flash_step.too_weak");
            return;
        }
        double reach = FlashStep.distanceFor(player, data);
        if (reach < FlashStep.MIN_DISTANCE) {
            FlashStep.refuse(player, "message.bleach.flash_step.weighed_down");
            return;
        }
        LivingEntity foe = BankaiArts.lookedAt(player, reach);
        if (foe == null) {
            FlashStep.refuse(player, "message.bleach.senka.nobody");
            return;
        }
        if (!leads(player, foe)) {
            FlashStep.refuse(player, "message.bleach.senka.no_way");
            return;
        }
        FlashStep.DashPath path = behind(player, foe);
        if (path == null) {
            FlashStep.refuse(player, "message.bleach.senka.no_room");
            return;
        }

        data.setReiryoku(data.reiryoku() - cost(data));
        data.senkaReadyAt = now + 20L * BleachConfig.get(BleachConfig.SENKA_COOLDOWN_SECONDS);
        data.lastFlashStepAt = now;
        Vec3 start = player.position();
        FlashStep.effects(level, player, start, path.end().subtract(start));
        level.playSound(player, start.x, start.y, start.z, ModSounds.FLASH_STEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        FlashStep.land(player, data, path, ReishiFooting.isActive(player), player.onGround());
        player.playNotifySound(ModSounds.FLASH_STEP.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
        player.lookAt(EntityAnchorArgument.Anchor.EYES,
                new Vec3(foe.getX(), Math.min(player.getEyeY(), foe.getEyeY()), foe.getZ()));
        player.swing(InteractionHand.MAIN_HAND, true);
        player.resetAttackStrengthTicker();
        ShikaiEvents.speak(player, Component.translatable("speech.bleach.senka"));
        thrust(level, player, data, foe, now);
        Milestones.grant(player, Milestones.SENKA);
    }

    /**
     * Whether the soul's body could get to this one at all, as a step would: running, straight through the air, or up and
     * then over, or over and then down. What it only sees through a window or a fence it cannot step round.
     */
    static boolean leads(ServerPlayer player, LivingEntity foe) {
        Vec3 way = foe.position().subtract(player.position());
        // Up by whole quarters, as a step goes, or it stops short of the ledge the foe stands on.
        Vec3 over = new Vec3(way.x, 0.0, way.z), rise = new Vec3(0.0, Math.ceil(4.0 * way.y) / 4.0, 0.0);
        AABB here = player.getBoundingBox();
        Entity base = foe.getRootVehicle();
        // One that is solid, such as a boat, is come to and not into.
        AABB there = base.canBeCollidedWith() ? base.getBoundingBox().inflate(0.3) : base.getBoundingBox();
        return player.onGround() && moved(player, here, over, true).intersects(there)
                || moved(player, here, way, false).intersects(there)
                || moved(player, moved(player, here, way.y > 0.0 ? rise : over, false), way.y > 0.0 ? over : rise, false)
                .intersects(there);
    }

    /** Where the soul's body ends if it goes this way from here, as far as it fits. */
    private static AABB moved(ServerPlayer player, AABB from, Vec3 way, boolean grounded) {
        Vec3 end = FlashStep.sweepFrom(player, from, way.normalize(), way.length(), grounded, ReishiFooting.isActive(player)).end();
        return player.getDimensions(player.getPose()).makeBoundingBox(end);
    }

    /**
     * Where the soul would stand behind this body, by its trunk and not its head: straight out from its middle, on foot if
     * it is, or null if a wall, a drop or the like leaves no room there. Behind one that rides, that is behind
     * what it rides too; and what is solid, such as a boat, the way begins at the edge of.
     */
    @Nullable
    static FlashStep.DashPath behind(ServerPlayer player, LivingEntity foe) {
        Entity base = foe.getRootVehicle();
        double touching = (Math.max(base.getBbWidth(), foe.getBbWidth()) + player.getBbWidth()) / 2.0;
        Vec3 back = Vec3.directionFromRotation(0.0F, foe.yBodyRot + 180.0F);
        double from = base.canBeCollidedWith() ? touching : 0.0;
        Vec3 start = new Vec3(foe.getX(), base.getY(), foe.getZ()).add(back.scale(from));
        FlashStep.DashPath path = FlashStep.sweepFrom(player, player.getDimensions(Pose.STANDING).makeBoundingBox(start), back,
                touching + GAP - from, base.onGround(), ReishiFooting.isActive(player));
        Vec3 gone = path.end().subtract(start);
        // It never steps off a ledge its foe has its back to.
        boolean drops = base.onGround() && !path.supported() && player.level().noCollision(player,
                player.getDimensions(Pose.STANDING).makeBoundingBox(path.end()).expandTowards(0.0, -LONGEST_DROP, 0.0));
        return gone.horizontalDistance() + from >= touching - 1.0E-3 && gone.lengthSqr() > 0.0 && !drops ? path : null;
    }

    /** The two thrusts, and what they leave in one that they harmed and that lives. */
    private static void thrust(ServerLevel level, ServerPlayer player, SoulData data, LivingEntity foe, long now) {
        float harm = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * SoulLogic.zanjutsuMultiplier(data) * RoyalGifts.edge(player, data)
                * BleachConfig.get(BleachConfig.SENKA_THRUST_SHARE));
        DamageSource source = CeroBeam.sourceOf(level, player, null, new CeroBeam.Kind(DAMAGE, true, 1));
        Vec3 at = foe.getBoundingBox().getCenter();
        boolean pierced = false;
        for (int i = 0; i < THRUSTS && foe.isAlive(); i++) {
            pierced |= foe.hurt(source, harm);
        }
        SpiritSenses.play(foe, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.9F, 1.5F, false);
        SpiritSenses.particles(level, ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.25, 0.3, 0.25, 0.25);
        if (!pierced) {
            return;
        }
        if (!(foe instanceof TrainingDummy) && !SoulEvents.teachesNothing(foe)) {
            int xp = BleachConfig.get(BleachConfig.SENKA_XP);
            SoulLogic.addStatXp(player, data, Stat.HOHO, xp);
            SoulLogic.addStatXp(player, data, Stat.ZANJUTSU, xp);
        }
        int sealed = 20 * BleachConfig.get(BleachConfig.SENKA_SEALED_SECONDS);
        if (!foe.isAlive() || sealed <= 0 || !foe.addEffect(new MobEffectInstance(ModEffects.SAKETSU, sealed, 0, false, false,
                true), player)) {
            return;
        }
        if (SoulLogic.hasSoul(foe)) {
            SoulLogic.drawOff(SoulLogic.get(foe), BleachConfig.get(BleachConfig.SENKA_DRAWN_FRACTION), now);
        }
        if (foe instanceof ServerPlayer pierce && SoulLogic.seesSpirits(pierce)) {
            pierce.displayClientMessage(Component.translatable("message.bleach.senka.pierced").withStyle(ChatFormatting.RED), true);
        }
    }

    /** Whether this soul holds a blade it can do it with. */
    static boolean armed(ServerPlayer player) {
        return player.getMainHandItem().is(BleachTags.ZANPAKUTO);
    }
}
