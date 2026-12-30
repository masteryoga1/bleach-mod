package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Coyote Starrk, the Primera Espada: the last of the ten rows, so that no seat is left open. He keeps his post on a bed among
 * ribs of bone, outside the dome.
 *
 * <p>He begins nothing. He hunts only those whose own blows took something of him ({@link #hunts}), and every art of his
 * strikes only whom he hunts, so nothing of his harms who stands by. One leaves them as it dies, goes or steps off his ground
 * and, he being sealed, once {@code starrk_let_be_seconds} pass with no blow of its own landed, whatever the rest of them do;
 * a creature, by the frame's rule, 5 seconds after its own, or once anybody else's lands. The harm it did stays the frame's
 * to count, so his fall credits one he let be. With a bed and nobody to fight he sleeps ({@link BedGoal}) and mends, till a
 * blow takes something of him. {@link Lilynette} is with him, and greets for him.
 *
 * <p>Released, at half his health, his two pistols are she, and speak as she did. No soul that struck him is let be then till
 * it dies or goes, and none stays near him ({@link #stepsAway}). By turns with his Cero he sends a great many small ones over
 * his ground and back ({@link MetralletaGoal}), or calls his pack ({@link PackGoal}), which leaves his hands empty
 * ({@link #handsEmpty}); and late in the fight he does both at once. Left alone, he goes back to bed. Beaten, {@link #falls}.
 */
public class Starrk extends NamedEspada implements PackMaster {
    /** What he does, synced so a client may draw it: up, asleep, or asleep but for one eye; both pistols level, his left or
     * his right to fire; as his release holds him, his hands empty till she is his pistols; or both along his Cero
     * Metralleta, from its first light to its last line, and then lowered, still held by it. Any other reads as up. */
    public static final byte UP = 0, ASLEEP = 1, PEEKS = 2, AIMS_LEFT = 3, AIMS_RIGHT = 4, JOINS = 5, SWEEPS = 6, LOWERS = 7;
    /** His pistols at his hips, his hands thrown up as he calls his pack, then low and open while it runs, and then on his
     * pistols and up with them; and a Cero Metralleta of his right one, his left hand thrown up for wolves meanwhile. */
    public static final byte CALLS = 8, SPREADS = 9, DRAWS = 10, ONE_GUN = 11, SITS = 12; // Beaten, where he fell.
    /** In ticks: his Cero's lock, the sleep that mends all of him, and how long one eye is open; and how long Lilynette is
     * down before a Cero of his begins, and stays so past his last asking, which is every other tick. */
    private static final int LOCK_TICKS = 8, MEND_TICKS = 200, PEEK_TICKS = 30, DUCK_TICKS = 10, STAY_TICKS = 4;
    /** How long he draws, in ticks: his pistols are in his hands for the second half. */
    private static final int DRAW_TICKS = 40;
    /** The last ticks of his release's hold, in which the motes she has turned to run to his hands. */
    private static final int RUN_TICKS = 24;
    /** How long she stands beside him, in ticks, he beaten: his light, by its own config, holds him for 110. */
    private static final int LAST_TICKS = 64;
    /** In blocks: how near him a foe is too near, how far off he steps from it, and at least how far, and from how near blows
     * end his Cero Metralleta; and how far aside of straight he tries that step, in turn, in radians. */
    private static final double NEAR = 3.5, AWAY = 9.0, LEAST = 5.0, HAND = 4.0;
    private static final List<Float> TURNS = List.of(0.0F, 0.8F, -0.8F, 1.5F, -1.5F);
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Starrk.class, EntityDataSerializers.BYTE);
    /** The cuts of his uniform, sealed and released. Declared before his row, which reads them. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("starrk_uniform")),
            COAT = new ArmorMaterial.Layer(BleachMod.id("starrk_uniform"), "_released", false);
    /**
     * His row: the first seat; an Adjuchas risen, as the row must name one, though no account says what Hollow he was; the
     * most reiryoku of the ten; no hole drawn, and his number only released; one release, at half, his share of health in it
     * the config's ({@link #healthShare}); and a Privaron Espada's numbers.
     */
    public static final Row ROW = new Row(1, HollowTier.ADJUCHAS, 3_000.0F, BleachConfig.STARRK_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.BLUE, EspadaGround.STARRK,
            new Look(-1, null, UNIFORM, COAT, "los_lobos", 0x3E7FD6, 11, 1), List.of(RELEASE_SHARE), 0.55F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** Whom alone he fights: those who struck him, and the game time each last did. Like his bed, never saved. */
    private final Map<LivingEntity, Long> struck = new HashMap<>();
    @Nullable
    private Vec3 bed;
    @Nullable
    private Lilynette lilynette;
    /** Which of her calls she has said in this fight in words, as well as by her note. */
    private final Set<String> warned = new HashSet<>();
    /** The game time his open eye shuts again. */
    private long peeksTill;
    /** How far over on his back he is drawn, 0 to 1, a tick ago and now. */
    private float wasLaid, laid;
    /** The game time his release's hold is over, and she his pistols; and whether the left one is the next to fire. */
    private long joined;
    private boolean leftNext;
    /** Released: till when, in game time, she is with him. */
    private long hersTill;
    /** Released: who of the fight is too near him, and since when; and for how many seconds he has been left alone. */
    private final Map<LivingEntity, Long> near = new HashMap<>();
    private int alone;
    /** The blows landed from near him since his Cero Metralleta last began. */
    private int fromNear;
    /** When a wolf of his pack may next crouch at each soul, in game time. */
    private final Map<LivingEntity, Long> crouches = new HashMap<>();
    /** The wolves he sent last; and, from one hand, till when in game time they may run: a call's do while it holds. */
    List<PackWolf> pack = List.of();
    long packTill;
    /** For how many ticks he has drawn, each side by its own count. */
    private int drawing;

    public Starrk(EntityType<? extends Starrk> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, UP);
    }

    /** His feet released before the kind's blade, at its priority, so that he has neither its walk nor its blow then; and his
     * Cero Metralleta after the kind's Cero, at its own, so that where both may begin the Cero does. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new GunmanGoal(this));
        super.registerGoals();
        goalSelector.addGoal(1, new MetralletaGoal(this));
        goalSelector.addGoal(1, new PackGoal(this)); // Behind both.
        goalSelector.addGoal(4, new BedGoal(this));
    }

    public byte act() {
        return entityData.get(DATA_ACT);
    }

    void setAct(byte act) {
        entityData.set(DATA_ACT, act);
    }

    /** One eye open or none. */
    public boolean asleep() {
        return act() == ASLEEP || act() == PEEKS;
    }

    public float laid(float partialTick) {
        return Mth.lerp(partialTick, wasLaid, laid);
    }

    /** The frame's answer, and only one who struck him. */
    @Override
    public boolean hunts(LivingEntity target) {
        return struck.containsKey(target) && super.hunts(target);
    }

    /** Whoever comes while he is sealed, though he hunts none of them. */
    @Override
    protected boolean greets(Player soul) {
        return !isReleased() && super.hunts(soul);
    }

    /** One of those too: vanilla notes whoever a blow came from, though it took nothing, as a snowball's. */
    @Override
    @Nullable
    public LivingEntity getLastHurtByMob() {
        LivingEntity last = super.getLastHurtByMob();
        return struck.containsKey(last) ? last : null;
    }

    /** Never asleep, then, nor at a target he was given in any other way. */
    @Override
    public boolean mayFight() {
        return struck.containsKey(getTarget()) && super.mayFight();
    }

    /** One he may not fight, as a soul in creative, wakes him too, and is no longer among them by his next tick. One that
     * brings his release may leave him more health than it found. The third landed from near him since his Cero Metralleta
     * began, by any he may fight, stops it while its lights or its lines run, and he steps off whoever dealt that. With his
     * hands empty any blow is the harder by {@code starrk_empty_harm}, before the frame, his Hierro or his armour cut it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean open = handsEmpty() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        float before = getHealth();
        byte form = form();
        double share = open ? BleachConfig.get(BleachConfig.STARRK_EMPTY_HARM) : 1.0;
        boolean landed = super.hurt(source, (float) (amount * share));
        if (level() instanceof ServerLevel server && (getHealth() < before || form() != form)
                && source.getEntity() instanceof LivingEntity striker) {
            struck.put(striker, server.getGameTime());
            if (open) {
                SpiritSenses.play(this, ModSounds.STARRK_OPEN.get(), getSoundSource(), 1.0F, 1.0F, false);
            }
            if (asleep()) {
                setAct(UP);
                if (hasHer() && !isBeaten()) {
                    lilynette.kick();
                }
                say(isBeaten() ? List.of() : hearers(server), "woken");
                fellows(server);
            }
            if (sweeping() && distanceTo(striker) <= HAND && canAttack(striker) && ++fromNear == 3) {
                setAct(UP); // First: he steps nowhere while he winds up an art.
                stepsFrom(striker);
            }
        }
        return landed;
    }

    /** Tells them too how many of the other nine are away beaten, by the ledger, if any is. It is only words. */
    private void fellows(ServerLevel server) {
        int beds = (int) IntStream.rangeClosed(row().seat() + 1, ArrancarRank.SEATS).filter(seat ->
                EspadaKeeper.away(server.getServer(), seat, BossLedger.now(server.getServer()))).count();
        if (beds > 0) {
            say(hearers(server), Component.translatable(line(beds == 1 ? "fellow" : "fellows"), beds));
        }
    }

    /** Asleep he steps aside from no blow: one that takes nothing would have him off his bed by it, and so up. Released he
     * has only {@link #stepsAway}, so that chance takes from nobody the seconds they earned near him. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !asleep() && !isReleased() && super.sonido(direction, distance, minDistance);
    }

    /**
     * One of the fight near him for {@code starrk_near_seconds}, he steps off whoever has been so longest, straight or else
     * aside; and all their seconds begin anew, so two do not drive him about in turn. With no room, or bound, he stays.
     */
    void stepsAway() {
        long wait = BleachConfig.get(BleachConfig.STARRK_NEAR_SECONDS) * 20L;
        var first = near.entrySet().stream().min(Map.Entry.comparingByValue()).orElse(null);
        if (first != null && wait > 0L && level().getGameTime() - first.getValue() >= wait) {
            stepsFrom(first.getKey());
        }
    }

    /** That step, off this one. */
    private void stepsFrom(LivingEntity foe) {
        Vec3 from = position().subtract(foe.position());
        if (!BakudoEffect.bound(this) && TURNS.stream().anyMatch(turn -> super.sonido(from.yRot(turn), AWAY, LEAST))) {
            near.clear();
        }
    }

    @Nullable
    public Vec3 bed() {
        return bed;
    }

    /** Where he sleeps, his middle over it, or none. At home and sealed he takes his post for one himself. */
    public void setBed(@Nullable Vec3 bed) {
        this.bed = bed;
    }

    /** Whether he has a bed to go to and nobody to fight. */
    boolean mayRest() {
        return bed != null && struck.isEmpty() && !isReleased() && !isBeaten();
    }

    private boolean hasHer() {
        return lilynette != null && !lilynette.isRemoved();
    }

    /** Whether she may be with him in this many ticks yet: he in his body, and sealed, or, released, her time not over: she
     * has not yet run to his hands, or is out of them again since he fell. */
    boolean mayHaveHer(int on) {
        return isAlive() && !bodiless() && (!isReleased() || level().getGameTime() + on < hersTill);
    }

    /** Lilynette, made if she is not there: once a second while he has a bed. Public for the smoke. */
    public Lilynette bring() {
        if (!hasHer()) {
            lilynette = new Lilynette(this);
            level().addFreshEntity(lilynette);
        }
        return lilynette;
    }

    /** In the hold she laughs where she stands, made if she is not there, then runs to both his hands as motes, and is his
     * pistols as it ends. With no hold, as for the tests, she is so at once. */
    @Override
    public void release(int untouchableTicks) {
        byte form = form();
        if (untouchableTicks > 0 && mayHaveHer(0)) {
            bring();
        }
        super.release(untouchableTicks);
        if (form() != form) {
            joined = level().getGameTime() + untouchableTicks;
            hersTill = joined - RUN_TICKS;
            setAct(untouchableTicks > 0 ? JOINS : UP);
        }
    }

    /** A tick of that hold. */
    private void joins(ServerLevel server) {
        double left = joined - server.getGameTime();
        if (left <= 0.0) {
            setAct(UP);
            Lilynette.say(hearers(server), "guns");
        } else if (left <= RUN_TICKS) {
            for (HumanoidArm arm : HumanoidArm.values()) {
                motes(server, hand(arm, 1.0F).lerp(lilynette.getBoundingBox().getCenter(), left / RUN_TICKS), 6, 0.1);
            }
        }
    }

    /** He sits down, the light runs out of his hands, and she stands by him again, whole, and tells him to get up; then in
     * the one light that lifts him, as it does all of them, they go together. */
    @Override
    protected void falls(ServerLevel server) {
        setAct(SITS);
        hersTill = server.getGameTime() + LAST_TICKS;
        Vec3 her = bring().getBoundingBox().getCenter();
        for (HumanoidArm arm : HumanoidArm.values()) {
            runs(server, hand(arm, 1.0F), her);
        }
        SpiritSenses.play(this, ModSounds.LILYNETTE_DUCK.get(), getSoundSource(), 1.0F, 1.0F, false);
        Lilynette.say(audience(server), "home");
    }

    /** A line of motes, from here to there. */
    void runs(ServerLevel server, Vec3 from, Vec3 to) {
        for (int on = 0; on <= 8; on++) {
            motes(server, from.lerp(to, on / 8.0), 4, 0.1);
        }
    }

    /** So many motes of his blue about here, as far out as this. */
    @Override
    public void motes(ServerLevel server, Vec3 at, int count, double out) {
        SpiritSenses.particles(server, ResurreccionEvents.dust(look().bladeColour()), at.x, at.y, at.z, count, out, out, out,
                0.0);
    }

    /** His released share is the config's, {@code starrk_released_health_share}, read as he releases. */
    @Override
    protected float healthShare(byte form) {
        return form == SEALED ? super.healthShare(form) : (float) BleachConfig.get(BleachConfig.STARRK_RELEASED_HEALTH_SHARE);
    }

    /** Released his gloves are off, and his 1 shows. */
    @Override
    @Nullable
    public ArrancarRank.Spot tattooSpot() {
        return isReleased() ? ArrancarRank.Spot.HAND_LEFT : super.tattooSpot();
    }

    /**
     * Released, with nobody left who struck him for three times {@code starrk_let_be_seconds}, his kept body says that it is
     * for bed, and 2 seconds later, unless one strikes it yet, goes in light: no fall and no death, so nothing is credited,
     * dropped or marked, and within the second his keeper has him at his post, whole, to lie down 2 seconds later.
     */
    @Override
    public void everySecond(List<? extends Player> souls) {
        super.everySecond(souls);
        int quiet = 3 * BleachConfig.get(BleachConfig.STARRK_LET_BE_SECONDS);
        if (tickCount % 20 != 0 || quiet == 0 || !(level() instanceof ServerLevel server)) {
            return;
        }
        alone = isReleased() && !isBeaten() && struck.isEmpty() && EspadaKeeper.keeping(this) != null ? alone + 1 : 0;
        if (alone == quiet) {
            SpiritSenses.play(this, ModSounds.BARAGGAN_BREATH.get(), getSoundSource(), 1.0F, 1.2F, false);
            say(hearers(server), "to_bed");
        } else if (alone > quiet + 1) {
            motes(server, getBoundingBox().getCenter(), 60, 0.4);
            discard();
        }
    }

    /** With a bed he greets whoever comes, wherever that is, as every one of them does at home. */
    @Override
    protected void customServerAiStep() {
        if (bed == null && !isReleased() && atHome()) {
            bed = row().ground().post();
        }
        long now = level().getGameTime(), quiet = BleachConfig.get(BleachConfig.STARRK_LET_BE_SECONDS) * 20L;
        struck.entrySet().removeIf(one -> !canAttack(one.getKey())
                || quiet > 0L && !isReleased() && now - one.getValue() >= quiet);
        warned.removeIf(line -> struck.isEmpty());
        near.keySet().retainAll(struck.keySet());
        struck.keySet().forEach(foe -> near.compute(foe, (who, since) -> !isReleased() || distanceTo(foe) > NEAR ? null
                : since == null ? now : since));
        super.customServerAiStep();
        if (bed != null && !isBeaten() && tickCount % 20 == 0) {
            challenge(level().players());
            if (mayHaveHer(0)) {
                bring();
            }
        }
        if (asleep()) {
            heal(getMaxHealth() / MEND_TICKS);
            if (now >= peeksTill) {
                setAct(ASLEEP);
            }
        }
    }

    /** The greeting is Lilynette's, and at it, in his sleep, he opens one eye. */
    @Override
    protected void say(List<? extends Player> souls, String line) {
        if (!line.equals("challenge")) {
            super.say(souls, line);
            return;
        }
        Lilynette.say(souls, "greet");
        if (asleep()) {
            peeksTill = level().getGameTime() + PEEK_TICKS;
            setAct(PEEKS);
        }
    }

    /** Asleep or aiming, his body is turned the way his head is at once: vanilla would turn it after that for a second. */
    @Override
    public void tick() {
        super.tick();
        wasLaid = laid;
        laid = Mth.approach(laid, asleep() ? 1.0F : 0.0F, 0.2F);
        if (act() != UP) {
            setYBodyRot(getYHeadRot());
        }
        if (act() == JOINS && isAlive() && level() instanceof ServerLevel server) {
            joins(server);
        } else if (isBeaten()) {
            if (level() instanceof ServerLevel server && !hasHer() && tickCount % 2 == 0) {
                motes(server, getBoundingBox().getCenter(), 2, 0.4); // She goes up with him.
            }
        } else if (isReleased() && !level().isClientSide() && !isNoAi() && aiming() != (chargingBeam() != null)) {
            aims(!aiming()); // As a Cero begins to gather, and as it is over, fired or not.
        }
        drawing = act() == DRAWS ? drawing + 1 : 0;
        if (drawing == DRAW_TICKS / 2) {
            SpiritSenses.play(this, ModSounds.STARRK_DRAW.get(), getSoundSource(), 1.0F, 1.0F, false);
        } else if (drawing > DRAW_TICKS && !level().isClientSide()) {
            setAct(UP);
        }
    }

    /** No Bala, in any form: his arts go on to his Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }

    /**
     * The frame's, at home or away, in his blade's blue, by the config. Its line, locked for its last 8 ticks, meets a body
     * whose middle is within 1.1 blocks of it, its own 0.8 and half that body, so 2 aside in those ticks is clear of it.
     */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec((float) (BleachConfig.get(BleachConfig.STARRK_CERO_DAMAGE)
                * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER)), spec.range(), spec.radius(),
                spec.blastRadius(), spec.blastShare(), spec.maxBlocks(), spec.knockback(), look().bladeColour(),
                BleachConfig.get(BleachConfig.STARRK_CERO_GATHER_TICKS), LOCK_TICKS, spec.breaksBlocks());
    }

    @Override
    protected int ceroWaitSeconds() {
        return BleachConfig.get(BleachConfig.STARRK_CERO_SECONDS);
    }

    @Override
    public boolean mayArt(@Nullable LivingEntity target) {
        return !handsEmpty() && super.mayArt(target);
    }

    /**
     * The frame's, but Lilynette gives it away: once it would begin he halts and she ducks, her kick first over, and it does
     * when she has been down for half a second, she staying so while it gathers. If it no longer would, as with his foe gone,
     * behind a wall or come too near, she is up a few ticks later, and next time ducks anew. Without her it begins at once.
     */
    @Override
    protected CeroGoal ceroGoal() {
        return new CeroGoal(this) {
            @Override
            public boolean canUse() {
                return !handsEmpty() && super.canUse() && (!hasHer() || ducked());
            }
        };
    }

    /** Levels both his pistols, each the one to fire by turns, with her note; or lowers them. Public for the smoke. */
    public void aims(boolean level) {
        setAct(!level ? UP : leftNext ? AIMS_LEFT : AIMS_RIGHT);
        if (level) {
            leftNext = !leftNext;
            SpiritSenses.play(this, ModSounds.LILYNETTE_DUCK.get(), getSoundSource(), 2.0F, 1.0F, false);
            warns("ducks");
        }
    }

    /** Levels both along his Cero Metralleta as it begins, with her note, or one, his other hand up for wolves, with a howl;
     * no blow counted towards its end yet. */
    void sweeps(boolean one) {
        fromNear = 0;
        setAct(one ? ONE_GUN : SWEEPS);
        if (one) {
            howls("both");
        } else {
            SpiritSenses.play(this, ModSounds.LILYNETTE_DUCK.get(), getSoundSource(), 2.0F, 1.0F, false);
            warns("volley");
        }
    }

    /** From its first light to its last line, of both pistols or of one. */
    public boolean sweeping() {
        return act() == SWEEPS || act() == ONE_GUN;
    }

    /** Throws up his hands for his pack. */
    void calls() {
        crouches.clear();
        packTill = 0L;
        setAct(CALLS);
        howls("pack");
    }

    private void howls(String line) {
        SpiritSenses.play(this, SoundEvents.WOLF_HOWL, getSoundSource(), 2.0F, 1.0F, false);
        once(line);
    }

    /** Whether he calls his pack or has it out. */
    public boolean calling() {
        return act() == CALLS || act() == SPREADS;
    }

    /** What that costs him: from the call till he has drawn again he begins nothing, takes no step and is struck harder. */
    public boolean handsEmpty() {
        return calling() || act() == DRAWS;
    }

    /** Whether a wolf of his may run on: while he calls, or, sent from one hand, for its time, if he is not bound or held. */
    @Override
    public boolean hasPack() {
        return calling() || level().getGameTime() < packTill && !isImmobile() && !BakudoEffect.bound(this);
    }

    @Override
    public LivingEntity body() {
        return this;
    }

    @Override
    public float wolfHarm() {
        return (float) (BleachConfig.get(BleachConfig.STARRK_WOLF_DAMAGE)
                * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER));
    }

    /** Whether his pistol of this side hangs dim at his hip. */
    public boolean atHip(boolean left) {
        return calling() || act() == DRAWS && drawing < DRAW_TICKS / 2 || left && act() == ONE_GUN;
    }

    /** Has him say this himself, once in a fight: she is silent from a howl till both are in his hands. */
    void once(String line) {
        if (level() instanceof ServerLevel server && warned.add(line)) {
            say(hearers(server), line);
        }
    }

    /** Those who struck him and whom he may fight yet. */
    List<LivingEntity> foes() {
        return struck.keySet().stream().filter(this::canAttack).toList();
    }

    /** Whether a wolf may crouch at this soul, as it then does: one at a time, and 15 ticks from one's end to the next. */
    @Override
    public boolean crouchAt(LivingEntity soul) {
        long now = level().getGameTime();
        if (now < crouches.getOrDefault(soul, now)) {
            return false;
        }
        crouches.put(soul, now + PackWolf.CROUCH + 15L);
        return true;
    }

    @Override
    public boolean windingUp() {
        return sweeping() || act() == LOWERS || handsEmpty();
    }

    /** However his call ends he draws, and that has its own clock, which only his fall cuts short. */
    @Override
    protected void endWindUp() {
        if (calling() && !isBeaten()) {
            setAct(DRAWS);
        } else if (windingUp() && (act() != DRAWS || isBeaten())) {
            setAct(UP);
        }
    }

    /** Neither: his model levels them. */
    @Override
    public boolean raisesArm(boolean main) {
        return false;
    }

    public boolean aiming() {
        return act() == AIMS_LEFT || act() == AIMS_RIGHT;
    }

    /** Released, the muzzle of the pistol that fires, where a client draws it: from his shoulder along his gaze, as far as
     * arm and barrel reach, short of a wall. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        if (!isReleased()) {
            return super.ceroMuzzle(partialTick);
        }
        boolean left = aiming() ? act() == AIMS_LEFT : leftNext;
        Vec3 shoulder = new Vec3(left ? 0.37 : -0.37, 1.57, 0.0).yRot(-getViewYRot(partialTick) * Mth.DEG_TO_RAD);
        return shortOfWall(getPosition(partialTick).add(shoulder).add(getViewVector(partialTick).scale(left ? 1.06 : 1.14)),
                partialTick);
    }

    private boolean ducked() {
        getNavigation().stop();
        if (lilynette.kicking()) {
            return false;
        }
        int down = lilynette.duck(STAY_TICKS);
        warns("ducks");
        return down >= DUCK_TICKS && lilynette.duck(BleachConfig.get(BleachConfig.STARRK_CERO_GATHER_TICKS)) > 0;
    }

    /** Has her say, once in a fight, what her note means then. */
    private void warns(String line) {
        if (level() instanceof ServerLevel server && warned.add(line)) {
            Lilynette.say(hearers(server), line);
        }
    }

    /** Not while she is down: his Sonído would take him too near his foe for the Cero she has given away. */
    @Override
    protected boolean sonidoReady() {
        return super.sonidoReady() && !(hasHer() && lilynette.state() == Lilynette.DUCKS);
    }
}
