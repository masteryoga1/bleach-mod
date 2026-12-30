package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullHollowRecord;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import java.util.ArrayList;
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
 * One of the eight Visored, who were captains and lieutenants once and hold a Hollow down inside them:
 * {@code /summon bleach:visored ~ ~ ~ {Person:3}} brings the fourth, from 0. They hide in one old warehouse
 * ({@code VisoredWarehouse}), saved with it, and greet a soul by what it is. They live among the living in bodies anyone can
 * see, so anyone may talk to them; a soul with a Hollow of its own they tell where it stands and what comes next.
 */
public final class VisoredMember extends SparringShinigami {
    private static final String PERSON_TAG = "Person";
    /** A template's carries this: it takes its UUID from where it stands, so a second set there is refused. */
    private static final String SPOT = "Spot";
    /** Which of the eight, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(VisoredMember.class, EntityDataSerializers.BYTE);
    private static final double HEALTH = 60.0;
    private static final long MINUTE_TICKS = 1200L;
    private static final String WORDS = "screen.bleach.dialogue.visored.";

    /** The eight, with how big each is next to a player, and its reiryoku. Sent and saved by its place, so append only. */
    public enum Person {
        /** Shinji Hirako, who led the Fifth Division, and leads them. */
        SHINJI(0.98, 5000.0F),
        /** Hiyori Sarugaki, lieutenant of the Twelfth, and small, and always angry. */
        HIYORI(0.76, 2900.0F),
        /** Love Aikawa, who led the Seventh, and reads comics. */
        LOVE(1.04, 4200.0F),
        /** Rōjūrō Ōtoribashi, Rose, who led the Third, and loves music. */
        ROSE(1.04, 4200.0F),
        /** Lisa Yadōmaru, lieutenant of the Eighth. */
        LISA(0.92, 3100.0F),
        /** Kensei Muguruma, who led the Ninth, and does the cooking. */
        KENSEI(1.01, 4300.0F),
        /** Mashiro Kuna, his lieutenant, whose mask lasts longer than anyone's. */
        MASHIRO(0.87, 3300.0F),
        /** Hachigen Ushōda, of the Kidō Corps, whose barrier hides them all. */
        HACHIGEN(1.32, 3900.0F);

        private final double size;
        private final float reiryoku;

        Person(double size, float reiryoku) {
            this.size = size;
            this.reiryoku = reiryoku;
        }

        /** Its name in keys and files. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The one of this number, or the first for a number that is nobody's. */
        public static Person of(int number) {
            return Arrays.stream(values()).filter(person -> person.ordinal() == number).findFirst().orElse(SHINJI);
        }
    }

    public VisoredMember(EntityType<? extends VisoredMember> type, Level level) {
        super(type, level, "entity.bleach.visored");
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
        return Component.translatable("entity.bleach.visored." + person().key());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    // ---- What it is ----

    /** A Shinigami's power in a body the living can see, as a Substitute's is, and a Hollow in it that was beaten long ago. */
    @Override
    protected void shapeSoul(SoulData soul) {
        SoulLogic.changeState(soul, SoulState.HUMAN);
        soul.setTier(PowerPath.SHINIGAMI, 1);
        VisoredLogic.setRecord(soul, ShinigamiProgress.Visored.NONE.withRootedAt(0L).withSubduedAt(0L));
    }

    @Override
    protected float soulReiryoku() {
        return person().reiryoku;
    }

    @Override
    protected double healthAtRest() {
        return HEALTH;
    }

    /** Its house's chunk keeps it. */
    @Override
    protected boolean saved() {
        return true;
    }

    // ---- What it says ----

    /** A body among the living: whoever has a soul sees and hears it. */
    @Override
    protected boolean heardBy(SoulData visitor) {
        return true;
    }

    @Override
    protected void onDialogueOpened(ServerPlayer visitor) {
        BleachTriggers.SOUL_MILESTONE.get().trigger(visitor, Milestones.VISORED_MET);
    }

    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        return DialogueView.VISORED;
    }

