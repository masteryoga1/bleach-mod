package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BlackSun;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.TrainingDummy;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Fushi no Kōjō, Kazeshini's Bankai: a black sun of chains over the fight ({@link BlackSun}), and one rope out of it about
 * two necks, its wielder's and his foe's. The Technique key ties whom he looks at, or drags in whom he has tied. Who is tied
 * cannot go far from him, and loses blood and reiryoku to the rope, which feeds him by it; and while somebody is tied, and he
 * has the reiryoku to pay for it, no blow kills him.
 */
public final class Noose {
    /** How far off he ties a neck, how far from him the rope lets it go, and how far off it has torn itself out of it. */
    static final double REACH = 16.0;
    public static final double ROPE = 12.0;
    private static final double TORN = 40.0;
    /** What a tie costs, and dragging in whom it holds, of maximum reiryoku. */
    static final float TIES = 0.1F, DRAGS = 0.05F;
    /** The ticks from one drawing tight to the next, and the share of its reiryoku a soul loses by it. */
    private static final int TIGHTENS = 20;
    private static final double DRAINS = 0.02;
    /** The part of what the rope does that he has of it, in health. */
    private static final float FEEDS = 0.5F;
    /** How hard it holds at its end, and how much of the way to him one drag covers in a tick. */
    private static final double HOLDS = 0.45, HITHER = 0.13;
    private static final CeroBeam.Kind KIND = Kazeshini.KIND;

