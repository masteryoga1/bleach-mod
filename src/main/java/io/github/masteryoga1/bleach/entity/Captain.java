package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * One of the thirteen who lead the Gotei 13's divisions, in person: {@code /summon bleach:captain ~ ~ ~ {Person:5}} brings
 * the sixth, from 0. Ten are captains; where canon has no captain now, the lieutenant leads. {@code OfficerKeeper} sets
 * each down in the hall of its own division, never saved, but for the First's, on whose dais the Captain-Commander is a
 * {@link DivisionOfficer} still. Each greets a soul by what it is, in its own words. They hand out no places and no posts:
 * the officer beside them does.
 */
public final class Captain extends SparringShinigami {
    private static final String PERSON_TAG = "Person";
    /** Which of the thirteen, by its place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(Captain.class, EntityDataSerializers.BYTE);
    private static final double HEALTH = 80.0;
    private static final String WORDS = "screen.bleach.dialogue.captain.";

    /**
     * The thirteen, in the order of the divisions they lead, with how big each is next to a player, and its reiryoku. Sent
     * and saved by its place, which is its division's too.
     */
    public enum Person {
        /** Genryūsai Shigekuni Yamamoto, the Captain-Commander. */
        YAMAMOTO(0.94, 9000.0F),
        /** Soi Fon, who leads the Onmitsukidō too. */
        SOI_FON(0.84, 5000.0F),
        /** Izuru Kira, lieutenant of the Third, whose captain left with Aizen. */
        KIRA(0.97, 2800.0F),
        /** Retsu Unohana, who heals. */
        UNOHANA(0.9, 6500.0F),
        /** Momo Hinamori, lieutenant of the Fifth, whose captain was Aizen. */
        HINAMORI(0.84, 2600.0F),
        /** Byakuya Kuchiki, head of his house. */
        BYAKUYA(1.0, 5600.0F),
        /** Sajin Komamura, a wolf that stands like a man. */
        KOMAMURA(1.45, 5400.0F),
        /** Shunsui Kyōraku, who would sooner nap. */
        KYORAKU(1.07, 6400.0F),
        /** Shūhei Hisagi, lieutenant of the Ninth, whose captain left with Aizen. */
        HISAGI(1.01, 3000.0F),
        /** Tōshirō Hitsugaya, the youngest of them. */
        HITSUGAYA(0.74, 5000.0F),
        /** Kenpachi Zaraki, who never learned his sword's name. */
        ZARAKI(1.12, 7600.0F),
        /** Mayuri Kurotsuchi, who heads the research institute. */
        MAYURI(0.97, 4800.0F),
        /** Jūshirō Ukitake, who is ill, and kind. */
        UKITAKE(1.04, 6200.0F);

        private final double size;
        private final float reiryoku;

        Person(double size, float reiryoku) {
            this.size = size;
            this.reiryoku = reiryoku;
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
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    @Override
    protected float soulReiryoku() {
        return person().reiryoku;
    }

    @Override
    protected double healthAtRest() {
        return HEALTH;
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

    /** Who it is. */
    @Override
    protected List<Component> notesFor(Player visitor, SoulData data, DialogueView view, long now) {
        return List.of(Component.translatable(WORDS + person().key() + ".about"));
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
