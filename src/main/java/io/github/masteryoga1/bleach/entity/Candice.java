package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.Hirenkyaku;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Candice Catnipp, Sternritter "T", The Thunderbolt: lightning, thrown, called down and ridden. A javelin that misses its
 * foe stays in the ground, and lightning runs between any two that stand near each other, so that the ground is less her
 * foe's with each. In her Vollständig, Barbarriel, she tears the six wings off her back and plants them about her foe, and
 * all that is between them is struck; that spends her, and she stands there. Who is wet is struck harder.
 */
public class Candice extends Sternritter {
    public static final Art JAVELIN = new Art("galvano_javelin", Pose.POINT, 16, 3, 11, 10, 26),
            BLAST = new Art("galvano_blast", Pose.LIFT, 26, 3, 16, 12, 34),
            RIDE = new Art("lightning_ride", Pose.GROUND, 18, 12, 28),
            BLADES = new Art("lightning_blades", Pose.SWING, 14, 2, 11, 8, 20),
            ELECTROCUTION = new Art("electrocution", Pose.SPREAD, 46, 3, 10, 44, 50);
    private static final List<Art> ARTS = List.of(RELEASE, JAVELIN, BLAST, RIDE, BLADES, ELECTROCUTION);
    /** Her lightning but for the javelin itself: no shield is any use against it. */
    public static final ResourceKey<DamageType> LIGHTNING = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_thunderbolt"));
    private static final CeroBeam.Kind BOLT = new CeroBeam.Kind(LIGHTNING, true, 1);
    private static final int YELLOW = 0xF6EE6A;
    /** What each deals of her blow: a javelin, its spark onto another, the ground between two, a bolt, the ride, a cut, the six wings. */
    private static final double SPEAR = 0.8, SPARK = 0.4, ARC = 0.35, STRUCK = 1.0, RIDDEN = 1.0, CUT = 0.8, WINGS = 0.9;
    /** How much harder it strikes who is wet. */
    private static final float WET = 1.25F;
    /** How far a spark leaps from whom a javelin met, and onto how many. */
    private static final double SPARK_REACH = 5.0;
    private static final int SPARKS = 3;
    /** The javelins in the ground: how many at most, for how long, how far apart lightning runs between two, and how wide it is. */
    public static final int MOST_RODS = 6, ROD_TICKS = 160;
    public static final double ROD_REACH = 9.0;
    private static final double ARC_WIDTH = 0.6;
    private static final int ARC_EACH = 10;
    /** A bolt from the sky: how wide, and for how long before it falls its place is fixed. */
    public static final float BOLT_REACH = 2.3F;
    private static final int BOLT_LOCK = 13;
    /** Her ride: how far past her foe it goes, how far at most, and how wide she strikes on the way. */
    private static final double RIDE_PAST = 5.0, RIDE_MOST = 18.0, RIDE_WIDTH = 1.0;
    private static final double CUT_REACH = 4.5;
    private static final float CUT_SWEEP = 130.0F;
    /** Her six wings: how far from the middle each stands, how high the lightning between them reaches, and when each is torn off. */
    public static final double WINGS_REACH = 7.0;
    private static final double WINGS_HIGH = 5.0;
    private static final int WINGS_MANY = 6, WING_EACH = 4;
    private static final int BLAST_WAIT = 150, RIDE_WAIT = 110, WINGS_WAIT = 340;

    /** A javelin in the ground, until this tick of the world. */
    private record Rod(Vec3 foot, long until) {
    }

    private final List<Rod> rods = new ArrayList<>();
    private final List<Vec3> wings = new ArrayList<>();
    private Vec3 marked = Vec3.ZERO;
    private long blastAt, rideAt, wingsAt;

    public Candice(EntityType<? extends Candice> type, Level level) {
        super(type, level);
    }

    /** In shorts and boots of her own. */
    @Override
    protected void setUp() {
        super.setUp();
        equip(EquipmentSlot.LEGS, ItemStack.EMPTY);
        equip(EquipmentSlot.FEET, ItemStack.EMPTY);
    }

    @Override
    protected double health() {
        return 370.0;
    }

    @Override
    protected double blow() {
        return 13.0;
    }

    @Override
    protected float reiryoku() {
        return 3900.0F;
    }

    @Override
    public String milestone() {
        return Milestones.CANDICE;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return 4.0;
    }

    @Override
    protected double far() {
        return 14.0;
    }

