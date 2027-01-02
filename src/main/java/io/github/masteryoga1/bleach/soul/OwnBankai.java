package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Bankai of a sword of a player's own making: while he holds it, the one great thing he chose ({@link SwordDesign.Might}), and
 * two arts that all such swords have, each in its own element and colour. What a Might adds to a blow is less for a quick
 * blade, which strikes oftener, so that none goes best with any other part.
 */
record OwnBankai(String id, double cost, int waitSeconds) implements BankaiArt {
    /** The great ring about him, and the pillar of heaven, which he sends where he looks. */
    static final BankaiArt RING = new OwnBankai("dairin", 0.2, 45), PILLAR = new OwnBankai("tenchu", 0.4, 180);
    /** What his Might puts on his body, one for each attribute. */
    static final ResourceLocation ID = BleachMod.id("bankai_own");

    /** How far a storm goes for those he fights, the ticks between its strokes, how many it strikes, and how hard. */
    private static final double STORM = 7.0, FALLS_FROM = 5.0;
    private static final int STORM_EVERY = 40, STRUCK = 3, LATELY = 100;
    private static final float STORM_SHARE = 0.25F;
    /** How much further a giant blade reaches, how far about whom it strikes it goes, and what it does to him and to them. */
    private static final double REACHES = 1.5, SWEEP = 2.5;
    private static final float GIANT_SHARE = 0.1F, SWEEP_SHARE = 0.2F;
    /** How much of any harm an armour lets through. */
    private static final float ARMOUR_LETS = 0.75F;
    private static final double RUNS = 0.2, JUMPS = 0.15, FLOATS = -0.4;
    /** As far as one with wings has ever fallen. */
    private static final float FALLS = 1.5F;
    /** The little blades of a swarm that go for whom he struck, the ticks between them, how hard each is, and how far they go. */
    private static final int BLADES = 3, BLADE_EVERY = 3;
    private static final float BLADE_SHARE = 0.07F;
    private static final double BLADE_FLIES = 20.0;
    /** The strokes a second of a blade for which these shares are meant. */
    private static final float PACE = 1.6F;

    /** Ticks until the ring goes out, how far each ring is from the last, how many there are, and how hard it throws. */
    private static final int RING_WINDS = 10, RINGS = 4;
    private static final double RING_STEP = 2.0, RING_THROWS = 0.6;
    /** The same for the pillar, how far it goes, how wide it is, and how far it bursts where it ends, for half. */
    private static final int PILLAR_WINDS = 20;
    private static final double PILLAR_REACH = 30.0;
    private static final float PILLAR_WIDE = 1.5F, PILLAR_BURST = 4.0F;
    /** It stops at nobody. */
    private static final CeroBeam.Kind ALL = new CeroBeam.Kind(OwnArt.DAMAGE, true, Integer.MAX_VALUE);

    /** So many little blades are still to go for this body, the next at this game time. */
    record Swarm(LivingEntity on, int left, long next) {
    }

    private static boolean has(Player wielder, SoulData data, SwordDesign.Might might) {
        return BankaiForms.designed(wielder, data) && OwnArt.design(wielder, data).might() == might;
    }

    // ---- What he has of it while he holds it ----

