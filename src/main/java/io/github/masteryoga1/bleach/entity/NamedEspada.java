package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.ArrancarNpcLogic;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.ArrancarRoster;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.Exequias;
import io.github.masteryoga1.bleach.soul.HollowLogic;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * A named Espada of Las Noches: an Arrancar NPC who holds a seat of his own. Each is a type and a class of his own,
 * since an NPC's goals are made while the superclasses construct it, before any field of its own is set, so what
 * makes him himself must be a constant of his class ({@link #row}). He keeps the NPC's blade, Sonído, Bala, Cero and
 * Hierro, and his row's numbers in the config ({@link #numbers}; Grimmjow's a Privaron Espada's,
 * {@code [arrancar.npc.privaron]}) but his health, and if his row says, once hurt he spills his own blood into a Gran
 * Rey Cero ({@link #mayGranReyCero}).
 *
 * <p>None of a Número's ties binds him. His seat is never unseated ({@link #heldRank}) and a player's only won
 * ({@link #offerSeat}), and his rank, no Número's and no Privaron's (but for his own {@link Fraccion}, Números who have
 * his frame), never kneels to a soul, leads or is recalled. He never lives in the halls and takes no arrival's room. His
 * death counts as no Número's and drops nothing, and neither a Caja Negación nor a player's Negación holds him. Never
 * saved, he goes with his chunk, and no portal takes him. A rule elsewhere that leaves him out by his class asks
 * {@code instanceof NamedEspada}, so one search finds them all, his Fracción too.
 *
 * <p>He is beaten, not slain ({@link BossFloor}), in his row's phases. The blow leaving him at a release's share is
 * his release ({@link #release}), his Resurrección: healed in full, he stands untouchable and still for 2 seconds, and
 * his form, synced, moves on. In his last, the blow that leaves him at a tenth is his fall ({@link #fall}), crediting
 * each soul whose own blow took his health, in any phase, since he was last whole while sealed; a Hollow's or a
 * zanpakutō spirit's lands but credits no one, and no mundane creature's touches him, as none touches a spirit. Then
 * no blow lands, he fights no more, and a Negación lifts him away ({@link #goes}). Only what passes every floor (a
 * command's kill, the void) kills him, in his release's hold too, crediting no one.
 *
 * <p>In Hueco Mundo he keeps to his ground ({@link EspadaGround}): he hunts any soul on it who sees spirits and plays
 * by survival's rules and fights nothing off it, never follows a foe who steps off, walks back to his post when off it
 * with nothing to fight, lands his Sonído only on it, and takes no soul's own blow struck from beyond it, though a
 * creature's lands. Only souls on it see his bar, and there neither his Cero nor his Gran Rey Cero breaks a block.
 * Elsewhere, where an operator may set him down, he hunts and fights as any Arrancar NPC.
 *
 * <p>The body kept at his post ({@link EspadaKeeper}) is the one with the id the ledger keeps for him: its fall marks
 * him away his days, beaten by the souls it credits, and offers his seat, and out of Hueco Mundo it is gone within a
 * second, as his post is there. A body made by {@code /summon} has an id of its own, and its fall marks nothing.
 *
 * <p>His look is his row's ({@link Look}): his hole, his number's spot, the cut of his uniform, worn whole, sealed and
 * released, and his own sealed blade, in his right hand, the same whatever his UUID, so every client draws them from
 * his class alone and his synced form ({@link #uniform}).
 *
 * <p>He speaks in chat under his name, his lines {@code message.bleach.<his type>.<line>} ({@link #line}). At home each
 * soul he greets is challenged, alone, as it steps onto his ground ({@link #challenge}). A blow that leaves him at three
 * quarters of his health or under draws his taunt, once until he is whole again or released, his release its call,
 * his blade's command and name as a soul's own release is called, and his fall his last word; each is heard only by
 * the souls on the server whose blows have landed on him since he was last whole while sealed ({@link #audience}), so
 * no bystander hears a fight it is not in; a line of one Espada's own may reach those challenged too ({@link #hearers}).
 *
 * <p>An art of his own is a goal at his Cero's priority, added after it, that asks {@link #mayArt} and sets
 * {@link #artsFreeAt}; for one he winds up to ({@link WindUpGoal}) his class owes {@link #windingUp} and {@link #endWindUp}.
 */
public abstract class NamedEspada extends ArrancarNpc implements BossFloor.Floored, BossBar.Gauged {
    /** The share of his health no blow takes him below in his last form: the blow that leaves him there is his fall. */
    public static final float FALL_SHARE = 0.1F;
    /** The share of his health at which one releases whose row gives no other. */
    public static final float RELEASE_SHARE = 0.5F;
    /** How long his release holds him, untouchable and still, in ticks: 2 seconds. */
    public static final int RELEASE_TICKS = 40;
    /**
     * His forms ({@link #form}): sealed, as every body of his is made, released, and released a second time, for a row of
     * two releases; each release moves him on one, to his row's last ({@link Row#lastForm}).
     */
    public static final byte SEALED = 0, RELEASED = 1, SECOND = 2;
    /** His maximum health once released, as a share of his sealed ({@link #healthShare}): never saved. */
    public static final ResourceLocation RELEASED_HEALTH_ID = BleachMod.id("named_espada_released_health");
    /** How far his release's burst pushes back the souls about him, in blocks, and how hard: a caught blade's throw. */
    public static final double RELEASE_REACH = 4.0, RELEASE_PUSH = 0.8;
    /** The share of his health a blow must leave him at, or under, for his taunt: well before his fall. */
    public static final float TAUNT_SHARE = 0.75F;
    /** The ticks from the start of one art of his, or its end if it says so, before any other may begin: 2 seconds. */
    public static final int ARTS_GAP_TICKS = 40;
    /** Where a hand of his is from his eyes, in blocks at his size of 1: ahead, aside and down. */
    public static final double HAND_AHEAD = 0.5, HAND_SIDE = 0.35, HAND_DROP = 0.45;
    /** The puffs of ink where he goes, should no light hold him or one let him go. */
    private static final int INK = 24;
    /** What a soul is told whose blow, struck from beyond his ground, lands nothing. */
    public static final String FAR = "message.bleach.named_espada.far";
    /** His form, synced so a client may draw it; never saved, as he is not. */
    private static final EntityDataAccessor<Byte> DATA_FORM =
            SynchedEntityData.defineId(NamedEspada.class, EntityDataSerializers.BYTE);

    /**
     * What makes one named Espada himself: his seat, origin, reiryoku, health's setting, bar's colour sealed and
     * released, ground and look; and his phases, the share of his health each release of his comes at, in order (none,
     * one or two: Grimmjow's one, a half), and his maximum health once released, as a share of his sealed (1 for
     * most). Each share is of his health in the form before, which each release heals whole, so two need no order. A
     * second release keeps the first's health, bar and call but where his class gives it its own, as Ulquiorra's does
     * ({@link #healthShare}, {@link #barName}, {@link #barColour}, {@link #call}). Then his numbers in the config, read
     * live (Grimmjow's a Privaron Espada's section): he
     * reads their armour, blow, pace, knockback, waits, Cero and experience, never their health, reiryoku range or
     * origin shares, which his row gives. Last, whether he fires the Gran Rey Cero: Grimmjow alone does. A plain record,
     * with no codec: no part of it is saved or sent, as every side reads it from his class. A row that breaks these
     * rules throws as his class loads, never in a fight.
     */
    public record Row(int seat, HollowTier origin, float maxReiryoku, ModConfigSpec.DoubleValue health,
                      BossEvent.BossBarColor colour, BossEvent.BossBarColor releasedColour, EspadaGround ground, Look look,
                      List<Float> releases, float releasedHealth, BleachConfig.ArrancarNpcKind numbers,
                      boolean granReyCero) {
        public Row {
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(health, "health");
            Objects.requireNonNull(colour, "colour");
            Objects.requireNonNull(releasedColour, "releasedColour");
            Objects.requireNonNull(ground, "ground");
            Objects.requireNonNull(look, "look");
            Objects.requireNonNull(numbers, "numbers");
            releases = List.copyOf(Objects.requireNonNull(releases, "releases"));
            if (releases.size() > SECOND) {
                throw new IllegalArgumentException("a named Espada has two releases at most, not " + releases.size());
            }
            for (float share : releases) {
                // Strictly over his fall's share and under the whole, written so that NaN fails it too.
                if (!(share > FALL_SHARE && share < 1.0F)) {
                    throw new IllegalArgumentException("a release's share of his health is " + share);
                }
            }
            if (!Float.isFinite(releasedHealth) || !(releasedHealth > 0.0F)) {
                throw new IllegalArgumentException("his health once released is " + releasedHealth + " of his sealed");
            }
        }

        /** His last form, which his fall comes in: sealed for no release, or released, a second time for two. */
        public int lastForm() {
            return releases.size();
        }

        /** The share of his health his floor is at in this form: his next release's while one is to come, else his fall's. */
        public float floorShare(int form) {
            return form < releases.size() ? releases.get(form) : FALL_SHARE;
        }

        /** His maximum health in this form, as a share of his sealed health. */
        public float healthShare(int form) {
            return form == SEALED ? 1.0F : releasedHealth;
        }
    }

    /**
     * How he looks: his hole's place (as {@link ArrancarNpc#holePlace} counts it) and his number's spot, below 0 and null
     * where his clothes hide them, his uniform's own armour textures, his sealed blade's name
     * ({@code arrancar_blade.bleach.<blade>}), colour and item model, and the number he bears once released, 0 to 99: his
     * seat's, but for one whose number changes, as Yammy's does to 0, which he alone has drawn ({@link Yammy#tattoo}).
     */
    public record Look(int hole, @Nullable ArrancarRank.Spot tattoo, ArmorMaterial.Layer uniform,
                       ArmorMaterial.Layer releasedUniform, String blade, int bladeColour, int bladeModel,
                       int releasedNumber) {
    }

    /**
     * Every named Espada's row, one for each of their types: each seat in them is his, a player's only won from him, whether
     * or not he stands anywhere now ({@code ArrancarRoster}). A method, not a field, so that no row is read before its
     * class has set it. All ten seats are in them.
     */
    public static List<Row> rows() {
        return List.of(Grimmjow.ROW, Aaroniero.ROW, Szayelaporro.ROW, Zommari.ROW, Nnoitra.ROW, Ulquiorra.ROW,
                Yammy.ROW, Harribel.ROW, Baraggan.ROW, Starrk.ROW);
    }

    /** Whether a named Espada holds this seat, so that no player is dealt it, pinned to it or seated in it unless won. */
    public static boolean holdsSeat(int seat) {
        return rows().stream().anyMatch(row -> row.seat() == seat);
    }

    /** His bar, as full as his health above his floor. */
    private final BossBar bar;
    /**
     * The health each soul's blows have taken from him since he was last whole while sealed, by id, so a respawned one is
     * still known, in the order they first landed: his release's heal forgets none of it.
     */
    private final Map<UUID, Float> harm = new LinkedHashMap<>();
    /** Fallen: at his floor, fighting no more, soon to be gone. Server side; never saved, as he is not. */
    private boolean beaten;
    /** Whether a light has held him since his fall: once it lets him go, he is gone. */
    private boolean lifted;
    /** Those who have come to serve this body of his. Server side; never saved. */
    public final Retinue retinue = new Retinue(this);
    /** The souls challenged since they last stepped onto his ground, by id. Server side; never saved. */
    private final Set<UUID> met = new HashSet<>();
    /** Whether a soul has heard his taunt since he was last whole or released. Server side. */
    private boolean taunted;
    /** Struck onto his floor while sealed: his release comes as the blow ends. Server side; never saved. */
    private boolean releaseDue;
    /** The game time his release's hold ends: till then no blow lands and he stands still. Server side; never saved. */
    private long untouchableUntil;
    /** The game time his next Gran Rey Cero may begin: 0 until his first, so he is ready. Server side; never saved. */
    private long granReyCeroReadyAt;
    /** The game time any art of his own may begin, at the soonest: each sets it as it starts. Server side; never saved. */
    long artsFreeAt;

    protected NamedEspada(EntityType<? extends NamedEspada> type, Level level) {
        super(type, level);
        bar = new BossBar(this, "bossbar.bleach." + EntityType.getKey(type).getPath(), row().colour(),
                BossEvent.BossBarOverlay.PROGRESS).onlyFor(viewer -> barReaches(viewer.level(), viewer.blockPosition()));
    }

    /** His row, a constant of his class. */
    protected abstract Row row();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FORM, SEALED);
    }

    /**
     * His form, {@link #SEALED}, {@link #RELEASED} or {@link #SECOND}. Both sides, as it is synced; never saved, so each
     * body of his begins sealed.
     */
    public byte form() {
        return entityData.get(DATA_FORM);
    }

    /** Whether he is released, in his Resurrección, once or twice: from his first release on. Both sides. */
    public boolean isReleased() {
        return form() >= RELEASED;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FORM.equals(key)) {
            formChanged();
        }
    }

    /**
     * His form has just changed: in the midst of his release on the server, before its heal and its burst, and on a client
     * as it learns of it. Nothing, unless his class gives a form a body of its own.
     */
    protected void formChanged() {
    }

    /** The colour his bar shows now: his row's for his form, unless his class says otherwise. */
    protected BossEvent.BossBarColor barColour() {
        return isReleased() ? row().releasedColour() : row().colour();
    }

    /** The key of the name his bar shows now: his type's, or his released one, unless his class says otherwise. */
    protected String barName() {
        return "bossbar.bleach." + EntityType.getKey(getType()).getPath() + (isReleased() ? ".released" : "");
    }

    /** Shows his bar anew, the same bar, in its name and colour now ({@link #barName}, {@link #barColour}). Server side. */
    protected final void restyleBar() {
        bar.restyle(barName(), barColour(), BossEvent.BossBarOverlay.PROGRESS);
    }

    /** Whether both his arms are drawn raised over his head now. */
    public boolean raisesArms() {
        return raisesArm(true) && raisesArm(false);
    }

    /** Whether this arm, his main or his other, is: while he winds up an art, unless his class says otherwise. */
    public boolean raisesArm(boolean main) {
        return windingUp();
    }

    /** His own seat, whatever rank he is given or loads. */
    @Override
    protected ArrancarRank heldRank(ArrancarRank given) {
        return new ArrancarRank(0, row().seat());
    }

    @Override
    protected HollowTier rollOrigin(RandomSource random) {
        return row().origin();
    }

    @Override
    protected float rollMaxReiryoku(RandomSource random) {
        return row().maxReiryoku();
    }

    @Override
    protected double baseHealth() {
        return BleachConfig.get(row().health());
    }

    /** His row's numbers, whatever his kind's: his armour, blow, pace, knockback, waits, Cero and experience. */
    @Override
    protected BleachConfig.ArrancarNpcKind numbers() {
        return row().numbers();
    }

    /** Set up as any NPC is, but to stay until beaten or killed, whatever time he is given to leave. */
    @Override
    public void setUp(ArrancarRank rank, RandomSource random, long leaveAt) {
        super.setUp(rank, random, NEVER);
    }

    /** He never lives in the halls: his home is his own. */
    @Override
    public void makeResident() {
    }

    /** He leaves only when beaten or killed, so no time to leave is ever set. */
    @Override
    public void setLeaveAt(long time) {
        super.setLeaveAt(NEVER);
    }

    /** Loaded, as by a summons with data, he keeps no leader, pledge, residence or time to leave. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        standAlone();
    }

    /** No boss leaves loot: nothing drops from him, not even the piece of uniform a Número's kill may drop. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
    }

    /** No portal takes him, as none takes another boss: he stays in the world he was brought to. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** His own name, on the server as on a client, where a plain NPC's on the server is its rank. */
    @Override
    protected Component getTypeName() {
        return getType().getDescription();
    }

    // ---- His look ----

    /** His look, a constant of his class. Both sides. */
    public Look look() {
        return row().look();
    }

    /** His uniform's armour textures in his form now, which is synced, so each side draws him in the server's form. */
    public ArmorMaterial.Layer uniform() {
        return isReleased() ? look().releasedUniform() : look().uniform();
    }

    @Override
    public int holePlace() {
        return look().hole();
    }

    /** His number's own spot, even one an NPC's hole there would forbid, as Grimmjow's 6 by his belly's hole. */
    @Override
    @Nullable
    public ArrancarRank.Spot tattooSpot() {
        return look().tattoo();
    }

    /**
     * The number he bears in his form now: his seat's sealed, his look's once released. Both sides, as his form is synced and
     * his look his class's.
     */
    @Override
    public int tattooNumber() {
        return isReleased() ? look().releasedNumber() : super.tattooNumber();
    }

    /** None of an NPC's shapes: what his mask left him is his own, drawn by his own renderer. */
    @Override
    public int remnantShape() {
        return -1;
    }

    /** He always wears his jacket, whatever the share of the bare-chested. */
    @Override
    protected boolean wearsJacket(RandomSource random) {
        return true;
    }

    @Override
    protected ItemStack sealedBlade(HollowTier origin) {
        Look look = look();
        return ArrancarEvents.npcBlade(this, origin, look.blade(), look.bladeColour(), look.bladeModel());
    }

    /** Right-handed, however a spawn rolls, so his blade and his free hand are where his look puts them. */
    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        setLeftHanded(false);
        return data;
    }

    // ---- His fall ----

    /** Beaten, soon to be gone: from his fall on, no blow lands on him and he steps nowhere. Server side. */
    public boolean isBeaten() {
        return beaten;
    }

    /** His bar. */
    public BossBar bossBar() {
        return bar;
    }

    /**
     * His row's share of his health in his form now ({@link Row#floorShare}): where his next release comes while one is
     * to, Grimmjow's half sealed, and a tenth in his last form, where his fall does. No blow but one past every floor
     * takes him below it ({@link BossFloor}), and one that would cross two stops at the first.
     */
    @Override
    public float floor() {
        return getMaxHealth() * row().floorShare(form());
    }

    /**
     * A blow has left him on his floor, its soul among those his fall credits. Before his last form his next release is
     * due, to come as the blow ends ({@link #hurt}), as no floor's hook may heal; in it, unless evaded, it is his fall, once.
     */
    @Override
    public void atFloor(DamageSource source) {
        if (beaten || !(level() instanceof ServerLevel server)) {
            return;
        }
        struckBy(source, getHealth() - floor());
        if (form() < row().lastForm()) {
            releaseDue = true;
        } else if (!evades(server)) {
            fall(server);
        }
    }

    /** Whether he lets his fall's blow go by, to be {@link #bodiless} from then: never, unless his class says. */
    protected boolean evades(ServerLevel server) {
        return false;
    }

    /** Whether he is out of his body now, whose place no blow then lands on: never, unless his class says. Both sides. */
    public boolean bodiless() {
        return false;
    }

    /** As full as his health above his floor, so his bar is empty at his release, and again at his fall. */
    @Override
    public float gauge() {
        float floor = floor();
        return (getHealth() - floor) / Math.max(1.0E-3F, getMaxHealth() - floor);
    }

    /**
     * A blow that took health is noted by its soul, for his fall. One that cannot land ({@link #isInvulnerableTo}) is
     * refused first, untold. At home a soul's own blow struck from off his ground, or from another world, lands nothing,
     * and the soul is told so; then one he turns aside himself ({@link #catches}) lands nothing either, so it is no blow
     * for his fall, his Hierro or his dodge. The blow that leaves him at a release's floor ends in that release. The first
     * blow to leave him at {@link #TAUNT_SHARE} of his health or under, alive, draws his taunt, if anyone in the fight is
     * there to hear it.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (source.getEntity() instanceof Player player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && strikesFromAfar(player)) {
            player.displayClientMessage(Component.translatable(FAR, getDisplayName()).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (catches(source, amount)) {
            return false;
        }
        float before = getHealth();
        boolean landed = super.hurt(source, amount);
        // A release heals him in the blow that brought it, its harm noted at his floor, so this blow notes none.
        boolean released = releaseDue;
        if (released) {
            release(RELEASE_TICKS);
        }
        // No blow lands on him bodiless, so he let this one go by: its harm was noted at his floor too.
        if (!landed || bodiless()) {
            return landed;
        }
        if (getHealth() < before) {
            if (!released) {
                struckBy(source, before - getHealth());
            }
            if (!taunted && isAlive() && getHealth() <= getMaxHealth() * TAUNT_SHARE
                    && level() instanceof ServerLevel server) {
                List<ServerPlayer> heard = audience(server);
                taunted = !heard.isEmpty();
                say(heard, "taunt");
            }
        }
        return true;
    }

    /** Whether he turns this blow aside himself before it lands, as Grimmjow catches a blade: none by default. */
    protected boolean catches(DamageSource source, float amount) {
        return false;
    }

    /**
     * Beaten, or while his release holds him, no blow lands; none ever does that no creature struck (a cactus, lava),
     * but /kill and the void still do.
     */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (beaten || releasing() || !(source.getEntity() instanceof LivingEntity));
    }

    /** Beaten, while his release holds him or while he winds up an art, he steps nowhere, not even aside from a blow. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !beaten && !releasing() && !windingUp() && super.sonido(direction, distance, minDistance);
    }

    /** While his release holds him he stands still, and none of his goals runs. Public for the tests. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || releasing();
    }

    /** Whether his release holds him: from the blow that brings it until its 2 seconds are over. So does being bodiless. */
    private boolean releasing() {
        return releaseDue || bodiless() || level().getGameTime() < untouchableUntil;
    }

    /**
     * Beaten, he fights no one, so no goal that ticks after his fall, in the tick of it, takes a target. At home he
     * fights only what stands on his ground, so a foe who steps off it is let go: he never follows.
     */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !beaten && super.canAttack(target) && (!atHome() || standsOnGround(target));
    }

    /**
     * Server side, with no AI too. Beaten, he goes, no death, how and when {@link #goes} says, asked from his next tick
     * on, before he does anything else in it. Once a second, what {@link #everySecond} does, with the souls in his
     * world. The body kept at his post is gone within a second anywhere but Hueco Mundo.
     */
    @Override
    public void tick() {
        if (tickCount % 20 == 0 && level() instanceof ServerLevel && !atHome() && EspadaKeeper.keeping(this) != null) {
            discard();
            return;
        }
        if (beaten && level() instanceof ServerLevel server && !isRemoved() && goes(server)) {
            discard();
            return;
        }
        super.tick();
        if (level() instanceof ServerLevel server && !isRemoved()) {
            everySecond(server.players());
            bar.tick();
            // Held (his release's hold, a Negación) or beaten, he runs no goal: his wind-up ends here.
            if (windingUp() && (isImmobile() || beaten)) {
                endWindUp();
            }
        }
    }

    /**
     * Whether, beaten, he is gone from the world on this tick of his. By default a Negación holds him from the first, and
     * once it lets him go, or if none could, he is, in a puff of ink.
     */
    protected boolean goes(ServerLevel server) {
        if (Negacion.held(this)) {
            return false;
        }
        if (!lifted && Negacion.lift(server, this) != null) {
            lifted = true;
            return false;
        }
        SpiritSenses.particles(server, ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * 0.5, getZ(), INK,
                getBbWidth() * 0.5, getBbHeight() * 0.5, getBbWidth() * 0.5, 0.02);
        return true;
    }

    /**
     * On each 20th tick of his, unless beaten: whole while sealed, he forgets who struck him and that he taunted, so the
     * next fight is a fresh one, where his release's heal leaves the fight as it was; at home he challenges these souls
     * ({@link #challenge}). Server side; public for the tests.
     */
    public void everySecond(List<? extends Player> souls) {
        if (beaten || tickCount % 20 != 0) {
            return;
        }
        if (!isReleased() && getHealth() >= getMaxHealth()) {
            harm.clear();
            TookPart.forget(this);
            taunted = false;
        }
        if (atHome()) {
            challenge(souls);
        }
    }

    /** One who stops seeing him loses his bar at once. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    /** Adds what this blow took to its soul's harm, if credited: a player with a soul, by survival's rules, no machine's. */
    private void struckBy(DamageSource source, float taken) {
        if (!beaten && source.getEntity() instanceof Player player && !(player instanceof FakePlayer)
                && HollowPlayerLogic.survivalRules(player) && SoulLogic.hasSoul(player)) {
            harm.merge(player.getUUID(), Math.max(0.0F, taken), Float::sum);
        }
    }

    /**
     * His fall, once. Each soul noted, and each other who had a part ({@link TookPart}), on the server now (a
     * respawned one too), alive, with a soul and by survival's rules, grows as for slaying an Arrancar of his reiatsu,
     * gains his numbers' experience and earns his
     * advancement, named by his type's id, once however many blows it struck. Then his last word, heard by the souls
     * that struck him, and he fights no more and his bar goes. The body kept at his post marks him away in the ledger,
     * beaten by the souls credited, as a lift is no death for the ledger to see, a seat won from him that came due
     * lapsing first so the mark never revives it; and last, if he was not away as it fell, it offers his seat
     * ({@link #offerSeat}), so a body set at his post while he is away moves no seat.
     */
    private void fall(ServerLevel server) {
        beaten = true;
        List<UUID> credited = new ArrayList<>();
        Set<UUID> part = new LinkedHashSet<>(harm.keySet());
        TookPart.others(this, null, harm.keySet()).forEach(helper -> part.add(helper.getUUID()));
        for (UUID id : part) {
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.isAlive() && HollowPlayerLogic.survivalRules(player) && SoulLogic.hasSoul(player)) {
                SoulData data = SoulLogic.get(player);
                SoulLogic.grow(data, HollowLogic.killGrowth(soul().maxReiryoku(), data.maxReiryoku(), false));
                player.giveExperiencePoints(BleachConfig.get(numbers().xp()));
                Milestones.grant(player, milestone());
                credited.add(id);
            }
        }
        EspadaKeeper keeper = EspadaKeeper.keeping(this);
        MinecraftServer host = server.getServer();
        long now = BossLedger.now(host);
        boolean fresh = false;
        if (keeper != null) {
            fresh = BossLedger.get(host).mayCome(keeper.id(), now);
            ArrancarRoster.get(host).reseat(now);
            BossLedger.get(host).markAway(keeper.id(), now, keeper.returnDays(), credited);
        }
        say(audience(server), "fall");
        falls(server);
        setTarget(null);
        getNavigation().stop();
        bar.setHidden(true);
        if (fresh && givesSeat()) {
            offerSeat(host, credited, now);
        }
        if (fresh) {
            Exequias.hears(this, credited);
        }
        harm.clear();
    }

    /** Whether his fall offers his seat: it does, unless his class holds none to give. */
    protected boolean givesSeat() {
        return true;
    }

    /** What each soul his fall credits earns: the advancement named by his type's id, unless his class says. */
    protected String milestone() {
        return EntityType.getKey(getType()).getPath();
    }

    /** The health this soul's blows have taken of him since he was last whole while sealed; none once his fall is over. */
    protected float harmBy(ServerPlayer soul) {
        return harm.getOrDefault(soul.getUUID(), 0.0F);
    }

    /** What is seen and heard of his body as he falls, with his last word: nothing, unless his class says. Server side. */
    protected void falls(ServerLevel server) {
    }

    /**
     * His seat to the credited soul whose blows took the most of his health, the first to land between equals, if it is
     * an Arrancar of the line as his fall leaves it ({@link ArrancarRank#ofTheLine}) seated no higher: it holds it while he
     * is away ({@link ArrancarRoster#win}), noted first so the one keep after tells it once. Any other's harm moves none,
     * nor does a blow that took nothing of him, as one that cut down only what he had gone into ({@link #evades}).
     */
    private void offerSeat(MinecraftServer server, List<UUID> credited, long now) {
        UUID top = null;
        for (UUID id : credited) {
            // None for one who had a part without a blow of its own.
            if (harm.getOrDefault(id, 0.0F) > (top == null ? 0.0F : harm.get(top))) {
                top = id;
            }
        }
        ServerPlayer winner = top == null ? null : server.getPlayerList().getPlayer(top);
        if (winner == null || !ArrancarRank.ofTheLine(SoulLogic.get(winner))) {
            return;
        }
        SoulData data = SoulLogic.get(winner);
        ArrancarRoster roster = ArrancarRoster.get(server);
        roster.note(top, winner.getGameProfile().getName(), data.hollow().arrancar().rank().numero(), data.maxReiryoku(),
                now);
        if (roster.win(top, row().seat(), now)) {
            ArrancarRoster.keep(winner, data, roster, now);
        }
    }

    // ---- His release ----

    /**
     * His next Resurrección, as the blow that brought him to its floor ends, or at once for the tests. A Cero or
     * Gran Rey Cero gathering fizzles, the blood for the second spilt and his minute kept, and each goal of his that runs
     * stops, to begin afresh once the hold is over; his target he keeps. He moves on a form, healed in full, his taunt
     * may come again, and for these ticks no blow lands on him and he stands still; the harm done him stays, so his fall
     * credits the souls of every phase. His soul is released, so the player arts' rules give his Hierro, Sonído and Bala
     * their released numbers, and his pace and blow rise as an Arrancar player's of his origin do, by modifiers never
     * saved; his bar takes his form's name and colour; he calls his release ({@link #call}); and its burst, a soul's
     * own, throws back the souls about him who see spirits and play by survival's rules. Server side; public for
     * the tests.
     */
    public void release(int untouchableTicks) {
        releaseDue = false;
        if (form() >= row().lastForm() || beaten || !(level() instanceof ServerLevel server)) {
            return;
        }
        stopAll();
        byte form = (byte) (form() + 1);
        entityData.set(DATA_FORM, form);
        AttributeInstance whole = getAttribute(Attributes.MAX_HEALTH);
        float share = healthShare(form);
        if (whole != null && share == 1.0F) {
            whole.removeModifier(RELEASED_HEALTH_ID); // The release before this one may have left its share.
        } else if (whole != null) {
            whole.addOrUpdateTransientModifier(new AttributeModifier(RELEASED_HEALTH_ID, share - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        setHealth(getMaxHealth());
        taunted = false;
        untouchableUntil = server.getGameTime() + untouchableTicks;
        SoulData soul = soul();
        ArrancarNpcLogic.release(soul);
        AttributeInstance pace = getAttribute(Attributes.MOVEMENT_SPEED), blow = getAttribute(Attributes.ATTACK_DAMAGE);
        if (pace != null && blow != null) {
            pace.addOrUpdateTransientModifier(new AttributeModifier(ArrancarLogic.SPEED_ID, ArrancarLogic.speedBonus(soul),
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            blow.addOrUpdateTransientModifier(new AttributeModifier(ArrancarLogic.DAMAGE_ID,
                    ArrancarLogic.damageMultiplier(soul) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        restyleBar();
        call(server);
        ResurreccionEvents.burst(this, look().bladeColour(), getSoundSource());
        for (ServerPlayer near : SpiritSenses.awareNear(server, position(), RELEASE_REACH)) {
            if (!HollowPlayerLogic.survivalRules(near)) {
                continue;
            }
            near.knockback(RELEASE_PUSH, getX() - near.getX(), getZ() - near.getZ());
            near.hurtMarked = true;
        }
    }

    /** Goes on with the fight of a body of its kind that went with its chunk: its form, its health and whose blows it took. */
    protected void takesUp(NamedEspada was) {
        while (form() < was.form() && form() < row().lastForm()) {
            release(0);
        }
        setHealth(was.getHealth());
        harm.putAll(was.harm);
    }

    /** He stands still for this many ticks, and no blow lands on him, as in his release's hold. Server side. */
    protected void holdsFor(int ticks) {
        untouchableUntil = level().getGameTime() + ticks;
    }

    /** What the souls in the fight hear as he releases, now in the new form: his blade's command and name, by default. */
    protected void call(ServerLevel server) {
        String blade = "arrancar_blade.bleach." + look().blade();
        say(hearCall(server), Component.translatable("speech.bleach.release", Component.translatable(blade + ".command"),
                Component.translatable(blade).withColor(look().bladeColour())));
    }

    /** Who hears that: the souls in the fight ({@link #audience}). */
    protected List<ServerPlayer> hearCall(ServerLevel server) {
        return audience(server);
    }

    /** His maximum health in this form, as a share of his sealed: his row's, unless his class reads it elsewhere. */
    protected float healthShare(byte form) {
        return row().healthShare(form);
    }

    /** A Cero or Gran Rey Cero gathering fizzles, and each goal of his that runs stops, whatever he winds up to with it. */
    protected void stopAll() {
        CeroBeam gathering = chargingBeam();
        if (gathering != null) {
            gathering.cancel();
        }
        goalSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning).toList().forEach(WrappedGoal::stop);
        getNavigation().stop();
    }

    // ---- Those who serve him ----

    /** Those who serve him, brought to his side at his post while he is kept there: nobody, unless his class says. */
    public List<EntityType<? extends Fraccion>> served() {
        return List.of();
    }

    /** How many of them stand by him at once: all, unless his class says. */
    protected int servedAtOnce() {
        return Integer.MAX_VALUE;
    }

    /** While any of them stands he holds back and watches, unless he was struck himself just now. */
    @Override
    public boolean mayFight() {
        return super.mayFight() && (!leads() || hurtRecently(this));
    }

    @Override
    protected boolean leads() {
        return !retinue.standing().isEmpty() || retinue.waits();
    }

    // ---- His arts ----

    /**
     * Whether an art of his own may begin now at this foe: alive, neither held nor beaten, his arms free, no Cero gathering
     * and 2 seconds since his last art, at a living foe he may fight ({@link #canAttack}, {@link #mayFight}) whom his
     * Cero would strike, in sight. An art kept to one form asks that itself. Server side; public for the tests.
     */
    public boolean mayArt(@Nullable LivingEntity target) {
        return isAlive() && !isImmobile() && !beaten && charging == null && !BakudoEffect.bound(this)
                && level().getGameTime() >= artsFreeAt && target != null && target.isAlive() && canAttack(target)
                && mayFight() && CeroBeam.mayStrike(this, target) && hasLineOfSight(target);
    }

    /** Whether he winds up an art now: never, unless his class says, by the pose it syncs for it. Both sides. */
    public boolean windingUp() {
        return false;
    }

    /** Drops that pose, shown or not: his wind-up is over, whatever ended it. Server side. */
    protected void endWindUp() {
    }

    /** No Bala while he winds up an art. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return !windingUp() && super.fireBala(target);
    }

    /**
     * Where this hand of his is, as near as an art needs: a little ahead of his chest along his gaze, to that side of the
     * way his head turns, and down from his eyes, all as far as his size makes it. Both sides, so a client draws a Cero
     * gathering where the server fires it.
     */
    public Vec3 hand(HumanoidArm arm, float partialTick) {
        Vec3 side = Vec3.directionFromRotation(0.0F, getViewYRot(partialTick) + (arm == HumanoidArm.RIGHT ? 90.0F : -90.0F));
        double size = getScale();
        return getEyePosition(partialTick).add(getViewVector(partialTick).scale(HAND_AHEAD * size))
                .add(side.scale(HAND_SIDE * size)).subtract(0.0, HAND_DROP * size, 0.0);
    }

    /** Turns him, head and body, the way of this line across the ground, at once. */
    void turnTo(Vec3 way) {
        if (way.x * way.x + way.z * way.z < 1.0E-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    // ---- His Gran Rey Cero ----

    /** His Gran Rey Cero's goal first, at his Cero's priority, so it is asked before his Cero's and wins a tie. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new GranReyCeroGoal(this));
        super.registerGoals();
    }

    /**
     * Whether his Gran Rey Cero may begin now: never unless his row fires it ({@link Row#granReyCero}), then by its own
     * gates: its wait over ({@code [bosses.espada] gran_rey_cero_seconds} from the start of the last), at
     * {@code gran_rey_cero_share} of his health or under, with more than the blood's health
     * ({@code [arrancar.gran_rey_cero] blood_health}) above his floor, so the cut is never his release or his fall; never
     * beaten, with his arms bound or with a Cero gathering. His goal adds what his Cero's asks: a target in range and in
     * sight, and his feet on the ground. Server side; public for the tests.
     */
    public boolean mayGranReyCero() {
        float health = getHealth();
        return row().granReyCero() && level() instanceof ServerLevel server
                && server.getGameTime() >= granReyCeroReadyAt && charging == null
                && !beaten && isAlive() && !BakudoEffect.bound(this)
                && health <= getMaxHealth() * BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SHARE)
                && health - GranReyCero.blood() > floor();
    }

    /**
     * Begins this Gran Rey Cero of his when he may ({@link #mayGranReyCero}) and a gather would hold
     * ({@link #keepsCharging}), so no caller pays for one that would fizzle at once. It gathers where his Cero does,
     * and the blood is paid there from his health, as health and not as a blow, so no floor, taunt, Hierro or immunity
     * hears of it. The next waits from now, once begun, so the blood is spilt at most once in the wait. Null, and
     * nothing paid, when he may not or the world will not have the beam. Server side.
     */
    @Nullable
    public CeroBeam startGranReyCero(CeroBeam.Spec spec) {
        if (!(level() instanceof ServerLevel server) || !mayGranReyCero() || !keepsCharging()) {
            return null;
        }
        CeroBeam beam = CeroBeam.charge(server, this, spec, GranReyCero.KIND);
        if (beam == null) {
            return null;
        }
        charging = beam;
        granReyCeroReadyAt = server.getGameTime() + BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_SECONDS) * 20L;
        setHealth(getHealth() - GranReyCero.blood());
        GranReyCero.cut(server, ceroMuzzle(1.0F), getSoundSource());
        beam.whenFired(fired -> GranReyCero.shown(server, fired, getSoundSource()));
        return beam;
    }

    /** His Gran Rey Cero as it would gather now, in his blade's colour: at home it breaks no block, as his Cero. */
    public CeroBeam.Spec granReyCeroSpec() {
        return ArrancarNpcLogic.granReyCeroSpec(soul(), numbers(), look().bladeColour(), !inHuecoMundo());
    }

    /** The game time his next Gran Rey Cero may begin. Server side; for the tests. */
    public long granReyCeroReadyAt() {
        return granReyCeroReadyAt;
    }

    /**
     * A Gran Rey Cero of his fizzles once his arms are bound, as a soul's does, the blood spilt; held where he stands,
     * it gathers on, and his Cero holds either way.
     */
    @Override
    public boolean keepsCharging() {
        return super.keepsCharging()
                && !(charging != null && charging.kind() == GranReyCero.KIND && BakudoEffect.bound(this));
    }

    // ---- His words ----

    /** The key of one of his lines: {@code message.bleach.<his type>.<line>}. */
    public String line(String line) {
        return "message.bleach." + EntityType.getKey(getType()).getPath() + "." + line;
    }

    /**
     * His challenge: each of these souls he greets is told it, alone, once on his ground, and not again until it has
     * stepped off and back; one he spares meanwhile counts as told. Server side; public for the tests.
     */
    public void challenge(List<? extends Player> souls) {
        Set<UUID> hunted = new HashSet<>();
        for (Player soul : souls) {
            if (greets(soul) || spares(soul)) {
                hunted.add(soul.getUUID());
                if (met.add(soul.getUUID()) && !spares(soul)) {
                    say(List.of(soul), "challenge");
                }
            }
        }
        met.retainAll(hunted);
    }

    /** Whether he challenges this soul: whoever he hunts, unless his class hunts fewer than come. */
    protected boolean greets(Player soul) {
        return hunts(soul);
    }

    /** Whether he has spared this soul and lets it be, for now: never, unless his class says. */
    protected boolean spares(Player soul) {
        return false;
    }

    /** A soul he has spared has struck him, or one who serves him: he lets it be no longer. Nothing, unless he spares any. */
    protected void provoked(Player soul) {
    }

    /** Says this line of his to these souls in chat, under his name, as a player's own words are shown. */
    protected void say(List<? extends Player> souls, String line) {
        say(souls, Component.translatable(line(line)));
    }

    /** Says these words of his to these souls in chat, under his name, as a player's own words are shown. */
    protected void say(List<? extends Player> souls, Component words) {
        Component said = Component.translatable("chat.type.text", getDisplayName(), words);
        souls.forEach(soul -> soul.sendSystemMessage(said));
    }

    /**
     * Who hears him in a fight: the souls on the server now whose blows have landed on him since he was last whole while
     * sealed.
     */
    protected List<ServerPlayer> audience(ServerLevel server) {
        List<ServerPlayer> heard = new ArrayList<>();
        for (UUID id : harm.keySet()) {
            ServerPlayer soul = server.getServer().getPlayerList().getPlayer(id);
            if (soul != null) {
                heard.add(soul);
            }
        }
        return heard;
    }

    /** His {@link #audience}, and the souls on the server he has challenged on his ground, which may have struck nothing. */
    protected List<ServerPlayer> hearers(ServerLevel server) {
        List<ServerPlayer> heard = audience(server);
        for (UUID id : met) {
            ServerPlayer soul = harm.containsKey(id) ? null : server.getServer().getPlayerList().getPlayer(id);
            if (soul != null) {
                heard.add(soul);
            }
        }
        return heard;
    }

    // ---- His ground ----

    /** Server side: whether he is at home, in Hueco Mundo, where his ground is. */
    final boolean atHome() {
        return !roams() && inHuecoMundo();
    }

    private boolean inHuecoMundo() {
        return level() instanceof ServerLevel server && server.dimension() == BleachWorlds.HUECO_MUNDO;
    }

    /** Whether he has no ground, and is in Hueco Mundo as he is anywhere else: no, unless his class says. */
    protected boolean roams() {
        return false;
    }

    /** Whether this soul's own blows come to nothing: he is at home and it does not stand on his ground. */
    final boolean strikesFromAfar(Player player) {
        return atHome() && !standsOnGround(player);
    }

    /**
     * At home he hunts any soul on his ground who sees spirits and plays by survival's rules, a Plus, a Hollow or a
     * seated Espada too, overriding {@code [hollows] hunt_hollow_players}, and no other; elsewhere, what any Arrancar NPC
     * hunts.
     */
    @Override
    public boolean hunts(LivingEntity target) {
        if (!atHome()) {
            return super.hunts(target);
        }
        return target instanceof Player player && player.isAlive() && HollowPlayerLogic.survivalRules(player)
                && SoulLogic.seesSpirits(player) && standsOnGround(player);
    }

    /** At home his bound is his ground, which his strolls and his foes keep to; elsewhere, as any mob's. */
    @Override
    public boolean isWithinRestriction(BlockPos pos) {
        return atHome() ? row().ground().holds(level(), pos) : super.isWithinRestriction(pos);
    }

    /** At home his Sonído lands only on his ground. */
    @Override
    public boolean mayLand(ServerLevel server, Vec3 end) {
        return !atHome() || row().ground().holds(server, BlockPos.containing(end));
    }

    /** At home his Cero breaks no block, so his palace and the halls stand; elsewhere, as any Arrancar NPC's. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        return ArrancarNpcLogic.ceroSpec(soul(), numbers(), !inHuecoMundo());
    }

    /**
     * Once a second at home: the circle his strolls are bounded by, never saved, is set when lost, so that they ask his
     * ground; and off it with nothing to fight he walks back to his post. The body kept there has those who serve him come.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 != 0 || !atHome() || !isAlive() || beaten || Negacion.held(this)) {
            return;
        }
        Vec3 post = row().ground().post();
        if (BleachConfig.get(BleachConfig.FRACCION_COME) && !served().isEmpty() && standsOnGround(this) && EspadaKeeper.keeping(this) != null) {
            retinue.gather((ServerLevel) level(), post);
        }
        if (!hasRestriction()) {
            restrictTo(BlockPos.containing(post), row().ground().bound());
        }
        if (getTarget() == null && !isWithinRestriction(blockPosition()) && getNavigation().isDone()) {
            getNavigation().moveTo(post.x, post.y, post.z, 0.8);
        }
    }

    /** Whether this creature stands on his ground, in his world. */
    protected boolean standsOnGround(LivingEntity creature) {
        return creature.level() == level() && row().ground().holds(level(), creature.blockPosition());
    }

    /** Whether an art kept to his ground may meet this creature: at home there; elsewhere, one he hunts. */
    boolean onHisGround(LivingEntity target) {
        return atHome() ? standsOnGround(target) : hunts(target);
    }

    /** Whether his bar reaches a soul here: at home only on his ground, in his world; elsewhere, as far as a boss's. */
    public boolean barReaches(Level world, BlockPos at) {
        return !atHome() || world == level() && row().ground().holds(world, at);
    }

    /**
     * His Gran Rey Cero's charge: his Cero's own, asked before it, begun only when he may
     * ({@link NamedEspada#mayGranReyCero}) and gathered as his ({@link NamedEspada#startGranReyCero}), its ring turning
     * about the orb and blood dripping from his hand while it gathers. Public for the tests.
     */
    public static final class GranReyCeroGoal extends CeroGoal {
        private final NamedEspada espada;

        GranReyCeroGoal(NamedEspada espada) {
            super(espada);
            this.espada = espada;
        }

        @Override
        boolean ready(long now) {
            return espada.mayGranReyCero();
        }

        @Override
        CeroBeam.Spec nextSpec() {
            return espada.granReyCeroSpec();
        }

        @Override
        @Nullable
        CeroBeam gather(ServerLevel level, CeroBeam.Spec use) {
            return espada.startGranReyCero(use);
        }

        @Override
        public void tick() {
            super.tick();
            CeroBeam beam = espada.charging;
            if (beam != null && beam.kind() == GranReyCero.KIND && espada.level() instanceof ServerLevel level) {
                GranReyCero.gathers(level, beam, espada.getViewVector(1.0F), espada.ceroMuzzle(1.0F), beam.tickCount);
            }
        }
    }
}
