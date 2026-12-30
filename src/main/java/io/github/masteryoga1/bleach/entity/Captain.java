package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.CaptainLesson;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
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
 * One of the thirteen who lead the Gotei 13's divisions, in person: {@code /summon bleach:captain ~ ~ ~ {Person:5}} brings
 * the sixth, from 0. Ten are captains; where canon has no captain now, the lieutenant leads. {@code OfficerKeeper} sets
 * each down in the hall of its own division, never saved, but for the First's, on whose dais the Captain-Commander is a
 * {@link DivisionOfficer} still. Each greets a soul by what it is, in its own words. They hand out no places and no posts:
 * the officer beside them does. Asked for a fight, one is met in the training hall ({@link CaptainGame}).
 */
public final class Captain extends SparringShinigami implements StageFighter {
    private static final String PERSON_TAG = "Person";
    /** Which of the thirteen, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(Captain.class, EntityDataSerializers.BYTE);
    /** Whether it is in its Bankai, or fights with all it has. */
    private static final EntityDataAccessor<Boolean> RELEASED =
            SynchedEntityData.defineId(Captain.class, EntityDataSerializers.BOOLEAN);
    private static final double HEALTH = 80.0;
    private static final String WORDS = "screen.bleach.dialogue.captain.";

    /** Set as its goals are, before its own fields would be. */
    private BoutArts<Captain> arts;
    /** The stage it was made to fight on, or null for one in its division's hall, and what it has going on in the fight. */
    @Nullable
    private GameStage stage;
    @Nullable
    private CaptainStyle style;

    /**
     * The thirteen, in the order of the divisions they lead, with how big each is next to a player, its reiryoku, how much
     * stronger than the rest it is in a fight, in health and in blow, the look of its sword and what that is once it has called
     * on all it has, whether it is two, and whether that was a Bankai. Sent and saved by its place, which is its division's too.
     */
    public enum Person {
        /** Genryūsai Shigekuni Yamamoto, the Captain-Commander. */
        YAMAMOTO(0.94, 9000.0F, 1.5, 1.15, 24, 37, false, true),
        /** Soi Fon, who leads the Onmitsukidō too. */
        SOI_FON(0.84, 5000.0F, 0.9, 1.0, 25, 38, false, true),
        /** Izuru Kira, lieutenant of the Third, whose captain left with Aizen. */
        KIRA(0.97, 2800.0F, 0.85, 0.9, 26, 26, false, false),
        /** Retsu Unohana, who heals. */
        UNOHANA(0.9, 6500.0F, 1.15, 1.0, 27, 39, false, true),
        /** Momo Hinamori, lieutenant of the Fifth, whose captain was Aizen. */
        HINAMORI(0.84, 2600.0F, 0.8, 0.9, 28, 28, false, false),
        /** Byakuya Kuchiki, head of his house. */
        BYAKUYA(1.0, 5600.0F, 1.1, 1.05, 29, 40, false, true),
        /** Sajin Komamura, a wolf that stands like a man. */
        KOMAMURA(1.45, 5400.0F, 1.3, 1.1, 30, 41, false, true),
        /** Shunsui Kyōraku, who would sooner nap. */
        KYORAKU(1.07, 6400.0F, 1.15, 1.05, 31, 42, true, true),
        /** Shūhei Hisagi, lieutenant of the Ninth, whose captain left with Aizen. */
        HISAGI(1.01, 3000.0F, 0.9, 0.95, 32, 43, true, true),
        /** Tōshirō Hitsugaya, the youngest of them. */
        HITSUGAYA(0.74, 5000.0F, 1.0, 1.0, 33, 44, false, true),
        /** Kenpachi Zaraki, who never learned his sword's name. */
        ZARAKI(1.12, 7600.0F, 1.35, 1.2, 34, 34, false, false),
        /** Mayuri Kurotsuchi, who heads the research institute. */
        MAYURI(0.97, 4800.0F, 0.95, 0.9, 35, 45, false, true),
        /** Jūshirō Ukitake, who is ill, and kind. */
        UKITAKE(1.04, 6200.0F, 1.05, 0.95, 36, 36, true, false);

        private final double size, health, blow;
        private final float reiryoku;
        private final int sword, last;
        private final boolean two, bankai;

