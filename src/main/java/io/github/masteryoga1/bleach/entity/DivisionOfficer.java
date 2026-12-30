package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.item.DenreishinkiItem;
import io.github.masteryoga1.bleach.item.SubstituteBadgeItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * An officer of one of the Gotei 13's divisions, who has no name but his place: {@code /summon bleach:division_officer ~ ~ ~
 * {Division:6}} brings the Sixth's. Only {@code /kill} and the void harm him, nothing moves him and no creature hunts him,
 * as with {@link KisukeUrahara}. He greets each soul by what it is and tells it of his division, takes a Shinigami into it
 * and lets a member go or spar for a seat, but offers nobody what other Shinigami do, not even Konsō. He is never saved, as a
 * {@link DutyShinigami} is not, and {@code OfficerKeeper} sets one down in each division's hall.
 *
 * <p>He can be set to fight one soul in a {@link Bout}, with bare blows.
 *
 * <p>{@code {Person:1}} brings Yamamoto, the Captain-Commander, in his haori, whatever the division: the same body, which
 * nothing harms or moves, with a name, a face and words of his own. All he offers is the captain's test ({@link Bout}).
 * {@code {Person:2}} and {@code {Person:3}} bring Shunsui Kyōraku and Jūshirō Ukitake, who watch it and talk to nobody.
 */
public final class DivisionOfficer extends SparringShinigami {
    private static final String DIVISION_TAG = "Division", PERSON_TAG = "Person";
    private static final float REIRYOKU = 600.0F, HEALTH = 40.0F;
    /** A second asking sooner than this is the same press of a hurried hand. */
    private static final int ASK_AGAIN_TICKS = 20;
    /** His division's number, 1 to 13. */
    private static final EntityDataAccessor<Byte> DIVISION =
            SynchedEntityData.defineId(DivisionOfficer.class, EntityDataSerializers.BYTE);
    /** Who he is, by his place in {@link Person}. */
    private static final EntityDataAccessor<Byte> PERSON =
            SynchedEntityData.defineId(DivisionOfficer.class, EntityDataSerializers.BYTE);

    /** Who an officer is: nobody with a name, or a captain of canon's in person. Sent by its place here, so append only. */
    public enum Person {
        NOBODY(null), YAMAMOTO(Division.FIRST), KYORAKU(Division.EIGHTH), UKITAKE(Division.THIRTEENTH);

        /** The division he is captain of, or null for nobody's. */
        @Nullable
        private final Division division;

        Person(@Nullable Division division) {
            this.division = division;
        }
    }

    /**
     * Who has asked him, in the talk they have now, for what cannot be had back, and when: to leave his division, or to give
     * up a post for a place in it. He does it for one who asks a second time.
     */
    private final Map<UUID, Long> asked = new HashMap<>();

