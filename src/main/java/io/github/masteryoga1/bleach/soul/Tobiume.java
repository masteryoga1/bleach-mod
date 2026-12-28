package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tobiume's fire. The Technique key flings a ball of it, which bursts on the first body or wall it meets. Pressed while
 * sneaking, it weaves a net of threads in the air where he looks, all but unseen, that does nothing until fire touches it:
 * his next ball, a Hadō that burns, whoever cast it, or a body alight that walks in. Then all of it goes off at once.
 */
public final class Tobiume implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("tobiume"));
    static final SpiritArt ART = new Tobiume();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** What a ball and a net cost, of maximum reiryoku. */
    private static final float COST = 0.05F, NET_COST = 0.1F;
    /** A ball's flight in a tick, the ticks it flies, how wide it is, how far it bursts, and what the burst does of its harm. */
    private static final double FLIES = 1.5;
    private static final int LASTS = 16;
    private static final float WIDE = 0.3F, BURST = 2.0F, BURST_SHARE = 0.6F;
    /** How far off a net can be woven and how far from its middle it goes, in blocks; ticks until it is; and how far he may go. */
    private static final double WEAVES = 12.0, LEAVES = 40.0;
    public static final float NET = 3.0F;
    public static final int WOVEN = 10;
    /** Ticks from one glint of its threads to the next. */
    private static final int GLINTS = 20;

    private Tobiume() {
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // He gathers nothing, however long the key is down.
        wielder.swing(InteractionHand.MAIN_HAND, true);
        if (wielder.isShiftKeyDown()) {
            data.sneakArtReadyAt = now + 20L * BleachConfig.get(BleachConfig.TOBIUME_NET_WAIT_SECONDS);
            // Off the wall or the body he looks at, so that what is about that is not behind it.
            Vec3 at = GintoSpells.look(wielder, WEAVES).getLocation().subtract(wielder.getLookAngle().scale(0.5));
            data.net = new Net(at, now + WOVEN, now + 20L * BleachConfig.get(BleachConfig.TOBIUME_NET_LASTS_SECONDS));
            if (wielder.level() instanceof ServerLevel level) {
                SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, NET * 0.4, NET * 0.4, NET * 0.4, 0.0);
            }
            SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.7F, false);
            return;
        }
        data.artReadyAt = now + BleachConfig.get(BleachConfig.TOBIUME_WAIT_TICKS);
        data.cast = new Ball(CeroBeam.muzzleOf(wielder, 1.0F), wielder.getLookAngle(), now + LASTS);
        SpiritSenses.play(wielder, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.5F, false);
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? NET_COST : COST;
    }

    private static float harm(Player wielder, SoulData data, double share) {
        return ZanpakutoLogic.artDamage(data, share, BankaiForms.inBankai(wielder, data));
    }

    /** What a shield meets: not a blow of his hand, but what comes from here. */
    private static Marker from(ServerLevel level, Vec3 at) {
        Marker from = new Marker(EntityType.MARKER, level);
        from.setPos(at);
        return from;
    }

    /** One in the air here, on its way until this game time. */
    private record Ball(Vec3 at, Vec3 way, long until) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            CeroBeam.Spec spec = new CeroBeam.Spec(harm(wielder, data, BleachConfig.get(BleachConfig.TOBIUME_BALL_SHARE)), FLIES,
                    WIDE, BURST, BURST_SHARE, 0, 0.0F, 0, 1, 0, false);
            Marker from = from(level, at);
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, from, at, way, spec, KIND);
            CeroBeam.burstAt(level, wielder, from, shot, way, spec, KIND);
            Vec3 to = shot.to();
            boolean taken = shot.blocked() || shot.negated();
            boolean met = taken || shot.hitBlock() || to.distanceTo(at) < FLIES - 1.0E-3;
            if (met && !taken && !shot.hitBlock() && shot.struck().isEmpty()) {
                // On a body that nothing hurts, or not just then: those about it are not spared for that.
                CeroBeam.blastAt(level, wielder, from, to, BURST, spec.damage() * BURST_SHARE, KIND);
            }
            SpiritSenses.particles(level, ParticleTypes.FLAME, to.x, to.y, to.z, 10, 0.12, 0.12, 0.12, 0.01);
            SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, to.x, to.y, to.z, 1, 0.1, 0.1, 0.1, 0.0);
            if (met && !taken) {
                SpiritSenses.particles(level, ParticleTypes.FLAME, to.x, to.y, to.z, 30, 0.5, 0.5, 0.5, 0.08);
                SpiritSenses.play(level, to.x, to.y, to.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2F, 0.9F,
                        false);
            }
            // After its own burst, so that a net finds the body the ball struck as the ball has left it.
            if (touch(level, wielder, at, to) || met || now >= until) {
                Cloud.end(data, now, 0);
            } else {
                data.cast = new Ball(to, way, until);
            }
        }

        /** The wait runs from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }

    /** One a soul has woven about this middle: whole from this game time, and undone at this one. */
    record Net(Vec3 at, long whole, long until) {
    }

    /** One tick of a soul with a net out: it comes undone in time, or as his Shikai ends, in hand or not, or is set off by whoever burns in it. */
    public static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        Net net = data.net;
        if (net == null) {
            return;
        }
        if (now >= net.until || wielder.position().distanceTo(net.at) > LEAVES || !wielder.isAlive() || !data.isShikaiActive()) {
            data.net = null;
            return;
        }
        if (now % GLINTS == 0) {
            Vec3 on = net.at.add(Vec3.directionFromRotation(now * 0.7F % 180.0F - 90.0F, now * 2.3F).scale(NET * 0.8));
            SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, on.x, on.y, on.z, 2, 0.3, 0.3, 0.3, 0.0);
        }
        if (now >= net.whole && !level.getEntitiesOfClass(LivingEntity.class, new AABB(net.at, net.at).inflate(NET), body ->
                body != wielder && body.isAlive() && body.isOnFire()
                        && body.getBoundingBox().distanceToSqr(net.at) <= NET * NET).isEmpty()) {
            setOff(level, wielder, data);
        }
    }

    /** Fire has gone from here to there: each whole net it touched goes off, his own first, whoever made it. Whether any did. */
    static boolean touch(ServerLevel level, Player by, Vec3 from, Vec3 to) {
        SoulData own = SoulLogic.get(by);
        boolean any = touches(own.net, level.getGameTime(), from, to);
        if (any) {
            setOff(level, by, own);
        }
        for (Player other : level.players()) {
            SoulData data = SoulLogic.get(other);
            if (touches(data.net, level.getGameTime(), from, to)) {
                setOff(level, other, data);
                any = true;
            }
        }
        return any;
    }

    private static boolean touches(Net net, long now, Vec3 from, Vec3 to) {
        if (net == null || now < net.whole) {
            return false;
        }
        Vec3 way = to.subtract(from);
        double along = way.lengthSqr() < 1.0E-6 ? 0.0 : Mth.clamp(net.at.subtract(from).dot(way) / way.lengthSqr(), 0.0, 1.0);
        return from.add(way.scale(along)).distanceToSqr(net.at) <= NET * NET;
    }

    /** All of it at once, on whoever stands in it. */
    private static void setOff(ServerLevel level, Player wielder, SoulData data) {
        Vec3 at = data.net.at;
        data.net = null;
        BankaiArts.within(level, wielder, at, NET).forEach(body -> body.invulnerableTime = 0); // The fire has just met them.
        CeroBeam.blastAt(level, wielder, from(level, at), at, NET, harm(wielder, data,
                BleachConfig.get(BleachConfig.TOBIUME_NET_SHARE)), KIND);
        SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 12, NET * 0.5, NET * 0.5, NET * 0.5, 0.0);
        SpiritSenses.particles(level, ParticleTypes.FLAME, at.x, at.y, at.z, 160, NET * 0.5, NET * 0.5, NET * 0.5, 0.12);
        SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 30, NET * 0.4, NET * 0.4, NET * 0.4, 0.0);
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 1.3F, false);
    }
}
