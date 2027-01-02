package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BoutArt;
import io.github.masteryoga1.bleach.entity.BurntDead;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a Fullbring of its bearer's own making does ({@link FullbringDesign.Arts}): a move on the Technique key while the object it
 * cherishes is drawn out, which leaves its element on whom it strikes. It is measured by what a share of somebody else's Fullbring
 * does ({@link ShareLogic#strength}) and never does more than one, and it and those have one rest between them.
 */
public final class FullbringArts {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("own_fullbring"));
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final String MESSAGE = "message.bleach.own_fullbring.", KEY = "key.bleach.zanpakuto_technique";

    /** How much more it does in Complete Fullbring: about what a share does. */
    public static final float COMPLETE = 1.5F;

    private static final double FIST_REACH = 14.0, FIST_THROWS = 1.1;
    /** How far to each side it strikes, and how far it is seen to fly in a tick. */
    private static final float FIST_WIDE = 0.9F, FIST_FLIES = 2.5F;
    private static final int SPINS = 3, SPIN_EVERY = 5;
    private static final double SPIN_ROUND = 3.8;
    private static final int STARS = 5, STAR_EVERY = 3, STAR_SIGHT = 8, STAR_FLIES = 6;
    private static final double STAR_REACH = 18.0;
    private static final double STOMP_UP = 0.95, STOMP_ON = 0.6, STOMP_ROUND = 4.2, STOMP_THROWS = 0.55;
    private static final int STOMP_LEAST = 5, STOMP_MOST = 60;
    private static final double PULL_REACH = 12.0, PULL_NEAR = 2.0, PULL_SHARE = 0.24, PULL_MOST = 1.9;
    private static final float PULL_ARC = 90.0F;
    private static final int PULL_SLOWS = 40;
    private static final double PARTY_ROUND = 8.0;
    private static final int PARTY_TICKS = 160;

    private FullbringArts() {
    }

    /** What its own Fullbring does, if it made one and has it now. */
    @Nullable
    private static FullbringDesign own(SoulData data) {
        return data.fullbring().design().filter(design -> OwnFullbrings.has(data)).orElse(null);
    }

    /** Whether it is drawn out, and no zanpakutō in the hand whose key this is too. */
    private static boolean atHand(Player player, SoulData data) {
        return FullbringLogic.isDrawnOut(player, data) && !(player.getMainHandItem().getItem() instanceof ZanpakutoItem);
    }

    /** What a move that is worth so much does in all, to one foe. */
    public static float harm(SoulData data, double share) {
        return (float) (ShareLogic.strength(data) * share * (FullbringLogic.isComplete(data) ? COMPLETE : 1.0) * BleachConfig.get(BleachConfig.OWN_FULLBRING_STRENGTH));
    }

    // ---- The key ----

    /** The Technique key goes down. Returns whether it was for its Fullbring: for one that made its own, and has it drawn out. */
    static boolean onKey(Player player, SoulData data) {
        if (own(data) == null || !atHand(player, data)) {
            return false;
        }
        press(player, data, player.level().getGameTime());
        return true;
    }

    /** The key with its own Fullbring not drawn out, and no zanpakutō to answer either: it is told what to do first. Returns whether it was. */
    static boolean sleeps(Player player, SoulData data) {
        return own(data) != null && !atHand(player, data) && !press(player, data, player.level().getGameTime());
    }

    /**
     * Calls on its move, if its Fullbring, its reiryoku and the last call allow it. The first check that fails is told, and nothing
     * is paid.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        FullbringDesign own = own(data);
        if (own == null || !(player.level() instanceof ServerLevel level) || Negacion.refused(player)) {
            return false;
        }
        FullbringDesign.Move move = own.arts().move();
        long rests = ShareLogic.record(data).readyAt() - now;
        float cost = move.cost * data.maxReiryoku();
        Component refusal = !atHand(player, data) ? Component.translatable(MESSAGE + "sealed", Component.keybind("key.bleach.zanpakuto_release"))
                : AspectEvents.armsShut(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : data.going != null ? Component.translatable(MESSAGE + "going")
                : rests > 0L ? Component.translatable(MESSAGE + "waits", (rests + 19L) / 20L)
                // Enough is kept back that its Fullbring does not run dry on the next tick.
                : data.reiryoku() - cost < ZanpakutoLogic.RESERVE ? Component.translatable(MESSAGE + "reiryoku") : null;
        if (refusal != null) {
            AspectEvents.tell(player, refusal, ChatFormatting.GRAY);
            return false;
        }
        SoulLogic.trySpend(player, data, cost);
        ShareLogic.set(data, ShareLogic.record(data).resting(now, move.seconds * 20));
        PowerLooks.release(player, PowerTint.of(own.look().light()), PowerLooks.ART);
        player.displayClientMessage(Component.translatable(MESSAGE + "calls", own.name(), Component.translatable(move.key())).withColor(own.look().light()), true);
        begin(level, player, data, own, now);
        AspectEvents.sync(player, data);
        return true;
    }

    /** What it can do now that it is made, and by which key: told to its maker. */
    static void tellMade(Player player, FullbringDesign own) {
        player.sendSystemMessage(Component.translatable(MESSAGE + "made", Component.translatable(own.arts().move().key()).withColor(own.look().light()),
                Component.keybind(KEY)).withStyle(ChatFormatting.AQUA));
    }

    // ---- What it does ----

    private static void begin(ServerLevel level, Player bearer, SoulData data, FullbringDesign own, long now) {
        float harm = harm(data, own.arts().move().share);
        OwnArt.sound(bearer, own.arts().element(), 0.8F);
        data.going = switch (own.arts().move()) {
            case FIST -> {
                fist(level, bearer, data, own, harm, now);
                yield null;
            }
            case SPIN -> new Spin(own, now, harm / SPINS);
            case STARS -> new Stars(own, now + 1L, harm / STARS, new HashSet<>());
            case STOMP -> {
                OwnArt.leaps(bearer, data, Vec3.directionFromRotation(0.0F, bearer.getYRot()).scale(STOMP_ON).add(0.0, STOMP_UP, 0.0), now);
                PowerLooks.blast(level, bearer.position(), PowerTint.of(own.look().light()), 1.3F);
                yield new Stomp(own, now, harm);
            }
            case MAGNET -> {
                magnet(level, bearer, data, own, harm, now);
                yield null;
            }
            case PARTY -> {
                party(level, bearer, own);
                yield null;
            }
        };
    }

    /** What its power is made of is left on these. */
    private static void brand(ServerLevel level, Player bearer, SoulData data, FullbringDesign own, List<LivingEntity> struck, long now) {
        OwnArt.touch(level, bearer, data, new OwnArt.Brand(own.arts().element(), own.look().light(), harm(data, 1.0), KIND), struck, now, true);
    }

    private static List<LivingEntity> struck(ServerLevel level, Player bearer, Vec3 middle, double round, float harm) {
        return BankaiArts.within(level, bearer, middle, round).stream().filter(each -> BankaiArts.strikeBeside(level, bearer, each, KIND, middle, harm)).toList();
    }

    /** One great fist of light, off and away from its bearer's own. */
    private static void fist(ServerLevel level, Player bearer, SoulData data, FullbringDesign own, float harm, long now) {
        Vec3 from = CeroBeam.muzzleOf(bearer, 1.0F), way = bearer.getLookAngle();
        int light = own.look().light();
        PowerTint tint = PowerTint.of(light);
        CeroBeam.Shot shot = CeroBeam.fire(level, bearer, OwnArt.from(level, from), from, way, OwnArt.line(harm, FIST_REACH, FIST_WIDE, light), KIND);
        double far = from.distanceTo(shot.to());
        int flies = Math.max(3, (int) Math.ceil(far / FIST_FLIES));
        PowerLooks.one(level, tint.fist(1.2F, flies + 2), from.add(way.scale(0.6)), way.scale(far / flies));
        for (double at = 1.0; at < far; at += 1.5) {
            OwnArt.motes(level, own.arts().element(), from.add(way.scale(at)), 4, 0.35);
            PowerLooks.one(level, tint.wisp(0.6F, 9), from.add(way.scale(at)), way.scale(0.1));
        }
        PowerLooks.blast(level, shot.to(), tint, 1.6F);
        for (LivingEntity each : shot.struck()) {
            each.knockback(FIST_THROWS, -way.x, -way.z);
            each.hurtMarked = true;
        }
        brand(level, bearer, data, own, List.copyOf(shot.struck()), now);
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2F, 0.6F, false);
        SpiritSenses.play(level, shot.to().x, shot.to().y, shot.to().z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.6F, false);
    }

    /** All that stands before its bearer comes flying to it. */
    private static void magnet(ServerLevel level, Player bearer, SoulData data, FullbringDesign own, float harm, long now) {
        Vec3 eyes = bearer.getEyePosition(), middle = bearer.getBoundingBox().getCenter();
        PowerTint tint = PowerTint.of(own.look().light());
        List<LivingEntity> come = new ArrayList<>();
        for (LivingEntity each : CeroBeam.inCone(level, bearer, eyes, bearer.getLookAngle(), PULL_REACH, PULL_ARC)) {
            if (!BankaiArts.strikeBeside(level, bearer, each, KIND, eyes, harm)) {
                continue;
            }
            come.add(each);
            Vec3 at = each.getBoundingBox().getCenter(), to = middle.subtract(at);
            double heavy = 1.0 - Math.min(1.0, each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), far = to.horizontalDistance() - PULL_NEAR;
            if (far > 0.0 && heavy > 0.0) {
                BoutArt.push(each, to.multiply(1.0, 0.0, 1.0).normalize().scale(Math.min(PULL_MOST, far * PULL_SHARE) * heavy).add(0.0, 0.25 * heavy, 0.0));
            }
            each.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PULL_SLOWS, 0), bearer);
            CeroBeam.trace(level, null, new CeroBeam.Shot(at, middle, false, false, List.of(), 0), 0.07F, own.look().light(), 8);
            OwnArt.motes(level, own.arts().element(), at, 6, 0.4);
        }
        brand(level, bearer, data, own, come, now);
        Vec3 way = bearer.getLookAngle();
        for (int i = 1; i <= 5; i++) {
            PowerLooks.one(level, tint.glow(0.5F + 0.25F * i, 10), eyes.add(way.scale(1.6 * i)).subtract(0.0, 0.3, 0.0), way.scale(-0.35));
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.9F, false);
        SpiritSenses.play(bearer, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 0.6F, false);
    }

    /** It and its friends about it run faster, and are hurt less, for a little while. */
    private static void party(ServerLevel level, Player bearer, FullbringDesign own) {
        PowerTint tint = PowerTint.of(own.look().light());
        List<Player> dance = new ArrayList<>(List.of(bearer));
        if (bearer instanceof ServerPlayer soul) {
            Friends.mates(soul).stream().filter(mate -> !Duel.opposed(soul, mate) && mate.level() == level && mate.isAlive() && !mate.isSpectator() && mate.distanceTo(bearer) <= PARTY_ROUND).forEach(dance::add);
        }
        for (Player each : dance) {
            each.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, PARTY_TICKS, 0), bearer);
            each.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, PARTY_TICKS, 0), bearer);
            Vec3 at = each.position();
            SpiritSenses.particles(level, ParticleTypes.NOTE, at.x, at.y + each.getBbHeight() + 0.3, at.z, 8, 0.5, 0.3, 0.5, 1.0);
            PowerLooks.flourish(each, tint, 1.2F);
            OwnArt.motes(level, own.arts().element(), each.getBoundingBox().getCenter(), 12, 0.6);
        }
        for (int i = 1; i <= 3; i++) {
            PowerLooks.one(level, tint.ring((float) PARTY_ROUND * i / 3.0F, 6 + 4 * i), bearer.position().add(0.0, 0.15, 0.0), Vec3.ZERO);
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        for (float pitch : new float[]{1.0F, 1.26F, 1.5F}) { // A chord.
            SpiritSenses.play(bearer, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.3F, pitch, false);
        }
    }

    /** A move of this Fullbring: it ends as that is sealed or put away. */
    private interface OfAFullbring extends OwnMove {
        @Override
        default boolean holds(Player bearer, SoulData data) {
            return atHand(bearer, data);
        }
    }

    private record Spin(FullbringDesign own, long from, float harm) implements OfAFullbring {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long age = now - from;
            Vec3 middle = bearer.getBoundingBox().getCenter();
            PowerTint tint = PowerTint.of(own.look().light());
            for (int i = 0; i < 2; i++) {
                Vec3 out = Vec3.directionFromRotation(0.0F, bearer.getYRot() + 360.0F * age / SPIN_EVERY + 180.0F * i);
                PowerLooks.one(level, tint.slash(1.9F, 5), middle.add(out.scale(SPIN_ROUND * 0.6)), new Vec3(-out.z, 0.0, out.x).scale(0.3));
                OwnArt.motes(level, own.arts().element(), middle.add(out.scale(SPIN_ROUND * 0.8)), 2, 0.3);
            }
            if (age % SPIN_EVERY != 1L) {
                return age < SPINS * SPIN_EVERY;
            }
            int which = (int) (age / SPIN_EVERY);
            List<LivingEntity> struck = struck(level, bearer, middle, SPIN_ROUND, harm);
            PowerLooks.one(level, tint.ring((float) SPIN_ROUND, 6), middle, Vec3.ZERO);
            bearer.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(bearer, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.7F + 0.2F * which, false);
            if (which < SPINS - 1) {
                return true;
            }
            brand(level, bearer, data, own, struck, now);
            return false;
        }
    }

    /**
     * @param from when the first star flies: the tick after the key, which is the first one this is asked in
     * @param met  whom a star struck, and who bears its element at the last one
     */
    private record Stars(FullbringDesign own, long from, float harm, Set<LivingEntity> met) implements OfAFullbring {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long age = now - from;
            if (age % STAR_EVERY != 0L) {
                return true;
            }
            int which = (int) (age / STAR_EVERY);
            Vec3 side = Vec3.directionFromRotation(0.0F, bearer.getYRot() + 90.0F), from = bearer.getEyePosition().add(side.scale(0.55 * (which - 2))).add(0.0, 0.5 - 0.12 * Math.abs(which - 2), 0.0);
            // A foe before anybody else, each in its turn; with none there, whomever it looks at.
            List<LivingEntity> foes = AspectEvents.looked(level, bearer, STAR_REACH, STAR_SIGHT).stream().filter(each -> BurntDead.isFoe(bearer, each)).toList();
            if (foes.isEmpty()) {
                foes = AspectEvents.looked(level, bearer, STAR_REACH, 1);
            }
            LivingEntity on = foes.isEmpty() ? null : foes.get(which % foes.size());
            Vec3 to = on == null ? from.add(bearer.getLookAngle().scale(STAR_REACH * 0.7)) : on.getBoundingBox().getCenter();
            PowerTint tint = PowerTint.of(own.look().light());
            PowerLooks.one(level, tint.star(0.55F, STAR_FLIES + 2), from, to.subtract(from).scale(1.0 / STAR_FLIES));
            PowerLooks.one(level, tint.glow(0.4F, 5), from, Vec3.ZERO);
            OwnArt.motes(level, own.arts().element(), to, 5, 0.25);
            SpiritSenses.play(bearer, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.9F + 0.18F * which, false);
            if (on != null && BankaiArts.strikeBeside(level, bearer, on, KIND, bearer.getEyePosition(), harm)) {
                met.add(on);
            }
            if (which < STARS - 1) {
                return true;
            }
            brand(level, bearer, data, own, List.copyOf(met), now);
            return false;
        }
    }

    private record Stomp(FullbringDesign own, long from, float harm) implements OfAFullbring {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (now - from < STOMP_LEAST || !bearer.onGround() && !bearer.isInWater()) {
                OwnArt.motes(level, own.arts().element(), bearer.position(), 3, 0.3);
                return now - from < STOMP_MOST;
            }
            Vec3 middle = bearer.position().add(0.0, 0.5, 0.0);
            List<LivingEntity> struck = struck(level, bearer, middle, STOMP_ROUND, harm);
            for (LivingEntity each : struck) {
                each.push(0.0, STOMP_THROWS * (1.0 - Math.min(1.0, each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))), 0.0);
                each.hurtMarked = true;
            }
            PowerTint tint = PowerTint.of(own.look().light());
            PowerLooks.one(level, tint.ring((float) STOMP_ROUND, 9), bearer.position().add(0.0, 0.15, 0.0), Vec3.ZERO);
            PowerLooks.blast(level, middle, tint, (float) STOMP_ROUND * 0.6F);
            OwnArt.motes(level, own.arts().element(), middle, 30, 1.4);
            BlockState floor = bearer.getBlockStateOn();
            if (!floor.isAir()) {
                SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, floor), middle.x, middle.y, middle.z, 50, 1.6, 0.3, 1.6, 0.3);
            }
            SpiritSenses.play(bearer, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.2F, 1.0F, false);
            brand(level, bearer, data, own, struck, now);
            return false;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }
}
