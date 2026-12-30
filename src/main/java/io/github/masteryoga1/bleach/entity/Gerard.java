package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Gerard Valkyrie, Sternritter "M", The Miracle, of the emperor's guard: a mountain of a man with a shield and the sword
 * Hoffnung, whom every wound makes larger and stronger. Felled, he gets up again, a giant ({@link #MIRACLE}); felled again he is
 * a greater one still, and puts on his Vollständig. Only the third time does he fall, as the emperor takes back what he gave.
 * While Hoffnung shines, whatever strikes him comes back at who struck ({@link #HOFFNUNG}).
 */
public class Gerard extends Schutzstaffel {
    public static final Art CLEAVE = new Art("cleave", Pose.SWING, 22, 12, 18),
            RUSH = new Art("shield_rush", Pose.SPREAD, 20, 10, 1, 8, 20),
            STOMP = new Art("stomp", Pose.GROUND, 24, 20, 1, 6, 24),
            GOD_HAND = new Art("god_hand", Pose.LIFT, 26, 3, 18, 10, 26),
            ARROW = new Art("arrow_of_light", Pose.POINT, 28, 10, 26),
            HOFFNUNG = new Art("hoffnung", Pose.SWING, 46, 12, 26),
            /** Felled, he gets up again, larger: nothing harms him meanwhile. */
            MIRACLE = new Art("miracle", Pose.GROUND, 50, 12, 14);
    private static final List<Art> ARTS = List.of(RELEASE, CLEAVE, RUSH, STOMP, GOD_HAND, ARROW, HOFFNUNG, MIRACLE);
    /** What he does by his size alone, and what Hoffnung throws back or cuts: no shield is any use against either. */
    public static final ResourceKey<DamageType> GIANT = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("the_miracle")),
            LIGHT = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("hoffnung"));
    private static final CeroBeam.Kind ARROWS = new CeroBeam.Kind(GIANT, true, Integer.MAX_VALUE),
            CUTS = new CeroBeam.Kind(LIGHT, true, Integer.MAX_VALUE);
    private static final ParticleOptions GOLD = new DustParticleOptions(Vec3.fromRGB24(0xFFD86A).toVector3f(), 1.8F);
    private static final int GOLDEN = 0xFFE28C;
    /** What each deals of his blow: a cut, his shield, the ground he shakes, his hand, an arrow, Hoffnung's cut and what it throws back. */
    private static final double CUT = 1.0, SHIELD = 0.8, GROUND = 0.75, HAND = 1.0, SHOT = 0.9, HOPE = 1.1, BACK = 0.7;
    /** What each time he has got up adds to them. */
    private static final double GREATER = 0.12;
    /** How large he is each time, whole and as he falls. */
    private static final double[] WHOLE = {1.3, 2.9, 4.3}, FALLING = {1.9, 3.5, 5.0};
    /** How much he grows in a tick, and what of his health he gets up with. */
    private static final double GROWS = 0.05;
    private static final float UP_AGAIN = 0.7F;
    /** How often he gets up again. */
    public static final int LIVES = 2;
    private static final float CUT_SWEEP = 140.0F;
    /** His shield before him takes this much of a blow while he does nothing else. */
    private static final float SHIELDED = 0.5F;
    private static final double RUSH_STEP = 0.95, RUSH_FAR = 10.0;
    /** The ring his foot sends out over the ground: how far it goes in a tick, how thick it is, and how high one must be over it,
     * and how high and deep it follows it over steps. */
    private static final double WAVE_STEP = 0.6, WAVE_THICK = 0.6, WAVE_HIGH = 0.35, WAVE_CLIMBS = 3.5;
    private static final double ARROW_REACH = 28.0, HOPE_REACH = 15.0;
    private static final int LOCK = 9, RUSH_WAIT = 120, STOMP_WAIT = 100, HAND_WAIT = 140, HOFFNUNG_WAIT = 280;

    /** How often he has got up again. */
    private int risen;
    private long rushAt, stompAt, handAt, hoffnungAt;
    private final Set<UUID> met = new HashSet<>();
    private Vec3 marked = Vec3.ZERO;
    private boolean throwing;

    public Gerard(EntityType<? extends Gerard> type, Level level) {
        super(type, level);
    }

    @Override
    protected void setUp() {
        setBase(Attributes.SCALE, WHOLE[risen]);
        super.setUp();
    }

    @Override
    protected double health() {
        return 320.0;
    }

    @Override
    protected double blow() {
        return 15.0;
    }

    @Override
    protected float reiryoku() {
        return 5400.0F;
    }

    @Override
    public String milestone() {
        return Milestones.GERARD;
    }

    @Override
    public List<Art> arts() {
        return ARTS;
    }

    @Override
    protected double near() {
        return 1.0 + risen;
    }

    @Override
    protected double far() {
        return reach() - 1.0;
    }

    @Override
    protected ParticleOptions aura() {
        return GOLD;
    }

    /** Not by how he is wounded, but once he is up for the last time. */
    @Override
    protected float releaseAt() {
        return risen >= LIVES ? 1.0F : -1.0F;
    }

    @Override
    protected int lock(Art art) {
        return art == RUSH || art == CLEAVE ? super.lock(art) : LOCK;
    }

    /** How often he has got up again. */
    public int risen() {
        return risen;
    }

    private double size() {
        return getAttributeBaseValue(Attributes.SCALE);
    }

    /** How far his sword goes. */
    private double reach() {
        return 2.2 + 1.4 * size();
    }

    private float force(double share) {
        return harm(share * (1.0 + GREATER * risen));
    }

    @Override
    protected Art choose(LivingEntity foe, double far) {
        long now = level().getGameTime();
        if (now >= hoffnungAt && far < reach() + 6.0) {
            return HOFFNUNG;
        }
        if (risen > 0 && now >= stompAt && far < 12.0) {
            return STOMP;
        }
        if (far < reach() - 0.3) {
            return CLEAVE;
        }
        if (risen == 0 && now >= rushAt && far < RUSH_FAR) {
            return RUSH;
        }
        return risen > 0 && now >= handAt ? GOD_HAND : far < ARROW_REACH - 4.0 ? ARROW : null;
    }

    @Override
    public void begin(@Nullable Art art) {
        super.begin(art);
        if (art == HOFFNUNG) {
            hoffnungAt = level().getGameTime() + HOFFNUNG_WAIT;
            tells("message.bleach.miracle.hoffnung", ChatFormatting.GOLD);
        }
    }

    private void tells(String key, ChatFormatting colour) {
        if (level() instanceof ServerLevel server) {
            BossBar.viewers(server, position()).forEach(each -> each.displayClientMessage(Component.translatable(key).withStyle(colour), true));
        }
    }

    // ---- What is seen of an art ----

    @Override
    protected void tell(ServerLevel level, Art art, int age) {
        if (art == MIRACLE) {
            // His life comes back to him as he grows.
            setHealth(Math.max(getHealth(), getMaxHealth() * UP_AGAIN * age / MIRACLE.tell()));
            puff(level, GOLD, position().add(0.0, getBbHeight() * 0.5, 0.0), 10, getBbHeight() * 0.25, 0.0);
        } else if (art == ARROW) {
            if (age % 2 == 0) {
                Vec3 from = hand();
                CeroBeam.trace(level, this, new CeroBeam.Shot(from, from.add(way.scale(ARROW_REACH)), false, false, List.of(), 0), 0.05F, GOLDEN, 3);
            }
        } else if (art == HOFFNUNG) {
            // About the sword over his head.
            puff(level, GOLD, position().add(0.0, getBbHeight() * 1.25, 0.0), 2, 0.25 * size(), 0.0);
        } else if (art == STOMP || art == CLEAVE) {
            puff(level, GOLD, art == STOMP ? position().add(0.0, 0.2, 0.0) : hand(), 3, 0.25 * size(), 0.0);
        }
    }

    /** Where his hand will come down, which follows its foe until the last moment, before each time anew. */
    private void marks(ServerLevel level, int age) {
        int left = age < GOD_HAND.tell() ? GOD_HAND.tell() - age : GOD_HAND.every() - (age - GOD_HAND.tell()) % GOD_HAND.every();
        LivingEntity foe = getTarget();
        if (foe != null && (age <= 1 || left > LOCK)) {
            Vec3 ground = ground(level, foe.position().add(0.0, 0.5, 0.0), 8.0);
            marked = ground == null ? foe.position() : ground;
        }
        double reach = handReach();
        for (int i = 0; i < 14; i++) {
            double turn = Math.PI * 2.0 * i / 14 + age * 0.08;
            puff(level, GOLD, marked.add(Math.cos(turn) * reach, 0.15, Math.sin(turn) * reach), 1, 0.02, 0.0);
        }
    }

    /** How far about the place his hand strikes. */
    public double handReach() {
        return 1.4 + 0.4 * size();
    }

    // ---- His arts ----

    @Override
    protected void strike(ServerLevel level, Art art, int beat, @Nullable LivingEntity foe) {
        if (art == CLEAVE) {
            cleave(level);
        } else if (art == RUSH) {
            rush(level, beat);
        } else if (art == STOMP) {
            wave(level, beat);
        } else if (art == GOD_HAND) {
            strikeDown(level, marked);
        } else if (art == ARROW) {
            shine(level, ModSounds.MIRACLE_SHOOTS.get(), ARROW_REACH, 0.3F + 0.1F * (float) size(), SHOT, ARROWS);
        } else if (art == HOFFNUNG) {
            shine(level, ModSounds.MIRACLE_CUTS.get(), HOPE_REACH, 0.7F + 0.2F * (float) size(), HOPE, CUTS);
        } else if (art == MIRACLE) {
            setHealth(getMaxHealth() * UP_AGAIN);
            playSound(ModSounds.MIRACLE_RISES.get(), 3.0F, 1.0F - 0.15F * risen);
            for (LivingEntity near : openTo(level, chest(), reach())) {
                near.knockback(1.6, getX() - near.getX(), getZ() - near.getZ());
                near.hurtMarked = true;
            }
        }
    }

    /** All before him, as far as his sword goes. A shield holds it off. Returns whom it met. */
    public List<LivingEntity> cleave(ServerLevel level) {
        playSound(ModSounds.MIRACLE_CLEAVES.get(), 2.0F, 1.1F - 0.15F * risen);
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize(), from = position().add(0.0, 1.0, 0.0);
        for (int i = -4; i <= 4; i++) {
            puff(level, ParticleTypes.SWEEP_ATTACK, from.add(along.yRot((float) Math.toRadians(i * CUT_SWEEP / 9.0F)).scale(reach() - 0.8)), 1, 0.1, 0.0);
        }
        List<LivingEntity> struck = CeroBeam.inCone(level, this, from, along, reach(), CUT_SWEEP);
        for (LivingEntity one : struck) {
            if (one.hurt(level.damageSources().mobAttack(this), force(CUT))) {
                one.knockback(0.6 + 0.3 * risen, -along.x, -along.z);
                one.hurtMarked = true;
            }
        }
        return struck;
    }

    /** Behind his shield, straight on: whoever is in the way is thrown aside, once. */
    private void rush(ServerLevel level, int beat) {
        if (beat == 0) {
            met.clear();
            rushAt = level.getGameTime() + RUSH_WAIT;
            playSound(ModSounds.MIRACLE_RUSHES.get(), 2.0F, 1.0F);
        }
        Vec3 along = way.multiply(1.0, 0.0, 1.0).normalize();
        boolean last = beat == RUSH.times() - 1;
        setDeltaMovement(last ? new Vec3(0.0, getDeltaMovement().y, 0.0) : along.scale(RUSH_STEP).add(0.0, getDeltaMovement().y, 0.0));
        puff(level, ParticleTypes.CLOUD, position().add(0.0, 0.2, 0.0), 2, 0.3, 0.0);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.8, 0.0, 0.8),
                one -> SpiritProjectiles.mayStrike(this, one) && !met.contains(one.getUUID()))) {
            met.add(one.getUUID());
            if (one.hurt(level.damageSources().mobAttack(this), force(SHIELD))) {
                one.knockback(1.8, -along.x, -along.z);
                one.hurtMarked = true;
            }
        }
    }

    /** The ground he has stamped on: a ring runs out over it, and whoever stands there as it passes is struck, once. Returns those. */
    public List<LivingEntity> wave(ServerLevel level, int beat) {
        Vec3 ground = ground(level, position().add(0.0, 0.5, 0.0), 4.0), foot = ground == null ? position() : ground;
        if (beat == 0) {
            met.clear();
            stompAt = level.getGameTime() + STOMP_WAIT;
            playSound(ModSounds.MIRACLE_STAMPS.get(), 3.0F, 1.0F - 0.1F * risen);
        }
        double out = getBbWidth() * 0.5 + WAVE_STEP * (beat + 1);
        BlockState under = level.getBlockState(BlockPos.containing(foot.x, foot.y - 0.2, foot.z));
        ParticleOptions dust = under.getRenderShape() == RenderShape.INVISIBLE ? ParticleTypes.CLOUD : new BlockParticleOption(ParticleTypes.BLOCK, under);
        for (int i = 0; i < 24; i++) {
            double turn = Math.PI * 2.0 * (i + beat * 0.5) / 24;
            Vec3 here = ground(level, foot.add(Math.cos(turn) * out, WAVE_CLIMBS, Math.sin(turn) * out), WAVE_CLIMBS * 2.0);
            if (here != null) {
                puff(level, i % 4 == 0 ? GOLD : dust, here.add(0.0, 0.15, 0.0), 2, 0.1, 0.0);
            }
        }
        List<LivingEntity> struck = level.getEntitiesOfClass(LivingEntity.class, new AABB(foot, foot).inflate(out + 1.5, WAVE_CLIMBS, out + 1.5),
                one -> !met.contains(one.getUUID()) && SpiritProjectiles.mayStrike(this, one)
                        && Math.abs(one.position().subtract(foot).horizontalDistance() - out) < WAVE_THICK + one.getBbWidth() * 0.5
                        && stands(level, one) && CeroBeam.inTheOpen(level, chest(), one.getBoundingBox())
                        && !DankuWall.shelters(level, chest(), one.getBoundingBox().getCenter(), this, DankuWall.Art.BALA));
        for (LivingEntity one : struck) {
            met.add(one.getUUID());
            if (one.hurt(source(GIANT), force(GROUND))) {
                one.setDeltaMovement(one.getDeltaMovement().x, 0.5, one.getDeltaMovement().z);
                one.hurtMarked = true;
            }
        }
        return struck;
    }

    /** Whether it is on the ground, be that a step or a ledge, and not over it. */
    private boolean stands(ServerLevel level, LivingEntity one) {
        return ground(level, one.position().add(0.0, 0.1, 0.0), WAVE_HIGH + 0.1) != null;
    }

    /** His hand comes down here on whoever stands there. Returns those. */
    public List<LivingEntity> strikeDown(ServerLevel level, Vec3 at) {
        handAt = level.getGameTime() + HAND_WAIT;
        level.playSound(null, at.x, at.y, at.z, ModSounds.MIRACLE_STAMPS.get(), getSoundSource(), 2.5F, 0.8F);
        puff(level, ParticleTypes.EXPLOSION, at.add(0.0, 0.6, 0.0), 6, handReach() * 0.4, 0.0);
        for (int high = 0; high < 6; high++) {
            puff(level, GOLD, at.add(0.0, high * 0.9, 0.0), 8, handReach() * 0.3, 0.0);
        }
        List<LivingEntity> struck = openTo(level, at.add(0.0, 0.6, 0.0), handReach());
        struck.forEach(one -> one.hurt(source(GIANT), force(HAND)));
        return struck;
    }

    /** Golden light straight on, till it meets a wall. */
    private void shine(ServerLevel level, SoundEvent sound, double reach, float width, double share, CeroBeam.Kind kind) {
        playSound(sound, 2.5F, 1.0F - 0.1F * risen);
        CeroBeam.Shot shot = CeroBeam.fire(level, this, null, hand(), way,
                new CeroBeam.Spec(force(share), reach, width, 0.0F, 0.0F, 0, 0.8F, GOLDEN, 1, 0, false), kind);
        CeroBeam.trace(level, this, shot, width, GOLDEN, 10);
    }

    // ---- The Miracle ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (risen > 0 && getTarget() == null && art() == null && getHealth() >= getMaxHealth()) {
            // Mended and left alone, he is a man again.
            risen = 0;
            setReleased(false);
        }
        grow();
        if (art() == GOD_HAND && artAge() < GOD_HAND.tell() + (GOD_HAND.times() - 1) * GOD_HAND.every()) {
            marks(server, (int) artAge());
        }
    }

    /** Each wound makes him larger, a little at a time. */
    private void grow() {
        double due = Mth.lerp(1.0 - getHealth() / getMaxHealth(), WHOLE[risen], FALLING[risen]), now = size();
        if (art() == MIRACLE) {
            due = FALLING[risen];
        }
        if (Math.abs(due - now) > 0.02) {
            setBase(Attributes.SCALE, now + Mth.clamp(due - now, -GROWS, GROWS));
        }
        setBase(Attributes.KNOCKBACK_RESISTANCE, risen > 0 ? 1.0 : 0.8);
    }

    /** Twice he gets up again; what makes an end of anything makes an end of him. */
    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel server && !dead) {
            if (risen < LIVES && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                setHealth(1.0F);
                risen++;
                begin(MIRACLE);
                tells(risen == LIVES ? "message.bleach.miracle.rises_last" : "message.bleach.miracle.rises", ChatFormatting.GOLD);
                return;
            }
            BluePillar.flare(server, position(), this, false);
            tells("message.bleach.miracle.ends", ChatFormatting.AQUA);
        }
        super.die(source);
    }

    /** He cries out so but once, the last time. */
    @Override
    protected SoundEvent getDeathSound() {
        return risen < LIVES ? ModSounds.STERNRITTER_HURT.get() : super.getDeathSound();
    }

    /** His sword and his wings reach far past his body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(getBbHeight() * 0.5, getBbHeight() * 0.2, getBbHeight() * 0.5);
    }

    /** Neither as he gets up, nor by the walls he grows into. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypes.IN_WALL)
                || art() == MIRACLE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    protected boolean unbroken(Art art) {
        return art == MIRACLE || super.unbroken(art);
    }

    /** Whether his sword shines, and throws back what strikes him. Both sides. */
    public boolean shining() {
        return art() == HOFFNUNG && artAge() < HOFFNUNG.tell();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof LivingEntity by && by != this && isAlive() && !isInvulnerableTo(source)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (shining()) {
                throwBack(by);
                return false;
            }
            if (art() == null && !source.is(DamageTypeTags.BYPASSES_SHIELD) && fronts(source.getSourcePosition())) {
                playSound(ModSounds.MIRACLE_SHIELDS.get(), 1.0F, 0.8F);
                return super.hurt(source, amount * SHIELDED);
            }
        }
        return super.hurt(source, amount);
    }

    private void throwBack(LivingEntity by) {
        if (throwing) {
            return;
        }
        throwing = true;
        playSound(ModSounds.MIRACLE_THROWS_BACK.get(), 1.5F, 1.0F);
        if (level() instanceof ServerLevel server) {
            line(server, GOLD, hand(), by.getBoundingBox().getCenter(), 0.4);
        }
        by.hurt(source(LIGHT), force(BACK));
        throwing = false;
    }

    /** Whether what comes from here meets his shield. */
    private boolean fronts(@Nullable Vec3 from) {
        if (from == null) {
            return false;
        }
        Vec3 to = from.subtract(position()).multiply(1.0, 0.0, 1.0);
        return to.lengthSqr() < 1.0E-4 || to.normalize().dot(Vec3.directionFromRotation(0.0F, yBodyRot)) > 0.35;
    }

    // ---- Saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Risen", risen);
        tag.putBoolean("Rising", art() == MIRACLE);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        risen = released() ? LIVES : Mth.clamp(tag.getInt("Risen"), 0, LIVES);
        if (tag.getBoolean("Rising")) {
            setHealth(getMaxHealth() * UP_AGAIN);
        }
    }
}