        Person(double size, float reiryoku, double health, double blow, int sword, int last, boolean two, boolean bankai) {
            this.size = size;
            this.reiryoku = reiryoku;
            this.health = health;
            this.blow = blow;
            this.sword = sword;
            this.last = last;
            this.two = two;
            this.bankai = bankai;
        }

        /** Whether it has a Bankai to call on. Zaraki, who has none, takes his eyepatch off, and the rest fight in earnest. */
        public boolean hasBankai() {
            return bankai;
        }

        /** Whether it is the Captain-Commander, who fights only with one that has beaten the rest. */
        public boolean commands() {
            return this == YAMAMOTO;
        }

        /** The division it leads. */
        public Division division() {
            return Division.values()[ordinal()];
        }

        /** Its own post there: the captain's, or the lieutenant's where canon has no captain. */
        public DivisionPosts.Post post() {
            return new DivisionPosts.Post(division(), division().vacant(ShinigamiProgress.Gotei.CAPTAIN)
                    ? ShinigamiProgress.Gotei.LIEUTENANT : ShinigamiProgress.Gotei.CAPTAIN);
        }

        /** Its name in keys and files. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Its name, "Byakuya Kuchiki", without its rank. */
        public Component plainName() {
            return Component.translatable("rank.bleach.gotei.holder." + division().getSerializedName() + "." + post().seat());
        }

        /** The one of this number, or the first for a number that is nobody's. */
        public static Person of(int number) {
            return Arrays.stream(values()).filter(person -> person.ordinal() == number).findFirst().orElse(YAMAMOTO);
        }

        /** Who leads this division. */
        public static Person of(Division division) {
            return values()[division.ordinal()];
        }
    }

