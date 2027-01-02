package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * What a sword of a player's own making does ({@link SwordDesign}): one move on the Technique key, another while sneaking, and
 * an element, which each full blow and each move leaves on whom it strikes. All of them together do what the swords out of
 * the story do and no more, each by another way; no choice of parts is the best one.
 */
public final class OwnArt implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("own_sword"));
    static final SpiritArt ART = new OwnArt();
    static final CeroBeam.Kind ONE = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final CeroBeam.Kind MANY = new CeroBeam.Kind(DAMAGE, true, 5);

    /** A wave's flight in a tick, the ticks it flies, and how far to each side it cuts; and the same of a bolt, and its burst. */
    private static final double WAVE_FLIES = 1.3, BOLT_FLIES = 1.5;
    private static final int WAVE_LASTS = 13, BOLT_LASTS = 16;
    private static final float WAVE_WIDE = 1.1F, BOLT_WIDE = 0.3F, BURST = 2.0F, BURST_SHARE = 0.6F;
    private static final double LANCE_REACH = 18.0;
    private static final float LANCE_WIDE = 0.4F;
    private static final double RING = 4.5, RING_THROWS = 0.4;
    /** How far off a pillar may be called, the ticks until it falls, how far round it strikes, and how far down its ground may be. */
    private static final double PILLAR_REACH = 16.0, PILLAR = 2.5, FALLS = 8.0;
    private static final int PILLAR_TICKS = 12;
    private static final double DASH_PACE = 1.5, DASH_ROUND = 1.5;
    private static final int DASH_TICKS = 8;

    /** How much of a blow from before him a wall lets through, how wide it is, in degrees, and the ticks it stands. */
    private static final float WALL_LETS = 0.5F;
    static final float WALL_ARC = 160.0F;
    private static final int WALL_TICKS = 80;
    private static final double LEAP_UP = 1.0, LEAP_ON = 0.9, LANDS = 3.0;
    /** Ticks a leap lasts at the least, or the ground he leaves would count as the one he lands on; and at the most. */
    private static final int LEAP_LEAST = 5, LEAP_MOST = 80;
    private static final int MIST_TICKS = 80;
    private static final double MIST_BLINDS = 16.0;
    private static final double CHAIN_REACH = 12.0;
    private static final float CHAIN_WIDE = 0.5F;
    /** Ticks a mending takes, the share of his health it gives, and how much sooner the next comes if he was hurt in it. */
    private static final int MEND_TICKS = 20, SPILT = 4;
    private static final float MENDS = 0.2F;
    private static final double TRAP_REACH = 12.0, TRAP_STEP = 1.6, TRAP = 2.5, TRAP_LEAVES = 48.0;
    private static final int TRAP_WHOLE = 20, TRAP_TICKS = 400;

    /** How often a blow by hand leaves what does harm or heals, in ticks, and how often a move may heal. */
    private static final int TOUCHES_EVERY = 30, HEALS_EVERY = 10;
    /** A fire's harm each time, the times, and the ticks between; and a poison's, which is slower and longer. */
    private static final float FIRE_SHARE = 0.025F, POISON_SHARE = 0.018F;
    private static final int FIRE_TIMES = 3, FIRE_EVERY = 10, POISON_TIMES = 5, POISON_EVERY = 20;
    private static final float SPARK_SHARE = 0.07F;
    private static final double SPARK_LEAPS = 4.0, WIND_THROWS = 0.6;
    private static final float LIGHT_HEALS = 0.03F;
    private static final double SHADE_SECONDS = 4.0;

    private OwnArt() {
    }

    /** What a soul has out past its {@link SoulData#cast}: a wall, a mist, a trap, and whom its fire or poison is on. */
    static final class Out {
        /** Until when at most he comes down from his leap, in which a fall does him no harm, whatever is in his hand by then. */
        private long leapsUntil = SoulData.NEVER;
        long wallUntil = SoulData.NEVER;
        private long mistUntil = SoulData.NEVER, touchesAt = SoulData.NEVER, healsAt = SoulData.NEVER;
        @Nullable
        private Trap trap;
        /** He was thrown off an animal. */
        @Nullable
        private Off off;
        /** No arrow off its own bow leaves its element before this game time ({@link BowArts}). */
        long brandsAt = SoulData.NEVER;
        private final Map<LivingEntity, Burn> burns = new HashMap<>();
        /** In Bankai: when a storm strikes next, when his last full blow fell, and the little blades on their way. */
        long stormsAt = SoulData.NEVER, struckAt = SoulData.NEVER;
        @Nullable
        OwnBankai.Swarm swarm;
    }

    /** Which way he was thrown, and at which game time. */
    private record Off(Vec3 way, long at) {
    }

    /** A seal on the ground here: whole from this game time, and gone at this one. */
    private record Trap(ServerLevel in, Vec3 at, long whole, long until) {
    }

    /** What eats at a body: so many times more, the next at this game time, for so much. */
    private record Burn(boolean poison, int times, long next, float harm, CeroBeam.Kind kind) {
    }

    /** What leaves an element on whom it strikes, in this colour: what all of its harm would be, and what one is told who falls by it. */
    record Brand(SwordDesign.Element element, int colour, float harm, CeroBeam.Kind kind) {
    }

    static Out out(SoulData data) {
        if (data.own == null) {
            data.own = new Out();
        }
        return data.own;
    }

    /** What he made his sword to be: a plain one if the world has lost it. */
    static SwordDesign design(Player wielder, SoulData data) {
        return data.zanpakuto().spirit().flatMap(id -> OwnSwords.design(wielder.level(), id)).orElse(SwordDesign.PLAIN);
    }

    private static SwordDesign.Move move(Player wielder, SoulData data) {
        SwordDesign design = design(wielder, data);
        return wielder.isShiftKeyDown() ? design.second() : design.first();
    }

    // ---- The key ----

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - move(wielder, data).cost() * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        ShikaiEvents.GatherResult wait = SpiritArt.super.waits(wielder, data, now);
        return wait == null && move(wielder, data) == SwordDesign.Second.MEND && wielder.getHealth() >= wielder.getMaxHealth()
                ? ShikaiEvents.GatherResult.UNHURT : wait;
    }

    /** A trap is set on the ground. */
    @Override
    public boolean hasGround(Player wielder, SoulData data) {
        return move(wielder, data) != SwordDesign.Second.TRAP || under(wielder, TRAP_REACH).getType() != HitResult.Type.MISS;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        if (!(wielder.level() instanceof ServerLevel level)) {
            return;
        }
        SwordDesign design = design(wielder, data);
        SwordDesign.Move move = wielder.isShiftKeyDown() ? design.second() : design.first();
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - move.cost() * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // Nothing of his is gathered, however long the key is down.
        wielder.swing(InteractionHand.MAIN_HAND, true);
        if (move instanceof SwordDesign.Second second) {
            data.sneakArtReadyAt = now + second.rest();
            second(level, wielder, data, design, now);
        } else {
            data.artReadyAt = now + move.rest();
            clears(wielder, data, now);
            first(level, wielder, data, design, now);
        }
    }

    private static void first(ServerLevel level, Player wielder, SoulData data, SwordDesign design, long now) {
        PowerTint tint = PowerTint.of(design.power());
        Vec3 look = wielder.getLookAngle();
        sound(wielder, design.element(), 1.0F);
        switch (design.first()) {
            case WAVE -> data.cast = new Wave(design, CeroBeam.muzzleOf(wielder, 1.0F), look, now + WAVE_LASTS, new HashSet<>());
            case BOLT -> data.cast = new Bolt(design, CeroBeam.muzzleOf(wielder, 1.0F), look, now + BOLT_LASTS);
            case LANCE -> {
                Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
                CeroBeam.Shot shot = CeroBeam.fire(level, wielder, from(level, from), from, look,
                        line(harm(wielder, data, design.first().share()), LANCE_REACH, LANCE_WIDE, design.power()), MANY);
                CeroBeam.trace(level, wielder, shot, 0.16F, design.power(), 8);
                PowerLooks.blast(level, shot.to(), tint, 1.0F);
                motes(level, design.element(), shot.to(), 12, 0.3);
                touch(level, wielder, data, design, shot.struck(), now, true);
            }
            case RING -> {
                Vec3 middle = wielder.getBoundingBox().getCenter();
                PowerLooks.one(level, tint.ring((float) RING, 9), middle, Vec3.ZERO);
                for (int i = 0; i < 24; i++) {
                    Vec3 at = middle.add(Vec3.directionFromRotation(0.0F, i * 15.0F).scale(RING * 0.8));
                    motes(level, design.element(), at, 2, 0.25);
                }
                float harm = harm(wielder, data, design.first().share());
                List<LivingEntity> struck = BankaiArts.within(level, wielder, middle, RING).stream()
                        .filter(each -> BankaiArts.strike(level, wielder, each, ONE, middle, harm)).toList();
                struck.forEach(each -> each.knockback(RING_THROWS, middle.x - each.getX(), middle.z - each.getZ()));
                touch(level, wielder, data, design, struck, now, true);
            }
            case PILLAR -> data.cast = new Pillar(design, ground(wielder, PILLAR_REACH), now + PILLAR_TICKS);
            case DASH -> {
                throwSelf(wielder, data, new Vec3(look.x, Mth.clamp(look.y, -0.3, 0.3) + 0.15, look.z).scale(DASH_PACE), now);
                data.cast = new Dash(design, now + DASH_TICKS, new HashSet<>());
            }
        }
    }

    private static void second(ServerLevel level, Player wielder, SoulData data, SwordDesign design, long now) {
        PowerTint tint = PowerTint.of(design.power());
        sound(wielder, design.element(), 0.8F);
        switch (design.second()) {
            case WALL -> {
                out(data).wallUntil = now + WALL_TICKS;
                SpiritSenses.play(wielder, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.8F, false);
            }
            case LEAP -> {
                Vec3 flat = Vec3.directionFromRotation(0.0F, wielder.getYRot());
                throwSelf(wielder, data, flat.scale(LEAP_ON).add(0.0, LEAP_UP, 0.0), now);
                PowerLooks.blast(level, wielder.position(), tint, 1.5F);
                data.cast = new Leap(design, now);
                out(data).leapsUntil = now + LEAP_MOST;
            }
            case MIST -> {
                if (!wielder.hasEffect(MobEffects.INVISIBILITY)) { // One who is unseen already stays so after a blow.
                    out(data).mistUntil = now + MIST_TICKS;
                }
                wielder.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MIST_TICKS, 0, false, false, true));
                Vec3 middle = wielder.getBoundingBox().getCenter();
                motes(level, design.element(), middle, 30, 0.8);
                SpiritSenses.particles(level, ParticleTypes.CLOUD, middle.x, middle.y, middle.z, 40, 0.9, 0.6, 0.9, 0.02);
                for (Mob hunter : level.getEntitiesOfClass(Mob.class, wielder.getBoundingBox().inflate(MIST_BLINDS),
                        mob -> mob.getTarget() == wielder && mob.getMaxHealth() < BleachConfig.get(BleachConfig.OWN_SWORD_MIST_HEALTH))) {
                    KidoSmoke.loseSight(hunter, wielder, now + MIST_TICKS);
                }
            }
            case CHAIN -> {
                Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
                CeroBeam.Shot shot = CeroBeam.fire(level, wielder, from(level, from), from, wielder.getLookAngle(),
                        line(harm(wielder, data, design.second().share()), CHAIN_REACH, CHAIN_WIDE, design.power()), ONE);
                CeroBeam.trace(level, wielder, shot, 0.07F, design.power(), 10);
                SpiritSenses.play(wielder, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 1.2F, false);
                for (LivingEntity each : shot.struck()) {
                    Vec3 home = wielder.position().subtract(each.position());
                    Kazeshini.pull(each, home.multiply(0.22, 0.1, 0.22).add(0.0, 0.3, 0.0));
                }
                touch(level, wielder, data, design, shot.struck(), now, true);
            }
            case MEND -> data.cast = new Mend(design, now);
            case TRAP -> {
                out(data).trap = new Trap(level, under(wielder, TRAP_REACH).getLocation(), now + TRAP_WHOLE, now + TRAP_TICKS);
                SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 0.6F, false);
            }
        }
    }

    // ---- What flies or falls ----

    private record Wave(SwordDesign design, Vec3 at, Vec3 way, long until, Set<LivingEntity> met) implements Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, from(level, at), at, way,
                    line(harm(wielder, data, design.first().share()), WAVE_FLIES, WAVE_WIDE, design.power()), MANY, met::contains);
            Vec3 to = shot.to();
            met.addAll(shot.struck());
            PowerTint tint = PowerTint.of(design.power());
            PowerLooks.one(level, tint.slash(WAVE_WIDE * 2.0F, 4), to, way.scale(0.2));
            motes(level, design.element(), to, 6, 0.5);
            boolean over = shot.blocked() || shot.negated() || shot.hitBlock() || now >= until;
            if (over) {
                PowerLooks.blast(level, to, tint, 1.0F);
                Cloud.end(data, now, 0);
            } else {
                data.cast = new Wave(design, to, way, until, met);
            }
            touch(level, wielder, data, design, shot.struck(), now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    private record Bolt(SwordDesign design, Vec3 at, Vec3 way, long until) implements Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            float harm = harm(wielder, data, design.first().share());
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, from(level, at), at, way,
                    line(harm, BOLT_FLIES, BOLT_WIDE, design.power()), ONE);
            Vec3 to = shot.to();
            PowerTint tint = PowerTint.of(design.power());
            PowerLooks.one(level, tint.glow(0.5F, 5), to, Vec3.ZERO);
            motes(level, design.element(), to, 5, 0.12);
            boolean taken = shot.blocked() || shot.negated();
            boolean met = taken || shot.hitBlock() || to.distanceTo(at) < BOLT_FLIES - 1.0E-3;
            if (!met && now < until) {
                data.cast = new Bolt(design, to, way, until);
                return;
            }
            Cloud.end(data, now, 0);
            Set<LivingEntity> struck = new HashSet<>(shot.struck());
            if (met && !taken) {
                struck.addAll(CeroBeam.blastAt(level, wielder, from(level, at), to.subtract(way.scale(0.1)), BURST, harm * BURST_SHARE,
                        ONE, shot.struck()));
                PowerLooks.blast(level, to, tint, BURST);
                motes(level, design.element(), to, 24, 0.6);
                SpiritSenses.play(level, to.x, to.y, to.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.0F, 1.1F,
                        false);
            }
            touch(level, wielder, data, design, List.copyOf(struck), now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    private record Pillar(SwordDesign design, Vec3 at, long falls) implements Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            PowerTint tint = PowerTint.of(design.power());
            if (now < falls) {
                if ((falls - now) % 4 == 0) {
                    PowerLooks.one(level, tint.ring((float) PILLAR, 5), at.add(0.0, 0.15, 0.0), Vec3.ZERO);
                }
                return;
            }
            Cloud.end(data, now, 0);
            Vec3 heart = at.add(0.0, 1.0, 0.0);
            float harm = harm(wielder, data, design.first().share());
            List<LivingEntity> struck = BankaiArts.within(level, wielder, heart, PILLAR).stream()
                    .filter(each -> BankaiArts.strike(level, wielder, each, ONE, each.position().add(0.0, 6.0, 0.0), harm)).toList();
            for (int high = 0; high <= 10; high++) {
                PowerLooks.one(level, tint.glow(2.2F, 9), at.add(0.0, 0.6 * high, 0.0), new Vec3(0.0, -0.1, 0.0));
                motes(level, design.element(), at.add(0.0, 0.6 * high, 0.0), 6, 0.6);
            }
            PowerLooks.blast(level, heart, tint, (float) PILLAR);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.4F, false);
            touch(level, wielder, data, design, struck, now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    private record Dash(SwordDesign design, long until, Set<LivingEntity> met) implements Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            Vec3 middle = wielder.getBoundingBox().getCenter();
            float harm = harm(wielder, data, design.first().share());
            List<LivingEntity> struck = BankaiArts.within(level, wielder, middle, DASH_ROUND).stream()
                    .filter(each -> !met.contains(each) && BankaiArts.strike(level, wielder, each, ONE, middle, harm)).toList();
            met.addAll(struck);
            PowerLooks.one(level, PowerTint.of(design.power()).wisp(0.9F, 8), middle, Vec3.ZERO);
            motes(level, design.element(), middle, 5, 0.3);
            if (now >= until) {
                Cloud.end(data, now, 0);
            }
            touch(level, wielder, data, design, struck, now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    private record Leap(SwordDesign design, long from) implements Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            boolean landed = wielder.onGround() || wielder.isInWater();
            if (now - from < LEAP_LEAST || !landed && now - from < LEAP_MOST) {
                motes(level, design.element(), wielder.position(), 2, 0.2);
                return;
            }
            Cloud.end(data, now, 0);
            if (!landed) {
                return;
            }
            Vec3 middle = wielder.position().add(0.0, 0.5, 0.0);
            float harm = harm(wielder, data, design.second().share());
            List<LivingEntity> struck = BankaiArts.within(level, wielder, middle, LANDS).stream()
                    .filter(each -> BankaiArts.strike(level, wielder, each, ONE, middle, harm)).toList();
            PowerLooks.one(level, PowerTint.of(design.power()).ring((float) LANDS, 8), wielder.position().add(0.0, 0.15, 0.0), Vec3.ZERO);
            motes(level, design.element(), middle, 30, 1.2);
            SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.5F, false);
            touch(level, wielder, data, design, struck, now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** He is left alone for so long, or whatever hurts him spills it, and then the next comes the sooner. */
    private record Mend(SwordDesign design, long from) implements Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            boolean spilt = data.lastHurtAt > from;
            if (!spilt && now - from < MEND_TICKS) {
                motes(level, design.element(), wielder.getBoundingBox().getCenter(), 2, 0.5);
                return;
            }
            Cloud.end(data, now, 0);
            if (spilt) {
                data.sneakArtReadyAt = from + design.second().rest() / SPILT;
                ShikaiEvents.tell(wielder, "message.bleach.own_sword.spilt");
                return;
            }
            wielder.heal(wielder.getMaxHealth() * MENDS);
            PowerLooks.aura(wielder, PowerTint.of(design.power()), 0.8F, 12);
            SpiritSenses.play(wielder, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.7F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    // ---- What stays ----

    /** One tick of what he has out, his blade in hand or not: all of it goes as his release ends, but for what eats at a foe. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        Out out = BankaiForms.designed(wielder, data) ? out(data) : data.own;
        if (out == null || !level.tickRateManager().runsNormally()) {
            return;
        }
        if (out.off != null && now > out.off.at) {
            sendOff(wielder, out.off.way); // As his game hears that he got off, it stands him still beside the animal.
            out.off = null;
        }
        if (now < out.leapsUntil) {
            wielder.resetFallDistance(); // He comes down on his own power.
            if (wielder.onGround() && now > out.leapsUntil - LEAP_MOST + LEAP_LEAST) {
                out.leapsUntil = SoulData.NEVER;
            }
        }
        SwordDesign design = design(wielder, data);
        boolean wields = wielder.isAlive() && data.isShikaiActive();
        if (!wields) {
            if (!(data.going instanceof OwnMove)) { // That of its own bow stands without a blade.
                out.wallUntil = SoulData.NEVER;
            }
            out.trap = null;
        } else if (now < out.wallUntil && now % 4 == 0) {
            Vec3 middle = wielder.getBoundingBox().getCenter();
            for (float turn = -WALL_ARC / 2.0F; turn <= WALL_ARC / 2.0F; turn += 20.0F) {
                Vec3 at = middle.add(Vec3.directionFromRotation(0.0F, wielder.getYRot() + turn).scale(1.4));
                PowerLooks.one(level, PowerTint.of(design.power()).glow(0.45F, 5), at.add(0.0, 0.7 * Math.sin(now * 0.3 + turn), 0.0),
                        Vec3.ZERO);
            }
        }
        OwnBankai.mind(level, wielder, data, out, design, now);
        if (out.trap != null) {
            mindTrap(level, wielder, data, design, out, now);
        }
        for (Iterator<Map.Entry<LivingEntity, Burn>> all = out.burns.entrySet().iterator(); all.hasNext();) {
            Map.Entry<LivingEntity, Burn> each = all.next();
            LivingEntity on = each.getKey();
            Burn burn = each.getValue();
            if (!on.isAlive() || on.isRemoved() || on.level() != level || !CeroBeam.mayStrike(wielder, on)) {
                all.remove();
                continue;
            }
            if (now % 4 == 0) {
                motes(level, burn.poison ? SwordDesign.Element.POISON : SwordDesign.Element.FIRE, on.getBoundingBox().getCenter(), 3,
                        on.getBbWidth() * 0.4);
            }
            if (now >= burn.next) {
                if (burn.times <= 1) {
                    all.remove();
                } else {
                    each.setValue(new Burn(burn.poison, burn.times - 1, now + (burn.poison ? POISON_EVERY : FIRE_EVERY), burn.harm, burn.kind));
                }
                BankaiArts.strikeBeside(level, wielder, on, burn.kind, on.position(), burn.harm);
            }
        }
    }

    private static void mindTrap(ServerLevel level, Player wielder, SoulData data, SwordDesign design, Out out, long now) {
        Trap trap = out.trap;
        if (now >= trap.until || trap.in != level || wielder.position().distanceTo(trap.at) > TRAP_LEAVES) {
            out.trap = null;
            return;
        }
        PowerTint tint = PowerTint.of(design.power());
        if (now % 10 == 0) {
            PowerLooks.one(level, tint.ring((float) TRAP_STEP, 9), trap.at.add(0.0, 0.1, 0.0), Vec3.ZERO);
        }
        Vec3 heart = trap.at.add(0.0, 0.5, 0.0);
        if (now < trap.whole || level.getEntitiesOfClass(LivingEntity.class, new AABB(trap.at, trap.at).inflate(TRAP_STEP, 1.5, TRAP_STEP),
                each -> each.isAlive() && CeroBeam.mayStrike(wielder, each)).isEmpty()) {
            return;
        }
        out.trap = null;
        float harm = harm(wielder, data, design.second().share());
        List<LivingEntity> struck = BankaiArts.within(level, wielder, heart, TRAP).stream()
                .filter(each -> BankaiArts.strike(level, wielder, each, ONE, heart, harm)).toList();
        PowerLooks.blast(level, heart, tint, (float) TRAP);
        motes(level, design.element(), heart, 50, 1.0);
        SpiritSenses.play(level, heart.x, heart.y, heart.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 1.2F, false);
        touch(level, wielder, data, design, struck, now, true);
    }

    /**
     * A wall takes half of what comes at its front, as Senbonzakura's does, and the armour of his Bankai some of everything; and
     * a shadow makes all its bearer does softer.
     */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof LivingEntity by && by.hasEffect(ModEffects.SHADE)) {
            event.setAmount(event.getAmount() * ShadeEffect.KEEPS);
        }
        if (!(event.getEntity() instanceof Player wielder) || wielder.level().isClientSide()) {
            return;
        }
        SoulData data = SoulLogic.get(wielder);
        event.setAmount(event.getAmount() * OwnBankai.lets(wielder, data, source));
        if (source.getEntity() instanceof LivingEntity || source.getDirectEntity() instanceof Projectile) {
            Out out = data.own;
            if (out != null && wielder.level().getGameTime() < out.wallUntil && KidoWard.meets(wielder, source, WALL_ARC)) {
                event.setAmount(event.getAmount() * WALL_LETS);
                SpiritSenses.play(wielder, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.5F, false);
            }
        }
    }

    // ---- What its element leaves ----

    /** A full blow of his by hand did harm: his mist is off him, and his element is on his foe. */
    static void struck(Player wielder, LivingEntity on) {
        if (wielder.level() instanceof ServerLevel level) {
            SoulData data = SoulLogic.get(wielder);
            long now = level.getGameTime();
            SwordDesign design = design(wielder, data);
            clears(wielder, data, now);
            touch(level, wielder, data, design, List.of(on), now, false);
            OwnBankai.struck(level, wielder, data, design, on, now);
        }
    }

    /** He shows himself by what he does. */
    private static void clears(Player wielder, SoulData data, long now) {
        if (data.own != null && now < data.own.mistUntil) {
            data.own.mistUntil = SoulData.NEVER;
            wielder.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    static void touch(ServerLevel level, Player wielder, SoulData data, SwordDesign design, List<LivingEntity> struck, long now,
                              boolean move) {
        touch(level, wielder, data, new Brand(design.element(), design.power(), harm(wielder, data, 1.0), ONE), struck, now, move);
    }

    /** The same of whatever bears an element. */
    static void touch(ServerLevel level, Player wielder, SoulData data, Brand brand, List<LivingEntity> struck, long now, boolean move) {
        if (struck.isEmpty()) {
            return;
        }
        Out out = out(data);
        // By hand, what does harm or heals comes no oftener than this, however quick the blade is.
        boolean often = !move && now < out.touchesAt;
        if (!move && !often) {
            out.touchesAt = now + TOUCHES_EVERY;
        }
        Set<LivingEntity> sparked = new HashSet<>(struck);
        for (LivingEntity on : struck) {
            if (!on.isAlive() && brand.element != SwordDesign.Element.LIGHT && brand.element != SwordDesign.Element.THUNDER) {
                continue;
            }
            switch (brand.element) {
                case FIRE, POISON -> {
                    boolean poison = brand.element == SwordDesign.Element.POISON;
                    if (!often) {
                        out.burns.put(on, new Burn(poison, poison ? POISON_TIMES : FIRE_TIMES, now + (poison ? POISON_EVERY : FIRE_EVERY),
                                brand.harm * (poison ? POISON_SHARE : FIRE_SHARE), brand.kind));
                    }
                }
                case ICE -> RimeEffect.lay(on, 1, wielder);
                case THUNDER -> {
                    if (!often) {
                        sparked.add(spark(level, wielder, brand, on, sparked));
                    }
                }
                case WIND -> {
                    on.knockback(WIND_THROWS, wielder.getX() - on.getX(), wielder.getZ() - on.getZ());
                    motes(level, SwordDesign.Element.WIND, on.getBoundingBox().getCenter(), 3, 0.3);
                }
                case STONE -> WeightEffect.lay(on, wielder);
                case LIGHT -> {
                    if (!often && now >= out.healsAt) {
                        out.healsAt = now + HEALS_EVERY;
                        wielder.heal(wielder.getMaxHealth() * LIGHT_HEALS);
                        motes(level, SwordDesign.Element.LIGHT, wielder.getBoundingBox().getCenter(), 4, 0.4);
                    }
                }
                case SHADOW -> {
                    int ticks = SpiritArts.lasts(wielder, on, SHADE_SECONDS);
                    if (ticks > 0) {
                        on.addEffect(new MobEffectInstance(ModEffects.SHADE, ticks, 0, false, false, true), wielder);
                    }
                }
            }
        }
    }

    /**
     * A spark leaps on from whom he struck to the next one near who was not struck and has no spark yet, or stays with the
     * first if nobody is. Returns whom it met.
     */
    private static LivingEntity spark(ServerLevel level, Player wielder, Brand brand, LivingEntity first,
                                      Set<LivingEntity> others) {
        Vec3 from = first.getBoundingBox().getCenter();
        LivingEntity to = BankaiArts.within(level, wielder, from, SPARK_LEAPS).stream().filter(each -> !others.contains(each))
                .min(Comparator.comparingDouble(each -> each.distanceToSqr(first))).orElse(first);
        if (!to.isAlive()) {
            return to;
        }
        Vec3 at = to.getBoundingBox().getCenter();
        if (to != first) {
            CeroBeam.trace(level, null, new CeroBeam.Shot(from, at, false, false, List.of(), 0), 0.05F, brand.colour, 5);
        }
        motes(level, SwordDesign.Element.THUNDER, at, 10, 0.3);
        SpiritSenses.play(to, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.35F, 1.9F, false);
        BankaiArts.strikeBeside(level, wielder, to, brand.kind, from, brand.harm * SPARK_SHARE);
        return to;
    }

    // ---- Of use to all ----

    static float harm(Player wielder, SoulData data, double share) {
        return ZanpakutoLogic.artDamage(data, share * BleachConfig.get(BleachConfig.OWN_SWORD_STRENGTH),
                BankaiForms.inBankai(wielder, data));
    }

    static CeroBeam.Spec line(float harm, double reach, float wide, int colour) {
        return new CeroBeam.Spec(harm, reach, wide, 0.0F, 0.0F, 0, 0.0F, colour, 1, 0, false);
    }

    /** What a shield meets: not a blow of his hand, but what comes from here. */
    static Marker from(ServerLevel level, Vec3 at) {
        Marker from = new Marker(EntityType.MARKER, level);
        from.setPos(at);
        return from;
    }

    /** At the feet of whom he looks at, or on the ground under the place he does. */
    private static Vec3 ground(Player wielder, double reach) {
        return GintoSpells.look(wielder, reach) instanceof EntityHitResult on ? on.getEntity().position() : under(wielder, reach).getLocation();
    }

    /** The ground under what he looks at; a miss if that is too far down. */
    private static BlockHitResult under(Player wielder, double reach) {
        HitResult met = GintoSpells.look(wielder, reach);
        Vec3 at = met == null ? wielder.position() : met instanceof EntityHitResult on ? on.getEntity().position().add(0.0, 0.1, 0.0)
                : met.getLocation().subtract(wielder.getLookAngle().scale(0.1));
        return SpiritClip.clip(wielder.level(), new ClipContext(at, at.subtract(0.0, FALLS, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wielder)).block();
    }

    /** He leaps, and comes down unhurt, whatever is in his hand by then. */
    static void leaps(Player leaper, SoulData data, Vec3 way, long now) {
        throwSelf(leaper, data, way, now);
        out(data).leapsUntil = now + LEAP_MOST;
    }

    /** Sends him off this way. On an animal he would stay where he is, so he leaves it, however high it flies; but not what holds him fast. */
    private static void throwSelf(Player wielder, SoulData data, Vec3 way, long now) {
        if (wielder.isPassenger() && !Negacion.held(wielder)) {
            wielder.stopRiding();
            out(data).off = new Off(way, now);
            out(data).leapsUntil = now + LEAP_MOST;
        }
        sendOff(wielder, way);
    }

    /** His own game is told at once. */
    private static void sendOff(Player wielder, Vec3 way) {
        wielder.setDeltaMovement(way);
        wielder.hurtMarked = true;
        if (wielder instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    static void motes(ServerLevel level, SwordDesign.Element element, Vec3 at, int many, double wide) {
        ParticleOptions mote = switch (element) {
            case FIRE -> ParticleTypes.FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case THUNDER -> ParticleTypes.ELECTRIC_SPARK;
            case WIND -> ParticleTypes.CLOUD;
            case STONE -> ParticleTypes.DUST_PLUME;
            case POISON -> ParticleTypes.ITEM_SLIME;
            case LIGHT -> ParticleTypes.END_ROD;
            case SHADOW -> ParticleTypes.SMOKE;
        };
        SpiritSenses.particles(level, mote, at.x, at.y, at.z, many, wide, wide, wide, 0.02);
    }

    static void sound(Player wielder, SwordDesign.Element element, float volume) {
        SoundEvent heard = switch (element) {
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case ICE -> SoundEvents.PLAYER_HURT_FREEZE;
            case THUNDER -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case WIND -> SoundEvents.BREEZE_SHOOT;
            case STONE -> SoundEvents.MACE_SMASH_GROUND;
            case POISON -> SoundEvents.SLIME_ATTACK;
            case LIGHT -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case SHADOW -> SoundEvents.SCULK_CATALYST_BLOOM;
        };
        SpiritSenses.play(wielder, heard, SoundSource.PLAYERS, element == SwordDesign.Element.THUNDER ? 0.4F * volume : volume,
                element == SwordDesign.Element.THUNDER ? 1.7F : 1.1F, false);
    }
}