    @Override
    protected ParticleOptions aura() {
        return ParticleTypes.ELECTRIC_SPARK;
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (released() && now >= wingsAt && far < 20.0) {
            return ELECTROCUTION;
        }
        if (far < CUT_REACH - 0.5) {
            return BLADES;
        }
        if (now >= rideAt && far > 5.0 && far < RIDE_MOST - RIDE_PAST && random.nextFloat() < 0.5F) {
            return RIDE;
        }
        if (now >= blastAt && far < 26.0) {
            return BLAST;
        }
        return far < 26.0 ? JAVELIN : null;
    }

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (age % 2 == 0) {
            puff(level, ParticleTypes.ELECTRIC_SPARK, art == ELECTROCUTION ? chest() : hand(), 4, art == ELECTROCUTION ? 0.9 : 0.2, 0.05);
        }
        LivingEntity foe = getTarget();
        if (art == BLAST) {
            if (age == 1 || age < art.tell() - BOLT_LOCK) {
                marked = under(level, foe != null ? foe.position() : position().add(way.multiply(6.0, 0.0, 6.0)));
            }
            ring(level, marked, BOLT_REACH, 14, age);
        } else if (art == RIDE && age % 3 == 0) {
            // The way she will go, along the ground.
            Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize();
            line(level, ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 0.2, 0.0), position().add(along.scale(ride(foe))).add(0.0, 0.2, 0.0), 0.6);
        } else if (art == ELECTROCUTION) {
            if (age == 1) {
                marked = under(level, foe != null ? foe.position() : position());
                wings.clear();
            }
            if (wings.size() < WINGS_MANY && age >= (wings.size() + 1) * WING_EACH) {
                plantWing(level);
            }
            if (age % 2 == 0) {
                ring(level, marked, WINGS_REACH, 40, age);
            }
        }
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == JAVELIN) {
            javelin(level);
        } else if (art == BLAST) {
            bolt(level, marked);
            if (beat + 1 < art.times()) {
                // The next falls where its foe stands now.
                marked = under(level, foe != null ? foe.position() : marked);
            }
        } else if (art == RIDE) {
            ride(level, foe);
        } else if (art == BLADES) {
            cut(level);
        } else {
            electrocute(level);
        }
    }

    /** What her lightning does to this one: more if it is wet. */
    private float shock(LivingEntity one, double share) {
        return harm(share) * (one.isInWaterRainOrBubble() ? WET : 1.0F);
    }

    /** The ground under this place, or the place itself with none near. */
    private Vec3 under(ServerLevel level, Vec3 at) {
        Vec3 ground = ground(level, at.add(0.0, 0.5, 0.0), 6.0);
        return ground == null ? at : ground;
    }

    /** Sparks in a ring on the ground, turning. */
    private void ring(ServerLevel level, Vec3 at, double reach, int many, int turn) {
        for (int i = 0; i < many; i++) {
            double angle = Math.PI * 2.0 * i / many + turn * 0.07;
            puff(level, ParticleTypes.ELECTRIC_SPARK, at.add(Math.cos(angle) * reach, 0.15, Math.sin(angle) * reach), 1, 0.02, 0.0);
        }
    }

    /** Lightning to be seen from one place to another, in {@code parts} crooked pieces. */
    private void lightning(ServerLevel level, Vec3 from, Vec3 to, int parts, float width, int life) {
        Vec3 last = from;
        double crooked = Math.min(0.9, from.distanceTo(to) / parts * 0.35);
        for (int i = 1; i <= parts; i++) {
            Vec3 next = from.lerp(to, i / (double) parts);
            if (i < parts) {
                next = next.add((random.nextDouble() * 2.0 - 1.0) * crooked, (random.nextDouble() * 2.0 - 1.0) * crooked * 0.6,
                        (random.nextDouble() * 2.0 - 1.0) * crooked);
            }
            CeroBeam.trace(level, this, new CeroBeam.Shot(last, next, false, false, List.of(), 0), width, YELLOW, life);
            last = next;
        }
    }

    // ---- The javelin, and what it leaves ----

    /** Galvano Javelin: one thrown the way she aims. Whom it meets it sparks off onto others; missing, it stays in the ground. */
    @Nullable
    public Dart javelin(ServerLevel level) {
        playSound(ModSounds.THUNDERBOLT_THROW.get(), 1.5F, 1.0F + random.nextFloat() * 0.2F);
        Dart javelin = Dart.launch(level, Dart.Kind.GALVANO_JAVELIN, this, hand(), way, harm(SPEAR));
        if (javelin != null) {
            javelin.ended = (at, met, hurt) -> {
                if (met != null) {
                    sparks(level, met);
                } else {
                    plant(level, at);
                }
            };
        }
        return javelin;
    }

    /** From the one a javelin met its lightning leaps onto those about it. */
    private void sparks(ServerLevel level, LivingEntity from) {
        Vec3 heart = from.getBoundingBox().getCenter();
        puff(level, ParticleTypes.ELECTRIC_SPARK, heart, 16, 0.4, 0.2);
        level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(SPARK_REACH),
                        one -> one != from && SpiritProjectiles.mayStrike(this, one) && one.distanceTo(from) <= SPARK_REACH && one.hasLineOfSight(from))
                .stream().sorted(Comparator.comparingDouble(from::distanceToSqr)).limit(SPARKS).forEach(one -> {
                    lightning(level, heart, one.getBoundingBox().getCenter(), 3, 0.07F, 6);
                    one.hurt(source(LIGHTNING), shock(one, SPARK));
                });
    }

    /** A javelin comes to stand in the ground here, if there is any near below; the oldest goes out for one too many. */
    public void plant(ServerLevel level, Vec3 at) {
        Vec3 foot = ground(level, at.add(0.0, 0.3, 0.0), 4.0);
        if (foot != null) {
            if (rods.size() >= MOST_RODS) {
                rods.removeFirst();
            }
            rods.add(new Rod(foot, level.getGameTime() + ROD_TICKS));
            puff(level, ParticleTypes.ELECTRIC_SPARK, foot.add(0.0, 0.8, 0.0), 12, 0.3, 0.1);
        }
    }

    /** How many of her javelins stand in the ground. */
    public int rods() {
        return rods.size();
    }

    /** Lightning runs between every two of them that stand near each other with nothing between. Returns whom it struck. */
    public Set<LivingEntity> arcs(ServerLevel level) {
        Set<LivingEntity> struck = new HashSet<>();
        for (int i = 0; i < rods.size(); i++) {
            for (int j = i + 1; j < rods.size(); j++) {
                Vec3 from = rods.get(i).foot.add(0.0, 0.9, 0.0), to = rods.get(j).foot.add(0.0, 0.9, 0.0);
                if (from.distanceTo(to) <= ROD_REACH && open(level, from, to)) {
                    lightning(level, from, to, 4, 0.05F, 5);
                    struck.addAll(between(level, from, to, ARC_WIDTH));
                }
            }
        }
        if (!struck.isEmpty()) {
            playSound(ModSounds.THUNDERBOLT_ARC.get(), 1.0F, 1.2F);
        }
        struck.forEach(one -> one.hurt(source(LIGHTNING), shock(one, ARC)));
        return struck;
    }

    private boolean open(ServerLevel level, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block()
                .getType() == HitResult.Type.MISS;
    }

    /** Whom she may strike whose body this line comes this near to. */
    private List<LivingEntity> between(ServerLevel level, Vec3 from, Vec3 to, double width) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width), one -> {
            AABB body = one.getBoundingBox().inflate(width);
            return SpiritProjectiles.mayStrike(this, one) && (body.contains(from) || body.clip(from, to).isPresent());
        });
    }

    // ---- Her other arts ----

    /** Galvano Blast: a bolt out of the sky on this place of the ground. Returns whom it struck. */
    public List<LivingEntity> bolt(ServerLevel level, Vec3 at) {
        Flash seen = new Flash(level);
        seen.moveTo(at);
        level.addFreshEntity(seen);
        puff(level, ParticleTypes.ELECTRIC_SPARK, at.add(0.0, 0.4, 0.0), 40, 0.9, 0.3);
        blastAt = level.getGameTime() + BLAST_WAIT;
        List<LivingEntity> struck = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(BOLT_REACH, 0.6, BOLT_REACH).expandTowards(0.0, 4.0, 0.0),
                one -> SpiritProjectiles.mayStrike(this, one)
                        && one.position().subtract(at).horizontalDistance() <= BOLT_REACH + one.getBbWidth() * 0.5);
        struck.forEach(one -> one.hurt(source(LIGHTNING), shock(one, STRUCK)));
        return struck;
    }

    /** How far her ride would take her towards this foe. */
    private double ride(@Nullable LivingEntity foe) {
        return foe == null ? RIDE_PAST : Math.min(RIDE_MOST, foe.position().subtract(position()).horizontalDistance() + RIDE_PAST);
    }

    /** She goes as lightning goes, past her foe and through whoever is on the way. Returns whom she struck. */
    public List<LivingEntity> ride(ServerLevel level, @Nullable LivingEntity foe) {
        rideAt = level.getGameTime() + RIDE_WAIT;
        Vec3 from = position().add(0.0, 0.9, 0.0);
        if (!onGround() || !Hirenkyaku.step(this, way, ride(foe), 2.0)) {
            return List.of();
        }
        Vec3 to = position().add(0.0, 0.9, 0.0);
        playSound(ModSounds.THUNDERBOLT_RIDE.get(), 2.0F, 1.0F);
        lightning(level, from, to, 6, 0.16F, 9);
        List<LivingEntity> met = between(level, from, to, RIDE_WIDTH);
        for (LivingEntity one : met) {
            if (one.hurt(source(LIGHTNING), shock(one, RIDDEN))) {
                one.push(0.0, 0.35, 0.0);
                one.hurtMarked = true;
            }
        }
        return met;
    }

    /** A cut with a bolt in each hand at all before her. A shield turns it. Returns whom it met. */
    public List<LivingEntity> cut(ServerLevel level) {
        playSound(ModSounds.THUNDERBOLT_ARC.get(), 1.5F, 0.8F);
        for (int i = -1; i <= 1; i++) {
            lightning(level, hand(), hand().add(way.yRot((float) Math.toRadians(CUT_SWEEP * 0.4 * i)).scale(CUT_REACH - 0.8)), 3, 0.09F, 5);
        }
        List<LivingEntity> met = CeroBeam.inCone(level, this, chest(), way, CUT_REACH, CUT_SWEEP);
        for (LivingEntity one : met) {
            if (one.hurt(level.damageSources().mobAttack(this), shock(one, CUT))) {
                one.knockback(0.6, -way.x, -way.z);
                one.hurtMarked = true;
            }
        }
        return met;
    }

    /** Tears the next of her six wings off and plants it in the ground about the marked place. */
    private void plantWing(ServerLevel level) {
        double angle = Math.PI * 2.0 * wings.size() / WINGS_MANY;
        Vec3 foot = under(level, marked.add(Math.cos(angle) * WINGS_REACH, 1.5, Math.sin(angle) * WINGS_REACH));
        wings.add(foot);
        lightning(level, chest(), foot, 4, 0.1F, 6);
        lightning(level, foot.add(0.0, 3.5, 0.0), foot, 3, 0.14F, ELECTROCUTION.tell());
        level.playSound(null, foot.x, foot.y, foot.z, ModSounds.THUNDERBOLT_THROW.get(), getSoundSource(), 1.5F, 0.8F);
    }

    /** Electrocution: all that is between the six wings is lightning. Returns whom it struck. */
    public List<LivingEntity> electrocute(ServerLevel level) {
        wingsAt = level.getGameTime() + WINGS_WAIT;
        for (int i = 0; i < wings.size(); i++) {
            Vec3 foot = wings.get(i).add(0.0, 0.4 + random.nextDouble() * 2.0, 0.0);
            lightning(level, foot, wings.get((i + 1) % wings.size()).add(0.0, 0.4 + random.nextDouble() * 2.0, 0.0), 3, 0.1F, 8);
            lightning(level, foot, marked.add(0.0, 0.5 + random.nextDouble() * 1.5, 0.0), 3, 0.1F, 8);
        }
        level.playSound(null, marked.x, marked.y, marked.z, ModSounds.THUNDERBOLT_STRIKES.get(), getSoundSource(), 3.0F, 1.0F);
        puff(level, ParticleTypes.ELECTRIC_SPARK, marked.add(0.0, 1.0, 0.0), 120, WINGS_REACH * 0.45, 0.1);
        List<LivingEntity> struck = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(marked, marked).inflate(WINGS_REACH, 2.0, WINGS_REACH).expandTowards(0.0, WINGS_HIGH - 2.0, 0.0),
                one -> SpiritProjectiles.mayStrike(this, one) && one.position().subtract(marked).horizontalDistance() <= WINGS_REACH);
        struck.forEach(one -> one.hurt(source(LIGHTNING), shock(one, WINGS)));
        return struck;
    }

    /** Marks this place as the middle of her six wings, all of them planted at once. */
    public void enclose(ServerLevel level, Vec3 about) {
        marked = under(level, about);
        wings.clear();
        while (wings.size() < WINGS_MANY) {
            plantWing(level);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Art art = art();
        if ((art == BLAST || art == ELECTROCUTION) && level() instanceof ServerLevel server) {
            // Where the next of its strikes will be, after the first.
            int struck = (int) artAge() - art.tell();
            if (struck >= 0 && struck < (art.times() - 1) * art.every() && (art == BLAST || struck % 2 == 0)) {
                ring(server, marked, art == BLAST ? BOLT_REACH : WINGS_REACH, art == BLAST ? 14 : 40, struck);
            }
        }
        if (!rods.isEmpty() && level() instanceof ServerLevel server) {
            long now = server.getGameTime();
            rods.removeIf(each -> now >= each.until);
            if (now % 3 == 0) {
                for (Rod each : rods) {
                    line(server, ParticleTypes.ELECTRIC_SPARK, each.foot, each.foot.add(0.0, 1.5, 0.0), 0.5);
                }
            }
            if (now % ARC_EACH == 0) {
                arcs(server);
            }
        }
    }

    /** What is seen and heard of a bolt of hers, and nothing else: the harm is hers, and it scrapes no copper and wakes no rod. */
    private static final class Flash extends LightningBolt {
        private Flash(Level level) {
            super(EntityType.LIGHTNING_BOLT, level);
            setVisualOnly(true);
        }

        @Override
        public void tick() {
            if (tickCount > 12) {
                discard();
            }
        }
    }
}
