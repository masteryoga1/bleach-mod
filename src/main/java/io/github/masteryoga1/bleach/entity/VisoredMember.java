package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullHollowRecord;
import io.github.masteryoga1.bleach.soul.MaskLesson;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.VisoredGame;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.VisoredMask;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.Level;

/**
 * One of the eight Visored, who were captains and lieutenants once and hold a Hollow down inside them:
 * {@code /summon bleach:visored ~ ~ ~ {Person:3}} brings the fourth, from 0. They hide in one old warehouse
 * ({@code VisoredWarehouse}), saved with it, and greet a soul by what it is. They live among the living in bodies anyone can
 * see, so anyone may talk to them; a soul with a Hollow of its own they tell where it stands and what comes next. With another
 * Visored they spar on the training ground under it ({@link VisoredGame}), with their swords and their masks.
 */
public final class VisoredMember extends SparringShinigami implements StageFighter {
    private static final String PERSON_TAG = "Person";
    /** A template's carries this: it takes its UUID from where it stands, so a second set there is refused. */
    private static final String SPOT = "Spot";
    /** Which of the eight, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(VisoredMember.class, EntityDataSerializers.BYTE);
    /** Whether it wears its mask. */
    private static final EntityDataAccessor<Boolean> MASKED =
            SynchedEntityData.defineId(VisoredMember.class, EntityDataSerializers.BOOLEAN);
    /** The looks of an Arrancar's blade that are the released swords of six of them: Hachigen and Mashiro bear none. */
    private static final int SAKANADE = 18, KINSHARA = 19, TACHIKAZE = 20, KUBIKIRI_OROCHI = 21, TENGUMARU = 22, HAGURO_TONBO = 23;
    private static final double HEALTH = 60.0;
    private static final long MINUTE_TICKS = 1200L;
    private static final String WORDS = "screen.bleach.dialogue.visored.";

    /** Set as its goals are, before its own fields would be. */
    private BoutArts<VisoredMember> arts;
    /** The stage it was made to fight on, or null for one of the warehouse, and its mask in the fight. */
    @Nullable
    private GameStage stage;
    @Nullable
    private WornMask mask;

    /**
     * The eight, with how big each is next to a player, its reiryoku, how much stronger than the rest it is in a fight, in
     * health and in blow, the shape of its mask, and the look of its sword, or 0. Sent and saved by its place, so append only.
     */
    public enum Person {
        /** Shinji Hirako, who led the Fifth Division, and leads them. */
        SHINJI(0.98, 5000.0F, 1.5, 1.2, VisoredMask.PHARAOH, SAKANADE),
        /** Hiyori Sarugaki, lieutenant of the Twelfth, and small, and always angry. */
        HIYORI(0.76, 2900.0F, 0.85, 1.0, VisoredMask.HORNED, KUBIKIRI_OROCHI),
        /** Love Aikawa, who led the Seventh, and reads comics. */
        LOVE(1.04, 4200.0F, 1.1, 1.1, VisoredMask.ONI, TENGUMARU),
        /** Rōjūrō Ōtoribashi, Rose, who led the Third, and loves music. */
        ROSE(1.04, 4200.0F, 1.05, 1.0, VisoredMask.BEAKED, KINSHARA),
        /** Lisa Yadōmaru, lieutenant of the Eighth. */
        LISA(0.92, 3100.0F, 0.9, 0.95, VisoredMask.LOZENGE, HAGURO_TONBO),
        /** Kensei Muguruma, who led the Ninth, and does the cooking. */
        KENSEI(1.01, 4300.0F, 1.1, 1.1, VisoredMask.GUARD, TACHIKAZE),
        /** Mashiro Kuna, his lieutenant, whose mask lasts longer than anyone's. */
        MASHIRO(0.87, 3300.0F, 0.95, 1.05, VisoredMask.HORNET, 0),
        /** Hachigen Ushōda, of the Kidō Corps, whose barrier hides them all. */
        HACHIGEN(1.32, 3900.0F, 1.15, 0.85, VisoredMask.DEMON, 0);

        private final double size, health, blow;
        private final float reiryoku;
        private final VisoredMask mask;
        private final int sword;

        Person(double size, float reiryoku, double health, double blow, VisoredMask mask, int sword) {
            this.size = size;
            this.reiryoku = reiryoku;
            this.health = health;
            this.blow = blow;
            this.mask = mask;
            this.sword = sword;
        }

        public VisoredMask mask() {
            return mask;
        }

