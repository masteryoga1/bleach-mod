package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.item.QuincyCrossItem;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.OwnSwords;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/**
 * One of the {@link Contender}s in the body: {@code /summon bleach:cup_fighter ~ ~ ~ {Contender:3}} brings the fourth, from 0, who
 * then only stands there. It fights one soul at a time, as whoever may be set to does ({@link SparringShinigami}), in a
 * {@link io.github.masteryoga1.bleach.soul.Duel}, which asks it how much a blow of its is worth and how much it takes.
 */
public final class CupFighter extends SparringShinigami implements TownLook.Wearer, QuincyArcher {
    private static final String CONTENDER_TAG = "Contender";
    private static final EntityDataAccessor<Byte> CONTENDER = SynchedEntityData.defineId(CupFighter.class, EntityDataSerializers.BYTE);
    /** Its health, and what a plain blow of it does before the duel makes a share of a bar of that. */
    public static final double HEALTH = 100.0, BLOW = 8.0;
    /** What is left of it when it gives up. */
    private static final float GIVES_UP = 1.0F;
    /** What a plain arrow does, of a plain blow, and how far it strays. */
    private static final float ARROW = 0.9F, STRAYS = 2.0F;
    /** Between which distances an archer shoots, and the ticks from one arrow to the next draw. */
    private static final float NEAR = 7.0F, FAR = 20.0F;
    private static final int SHOT_EVERY = 16;

    /** The stage it is on, and the strength, toughness and number of arts it fights with there. Server side. */
    @Nullable
    private GameStage stage;
    private double strength = 1.0, toughness = 1.0;
    private int knows = 1;

    public CupFighter(EntityType<? extends CupFighter> type, Level level) {
        super(type, level, "entity.bleach.cup_fighter");
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setItemSlot(slot, ItemStack.EMPTY);
            setDropChance(slot, 0.0F);
        }
        setContender(contender());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SparringShinigami.createAttributes().add(Attributes.MAX_HEALTH, HEALTH);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CONTENDER, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BoutArts<>(this, this::arts));
        goalSelector.addGoal(2, new QuincyBowGoal<>(this, 1.0));
        goalSelector.addGoal(2, new ClosingMeleeGoal(this, 1.2, true) {
            @Override
            public boolean canUse() {
                return !shoots() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !shoots() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F, 1.0F));
    }

    // ---- Who it is ----

    public Contender contender() {
        return Contender.of(entityData.get(CONTENDER));
    }

    public void setContender(Contender contender) {
        entityData.set(CONTENDER, (byte) contender.ordinal());
        getAttribute(Attributes.SCALE).setBaseValue(contender.look().size());
        // A client is told of it, and only of what is there.
        if (!level().isClientSide()) {
            setItemSlot(EquipmentSlot.MAINHAND, held(contender));
        }
    }

    /** What lies in its hand: a thing to be seen, which adds nothing to its blows. */
    private static ItemStack held(Contender contender) {
        ItemStack held = switch (contender.gear()) {
            case Contender.Gear.Sword sword -> OwnSwords.shown(sword.design(), true);
            case Contender.Gear.Bow bow -> new ItemStack(ModItems.QUINCY_CROSS.get());
            case Contender.Gear.Mask mask -> ItemStack.EMPTY;
            // Drawn as what it has become ({@code OwnFullbringArt}).
            case Contender.Gear.Thing thing -> new ItemStack(Items.STICK);
        };
        if (!held.isEmpty()) {
            held.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        }
        return held;
    }

    private boolean shoots() {
        return QuincyCrossItem.is(getMainHandItem());
    }

    @Override
    public TownLook look() {
        return contender().look();
    }

    @Override
    protected Component getTypeName() {
        return contender().title();
    }

    /** What it knows of its arts, by the cup it fights for. */
    private List<ContenderArt> arts() {
        List<ContenderArt> arts = contender().arts();
        return arts.subList(0, Math.min(arts.size(), knows));
    }

    /** All of them are bodies of a game, which anybody sees. */
    @Override
    protected void shapeSoul(SoulData soul) {
        SoulLogic.changeState(soul, SoulState.HUMAN);
    }

    @Override
    protected float soulReiryoku() {
        return 500.0F;
    }

    @Override
    protected double healthAtRest() {
        return HEALTH;
    }

    // ---- In a duel ----

    /** It fights on this stage, its blows worth this many times a plain one's share of a bar and its own bar lasting this many times as long, with so many of its arts. */
    public void enters(GameStage stage, double strength, double toughness, int knows) {
        this.stage = stage;
        this.strength = strength;
        this.toughness = toughness;
        this.knows = Math.max(1, knows);
    }

    @Nullable
    GameStage stage() {
        return stage;
    }

    public double strength() {
        return strength;
    }

    public double toughness() {
        return toughness;
    }

    /** As strong a soul as the one it fights, so that no blow is cut; but what a blow does to either, the duel says. */
    @Override
    public void takeUp(Player soul, double health, double blow) {
        super.takeUp(soul, health, blow);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BLOW);
        setHealth(getMaxHealth());
    }

    /** The duel shows who sees its bar. */
    @Override
    protected boolean barShownTo(Player viewer) {
        return false;
    }

    @Override
    public float floor() {
        return foe() == null ? 0.0F : GIVES_UP;
    }

    /** Who shoots stays where it is, as long as it sees whom it shoots at. */
    @Override
    protected boolean busy() {
        return super.busy() || shoots() && foe() != null && hasLineOfSight(foe());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    // ---- As an archer ----

    @Override
    public boolean wantsToShoot(LivingEntity target) {
        return fights(target) && !beaten();
    }

    @Override
    public int shotInterval() {
        return SHOT_EVERY;
    }

    @Override
    public float minRange() {
        return NEAR;
    }

    @Override
    public float maxRange() {
        return FAR;
    }

    @Override
    public boolean veneShown() {
        return false;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        QuincyArcher.loose(this, target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * ARROW, STRAYS);
    }

    // ---- It has nothing to say ----

    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        return DialogueView.XCUTION;
    }

    @Override
    public String dialogueKey() {
        return "cup_fighter";
    }

    // ---- What a summon says of it ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(CONTENDER_TAG, (byte) contender().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setContender(Contender.of(tag.getInt(CONTENDER_TAG)));
    }
}
