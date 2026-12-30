package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BoutArt;
import io.github.masteryoga1.bleach.entity.BurntDead;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Invader;
import io.github.masteryoga1.bleach.entity.JackpotKnuckle;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.entity.XcutionStyle;
import io.github.masteryoga1.bleach.mixin.LivingEntityAccessor;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What the shares of Xcution's Fullbrings do ({@link FullbringShare}), each larger in Complete Fullbring. */
public final class ShareArts {
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("fullbring_share")), true, 1);
    private static final double LOOKS = 24.0;

    private ShareArts() {
    }

    /** An art of a share's that takes a while. */
    interface Shared extends AspectArt.Going {
    }

    static AspectArt of(FullbringShare share) {
        return switch (share) {
            case TIME_TELLS_NO_LIES -> ShareArts::contract;
            case DOLLHOUSE -> ShareArts::doll;
            case DIRTY_BOOTS -> ShareArts::leap;
            case INVADERS_MUST_DIE -> ShareArts::invaders;
            case JACKPOT_KNUCKLE -> ShareArts::reels;
            case BOOK_OF_THE_END -> ShareArts::bookmark;
            case CROSS_OF_SCAFFOLD -> ShareArts::scaffold;
        };
    }

    private static float harm(Player bearer, SoulData data, FullbringShare share) {
        return ShareLogic.harm(bearer, data, share, FullbringLogic.isComplete(data));
    }

    private static List<LivingEntity> about(ServerLevel level, Player bearer, Vec3 at, double reach, double tall) {
        return SpiritProjectiles.creaturesIn(level, new AABB(at, at).inflate(reach + 2.0, tall, reach + 2.0), each -> CeroBeam.mayStrike(bearer, each)
                && each.position().subtract(at).horizontalDistance() <= reach + each.getBbWidth() / 2.0);
    }

    private static ParticleOptions chips(Block of) {
        return new BlockParticleOption(ParticleTypes.BLOCK, of.defaultBlockState());
    }

    // ---- Time Tells No Lies ----

    private static Component contract(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        List<LivingEntity> seen = AspectEvents.looked(level, bearer, LOOKS, 1);
        if (seen.isEmpty()) {
            return Component.translatable("message.bleach.aspect.nobody");
        }
        data.going = new Contract(level, seen.getFirst(), full);
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2F, 0.8F, false);
        return null;
    }

    /** A clock over a foe that runs down. As it has, time takes its due: more, the more the foe has lost meanwhile. */
    private static final class Contract implements Shared {
        private static final int TERM = 80, HOURS = 12;
        private static final double SPREADS = 3.5;
        /** The part of what the foe has lost that is taken again, and the most of that, in blows of the share's own. */
        private static final float AGAIN = 0.5F, MOST = 2.0F;

        private final ServerLevel begun;
        private final LivingEntity foe;
        private final boolean full;
        private float had, lost;
        private int age;

        private Contract(ServerLevel begun, LivingEntity foe, boolean full) {
            this.begun = begun;
            this.foe = foe;
            this.full = full;
            this.had = foe.getHealth();
        }

        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (level != begun || foe.level() != begun || !foe.isAlive()) {
                return false;
            }
            lost += Math.max(0.0F, had - foe.getHealth());
            had = foe.getHealth();
            if (++age % 5 == 0) {
                // The hours that are left, in a ring over its head.
                int left = Math.round(HOURS * (1.0F - age / (float) TERM));
                for (int hour = 0; hour < left; hour++) {
                    double turn = 2.0 * Math.PI * hour / HOURS;
                    SpiritSenses.particles(level, AspectEvents.dust(FullbringShare.TIME_TELLS_NO_LIES.colour(), 1.0F), foe.getX() + Math.sin(turn) * 0.9,
                            foe.getY() + foe.getBbHeight() + 0.6, foe.getZ() - Math.cos(turn) * 0.9, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            if (age % 20 == 0) {
                SpiritSenses.play(foe, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.5F, 1.0F + age / (float) TERM, false);
            }
            if (age < TERM) {
                return true;
            }
            Vec3 at = foe.getBoundingBox().getCenter();
            float harm = harm(bearer, data, FullbringShare.TIME_TELLS_NO_LIES), due = harm + Math.min(lost * AGAIN, harm * MOST);
            for (LivingEntity each : full ? about(level, bearer, foe.position(), SPREADS, 3.0) : List.of(foe)) {
                if (each != foe) {
                    BankaiArts.strikeBeside(level, bearer, each, KIND, at, harm);
                }
            }
            BankaiArts.strikeBeside(level, bearer, foe, KIND, at, due);
            SpiritSenses.particles(level, ParticleTypes.FLAME, at.x, at.y, at.z, full ? 90 : 50, 0.4, 0.6, 0.4, full ? 0.2 : 0.1);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 0.7F, false);
            return false;
        }
    }

    // ---- Dollhouse ----

    private static Component doll(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        List<LivingEntity> seen = AspectEvents.looked(level, bearer, LOOKS, full ? 3 : 1);
        if (seen.isEmpty()) {
            return Component.translatable("message.bleach.aspect.nobody");
        }
        for (LivingEntity each : seen) {
            Vec3 at = each.getBoundingBox().getCenter();
            if (!BankaiArts.strikeBeside(level, bearer, each, KIND, bearer.getEyePosition(), harm(bearer, data, FullbringShare.DOLLHOUSE))) {
                continue;
            }
            // One far stronger is no doll of its bearer's for long.
            int ticks = SpiritArts.lasts(bearer, each, BleachConfig.get(BleachConfig.SHARE_DOLL_SECONDS) * (full ? 1.5 : 1.0));
            if (each.isAlive() && ticks > 0) {
                each.addEffect(new MobEffectInstance(ModEffects.DOLL, ticks), bearer);
            }
            SpiritSenses.particles(level, ParticleTypes.HEART, at.x, at.y, at.z, 8, 0.5, 0.6, 0.5, 0.0);
            SpiritSenses.particles(level, ParticleTypes.POOF, at.x, at.y, at.z, 16, 0.3, 0.5, 0.3, 0.03);
            SpiritSenses.play(each, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.2F, 1.6F, false);
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        return null;
    }

    // ---- Dirty Boots ----

    private static Component leap(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Vec3 way = Vec3.directionFromRotation(0.0F, bearer.getYRot());
        BoutArt.push(bearer, way.scale(0.9).add(0.0, 0.95, 0.0));
        data.going = new Leap(full);
        SpiritSenses.particles(level, chips(Blocks.MUD), bearer.getX(), bearer.getY() + 0.2, bearer.getZ(), 30, 0.4, 0.1, 0.4, 0.1);
        SpiritSenses.play(bearer, SoundEvents.MUD_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F, false);
        return null;
    }

    /** Up, and down with both boots: whoever is about where they land is struck and thrown up. */
    private static final class Leap implements Shared {
        private static final int FIRST = 6, LAST = 60;
        private static final double REACH = 4.5, FULL_REACH = 6.5;

        private final boolean full;
        private int age;

        private Leap(boolean full) {
            this.full = full;
        }

        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            bearer.resetFallDistance();
            if (++age < FIRST || age < LAST && !bearer.onGround() && !bearer.isInWater()) {
                return true;
            }
            double reach = full ? FULL_REACH : REACH;
            Vec3 at = bearer.position();
            for (LivingEntity each : about(level, bearer, at, reach, 2.5)) {
                if (BankaiArts.strikeBeside(level, bearer, each, KIND, at.add(0.0, 0.5, 0.0), harm(bearer, data, FullbringShare.DIRTY_BOOTS))) {
                    Vec3 away = each.position().subtract(at).multiply(1.0, 0.0, 1.0);
                    BoutArt.push(each, (away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(0.5)).add(0.0, full ? 0.75 : 0.55, 0.0)
                            .scale(1.0 - Math.min(1.0, each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))));
                }
            }
            for (int i = 0; i < 40; i++) {
                double turn = 2.0 * Math.PI * i / 40.0;
                SpiritSenses.particles(level, chips(Blocks.MUD), at.x + Math.sin(turn) * reach * 0.8, at.y + 0.2, at.z + Math.cos(turn) * reach * 0.8, 3,
                        0.2, 0.1, 0.2, 0.1);
            }
            SpiritSenses.play(bearer, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.2F, 0.9F, false);
            return false;
        }
    }

    // ---- Invaders Must Die ----

    private static Component invaders(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Guard guard = new Guard(now + Math.round(BleachConfig.get(BleachConfig.SHARE_INVADERS_SECONDS) * 20.0));
        int most = full ? 5 : 3;
        for (int i = 0; i < most; i++) {
            Invader invader = Invader.guard(level, bearer, i, most);
            if (invader != null) {
                guard.about.add(invader);
            }
        }
        data.going = guard;
        SpiritSenses.play(bearer, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.6F, false);
        return null;
    }

    /** Invaders that go round their player. Each takes one blow for it, as far as it can, and bursts on whoever struck. */
    static final class Guard implements Shared {
        /** What one takes of a blow, in blows of the share's own. */
        private static final float TAKES = 1.5F;

        private final List<Invader> about = new ArrayList<>();
        private final long until;
        /** What the last blow they took whole would have done, and until when none as weak counts: as if it had landed. */
        private float took;
        private long spared;

        private Guard(long until) {
            this.until = until;
        }

        boolean has(Invader invader) {
            return about.contains(invader);
        }

        int left() {
            return about.size();
        }

        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            about.removeIf(invader -> !invader.isAlive() || invader.level() != level);
            return now < until && !about.isEmpty();
        }

        @Override
        public void ended(Player bearer) {
            about.forEach(Invader::discard);
            about.clear();
        }
    }

    /** A blow at one they go round: none that would not have landed anyway, on a shield or right after another, costs one of them. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player bearer) || !(bearer.level() instanceof ServerLevel level) || !SoulLogic.hasSoul(bearer)
                || !(event.getSource().getEntity() instanceof LivingEntity foe) || foe == bearer || event.getAmount() <= 0.0F) {
            return;
        }
        SoulData data = SoulLogic.get(bearer);
        if (!(data.going instanceof Guard guard) || guard.about.isEmpty() || bearer.isDamageSourceBlocked(event.getSource())
                || bearer.invulnerableTime > 10 && event.getAmount() <= ((LivingEntityAccessor) bearer).bleach$getLastHurt()) {
            return;
        }
        long now = level.getGameTime();
        if (now < guard.spared && event.getAmount() <= guard.took) {
            event.setCanceled(true);
            return;
        }
        float harm = harm(bearer, data, FullbringShare.INVADERS_MUST_DIE);
        guard.about.removeLast().burst(level);
        float left = event.getAmount() - harm * Guard.TAKES;
        if (left > 0.0F) {
            event.setAmount(left);
        } else {
            guard.took = event.getAmount();
            guard.spared = now + 10L;
            event.setCanceled(true);
        }
        if (foe.level() == level && CeroBeam.mayStrike(bearer, foe)) {
            Vec3 at = foe.getBoundingBox().getCenter();
            SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.3, 0.4, 0.3, 0.3);
            BankaiArts.strikeBeside(level, bearer, foe, KIND, bearer.getEyePosition(), harm);
        }
    }

    // ---- Book of the End ----

    /** Whom the blade cuts, a foe before any other and the nearest first, was its bearer's friend all along, and fights for it ({@link TheLove}). */
    private static Component bookmark(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        double reach = full ? 7.0 : 5.0;
        int most = full ? 3 : 1;
        Vec3 from = bearer.getEyePosition().add(0.0, -0.3, 0.0), way = bearer.getLookAngle();
        List<LivingEntity> met = CeroBeam.inCone(level, bearer, from, way, reach, 80.0F).stream()
                .sorted(Comparator.<LivingEntity>comparingInt(each -> BurntDead.isFoe(bearer, each) ? 0 : 1).thenComparingDouble(bearer::distanceToSqr)).limit(most).toList();
        if (met.isEmpty()) {
            return Component.translatable("message.bleach.aspect.nobody");
        }
        for (LivingEntity each : met) {
            if (!BankaiArts.strikeBeside(level, bearer, each, KIND, from, harm(bearer, data, FullbringShare.BOOK_OF_THE_END))) {
                continue;
            }
            TheLove.falls(level, bearer, data, each, TheLove.Spell.FRIEND, most, now);
            Vec3 at = each.getBoundingBox().getCenter();
            SpiritSenses.particles(level, AspectEvents.dust(FullbringShare.BOOK_OF_THE_END.colour(), 1.0F), at.x, at.y, at.z, 24, 0.3, 0.6, 0.3, 0.0);
        }
        for (double far = 1.0; far <= reach; far++) {
            Vec3 at = from.add(way.scale(far));
            SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.1 * far, 0.05, 0.1 * far, 0.0);
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.8F, false);
        SpiritSenses.play(bearer, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.5F, 0.8F, false);
        return null;
    }

    // ---- Cross of Scaffold ----

    /** One swing of a great sword at all that is before its bearer; in Complete Fullbring a dark wave goes on from it. */
    private static Component scaffold(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        double reach = 6.0, wave = 22.0;
        Vec3 from = bearer.getEyePosition().add(0.0, -0.4, 0.0), way = bearer.getLookAngle();
        float harm = harm(bearer, data, FullbringShare.CROSS_OF_SCAFFOLD);
        Set<LivingEntity> struck = new LinkedHashSet<>(CeroBeam.inCone(level, bearer, from, way, reach, 130.0F));
        Vec3 end = from;
        if (full) {
            Vec3 to = from.add(way.scale(wave));
            HitResult wall = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer)).block();
            end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
            struck.addAll(SpiritProjectiles.metBetween(level, from, end, 1.2, each -> CeroBeam.mayStrike(bearer, each)
                    && !DankuWall.shelters(level, from, each.getBoundingBox().getCenter(), bearer, DankuWall.Art.GETSUGA)));
        }
        for (LivingEntity each : struck) {
            if (BankaiArts.strikeBeside(level, bearer, each, KIND, from, harm)) {
                each.knockback(0.8, -way.x, -way.z);
                each.hurtMarked = true;
            }
        }
        ParticleOptions edge = AspectEvents.dust(FullbringShare.CROSS_OF_SCAFFOLD.colour(), 1.6F), dark = AspectEvents.dust(0x7A1022, 2.0F);
        for (int i = -12; i <= 12; i++) {
            Vec3 out = way.yRot(i * 5.0F * Mth.DEG_TO_RAD);
            for (double far = 2.5; far <= reach; far += 0.7) {
                Vec3 at = from.add(out.scale(far));
                SpiritSenses.particles(level, edge, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        Vec3 side = new Vec3(-way.z, 0.0, way.x).normalize();
        for (double far = reach; far <= from.distanceTo(end); far += 0.8) {
            for (int i = -2; i <= 2; i++) {
                // A crescent, its horns behind.
                Vec3 at = from.add(way.scale(far - Math.abs(i) * 0.35)).add(side.scale(i * 0.5));
                SpiritSenses.particles(level, dark, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 0.6F, false);
        SpiritSenses.play(bearer, full ? SoundEvents.WITHER_SHOOT : SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7F, 1.5F, false);
        return null;
    }

    // ---- Jackpot Knuckle ----

    private static Component reels(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        data.going = new Reels(new int[] {JackpotKnuckle.reel(bearer.getRandom()), JackpotKnuckle.reel(bearer.getRandom()), JackpotKnuckle.reel(bearer.getRandom())});
        return null;
    }

    /** Three reels stop, one after another; then comes the punch. */
    private static final class Reels implements Shared {
        private static final int STOPS = 6;

        private final int[] reels;
        private int age;

        private Reels(int[] reels) {
            this.reels = reels;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (++age % STOPS != 0) {
                return true;
            }
            int stopped = age / STOPS;
            XcutionStyle.show(bearer, JackpotKnuckle.shown(reels, stopped), Component.empty(), 24);
            SpiritSenses.play(bearer, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0F, 0.7F + 0.3F * stopped, false);
            if (stopped < reels.length) {
                return true;
            }
            punch(level, bearer, data, JackpotKnuckle.worth(reels[0], reels[1], reels[2]));
            return false;
        }
    }

    /** All that is before its bearer is struck, by a punch worth so much. */
    static void punch(ServerLevel level, Player bearer, SoulData data, double worth) {
        double reach = FullbringLogic.isComplete(data) ? 8.0 : 5.0;
        Vec3 from = bearer.getEyePosition().add(0.0, -0.4, 0.0), way = bearer.getLookAngle();
        for (LivingEntity each : CeroBeam.inCone(level, bearer, from, way, reach, 100.0F)) {
            if (BankaiArts.strikeBeside(level, bearer, each, KIND, from, (float) (harm(bearer, data, FullbringShare.JACKPOT_KNUCKLE) * worth))) {
                each.knockback(0.7 * worth, -way.x, -way.z);
                each.hurtMarked = true;
            }
        }
        for (double far = 1.0; far <= reach; far++) {
            Vec3 at = from.add(way.scale(far));
            SpiritSenses.particles(level, chips(Blocks.GOLD_BLOCK), at.x, at.y, at.z, (int) Math.ceil(8 * worth), 0.12 * far, 0.12 * far, 0.12 * far, 0.05);
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, worth >= JackpotKnuckle.WORTH[2] ? SoundEvents.PLAYER_LEVELUP : SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2F,
                1.0F, false);
    }
}