    public Captain(EntityType<? extends Captain> type, Level level) {
        super(type, level, "entity.bleach.captain");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SparringShinigami.createAttributes().add(Attributes.MAX_HEALTH, HEALTH);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PERSON, (byte) 0);
        builder.define(RELEASED, false);
    }

    public Person person() {
        return Person.of(entityData.get(PERSON));
    }

    public void setPerson(Person person) {
        entityData.set(PERSON, (byte) person.ordinal());
        getAttribute(Attributes.SCALE).setBaseValue(person.size);
    }

    /** The post whose token it wears, a haori or a badge, as {@link GoteiLook} numbers it. */
    public int goteiLook() {
        return GoteiLook.number(person().post());
    }

    /** "Captain Byakuya Kuchiki", in chat, over its dialogue and in a command's answer, unless it is given another name. */
    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.bleach.captain." + person().key());
    }

    /** It turns to a player near it, with no idle glance about. */
    @Override
    protected void registerGoals() {
        arts = new BoutArts<>(this, () -> CaptainArt.now(this));
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new StandsStill(this, () -> style != null && style.still()));
        goalSelector.addGoal(1, arts);
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    @Override
    protected float soulReiryoku() {
        return person().reiryoku;
    }

    @Override
    protected double healthAtRest() {
        return HEALTH;
    }

    // ---- In a fight in the training hall ----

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
        return BleachConfig.get(BleachConfig.CAPTAIN_SPAR_HEALTH) * person().health;
    }

    @Override
    public double stageBlow() {
        return BleachConfig.get(BleachConfig.CAPTAIN_SPAR_BLOW) * person().blow;
    }

    @Override
    public String stageWords() {
        return CaptainGame.WORDS;
    }

    @Override
    public void stageOver(Player soul, SoulData data, Bout.End how) {
        CaptainGame.over(this, soul, data, how);
    }

    /** Its sword is in its hand, released, from the first. */
    @Override
    public void takeUp(Player soul, double health, double blow) {
        super.takeUp(soul, health, blow);
        style = new CaptainStyle(this);
        draw(person().sword);
    }

    /** It has this in its hand, or in both if it has two. */
    void draw(int look) {
        setItemSlot(EquipmentSlot.MAINHAND, XcutionMember.sword(look));
        setItemSlot(EquipmentSlot.OFFHAND, person().two ? XcutionMember.sword(look) : ItemStack.EMPTY);
    }

    /** Whether it is in its Bankai, or fights with all it has. Both sides. */
    public boolean released() {
        return entityData.get(RELEASED);
    }

    /** It is so from now on, or no more. */
    void setReleased(boolean released) {
        entityData.set(RELEASED, released);
        if (released) {
            draw(person().last);
        }
    }

    @Override
    public void standDown() {
        super.standDown();
        if (style != null) {
            style.end();
        }
        style = null;
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
    }

    /** What it has going on in the fight it is in, or null in none. */
    @Nullable
    public CaptainStyle style() {
        return style;
    }

    /** Begins this art at the soul it fights, as soon as it may; for the tests. */
    public void begin(CaptainArt art) {
        arts.begin(art);
    }

    @Override
    public void tick() {
        super.tick();
        if (style != null && level() instanceof ServerLevel level && fights(foe()) && !beaten()) {
            style.tick(level);
        }
    }

    @Override
    protected boolean busy() {
        return super.busy() || style != null && style.still();
    }

    /** No blow takes it past the point at which it calls on all it has before it has done so. */
    @Override
    public float floor() {
        return style != null && !released() ? getMaxHealth() * CaptainStyle.RELEASES_AT : super.floor();
    }

    @Override
    public void atFloor(DamageSource source) {
        if (style != null && !released()) {
            style.releases();
        } else {
            super.atFloor(source);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (style == null || !fights(source.getEntity()) || invulnerableTime > 10 || !(level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
        if (style.rousing()) {
            return false;
        }
        float before = getHealth();
        boolean struck = super.hurt(source, style.taken(level, source, amount));
        if (struck && style != null) {
            style.struck(source, before - getHealth());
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

    /** Takes this visitor to the hall for a fight, or says in its dialogue why not. */
    void spar(ServerPlayer visitor, SoulData data) {
        spar(this, person(), visitor, data);
    }

    /** The same, asked of this one, who may be the Captain-Commander on his dais. */
    static void spar(ShinigamiNpc asked, Person person, ServerPlayer visitor, SoulData data) {
        long now = visitor.level().getGameTime();
        String lacks = CaptainGame.lacks(data, person);
        Bout.Start start = lacks == null ? CaptainGame.spar(visitor, person, now) : null;
        if (start != Bout.Start.STARTED) {
            BleachNetwork.openDialogue(visitor, asked, asked.viewFor(visitor, data, now), List.of(), asked.unreadyFor(visitor, data, now),
                    List.of(Component.translatable(WORDS + (start == null ? "lacks." + lacks : start.said()), CaptainGame.ofTheTwelve(data), CaptainGame.TWELVE)
                            .withStyle(ChatFormatting.YELLOW)));
        }
    }

    // ---- What it says ----

    @Override
    protected void onDialogueOpened(ServerPlayer visitor) {
        BleachTriggers.SOUL_MILESTONE.get().trigger(visitor, Milestones.CAPTAIN_MET);
    }

    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        return DialogueView.CAPTAIN;
    }

    /**
     * How it greets this soul, as its words' key ends: a Hollow or an Arrancar; a Quincy; one who leads a division itself;
     * one of its own division; any other with a Shinigami's work; or any other soul.
     */
    public String greeting(SoulData visitor) {
        DialogueView kind = kindOf(visitor);
        Division theirs = kind == DialogueView.SHINIGAMI && Gotei.enabled() ? Gotei.division(visitor) : null;
        if (theirs != null) {
            return Gotei.record(visitor).seat() == ShinigamiProgress.Gotei.CAPTAIN ? "captain"
                    : theirs == person().division() ? "own" : "shinigami";
        }
        return switch (kind) {
            case HOLLOW -> "hollow";
            case QUINCY -> "quincy";
            case SHINIGAMI, SUBSTITUTE -> "shinigami";
            default -> "soul";
        };
    }

    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        return WORDS + person().key() + "." + greeting(visitor);
    }

    /** Who it is, and whether this soul has beaten it. */
    @Override
    protected List<Component> notesFor(Player visitor, SoulData data, DialogueView view, long now) {
        return List.of(Component.translatable(WORDS + person().key() + ".about"), teaches(data, person()));
    }

    /** What a soul learns by beating this one, or has learned. */
    static Component teaches(SoulData data, Person person) {
        boolean beaten = CaptainGame.hasBeaten(data, person);
        return Component.translatable(WORDS + (beaten ? "beaten" : "teaches"), CaptainLesson.of(person).does()).withStyle(beaten ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Override
    public String dialogueKey() {
        return "captain." + person().key();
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
