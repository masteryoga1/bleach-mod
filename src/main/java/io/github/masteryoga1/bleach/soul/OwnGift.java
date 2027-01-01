package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The move of a Hollow that its soul made up itself ({@link HollowDesign.Arts}), on the advanced art key. A Hollow has it from an
 * Adjuchas on, beside the powers it ate ({@link HollowGifts}); an Arrancar in its release, beside those of its seats
 * ({@link AspectEvents}), and for both it is one more of those, with one rest for them all. A Visored calls on it with its mask on,
 * sneaking. What it does is measured by its bearer's own Cero, and is no more than what a Hollow may eat.
 */
public final class OwnGift {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("own_hollow"));
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final String MESSAGE = "message.bleach.own_gift.", GIFT = "message.bleach.gift.";

    private static final double CLAWS_REACH = 5.0, CLAWS_STEP = 0.35;
    private static final float CLAWS_ARC = 110.0F;
    private static final int CLAWS_TIMES = 3, CLAWS_EVERY = 5;
    private static final double ROAR = 7.0, ROAR_THROWS = 1.2;
    private static final double SPIT_FLIES = 1.4;
    private static final int SPIT_LASTS = 16;
    private static final float SPIT_WIDE = 0.4F, SPIT_BURST = 2.5F, SPIT_BURST_SHARE = 0.6F;
    /** How far the bones go, in steps, how far to each side, how much the ground may rise or fall between two, and how they throw. */
    private static final double SPIKES_STEP = 1.2, SPIKES_ROUND = 1.5, SPIKES_CLIMB = 1.6, SPIKES_THROW = 0.6;
    private static final int SPIKES_STEPS = 11, SPIKES_SEEN = 26;
    private static final double CRASH_UP = 1.0, CRASH_ON = 1.0, CRASH_ROUND = 4.0, CRASH_THROW = 0.5;
    /** Ticks a leap lasts at the least, or the ground it leaves would count as the one it lands on; and at the most. */
    private static final int CRASH_LEAST = 5, CRASH_MOST = 80;
    private static final double BREATH_REACH = 8.0;
    private static final float BREATH_ARC = 50.0F;
    private static final int BREATH_TICKS = 50, BREATH_EVERY = 5, BREATH_BRANDS = 25;

    private OwnGift() {
    }

    /** An art of this kind that takes a while: a Visored has no other. */
    interface Mine extends AspectArt.Going {
    }

    // ---- Whose it is ----

    /** Whether the one this soul made up answers it now: to an Adjuchas or more, a released Arrancar or a masked Visored that is its own master. */
    public static boolean awake(SoulData data) {
        return data.hollow().design().isPresent() && (Pounce.knows(data) || ArrancarLogic.isArrancar(data) && ArrancarLogic.released(data)
                || masked(data) && !FullHollow.wild(data) && !VisoredLogic.takenOver(data));
    }

    private static boolean masked(SoulData data) {
        return VisoredLogic.enabled() && VisoredLogic.isVisored(data) && VisoredLogic.isMasked(data);
    }

    /** Whether its Cero has the shape its soul gave it: not a Gillian's, which are all alike. */
    static boolean shapes(SoulData data) {
        return Pounce.knows(data) || ArrancarLogic.isArrancar(data) || VisoredLogic.isVisored(data);
    }

    /** How many other powers this soul has on the same key. */
    private static int others(SoulData data) {
        return HollowPlayerLogic.isHollow(data) ? HollowGifts.won(data).size() : ArrancarLogic.isArrancar(data) ? AspectLogic.won(data).size() : 0;
    }

    /** Whether its move is the one the key calls on, for a Hollow or an Arrancar: that or a power it ate or won. */
    public static boolean taken(SoulData data) {
        return data.hollow().design().isPresent() && HollowPlayerLogic.isHollowOrArrancar(data) && (data.hollow().powers().own().taken() || others(data) == 0);
    }

    /** No call before this game time: a Hollow's and an Arrancar's other powers have the same wait. */
    public static long readyAt(SoulData data) {
        HollowPowers powers = data.hollow().powers();
        long own = powers.own().readyAt();
        return HollowPlayerLogic.isHollow(data) ? Math.max(own, powers.giftReadyAt())
                : ArrancarLogic.isArrancar(data) ? Math.max(own, AspectLogic.record(data).readyAt()) : own;
    }

    /** How long the wait was that {@link #readyAt} ends, in ticks. */
    public static int rest(SoulData data) {
        HollowPowers powers = data.hollow().powers();
        return powers.own().readyAt() >= readyAt(data) ? powers.own().rest() : HollowPlayerLogic.isHollow(data) ? powers.giftRest() : AspectLogic.record(data).rests();
    }

    /** What it does in all, so many times its bearer's own Cero, which a king's is more of ({@link HollowCrown}), as with what it ate. */
    public static float harm(SoulData data, HollowDesign.Move move) {
        return (float) (HollowCero.damage(data, ArrancarLogic.ceroForm(data)) * move.share * HollowCrown.gifts(data) * BleachConfig.get(BleachConfig.OWN_HOLLOW_STRENGTH));
    }

    // ---- The key ----

    /**
     * The key goes down: sneaking, a Hollow and an Arrancar go on from the last of their other powers to this one, and from it to the
     * first, and a masked Visored calls on it; else it is called on if it is the one taken up.
     *
     * @return whether the key was for it
     */
    static boolean onKey(ServerPlayer player, SoulData data) {
        HollowDesign own = data.hollow().design().orElse(null);
        if (own == null || !player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return false;
        }
        boolean sneaks = AspectEvents.switches(player);
        if (masked(data)) {
            if (sneaks) {
                press(player, data, player.level().getGameTime());
            }
            return sneaks;
        }
        if (!HollowGifts.claimsKey(data) && !AspectEvents.claimsKey(player, data) && !awake(data)) {
            return false; // The key is for an art of a Shinigami's that it knows as well.
        }
        int others = others(data);
        if (!HollowPlayerLogic.isHollowOrArrancar(data) || !sneaks && !taken(data)) {
            return false;
        }
        if (!sneaks) {
            press(player, data, player.level().getGameTime());
        } else if (others == 0) {
            tellWhat(player, own);
        } else if (taken(data)) {
            take(data, false);
            if (HollowPlayerLogic.isHollow(data)) {
                HollowGifts.take(player, data, HollowGifts.won(data).getFirst());
            } else {
                AspectEvents.take(player, data, AspectLogic.won(data).getFirst());
            }
            AspectEvents.sync(player, data);
        } else if (HollowPlayerLogic.isHollow(data) ? HollowGifts.won(data).getLast() == HollowGifts.borne(data)
                : AspectLogic.won(data).getLast() == AspectLogic.borne(data).orElse(null)) {
            take(data, true);
            tellWhat(player, own);
            AspectEvents.sync(player, data);
        } else {
            return false;
        }
        return true;
    }

    private static void take(SoulData data, boolean taken) {
        write(data, data.hollow().powers().withOwn(data.hollow().powers().own().withTaken(taken)));
    }

    private static void write(SoulData data, HollowPowers powers) {
        data.setHollow(data.hollow().withPowers(powers));
    }

    /** The soul screen's row, with the name of the key. Null for a soul whose key is another power's. */
    @Nullable
    public static Component screenLine(SoulData data, Component key) {
        return !taken(data) ? null : Component.translatable("screen.bleach.soul.own_move", key, named(data.hollow().design().orElseThrow()));
    }

    private static Component named(HollowDesign own) {
        return Component.translatable(own.arts().move().key()).withColor(own.look().power());
    }

    private static void tellWhat(Player player, HollowDesign own) {
        player.sendSystemMessage(Component.translatable(MESSAGE + "taken", named(own), Component.translatable(own.arts().element().key()),
                Component.translatable(own.arts().move().key() + ".desc")));
    }

    /** What it can do now that it is made, and by which key, if it has changed: told to its maker. */
    static void tellMade(Player player, SoulData data, HollowDesign own) {
        boolean visored = VisoredLogic.isVisored(data);
        player.sendSystemMessage(Component.translatable(MESSAGE + (visored ? "made.visored" : awake(data) ? "made" : ArrancarLogic.isArrancar(data) ? "made.sealed" : "made.low"),
                named(own), Component.keybind(HollowGifts.KEY)).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Calls on it, if its bearer's form, its reiryoku and the last call allow it. The first check that fails is told, and nothing
     * is paid.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        HollowDesign own = data.hollow().design().orElse(null);
        if (own == null || !(player.level() instanceof ServerLevel level) || Negacion.refused(player)) {
            return false;
        }
        HollowDesign.Move move = own.arts().move();
        boolean arms = move == HollowDesign.Move.CLAWS || move == HollowDesign.Move.SPIKES || move == HollowDesign.Move.CRASH;
        long rests = readyAt(data) - now;
        float cost = move.cost * data.maxReiryoku();
        Component refusal = !awake(data) ? ArrancarLogic.isArrancar(data)
                        ? Component.translatable(MESSAGE + "sealed", Component.keybind("key.bleach.zanpakuto_release")) : Component.translatable(MESSAGE + "low")
                : arms && AspectEvents.armsShut(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : data.going != null ? Component.translatable(GIFT + "going")
                : rests > 0L ? Component.translatable(MESSAGE + "rests", (rests + 19L) / 20L)
                : data.reiryoku() - cost < 0.5F ? Component.translatable(GIFT + "reiryoku")
                : move == HollowDesign.Move.SPIKES && !player.onGround() ? Component.translatable(GIFT + "ground") : null;
        if (refusal != null) {
            AspectEvents.tell(player, refusal, ChatFormatting.GRAY);
            return false;
        }
        SoulLogic.trySpend(player, data, cost);
        int wait = (int) Math.round(move.seconds * 20 * HollowCrown.rest(data));
        HollowPowers powers = data.hollow().powers();
        write(data, (HollowPlayerLogic.isHollow(data) ? powers.called(now, wait) : powers).withOwn(powers.own().called(now, wait)));
        if (ArrancarLogic.isArrancar(data)) {
            AspectLogic.set(data, AspectLogic.record(data).resting(now, wait));
        }
        PowerLooks.release(player, PowerTint.of(own.look().power()), PowerLooks.ART);
        begin(level, player, data, own, now);
        AspectEvents.sync(player, data);
        return true;
    }

    /** One tick of a Visored's: it ends with the mask, or with the Hollow in that soul. A Hollow's and an Arrancar's are minded with their other arts. */
    static void tick(Player player, SoulData data, long now) {
        if (data.going instanceof Mine going && !HollowPlayerLogic.isHollowOrArrancar(data) && (!(player.level() instanceof ServerLevel level) || !awake(data) || !player.isAlive()
                || going.needsArms() && AspectEvents.armsShut(player) || !going.tick(level, player, data, now))) {
            AspectEvents.stop(player, data);
        }
    }

    // ---- What it does ----

    private static void begin(ServerLevel level, Player bearer, SoulData data, HollowDesign own, long now) {
        PowerTint tint = PowerTint.of(own.look().power());
        float harm = harm(data, own.arts().move());
        SoundEvent heard = switch (own.arts().move()) {
            case CLAWS -> ModSounds.HOLLOW_POUNCE.get();
            case ROAR -> ModSounds.GIFT_SCREECH.get();
            case SPIT, BREATH -> ModSounds.GIFT_BREATH.get();
            case SPIKES, CRASH -> ModSounds.GIFT_QUAKE.get();
        };
        SpiritSenses.play(bearer, heard, SoundSource.PLAYERS, 1.3F, own.arts().move() == HollowDesign.Move.ROAR ? 0.7F : 0.9F, false);
        OwnArt.sound(bearer, own.arts().element(), 0.8F);
        data.going = switch (own.arts().move()) {
            case CLAWS -> new Claws(own, now, harm / CLAWS_TIMES);
            case ROAR -> {
                Vec3 middle = bearer.getBoundingBox().getCenter();
                List<LivingEntity> struck = struck(level, bearer, middle, ROAR * reach(bearer), harm);
                for (LivingEntity each : struck) {
                    each.knockback(ROAR_THROWS, middle.x - each.getX(), middle.z - each.getZ());
                    each.hurtMarked = true;
                }
                for (int i = 1; i <= 4; i++) {
                    PowerLooks.one(level, tint.ring((float) (ROAR * reach(bearer) * i / 4.0), 5 + 3 * i), middle, Vec3.ZERO);
                }
                for (int i = 0; i < 24; i++) {
                    OwnArt.motes(level, own.arts().element(), middle.add(Vec3.directionFromRotation(0.0F, i * 15.0F).scale(ROAR * 0.7)), 2, 0.5);
                }
                brand(level, bearer, data, own, struck, now);
                yield null;
            }
            case SPIT -> new Spit(own, CeroBeam.muzzleOf(bearer, 1.0F), bearer.getLookAngle(), now + SPIT_LASTS, harm);
            case SPIKES -> new Spikes(own, bearer.position(), Vec3.directionFromRotation(0.0F, bearer.getYRot()), harm);
            case CRASH -> {
                OwnArt.leaps(bearer, data, Vec3.directionFromRotation(0.0F, bearer.getYRot()).scale(CRASH_ON).add(0.0, CRASH_UP, 0.0), now);
                PowerLooks.blast(level, bearer.position(), tint, 1.5F);
                yield new Crash(own, now, harm);
            }
            case BREATH -> new Breath(own, now, harm * BREATH_EVERY / BREATH_TICKS);
        };
    }

    /** A bigger body reaches further. */
    private static double reach(Player bearer) {
        return Math.max(1.0, Math.sqrt(bearer.getScale()));
    }

    private static List<LivingEntity> struck(ServerLevel level, Player bearer, Vec3 middle, double round, float harm) {
        return BankaiArts.within(level, bearer, middle, round).stream().filter(each -> BankaiArts.strikeBeside(level, bearer, each, KIND, middle, harm)).toList();
    }

    /** What its power is made of is left on these. */
    private static void brand(ServerLevel level, Player bearer, SoulData data, HollowDesign own, List<LivingEntity> struck, long now) {
        OwnArt.touch(level, bearer, data, new OwnArt.Brand(own.arts().element(), own.look().power(), (float) (harm(data, own.arts().move()) / own.arts().move().share), KIND),
                struck, now, true);
    }

    private static void up(LivingEntity each, double throwing) {
        each.push(0.0, throwing * (1.0 - each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
        each.hurtMarked = true;
    }

    private record Claws(HollowDesign own, long from, float harm) implements Mine {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long age = now - from;
            if (age % CLAWS_EVERY != 1L) {
                return age < CLAWS_TIMES * CLAWS_EVERY;
            }
            int which = (int) (age / CLAWS_EVERY);
            Vec3 eyes = bearer.getEyePosition(), way = bearer.getLookAngle();
            List<LivingEntity> met = CeroBeam.inCone(level, bearer, eyes, way, CLAWS_REACH * reach(bearer), CLAWS_ARC).stream()
                    .filter(each -> BankaiArts.strikeBeside(level, bearer, each, KIND, eyes, harm)).toList();
            bearer.swing(which % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            Vec3 side = Vec3.directionFromRotation(0.0F, bearer.getYRot() + 90.0F);
            PowerTint tint = PowerTint.of(own.look().power());
            for (int claw = -1; claw <= 1; claw++) {
                Vec3 at = eyes.add(way.scale(2.0 * reach(bearer))).add(side.scale(claw * 0.6)).add(0.0, (which - 1) * 0.35 - 0.3, 0.0);
                PowerLooks.one(level, tint.slash((float) (2.6 * reach(bearer)), 6), at, way.scale(CLAWS_STEP));
                OwnArt.motes(level, own.arts().element(), at, 3, 0.4);
            }
            SpiritSenses.play(bearer, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.8F + 0.15F * which, false);
            if (which == CLAWS_TIMES - 1) {
                brand(level, bearer, data, own, met, now);
                return false;
            }
            return true;
        }
    }

    private static final class Spit implements Mine {
        private final HollowDesign own;
        private final Vec3 way;
        private final long until;
        private final float harm;
        private Vec3 at;

        private Spit(HollowDesign own, Vec3 at, Vec3 way, long until, float harm) {
            this.own = own;
            this.at = at;
            this.way = way;
            this.until = until;
            this.harm = harm;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            CeroBeam.Shot shot = CeroBeam.fire(level, bearer, OwnArt.from(level, at), at, way, OwnArt.line(harm, SPIT_FLIES, SPIT_WIDE, own.look().power()), KIND);
            Vec3 to = shot.to();
            PowerTint tint = PowerTint.of(own.look().power());
            PowerLooks.one(level, tint.glow(0.9F, 5), to, Vec3.ZERO);
            PowerLooks.one(level, tint.wisp(0.8F, 9), at, Vec3.ZERO);
            OwnArt.motes(level, own.arts().element(), to, 5, 0.2);
            boolean taken = shot.blocked() || shot.negated();
            boolean met = taken || shot.hitBlock() || to.distanceTo(at) < SPIT_FLIES - 1.0E-3;
            if (!met && now < until) {
                at = to;
                return true;
            }
            Set<LivingEntity> struck = new HashSet<>(shot.struck());
            if (!taken) {
                struck.addAll(CeroBeam.blastAt(level, bearer, OwnArt.from(level, at), to.subtract(way.scale(0.1)), SPIT_BURST, harm * SPIT_BURST_SHARE, KIND, shot.struck()));
                PowerLooks.blast(level, to, tint, SPIT_BURST);
                OwnArt.motes(level, own.arts().element(), to, 30, 0.8);
                SpiritSenses.play(level, to.x, to.y, to.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.5F, false);
            }
            brand(level, bearer, data, own, List.copyOf(struck), now);
            return false;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }

    private static final class Spikes implements Mine {
        private final HollowDesign own;
        private final Vec3 way;
        private final float harm;
        private final Set<LivingEntity> met = new HashSet<>();
        private Vec3 at;
        private int steps;

        private Spikes(HollowDesign own, Vec3 at, Vec3 way, float harm) {
            this.own = own;
            this.at = at;
            this.way = way;
            this.harm = harm;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            // From a little over the last place to one over the next, and down from there: over a step, but through no wall.
            Vec3 from = at.add(0.0, SPIKES_CLIMB, 0.0), over = from.add(way.scale(SPIKES_STEP));
            BlockHitResult ground = clip(level, bearer, over, over.subtract(0.0, 2.0 * SPIKES_CLIMB, 0.0));
            if (clip(level, bearer, from, over).getType() != HitResult.Type.MISS || ground.getType() == HitResult.Type.MISS || ground.isInside()) {
                return false;
            }
            at = ground.getLocation();
            Vec3 heart = at.add(0.0, 0.8, 0.0);
            List<LivingEntity> struck = BankaiArts.within(level, bearer, heart, SPIKES_ROUND).stream()
                    .filter(each -> met.add(each) && BankaiArts.strikeBeside(level, bearer, each, KIND, at, harm)).toList();
            struck.forEach(each -> up(each, SPIKES_THROW));
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            for (int i = -1; i <= 1; i++) {
                double lean = 0.5 * i, high = 1.9 - 0.5 * Math.abs(i) + 0.3 * bearer.getRandom().nextDouble();
                Vec3 foot = at.add(side.scale(lean));
                PowerLooks.one(level, PowerTint.spike(own.look().bone(), (float) high, SPIKES_SEEN), foot, side.scale(lean * 0.9).add(way.scale(0.3)).add(0.0, high, 0.0));
            }
            BlockState floor = level.getBlockState(ground.getBlockPos());
            if (!floor.isAir()) {
                SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.2, at.z, 12, 0.5, 0.3, 0.5, 0.2);
            }
            PowerLooks.one(level, PowerTint.of(own.look().power()).glow(1.0F, 6), heart, Vec3.ZERO);
            OwnArt.motes(level, own.arts().element(), heart, 5, 0.5);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F, false);
            brand(level, bearer, data, own, struck, now);
            return ++steps < SPIKES_STEPS;
        }

        private static BlockHitResult clip(ServerLevel level, Player bearer, Vec3 from, Vec3 to) {
            return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer)).block();
        }

        @Override
        public boolean needsArms() {
            return false; // Once they come, they come.
        }
    }

    private record Crash(HollowDesign own, long from, float harm) implements Mine {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            boolean landed = bearer.onGround() || bearer.isInWater();
            if (now - from < CRASH_LEAST || !landed) {
                OwnArt.motes(level, own.arts().element(), bearer.position(), 3, 0.3);
                return now - from < CRASH_MOST;
            }
            Vec3 middle = bearer.position().add(0.0, 0.5, 0.0);
            double round = CRASH_ROUND * reach(bearer);
            List<LivingEntity> struck = struck(level, bearer, middle, round, harm);
            struck.forEach(each -> up(each, CRASH_THROW));
            PowerTint tint = PowerTint.of(own.look().power());
            PowerLooks.one(level, tint.ring((float) round, 9), bearer.position().add(0.0, 0.15, 0.0), Vec3.ZERO);
            PowerLooks.blast(level, middle, tint, (float) round * 0.7F);
            OwnArt.motes(level, own.arts().element(), middle, 40, 1.6);
            BlockState floor = bearer.getBlockStateOn();
            if (!floor.isAir()) {
                SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, floor), middle.x, middle.y, middle.z, 60, 1.8, 0.3, 1.8, 0.3);
            }
            SpiritSenses.play(bearer, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.1F, 1.1F, false);
            brand(level, bearer, data, own, struck, now);
            return false;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }

    private record Breath(HollowDesign own, long from, float harm) implements Mine {
        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            long age = now - from;
            Vec3 eyes = bearer.getEyePosition(), way = bearer.getLookAngle();
            Vec3 mouth = eyes.add(way.scale(0.5 * bearer.getScale())).subtract(0.0, 0.25 * bearer.getScale(), 0.0);
            if (age > 0L && age % BREATH_EVERY == 0L) {
                List<LivingEntity> struck = CeroBeam.inCone(level, bearer, eyes, way, BREATH_REACH * reach(bearer), BREATH_ARC).stream()
                        .filter(each -> BankaiArts.strikeBeside(level, bearer, each, KIND, eyes, harm)).toList();
                if (age % BREATH_BRANDS == 0L) { // Not with every puff, or one breath would do what five moves do.
                    brand(level, bearer, data, own, struck, now);
                }
            }
            PowerTint tint = PowerTint.of(own.look().power());
            double wide = Math.tan(Math.toRadians(BREATH_ARC * 0.4));
            for (int i = 0; i < 4; i++) {
                Vec3 off = new Vec3(bearer.getRandom().nextGaussian(), bearer.getRandom().nextGaussian(), bearer.getRandom().nextGaussian());
                Vec3 flies = way.add(off.scale(wide * 0.45)).normalize().scale(0.42 + 0.14 * bearer.getRandom().nextDouble());
                PowerLooks.one(level, tint.wisp(0.35F + 0.35F * bearer.getRandom().nextFloat(), 16), mouth.add(flies), flies);
                OwnArt.motes(level, own.arts().element(), mouth.add(flies.scale(3.0 + 4.0 * i)), 2, 0.15 * i + 0.1);
            }
            return age < BREATH_TICKS;
        }

        @Override
        public boolean needsArms() {
            return false;
        }
    }
}
