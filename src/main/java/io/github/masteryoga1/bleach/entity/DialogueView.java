package io.github.masteryoga1.bleach.entity;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

/**
 * What an NPC says to a visitor, chosen from the visitor's soul. Each view has its own text,
 * {@code screen.bleach.dialogue.<npc>.<view>}, and the actions in {@link NpcAction} it allows.
 * Sent by ordinal, so new views go last.
 */
public enum DialogueView {
    /** A living Human with no power of their own. */
    LIVING,
    SUBSTITUTE,
    PLUS,
    /** A Rukongai soul not yet at the Academy. */
    SOUL,
    STUDENT,
    SHINIGAMI,
    /** A Hollow or an Arrancar. */
    HOLLOW,
    /** The wounded Shinigami asks a Human who can see her to take her power. */
    OFFER_POWER,
    /** A Shinigami NPC away from its work, the wounded one or one on duty, has nothing to ask of this visitor. */
    RESTING,
    /** A Quincy, whose kind the Shinigami distrust. */
    QUINCY,
    /** The Quincy Elder meets one of his blood for the first time, and offers a first lesson. */
    ELDER_GREETING,
    /** The Elder has a lesson to give today. */
    ELDER_LESSON,
    /** The Elder offers a Quincy of the third tier the Ransōtengai trial. */
    ELDER_TEACH,
    /** The trial is open: the visitor must weave the threads. */
    ELDER_TRIAL,
    /** The visitor's power is sealed, and the Elder can bring it back with an arrow. */
    ELDER_RESTORE,
    /** The Elder has nothing more to give this visitor today. */
    ELDER_IDLE,
    /** The visitor has no Quincy blood. */
    ELDER_STRANGER,
    /** A Hollow or an Arrancar, whom the Elder will not speak with. */
    ELDER_HOLLOW,
    /** The young Quincy Hunter challenges a Shinigami to a contest. */
    HUNTER_CHALLENGE,
    /** The Hunter challenges another Quincy to a contest. */
    HUNTER_RIVALRY,
    /** The Hunter's contest with this visitor is running. */
    HUNTER_CONTEST,
    /** The Hunter has had his contest for this visit. */
    HUNTER_RESTING,
    /** Anyone else, the unaware included, whom the Hunter sends home. */
    HUNTER_PLAIN,
    /** A Hollow or an Arrancar, whom the Hunter warns off. */
    HUNTER_HOLLOW,
    /** The instructor offers to cleanse a Hollow player with his blade. */
    HOLLOW_PURIFY,
    /** A gatekeeper lets this soul pass by the gates' rule: his wicket opens to its hand. */
    KEEPER_OPEN,
    /** A gatekeeper bars this soul, the reason in a note, and says that whoever beats him may pass. */
    KEEPER_BARRED,
    /** A gatekeeper greets a soul holding his gate's pass, which it won from him. */
    KEEPER_WON,
    /** A gatekeeper is beaten and fights no one, from his yield until he is whole. */
    KEEPER_BEATEN,
    /** A gatekeeper fights this soul, which may pass, for its blow, until it leaves his ground. */
    KEEPER_FOE,
    /** A Shinigami on duty tells the soul it came for, which has passed on, to stay near and be sent home, or walk off. */
    HOMEWARD,
    /** The instructor offers a student at every exam's mark its field trial in the Human World, in place of the exams. */
    STUDENT_TRIAL,
    /** Kisuke Urahara greets a living Human who sees nothing of spirits: a customer for sweets. */
    SHOP_STRANGER,
    /** Kisuke Urahara greets a living Human aware of spirits, a Fullbringer among them. */
    SHOP_AWARE,
    /** Kisuke Urahara greets a Plus, its chain still on it. */
    SHOP_PLUS,
    /** Kisuke Urahara greets a soul that has passed on, not enrolled at the Academy. */
    SHOP_SOUL,
    /** Kisuke Urahara greets a student of the Academy. */
    SHOP_STUDENT,
    /** Kisuke Urahara greets a Shinigami, a Substitute among them. */
    SHOP_SHINIGAMI,
    /** Kisuke Urahara greets an awakened Quincy. */
    SHOP_QUINCY,
    /** Kisuke Urahara greets a Hollow. */
    SHOP_HOLLOW,
    /** Kisuke Urahara greets an Arrancar. */
    SHOP_ARRANCAR,
    /** Kisuke Urahara greets a Visored, who has beaten the Hollow inside. */
    SHOP_VISORED,
    /**
     * A division's officer greets one he has nothing to offer. In this view and the ones after it his words are chosen by
     * the soul ({@link DivisionOfficer#speechKey}), not here.
     */
    OFFICER,
    /** A division's officer greets a Shinigami of no division, which may join his. */
    OFFICER_JOIN,
    /** A division's officer greets a member of his own, which may ask him for a bout, or leave. */
    OFFICER_OWN,
    /** A division's officer greets a member of another, which may move to his. */
    OFFICER_OTHER,
    /** The Captain-Commander greets one he has nothing to offer, in words chosen as his officers' are. */
    COMMANDER,
    /** The Captain-Commander greets a member of any division, which may ask him for the captain's test. */
    COMMANDER_TEST,
    /** One of the Royal Guard greets a soul, in words chosen by its kind ({@link RoyalGuard#speechKey}), with nothing to give it now. */
    ROYAL,
    /** Kirio Hikifune greets a soul that may sit down at her table. */
    ROYAL_TABLE,
    /** Ōetsu Nimaiya greets a soul whose zanpakutō he may reforge. */
    ROYAL_FORGE,
    /** Senjumaru Shutara greets a soul in a garb she may weave anew. */
    ROYAL_LOOM,
    /** One of Xcution greets a soul, in words chosen by its kind ({@link XcutionMember#speechKey}). */
    XCUTION,
    /** The same, with a button for a game of Yukio's against it. */
    XCUTION_GAME,
    /** One of the Visored greets a soul, in words chosen by its kind ({@link VisoredMember#speechKey}). */
    VISORED,
    /** The same to one of their own, with a button for a fight. */
    VISORED_SPAR,
    /** One who leads a division greets a soul, in words chosen by its kind ({@link Captain#speechKey}). */
    CAPTAIN,
    /** Tessai greets a soul he does not teach, in words chosen by its kind ({@link Tessai#speechKey}). */
    TESSAI,
    /** Tessai sends a Shinigami off to train: its Kidō is too low for the next of the great spells. */
    TESSAI_WAITS,
    /** Tessai has a task to set for the next of the great spells. */
    TESSAI_TASK,
    /** The visitor is on Tessai's task. */
    TESSAI_UNDERWAY,
    /** The task is done, and Tessai will teach the spell. */
    TESSAI_LEARN,
    /** Tessai has taught the visitor every one of the great spells. */
    TESSAI_MASTERED,
    /** One of Karakura Town greets a soul, in words chosen by its kind ({@link TownFolk#speechKey}), and has nothing to offer it. */
    TOWN,
    /** Isshin Kurosaki, who will treat it. */
    TOWN_DOCTOR,
    /** Yuzu Kurosaki, who will feed it. */
    TOWN_COOK,
    /** Karin Kurosaki, who tells it of the dead about. */
    TOWN_SCOUT,
    /** Tatsuki Arisawa, or Ryūken Ishida to a Quincy, who will train it. */
    TOWN_COACH,
    /** Misato Ochi, who will teach it. */
    TOWN_TEACHER,
    /** Ikumi Unagiya, who pays it to carry parcels. */
    TOWN_BROKER,
    /** Zennosuke Kurumadani, to one who can fight Hollows and may take over his watch. */
    TOWN_GUARD,
    /** Karin, to a soul that can stand up to a Hollow: she also tells it who needs help ({@code TownStories}). */
    TOWN_HELPER,
    /** Grandpa Nagi, who has a rod for it, and the book of all the fish. */
    TOWN_FISHER;

    private static final IntFunction<DialogueView> BY_ID =
            ByIdMap.continuous(DialogueView::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, DialogueView> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, DialogueView::ordinal);

    /** The last part of the view's translation key. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
