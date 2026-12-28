package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.DenreishinkiItem;
import io.github.masteryoga1.bleach.item.SubstituteBadgeItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.DivisionPosts;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Orders;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An officer of one of the Gotei 13's divisions, who has no name but his place: {@code /summon bleach:division_officer ~ ~ ~
 * {Division:6}} brings the Sixth's. Only {@code /kill} and the void harm him, nothing moves him and no creature hunts him,
 * as with {@link KisukeUrahara}. He greets each soul by what it is and tells it of his division, takes a Shinigami into it
 * and lets a member go or spar for a seat, but offers nobody what other Shinigami do, not even Konsō. He is never saved, as a
 * {@link DutyShinigami} is not, and {@code OfficerKeeper} sets one down in each division's hall.
 *
 * <p>He can be set to fight one soul ({@link #takeUp}, {@link #fight}, {@link #standDown}), and what holds him lets go for
 * that one alone: he goes after it with bare blows, and yields at his floor rather than die.
 *
 * <p>{@code {Person:1}} brings Yamamoto, the Captain-Commander, in his haori, whatever the division: the same body, which
 * nothing harms or moves, with a name, a face and words of his own. All he offers is the captain's test ({@link Bout}).
 * {@code {Person:2}} and {@code {Person:3}} bring Shunsui Kyōraku and Jūshirō Ukitake, who watch it and talk to nobody.
 */
public final class DivisionOfficer extends ShinigamiNpc implements BossFloor.Floored {
    private static final String DIVISION_TAG = "Division", PERSON_TAG = "Person";
    private static final float REIRYOKU = 600.0F, HEALTH = 40.0F, BLOW = 2.0F;
    /** In a fight: the share of his health no blow takes him below, and that of a blow's push he withstands. */
    private static final float FLOOR = 0.1F, STEADINESS = 0.2F;
    /** How long the soul he fights may be out of his reach before he steps to it, and how far from it he then lands. */
    private static final int OUT_OF_REACH_TICKS = 60;
    private static final double BESIDE = 1.2;
    /** How far his body turns back a tick towards where he was set, as fast as his head follows it. */
    private static final float SETTLE_DEGREES = 10.0F;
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
    /** The soul he is set to fight, or null, whether he fights it yet, and whether it has beaten him. Server side. */
    @Nullable
    private Player foe;
    private boolean fighting, beaten;
    /** When he last had it in reach, or was held; and where he stood before. */
    private long reachedAt;
    private Vec3 home = Vec3.ZERO;
    private float homeYaw;
    private final BossBar bar = new BossBar(this, "entity.bleach.division_officer", BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.PROGRESS).onlyFor(viewer -> viewer == foe);

    public DivisionOfficer(EntityType<? extends DivisionOfficer> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    /** A Shinigami NPC's, unmoved by a blow or a blast. He can strike too: with no attack damage a mob's blow throws. */
    public static AttributeSupplier.Builder createAttributes() {
        return ShinigamiNpc.createAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, BLOW)
                .add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.FOLLOW_RANGE, 32.0);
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
            return view == DialogueView.COMMANDER_TEST && Gotei.postAbove(data, ShinigamiProgress.Gotei.CAPTAIN)
                    ? List.of(Component.translatable(words("test"))) : List.of();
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

    /** Names who holds this post: a player, else canon's holder, or nobody. Of canon's captains only the First's is in. */
    private Component leader(String title, int seat) {
        DivisionPosts.Post post = new DivisionPosts.Post(division(), seat);
        DivisionPosts.Holder player = Gotei.enabled() && !Gotei.closed(post) ? posts().holder(post) : null;
        Component canon = division().holder(seat);
        return player != null ? Component.translatable(words(title + ".named"), player.name())
                : canon == null ? Component.translatable(words(title + ".none"))
                : Component.translatable(words(title + (seat != ShinigamiProgress.Gotei.CAPTAIN ? ".named"
                : division() == Division.FIRST ? ".in" : ".war")), canon);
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

    /** Never asked, as he performs no Konsō. */
    @Override
    protected boolean sendsOn() {
        return false;
    }

    // ---- His fight ----

    /**
     * Sets him to fight this soul, though not yet: he waits, held as ever, for {@link #fight}. He is whole, with a zanpakutō
     * spirit's health and blow for the soul's strength, and as strong a soul as it is, so that neither's blows are cut.
     */
    public void takeUp(Player soul) {
        takeUp(soul, 1.0, 1.0);
    }

    /** The same, with this many times that health and that blow. */
    public void takeUp(Player soul, double health, double blow) {
        foe = soul;
        fighting = beaten = false;
        home = position();
        homeYaw = getYRot();
        SoulData theirs = SoulLogic.get(soul);
        float reiryoku = theirs.maxReiryoku();
        measure(reiryoku, MaterialisedSpirit.health(reiryoku) * BleachConfig.get(BleachConfig.BOUT_HEALTH) * health,
                MaterialisedSpirit.blow(reiryoku, SoulLogic.zanjutsuMultiplier(theirs))
                        * BleachConfig.get(BleachConfig.BOUT_BLOW) * blow, STEADINESS);
        bar.refresh();
    }

    public void fight() {
        fighting = true;
        reachedAt = level().getGameTime();
    }

    /**
     * It is over: he is back where he stood, whole, himself again and held as before, with nothing of the fight on him.
     * Without one to end it does nothing.
     */
    public void standDown() {
        if (foe == null) {
            return;
        }
        foe = null;
        fighting = false;
        bar.clear();
        if (!isAlive()) {
            return;
        }
        removeAllEffects();
        clearFire();
        setTicksFrozen(0);
        setTarget(null);
        measure(REIRYOKU, HEALTH, BLOW, 1.0);
        getNavigation().stop();
        moveTo(home.x, home.y, home.z, homeYaw, 0.0F);
        // Here, or the last step he had in mind would still turn him from the way he faces.
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
    }

    private void measure(float reiryoku, double health, double blow, double steadiness) {
        SoulData soul = SoulLogic.get(this);
        SoulLogic.initialize(soul);
        SoulLogic.changeState(soul, SoulState.SHINIGAMI);
        soul.setMaxReiryoku(reiryoku);
        soul.setReiryoku(reiryoku);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(blow);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(steadiness);
        setHealth(getMaxHealth());
    }

    /** The soul he is set to fight, from the first, or null. A client's officer is never told of it. */
    @Nullable
    public Player foe() {
        return foe;
    }

    /** Whether he fights this one now: it alone he may harm, and be harmed by. */
    public boolean fights(@Nullable Entity other) {
        return fighting && other == foe;
    }

    public BossBar bar() {
        return bar;
    }

    @Override
    public float floor() {
        return foe == null ? 0.0F : getMaxHealth() * FLOOR;
    }

    /** Beaten, he strikes no more. But he fights on here, unhurt, while his {@link Bout} has him wait for something. */
    @Override
    public void atFloor(DamageSource source) {
        Bout bout = Bout.of(this);
        if (bout == null || bout.yields()) {
            beaten = true;
            setTarget(null);
        }
    }

    public boolean beaten() {
        return beaten;
    }

    @Override
    public void tick() {
        super.tick();
        if (foe != null) {
            bar.tick();
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    /**
     * Set to fight, he talks to nobody. A client knows it once he has a target, and leaves the right click to a shield. Nor
     * does one who came to watch a captain's test.
     */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return foe != null || isAggressive() || person().compareTo(Person.YAMAMOTO) > 0 ? InteractionResult.PASS
                : super.mobInteract(player, hand);
    }

    /** He turns to a player near him, with no idle glance about. The rest is for a fight, as he has a target in no other. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    /**
     * One who has stayed out of his reach three seconds, on a pillar or on air, he comes to by a flash step, and strikes; a
     * Bakudō holds him from it, and the smoke of Sekienton hides the soul from him.
     */
    private void pursue(ServerLevel level) {
        if (getTarget() == null && !beaten) {
            setTarget(foe);
        }
        long now = level.getGameTime();
        // One sent to another world has left, which its own next tick will say.
        if (foe.level() != level || getTarget() != foe || hasEffect(ModEffects.BAKUDO_HELD) || hasEffect(ModEffects.GRITZ)
                || isWithinMeleeAttackRange(foe) && hasLineOfSight(foe)) {
            reachedAt = now;
        } else if (now - reachedAt >= OUT_OF_REACH_TICKS) {
            reachedAt = now;
            Vec3 from = position(), to = beside(level, foe);
            level.playSound(null, from.x, from.y, from.z, SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.5F, 1.6F);
            FlashStep.effects(level, from);
            FlashStep.effects(level, to);
            teleportTo(to.x, to.y, to.z);
            getNavigation().stop();
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(foe);
        }
    }

    /**
     * Where that step ends: of eight points about the soul, from his side round, with room for him, in the open from it and
     * with nothing there that hurts, the first with ground at most a block down, else the first, at the soul's own height,
     * for one that stands on air. With none, as in a cell, on the soul's own spot.
     */
    private Vec3 beside(ServerLevel level, Player soul) {
        Vec3 centre = soul.position(), out = position().subtract(centre).multiply(1.0, 0.0, 1.0), air = null;
        out = out.lengthSqr() < 1.0E-6 ? new Vec3(BESIDE, 0.0, 0.0) : out.normalize().scale(BESIDE);
        for (int eighth = 0; eighth < 8; eighth++) {
            Vec3 at = centre.add(out.yRot(eighth * Mth.PI / 4.0F));
            AABB body = getDimensions(Pose.STANDING).makeBoundingBox(at);
            if (level.noCollision(this, body) && CeroBeam.inTheOpen(level, soul.getEyePosition(), body)
                    && !SafeLanding.isHarmful(level, this, body)) {
                Vec3 ground = SafeLanding.landingSpot(this, level, at);
                if (ground != null && at.y - ground.y <= 1.0) {
                    return ground;
                }
                air = air == null ? at : air;
            }
        }
        return air == null ? centre : air;
    }

    /** With nobody to fight or to look at, his body turns back to where he was set and his head follows it there. */
    @Override
    protected void customServerAiStep() {
        if (fighting && level() instanceof ServerLevel server) {
            pursue(server);
        } else if (!getLookControl().isLookingAtTarget()) {
            yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), SETTLE_DEGREES);
        }
    }

    /** Set down, his body and head face as he does, with no tick. */
    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        super.moveTo(x, y, z, yRot, xRot);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(DIVISION_TAG, (byte) division().number());
        tag.putByte(PERSON_TAG, (byte) person().ordinal());
    }

    /**
     * A summon's data. A number that is no division's, or none at all, is read as the First's, and one that is no person's
     * as nobody's; each is read whole, as a byte of it would make the Sixth's of 262. Data without an "Invulnerable" entry
     * keeps him invulnerable.
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Division named = Division.of(tag.getInt(DIVISION_TAG));
        setDivision(named == null ? Division.FIRST : named);
        int person = tag.getInt(PERSON_TAG);
        setPerson(person > 0 && person < Person.values().length ? Person.values()[person] : Person.NOBODY);
        if (!tag.contains("Invulnerable")) {
            setInvulnerable(true);
        }
    }

    /** Never saved. He still counts as one to save, so that a chunk that unloads takes him with it. */
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return false;
    }

    /**
     * Only {@code /kill}, the void and what comes from the soul he fights reach him: no other blow, a creative player's too,
     * and no fire, fall, blast or art.
     */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isRemoved() || !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && !fights(source.getEntity());
    }

    /** No potion thrown or left in a cloud works on him, whoever threw it. */
    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    /** No creature takes him for a foe, in a fight either: a Hollow or the soul's own wolf could do nothing but crowd it. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    /** But in a fight he never moves: no step, fall, knockback, blast, push or current carries him, though he pushes back. */
    @Override
    public void travel(Vec3 input) {
        // On a client this moves nobody, and only swings his legs as he goes.
        if (fighting || level().isClientSide()) {
            super.travel(input);
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public boolean isPushable() {
        return fighting && super.isPushable();
    }

    /** A boat or a Shulker set down in him takes no room from him, or it would drive him from his post. */
    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** Nothing carries him off: not a boat or a cart, Negación's light or a Caja, nor a portal. */
    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }
}