    private Noose() {
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, Noose::onDamagePre);
    }

    /** Whom this soul has tied, alive, here and still his to strike, or null. */
    @Nullable
    public static LivingEntity tied(Player wielder, SoulData data) {
        LivingEntity foe = data.noosed;
        return foe != null && foe.isAlive() && foe.level() == wielder.level() && foe.distanceTo(wielder) <= TORN
                && BankaiForms.noose(wielder, data) && CeroBeam.mayStrike(wielder, foe) ? foe : null;
    }

    /** Whom the key is about: another he looks at, or else whom he has tied. */
    @Nullable
    static LivingEntity goal(Player wielder, SoulData data) {
        LivingEntity seen = BankaiArts.lookedAt(wielder, REACH);
        return seen != null ? seen : tied(wielder, data);
    }

    /** What the key costs as things are, of maximum reiryoku. */
    static float cost(Player wielder, SoulData data) {
        LivingEntity goal = goal(wielder, data);
        return goal != null && goal == tied(wielder, data) ? DRAGS : TIES;
    }

    /** The key: ties him, or drags him in who is tied. */
    static void press(Player wielder, SoulData data, long now) {
        LivingEntity foe = goal(wielder, data);
        if (!(wielder.level() instanceof ServerLevel level) || foe == null) {
            return;
        }
        if (foe != tied(wielder, data)) {
            LivingEntity before = data.noosed;
            long since = data.noosedAt;
            data.noosed = foe;
            data.noosedAt = now;
            if (!tighten(level, wielder, data, foe, BleachConfig.get(BleachConfig.KAZESHINI_CHAIN_SHARE))) {
                data.noosed = before; // What it cannot hurt, such as an armour stand, it cannot hold.
                data.noosedAt = since;
                return;
            }
            if (foe instanceof Player held) {
                ShikaiEvents.tell(held, Component.translatable("message.bleach.noose.tied").withStyle(ChatFormatting.DARK_GREEN));
            }
            SpiritSenses.play(foe, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.6F, 0.5F, false);
            return;
        }
        if (tighten(level, wielder, data, foe, BleachConfig.get(BleachConfig.KAZESHINI_DRAG_SHARE)) && foe.isAlive()) {
            Vec3 way = wielder.position().subtract(foe.position());
            Kazeshini.pull(foe, way.multiply(HITHER, 0.0, HITHER).add(0.0, 0.35, 0.0));
        }
        SpiritSenses.play(foe, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.4F, 0.6F, false);
    }

    /** One tick of a soul that may hold the Bankai: the sun is over it, and the rope does its work. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (!BankaiForms.noose(wielder, data)) {
            data.noosed = null; // The sun goes by itself.
            return;
        }
        if (data.sun == null || data.sun.isRemoved() || data.sun.level() != level) {
            data.sun = BlackSun.out(level, wielder);
        }
        LivingEntity foe = tied(wielder, data);
        if (foe == null) {
            data.noosed = null;
            return;
        }
        Vec3 way = wielder.position().subtract(foe.position());
        if (way.length() > ROPE && !(data.cast instanceof NooseArt.Hanging)) {
            Vec3 on = foe.getDeltaMovement(), back = way.normalize().scale(HOLDS);
            Kazeshini.pull(foe, new Vec3(back.x, Math.max(on.y, back.y), back.z));
        }
        if (now > data.noosedAt && (now - data.noosedAt) % TIGHTENS == 0L) {
            float before = foe.getHealth() + foe.getAbsorptionAmount();
            if (tighten(level, wielder, data, foe, BleachConfig.get(BleachConfig.KAZESHINI_NOOSE_SHARE))) {
                wielder.heal(FEEDS * Math.max(0.0F, before - foe.getHealth() - foe.getAbsorptionAmount()));
            }
            if (foe.isAlive() && SoulLogic.hasSoul(foe)) {
                SoulLogic.drawOff(SoulLogic.get(foe), DRAINS, now);
            }
            SpiritSenses.play(foe, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.8F, 0.5F, false);
        }
    }

    /** The rope does him this share of harm, from over his head, so that no shield is in the way, and beside any other blow. */
    static boolean tighten(ServerLevel level, Player wielder, SoulData data, LivingEntity foe, double share) {
        Vec3 neck = foe.getEyePosition();
        boolean done = BankaiArts.strikeBeside(level, wielder, foe, KIND, new Vec3(foe.getX(), neck.y + 1.0, foe.getZ()),
                ZanpakutoLogic.artDamage(data, share, true));
        SpiritSenses.particles(level, ParticleTypes.SMOKE, neck.x, neck.y - 0.2, neck.z, 4, 0.2, 0.05, 0.2, 0.0);
        return done;
    }

    /**
     * No blow kills who wears it with another while he can pay for it: one that would kill its wielder, with somebody tied, leaves him
     * at one health and takes reiryoku of him instead. {@code /kill} and the void still can.
     */
    private static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player wielder) || wielder.level().isClientSide() || !SoulLogic.hasSoul(wielder)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        SoulData data = SoulLogic.get(wielder);
        float health = wielder.getHealth(), soaks = wielder.getAbsorptionAmount();
        if (data.noosed == null || health - Math.max(0.0F, event.getNewDamage() - soaks) > 0.0F || tied(wielder, data) == null
                || data.noosed instanceof TrainingDummy) {
            return;
        }
        float cost = (float) (BleachConfig.get(BleachConfig.KAZESHINI_LIFE_COST) * data.maxReiryoku());
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            return;
        }
        data.setReiryoku(data.reiryoku() - cost);
        event.setNewDamage(VisoredLogic.clampedBlow(event.getNewDamage(), health, soaks, 1.0F));
        ShikaiEvents.tell(wielder, Component.translatable("message.bleach.noose.lives").withStyle(ChatFormatting.DARK_GREEN));
        SpiritSenses.play(wielder, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.5F, 0.5F, false);
    }

    /** Whether this sun is his, and he holds the Bankai it hangs over. */
    public static boolean has(Player wielder, BlackSun sun) {
        SoulData data = SoulLogic.get(wielder);
        return data.sun == sun && BankaiForms.noose(wielder, data);
    }

    /** So high over the middle of the two, from his own eyes up, or as high as there is room for; over him with nobody tied. */
    public static Vec3 over(ServerLevel level, Player wielder, double high) {
        LivingEntity foe = tied(wielder, SoulLogic.get(wielder));
        Vec3 eyes = wielder.getEyePosition();
        Vec3 middle = foe == null ? eyes : room(level, wielder, eyes, eyes.add(foe.position().subtract(wielder.position())
                .multiply(0.5, 0.0, 0.5)));
        return room(level, wielder, middle, middle.add(0.0, high, 0.0));
    }

    /** The end of this way, or where stone first is on it, a sun's half breadth nearer. */
    private static Vec3 room(ServerLevel level, Player wielder, Vec3 from, Vec3 to) {
        Vec3 met = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder))
                .block().getLocation(), way = met.subtract(from);
        return met.equals(to) ? to : from.add(way.scale(Math.max(0.0, 1.0 - 1.2 / Math.max(1.2, way.length()))));
    }
}