        /** Whether it is the one who leads them, who fights only with one that has beaten the rest. */
        public boolean leads() {
            return this == SHINJI;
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
        builder.define(MASKED, false);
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
        arts = new BoutArts<>(this, () -> VisoredArt.of(person()));
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new StandsStill(this, () -> mask != null && mask.dazed()));
        goalSelector.addGoal(1, arts);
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

    /** Its house's chunk keeps it, but none that was made for a fight. */
    @Override
    protected boolean saved() {
        return stage == null;
    }

    // ---- In a fight on their stage ----

    /** It is one made to fight on this stage. */
    public void playOn(GameStage stage) {
        this.stage = stage;
    }

    @Nullable
    GameStage stage() {
        return stage;
    }

    @Override
    public double stageHealth() {
        return BleachConfig.get(BleachConfig.VISORED_SPAR_HEALTH) * person().health;
    }

    @Override
    public double stageBlow() {
        return BleachConfig.get(BleachConfig.VISORED_SPAR_BLOW) * person().blow;
    }

    @Override
    public String stageWords() {
        return VisoredGame.WORDS;
    }

    @Override
    public void stageOver(Player soul, SoulData data, Bout.End how) {
        VisoredGame.over(this, soul, data, how);
    }

    /** Its sword is in its hand, released, from the first. */
    @Override
    public void takeUp(Player soul, double health, double blow) {
        super.takeUp(soul, health, blow);
        mask = new WornMask(this);
        if (person().sword != 0) {
            setItemSlot(EquipmentSlot.MAINHAND, XcutionMember.sword(person().sword));
        }
    }

    @Override
    public void standDown() {
        super.standDown();
        if (mask != null) {
            mask.off();
        }
        mask = null;
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    /** Whether it wears its mask. Both sides. */
    public boolean masked() {
        return entityData.get(MASKED);
    }

    void setMasked(boolean masked) {
        entityData.set(MASKED, masked);
    }

    /** Its mask in the fight it is in, or null in none. */
    @Nullable
    public WornMask mask() {
        return mask;
    }

    /** Begins this art at the soul it fights, as soon as it may; for the tests. */
    public void begin(VisoredArt art) {
        arts.begin(art);
    }

    @Override
    protected boolean busy() {
        return super.busy() || mask != null && mask.dazed();
    }

    @Override
    public void tick() {
        super.tick();
        if (mask != null && level() instanceof ServerLevel level && fights(foe()) && !beaten()) {
            mask.tick(level);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        WornMask worn = fights(source.getEntity()) ? mask : null;
        if (worn == null || !(level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        if (invulnerableTime <= 10 && worn.wards(level)) {
            return false;
        }
        float before = getHealth();
        boolean struck = super.hurt(source, worn.taken(amount));
        if (struck) {
            worn.struck(level, before - getHealth());
        }
        return struck;
    }

    @Override
    public Component barName() {
        return mask == null ? super.barName() : mask.named(super.barName());
    }

    /** One that fights, or fought, on a stage has no time for talk. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return stage != null ? InteractionResult.PASS : super.mobInteract(player, hand);
    }

    /** Takes this visitor down to the stage for a fight, or says in its dialogue why not. */
    void spar(ServerPlayer visitor, SoulData data) {
        long now = level().getGameTime();
        String lacks = VisoredGame.lacks(data, person());
        Bout.Start start = lacks == null ? VisoredGame.spar(visitor, person(), now) : null;
        if (start != Bout.Start.STARTED) {
            BleachNetwork.openDialogue(visitor, this, viewFor(visitor, data, now), List.of(), unreadyFor(visitor, data, now),
                    List.of(Component.translatable(WORDS + (start == null ? "lacks." + lacks : start.said())).withStyle(ChatFormatting.YELLOW)));
        }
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

    /** To one of their own it has a button for a fight. */
    @Override
    public DialogueView viewFor(Player visitor, SoulData data, long now) {
        return VisoredLogic.isVisored(data) ? DialogueView.VISORED_SPAR : DialogueView.VISORED;
    }

    /** What is lacking for a fight it says itself. */
    @Override
    public List<NpcAction> unreadyFor(Player visitor, SoulData data, long now) {
        return List.of();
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
        if (VisoredGame.hasBeaten(data, person())) {
            notes.add(Component.translatable(WORDS + "beaten", MaskLesson.of(person()).does()).withStyle(ChatFormatting.GREEN));
        } else if (view == DialogueView.VISORED_SPAR) {
            notes.add(Component.translatable(WORDS + "teaches", MaskLesson.of(person()).does()).withStyle(ChatFormatting.GOLD));
        }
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
