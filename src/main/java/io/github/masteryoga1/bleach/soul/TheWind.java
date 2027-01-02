package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.entity.LetztPfeil;
import io.github.masteryoga1.bleach.entity.SeeleSchneiderPfeil;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * "W", The Wind: for a few seconds whatever is meant for its bearer winds away from him, a blow, a blade, a beam or an
 * arrow, and his own arrows wind their way to whoever stands near their path. In Vollständig what comes at him winds all the
 * way round, back to who sent it. What no creature does to him, such as a fall or a fire, it leaves alone.
 */
public final class TheWind implements SchriftArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_wind"));
    static final SchriftArt ART = new TheWind();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** How far from its way an arrow finds a creature, how near to its way that must lie, and the share it turns in a tick. */
    private static final double FINDS = 14.0, AHEAD = 0.5, TURNS = 0.28;
    /** Whether a blow is winding back now: it does so once. */
    private static boolean winding;

    private TheWind() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        data.windUntil = now + Math.round(BleachConfig.get(BleachConfig.WIND_SECONDS) * 20.0 * SchriftLogic.strength(data));
        SpiritSenses.play(bearer, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.5F, 0.8F, false);
        return null;
    }

    /** Whether the wind is about this soul now. Server side. */
    static boolean blows(Player bearer, SoulData data) {
        return bearer.level().getGameTime() < data.windUntil && SchriftLogic.bears(data, Schrift.WIND) && QuincyLogic.canUsePowers(data);
    }

    /** One tick of a soul that may have it about: it is seen, and heard as it goes. */
    static void mind(ServerLevel level, Player bearer, SoulData data, long now) {
        if (data.windUntil == SoulData.NEVER) {
            return;
        }
        if (!blows(bearer, data)) {
            data.windUntil = SoulData.NEVER;
            SpiritSenses.play(bearer, SoundEvents.BREEZE_DEFLECT, SoundSource.PLAYERS, 1.0F, 0.6F, false);
            return;
        }
        for (int arm = 0; arm < 2; arm++) {
            double turned = now * 0.55 + arm * Math.PI, up = (now + arm * 9L) % 18L / 18.0 * bearer.getBbHeight();
            SpiritSenses.particles(level, ParticleTypes.CLOUD, bearer.getX() + Math.cos(turned) * 1.1, bearer.getY() + up,
                    bearer.getZ() + Math.sin(turned) * 1.1, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** A blow of another's goes past him, and in his full form back at whoever struck it, up to so much. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (winding || !(event.getEntity() instanceof Player bearer) || !(bearer.level() instanceof ServerLevel level)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(source.getEntity() instanceof LivingEntity foe)
                || foe == bearer || !SoulLogic.hasSoul(bearer)) {
            return;
        }
        SoulData data = SoulLogic.get(bearer);
        if (!blows(bearer, data)) {
            return;
        }
        event.setCanceled(true);
        Vec3 at = bearer.getBoundingBox().getCenter();
        SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.5, 0.4, 0.5, 0.0);
        SpiritSenses.play(bearer, SoundEvents.BREEZE_DEFLECT, SoundSource.PLAYERS, 0.8F, 1.2F, false);
        if (QuincyArtsLogic.inVollstandig(data) && CeroBeam.mayStrike(bearer, foe)) {
            winding = true;
            try {
                BankaiArts.strike(level, bearer, foe, KIND, at,
                        Math.min(event.getOriginalAmount(), SchriftLogic.harm(data, BleachConfig.get(BleachConfig.WIND_MOST_SHARE))));
            } finally {
                winding = false;
            }
        }
    }

    /** What another, but no friend, shot or threw goes round him, and in his full form back the way it came, as his own. */
    static void onShot(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Player bearer)
                || shot.getOwner() == bearer || Friends.spares(bearer, shot.getOwner()) || !SoulLogic.hasSoul(bearer)) {
            return;
        }
        SoulData data = SoulLogic.get(bearer);
        if (!blows(bearer, data)) {
            return;
        }
        event.setCanceled(true);
        Vec3 way = shot.getDeltaMovement();
        if (shot instanceof ShulkerBullet || shot instanceof FishingHook) {
            // The one would only find its way to him again, and the other stay on its line.
            shot.discard();
        } else if (QuincyArtsLogic.inVollstandig(data) && !staysWhose(shot)) {
            if (shot instanceof AbstractArrow arrow) {
                AbstractArrow.Pickup pickup = arrow.pickup;
                arrow.setOwner(bearer);
                arrow.pickup = pickup;
            } else {
                shot.setOwner(bearer);
            }
            shot.setDeltaMovement(way.reverse());
        } else {
            // To the side of him it was already nearer.
            Vec3 off = shot.position().subtract(bearer.getBoundingBox().getCenter()).multiply(1.0, 0.0, 1.0);
            Vec3 side = new Vec3(-way.z, 0.0, way.x).normalize();
            shot.setDeltaMovement(way.normalize().scale(0.3).add(side.scale(off.dot(side) < 0.0 ? -1.0 : 1.0)).normalize().scale(way.length()));
        }
        shot.hasImpulse = true;
        SpiritSenses.play(bearer, SoundEvents.BREEZE_DEFLECT, SoundSource.PLAYERS, 0.8F, 1.2F, false);
    }

    /** Whether it would be more than the blame that he got with this shot: a trident comes back to its owner, a pearl brings him. */
    private static boolean staysWhose(Projectile shot) {
        return shot instanceof ThrownTrident || shot instanceof ThrownEnderpearl || shot instanceof SeeleSchneiderPfeil;
    }

    /** Before an arrow of his flies on for a tick: it winds towards the nearest it may strike that is about before it. */
    public static void steer(HeiligPfeil arrow) {
        // The Letzt Pfeil has already torn its way through what lies before it.
        if (arrow instanceof LetztPfeil || !(arrow.getOwner() instanceof Player bearer) || !SoulLogic.hasSoul(bearer) || !blows(bearer, SoulLogic.get(bearer))) {
            return;
        }
        wind(arrow, bearer, FINDS, AHEAD, TURNS);
    }

    /** It turns by this share towards the nearest before it, this near to its way, that its bearer may strike and sees. */
    static void wind(HeiligPfeil arrow, Player bearer, double finds, double ahead, double turns) {
        Vec3 way = arrow.getDeltaMovement(), at = arrow.position();
        double speed = way.length();
        if (speed < 0.1) {
            return;
        }
        SpiritProjectiles.creaturesIn(arrow.level(), arrow.getBoundingBox().inflate(finds), each -> SpiritProjectiles.mayStrike(bearer, each)
                        && each.getBoundingBox().getCenter().subtract(at).normalize().dot(way) > ahead * speed && bearer.hasLineOfSight(each))
                .stream().min(Comparator.comparingDouble(arrow::distanceToSqr)).ifPresent(foe -> {
                    Vec3 to = foe.getBoundingBox().getCenter().subtract(at).normalize();
                    arrow.setDeltaMovement(way.normalize().lerp(to, turns).normalize().scale(speed));
                    arrow.hasImpulse = true;
                });
    }
}
