package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.SeeleSchneiderItem;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.world.SchattenGarrison;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A Soldat, a foot soldier of the Wandenreich, masked and in its white uniform. An archer keeps its distance, draws the
 * Heilig Bogen and steps away from whoever comes close; a blade steps up to its foe from afar and cuts with a Seele Schneider.
 */
public class Soldat extends WandenreichQuincy {
    /** What one is: its health, the harm of an arrow or a cut, its speed, its armour and its reiryoku. */
    public enum Kind {
        ARCHER(36.0, 6.0, 0.3, 2.0, 200.0F),
        BLADE(48.0, 8.0, 0.33, 6.0, 250.0F);

        final double health, blow, speed, armour;
        final float reiryoku;

        Kind(double health, double blow, double speed, double armour, float reiryoku) {
            this.health = health;
            this.blow = blow;
            this.speed = speed;
            this.armour = armour;
            this.reiryoku = reiryoku;
        }

        /** Its name in a save and a summons. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Three in five are archers. */
        static Kind roll(RandomSource random) {
            return random.nextInt(5) < 3 ? ARCHER : BLADE;
        }
    }

    private static final int TIER = 1, EXPERIENCE = 12;
    /** An archer's shots: the ticks between them and how far they stray. */
    private static final int SHOT_REST = 26;
    private static final float SHOT_STRAYS = 3.0F;
    /** A foe this near an archer has it step away so far; a blade steps up to one between these two, to so near it. */
    public static final double SHY = 4.0, AWAY = 7.0, REACH_LEAST = 5.0, REACH_MOST = 14.0;
    private static final double BESIDE = 1.6, STEP_LEAST = 2.0;
    private static final int STEP_REST = 100;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(Soldat.class, EntityDataSerializers.BYTE);

    public Soldat(EntityType<? extends Soldat> type, Level level) {
        super(type, level);
        xpReward = EXPERIENCE;
    }

    /** An archer's, until {@link #become} gives each kind its own. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, Kind.ARCHER.health)
                .add(Attributes.ATTACK_DAMAGE, Kind.ARCHER.blow)
                .add(Attributes.MOVEMENT_SPEED, Kind.ARCHER.speed)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(DATA_KIND), 0, Kind.values().length - 1)];
    }

    /** Makes it of this kind, at full health, in its uniform and with its weapon. Server side. */
    public void become(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
        ensoul(TIER, kind.reiryoku);
        weigh(kind);
        setBase(Attributes.MOVEMENT_SPEED, kind.speed);
        setBase(Attributes.ARMOR, kind.armour);
        setHealth(getMaxHealth());
        ItemStack weapon = new ItemStack(kind == Kind.ARCHER ? ModItems.QUINCY_CROSS.get() : ModItems.SEELE_SCHNEIDER.get());
        if (kind == Kind.BLADE) {
            SeeleSchneiderItem.form(weapon);
        }
        equip(EquipmentSlot.MAINHAND, forShow(weapon));
        equip(EquipmentSlot.HEAD, new ItemStack(ModItems.WANDENREICH_CAP.get()));
        equip(EquipmentSlot.CHEST, new ItemStack(ModItems.WANDENREICH_COAT.get()));
        equip(EquipmentSlot.LEGS, new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
        equip(EquipmentSlot.FEET, new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
    }

    /** Gives it the empire's declaration of war to carry in its other hand, which it always drops. */
    public void carryDeclaration() {
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.WAR_DECLARATION.get()));
        setGuaranteedDrop(EquipmentSlot.OFFHAND);
    }

    /** Its health and its blow, as the server has them now. */
    private void weigh(Kind kind) {
        setBase(Attributes.MAX_HEALTH, kind.health * BleachConfig.get(BleachConfig.SOLDAT_HEALTH));
        setBase(Attributes.ATTACK_DAMAGE, kind.blow * BleachConfig.get(BleachConfig.SOLDAT_DAMAGE));
    }

    @Override
    protected void setUp() {
        become(kind());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group) {
        become(Kind.roll(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public String milestone() {
        return Milestones.SOLDAT;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // Each looks for its own weapon: the archery for the Cross in hand, the cut for a blade's bearer.
        goalSelector.addGoal(2, new QuincyBowGoal<>(this, 1.0));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            public boolean canUse() {
                return kind() == Kind.BLADE && super.canUse();
            }
        });
        goalSelector.addGoal(4, new SchattenGarrison.Rounds(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, WandenreichQuincy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Hollow.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity foe = getTarget();
        if (foe != null && foe.isAlive() && hasLineOfSight(foe)) {
            stepAbout(foe);
        }
    }

    /**
     * A step of Hirenkyaku if this foe's distance asks for one and one may come now: an archer's away from it, a blade's up
     * to it. Returns whether it stepped.
     */
    public boolean stepAbout(LivingEntity foe) {
        Vec3 to = foe.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = to.length();
        if (kind() == Kind.ARCHER) {
            return far < SHY && step(to.scale(-1.0), AWAY, STEP_LEAST, STEP_REST);
        }
        return far >= REACH_LEAST && far <= REACH_MOST && step(to, far - BESIDE, STEP_LEAST, STEP_REST);
    }

    // ---- Archery ----

    @Override
    public int shotInterval() {
        return SHOT_REST;
    }

    @Override
    public float minRange() {
        return 7.0F;
    }

    @Override
    public float maxRange() {
        return 18.0F;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        QuincyArcher.loose(this, target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), SHOT_STRAYS);
    }

    // ---- What is heard and saved ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SOLDAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SOLDAT_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kind().key());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Kind kind : Kind.values()) {
            if (kind.key().equals(tag.getString("Kind"))) {
                entityData.set(DATA_KIND, (byte) kind.ordinal());
                float share = getHealth() / getMaxHealth();
                weigh(kind);
                setHealth(share * getMaxHealth());
            }
        }
    }
}
