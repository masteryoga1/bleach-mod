package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.ChainedSickle;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Kazeshini's two sickles, joined by a chain. The Technique key throws one: it goes straight to where he looked, and for as
 * long as the key is held it whirls round him from there, as far out as it got; let go, it flies home. It cuts all it passes,
 * out, round and home. Sneaking, he throws the chain itself round the neck of whom he looks at, Kubikake: that one is
 * snatched up into the air and pulled down again. In Bankai the bare key is the rope's ({@link Noose}), and he throws the
 * sickle sneaking.
 */
public final class Kazeshini implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("kazeshini"));
    static final SpiritArt ART = new Kazeshini();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** What a throw and the chain cost, of maximum reiryoku. */
    private static final float COST = 0.07F, CHAIN_COST = 0.08F;
    /** The chain's length, the blocks a sickle goes in a tick, how far from its middle it cuts, and how near the hand it is home. */
    public static final double LONG = 12.0;
    private static final double FLIES = 1.4, CUTS = 0.9, HOME = 1.5;
    /** The nearest it whirls round him, and the most ticks it does, about two rounds at the whole length of the chain. */
    private static final double NEAREST = 2.5;
    private static final int WHIRLS = 100;
    /** Ticks after a cut in which it cuts the same body no more. */
    private static final int BETWEEN = 10;
    /** Ticks a body the chain has by the neck is in the air before it is pulled down, and from then until it is struck. */
    private static final int HANGS = 10, FALLS = 5;
    /** How fast the chain throws a body up, and pulls it down; and the share of the way to him it covers in a tick. */
    private static final double UP = 0.8, DOWN = -1.6, HITHER = 0.055;

    private Kazeshini() {
    }

    /** Whether the key as he holds himself is the chain's, or the rope's, and not a sickle's. */
    private static boolean chains(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() != BankaiForms.noose(wielder, data);
    }

    private static float cost(Player wielder, SoulData data) {
        return !chains(wielder, data) ? COST : BankaiForms.noose(wielder, data) ? Noose.cost(wielder, data) : CHAIN_COST;
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder, data) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return chains(wielder, data) ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        ShikaiEvents.GatherResult wait = SpiritArt.super.waits(wielder, data, now);
        return wait == null && chains(wielder, data) && (BankaiForms.noose(wielder, data) ? Noose.goal(wielder, data)
                : BankaiArts.lookedAt(wielder, LONG)) == null
                ? ShikaiEvents.GatherResult.NOBODY : wait;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        boolean chain = chains(wielder, data);
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder, data) * data.maxReiryoku()));
        wielder.swing(InteractionHand.MAIN_HAND, true);
        if (chain && BankaiForms.noose(wielder, data)) {
            data.gatherStartedAt = SoulData.NEVER;
            data.sneakArtReadyAt = now + BleachConfig.get(BleachConfig.KAZESHINI_DRAG_WAIT_TICKS);
            Noose.press(wielder, data, now);
            return;
        }
        if (chain) {
            data.gatherStartedAt = SoulData.NEVER; // It is thrown, not held.
            data.sneakArtReadyAt = now + BleachConfig.get(BleachConfig.KAZESHINI_CHAIN_WAIT_TICKS);
            data.cast = new Chain(BankaiArts.lookedAt(wielder, LONG), hand(wielder));
        } else {
            Vec3 eyes = wielder.getEyePosition(), look = wielder.getLookAngle();
            Vec3 seen = wielder.level() instanceof ServerLevel level
                    ? way(level, wielder, eyes, eyes.add(look.scale(LONG))).block().getLocation() : eyes;
            data.cast = new Thrown(hand(wielder), seen.subtract(look.scale(0.3)));
        }
        SpiritSenses.play(wielder, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.4F, false);
        SpiritSenses.play(wielder, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.2F, 0.8F, false);
    }

    /** Whether this is the sickle the soul has out: one that is not flies home by itself. */
    public static boolean holds(Player wielder, ChainedSickle sickle) {
        SpiritArt.Cast cast = SoulLogic.get(wielder).cast;
        return cast instanceof Thrown thrown && thrown.sickle == sickle || cast instanceof Chain chain && chain.sickle == sickle;
    }

    private static Vec3 hand(Player wielder) {
        return wielder.getEyePosition().subtract(0.0, 0.4, 0.0);
    }

    /** Whether what flies from here to there meets nothing on the way. */
    private static boolean open(ServerLevel level, Player wielder, SpiritClip.Hit hit, Vec3 from, Vec3 to) {
        return hit.block().getType() == HitResult.Type.MISS
                && !DankuWall.shelters(level, from, to, wielder, DankuWall.Art.GETSUGA);
    }

    private static SpiritClip.Hit way(ServerLevel level, Player wielder, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder));
    }

    /** One sickle in the air: out to where he looked, round him for as long as he holds it there, and home. */
    private static final class Thrown implements SpiritArt.Cast {
        private final Vec3 goal;
        private final Map<LivingEntity, Long> cut = new HashMap<>();
        private Vec3 at;
        private boolean homeward;
        /** The length of chain it whirls at, once it is out, and the way it lies from him then, in radians; and the ticks it has. */
        private double radius;
        private double angle;
        private int whirled;
        @Nullable
        private ChainedSickle sickle;

        private Thrown(Vec3 from, Vec3 goal) {
            this.at = from;
            this.goal = goal;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (sickle == null) {
                sickle = ChainedSickle.out(level, wielder, at);
            }
            Vec3 hand = hand(wielder);
            if (sickle.isRemoved() || sickle.level() != level || at.distanceTo(hand) > 2.0 * LONG) {
                Cloud.end(data, now, rest()); // He has gone where it cannot follow.
                return;
            }
            homeward |= radius > 0.0 && (!data.isGathering() || whirled >= WHIRLS);
            Vec3 to = homeward ? towards(at, hand) : radius > 0.0 ? round(hand) : towards(at, goal);
            if (homeward && at.distanceTo(hand) <= HOME) {
                Cloud.end(data, now, rest());
                SpiritSenses.play(wielder, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 1.4F, false);
                return;
            }
            SpiritClip.Hit hit = way(level, wielder, at, to);
            if (hit.negated()) {
                SpiritClip.fizzle(level, hit.block().getLocation(), SoundSource.PLAYERS);
                Cloud.end(data, now, 20 * BleachConfig.get(BleachConfig.ZANPAKUTO_ARTS_SCATTERED_SECONDS));
                return;
            }
            if (open(level, wielder, hit, at, to)) {
                at = to;
            } else if (homeward) { // Caught behind a corner: the chain goes slack, and draws it round by itself.
                Cloud.end(data, now, rest());
                return;
            } else {
                homeward = true;
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 0.8F, 1.5F, false);
            }
            if (!homeward && radius == 0.0 && at.distanceTo(goal) < 1.0E-3) {
                Vec3 off = at.subtract(hand);
                radius = Mth.clamp(off.horizontalDistance(), NEAREST, LONG);
                angle = Math.atan2(off.z, off.x);
            }
            homeward |= cuts(level, wielder, data, now);
            sickle.setPos(at);
            if (now % 4L == 0L) {
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 1.7F, false);
            }
        }

        private static Vec3 towards(Vec3 from, Vec3 goal) {
            Vec3 way = goal.subtract(from);
            return way.length() <= FLIES ? goal : from.add(way.normalize().scale(FLIES));
        }

        /** Its next place round him, at the height of his hand, no faster than it flies. */
        private Vec3 round(Vec3 hand) {
            whirled++;
            angle -= FLIES / radius;
            Vec3 next = hand.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
            // It keeps up with him, and comes level with him, no faster than twice that.
            Vec3 way = next.subtract(at);
            return way.length() <= 2.0 * FLIES ? next : at.add(way.normalize().scale(2.0 * FLIES));
        }

        /** Cuts whom it touches here. Whether a shield turned it. */
        private boolean cuts(ServerLevel level, Player wielder, SoulData data, long now) {
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.KAZESHINI_THROW_SHARE),
                    BankaiForms.inBankai(wielder, data));
            boolean turned = false;
            for (LivingEntity each : BankaiArts.within(level, wielder, at, CUTS)) {
                if (now - cut.getOrDefault(each, now - BETWEEN) < BETWEEN) {
                    continue;
                }
                cut.put(each, now);
                boolean shielded = shielded(level, wielder, each, at);
                if (BankaiArts.strike(level, wielder, each, KIND, at, harm)) {
                    SpiritSenses.particles(level, ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.2, 0.3, 0.2, 0.2);
                } else {
                    turned |= shielded;
                }
            }
            return turned;
        }

        private static int rest() {
            return BleachConfig.get(BleachConfig.KAZESHINI_WAIT_TICKS);
        }
    }

    /** Whether a shield of any kind stands between this body and what comes from here. Asked before it is struck. */
    static boolean shielded(ServerLevel level, Player wielder, LivingEntity body, Vec3 from) {
        Marker side = new Marker(EntityType.MARKER, level);
        side.setPos(from);
        DamageSource source = CeroBeam.sourceOf(level, wielder, side, KIND);
        return body.isDamageSourceBlocked(source) || KidoWard.covers(body, source);
    }

    /** The chain on its way to a neck, and then about it. */
    private static final class Chain implements SpiritArt.Cast {
        private final LivingEntity foe;
        private Vec3 at;
        /** Game time it had him by the neck, or never yet. */
        private long caughtAt = SoulData.NEVER;
        @Nullable
        private ChainedSickle sickle;

        private Chain(LivingEntity foe, Vec3 from) {
            this.foe = foe;
            this.at = from;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (sickle == null) {
                sickle = ChainedSickle.out(level, wielder, at);
            }
            Vec3 neck = foe.getEyePosition().subtract(0.0, foe.getBbHeight() * 0.12, 0.0);
            if (sickle.isRemoved() || !foe.isAlive() || foe.level() != level || neck.distanceTo(hand(wielder)) > 2.0 * LONG
                    || !CeroBeam.mayStrike(wielder, foe)) {
                Cloud.end(data, now, 0);
                return;
            }
            if (caughtAt == SoulData.NEVER) {
                Vec3 way = neck.subtract(at), to = way.length() <= 2.0 * FLIES ? neck : at.add(way.normalize().scale(2.0 * FLIES));
                SpiritClip.Hit hit = way(level, wielder, at, to);
                if (!open(level, wielder, hit, at, to)) {
                    Cloud.end(data, now, 0);
                    return;
                }
                if (to == neck) {
                    if (!wraps(level, wielder, data)) {
                        Cloud.end(data, now, 0);
                        return;
                    }
                    caughtAt = now;
                }
                at = to;
            } else {
                at = neck;
                foe.fallDistance = 0.0F; // What the ground does to it is in the last blow.
                if (now == caughtAt + HANGS) {
                    pull(foe, new Vec3(0.0, DOWN, 0.0));
                    SpiritSenses.play(wielder, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F, false);
                } else if (now >= caughtAt + HANGS + FALLS) {
                    slams(level, wielder, data);
                    Cloud.end(data, now, 0);
                }
            }
            sickle.setPos(at);
        }

        /** It is about his neck, and he goes up by it, and a little towards who threw it. False if a shield took it. */
        private boolean wraps(ServerLevel level, Player wielder, SoulData data) {
            if (!BankaiArts.strike(level, wielder, foe, KIND, at, harm(wielder, data, BleachConfig.KAZESHINI_CHAIN_SHARE))
                    && shielded(level, wielder, foe, at)) {
                return false;
            }
            Vec3 hither = wielder.position().subtract(foe.position()).multiply(HITHER, 0.0, HITHER);
            foe.stopRiding();
            pull(foe, hither.add(0.0, UP, 0.0));
            SpiritSenses.play(foe, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.5F, 0.6F, false);
            return true;
        }

        private void slams(ServerLevel level, Player wielder, SoulData data) {
            Vec3 on = foe.position();
            foe.invulnerableTime = 0;
            BankaiArts.strike(level, wielder, foe, KIND, foe.getEyePosition().add(0.0, 1.0, 0.0),
                    harm(wielder, data, BleachConfig.KAZESHINI_SLAM_SHARE));
            SpiritSenses.particles(level, ParticleTypes.POOF, on.x, on.y + 0.1, on.z, 16, 0.6, 0.1, 0.6, 0.05);
            SpiritSenses.play(foe, SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1.0F, 1.1F, false);
        }

        /** The wait runs from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }

    private static float harm(Player wielder, SoulData data, ModConfigSpec.DoubleValue share) {
        return ZanpakutoLogic.artDamage(data, BleachConfig.get(share), BankaiForms.inBankai(wielder, data));
    }

    /** Has a body move so, less by what it resists, and tells a player's own game at once. */
    static void pull(LivingEntity body, Vec3 way) {
        double yields = 1.0 - Mth.clamp(body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
        if (yields <= 0.0 || body.hasEffect(ModEffects.BAKUDO_HELD)) {
            return;
        }
        body.setDeltaMovement(way.scale(yields));
        body.hurtMarked = true;
        if (body instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }
}
