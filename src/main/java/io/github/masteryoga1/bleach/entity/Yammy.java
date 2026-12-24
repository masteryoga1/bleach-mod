package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Yammy Llargo, the Diez Espada, the tallest of them sealed: tan, bald, bushy black hair at the sides of his head, the
 * lower jaw of his mask along his chin, the 10 on his left shoulder, and a white jacket open on the hole in his chest. He is
 * kept at his post on bare floor ({@code EspadaKeeper.YAMMY}), and an operator's summons may make another. He carries his
 * blade, Ira, but it is drawn sheathed at his hip, never in his hand ({@code YammyModel}). He strikes with his fist alone,
 * and never untold ({@link YammyFistGoal}), and takes no Sonído, which he is nowhere shown to use. A few blows while his
 * fist sticks put him on his back, and he gets up angry, for a time. The rest is his kind's.
 */
public class Yammy extends NamedEspada {
    /** How large he is beside any Arrancar NPC: 0.77 by 2.3 blocks. His box, eyes, muzzle and drawing all follow it. */
    public static final float SIZE = 1.278F;
    /** How far his mouth is under his eyes, in blocks at a size of 1. */
    public static final double MOUTH_DROP = 0.1;
    /** What he does, synced so a client may pose him for it: nothing, his fist going up, in the floor, or on his back. */
    public static final byte NOTHING = 0, FIST = 1, DRIVEN = 2, DOWN = 3;
    /** His box on his back, 1.6 by 0.9 blocks once his size is on it, as on every box of his. Public for the smoke test. */
    public static final EntityDimensions LYING = EntityDimensions.scalable(1.6F / SIZE, 0.9F / SIZE);
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.BYTE);
    /** Where on the floor his blow falls, from his feet, or zero with none told; the arm drawn on every client reads it. */
    private static final EntityDataAccessor<Vector3f> DATA_RING =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_ANGRY =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.BOOLEAN);
    private static final ResourceLocation ANGRY_PACE_ID = BleachMod.id("yammy_angry_pace");
    public static final ResourceKey<DamageType> FIST_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("yammy_fist"));
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("yammy_uniform"));
    /**
     * The tenth seat, 1,500 maximum reiryoku, as little as a seat asks by default, and 360 health, both under Aaroniero's.
     * An Adjuchas's origin only because a row needs one: what Hollow he was is told nowhere. He names no release, so he is
     * one phase, with a Privaron Espada's numbers and no Gran Rey Cero, and his Cero is the frame's own red.
     */
    public static final Row ROW = new Row(10, HollowTier.ADJUCHAS, 1_500.0F, BleachConfig.YAMMY_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PURPLE, EspadaGround.YAMMY,
            new Look(1, ArrancarRank.Spot.SHOULDER_LEFT, UNIFORM, UNIFORM, "ira", 0xC1442E, 0, 10), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The game time his fist, by its goal, comes free of the floor, or he gets up; or 0. Server side; never saved. */
    long freeAt;
    /** The game time his anger ends. Server side; never saved. */
    private long calmAt;
    /** The blows that count towards his next fall, whoever struck them; and where he stood at his last. Server side. */
    private int count;
    private Vec3 stood = Vec3.ZERO;
    /** How far over on his back he is, 0 to 1, a tick ago and now: a client draws him between them. */
    private float wasTipped, tipped;

    /** His size stands from the first, as {@link Nnoitra}'s does. */
    public Yammy(EntityType<? extends Yammy> type, Level level) {
        super(type, level);
        refreshDimensions();
    }

    /** An Arrancar NPC's, at his size. */
    public static AttributeSupplier.Builder createAttributes() {
        return ArrancarNpc.createAttributes().add(Attributes.SCALE, SIZE);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, NOTHING);
        builder.define(DATA_RING, new Vector3f());
        builder.define(DATA_ANGRY, false);
    }

    /** His act sets his box, on both sides. The server sets it about his middle, so as he lies down he is let down after. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACT.equals(key)) {
            double floor = getY();
            refreshDimensions();
            if (getY() > floor) {
                move(MoverType.SELF, new Vec3(0.0, floor - getY(), 0.0));
            }
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return act() == DOWN ? LYING : super.getDefaultDimensions(pose);
    }

    /** His fist's goal after his Cero's, at its priority, so that one wins a tie. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new YammyFistGoal(this));
    }

    /** Frees his fist, gets him up and calms him as each is due: here, for none of his goals runs while he lies there. */
    @Override
    public void tick() {
        super.tick();
        wasTipped = tipped;
        tipped = Mth.approach(tipped, act() == DOWN ? 1.0F : 0.0F, 0.2F);
        if (!(level() instanceof ServerLevel server) || !isAlive() || isBeaten()) {
            return;
        }
        long now = server.getGameTime();
        if (freeAt != 0L && now >= freeAt && act() == DOWN) {
            getUp(server);
        } else if (freeAt != 0L && now >= freeAt) {
            endWindUp();
        }
        if (angry() && now >= calmAt) {
            angryUntil(0L);
        } else if (angry() && tickCount % 4 == 0) {
            SpiritSenses.particles(server, ParticleTypes.CLOUD, getX(), getY(0.8), getZ(), 3, 0.4, 0.3, 0.4, 0.03);
        }
        // Whole again and with no foe, his next fight is a fresh one.
        if (getTarget() == null && getHealth() >= getMaxHealth()) {
            count = 0;
        }
    }

    /** Whether he is angry, for a time after each fall. Both sides. */
    public boolean angry() {
        return entityData.get(DATA_ANGRY);
    }

    private boolean offBalance() {
        return act() == DRIVEN && !angry();
    }

    /**
     * On his back a blow does him more harm, as one does Aaroniero bared, and still none past his floor. One counts towards
     * his fall if a creature struck it while he was off his balance, past the last one's half second (so an arrow and a
     * blade in one breath, or a whole volley, are one), and it took health and neither released nor beat him.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean counts = offBalance() && invulnerableTime <= Grimmjow.IMMUNE_ABOVE
                && source.getEntity() instanceof LivingEntity;
        boolean open = act() == DOWN && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        float before = getHealth();
        boolean landed = super.hurt(source,
                open ? (float) (amount * BleachConfig.get(BleachConfig.YAMMY_DOWN_MULTIPLIER)) : amount);
        int needed = BleachConfig.get(BleachConfig.YAMMY_TOPPLE_BLOWS);
        if (counts && offBalance() && getHealth() < before && needed > 0 && level() instanceof ServerLevel server) {
            // Higher each time: all that tells a soul they are counted.
            float pitch = 0.6F + 0.6F * ++count / needed;
            SpiritSenses.play(this, ModSounds.YAMMY_GRUNT.get(), getSoundSource(), 1.5F, pitch, false);
            if (count >= needed) {
                goDown(server);
            }
        }
        return landed;
    }

    /** Puts him on his back. His goals stop first, for one that stops drops what he does. */
    private void goDown(ServerLevel server) {
        stopAll();
        count = 0;
        stood = position();
        setAct(DOWN, null);
        freeAt = server.getGameTime() + BleachConfig.get(BleachConfig.YAMMY_DOWN_TICKS);
        SpiritSenses.play(this, SoundEvents.GENERIC_BIG_FALL, getSoundSource(), 2.0F, 0.4F, false);
    }

    /** Gets him up, angry, with a shout: where he lies, or where he stood if a blow has sent him under something low. */
    private void getUp(ServerLevel server) {
        settle();
        if (!server.noCollision(this, getBoundingBox().deflate(1.0E-5))) {
            setPos(stood);
        }
        int seconds = BleachConfig.get(BleachConfig.YAMMY_ANGRY_SECONDS);
        if (seconds > 0) {
            angryUntil(server.getGameTime() + seconds * 20L);
            SpiritSenses.play(this, ModSounds.YAMMY_SHOUT.get(), getSoundSource(), 2.0F, 1.0F, false);
            say(hearers(server), "angry");
        }
    }

    /** Angry until this game time, or for 0 calm, his bar and his pace with it: one anger never adds to another. */
    private void angryUntil(long time) {
        calmAt = time;
        entityData.set(DATA_ANGRY, time != 0L);
        AttributeInstance pace = getAttribute(Attributes.MOVEMENT_SPEED);
        if (pace != null && time != 0L) {
            pace.addOrUpdateTransientModifier(
                    new AttributeModifier(ANGRY_PACE_ID, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (pace != null) {
            pace.removeModifier(ANGRY_PACE_ID);
        }
        restyleBar();
    }

    /** Ends whatever he does, his ring, the count and his anger: so a release and his defeat find him on his feet, calm. */
    private void settle() {
        setAct(NOTHING, null);
        freeAt = 0L;
        count = 0;
        angryUntil(0L);
    }

    @Override
    protected void formChanged() {
        if (!level().isClientSide) {
            settle();
        }
    }

    @Override
    protected void falls(ServerLevel server) {
        settle();
    }

    @Override
    protected BossEvent.BossBarColor barColour() {
        return angry() ? BossEvent.BossBarColor.RED : super.barColour();
    }

    @Override
    public boolean isImmobile() {
        return super.isImmobile() || act() == DOWN;
    }

    public float tipped(float partialTick) {
        return Mth.lerp(partialTick, wasTipped, tipped);
    }

    public byte act() {
        return entityData.get(DATA_ACT);
    }

    /** The middle of the ring his blow falls in, or null with none told. Both sides. */
    @Nullable
    public Vec3 ring() {
        Vec3 off = new Vec3(entityData.get(DATA_RING));
        return off.equals(Vec3.ZERO) ? null : position().add(off);
    }

    /** Sets him to this, his blow told to fall here or, for null, nowhere; no clock ends it. Public for the smoke test. */
    public void setAct(byte act, @Nullable Vec3 ring) {
        entityData.set(DATA_ACT, act);
        entityData.set(DATA_RING, (ring == null ? Vec3.ZERO : ring.subtract(position())).toVector3f());
    }

    /** Not on his back, which would end as an art does while he cannot move. */
    @Override
    public boolean windingUp() {
        return act() == FIST || act() == DRIVEN;
    }

    @Override
    protected void endWindUp() {
        if (windingUp()) {
            setAct(NOTHING, null);
            freeAt = 0L;
        }
    }

    @Override
    public boolean raisesArm(boolean main) {
        return main && act() == FIST;
    }

    @Override
    protected boolean strikesByHand() {
        return false;
    }

    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return false;
    }

    /** From his fist, where his Cero is from his mouth. */
    @Override
    protected Vec3 balaMuzzle() {
        return shortOfWall(hand(getMainArm(), 1.0F), 1.0F);
    }

    /** Before his mouth, where another's gathers before its eyes, and short of a wall as theirs. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return shortOfWall(getEyePosition(partialTick).add(0.0, -MOUTH_DROP * getScale(), 0.0)
                .add(getViewVector(partialTick).scale(MUZZLE_AHEAD * getScale())), partialTick);
    }
}
