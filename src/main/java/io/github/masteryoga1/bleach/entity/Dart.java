package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A dart of one {@link Kind}, such as Grimmjow's forearm blades in Garra de la Pantera. It flies straight at {@link #SPEED}
 * blocks a tick, no gravity bending it, for {@link #LIFE_TICKS} ticks, and strikes the first creature in its path that
 * its owner's Cero would strike ({@link CeroBeam#mayStrike}), once, passing every other, and ends there. It stops at
 * the first solid block, breaking none, comes undone at one that undoes reiryoku ({@link SpiritClip}), and a Dankū
 * weighs it as a Bala. The dart is the blow's direct cause, so a shield takes it as it takes an arrow; its damage type
 * passes the hurt cooldown where a volley is loosed, so each lands. The server decides all it does; a client slides it along.
 * It goes when its owner does, and is never saved; a client is sent its kind, which it is drawn and named by.
 * Hyōrinmaru's dragon is one too, with a pace, a time, a width and a weight of his own ({@link Flight}).
 */
public class Dart extends Projectile {
    /** Its kind's place in {@link Kind#ALL}: Garra de la Pantera's, the first, is the default, so never sent. */
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(Dart.class,
            EntityDataSerializers.BYTE);
    /** Blocks a tick: a Getsuga Tenshō's pace. */
    public static final float SPEED = 1.6F;
    /** How long it flies: 24 blocks at its pace. */
    public static final int LIFE_TICKS = 15;
    /** How far either side of its line it meets a creature's box: half a blade's width and a little. */
    public static final double HALF_WIDTH = 0.15;
    /** Drawn out to the distance it is tracked at: four chunks. */
    private static final double RENDER_DISTANCE = 64.0;

    /** The damage it deals, as it was loosed. A client is never sent it. */
    private float damage;
    /**
     * What its art has done where it ends, once, on the server, by default nothing: at the creature it meets, its shield up
     * or not; a hair short of a block, or of a Dankū that holds it; or in the air, its time up. Not if it comes undone, or if
     * its owner or the ground before it is gone.
     */
    End ended = (at, met, hurt) -> { };

    /** Told where a dart ended, whom it met there, if anyone, and whether it did them harm: behind a shield it does not. */
    interface End {
        void at(Vec3 at, @Nullable LivingEntity met, boolean hurt);
    }

    /** How a kind flies: blocks a tick, ticks, how far off its line it meets a box, and as what a Dankū weighs it. */
    public record Flight(float speed, int life, double halfWidth, DankuWall.Art art) {
    }

    /**
     * What a dart is: its blow's damage type, whose death lines and the dart's name the lang gives, and its face, the
     * patch {@code across} by {@code along} from {@code u}, {@code v} of a square sheet {@code sheet} texels a side, its
     * top end leading, a sixteenth of a block a texel. A later art's dart is a kind added to {@link #ALL}.
     */
    public record Kind(ResourceKey<DamageType> damage, ResourceLocation texture, int sheet, int u, int v, int across,
                       int along, Flight flight) {
        /** Grimmjow's forearm blade: the face of his look's blade box ({@code GrimmjowModel}'s patch at 52, 12). */
        public static final Kind GARRA = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE,
                BleachMod.id("garra_de_la_pantera")), BleachMod.id("textures/entity/grimmjow_look.png"), 64, 53, 13, 2, 7);
        /** Harribel's bolt, one at a time, so it keeps to the hurt cooldown: a patch of light on her look's sheet. */
        public static final Kind OLA_AZUL = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("ola_azul")),
                BleachMod.id("textures/entity/harribel_look.png"), 128, 50, 0, 8, 20);
        /** A drop of her La Gota, ten ticks after the last, so it passes the hurt cooldown: as wide as it is long. */
        public static final Kind LA_GOTA = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("la_gota")),
                BleachMod.id("textures/entity/harribel_look.png"), 128, 0, 53, 12, 12);
        /**
         * Hyōrinmaru's dragon ({@link IceDragon}), as wide as his head. His damage type is no projectile's, as no zanpakutō's
         * art's is, and he is drawn in boxes of his whole sheet, not by a face.
         */
        public static final Kind ICE_DRAGON = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hyorinmaru")),
                BleachMod.id("textures/entity/ice_dragon_segment.png"), 16, 0, 0, 16, 16,
                new Flight(0.9F, 27, 0.45, DankuWall.Art.GETSUGA));
        /** Bambietta's reishi in a sphere: what it meets goes off, which does the harm. */
        public static final Kind THE_EXPLODE = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_explode")),
                BleachMod.id("textures/entity/sternritter_darts.png"), 16, 0, 0, 8, 8,
                new Flight(1.1F, 24, 0.25, DankuWall.Art.BALA));
        /** Äs Nödt's thorn of light: it is the fear it leaves that counts ({@code FearEffect}). */
        public static final Kind THE_FEAR = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_fear")),
                BleachMod.id("textures/entity/sternritter_darts.png"), 16, 8, 0, 2, 14);
        /** Candice's javelin of lightning, quicker than any arrow: missing, it stays in the ground. */
        public static final Kind GALVANO_JAVELIN = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("galvano_javelin")),
                BleachMod.id("textures/entity/sternritter_darts.png"), 16, 10, 0, 3, 16,
                new Flight(2.2F, 13, 0.2, DankuWall.Art.BALA));
        /** Askin's Gift Ball: slow, and wide, and full of poison, which does the harm where it bursts. */
        public static final Kind GIFT_BALL = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_deathdealing")),
                BleachMod.id("textures/entity/sternritter_darts.png"), 16, 0, 8, 8, 8,
                new Flight(0.55F, 55, 0.3, DankuWall.Art.BALA));
        /** What one of Gremmy's imagined guns fires. A shield turns it. */
        public static final Kind IMAGINED_BULLET = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("imagined_bullet")),
                BleachMod.id("textures/entity/sternritter_darts.png"), 16, 13, 0, 2, 4,
                new Flight(1.7F, 24, 0.12, DankuWall.Art.BALA));
        /** Pernida's arrow, a bundle of nerves. A shield turns it. */
        public static final Kind NERVE_ARROW = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("nerve_arrow")),
                BleachMod.id("textures/entity/sternritter_darts.png"), 16, 13, 4, 3, 12,
                new Flight(1.5F, 20, 0.15, DankuWall.Art.BALA));
        /** An arrowhead of still silver, thrown at Yhwach ({@link Yhwach#pierce}). A shield turns it. */
        public static final Kind STILL_SILVER = new Kind(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("still_silver")),
                BleachMod.id("textures/entity/still_silver.png"), 16, 0, 0, 5, 9,
                new Flight(1.8F, 22, 0.2, DankuWall.Art.BALA));
        /** Every kind, by the place a dart sends, Garra de la Pantera's first. */
        public static final List<Kind> ALL = List.of(GARRA, OLA_AZUL, LA_GOTA, ICE_DRAGON, THE_EXPLODE, THE_FEAR, GALVANO_JAVELIN, GIFT_BALL, IMAGINED_BULLET, NERVE_ARROW, STILL_SILVER);

        public Kind(ResourceKey<DamageType> damage, ResourceLocation texture, int sheet, int u, int v, int across,
                    int along) {
            this(damage, texture, sheet, u, v, across, along,
                    new Flight(SPEED, LIFE_TICKS, HALF_WIDTH, DankuWall.Art.BALA));
        }

        public Kind {
            if (across < 1 || along < 1 || u < 0 || v < 0 || u + across > sheet || v + along > sheet) {
                throw new IllegalArgumentException("a dart's face lies off its sheet " + texture);
            }
        }

        /** The kind at this place in {@link #ALL}; Garra de la Pantera's for a place no kind holds. */
        public static Kind of(int index) {
            return index >= 0 && index < ALL.size() ? ALL.get(index) : GARRA;
        }

        /** The lang key of the name its dart goes by: {@code entity.bleach.dart.<its damage type's path>}. */
        public String name() {
            return ModEntities.DART.getId().toLanguageKey("entity", damage.location().getPath());
        }

        /** Its face's left and right edges, and its top and bottom, on its sheet. */
        public float u0() {
            return u / (float) sheet;
        }

        public float u1() {
            return (u + across) / (float) sheet;
        }

        public float v0() {
            return v / (float) sheet;
        }

        public float v1() {
            return (v + along) / (float) sheet;
        }

        /** Half its drawn length and half its drawn width in blocks, a sixteenth of a block a texel. */
        public float halfLength() {
            return along / 32.0F;
        }

        public float halfWidth() {
            return across / 32.0F;
        }
    }

    public Dart(EntityType<? extends Dart> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /**
     * A dart of this kind from {@code from} along {@code direction}, owned by {@code owner}, dealing {@code damage},
     * turned as vanilla turns a projectile by its motion, not yet in the level. A kind that is not itself in
     * {@link Kind#ALL} is refused, even one equal to a kind there, as a dart sends its place.
     */
    public static Dart aimed(Level level, Kind kind, LivingEntity owner, Vec3 from, Vec3 direction, float damage) {
        int index = Kind.ALL.indexOf(kind);
        if (index < 0 || Kind.ALL.get(index) != kind) {
            throw new IllegalArgumentException("a dart's kind is not in Dart.Kind.ALL: " + kind);
        }
        Dart dart = new Dart(ModEntities.DART.get(), level);
        dart.entityData.set(DATA_KIND, (byte) index);
        dart.setOwner(owner);
        Vec3 motion = direction.normalize().scale(kind.flight().speed());
        dart.moveTo(from.x, from.y, from.z, (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG),
                (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG));
        dart.setDeltaMovement(motion);
        dart.damage = damage;
        return dart;
    }

    /** Looses a dart as {@link #aimed} and adds it to the level. Returns it, or null if the level refuses it. */
    @Nullable
    public static Dart launch(Level level, Kind kind, LivingEntity owner, Vec3 from, Vec3 direction, float damage) {
        Dart dart = aimed(level, kind, owner, from, direction, damage);
        return level.addFreshEntity(dart) ? dart : null;
    }

    /** The damage it deals, as it was loosed. Server side; for the tests. */
    public float damage() {
        return damage;
    }

    /** Its kind, on either side; Garra de la Pantera's for a place no kind holds. */
    public Kind kind() {
        return Kind.of(entityData.get(DATA_KIND));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, (byte) 0);
    }

    /** It goes by its kind's name: Grimmjow's by his art's, Garra de la Pantera. */
    @Override
    protected Component getTypeName() {
        return Component.translatable(kind().name());
    }

    /**
     * Server side, each tick: it goes once its owner is gone or in another level, its time is up or its path runs into
     * unloaded ground. Otherwise its path this tick runs to the first block in it, and to a Dankū that holds it short
     * of that; the nearest creature it may strike on that path is struck and the dart ends; else the wall or the block
     * ends it, a block that undoes reiryoku in a fizzle; else it moves on.
     */
    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        Vec3 from = position(), to = from.add(getDeltaMovement()), way = getDeltaMovement().normalize();
        if (level().isClientSide()) {
            setPos(to);
            return;
        }
        Flight flight = kind().flight();
        if (!(getOwner() instanceof LivingEntity shooter) || shooter.level() != level() || tickCount > flight.life()
                || !level().isLoaded(BlockPos.containing(to))) {
            if (tickCount > flight.life()) {
                ended.at(from, null, false);
            }
            discard();
            return;
        }
        SpiritClip.Hit wall = SpiritClip.clip(level(), new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        boolean blocked = wall.block().getType() != HitResult.Type.MISS;
        Vec3 end = blocked ? wall.block().getLocation() : to;
        DankuWall.Along wards = DankuWall.along(level(), from, end);
        double reach = Math.min(wards.holdsAt(shooter, flight.art()), from.distanceTo(end));
        LivingEntity first = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity target : SpiritProjectiles.creaturesIn(level(), new AABB(from, end).inflate(flight.halfWidth()),
                target -> CeroBeam.mayStrike(shooter, target))) {
            double along = along(target, from, end);
            if (along < reach && along < nearest) {
                first = target;
                nearest = along;
            }
        }
        if (first != null) {
            // The walls it outweighed on the way to this creature shatter; none beyond it does.
            wards.upTo(nearest, shooter, flight.art());
            boolean hurt = first.hurt(new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(kind().damage()), this, shooter), damage);
            ended.at(from.add(way.scale(nearest)), first, hurt);
            discard();
        } else if (wards.upTo(reach, shooter, flight.art()) != null || blocked) {
            if (blocked && wall.negated() && reach >= from.distanceTo(end)) {
                SpiritClip.fizzle((ServerLevel) level(), end, shooter.getSoundSource());
            } else {
                ended.at(from.add(way.scale(Math.max(0.0, reach - 0.1))), null, false);
            }
            discard();
        } else {
            setPos(to);
        }
    }

    /**
     * How far along the line from {@code from} to {@code to} it first meets this creature's box or one of its parts',
     * each widened by its flight's half-width: 0 when it starts inside one, {@link Double#MAX_VALUE} when it meets none,
     * or none in the open from there: a wide one touches bodies behind a thin wall, or close behind a Dankū that holds it.
     */
    private double along(LivingEntity target, Vec3 from, Vec3 to) {
        Flight flight = kind().flight();
        double nearest = Double.MAX_VALUE;
        PartEntity<?>[] parts = target.isMultipartEntity() ? target.getParts() : null;
        for (int i = -1; i < (parts == null ? 0 : parts.length); i++) {
            AABB body = i < 0 ? target.getBoundingBox() : parts[i].getBoundingBox(), box = body.inflate(flight.halfWidth());
            Vec3 met = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (met != null && met.distanceTo(from) < nearest && CeroBeam.inTheOpen(level(), met, body)
                    && !DankuWall.shelters(level(), met, body.getCenter(), getOwner(), flight.art())) {
                nearest = met.distanceTo(from);
            }
        }
        return nearest;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    /** As long as the dragon behind his head, so that he is still drawn once that has left the view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().expandTowards(getDeltaMovement().normalize().scale(-6.0));
    }

    /** Neither a splash nor a sculk sensor tells the unaware of it. */
    @Override
    protected void doWaterSplashEffect() {
    }

    @Override
    public void gameEvent(Holder<GameEvent> event, @Nullable Entity by) {
    }

    /** Neither water nor a blast turns it. */
    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }
}
