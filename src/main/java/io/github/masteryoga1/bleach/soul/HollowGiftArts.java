package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.network.SensedPayload;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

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
            case BREATH -> HollowGiftArts::breath;
            case HUNT -> HollowGiftArts::hunt;
            case PULSE -> HollowGiftArts::pulse;
            case SKIN -> HollowGiftArts::skin;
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

    // ---- The Serpent's ----

    private static final CeroBeam.Kind BREATH = kind("hollow_breath");
    private static final double BREATH_REACH = 8.0;
    private static final float BREATH_ARC = 50.0F;
    private static final int BREATH_TICKS = 50, PUFF = 5, BREATH_POISONS = 80;

    /** It breathes out for a while, wherever it looks. */
    @Nullable
    private static Component breath(ServerLevel level, Player bearer, SoulData data, long now) {
        data.going = new Breath(now + BREATH_TICKS, HollowGifts.harm(data, HollowGift.BREATH) * PUFF / BREATH_TICKS);
        SpiritSenses.play(bearer, ModSounds.GIFT_BREATH.get(), SoundSource.PLAYERS, 1.2F, 1.0F, false);
        return null;
    }

    private record Breath(long until, float harm) implements AspectArt.Going {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            Vec3 eyes = bearer.getEyePosition(), from = mouth(bearer), way = bearer.getLookAngle();
            long left = until - now;
            if (left < BREATH_TICKS && left % PUFF == 0L) {
                for (LivingEntity each : CeroBeam.inCone(level, bearer, eyes, way, BREATH_REACH, BREATH_ARC)) {
                    if (BankaiArts.strikeBeside(level, bearer, each, BREATH, eyes, harm) && each.isAlive()) {
                        each.addEffect(new MobEffectInstance(MobEffects.POISON, BREATH_POISONS), bearer);
                    }
                }
            }
            PowerTint tint = PowerTint.of(HollowGift.BREATH.colour());
            for (int i = 0; i < 4; i++) {
                double wide = Math.tan(Math.toRadians(BREATH_ARC * 0.4));
                Vec3 off = new Vec3(bearer.getRandom().nextGaussian(), bearer.getRandom().nextGaussian(), bearer.getRandom().nextGaussian());
                Vec3 flies = way.add(off.scale(wide * 0.45)).normalize().scale(0.42 + 0.14 * bearer.getRandom().nextDouble());
                PowerLooks.one(level, tint.wisp(0.9F + 0.5F * bearer.getRandom().nextFloat(), 16), from.add(way.scale(0.5)), flies);
                SpiritSenses.particles(level, AspectEvents.dust(HollowGift.BREATH.colour(), 1.8F), from.x + flies.x * (4 + 4 * i),
                        from.y + flies.y * (4 + 4 * i), from.z + flies.z * (4 + 4 * i), 3, 0.15 * i + 0.1, 0.15 * i + 0.1, 0.15 * i + 0.1, 0.0);
            }
            return left > 0L;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }

    // ---- The Hound's ----

    private static final ResourceLocation HUNT_ID = BleachMod.id("blood_hunt");
    private static final int HUNT_TICKS = 200;
    private static final double HUNT_SPEED = 0.3;
    /** The soul hunger a strike of its claws stills, and how far apart two such are, in ticks. */
    private static final float HUNT_FEEDS = 2.0F;
    private static final int HUNT_FED = 10;

    /** For a while it runs faster, and its claws strike harder and feed it. */
    @Nullable
    private static Component hunt(ServerLevel level, Player bearer, SoulData data, long now) {
        data.going = new Hunt(now + HUNT_TICKS);
        PowerLooks.aura(bearer, PowerTint.of(HollowGift.HUNT.colour()), 0.8F, HUNT_TICKS);
        SpiritSenses.play(bearer, ModSounds.GIFT_HUNT.get(), SoundSource.PLAYERS, 1.4F, 1.0F, false);
        return null;
    }

    private static final class Hunt implements AspectArt.Going {
        private final long until;
        private long fedAt;

        private Hunt(long until) {
            this.until = until;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            HollowBody.setModifier(bearer, Attributes.MOVEMENT_SPEED, HUNT_ID, HUNT_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            return now < until;
        }

        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public void ended(Player bearer) {
            HollowBody.setModifier(bearer, Attributes.MOVEMENT_SPEED, HUNT_ID, 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
    }

    // ---- The Hexapodus's ----

    private static final double PULSE_REACH = 32.0;
    private static final int PULSE_TICKS = 200, PULSE_MOST = Pesquisa.MAX_MARKS;

    /** All about it are found, through walls too, and for a while whatever its bearer does hurts them more. */
    @Nullable
    private static Component pulse(ServerLevel level, Player bearer, SoulData data, long now) {
        Vec3 middle = bearer.getBoundingBox().getCenter();
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, bearer.getBoundingBox().inflate(PULSE_REACH),
                        each -> each.isAlive() && CeroBeam.mayStrike(bearer, each) && each.distanceToSqr(bearer) <= PULSE_REACH * PULSE_REACH)
                .stream().sorted(Comparator.comparingDouble(bearer::distanceToSqr)).limit(PULSE_MOST).toList();
        // Outlined for the bearer alone, as Pesquisa's are.
        if (bearer instanceof ServerPlayer player) {
            BleachNetwork.sendSensed(player, found.stream().map(each -> new SensedPayload.Mark(each.getId(), SoulKind.of(each))).toList(), PULSE_TICKS);
        }
        data.going = new Pulse(now + PULSE_TICKS, found.stream().map(LivingEntity::getUUID).collect(Collectors.toSet()));
        PowerTint tint = PowerTint.of(HollowGift.PULSE.colour());
        for (int i = 1; i <= 3; i++) {
            PowerLooks.one(level, tint.ring((float) (PULSE_REACH * i / 6.0), 10 + 5 * i), middle, new Vec3(0.0, 1.0, 0.0));
        }
        SpiritSenses.play(bearer, ModSounds.GIFT_PULSE.get(), SoundSource.PLAYERS, 1.2F, 1.0F, false);
        AspectEvents.tell(bearer, Component.translatable("message.bleach.gift.found", found.size()), ChatFormatting.AQUA);
        return null;
    }

    private record Pulse(long until, Set<UUID> found) implements AspectArt.Going {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            return now < until;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }

    // ---- The Lizard's ----

    /** Its skin stays behind, with whatever held or ailed it, and draws those after it, while it is not seen for a moment. */
    @Nullable
    private static Component skin(ServerLevel level, Player bearer, SoulData data, long now) {
        int ticks = Math.round(HollowGifts.share(data, HollowGift.SKIN) * 20.0F);
        if (bearer instanceof ServerPlayer player) {
            Utsusemi.leave(player, ticks, now);
        }
        for (MobEffectInstance ill : List.copyOf(bearer.getActiveEffects())) {
            if (ill.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                bearer.removeEffect(ill.getEffect());
            }
        }
        bearer.clearFire();
        // What it leaves is seen, and not where it runs.
        PowerLooks.blast(level, bearer.getBoundingBox().getCenter(), PowerTint.of(HollowGift.SKIN.colour()), 1.5F);
        bearer.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false, true));
        bearer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1, false, false, true));
        SpiritSenses.play(bearer, ModSounds.GIFT_SKIN.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        return null;
    }

    // ---- What two of them do to its blows ----

    /** The hunter's claws strike harder, and whatever the finder does hurts those it found more. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player bearer) || bearer.level().isClientSide() || !SoulLogic.hasSoul(bearer)) {
            return;
        }
        SoulData data = SoulLogic.get(bearer);
        if (data.going instanceof Hunt && claws(bearer, event.getSource())) {
            event.setAmount(event.getAmount() * (1.0F + HollowGifts.share(data, HollowGift.HUNT)));
        } else if (data.going instanceof Pulse pulse && pulse.found.contains(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * (1.0F + HollowGifts.share(data, HollowGift.PULSE)));
        }
    }

    private static boolean claws(Player bearer, DamageSource source) {
        return BakudoEffect.ownBlow(source) && bearer.getMainHandItem().isEmpty();
    }

    /** What the hunter's claws strike feeds it. */
    static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0.0F && event.getSource().getEntity() instanceof Player bearer && claws(bearer, event.getSource())
                && !bearer.level().isClientSide() && bearer != event.getEntity() && SoulLogic.hasSoul(bearer)
                && SoulLogic.get(bearer).going instanceof Hunt hunt && bearer.level().getGameTime() >= hunt.fedAt) {
            hunt.fedAt = bearer.level().getGameTime() + HUNT_FED;
            HollowBody.addSatiety(SoulLogic.get(bearer), HUNT_FEEDS);
        }
    }
}
