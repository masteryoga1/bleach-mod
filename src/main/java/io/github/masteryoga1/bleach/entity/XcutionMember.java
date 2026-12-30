package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/**
 * One of the seven of Xcution, the gang of Fullbringers: {@code /summon bleach:xcution ~ ~ ~ {Person:3}} brings the fourth, from
 * 0. They live in one house ({@code XcutionHouse}), saved with it, and greet a soul by what it is. Living Humans, not Shinigami:
 * anyone sees them and may talk to them. But they stand at their posts, and will fight, as the kept Shinigami do.
 */
public final class XcutionMember extends SparringShinigami implements StageFighter {
    private static final String PERSON_TAG = "Person";
    /** A template's carries this: it takes its UUID from where it stands, so a second set there is refused. */
    private static final String SPOT = "Spot";
    /** Which of the seven, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(XcutionMember.class, EntityDataSerializers.BYTE);
    /** Whether it wears a Complete Fullbring it has taken from someone. */
    private static final EntityDataAccessor<Boolean> CLAD =
            SynchedEntityData.defineId(XcutionMember.class, EntityDataSerializers.BOOLEAN);
    /** The looks of an Arrancar's blade that are the swords of these two. */
    private static final int CROSS = 16, BOOKMARK = 17;
    private static final double HEALTH = 60.0;

    /** Set as its goals are, before its own fields would be. */
    private BoutArts<XcutionMember> arts;
    private TimePact pact;
    /** The stage it was made to fight on, or null for one of the house, and what its Fullbring does there. */
    @Nullable
    private GameStage stage;
    @Nullable
    private XcutionStyle style;

    /**
     * The seven, with how big each is next to a player, its reiryoku, and how much stronger than the rest it is in a game, in
     * health and in blow. Sent and saved by its place, so append only.
     */
    public enum Person {
        /** Kūgo Ginjō, who leads them, and was the first Substitute Shinigami. */
        GINJO(1.04, 4500.0F, 1.6, 1.3),
        /** Shūkurō Tsukishima, whose bookmark puts him into the past of all it cuts. */
        TSUKISHIMA(1.1, 4000.0F, 1.3, 1.2),
        /** Giriko Kutsuzawa, whose watch sets a time to anything. */
        GIRIKO(1.03, 1600.0F, 1.0, 1.0),
        /** Riruka Dokugamine, who may put all that is cute into her dollhouse. */
        RIRUKA(0.88, 1500.0F, 0.9, 0.9),
        /** Jackie Tristan, whose boots are stronger the dirtier they are. */
        JACKIE(1.0, 1400.0F, 0.85, 1.0),
        /** Yukio Hans Vorarlberna, whose games are real. */
        YUKIO(0.84, 1700.0F, 1.0, 0.9),
        /** Moe Shishigawara, who is lucky, and looks up to Tsukishima. */
        MOE(0.95, 1300.0F, 0.9, 0.9);

        private final double size, health, blow;
        private final float reiryoku;

        Person(double size, float reiryoku, double health, double blow) {
            this.size = size;
            this.reiryoku = reiryoku;
            this.health = health;
            this.blow = blow;
        }

        /** Whether it is one of the two at the heart of Xcution, who play only with one that has beaten the rest. */
        public boolean leads() {
            return this == GINJO || this == TSUKISHIMA;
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
        builder.define(CLAD, false);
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
        arts = new BoutArts<>(this, () -> XcutionArt.of(person()));
        pact = new TimePact(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new StandsStill(this, () -> style != null && style.still()));
        goalSelector.addGoal(1, pact);
        goalSelector.addGoal(1, arts);
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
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

    /** Its house's chunk keeps it, but none that was made for a game. */
    @Override
    protected boolean saved() {
        return stage == null;
    }

    // ---- In Yukio's game ----

    /** It is one made to fight on this stage, and no other's. */
    public void playOn(GameStage stage) {
        this.stage = stage;
    }

    @Nullable
    GameStage stage() {
        return stage;
    }

    @Override
    public void takeUp(Player soul, double health, double blow) {
        super.takeUp(soul, health, blow);
        style = XcutionStyle.of(this);
        if (person().leads()) {
            setItemSlot(EquipmentSlot.MAINHAND, sword(person() == Person.GINJO ? CROSS : BOOKMARK));
        }
    }

    @Override
    public double stageHealth() {
        return BleachConfig.get(BleachConfig.XCUTION_HEALTH) * person().health;
    }

    @Override
    public double stageBlow() {
        return BleachConfig.get(BleachConfig.XCUTION_BLOW) * person().blow;
    }

    @Override
    public String stageWords() {
        return "message.bleach.game.";
    }

    @Override
    public void stageOver(Player soul, SoulData data, Bout.End how) {
        XcutionGame.over(this, soul, data, how);
    }

    /** What the cross on Ginjō's neck, or Tsukishima's bookmark, becomes in a fight: a thing to be seen, and no more. */
    static ItemStack sword(int look) {
        ItemStack sword = new ItemStack(ModItems.ARRANCAR_BLADE.get());
        sword.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(look));
        sword.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return sword;
    }

