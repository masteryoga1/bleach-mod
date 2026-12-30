package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.KorogiDome;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Suzumushi Tsuishiki: Enma Kōrogi, a black dome over the place where it is called. Whoever is in it and does not hold its hilt
 * sees nothing, hears nothing and feels no reiatsu; only touch is left. A creature loses whom it was after, unless it is
 * against him, or he has just struck it or it him; his blow on one that does not know where he is goes deeper. The dome
 * stands where it is until he leaves it, his Bankai ends, or a blast from without breaks it; the Technique key raises it anew.
 */
public final class Enma {
    /** Ticks between two looks at who is in the dome, and how long the dark and vanilla's blindness outlast the last. */
    private static final int EACH = 5, SENSELESS = 10, BLIND = 30;
    /** How near a body feels him, from its side to his, and for how many ticks it knows where he is after a blow. */
    private static final double TOUCH = 1.0;
    private static final int KNOWS = 20;
    /** Whom a Bakudō of so many seconds would not hold at all, no dome takes a sense from. */
    private static final double SHRUGS = 5.0;

    private Enma() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Enma::onChangeTarget);
        bus.addListener(Enma::onIncomingDamage);
        bus.addListener(Enma::onDamaged);
    }

    /** What one soul's Bankai has raised: the dome, or null when it has fallen, who is in it, and who knows of him, till when. */
    static final class Dome {
        @Nullable
        private KorogiDome shell;
        private List<LivingEntity> in = List.of();
        private final Map<LivingEntity, Long> touched = new HashMap<>();
    }

    /** Whether this dome is the one that stands for him. */
    public static boolean stands(Player wielder, KorogiDome shell) {
        SoulData data = SoulLogic.get(wielder);
        return data.isBankaiActive() && data.dome != null && data.dome.shell == shell;
    }

    /** Those whose senses his dome has now: none while none stands. */
    static List<LivingEntity> in(SoulData data) {
        return data.dome == null || data.dome.shell == null ? List.of()
                : data.dome.in.stream().filter(LivingEntity::isAlive).toList();
    }

    /** One tick of a soul that may hold the Bankai. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (!data.isBankaiActive()) {
            data.dome = null; // The dome goes by itself.
            return;
        }
        if (data.dome != null && data.dome.shell != null) {
            data.dome.shell.hum(data.cast instanceof EnmaArt.Tone);
        }
        if (!BankaiForms.domed(wielder, data)) {
            return; // The blade is out of his hand for a moment: the dome stands so long.
        }
        if (data.dome == null) {
            raise(level, wielder, data);
        }
        Dome dome = data.dome;
        if (dome.shell == null) {
            return;
        }
        if (dome.shell.isRemoved() || dome.shell.level() != level || !dome.shell.covers(wielder)) {
            falls(wielder, data, "message.bleach.enma.left");
            return;
        }
        dome.touched.values().removeIf(until -> now >= until);
        if (now % EACH == 0L) {
            dome.in = SpiritProjectiles.creaturesIn(level, dome.shell.reach(), each -> dome.shell.covers(each)
                    && !(each instanceof InnerHollow) && KidoLogic.mayBind(wielder, each) // Nobody in another's fight, either.
                    && SpiritArts.lasts(wielder, each, SHRUGS) > 0);
            dome.in.forEach(each -> darkens(wielder, dome, each, now));
        }
    }

    /** The key in Bankai, and its call: a dome over where he stands, in place of any other. */
    static void raise(ServerLevel level, Player wielder, SoulData data) {
        data.dome = new Dome();
        data.dome.shell = KorogiDome.over(level, wielder, (float) BleachConfig.get(BleachConfig.SUZUMUSHI_DOME_RADIUS));
        SpiritSenses.play(wielder, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 2.0F, 0.6F, false);
        SpiritSenses.play(wielder, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.4F, 0.5F, false);
    }

    /** All senses but one go from this body, as long as it is in there. */
    private static void darkens(Player wielder, Dome dome, LivingEntity each, long now) {
        each.addEffect(new MobEffectInstance(ModEffects.SENSELESS, SENSELESS, 0, false, false, false), wielder);
        if (each instanceof Player) {
            each.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND, 0, false, false, false), wielder);
        } else if (each instanceof Mob mob) {
            LivingEntity after = mob.getTarget();
            if (after != null && after != wielder && !feels(mob, after)) {
                KidoSmoke.loseSight(mob, after, now);
            }
            if (feels(mob, wielder) || dome.touched.containsKey(mob)) {
                if (KidoSmoke.lost(mob, wielder)) {
                    KidoSmoke.markLost(mob, wielder, Long.MIN_VALUE); // It may find him again.
                }
            } else {
                KidoSmoke.loseSight(mob, wielder, now + EACH + 1);
            }
        }
    }

    private static boolean feels(LivingEntity each, LivingEntity other) {
        return each.getBoundingBox().inflate(TOUCH).intersects(other.getBoundingBox());
    }

    /** The dome is no more, and he is told why. */
    static void falls(Player wielder, SoulData data, @Nullable String why) {
        KorogiDome shell = data.dome == null ? null : data.dome.shell;
        if (shell == null) {
            return;
        }
        data.dome.shell = null;
        data.dome.in = List.of();
        if (shell.level() instanceof ServerLevel level) {
            Vec3 at = shell.position();
            double wide = shell.radius() * 0.5;
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, at.x, at.y + wide, at.z, 200, wide, wide * 0.5, wide, 0.1);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.5F, false);
        }
        if (why != null) {
            ShikaiEvents.tell(wielder, why);
        }
    }

    /**
     * A blast went from here to there: each dome it came to from without, let off by one who may strike the soul that raised
     * it, breaks. From within it breaks nothing. {@link Cloud#blownBy} asks, for a blast strong enough.
     */
    static void blown(ServerLevel level, @Nullable Entity shooter, Vec3 from, Vec3 to) {
        for (ServerPlayer wielder : level.players()) {
            blown(wielder, shooter, from, to);
        }
    }

    /** The same for the dome of this soul, if it has one. Tests, whose wielders no level lists, call it themselves. */
    public static void blown(Player wielder, @Nullable Entity shooter, Vec3 from, Vec3 to) {
        SoulData data = SoulLogic.get(wielder);
        KorogiDome shell = data.dome == null ? null : data.dome.shell;
        if (shell == null || shell.level() != wielder.level() || shell.covers(from) || !CeroBeam.mayStrike(shooter, wielder)) {
            return;
        }
        Vec3 way = to.subtract(from);
        double along = Math.clamp(shell.position().subtract(from).dot(way) / Math.max(way.lengthSqr(), 1.0E-6), 0.0, 1.0);
        if (shell.covers(from.add(way.scale(along)))) {
            falls(wielder, data, "message.bleach.enma.broken");
        }
    }

    // ---- Touch ----

    /** A creature without its senses goes for nobody it does not touch, but for whom it has just struck, or who it. */
    private static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next != null && event.getEntity() instanceof Mob mob && mob.hasEffect(ModEffects.SENSELESS) && !feels(mob, next)
                && !(mob.getLastHurtByMob() == next && mob.tickCount - mob.getLastHurtByMobTimestamp() < KNOWS)
                && !(mob.getLastHurtMob() == next && mob.tickCount - mob.getLastHurtMobTimestamp() < KNOWS)) {
            event.setCanceled(true);
        }
    }

    /** His blow on one that does not know where he is, and so cannot brace itself, goes deeper. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Dome dome = domeOf(event.getSource().getEntity());
        LivingEntity struck = event.getEntity();
        if (dome != null && BakudoEffect.ownBlow(event.getSource()) && dome.in.contains(struck) && !dome.touched.containsKey(struck)
                && !feels(struck, (LivingEntity) event.getSource().getEntity())) {
            event.setAmount(event.getAmount() * (float) BleachConfig.get(BleachConfig.SUZUMUSHI_UNSEEN_FACTOR));
        }
    }

    /** Whom he has struck by hand, and who him, knows for a moment where he is. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getNewDamage() > 0.0F) || !BakudoEffect.ownBlow(event.getSource())) {
            return;
        }
        LivingEntity struck = event.getEntity();
        long until = struck.level().getGameTime() + KNOWS;
        Dome his = domeOf(event.getSource().getEntity()), over = domeOf(struck);
        if (his != null && his.in.contains(struck)) {
            his.touched.put(struck, until);
        }
        if (over != null && event.getSource().getEntity() instanceof LivingEntity striker && over.in.contains(striker)) {
            over.touched.put(striker, until);
        }
    }

    /** The dome that stands for this creature, or null. Server side. */
    @Nullable
    private static Dome domeOf(@Nullable Entity wielder) {
        if (!(wielder instanceof Player player) || player.level().isClientSide()) {
            return null;
        }
        Dome dome = SoulLogic.get(player).dome;
        return dome == null || dome.shell == null ? null : dome;
    }

    /** The Technique key in Bankai: he calls it over himself again. */
    static void press(ServerLevel level, Player wielder, SoulData data, long now) {
        data.artReadyAt = now + 20L * BleachConfig.get(BleachConfig.SUZUMUSHI_DOME_WAIT_SECONDS);
        falls(wielder, data, null);
        raise(level, wielder, data);
        wielder.swing(InteractionHand.MAIN_HAND, true);
    }
}
