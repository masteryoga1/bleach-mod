package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.Wonderweiss;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;

/**
 * Ryūjin Jakka, the oldest and strongest blade of fire. A full swing sets whom it lands on alight. The Technique key is
 * Taimatsu: a torch swung, and a front of flame that goes out before him and burns all in its way, once. Sneaking, it is
 * Jōkaku Enjō: a ring of fire about where he looks, that nobody but he goes through unburnt, or easily. While he holds it
 * released no fire harms him. Near a released {@link Wonderweiss} every flame of it goes into him. In Bankai there are no
 * flames, and both are {@link Zanka}'s.
 */
public final class Ryujin implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("ryujin_jakka"));
    static final SpiritArt ART = new Ryujin();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** What a sweep costs, and a ring, of maximum reiryoku. */
    private static final float COST = 0.1F, RING_COST = 0.15F;
    /** How far the front goes in a tick, and in all, in blocks, and how wide it is, in degrees. */
    private static final double PACE = 1.0, REACH = 12.0;
    private static final float WIDE = 100.0F;
    /** How far off the ring may be laid, how far below there its ground may be, and beyond where he may not leave it. */
    private static final double LAID = 16.0, FALLS = 8.0, LEAVES = 48.0;
    /** The ring's radius to the middle of the fire, how thick that is to either side, how tall, and how deep. */
    private static final double RING = 5.0, THICK = 0.6, TALL = 5.0, DEEP = 1.0;
    /** How hard it throws back whom it burns. */
    private static final double THROWS = 0.7;

    private Ryujin() {
    }

    static void register(IEventBus bus) {
        Zanka.register(bus);
        Noose.register(bus);
        Sogyo.register(bus);
        Katen.register(bus);
        Karamatsu.register(bus);
        Ryumon.register(bus);
        Enma.register(bus);
        Sakasama.register(bus);
        Fusagari.register(bus);
        bus.addListener(EntityInvulnerabilityCheckEvent.class, event -> {
            if (event.getSource().is(DamageTypeTags.IS_FIRE) && event.getEntity() instanceof Player player && holds(player)) {
                event.setInvulnerable(true);
            }
        });
    }

    /** Whether this player has it in hand, released, and his own. */
    private static boolean holds(Player player) {
        ZanpakutoBlade blade = ZanpakutoItem.blade(player.getMainHandItem());
        return player.getMainHandItem().getItem() instanceof ZanpakutoItem && blade.released()
                && ZanpakutoLogic.isOwnBlade(player.getMainHandItem(), player)
                && ShikaiEvents.spiritOf(player, SoulLogic.get(player), blade)
                .filter(spirit -> spirit.ability() == ZanpakutoSpirit.Ability.FLAMES).isPresent();
    }

    /** Sets a body alight, and melts whatever rime it wears. */
    static void burn(LivingEntity body) {
        body.igniteForSeconds(BleachConfig.get(BleachConfig.RYUJIN_JAKKA_BURN_SECONDS));
        body.removeEffect(ModEffects.RIME);
    }

    /** Sets a body his swing has landed on alight, unless Wonderweiss keeps the blade from it there. */
    static void lights(LivingEntity body) {
        if (Wonderweiss.sealing(body.level(), body.position()) == null) {
            burn(body);
        }
    }

    /** Does a body this much harm by his fire, and sets it alight. True if it was hurt. */
    static boolean scorch(ServerLevel level, Player wielder, LivingEntity body, float harm) {
        boolean hurt = BankaiArts.strike(level, wielder, body, KIND, body.position(), harm);
        if (hurt) {
            burn(body);
        }
        return hurt;
    }

    // ---- The key ----

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? RING_COST : COST;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // The fire is always there: he gathers none.
        wielder.swing(InteractionHand.MAIN_HAND, true);
        boolean remnant = BankaiForms.remnantFlame(wielder, data);
        if (!remnant) {
            SpiritSenses.play(wielder, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.5F, 0.6F, false);
        }
        if (wielder.isShiftKeyDown()) {
            data.sneakArtReadyAt = now + 20L * BleachConfig.get(BleachConfig.RYUJIN_JAKKA_RING_WAIT_SECONDS);
            if (remnant) {
                Zanka.robe(wielder, data, now + 20L * BleachConfig.get(BleachConfig.RYUJIN_JAKKA_RING_SECONDS));
                return;
            }
            data.ring = new Ring(ground(wielder), now + 20L * BleachConfig.get(BleachConfig.RYUJIN_JAKKA_RING_SECONDS));
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.jokaku_enjo"));
            return;
        }
        data.artReadyAt = now + BleachConfig.get(BleachConfig.RYUJIN_JAKKA_WAIT_TICKS);
        if (remnant && wielder.level() instanceof ServerLevel level) {
            Zanka.cut(level, wielder, data);
            return;
        }
        data.cast = new Sweep(wielder.getEyePosition(), CeroBeam.muzzleOf(wielder, 1.0F), wielder.getLookAngle(), now,
                new HashSet<>());
    }

    /** At the feet of whom he looks at, or on the ground under the block, or the air, that he does. */
    private static Vec3 ground(Player wielder) {
        HitResult met = GintoSpells.look(wielder, LAID);
        if (met instanceof EntityHitResult on) {
            return on.getEntity().position();
        }
        Vec3 at = met == null ? wielder.position() : met.getLocation().subtract(wielder.getLookAngle().scale(0.1));
        return SpiritClip.clip(wielder.level(), new ClipContext(at, at.subtract(0.0, FALLS, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wielder)).block().getLocation();
    }

    private static float harm(Player wielder, SoulData data, double share) {
        return ZanpakutoLogic.artDamage(data, share, BankaiForms.inBankai(wielder, data));
    }

    /** Whether fire goes from here to there: through no stone, and no Dankū raised against him. */
    private static boolean open(ServerLevel level, Player wielder, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder))
                .block().getType() == HitResult.Type.MISS && !DankuWall.shelters(level, from, to, wielder, DankuWall.Art.GETSUGA);
    }

    // ---- Taimatsu ----

    /** The front loosed from here, this way, at this game time, and whom it has burnt. */
    private record Sweep(Vec3 eyes, Vec3 from, Vec3 way, long since, Set<UUID> burnt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (BankaiForms.remnantFlame(wielder, data)) {
                // His Bankai draws every flame in.
                Cloud.end(data, now, 0);
                return;
            }
            double far = Math.min(REACH, (now - since) * PACE);
            double side = Math.toRadians(WIDE / 2.0);
            for (Vec3 at : List.of(from, front(wielder, 0.0, far), front(wielder, -side, far), front(wielder, side, far))) {
                if (Wonderweiss.takes(level, wielder, at)) { // All of it goes into him, wherever it comes near him.
                    Cloud.end(data, now, 0);
                    return;
                }
            }
            float harm = harm(wielder, data, BleachConfig.get(BleachConfig.RYUJIN_JAKKA_SWEEP_SHARE));
            for (LivingEntity each : CeroBeam.inCone(level, wielder, eyes, DankuWall.Art.GETSUGA, from, way, far, WIDE)) {
                if (burnt.add(each.getUUID())) {
                    scorch(level, wielder, each, harm);
                }
            }
            blaze(level, wielder, far);
            if (far >= REACH) {
                Cloud.end(data, now, 0);
            }
        }

        /** Where the front is, this far out, turned this far from its middle, in radians. */
        private Vec3 front(Player wielder, double turn, double far) {
            Vec3 flat = new Vec3(way.x, 0.0, way.z);
            Vec3 ahead = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, wielder.getYRot()) : flat.normalize();
            return from.add(ahead.yRot((float) turn).scale(far * Math.max(0.2, flat.length())).add(0.0, way.y * far, 0.0));
        }

        /** The front is an arc, but for what of it a wall has stopped: it is drawn there, and sets off a net it goes through. */
        private void blaze(ServerLevel level, Player wielder, double far) {
            int half = Math.max(2, (int) (far * 0.8));
            for (int i = -half; i <= half; i++) {
                Vec3 to = front(wielder, Math.toRadians(WIDE / 2.0 * i / half), far);
                if (open(level, wielder, from, to)) {
                    Tobiume.touch(level, wielder, from, to);
                    SpiritSenses.particles(level, ParticleTypes.FLAME, to.x, to.y, to.z, 8, 0.3, 1.0, 0.3, 0.04);
                    if (i % 3 == 0) {
                        SpiritSenses.particles(level, ParticleTypes.LAVA, to.x, to.y - 0.6, to.z, 1, 0.2, 0.2, 0.2, 0.0);
                    }
                }
            }
        }

        /** The wait runs from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }

    // ---- Jōkaku Enjō ----

    /** One that burns about here until this game time. */
    record Ring(Vec3 at, long until) {
    }

    /**
     * One tick of a soul with a ring about: it goes out in time, or as his Shikai ends, in hand or not, or as he leaves it, or
     * as his Bankai draws all his fire into the blade.
     */
    public static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        Ring ring = data.ring;
        if (ring == null) {
            return;
        }
        Vec3 at = ring.at;
        if (now >= ring.until || wielder.position().distanceTo(at) > LEAVES || !wielder.isAlive() || !data.isShikaiActive()
                || BankaiForms.remnantFlame(wielder, data)) {
            data.ring = null;
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.6F, false);
            return;
        }
        if (Wonderweiss.takes(level, wielder, at)) {
            data.ring = null;
            return;
        }
        float harm = harm(wielder, data, BleachConfig.get(BleachConfig.RYUJIN_JAKKA_RING_SHARE));
        double out = RING + THICK;
        Vec3 heart = at.add(0.0, 1.0, 0.0); // The fire goes out from here: a wall keeps off what stands behind it.
        for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(at.x - out, at.y - DEEP, at.z - out,
                at.x + out, at.y + TALL, at.z + out), body -> body.isAlive() && CeroBeam.mayStrike(wielder, body))) {
            Vec3 off = each.position().subtract(at).multiply(1.0, 0.0, 1.0);
            double from = off.length(), side = each.getBbWidth() / 2.0;
            if (Math.abs(from - RING) > THICK + side || !CeroBeam.inTheOpen(level, heart, each.getBoundingBox())
                    || DankuWall.shelters(level, heart, each.getBoundingBox().getCenter(), wielder, DankuWall.Art.GETSUGA)
                    || !scorch(level, wielder, each, harm)) {
                continue;
            }
            // Back to the side it came from: in, if its middle is in still.
            Vec3 back = from < RING ? off : off.scale(-1.0);
            each.knockback(THROWS, back.x, back.z);
            each.hurtMarked = true;
        }
        if (now % 2L == 0L) {
            for (int i = 0; i < 32; i++) {
                double turn = (i + now % 4L * 0.25) * Math.PI / 16.0;
                Vec3 on = heart.add(RING * Math.cos(turn), 0.2, RING * Math.sin(turn));
                if (open(level, wielder, heart, on)) {
                    SpiritSenses.particles(level, ParticleTypes.FLAME, on.x, on.y, on.z, 5, 0.25, 0.9, 0.25, 0.02);
                }
            }
        }
        if (now % 20L == 0L) {
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 2.0F, 0.7F, false);
        }
    }
}
