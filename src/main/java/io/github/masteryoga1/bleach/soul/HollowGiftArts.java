package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What each eaten power does as its bearer calls on it ({@link HollowGifts#press}). */
final class HollowGiftArts {
    /** Does it, or, changing nothing, says why it cannot. */
    interface Art {
        @Nullable
        Component press(ServerLevel level, Player bearer, SoulData data, long now);
    }

    private static final Component NOBODY = Component.translatable("message.bleach.aspect.nobody");
    private static final Component NO_GROUND = Component.translatable("message.bleach.gift.ground");

    private HollowGiftArts() {
    }

    static Art of(HollowGift gift) {
        return switch (gift) {
            case WEB -> HollowGiftArts::web;
            case SCREECH -> HollowGiftArts::screech;
            case STING -> HollowGiftArts::sting;
            case QUAKE -> HollowGiftArts::quake;
        };
    }

    private static CeroBeam.Kind kind(String damage) {
        return new CeroBeam.Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id(damage)), true, 1);
    }

    private static void thread(ServerLevel level, Vec3 from, Vec3 to, float thick, int colour, int seen) {
        CeroBeam.trace(level, null, new CeroBeam.Shot(from, to, false, false, List.of(), 0), thick, colour, seen);
    }

    /** Before the bearer's mouth or chest, where its arts begin. */
    private static Vec3 mouth(Player bearer) {
        return bearer.getEyePosition().add(bearer.getLookAngle().scale(0.4 * bearer.getScale())).subtract(0.0, 0.25 * bearer.getScale(), 0.0);
    }

    // ---- The Spider's ----

    private static final CeroBeam.Kind WEB = kind("hollow_web");
    private static final double WEB_REACH = 16.0, WEB_SPREADS = 3.5, WEB_SECONDS = 3.0;
    private static final int WEB_MOST = 5, WEB_THREADS = 6, WEB_SEEN = 50;

    /** The one looked at and those close about it are bound to the ground in thread, as a Bakudō binds. */
    @Nullable
    private static Component web(ServerLevel level, Player bearer, SoulData data, long now) {
        List<LivingEntity> looked = AspectEvents.looked(level, bearer, WEB_REACH, 1);
        if (looked.isEmpty()) {
            return NOBODY;
        }
        HollowGift gift = HollowGift.WEB;
        Vec3 from = mouth(bearer), middle = looked.getFirst().getBoundingBox().getCenter();
        float harm = HollowGifts.harm(data, gift);
        List<LivingEntity> caught = Stream.concat(looked.stream(), BankaiArts.within(level, bearer, middle, WEB_SPREADS).stream())
                .distinct().limit(WEB_MOST).toList();
        for (LivingEntity each : caught) {
            if (BankaiArts.strikeBeside(level, bearer, each, WEB, bearer.getEyePosition(), harm) && each.isAlive()) {
                SpiritArts.hold(bearer, each, "hollow_web", WEB_SECONDS * HollowGifts.strength(data, gift), gift.colour());
            }
            Vec3 body = each.getBoundingBox().getCenter();
            thread(level, from, body, 0.07F, gift.colour(), 12);
            double wide = each.getBbWidth() * 0.5 + 1.1;
            for (int i = 0; i < WEB_THREADS; i++) {
                double turn = Math.PI * 2.0 * (i + 0.5 * (each.getId() % 2)) / WEB_THREADS;
                thread(level, body.add(0.0, each.getBbHeight() * 0.25, 0.0), new Vec3(body.x + Math.cos(turn) * wide, each.getY() + 0.02,
                        body.z + Math.sin(turn) * wide), 0.05F, gift.colour(), WEB_SEEN);
            }
            SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()),
                    body.x, body.y, body.z, 20, each.getBbWidth() * 0.5, each.getBbHeight() * 0.3, each.getBbWidth() * 0.5, 0.1);
        }
        PowerLooks.blast(level, middle, PowerTint.of(gift.colour()), 1.6F);
        SpiritSenses.play(bearer, ModSounds.GIFT_WEB.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        return null;
    }

    // ---- The Bat's ----

    private static final CeroBeam.Kind SCREECH = kind("hollow_screech");
    private static final double SCREECH_REACH = 12.0, SCREECH_PUSH = 1.3;
    private static final float SCREECH_ARC = 70.0F;
    private static final int DAZED_TICKS = 60, SCREECH_RINGS = 5;

    /** Whoever is before it is hurt, dazed and thrown back; a player is blinded too, but not over and over ({@link HollowLogic#blinds}). */
    @Nullable
    private static Component screech(ServerLevel level, Player bearer, SoulData data, long now) {
        HollowGift gift = HollowGift.SCREECH;
        Vec3 eyes = bearer.getEyePosition(), from = mouth(bearer), way = bearer.getLookAngle();
        float harm = HollowGifts.harm(data, gift);
        for (LivingEntity each : CeroBeam.inCone(level, bearer, eyes, way, SCREECH_REACH, SCREECH_ARC)) {
            if (!BankaiArts.strikeBeside(level, bearer, each, SCREECH, eyes, harm) || !each.isAlive()) {
                continue;
            }
            each.knockback(SCREECH_PUSH, bearer.getX() - each.getX(), bearer.getZ() - each.getZ());
            each.hurtMarked = true;
            each.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZED_TICKS, 1), bearer);
            each.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DAZED_TICKS), bearer);
            if (each instanceof Player heard && SoulLogic.hasSoul(heard) && HollowLogic.blinds(SoulLogic.get(heard), now)) {
                heard.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DAZED_TICKS), bearer);
            }
        }
        PowerTint tint = PowerTint.of(gift.colour());
        for (int i = 1; i <= SCREECH_RINGS; i++) {
            double out = SCREECH_REACH * i / SCREECH_RINGS;
            PowerLooks.one(level, tint.ring((float) (out * Math.tan(Math.toRadians(SCREECH_ARC * 0.4))), 6 + 2 * i), from.add(way.scale(out)), way);
        }
        SpiritSenses.particles(level, ParticleTypes.SONIC_BOOM, from.x + way.x * 2.0, from.y + way.y * 2.0, from.z + way.z * 2.0, 1, 0.0, 0.0, 0.0, 0.0);
        SpiritSenses.play(bearer, ModSounds.GIFT_SCREECH.get(), SoundSource.PLAYERS, 1.6F, 1.0F, false);
        return null;
    }

    // ---- The Scorpion's ----

    private static final CeroBeam.Kind STING = kind("hollow_sting");
    private static final double STING_REACH = 9.0;
    private static final int VENOM_TICKS = 120;

    /** A tail of reiatsu goes over its shoulder and through the one looked at. */
    @Nullable
    private static Component sting(ServerLevel level, Player bearer, SoulData data, long now) {
        List<LivingEntity> looked = AspectEvents.looked(level, bearer, STING_REACH * bearer.getScale(), 1);
        if (looked.isEmpty()) {
            return NOBODY;
        }
        HollowGift gift = HollowGift.STING;
        LivingEntity foe = looked.getFirst();
        Vec3 back = Vec3.directionFromRotation(0.0F, bearer.getYRot()).scale(-0.35 * bearer.getScale());
        Vec3 root = bearer.position().add(back).add(0.0, 0.9 * bearer.getScale(), 0.0), body = foe.getBoundingBox().getCenter();
        if (BankaiArts.strikeBeside(level, bearer, foe, STING, bearer.getEyePosition(), HollowGifts.harm(data, gift)) && foe.isAlive()) {
            foe.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_TICKS, 1), bearer);
            foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, VENOM_TICKS), bearer);
        }
        // Up from its back, over its head and down on the foe, in links that grow thinner.
        Vec3 over = bearer.position().add(0.0, bearer.getBbHeight() + 1.3 * bearer.getScale(), 0.0).add(back.scale(-1.5)), last = root;
        int links = 7;
        for (int i = 1; i <= links; i++) {
            double t = i / (double) links;
            Vec3 next = root.scale((1.0 - t) * (1.0 - t)).add(over.scale(2.0 * t * (1.0 - t))).add(body.scale(t * t));
            thread(level, last, next, 0.16F - 0.014F * i, gift.colour(), 9);
            last = next;
        }
        PowerTint tint = PowerTint.of(gift.colour());
        PowerLooks.cut(foe, bearer, tint, 1.8F);
        PowerLooks.blast(level, body, tint, 1.4F);
        SpiritSenses.play(bearer, ModSounds.GIFT_STING.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        return null;
    }

    // ---- The Brute's ----

    private static final CeroBeam.Kind QUAKE = kind("hollow_quake");
    private static final double QUAKE_REACH = 11.0, QUAKE_STEP = 1.1, QUAKE_HIGH = 2.5, QUAKE_THROW = 0.75;
    private static final float QUAKE_ARC = 80.0F;

    /** Both fists come down, and the ground breaks open before them and runs on: who stands on it is hurt and thrown up. */
    @Nullable
    private static Component quake(ServerLevel level, Player bearer, SoulData data, long now) {
        Vec3 way = Vec3.directionFromRotation(0.0F, bearer.getYRot());
        if (!bearer.onGround()) {
            return NO_GROUND;
        }
        data.going = new Quake(bearer.position(), way, HollowGifts.harm(data, HollowGift.QUAKE));
        PowerLooks.blast(level, bearer.position().add(way), PowerTint.of(HollowGift.QUAKE.colour()), 2.0F);
        SpiritSenses.play(bearer, ModSounds.GIFT_QUAKE.get(), SoundSource.PLAYERS, 1.5F, 1.0F, false);
        return null;
    }

    private static final class Quake implements AspectArt.Going {
        private final Vec3 from, way;
        private final float harm;
        private final Set<LivingEntity> struck = new HashSet<>();
        private double out = QUAKE_STEP;

        private Quake(Vec3 from, Vec3 way, float harm) {
            this.from = from;
            this.way = way;
            this.harm = harm;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            // A little over the ground, so no pebble hides who stands beyond it.
            Vec3 apex = from.add(0.0, 0.8, 0.0);
            for (LivingEntity each : CeroBeam.inCone(level, bearer, apex, way, out, QUAKE_ARC)) {
                // Only who stands about where it breaks: no flier, and nobody on the floor below or above.
                double up = each.getY() - from.y;
                if (Math.abs(up) > QUAKE_HIGH || up > 1.0 && !each.onGround() && !each.isNoGravity() || !struck.add(each)
                        || !BankaiArts.strikeBeside(level, bearer, each, QUAKE, from, harm)) {
                    continue;
                }
                each.push(way.x * 0.2, QUAKE_THROW * (1.0 - each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), way.z * 0.2);
                each.hurtMarked = true;
            }
            int points = 3 + (int) (out * 1.2);
            for (int i = 0; i < points; i++) {
                float turn = ((i + 0.5F) / points - 0.5F) * QUAKE_ARC * Mth.DEG_TO_RAD;
                Vec3 at = from.add(way.yRot(turn).scale(out));
                BlockState ground = ground(level, at);
                if (ground != null) {
                    SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.3, at.z, 9, 0.35, 0.35, 0.35, 0.25);
                }
            }
            PowerLooks.one(level, PowerTint.of(HollowGift.QUAKE.colour()).glow(0.9F, 6), from.add(way.scale(out)).add(0.0, 0.4, 0.0), new Vec3(0.0, 0.15, 0.0));
            out += QUAKE_STEP;
            return out <= QUAKE_REACH;
        }

        @Nullable
        private static BlockState ground(ServerLevel level, Vec3 at) {
            BlockPos pos = BlockPos.containing(at.x, at.y + 0.5, at.z);
            for (int i = 0; i < 3; i++) {
                BlockState state = level.getBlockState(pos.below(i));
                if (!state.isAir()) {
                    return state;
                }
            }
            return null;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }
}