    public DivisionOfficer(EntityType<? extends DivisionOfficer> type, Level level) {
        super(type, level, "entity.bleach.division_officer");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SparringShinigami.createAttributes().add(Attributes.MAX_HEALTH, HEALTH);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DIVISION, (byte) 1);
        builder.define(PERSON, (byte) 0);
    }

    public Division division() {
        return Division.of(entityData.get(DIVISION));
    }

    public void setDivision(Division division) {
        entityData.set(DIVISION, (byte) division.number());
    }

    public Person person() {
        return Person.values()[entityData.get(PERSON)];
    }

    /** Makes him this person, and so of his division. Nobody in particular stays in the one he has. */
    public void setPerson(Person person) {
        entityData.set(PERSON, (byte) person.ordinal());
        if (person.division != null) {
            setDivision(person.division);
        }
    }

    /** The post whose token he wears, as {@link GoteiLook} numbers it: a captain's for one with a name, else none, 0. */
    public int goteiLook() {
        return person() == Person.NOBODY ? 0
                : GoteiLook.number(new DivisionPosts.Post(division(), ShinigamiProgress.Gotei.CAPTAIN));
    }

    /**
     * "Officer of the Sixth Division", or "Captain-Commander Yamamoto", in chat, over his dialogue and in a command's
     * answer, unless he is given another name.
     */
    @Override
    protected Component getTypeName() {
        String name = person() == Person.NOBODY ? "of" : person().name().toLowerCase(Locale.ROOT);
        return Component.translatable("entity.bleach.division_officer." + name, division().displayName());
    }

    /**
     * Only views of his own, as any other Shinigami's would put its own buttons under his words. One that may serve is
     * offered his division, or a bout and a way out, and by the Captain-Commander, if it is in a division, his test. Everyone
     * else is offered nothing, a member too whose power is lent away or whose Hollow has its body.
     */
    @Override
    public DialogueView viewFor(SoulData visitor, long now) {
        boolean serves = Gotei.enabled() && Gotei.mayServe(visitor, now);
        Division theirs = Gotei.division(visitor);
        if (person() != Person.NOBODY) {
            return serves && theirs != null ? DialogueView.COMMANDER_TEST : DialogueView.COMMANDER;
        }
        if (!serves) {
            return DialogueView.OFFICER;
        }
        return theirs == null ? DialogueView.OFFICER_JOIN
                : theirs == division() ? DialogueView.OFFICER_OWN : DialogueView.OFFICER_OTHER;
    }

    /**
     * How he greets this soul, as his words' key ends: by what it is, or, a Shinigami in a division while the server keeps
     * ranks, by whether that division is his "own", where he knows a "third" seat, or some "other". The Captain-Commander
     * looks first at what sets a Shinigami apart ({@link #apart}).
     */
    public String greeting(SoulData visitor) {
        DialogueView kind = kindOf(visitor);
        Division theirs = kind == DialogueView.SHINIGAMI && Gotei.enabled() ? Gotei.division(visitor) : null;
        String apart = person() == Person.NOBODY || kind != DialogueView.SHINIGAMI ? null : apart(visitor, theirs);
        return apart != null ? apart : theirs == null ? kind.key() : theirs != division() ? "other"
                : person() == Person.NOBODY && Gotei.record(visitor).seat() == ShinigamiProgress.Gotei.THIRD_SEAT
                ? "third" : "own";
    }

    /**
     * What sets this Shinigami apart from the rest for the Captain-Commander, or null for nothing: that it is a "captain", a
     * "visored", or a "senior", one of the two ranks next to a captain's with no Bankai.
     */
    @Nullable
    private static String apart(SoulData visitor, @Nullable Division theirs) {
        int seat = theirs == null ? 0 : Gotei.record(visitor).seat();
        return seat == ShinigamiProgress.Gotei.CAPTAIN ? "captain" : VisoredLogic.isVisored(visitor) ? "visored"
                : (seat == ShinigamiProgress.Gotei.LIEUTENANT || seat == ShinigamiProgress.Gotei.THIRD_SEAT)
                && !visitor.zanpakuto().bankai().achieved() ? "senior" : null;
    }

    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        return words(greeting(visitor));
    }

    /** The lang key of these of his words. */
    private String words(String last) {
        return "screen.bleach.dialogue." + dialogueKey() + "." + last;
    }

    /**
     * What his division does, who leads it, and how the visitor stands with it, or to a Substitute, from the Thirteenth's,
     * how it stands with its badge: as many as a dialogue holds. A Hollow or an
     * Arrancar is told none of it. The Captain-Commander tells whom it is for what his test asks, and nothing else.
     */
    @Override
    protected List<Component> notesFor(Player visitor, SoulData data, DialogueView view, long now) {
        if (person() != Person.NOBODY || commonView(data) == DialogueView.HOLLOW) {
            List<Component> notes = new ArrayList<>();
            if (view == DialogueView.COMMANDER_TEST && Gotei.vouchedFor(data)) {
                notes.add(Component.translatable(words("test.vouched")));
            } else if (view == DialogueView.COMMANDER_TEST && Gotei.postAbove(data, ShinigamiProgress.Gotei.CAPTAIN)) {
                notes.add(Component.translatable(words("test")));
            }
            if (person() != Person.NOBODY && commonView(data) != DialogueView.HOLLOW && CaptainGame.lacks(data, Captain.Person.YAMAMOTO) == null) {
                notes.add(Captain.teaches(data, Captain.Person.YAMAMOTO));
            }
            return notes;
        }
        List<Component> notes = new ArrayList<>(List.of(
                Component.translatable(words("duty." + division().getSerializedName())),
                leader("captain", ShinigamiProgress.Gotei.CAPTAIN),
                leader("lieutenant", ShinigamiProgress.Gotei.LIEUTENANT)));
        String standing = standing(visitor, data, view, now);
        Component badge = givesBadges() ? SubstituteBadgeItem.note(data) : null;
        if (standing != null) {
            notes.add(Component.translatable(words(standing)));
        } else if (badge != null) {
            notes.add(badge);
        }
        return notes;
    }

    /**
     * Names who holds this post: a player, else canon's holder, or nobody. Canon's captains are in, and where there is none
     * the lieutenant leads ({@link Captain}).
     */
    private Component leader(String title, int seat) {
        DivisionPosts.Post post = new DivisionPosts.Post(division(), seat);
        DivisionPosts.Holder player = Gotei.enabled() && !Gotei.closed(post) ? posts().holder(post) : null;
        Component canon = division().holder(seat);
        return player != null ? Component.translatable(words(title + ".named"), player.name())
                : canon == null ? Component.translatable(words(title + ".none"))
                : Component.translatable(words(title + (seat == Captain.Person.of(division()).post().seat() ? ".in" : ".named")), canon);
    }

    /**
     * How a Shinigami stands with his division, as the words' key ends: why he offers it nothing now, what it would come as,
     * that the post it holds in his own lies open to another ({@link DivisionPosts#open}), or, for his Third Seat, what the
     * lieutenant's bout asks of it. Null for nothing to say.
     */
    @Nullable
    private String standing(Player visitor, SoulData data, DialogueView view, long now) {
        if (!Gotei.enabled() || Gotei.outsider(data) != null) {
            return null;
        }
        return switch (view) {
            case OFFICER_JOIN -> "join";
            case OFFICER_OTHER -> Gotei.isPost(Gotei.record(data).seat()) ? "move.post" : "move";
            case OFFICER_OWN -> {
                DivisionPosts.Post held = posts().postOf(visitor.getUUID());
                yield held != null && posts().open(held, BossLedger.now(level().getServer())) ? "open"
                        : !Gotei.postAbove(data, ShinigamiProgress.Gotei.LIEUTENANT) ? null
                        : division() == Division.ELEVENTH ? "badge.eleventh" : "badge";
            }
            default -> ShinigamiLogic.isPowerLent(data, now) ? "lent" : "held";
        };
    }

    private DivisionPosts posts() {
        return DivisionPosts.get(level().getServer());
    }

    /** Whether he is the one who gives Substitutes their badges: an officer of the Thirteenth, Jūshirō Ukitake's. */
    private boolean givesBadges() {
        return person() == Person.NOBODY && division() == Division.THIRTEENTH;
    }

    /**
     * Each talk begins anew: what this visitor asked him in the last one no longer counts. A member without a Denreishinki,
     * which its orders come on, is handed one, and by the Thirteenth's a Substitute the badge it has earned. One of the First
     * may have come to him with word.
     */
    @Override
    protected void onDialogueOpened(ServerPlayer visitor) {
        asked.remove(visitor.getUUID());
        if (Gotei.enabled() && Gotei.division(SoulLogic.get(visitor)) != null) {
            DenreishinkiItem.giveIfMissing(visitor);
        }
        if (givesBadges()) {
            SubstituteBadgeItem.giveIfEarned(visitor);
        }
        Orders.spoken(visitor, division());
    }

    /**
     * Takes a soul that asks for it into his division. A member of another that moved too lately he tells how long is left,
     * and one whose post would stay behind he asks whether it means it, and takes in when it asks again. He says both in his
     * dialogue, opened again.
     */
    void takeIn(Player visitor, SoulData data) {
        long now = BossLedger.now(level().getServer());
        Division theirs = Gotei.division(data);
        if (theirs == null) {
            Gotei.join(visitor, data, posts(), division(), now);
            DenreishinkiItem.giveIfMissing(visitor);
            return;
        }
        long day = KidoLogic.lessonDay(level().getGameTime(), level().getDayTime());
        long wait = Gotei.moveWait(data, day);
        int seat = Gotei.record(data).seat();
        if (wait > 0L) {
            say(visitor, DialogueView.OFFICER_OTHER, "wait", wait);
        } else if (Gotei.isPost(seat) && !asksAgain(visitor, now)) {
            say(visitor, DialogueView.OFFICER_OTHER, "sure.move", Gotei.label(theirs, seat));
        } else {
            Gotei.move(visitor, data, posts(), division(), day, now);
        }
    }

    /** Lets a member of his go when it asks a second time. The first he answers, in his dialogue, with what it would lose. */
    void letGo(Player visitor, SoulData data) {
        if (asksAgain(visitor, BossLedger.now(level().getServer()))) {
            Gotei.resign(visitor, data, posts());
        } else {
            say(visitor, DialogueView.OFFICER_OWN, "sure.leave", Gotei.seatName(Gotei.record(data).seat()));
        }
    }

    /**
     * Crosses blades with a member of his for the seat above its own, or as the Captain-Commander with any division's for its
     * captaincy, or says in his dialogue why he does not, naming who has the post if that is why, also to one that has left
     * his division since he offered it. To one who asks for what the other of the two gives he says nothing.
     */
    void crossBlades(Player visitor, boolean test) {
        if (person() != (test ? Person.YAMAMOTO : Person.NOBODY)) {
            return;
        }
        long now = level().getGameTime();
        SoulData data = SoulLogic.get(visitor);
        Bout.Start start = Bout.beginForSeat(visitor, this, KidoLogic.lessonDay(now, level().getDayTime()), now);
        if (start != Bout.Start.STARTED) {
            DivisionPosts.Post post = test ? new DivisionPosts.Post(Gotei.division(data), ShinigamiProgress.Gotei.CAPTAIN)
                    : new DivisionPosts.Post(division(), ShinigamiProgress.Gotei.LIEUTENANT);
            say(visitor, viewFor(data, now), start.said(), start == Bout.Start.CANON ? post.division().holder(post.seat())
                    : start == Bout.Start.HELD ? posts().holder(post).name() : Orders.leftForBout(data));
        }
    }

    /** Takes this visitor to the training hall to fight the Captain-Commander, or has him say why not. */
    void spar(ServerPlayer visitor, SoulData data) {
        if (person() == Person.YAMAMOTO) {
            Captain.spar(this, Captain.Person.YAMAMOTO, visitor, data);
        }
    }

    /** Whether this visitor asks him a second time for what cannot be had back; a first time is noted. */
    private boolean asksAgain(Player visitor, long now) {
        Long first = asked.putIfAbsent(visitor.getUUID(), now);
        if (first == null || now - first < ASK_AGAIN_TICKS) {
            return false;
        }
        asked.remove(visitor.getUUID());
        return true;
    }

    /** Opens his dialogue again for a real player with this answer under his greeting, and the same buttons. */
    private void say(Player visitor, DialogueView view, String last, Object about) {
        if (visitor instanceof ServerPlayer player) {
            BleachNetwork.openDialogue(player, this, view, List.of(), List.of(),
                    List.of(Component.translatable(words(last), about).withStyle(ChatFormatting.YELLOW)));
        }
    }

    @Override
    public String dialogueKey() {
        return person() == Person.NOBODY ? "officer" : "commander";
    }

    @Override
    protected float soulReiryoku() {
        return REIRYOKU;
    }

    @Override
    protected double healthAtRest() {
        return HEALTH;
    }

    // ---- His fight ----

    /** One who came to watch a captain's test talks to nobody either. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return person().compareTo(Person.YAMAMOTO) > 0 ? InteractionResult.PASS : super.mobInteract(player, hand);
    }

    /** He turns to a player near him, with no idle glance about. The rest is for a fight, as he has a target in no other. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(DIVISION_TAG, (byte) division().number());
        tag.putByte(PERSON_TAG, (byte) person().ordinal());
    }

    /**
     * A summon's data. A number that is no division's, or none at all, is read as the First's, and one that is no person's
     * as nobody's; each is read whole, as a byte of it would make the Sixth's of 262.
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Division named = Division.of(tag.getInt(DIVISION_TAG));
        setDivision(named == null ? Division.FIRST : named);
        int person = tag.getInt(PERSON_TAG);
        setPerson(person > 0 && person < Person.values().length ? Person.values()[person] : Person.NOBODY);
    }
}
