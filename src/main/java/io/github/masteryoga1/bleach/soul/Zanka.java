package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * Zanka no Tachi, Ryūjin Jakka's Bankai: all his fire drawn into the edge of one burnt old blade. There is no flame to see
 * any more. To the east, the edge, Kyokujitsujin, goes through whatever it touches: no armour and no shield is in its way,
 * and with the Technique key it reaches further than the steel does. To the west, sneaking, the heat goes about him as a
 * robe, Zanjitsu Gokui: whoever comes near burns, and what is shot at him is gone before it is there.
 */
public final class Zanka {
    /** What the edge does. The robe's harm is Ryūjin Jakka's own fire. */
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("zanka_no_tachi"));
    private static final CeroBeam.Kind EDGE = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    /** How far the cut reaches, and half how wide it is; how far up and down it is drawn, in lines how far apart and wide. */
    private static final double REACH = 9.0, HIGH = 0.9, APART = 0.25;
    private static final float WIDE = 0.6F, DRAWN = 0.09F;
    private static final int SEEN = 8, WHITE = 0xFFF2C0;
    /** How near the robe burns, from his middle, and the ticks from one burning to the next; how hard it throws. */
    private static final double NEAR = 3.0, THROWS = 0.6;
    private static final int BURNS = 10;

    private Zanka() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Zanka::onBlow);
        bus.addListener(Zanka::onShield);
        bus.addListener(Zanka::onShot);
    }

    // ---- East ----

    /** Whether this is a blow of the edge itself, which no shield of any kind stops. */
    static boolean isEdge(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() instanceof Player wielder
                && !wielder.level().isClientSide() && BankaiForms.remnantFlame(wielder, SoulLogic.get(wielder));
    }

    private static void onBlow(LivingIncomingDamageEvent event) {
        if (isEdge(event.getSource())) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> 0.0F);
        }
    }

    private static void onShield(LivingShieldBlockEvent event) {
        if (event.getBlocked() && isEdge(event.getDamageSource())) {
            event.setBlocked(false);
        }
    }

    /** Kyokujitsujin: one cut before him, through all in its line. */
    static void cut(ServerLevel level, Player wielder, SoulData data) {
        cut(level, wielder, data, BleachConfig.get(BleachConfig.ZANKA_CUT_SHARE), REACH, WIDE, HIGH, SEEN);
    }

    /** A cut for this share, so far and so wide to each side, drawn so far up and down for so many ticks. */
    static void cut(ServerLevel level, Player wielder, SoulData data, double share, double reach, float wide, double high,
                    int seen) {
        Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
        float harm = ZanpakutoLogic.artDamage(data, share, true);
        CeroBeam.Shot shot = CeroBeam.fire(level, wielder, AaronieroArts.standIn(level, from), from, wielder.getLookAngle(),
                new CeroBeam.Spec(harm, reach, wide, 0.0F, 0.0F, 0, 0.0F, 0, 1, 0, false), EDGE);
        // One stroke, from over his shoulder to by his foot, so that he sees it too, who looks along it.
        Vec3 stroke = new Vec3(0.0, 1.0, 0.0).add(Vec3.directionFromRotation(0.0F, wielder.getYRot() + 90.0F).scale(0.4));
        for (double up = APART / 2.0 - high; up < high; up += APART) {
            Vec3 off = stroke.scale(up), by = shot.from().add(off);
            CeroBeam.trace(level, null, new CeroBeam.Shot(by, shot.to().add(off), false, false, List.of(), 0), DRAWN, WHITE, seen);
        }
        for (LivingEntity each : shot.struck()) {
            Vec3 at = each.getBoundingBox().getCenter();
            SpiritSenses.particles(level, ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 30, 0.3, 0.6, 0.3, 0.0);
        }
        SpiritSenses.play(wielder, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 1.0F, 0.6F, false);
    }

    // ---- West ----

    /** Puts the robe on until this game time. */
    static void robe(Player wielder, SoulData data, long until) {
        data.robedUntil = until;
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.zanjitsu_gokui"));
        SpiritSenses.play(wielder, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.5F, false);
    }

    /** Whether the heat is about him: for its time, while he holds the Bankai. Server side. */
    public static boolean robed(Player wielder, SoulData data) {
        return wielder.level().getGameTime() < data.robedUntil && BankaiForms.remnantFlame(wielder, data);
    }

    /** One tick of a soul that may be in the robe: whoever is near it burns, but not through stone. */
    public static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (data.robedUntil == SoulData.NEVER) {
            return;
        }
        if (now >= data.robedUntil || !BankaiForms.remnantFlame(wielder, data)) {
            data.robedUntil = SoulData.NEVER;
            SpiritSenses.play(wielder, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.6F, false);
            return;
        }
        Vec3 at = wielder.getBoundingBox().getCenter();
        if (now % BURNS == 0L) {
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.ZANKA_ROBE_SHARE), true);
            for (LivingEntity each : BankaiArts.within(level, wielder, at, NEAR)) {
                if (Ryujin.scorch(level, wielder, each, harm)) {
                    Vec3 back = wielder.position().subtract(each.position());
                    each.knockback(THROWS, back.x, back.z);
                    each.hurtMarked = true;
                }
            }
        }
        if (now % 2L == 0L) {
            SpiritSenses.particles(level, ParticleTypes.SMALL_FLAME, at.x, at.y - 0.4, at.z, 12, 0.45, 0.5, 0.45, 0.01);
            SpiritSenses.particles(level, ParticleTypes.WHITE_SMOKE, at.x, at.y + 0.9, at.z, 2, 0.3, 0.3, 0.3, 0.02);
        }
    }

    /**
     * What others shoot or throw at him burns up before it is there; only a trident is not spent so easily. What is all
     * reiatsu, as a Getsuga Tenshō or a dragon of ice, strikes by itself and never comes here.
     */
    private static void onShot(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level() instanceof ServerLevel level && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof Player wielder && !(shot instanceof ThrownTrident)
                && (shot.getOwner() == null || shot.getOwner() != wielder && !wielder.isAlliedTo(shot.getOwner()))
                && robed(wielder, SoulLogic.get(wielder))) {
            event.setCanceled(true);
            SpiritSenses.particles(level, ParticleTypes.LARGE_SMOKE, shot.getX(), shot.getY(), shot.getZ(), 6, 0.1, 0.1, 0.1, 0.0);
            shot.discard();
        }
    }
}
