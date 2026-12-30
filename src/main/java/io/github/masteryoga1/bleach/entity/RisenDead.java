package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.TheZombie;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.joml.Vector3f;

/**
 * One that died with the blood of a bearer of The Zombie on it, and fights for that bearer now. It looks as it did in life,
 * but for its colour, runs at the nearest foe of its master's and strikes it again and again, and with nobody to fight
 * comes along behind its master, until its time is over. What its blow does is its master's art's.
 */
public final class RisenDead extends Summoned implements IEntityWithComplexSpawn {
    /** Ticks it takes to come up. */
    public static final int RISES = 20;
    private static final EntityDataAccessor<Integer> DATA_STRUCK = SynchedEntityData.defineId(RisenDead.class, EntityDataSerializers.INT);
    /** Blocks it runs in a tick, how high it climbs, and degrees it turns in one. */
    private static final double PACE = 0.3;
    private static final float CLIMBS = 1.1F, TURNS = 25.0F;
    /** How far a foe may be, how much further one seems for each other that is after it, how near it strikes, and how often. */
    private static final double SEES = 18.0, CROWD = 4.0, REACH = 0.7;
    private static final int LOOKS = 10, STRIKES = 18;
    /** How near its master it waits, how near to that spot it stops, and how far off it is brought to him. */
    private static final double HEELS = 3.0, THERE = 0.8, LOST = 26.0;

    /** What its blow does. */
    public interface Blow {
        boolean on(ServerLevel level, LivingEntity foe);
    }

    // What it was: its kind, all a client is told of that one, and what it bore.
    private EntityType<?> was = EntityType.ZOMBIE;
    private List<SynchedEntityData.DataValue<?>> looks = List.of();
    private final Map<EquipmentSlot, ItemStack> bore = new EnumMap<>(EquipmentSlot.class);
    /** How much larger than its kind it was, and what room it took. */
    private float scale = 1.0F;
    @Nullable
    private EntityDimensions room;
    /** Server side: the tick it is done, its blow, and whom it is after. */
    private int lasts;
    private Blow blow = (level, foe) -> false;
    @Nullable
    private LivingEntity prey;
    /** Client side: one of its kind, never in the world, that is drawn for it; and whether there can be none. */
    @Nullable
    private LivingEntity picture;
    private boolean unseen;

    public RisenDead(EntityType<? extends RisenDead> type, Level level) {
        super(type, level);
    }

