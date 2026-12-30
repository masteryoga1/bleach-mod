package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * One of the seven of Xcution, the gang of Fullbringers: {@code /summon bleach:xcution ~ ~ ~ {Person:3}} brings the fourth, from
 * 0. They live in one house ({@code XcutionHouse}), saved with it, and greet a soul by what it is. Living Humans, not Shinigami:
 * anyone sees them and may talk to them. But they stand at their posts, and will fight, as the kept Shinigami do.
 */
public final class XcutionMember extends SparringShinigami {
    private static final String PERSON_TAG = "Person";
    /** A template's carries this: it takes its UUID from where it stands, so a second set there is refused. */
    private static final String SPOT = "Spot";
    /** Which of the seven, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(XcutionMember.class, EntityDataSerializers.BYTE);
    private static final double HEALTH = 60.0;

    /** The seven, with how big each is next to a player, and its reiryoku. Sent and saved by its place, so append only. */
    public enum Person {
        /** Kūgo Ginjō, who leads them, and was the first Substitute Shinigami. */
        GINJO(1.04, 4500.0F),
        /** Shūkurō Tsukishima, whose bookmark puts him into the past of all it cuts. */
        TSUKISHIMA(1.1, 4000.0F),
        /** Giriko Kutsuzawa, whose watch sets a time to anything. */
        GIRIKO(1.03, 1600.0F),
        /** Riruka Dokugamine, who may put all that is cute into her dollhouse. */
        RIRUKA(0.88, 1500.0F),
        /** Jackie Tristan, whose boots are stronger the dirtier they are. */
        JACKIE(1.0, 1400.0F),
        /** Yukio Hans Vorarlberna, whose games are real. */
        YUKIO(0.84, 1700.0F),
        /** Moe Shishigawara, who is lucky, and looks up to Tsukishima. */
        MOE(0.95, 1300.0F);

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
            return Arrays.stream(values()).filter(person -> person.ordinal() == number).findFirst().orElse(GINJO);
        }
    }

    public XcutionMember(EntityType<? extends XcutionMember> type, Level level) {
        super(type, level, "entity.bleach.xcution");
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
        return Component.translatable("entity.bleach.xcution." + person().key());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    // ---- What it is ----

    /** A living Human in Complete Fullbring. */
    @Override
    protected void shapeSoul(SoulData soul) {
        SoulLogic.changeState(soul, SoulState.HUMAN);
        soul.setFullbring(new FullbringProgress(true));
        soul.setTier(PowerPath.FULLBRING, FullbringLogic.COMPLETE);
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

    /** A living body: whoever has a soul sees and hears it. */
    @Override
    protected boolean heardBy(SoulData visitor) {
        return true;
    }

    @Override
    protected void onDialogueOpened(ServerPlayer visitor) {
        BleachTriggers.SOUL_MILESTONE.get().trigger(visitor, Milestones.XCUTION);
    }

    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        return DialogueView.XCUTION;
    }

    /** Nothing here is lacking yet, as they have nothing to give or to fight for. */
    @Override
    public List<NpcAction> unreadyFor(Player visitor, SoulData data, long now) {
        return List.of();
    }

    /**
     * How it greets this soul, as its words' key ends: a Hollow or an Arrancar; one of their own, a living soul born with
     * Fullbring; a Shinigami of any kind; a Quincy; or any other.
     */
    public static String greeting(SoulData visitor) {
        DialogueView kind = kindOf(visitor);
        return kind == DialogueView.HOLLOW ? "hollow" : FullbringLogic.canBond(visitor) ? "fullbring" : switch (kind) {
            case SHINIGAMI, SUBSTITUTE, STUDENT -> "shinigami";
            case QUINCY -> "quincy";
            default -> "other";
        };
    }

    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        return "screen.bleach.dialogue." + dialogueKey() + "." + greeting(visitor);
    }

    /** What its Fullbring does, and to one of their own, how far along that one is. */
    @Override
    protected List<Component> notesFor(Player visitor, SoulData data, DialogueView view, long now) {
        Component gift = Component.translatable("screen.bleach.dialogue." + dialogueKey() + ".gift");
        return greeting(data).equals("fullbring") ? List.of(gift, standing(data)) : List.of(gift);
    }

    /** Where this Fullbringer stands: its Fullbring asleep, part of the way to Complete Fullbring, or there. */
    private static Component standing(SoulData data) {
        String key = "screen.bleach.dialogue.xcution.stands.";
        Component said = !FullbringLogic.isAwakened(data) ? Component.translatable(key + "asleep", FullbringLogic.bondMinutes())
                : FullbringLogic.isComplete(data) ? Component.translatable(key + "complete")
                : Component.translatable(key + "awake",
                        Math.min(99, 100 * data.fullbring().mastery() / Math.max(1, FullbringLogic.completeMastery())));
        return said.copy().withStyle(ChatFormatting.AQUA);
    }

    @Override
    public String dialogueKey() {
        return "xcution." + person().key();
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