    /** What it gives his body. Whoever sneaks comes down as fast as ever. */
    static void wear(Player player, SoulData data) {
        SwordDesign.Might might = OwnArt.design(player, data).might();
        boolean winged = might == SwordDesign.Might.WINGS, armoured = might == SwordDesign.Might.ARMOUR;
        put(player, Attributes.ENTITY_INTERACTION_RANGE, might == SwordDesign.Might.GIANT ? REACHES : 0.0, AttributeModifier.Operation.ADD_VALUE);
        put(player, Attributes.KNOCKBACK_RESISTANCE, armoured ? 1.0 : 0.0, AttributeModifier.Operation.ADD_VALUE);
        put(player, Attributes.MOVEMENT_SPEED, winged ? RUNS : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        put(player, Attributes.JUMP_STRENGTH, winged ? JUMPS : 0.0, AttributeModifier.Operation.ADD_VALUE);
        put(player, Attributes.FALL_DAMAGE_MULTIPLIER, winged ? -1.0 : 0.0, AttributeModifier.Operation.ADD_VALUE);
        if (winged) {
            player.fallDistance = Math.min(player.fallDistance, FALLS); // A fall counts from where the wings are gone.
        }
        put(player, Attributes.GRAVITY, winged && !player.isShiftKeyDown() ? FLOATS : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void put(Player player, Holder<Attribute> attribute, double much, AttributeModifier.Operation how) {
        HollowBody.setModifier(player, attribute, ID, much, how);
    }

    /** How much of this harm an armour lets through: all of what no armour keeps off. */
    static float lets(Player wielder, SoulData data, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && has(wielder, data, SwordDesign.Might.ARMOUR) ? ARMOUR_LETS : 1.0F;
    }

    /** One tick of his with it: a storm strikes by itself, and a swarm goes on for whom it was sent after. */
    static void mind(ServerLevel level, Player wielder, SoulData data, OwnArt.Out out, SwordDesign design, long now) {
        if (out.swarm != null && now >= out.swarm.next) {
            fly(level, wielder, data, out, design, now);
        }
        if (now < out.stormsAt || !has(wielder, data, SwordDesign.Might.STORM)) {
            return;
        }
        Vec3 middle = wielder.getBoundingBox().getCenter();
        List<LivingEntity> foes = BankaiArts.within(level, wielder, middle, STORM).stream().filter(each -> fights(wielder, each))
                .sorted(Comparator.comparingDouble(wielder::distanceToSqr)).limit(STRUCK).toList();
        out.stormsAt = now + (foes.isEmpty() ? 10 : STORM_EVERY);
        for (LivingEntity each : foes) {
            Vec3 on = each.getBoundingBox().getCenter(), from = on.add(0.0, FALLS_FROM, 0.0);
            CeroBeam.trace(level, null, new CeroBeam.Shot(from, on, false, false, List.of(), 0), 0.12F, design.power(), 7);
            OwnArt.motes(level, design.element(), on, 10, 0.3);
            BankaiArts.strikeBeside(level, wielder, each, OwnArt.ONE, from, OwnArt.harm(wielder, data, STORM_SHARE));
        }
        if (!foes.isEmpty()) {
            OwnArt.sound(wielder, design.element(), 0.6F);
        }
    }

    /** Whether the two are in a fight: nobody else is struck by what comes by itself. */
    private static boolean fights(Player wielder, LivingEntity each) {
        return each instanceof Mob mob && mob.getTarget() == wielder || each == wielder.getLastHurtByMob()
                || each == wielder.getLastHurtMob() && wielder.tickCount - wielder.getLastHurtMobTimestamp() < LATELY;
    }

    /** A full blow of his by hand did harm to this body. One that sweeps on to others counts once, for the first: whom he aimed at. */
    static void struck(ServerLevel level, Player wielder, SoulData data, SwordDesign design, LivingEntity on, long now) {
        if (!BankaiForms.designed(wielder, data) || OwnArt.out(data).struckAt == now) {
            return;
        }
        OwnArt.out(data).struckAt = now;
        if (design.might() == SwordDesign.Might.SWARM) {
            OwnArt.out(data).swarm = new Swarm(on, BLADES, now + BLADE_EVERY);
        } else if (design.might() == SwordDesign.Might.GIANT) {
            Vec3 middle = on.getBoundingBox().getCenter();
            PowerLooks.one(level, PowerTint.of(design.power()).slash((float) (2.0 * SWEEP), 5), middle, wielder.getLookAngle().scale(0.1));
            for (LivingEntity each : BankaiArts.within(level, wielder, middle, SWEEP)) {
                BankaiArts.strikeBeside(level, wielder, each, OwnArt.ONE, wielder.getEyePosition(),
                        OwnArt.harm(wielder, data, paced(design, each == on ? GIANT_SHARE : SWEEP_SHARE)));
            }
        }
    }

    private static void fly(ServerLevel level, Player wielder, SoulData data, OwnArt.Out out, SwordDesign design, long now) {
        Swarm swarm = out.swarm;
        LivingEntity on = swarm.on;
        out.swarm = swarm.left > 1 ? new Swarm(on, swarm.left - 1, now + BLADE_EVERY) : null;
        if (!on.isAlive() || on.level() != level || on.distanceTo(wielder) > BLADE_FLIES || !CeroBeam.mayStrike(wielder, on)
                || !BankaiForms.designed(wielder, data)) {
            out.swarm = null;
            return;
        }
        Vec3 to = on.getBoundingBox().getCenter();
        Vec3 from = wielder.getEyePosition().add(Vec3.directionFromRotation(0.0F, wielder.getYRot() + 90.0F * (swarm.left - 2)).scale(1.3));
        CeroBeam.trace(level, null, new CeroBeam.Shot(from, to, false, false, List.of(), 0), 0.07F, design.power(), 4);
        OwnArt.motes(level, design.element(), to, 4, 0.2);
        SpiritSenses.play(on, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.5F, 1.9F, false);
        BankaiArts.strikeBeside(level, wielder, on, OwnArt.ONE, from, OwnArt.harm(wielder, data, paced(design, BLADE_SHARE)));
    }

    private static float paced(SwordDesign design, float share) {
        return share * PACE / design.feel().form(0).speed();
    }

    // ---- Its two arts ----

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        SwordDesign design = OwnArt.design(wielder, data);
        int winds = this == RING ? RING_WINDS : PILLAR_WINDS;
        data.cast = this == RING ? new Rings(design, now + RING_WINDS, new HashSet<>()) : new Pillar(design, now + PILLAR_WINDS);
        PowerLooks.gather(wielder, PowerTint.of(design.power()), this == RING ? 1.0F : 1.6F, winds);
        SpiritSenses.play(wielder, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.5F, this == RING ? 1.0F : 0.6F, false);
    }

    /** Rings that go out from him one after the other from this game time on, and whom they have met. */
    private record Rings(SwordDesign design, long from, Set<LivingEntity> met) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from;
            if (into < 0L || into % 2L != 0L) {
                return;
            }
            int ring = (int) into / 2 + 1;
            double wide = RING_STEP * ring;
            Vec3 middle = wielder.getBoundingBox().getCenter();
            if (ring == 1) {
                wielder.swing(InteractionHand.MAIN_HAND, true);
                OwnArt.sound(wielder, design.element(), 1.5F);
                SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 0.9F, false);
            }
            PowerLooks.one(level, PowerTint.of(design.power()).ring((float) wide, 10), middle.add(0.0, 0.25 * (ring - 2), 0.0), Vec3.ZERO);
            for (int i = 0; i < 10 * ring; i++) {
                OwnArt.motes(level, design.element(), middle.add(Vec3.directionFromRotation(0.0F, 36.0F * i / ring).scale(wide - 0.5)), 2, 0.3);
            }
            float harm = OwnArt.harm(wielder, data, BleachConfig.get(BleachConfig.BANKAI_DAIRIN_SHARE));
            List<LivingEntity> struck = BankaiArts.within(level, wielder, middle, wide).stream()
                    .filter(each -> met.add(each) && BankaiArts.strikeBeside(level, wielder, each, OwnArt.ONE, middle, harm)).toList();
            struck.forEach(each -> each.knockback(RING_THROWS, middle.x - each.getX(), middle.z - each.getZ()));
            if (ring >= RINGS) {
                Cloud.end(data, now, 0);
            }
            OwnArt.touch(level, wielder, data, design, struck, now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** All his power in one pillar, where he looks at this game time. */
    private record Pillar(SwordDesign design, long falls) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now < falls) {
                OwnArt.motes(level, design.element(), wielder.getBoundingBox().getCenter(), 4, 0.9);
                return;
            }
            Cloud.end(data, now, 0);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            PowerTint tint = PowerTint.of(design.power());
            Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F), look = wielder.getLookAngle();
            float harm = OwnArt.harm(wielder, data, BleachConfig.get(BleachConfig.BANKAI_TENCHU_SHARE));
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, OwnArt.from(level, from), from, look,
                    OwnArt.line(harm, PILLAR_REACH, PILLAR_WIDE, design.power()), ALL);
            CeroBeam.trace(level, wielder, shot, PILLAR_WIDE * 0.7F, design.power(), 16);
            Set<LivingEntity> struck = new HashSet<>(shot.struck());
            if (!shot.blocked() && !shot.negated()) {
                struck.addAll(CeroBeam.blastAt(level, wielder, OwnArt.from(level, from), shot.to().subtract(look.scale(0.2)), PILLAR_BURST, harm / 2.0F,
                        OwnArt.ONE, shot.struck()));
            }
            PowerLooks.blast(level, shot.to(), tint, PILLAR_BURST);
            for (double far = 1.0; far < shot.from().distanceTo(shot.to()); far += 1.5) {
                OwnArt.motes(level, design.element(), from.add(look.scale(far)), 5, 0.7);
            }
            OwnArt.sound(wielder, design.element(), 2.0F);
            SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.6F, false);
            OwnArt.touch(level, wielder, data, design, List.copyOf(struck), now, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
