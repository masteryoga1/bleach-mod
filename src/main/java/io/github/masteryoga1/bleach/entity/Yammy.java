package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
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
 * and never untold ({@link YammyFistGoal}), and takes no Sonído, which he is nowhere shown to use. The rest is his kind's.
 */
public class Yammy extends NamedEspada {
    /** How large he is beside any Arrancar NPC: 0.77 by 2.3 blocks. His box, eyes, muzzle and drawing all follow it. */
    public static final float SIZE = 1.278F;
    /** How far his mouth is under his eyes, in blocks at a size of 1. */
    public static final double MOUTH_DROP = 0.1;
    /** What he does, synced so a client may pose him for it: nothing, his fist going up, or his fist in the floor. */
    public static final byte NOTHING = 0, FIST = 1, DRIVEN = 2;
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.BYTE);
    /** Where on the floor his blow falls, from his feet, or zero with none told; the arm drawn on every client reads it. */
    private static final EntityDataAccessor<Vector3f> DATA_RING =
            SynchedEntityData.defineId(Yammy.class, EntityDataSerializers.VECTOR3);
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

    /** The game time his fist comes free of the floor, or 0: his fist's goal sets it. Server side; never saved. */
    long freeAt;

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
    }

    /** His fist's goal after his Cero's, at its priority, so that one wins a tie. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new YammyFistGoal(this));
    }

    /** Frees his fist when its time is up, here and not in a goal, for he cannot move while it sticks. */
    @Override
    public void tick() {
        super.tick();
        if (freeAt != 0L && level().getGameTime() >= freeAt) {
            endWindUp();
        }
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

    @Override
    public boolean windingUp() {
        return act() != NOTHING;
    }

    @Override
    protected void endWindUp() {
        setAct(NOTHING, null);
        freeAt = 0L;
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
