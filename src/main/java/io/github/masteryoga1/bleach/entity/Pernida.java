package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Pernida Parnkgjas, Sternritter "C", The Compulsory, of the emperor's guard: a hooded thing that says little, and under its
 * cloak the left hand of the Soul King, which it is from three quarters of its health on. Its nerves run along the ground, raise
 * hands out of the stone, and knot themselves into whoever they reach, whom they jerk about and crush ({@link NerveKnot}). A
 * finger struck off it is soon a hand itself ({@link PernidaFinger}). It takes in whatever its nerves meet and grows by it;
 * healing is the one thing it grows by too fast to bear.
 */
public class Pernida extends Schutzstaffel {
    public static final Art NERVES = new Art("nerves", Pose.GROUND, 24, 3, 14, 10, 24),
            SEIZE = new Art("compulsory", Pose.POINT, 26, 14, 26),
            STONE = new Art("stone_hands", Pose.LIFT, 28, 3, 16, 10, 30),
            ARROWS = new Art("nerve_arrows", Pose.POINT, 18, 4, 5, 10, 20),
            SLAM = new Art("slam", Pose.SWING, 18, 14, 22),
            /** What it took in heals it to pieces: it writhes, and does nothing. */
            CONVULSES = new Art("convulses", Pose.SPREAD, 50, 1, 10);
    private static final List<Art> ARTS = List.of(RELEASE, NERVES, SEIZE, STONE, ARROWS, SLAM, CONVULSES);
    /** All its nerves do, straight or through the ground. No shield is any use against it. */
    public static final ResourceKey<DamageType> COMPULSORY = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_compulsory"));
    private static final int NERVE = 0xC8FFE6;
    /** What each deals of its blow: a nerve in the ground, one that knots itself, a stone hand, an arrow, the slam. */
    private static final double GROUND = 0.6, KNOTS = 0.25, STONY = 0.9, ARROW = 0.35, SLAMMED = 1.2;
    /** Its nerves in the ground: how far they run, how far aside they strike, how high one must be over them, and how many and how far apart. */
    public static final double NERVE_LENGTH = 15.0;
    private static final double NERVE_WIDTH = 0.35, NERVE_HIGH = 0.4;
    private static final int LINES = 5, LINES_RELEASED = 9;
    private static final float LINES_APART = 24.0F;
    private static final double SEIZE_REACH = 18.0, SEIZE_WIDTH = 0.45;
    public static final double STONE_REACH = 1.8, SLAM_REACH = 5.0;
    private static final float SLAM_SWEEP = 150.0F, ARROWS_APART = 13.0F;
    private static final int LOCK = 8, SEIZE_WAIT = 220, STONE_WAIT = 150;
    /** From this share of its health on it is the hand, and so much larger. */
    private static final float BARED_AT = 0.75F;
    public static final double SIZE = 1.7;
    /** The shares of its health at which a finger is struck off it, and what one that grows back gives it. */
    private static final float[] FALLS_AT = {0.6F, 0.45F, 0.3F, 0.15F};
    private static final float GROWN_BACK = 0.06F;
    public static final int FINGERS = 5;
    /** What a potion that heals does to it, of its health, and the ticks before it does so again. */
    private static final float OVERGROWN = 0.12F;
    private static final int OVERGROWN_WAIT = 240;
    private static final EntityDataAccessor<Byte> DATA_FINGERS = SynchedEntityData.defineId(Pernida.class, EntityDataSerializers.BYTE);

    /** How many fingers have been struck off it since it was whole. */
    private int struckOff;
    private long seizeAt, stoneAt, overgrownAt;
    private Vec3 marked = Vec3.ZERO;
    @Nullable
    private NerveKnot knot;