    /**
     * How it greets this soul, as its words' key ends: a Hollow or an Arrancar; one of their own; one with a Hollow in it that
     * is not beaten yet; a Shinigami of any other kind; a Quincy; or any other.
     */
    public static String greeting(SoulData visitor) {
        DialogueView kind = kindOf(visitor);
        return kind == DialogueView.HOLLOW ? "hollow" : VisoredLogic.isVisored(visitor) ? "visored"
                : ShinigamiLogic.hasShinigamiPower(visitor) && VisoredLogic.isRooted(visitor) ? "rooted" : switch (kind) {
                    case SHINIGAMI, SUBSTITUTE, STUDENT -> "shinigami";
                    case QUINCY -> "quincy";
                    default -> "other";
                };
    }

    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        return "screen.bleach.dialogue." + dialogueKey() + "." + greeting(visitor);
    }

    /** Who it is, and to a soul with a Shinigami's power, how it stands with the Hollow in it. */
    @Override
    protected List<Component> notesFor(Player visitor, SoulData data, DialogueView view, long now) {
        List<Component> notes = new ArrayList<>(List.of(Component.translatable("screen.bleach.dialogue." + dialogueKey() + ".about")));
        if (VisoredLogic.enabled() && ShinigamiLogic.hasShinigamiPower(data) && !greeting(data).equals("hollow")) {
            notes.add(standing(data, now).copy().withStyle(ChatFormatting.AQUA));
        }
        return notes;
    }

    /**
     * Where this soul stands: with no Hollow in it, which a Quincy never takes in; with one to wait for, or to fight; a Visored
     * whose masks have been worn too little; one whose whole Hollow only waits for a bad blow, or for its rest, or for a fight;
     * or one that has beaten that too.
     */
    public static Component standing(SoulData data, long now) {
        String key = WORDS + "stands.";
        if (!VisoredLogic.isRooted(data)) {
            return QuincyLogic.isAwakened(data) ? Component.translatable(key + "quincy")
                    : Component.translatable(key + "empty", (int) Math.ceil(BleachConfig.get(BleachConfig.VISORED_MIN_MAX_REIRYOKU)),
                            VisoredLogic.woundsToRoot(data));
        }
        if (!VisoredLogic.isVisored(data)) {
            return VisoredLogic.duelReady(data, now) ? sitting(key + "ready")
                    : Component.translatable(key + "waiting", minutesTo(VisoredLogic.record(data).duelReadyAt(), now));
        }
        FullHollowRecord full = FullHollow.record(data);
        if (!FullHollow.enabled() || full.won()) {
            return Component.translatable(key + (full.won() && FullHollow.enabled() ? "whole" : "beaten"));
        }
        if (full.stirred()) {
            return FullHollow.duelReady(data, now) ? sitting(key + "whole_ready")
                    : Component.translatable(key + "whole_waiting", minutesTo(full.duelReadyAt(), now));
        }
        return FullHollow.ripe(data) ? Component.translatable(key + "ripe")
                : Component.translatable(key + "masks", FullHollow.minutesWorn(data), FullHollow.ticksNeeded() / MINUTE_TICKS);
    }

    private static Component sitting(String key) {
        return Component.translatable(key, Component.keybind("key.sneak"), Component.keybind("key.use"));
    }

    private static long minutesTo(long at, long now) {
        return Math.max(1L, (at - now + MINUTE_TICKS - 1L) / MINUTE_TICKS);
    }

    @Override
    public String dialogueKey() {
        return "visored." + person().key();
    }

    // ---- What a template or a summon says of it ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(PERSON_TAG, (byte) person().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPerson(Person.of(tag.getInt(PERSON_TAG)));
        if (tag.getBoolean(SPOT)) {
            setUUID(KisukeUrahara.spotId(level(), blockPosition()));
        }
    }
}