    /** Has this dead one come up where it fell, for so many ticks. */
    public static RisenDead raise(ServerLevel level, Player master, LivingEntity dead, int lasts, Blow blow) {
        RisenDead risen = new RisenDead(ModEntities.RISEN_DEAD.get(), level);
        risen.wielder = master;
        risen.lasts = lasts;
        risen.blow = blow;
        risen.was = dead.getType();
        List<SynchedEntityData.DataValue<?>> told = dead.getEntityData().getNonDefaultValues();
        risen.looks = told == null ? List.of() : told;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!dead.getItemBySlot(slot).isEmpty()) {
                risen.bore.put(slot, dead.getItemBySlot(slot).copy());
            }
        }
        risen.scale = dead.getScale();
        risen.room = dead.getDimensions(Pose.STANDING);
        risen.refreshDimensions();
        risen.moveTo(dead.getX(), dead.getY(), dead.getZ(), dead.getYRot(), 0.0F);
        level.addFreshEntity(risen);
        risen.bleed(level, 20);
        return risen;
    }

    /** Whose it is, or null. Server side. */
    @Nullable
    public Player master() {
        return wielder;
    }

    /** What it was in life. */
    public EntityType<?> was() {
        return was;
    }

    // ---- What a client is told ----

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        ByteBufCodecs.registry(Registries.ENTITY_TYPE).encode(buffer, was);
        for (SynchedEntityData.DataValue<?> each : looks) {
            each.write(buffer);
        }
        buffer.writeByte(255);
        buffer.writeVarInt(bore.size());
        bore.forEach((slot, item) -> {
            buffer.writeEnum(slot);
            ItemStack.STREAM_CODEC.encode(buffer, item);
        });
        EntityDimensions box = getDimensions(Pose.STANDING);
        buffer.writeFloat(box.width());
        buffer.writeFloat(box.height());
        buffer.writeFloat(scale);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        was = ByteBufCodecs.registry(Registries.ENTITY_TYPE).decode(buffer);
        List<SynchedEntityData.DataValue<?>> told = new ArrayList<>();
        for (int id = buffer.readUnsignedByte(); id != 255; id = buffer.readUnsignedByte()) {
            told.add(SynchedEntityData.DataValue.read(buffer, id));
        }
        looks = told;
        for (int left = buffer.readVarInt(); left > 0; left--) {
            bore.put(buffer.readEnum(EquipmentSlot.class), ItemStack.STREAM_CODEC.decode(buffer));
        }
        room = EntityDimensions.scalable(buffer.readFloat(), buffer.readFloat());
        scale = buffer.readFloat();
        refreshDimensions();
    }

    /** One like it was, for a client to draw, alive and on its feet; or null if none can be made. */
    @Nullable
    public LivingEntity picture() {
        if (picture == null && !unseen) {
            try {
                if (was.create(level()) instanceof LivingEntity body) {
                    body.getEntityData().assignValues(looks);
                    bore.forEach(body::setItemSlot);
                    if (body.getAttributes().hasAttribute(Attributes.SCALE)) {
                        body.getAttribute(Attributes.SCALE).setBaseValue(scale);
                    }
                    body.setHealth(body.getMaxHealth());
                    body.setPose(Pose.STANDING);
                    body.setCustomNameVisible(false);
                    body.setInvisible(false);
                    picture = body;
                }
            } catch (RuntimeException e) {
                BleachMod.LOGGER.warn("No picture of a risen {}", BuiltInRegistries.ENTITY_TYPE.getKey(was), e);
            }
            unseen = picture == null;
        }
        return picture;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_STRUCK, 0);
    }

    /** Its blow is seen as a swing of the arm. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STRUCK.equals(key) && level().isClientSide() && picture != null) {
            picture.swing(InteractionHand.MAIN_HAND);
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return room == null ? super.getDimensions(pose) : room;
    }

    /** It cannot be drawn after all. Client side. */
    public void unseen(RuntimeException why) {
        BleachMod.LOGGER.warn("A risen {} cannot be drawn", BuiltInRegistries.ENTITY_TYPE.getKey(was), why);
        picture = null;
        unseen = true;
    }

    // ---- What it does ----

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            float before = gone(1.0F);
            follow();
            live(gone(1.0F) - before);
            return;
        }
        if (!isFollowed() || tickCount >= lasts || !TheZombie.has(wielder)) {
            fall(level);
            return;
        }
        if (tickCount % 10 == 0) {
            bleed(level, 1);
        }
        if (tickCount < RISES) {
            return;
        }
        if (distanceTo(wielder) > LOST) {
            Vec3 there = ground(level, wielder, wielder.position());
            if (there != null) {
                setPos(there);
                prey = null;
            }
        }
        if (prey == null || tickCount % LOOKS == 0 || !BurntDead.isFoe(wielder, prey)) {
            prey = seek(level);
        }
        Vec3 way = (prey != null ? prey.position() : heel()).subtract(position()), over = new Vec3(way.x, 0.0, way.z);
        boolean there = prey != null ? getBoundingBox().inflate(REACH).intersects(prey.getBoundingBox()) : over.length() <= THERE;
        if (over.lengthSqr() > 1.0E-4) {
            turn(yawOf(way), TURNS);
        }
        crawl(there ? Vec3.ZERO : over.length() <= PACE ? over : over.normalize().scale(PACE));
        if (prey != null && there && tickCount % STRIKES == 0 && CeroBeam.inTheOpen(level, getBoundingBox().getCenter(), prey.getBoundingBox())) {
            entityData.set(DATA_STRUCK, entityData.get(DATA_STRUCK) + 1);
            if (blow.on(level, prey)) {
                SpiritSenses.play(this, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.PLAYERS, 0.5F, 0.8F, false);
            }
        }
    }

    /** Its own spot about its master, so that they do not all wait in one. */
    private Vec3 heel() {
        double turned = getId() * 2.4;
        return wielder.position().add(Math.cos(turned) * HEELS, 0.0, Math.sin(turned) * HEELS);
    }

    /** The nearest foe of its master's that it sees, or a further one if others are after that. */
    @Nullable
    private LivingEntity seek(ServerLevel level) {
        AABB about = new AABB(position(), position()).inflate(SEES);
        List<LivingEntity> after = level.getEntitiesOfClass(RisenDead.class, about, each -> each != this && each.prey != null)
                .stream().map(each -> each.prey).toList();
        Vec3 eyes = getEyePosition();
        return SpiritProjectiles.creaturesIn(level, about, each -> BurntDead.isFoe(wielder, each) && CeroBeam.inTheOpen(level, eyes, each.getBoundingBox()))
                .stream().min(Comparator.comparingDouble(each -> distanceTo(each) + CROWD * Collections.frequency(after, each))).orElse(null);
    }

    /** One tick of its picture's: it walks as far as this has gone. */
    private void live(float went) {
        LivingEntity body = picture;
        if (body == null) {
            return;
        }
        body.tickCount = tickCount;
        body.setPos(position());
        body.yBodyRotO = body.yHeadRotO = body.yRotO = yRotO;
        body.setYRot(getYRot());
        body.yBodyRot = body.yHeadRot = getYRot();
        body.walkAnimation.update(Math.min(1.0F, went * 4.0F), 0.4F);
        body.oAttackAnim = body.attackAnim;
        if (body.swinging && ++body.swingTime >= 6) {
            body.swingTime = 0;
            body.swinging = false;
        }
        body.attackAnim = body.swingTime / 6.0F;
    }

    private void bleed(ServerLevel level, int drops) {
        SpiritSenses.particles(level, new DustParticleOptions(new Vector3f(0.5F, 0.02F, 0.06F), 1.1F), getX(), getY(0.6), getZ(), drops,
                getBbWidth() * 0.3, getBbHeight() * 0.25, getBbWidth() * 0.3, 0.0);
    }

    /** It falls apart. Also when its master has too many. */
    public void fall(ServerLevel level) {
        SpiritSenses.particles(level, ParticleTypes.POOF, getX(), getY(0.5), getZ(), 10, getBbWidth() * 0.3, getBbHeight() * 0.25, getBbWidth() * 0.3, 0.01);
        SpiritSenses.play(this, SoundEvents.ZOMBIE_DEATH, SoundSource.PLAYERS, 0.5F, 0.6F, false);
        discard();
    }

    /** How far out of the ground it is, up to 1. */
    public float risen(float partialTick) {
        return Math.min(1.0F, (tickCount + partialTick) / RISES);
    }

    @Override
    public float maxUpStep() {
        return CLIMBS;
    }
}