    /** Whether it wears a Complete Fullbring it has taken. */
    public boolean clad() {
        return entityData.get(CLAD);
    }

    void setClad(boolean clad) {
        entityData.set(CLAD, clad);
    }

    @Override
    public void standDown() {
        super.standDown();
        if (style != null) {
            style.end();
        }
        style = null;
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (style != null && !level().isClientSide()) {
            style.end();
        }
    }

    @Override
    protected boolean busy() {
        return super.busy() || style != null && style.still();
    }

    /** What its Fullbring does in the game it is in, or null in none. */
    @Nullable
    public XcutionStyle style() {
        return style;
    }

    /** Begins this art at the soul it fights, as soon as it may; for the tests. */
    public void begin(XcutionArt art) {
        arts.begin(art);
    }

    /** The same of a pact, being Giriko. */
    public void begin(TimePact.Rule rule) {
        pact.begin(rule);
    }

    @Override
    void artLanded() {
        if (style != null) {
            style.landed();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (style != null && level() instanceof ServerLevel level && foe() instanceof Player foe && fights(foe) && !beaten()) {
            style.tick(level, foe);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        XcutionStyle his = fights(source.getEntity()) ? style : null;
        if (style != null && style.hidden() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean struck = super.hurt(source, his == null ? amount : his.taken(source, amount));
        if (struck && his != null) {
            his.struck();
        }
        return struck;
    }

    @Override
    public Component barName() {
        return style == null ? super.barName() : style.named(super.barName());
    }

    /** One that fights, or fought, on a stage has no time for talk. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return stage != null ? InteractionResult.PASS : super.mobInteract(player, hand);
    }

    /** Has Yukio load the stage of this one's for this visitor, or says in its dialogue why not. */
    void play(ServerPlayer visitor, SoulData data) {
        long now = level().getGameTime();
        String lacks = XcutionGame.lacks(visitor, person());
        Bout.Start start = lacks == null ? XcutionGame.play(visitor, person(), now) : null;
        if (start != Bout.Start.STARTED) {
            BleachNetwork.openDialogue(visitor, this, viewFor(visitor, data, now), List.of(), unreadyFor(visitor, data, now),
                    List.of(Component.translatable("screen.bleach.dialogue.xcution." + (start == null ? "lacks." + lacks : start.said()))
                            .withStyle(ChatFormatting.YELLOW)));
        }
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

    /** One that has a stage in Yukio's game has a button for it. */
    @Override
    public DialogueView viewFor(Player visitor, SoulData data, long now) {
        return GameStage.of(person()) == null ? DialogueView.XCUTION : DialogueView.XCUTION_GAME;
    }

    /** What is lacking for a game it says itself. */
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
        List<Component> notes = new ArrayList<>(List.of(gift));
        if (visitor.getData(SoulAttachments.XCUTION).hasBeaten(person())) {
            notes.add(Component.translatable("screen.bleach.dialogue.xcution.beaten").withStyle(ChatFormatting.GREEN));
        }
        if (person() == Person.GINJO && FullbringLogic.isComplete(data) && !FullbringLogic.isRegained(data)) {
            notes.add(Component.translatable("screen.bleach.dialogue.xcution.ginjo.wants").withStyle(ChatFormatting.GOLD));
        }
        if (greeting(data).equals("fullbring")) {
            notes.add(standing(data));
        }
        return notes;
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