    public Pernida(EntityType<? extends Pernida> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FINGERS, (byte) FINGERS);
    }

    @Override
    protected double health() {
        return 460.0;
    }

    @Override
    protected double blow() {
        return 14.0;
    }

    @Override
    protected float reiryoku() {
        return 5200.0F;
    }

    @Override
    public String milestone() {
        return Milestones.PERNIDA;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return released() ? 2.5 : 5.0;
    }

    @Override
    protected double far() {
        return 12.0;
    }

    @Override
    protected ParticleOptions aura() {
        return ParticleTypes.GLOW;
    }

    @Override
    protected float releaseAt() {
        return BARED_AT;
    }

    @Override
    protected int lock(Art art) {
        return art == ARROWS || art == SLAM ? super.lock(art) : LOCK;
    }

    @Override
    protected void setUp() {
        super.setUp();
        if (released()) {
            bare(true);
        }
    }

    private void bare(boolean bare) {
        equip(EquipmentSlot.CHEST, bare ? ItemStack.EMPTY : new ItemStack(ModItems.WANDENREICH_COAT.get()));
        equip(EquipmentSlot.LEGS, bare ? ItemStack.EMPTY : new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
        equip(EquipmentSlot.FEET, bare ? ItemStack.EMPTY : new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
    }

    /** Its cloak falls, and it is the hand; or it is cloaked again, and whole. */
    @Override
    public void setReleased(boolean released) {
        super.setReleased(released);
        setBase(Attributes.SCALE, released ? SIZE : 1.0);
        bare(released);
        if (!released) {
            struckOff = 0;
            entityData.set(DATA_FINGERS, (byte) FINGERS);
        }
    }

    /** How many fingers it has. Both sides. */
    public int fingers() {
        return entityData.get(DATA_FINGERS);
    }

    /** The hand has no veins to be seen on a body it has not. */
    @Override
    public boolean veneShown() {
        return !released() && super.veneShown();
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (now >= seizeAt && far < SEIZE_REACH - 3.0 && (knot == null || !knot.isAlive())) {
            return SEIZE;
        }
        if (released() && far < SLAM_REACH - 0.5) {
            return SLAM;
        }
        if (now >= stoneAt && far < 24.0) {
            return STONE;
        }
        return far > NERVE_LENGTH - 3.0 || random.nextFloat() < 0.4F ? ARROWS : NERVES;
    }

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == NERVES) {
            run(level, beat);
        } else if (art == SEIZE) {
            seize(level);
        } else if (art == STONE) {
            raise(level, marked);
        } else if (art == ARROWS) {
            loose(level);
        } else if (art == SLAM) {
            slam(level);
        }
    }

    /** What is seen of one of its nerves. */
    void nerve(ServerLevel level, Vec3 from, Vec3 to, float radius, int life) {
        CeroBeam.trace(level, this, new CeroBeam.Shot(from, to, false, false, List.of(), 0), radius, NERVE, life);
    }

    /** It bends this one from within, for so much of its blow. */
    void bends(LivingEntity whom, double share) {
        whom.hurt(source(COMPULSORY), harm(share));
    }

    // ---- Along the ground ----

    /** The ways its nerves run for this strike: a fan before it, or in its true shape almost all about it, each turned from the last. */
    private List<Vec3> fan(int beat) {
        int lines = released() ? LINES_RELEASED : LINES;
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize();
        List<Vec3> ways = new ArrayList<>();
        for (int i = 0; i < lines; i++) {
            ways.add(along.yRot((float) Math.toRadians((i - (lines - 1) / 2.0F + (beat % 2 == 0 ? 0.0F : 0.5F)) * LINES_APART)));
        }
        return ways;
    }

    private Vec3 foot(ServerLevel level) {
        Vec3 ground = ground(level, position().add(0.0, 0.5, 0.0), 4.0);
        return (ground == null ? position() : ground).add(0.0, 0.08, 0.0);
    }

    /** Where a nerve that runs this way along the ground ends: at the first wall, or at its length. */
    private Vec3 end(ServerLevel level, Vec3 foot, Vec3 along) {
        Vec3 from = foot.add(0.0, 0.5, 0.0);
        return SpiritClip.clip(level, new ClipContext(from, from.add(along.scale(NERVE_LENGTH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block().getLocation().subtract(0.0, 0.5, 0.0);
    }

    /** Its nerves run out along the ground: whoever stands on one is struck, who is in the air is not. Returns whom it struck. */
    public List<LivingEntity> run(ServerLevel level, int beat) {
        playSound(ModSounds.COMPULSORY_RUNS.get(), 2.0F, 1.0F);
        Vec3 foot = foot(level);
        List<LivingEntity> struck = new ArrayList<>();
        for (Vec3 along : fan(beat)) {
            Vec3 to = end(level, foot, along);
            nerve(level, foot, to, 0.13F, 7);
            for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(foot, to).inflate(1.0),
                    one -> !struck.contains(one) && SpiritProjectiles.mayStrike(this, one) && one.getY() - foot.y < NERVE_HIGH
                            && aside(one.position(), foot, to) <= NERVE_WIDTH + one.getBbWidth() * 0.5
                            && !DankuWall.shelters(level, foot.add(0.0, 0.5, 0.0), one.getBoundingBox().getCenter(), this, DankuWall.Art.BALA))) {
                struck.add(one);
                bends(one, GROUND);
            }
        }
        return struck;
    }

    /** How far this place lies from the line between these two, seen from above. */
    private static double aside(Vec3 place, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from).multiply(1.0, 0.0, 1.0), out = place.subtract(from).multiply(1.0, 0.0, 1.0);
        double share = Mth.clamp(out.dot(along) / Math.max(along.lengthSqr(), 1.0E-6), 0.0, 1.0);
        return out.subtract(along.scale(share)).length();
    }

    /** A hand of stone comes up out of this place, and throws up whoever stands there. Returns whom it struck. */
    public List<LivingEntity> raise(ServerLevel level, Vec3 at) {
        stoneAt = level.getGameTime() + STONE_WAIT;
        StoneHand.raise(level, at, getYRot());
        level.playSound(null, at.x, at.y, at.z, ModSounds.COMPULSORY_STONE.get(), getSoundSource(), 2.0F, 1.0F);
        List<LivingEntity> struck = openTo(level, at.add(0.0, 0.6, 0.0), STONE_REACH);
        for (LivingEntity one : struck) {
            bends(one, STONY);
            one.setDeltaMovement(one.getDeltaMovement().x, 0.7, one.getDeltaMovement().z);
            one.hurtMarked = true;
        }
        return struck;
    }

    // ---- The Compulsory itself ----

    /** A nerve straight at its foe: the first one it meets, with nothing between, is its to bend. Returns that one, or null. */
    @Nullable
    public LivingEntity seize(ServerLevel level) {
        seizeAt = level.getGameTime() + SEIZE_WAIT;
        Vec3 from = hand(), to = SpiritClip.clip(level, new ClipContext(from, from.add(way.scale(SEIZE_REACH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).block().getLocation();
        playSound(ModSounds.COMPULSORY_SEIZES.get(), 2.0F, 1.0F);
        LivingEntity met = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(SEIZE_WIDTH), one -> {
            AABB body = one.getBoundingBox().inflate(SEIZE_WIDTH);
            return SpiritProjectiles.mayStrike(this, one) && !(one instanceof PernidaThrall) && (body.contains(from) || body.clip(from, to).isPresent())
                    && !DankuWall.shelters(level, from, one.getBoundingBox().getCenter(), this, DankuWall.Art.BALA);
        }).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        nerve(level, from, met == null ? to : met.getBoundingBox().getCenter(), 0.13F, 7);
        if (met != null) {
            bends(met, KNOTS);
            NerveKnot tied = ModEntities.NERVE_KNOT.get().create(level);
            if (tied != null && met.isAlive()) {
                tied.take(this, met);
                if (level.addFreshEntity(tied)) {
                    knot = tied;
                    tells(met, "message.bleach.compulsory.held");
                }
            }
        }
        return met;
    }

    private static void tells(@Nullable LivingEntity whom, String key) {
        if (whom instanceof ServerPlayer soul) {
            soul.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.AQUA), true);
        }
    }

    // ---- Its other arts ----

    /** An arrow of nerves off each of its bows: one while it is cloaked, three as the hand. A shield stops them. */
    public void loose(ServerLevel level) {
        playSound(ModSounds.COMPULSORY_LOOSES.get(), 1.5F, 1.0F + random.nextFloat() * 0.2F);
        for (int i = released() ? -1 : 0; i <= (released() ? 1 : 0); i++) {
            Dart.launch(level, Dart.Kind.NERVE_ARROW, this, hand(), way.yRot((float) Math.toRadians(i * ARROWS_APART)), harm(ARROW));
        }
    }

    /** The hand comes down on all before it. A shield holds it off. Returns whom it met. */
    public List<LivingEntity> slam(ServerLevel level) {
        playSound(ModSounds.COMPULSORY_SLAMS.get(), 2.0F, 1.0F);
        Vec3 down = position().add(way.multiply(1.0, 0.0, 1.0).normalize().scale(2.6));
        puff(level, ParticleTypes.EXPLOSION, down.add(0.0, 0.4, 0.0), 4, 0.9, 0.0);
        List<LivingEntity> met = CeroBeam.inCone(level, this, position().add(0.0, 0.9, 0.0), way.multiply(1.0, 0.0, 1.0), SLAM_REACH, SLAM_SWEEP);
        for (LivingEntity one : met) {
            if (one.hurt(level.damageSources().mobAttack(this), harm(SLAMMED))) {
                one.knockback(0.8, -way.x, -way.z);
                one.hurtMarked = true;
            }
        }
        return met;
    }

    // ---- What becomes of it ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (released() && struckOff < FALLS_AT.length && getHealth() <= getMaxHealth() * FALLS_AT[struckOff] && art() != RELEASE) {
            struckOff++;
            shed(server);
        }
        Art art = art();
        if (art != null) {
            shown(server, art, (int) artAge());
        }
    }

    /** A finger falls off it, and is a hand itself. Returns it, or null if the level refuses it. */
    @Nullable
    public PernidaFinger shed(ServerLevel level) {
        entityData.set(DATA_FINGERS, (byte) Math.max(1, fingers() - 1));
        playSound(ModSounds.COMPULSORY_SNAPS.get(), 2.0F, 0.8F);
        PernidaFinger finger = ModEntities.PERNIDA_FINGER.get().create(level);
        if (finger == null) {
            return null;
        }
        Vec3 aside = new Vec3(-way.z, 0.0, way.x).normalize().scale(struckOff % 2 == 0 ? 1.3 : -1.3);
        finger.moveTo(getX() + aside.x, getY() + 0.2, getZ() + aside.z, getYRot(), 0.0F);
        if (!level.noCollision(finger)) {
            finger.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        }
        finger.belong(this);
        puff(level, ParticleTypes.GLOW, finger.position().add(0.0, 0.5, 0.0), 14, 0.3, 0.05);
        return level.addFreshEntity(finger) ? finger : null;
    }

    /** This finger of its is back, and a finger again. */
    void growsBack(PernidaFinger finger) {
        entityData.set(DATA_FINGERS, (byte) Math.min(FINGERS, fingers() + 1));
        heal(getMaxHealth() * GROWN_BACK);
        if (level() instanceof ServerLevel server) {
            nerve(server, finger.position().add(0.0, 0.5, 0.0), chest(), 0.13F, 10);
        }
    }

    /** What heals others harms it, as it does the dead: it grows by it, and cannot stop. */
    @Override
    public boolean isInvertedHealAndHarm() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        long now = level().getGameTime();
        if (!level().isClientSide() && (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud)
                && now >= overgrownAt && isAlive() && art() != RELEASE) {
            // It is its own growth that harms it: a small soul's potion does it as much.
            float small = source.getEntity() instanceof LivingEntity by ? SoulLogic.reiatsuDamageMultiplier(
                    SoulLogic.reiatsu(by) * QuincyLogic.reiatsuFactor(by), SoulLogic.reiatsu(this)) : 1.0F;
            if (super.hurt(source, getMaxHealth() * OVERGROWN / small)) {
                overgrownAt = now + OVERGROWN_WAIT;
                if (isAlive()) {
                    playSound(ModSounds.COMPULSORY_CRUSHES.get(), 2.0F, 0.6F);
                    begin(CONVULSES);
                    if (source.getEntity() instanceof LivingEntity by) {
                        tells(by, "message.bleach.compulsory.overgrown");
                    }
                }
                return true;
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    // ---- What is seen before it strikes ----

    private void shown(ServerLevel level, Art art, int age) {
        int last = art.tell() + (art.times() - 1) * art.every();
        if (art == CONVULSES) {
            if (age % 4 == 0) {
                puff(level, ParticleTypes.HAPPY_VILLAGER, position().add(0.0, getBbHeight() * 0.6, 0.0), 8, 0.6, 0.1);
            }
            return;
        }
        if (age >= last || art == RELEASE) {
            return;
        }
        if (art == NERVES) {
            int beat = age < art.tell() ? 0 : (age - art.tell()) / art.every() + 1;
            if (age % 3 == 0) {
                Vec3 foot = foot(level);
                for (Vec3 along : fan(beat)) {
                    nerve(level, foot, end(level, foot, along), 0.05F, 4);
                }
            }
        } else if (art == SEIZE) {
            if (age % 2 == 0) {
                nerve(level, hand(), hand().add(way.scale(SEIZE_REACH * Math.min(1.0, age / 12.0))), 0.05F, 3);
            }
        } else if (art == STONE) {
            LivingEntity foe = getTarget();
            int left = age < art.tell() ? art.tell() - age : art.every() - (age - art.tell()) % art.every();
            if (foe != null && (age <= 1 || left > LOCK)) {
                Vec3 ground = ground(level, foe.position().add(0.0, 0.5, 0.0), 8.0);
                marked = ground == null ? foe.position() : ground;
            }
            for (int i = 0; i < 10; i++) {
                double turn = Math.PI * 2.0 * i / 10 + age * 0.1;
                puff(level, ParticleTypes.GLOW, marked.add(Math.cos(turn) * STONE_REACH, 0.15, Math.sin(turn) * STONE_REACH), 1, 0.02, 0.0);
            }
        } else if (art == ARROWS || art == SLAM) {
            puff(level, ParticleTypes.GLOW, art == SLAM ? position().add(0.0, getBbHeight(), 0.0) : hand(), 2, 0.25, 0.02);
        }
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("StruckOff", struckOff);
        tag.putInt("Fingers", fingers());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        struckOff = tag.getInt("StruckOff");
        // Those that were off it as it was saved are lost to it.
        entityData.set(DATA_FINGERS, (byte) (tag.contains("Fingers") ? Mth.clamp(tag.getInt("Fingers"), 1, FINGERS) : FINGERS));
    }
}
