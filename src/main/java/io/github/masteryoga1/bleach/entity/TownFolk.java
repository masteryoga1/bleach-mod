package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TownFavours;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * One of those in Karakura Town who have a name, at the post {@code KarakuraFolk} gives them for the time of day: Ichigo's
 * family, his friends and his teacher, and whom else he met there. Each greets a soul by what they can see of it, and most do
 * something for a visitor ({@link TownFavours}). One of them is no living Human, and is of the type only the aware can see.
 */
public final class TownFolk extends Bystander implements DialogueNpc, TownLook.Wearer {
    private static final EntityDataAccessor<Byte> PERSON = SynchedEntityData.defineId(TownFolk.class, EntityDataSerializers.BYTE);

    /**
     * The people, with whether they see spirits, what they offer, and to which kinds of soul they have words of their own. Sent
     * and saved by its place or its key, so append only and never rename. Their looks bear the same names.
     */
    public enum Person {
        /** Isshin Kurosaki, who keeps the clinic, and says less than he knows. */
        ISSHIN(true, DialogueView.TOWN_DOCTOR, "hollow", "shinigami", "quincy"),
        /** Yuzu Kurosaki, who keeps the house. */
        YUZU(false, DialogueView.TOWN_COOK),
        /** Karin Kurosaki, who sees the dead and wishes they would go away. */
        KARIN(true, DialogueView.TOWN_SCOUT, "hollow", "shinigami"),
        /** Tatsuki Arisawa, the second strongest girl in Japan. */
        TATSUKI(false, DialogueView.TOWN_COACH),
        /** Keigo Asano, who is loud. */
        KEIGO(false, DialogueView.TOWN),
        /** Mizuiro Kojima, who is not. */
        MIZUIRO(false, DialogueView.TOWN),
        /** Misato Ochi, the class's teacher. */
        OCHI(false, DialogueView.TOWN_TEACHER),
        /** Ikumi Unagiya of the shop that does any job. */
        IKUMI(false, DialogueView.TOWN_BROKER),
        /** Ryūken Ishida, the hospital's director, who will have nothing to do with Quincies, and is one. */
        RYUKEN(true, DialogueView.TOWN_COACH, "hollow", "shinigami", "quincy"),
        /** Don Kanonji of the ghost show. */
        KANONJI(true, DialogueView.TOWN, "hollow", "shinigami"),
        /** Zennosuke Kurumadani, whom Soul Society sent to guard the town. */
        ZENNOSUKE(true, DialogueView.TOWN_GUARD, "hollow", "shinigami"),
        /** Grandpa Nagi, who fishes in the river for what is no common fish, and shares his rods with all: the mod's own. */
        NAGI(true, DialogueView.TOWN_FISHER);

        private final boolean sees;
        private final DialogueView view;
        private final List<String> words;

        Person(boolean sees, DialogueView view, String... words) {
            this.sees = sees;
            this.view = view;
            this.words = List.of(words);
        }

        /** Whether only the aware see this one: a Shinigami with no gigai. */
        public boolean spirit() {
            return this == ZENNOSUKE;
        }

        /** Whether this one sees that soul at all, a spirit without a body being nothing to most. */
        public boolean notices(SoulData visitor) {
            return sees || !visitor.isSpirit();
        }

        /** Whether this one sees souls that are out of their bodies. */
        public boolean seesSpirits() {
            return sees;
        }

        /** How this one greets that soul, as the words' key ends. */
        public String greeting(SoulData visitor) {
            String kind = sees && HollowPlayerLogic.seenAsHollow(visitor) ? "hollow"
                    : visitor.state() == SoulState.SHINIGAMI || ShinigamiLogic.isSubstitute(visitor) || ShinigamiLogic.isStudent(visitor)
                    ? "shinigami" : visitor.tier(PowerPath.QUINCY) > 0 ? "quincy" : "plain";
            return words.contains(kind) ? kind : "plain";
        }

        /** The greetings this one has words for. */
        public List<String> greetings() {
            return Stream.concat(Stream.of("plain"), words.stream()).toList();
        }

        /** What this one offers that soul: a Hollow nothing, Ryūken Ishida only a Quincy, Zennosuke only one that can fight, and Karin more to such a one. */
        public DialogueView viewFor(SoulData visitor) {
            String greeting = greeting(visitor);
            return greeting.equals("hollow") || this == RYUKEN && !greeting.equals("quincy")
                    || this == ZENNOSUKE && !TownTrouble.fights(visitor) ? DialogueView.TOWN
                    : this == KARIN && TownTrouble.fights(visitor) ? DialogueView.TOWN_HELPER : view;
        }

        public TownLook look() {
            return TownLook.valueOf(name());
        }

        public Component title() {
            return Component.translatable("entity.bleach.karakura." + key());
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The one of this number, or the first for a number that is nobody's. */
        public static Person of(int number) {
            return number >= 0 && number < values().length ? values()[number] : ISSHIN;
        }
    }

    public TownFolk(EntityType<? extends TownFolk> type, Level level) {
        super(type, level);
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
        getAttribute(Attributes.SCALE).setBaseValue(person.look().size());
        setItemSlot(EquipmentSlot.MAINHAND, person == Person.NAGI ? ModItems.SPIRIT_ROD.toStack() : ItemStack.EMPTY);
    }

    @Override
    public TownLook look() {
        return person().look();
    }

    @Override
    protected Component getTypeName() {
        return person().title();
    }

    /** Whoever has a line out looks round at a visitor, but stays turned to the water. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (look().stance() == TownLook.Stance.FISHES) {
                    yBodyRot = getYRot();
                    yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, getMaxHeadYRot());
                } else {
                    super.clientTick();
                }
            }
        };
    }

    // ---- What they say ----

    @Override
    public String dialogueKey() {
        return "karakura." + person().key();
    }

    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        return "screen.bleach.dialogue." + dialogueKey() + "." + person().greeting(visitor);
    }

    private boolean notices(SoulData visitor) {
        return person().notices(visitor) || Festival.allAreSeen(level());
    }

    /** Whoever cannot see a visitor looks through them; a parcel for this one is handed over before a word is said. */
    @Override
    public void asked(ServerPlayer visitor) {
        SoulData soul = SoulLogic.get(visitor);
        if (!notices(soul)) {
            visitor.displayClientMessage(Component.translatable("message.bleach.karakura.unseen", getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        getLookControl().setLookAt(visitor, 30.0F, 30.0F);
        TownFavours.deliver(visitor, person());
        BleachNetwork.openDialogue(visitor, this, person().viewFor(soul), List.of(), TownFavours.unready(visitor, person()),
                TownFavours.notes(visitor, person()));
    }

    /** They look again at what they have for this soul before they do what it pressed. */
    @Override
    public void perform(Player visitor, NpcAction action) {
        if (visitor instanceof ServerPlayer soul && talksTo(soul) && notices(SoulLogic.get(soul))
                && action.allowedIn(person().viewFor(SoulLogic.get(soul)))) {
            TownFavours.ask(soul, person(), action);
        }
    }
}
