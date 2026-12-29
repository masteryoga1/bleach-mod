package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.RoyalGifts;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.world.ReiokyuPlan.Island;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * One of the five of the Royal Guard, Squad Zero, whom the Soul King took up for what each of them made: {@code /summon
 * bleach:royal_guard ~ ~ ~ {Person:2}} brings the third, from 0. Each keeps a palace of its own over Soul Society
 * ({@code RoyalKeeper}), greets a soul by what it is, and tells it what its palace does for whoever comes. It crosses blades
 * with any that asks ({@link Bout}), by arts of its own ({@link RoyalArts}).
 */
public final class RoyalGuard extends SparringShinigami {
    private static final String PERSON_TAG = "Person";
    /** Which of the five, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON = SynchedEntityData.defineId(RoyalGuard.class, EntityDataSerializers.BYTE);
    /** Whether an art of its is on its way, for its arm to be up. */
    private static final EntityDataAccessor<Boolean> TELLING = SynchedEntityData.defineId(RoyalGuard.class, EntityDataSerializers.BOOLEAN);
    private static final double HEALTH = 100.0;

    /** The five, with the island each keeps, how big each is next to a player, and its reiryoku. Sent by its place, so append only. */
    public enum Person {
        /** Tenjirō Kirinji, the Hot Spring Demon. */
        KIRINJI(Island.KIRINDEN, 1.05, 6500.0F),
        /** Kirio Hikifune, the Ruler of Grain. */
        HIKIFUNE(Island.GATONDEN, 1.1, 6000.0F),
        /** Ōetsu Nimaiya, the God of the Sword. */
        NIMAIYA(Island.HOODEN, 1.0, 7000.0F),
        /** Senjumaru Shutara, the Great Weaver Guard. */
        SENJUMARU(Island.SENJUMARU, 1.0, 7000.0F),
        /** Ichibē Hyōsube, the Monk Who Calls the Real Name. */
        ICHIBE(Island.ICHIBE, 1.35, 9000.0F);

        private final Island island;
        private final double size;
        private final float reiryoku;

        Person(Island island, double size, float reiryoku) {
            this.island = island;
            this.size = size;
            this.reiryoku = reiryoku;
        }

        public Island island() {
            return island;
        }

        /** Its name in keys and files. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The one of this number, or the first for a number that is nobody's. */
        public static Person of(int number) {
            return Arrays.stream(values()).filter(person -> person.ordinal() == number).findFirst().orElse(KIRINJI);
        }
    }

    /** Set as its goals are, before its own fields would be. */
    private RoyalArts arts;

    public RoyalGuard(EntityType<? extends RoyalGuard> type, Level level) {
        super(type, level, "entity.bleach.royal_guard");
        // What each wears is drawn with its body.
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SparringShinigami.createAttributes().add(Attributes.MAX_HEALTH, HEALTH);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PERSON, (byte) 0);
        builder.define(TELLING, false);
    }

    public Person person() {
        return Person.of(entityData.get(PERSON));
    }

    public void setPerson(Person person) {
        entityData.set(PERSON, (byte) person.ordinal());
        getAttribute(Attributes.SCALE).setBaseValue(person.size);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.bleach.royal_guard." + person().key());
    }

    // ---- What it says ----

    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        return DialogueView.ROYAL;
    }

    /** With a button for what it has to give this visitor, if that is not its palace itself. */
    @Override
    public DialogueView viewFor(Player visitor, SoulData data, long now) {
        return RoyalGifts.viewFor(person(), visitor, data);
    }

    @Override
    public List<NpcAction> unreadyFor(Player visitor, SoulData data, long now) {
        return RoyalGifts.unready(visitor, data);
    }

    /** How it greets this soul, as its words' key ends: a Shinigami of any kind, a Quincy, a Hollow or an Arrancar, or any other. */
    public static String greeting(SoulData visitor) {
        return switch (kindOf(visitor)) {
            case HOLLOW -> "hollow";
            case QUINCY -> "quincy";
            case SHINIGAMI, SUBSTITUTE, STUDENT -> "shinigami";
            default -> "other";
        };
    }

    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        return "screen.bleach.dialogue." + dialogueKey() + "." + greeting(visitor);
    }

    /** What it has to give, or its palace does, for whoever comes, and how the visitor stands with that. */
    @Override
    protected List<Component> notesFor(Player visitor, SoulData data, DialogueView view, long now) {
        return RoyalGifts.notes(person(), visitor, data);
    }

    @Override
    public String dialogueKey() {
        return "royal." + person().key();
    }

    @Override
    protected float soulReiryoku() {
        return person().reiryoku;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        arts = new RoyalArts(this);
        goalSelector.addGoal(1, arts);
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F, 1.0F));
    }

    // ---- Its bouts ----

    /** Crosses blades with this visitor, or says in its dialogue why it does not. */
    void spar(Player visitor, SoulData data) {
        long now = level().getGameTime();
        Bout.Start start = Bout.beginRoyal(visitor, this, now);
        if (start != Bout.Start.STARTED && visitor instanceof ServerPlayer player) {
            BleachNetwork.openDialogue(player, this, viewFor(visitor, data, now), List.of(), unreadyFor(visitor, data, now),
                    List.of(Component.translatable("screen.bleach.dialogue.royal." + start.said()).withStyle(ChatFormatting.YELLOW)));
        }
    }

    /** Begins this art at the soul it fights, as soon as it may; for the tests. */
    public void begin(RoyalArt art) {
        arts.begin(art);
    }

    /** Whether an art of its is on its way. Both sides. */
    public boolean telling() {
        return entityData.get(TELLING);
    }

    void setTelling(boolean telling) {
        entityData.set(TELLING, telling);
    }

    /** It breaks no art off to step to a soul. */
    @Override
    protected boolean busy() {
        return telling();
    }

    @Override
    protected double healthAtRest() {
        return HEALTH;
    }

    // ---- What a summon says of it ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(PERSON_TAG, (byte) person().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPerson(Person.of(tag.getInt(PERSON_TAG)));
    }
}
