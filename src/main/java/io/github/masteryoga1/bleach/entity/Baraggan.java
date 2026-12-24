package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.HushEffect;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Baraggan Louisenbairn, the Segunda Espada: an old, broad king with white hair swept back and a heavy moustache, an old scar
 * over his shut right eye and a crown of bone on his brow, in a long white coat with a collar of dark fur, a great axe in his
 * hand. He is kept at his post before the throne of a hall with no roof, outside the dome ({@code EspadaKeeper.BARAGGAN}),
 * and an operator's summons may make another.
 * Nothing of his is quick or untold: he walks or, left alone too long, comes by one Sonído, and strikes with axe or hand.
 * Nor does anything hurry near him: his foes go at half pace in the ring about him, and what they strike him with from
 * outside it is dust. The years his hand lays on a soul are his own, and struck by one that carries enough he chokes on them.
 * Released, at half his health, he is Arrogante, a crowned king of bone robed to the floor: his ring reaches further and his
 * axe, told for less, comes round quicker; he walks no faster and has no Sonído, but his breath goes out ({@link Respira}).
 */
public class Baraggan extends NamedEspada {
    /**
     * What he does, for a client to draw: stands, shows his back, turns with his axe, holds his free hand out, chokes, or, in
     * his release's hold, stands sealed to the eye still; or draws breath.
     */
    public static final byte STANDS = 0, BACK = 1, TURNS = 2, TOUCHES = 3, CHOKES = 4, CHANGES = 5, DRAWS = 6;
    /** How long his axe takes to go round, sealed and released; and how long a choke holds him. */
    public static final int TURN_TICKS = 72, RELEASED_TURN_TICKS = 45, CHOKE_TICKS = 50;
    /** How many of his years a blow must come with to give them back to him. */
    public static final int GIVES_BACK = 3;
    /** How far his ring reaches about him, sealed and released, how high over his feet, and the bone grey of dust. */
    private static final double RING = 6.0, RELEASED_RING = 7.0, RING_HEIGHT = 3.0;
    static final int PALE = 0xC9C2B5;
    /** How long he bears one who stands in his ring past his axe before he walks to it. */
    private static final int BEARS_TICKS = 80;
    private static final EntityDataAccessor<Float> DATA_TURN_FROM =
            SynchedEntityData.defineId(Baraggan.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Baraggan.class, EntityDataSerializers.BYTE);
    public static final ResourceKey<DamageType> AXE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("kings_axe"));
    public static final ResourceKey<DamageType> TOUCH_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("senescencia")), RETURNED_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("given_back")), BREATH_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("respira"));
    /** The cuts of his uniform, sealed and released. Declared before his row, which reads them. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("baraggan_uniform")),
            ROBE = new ArmorMaterial.Layer(BleachMod.id("baraggan_uniform"), "_released", false);
    /**
     * The second seat, 2,800 maximum reiryoku and 600 health, over every seat's below his. An Adjuchas's origin only because
     * a row needs one: what Hollow he was is told nowhere. Neither hole nor number is drawn on him: his coat hides the one,
     * and where he bears the other is not known. He releases once, at half, with a Privaron Espada's numbers and no Gran Rey
     * Cero; his share of health released is the config's ({@link #healthShare}).
     */
    public static final Row ROW = new Row(2, HollowTier.ADJUCHAS, 2_800.0F, BleachConfig.BARAGGAN_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.PURPLE, EspadaGround.BARAGGAN,
            new Look(-1, null, UNIFORM, ROBE, "arrogante", 0x4B3B63, 10, 2), List.of(RELEASE_SHARE), 0.6F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** How many ticks of its round his axe is drawn at. Client side. */
    private int turned;
    /**
     * How many ticks he has had a foe and none has come within his axe's reach, and on how many of the last of those the
     * one he hunts has stood in his ring. Server side, as all below are; never saved.
     */
    private int alone, borne;
    /** Whether his ring was open a tick ago. */
    private boolean open;
    /** When each soul was last told that its blow was dust. */
    private final Map<UUID, Integer> told = new HashMap<>();
    /** The souls told what his years are; and the game time his choke ends. */
    private final Set<UUID> aged = new HashSet<>();
    private long chokesUntil;
    /** The ticks the dust has climbed round him as he changes. */
    private int climbed;
    /** His breath, its heads and its bed. Public for the tests. */
    public final Respira breath = new Respira(this);

    public Baraggan(EntityType<? extends Baraggan> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURN_FROM, 0.0F);
        builder.define(DATA_ACT, STANDS);
    }

    /** His walk before the kind's blade, at its priority, so the blade never holds him; over both, axe, touch and breath. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new WalkGoal());
        super.registerGoals();
        goalSelector.addGoal(1, new HandOfTheClockGoal(this));
        goalSelector.addGoal(1, new TouchOfYearsGoal(this));
        goalSelector.addGoal(1, new RespiraGoal(this));
    }

    public byte act() {
        return entityData.get(DATA_ACT);
    }

    /** The yaw his axe points at, as the server strikes and a client draws it: once round, clockwise as seen from above. */
    public float handAt(float ticks) {
        return entityData.get(DATA_TURN_FROM) + 360.0F * Mth.clamp(ticks / turnTicks(), 0.0F, 1.0F);
    }

    /** How long his axe takes to go round in his form now: a round begun sealed ends with his release ({@link #stopAll}). */
    int turnTicks() {
        return isReleased() ? RELEASED_TURN_TICKS : TURN_TICKS;
    }

    /** Sets him to this, his axe to turn from this yaw; no clock ends it. Public for the smoke test. */
    public void setAct(byte act, float from) {
        entityData.set(DATA_TURN_FROM, from);
        entityData.set(DATA_ACT, act);
    }

    @Override
    public boolean windingUp() {
        return act() == BACK || act() == TURNS || act() == TOUCHES || act() == DRAWS;
    }

    @Override
    protected void endWindUp() {
        entityData.set(DATA_ACT, STANDS);
    }

    /** Choking he is held where he stands: no art of his begins, and his ring is shut. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || act() == CHOKES;
    }

    /**
     * On a client, axe or hand held out, he faces the way it points, which vanilla's turning would trail by up to 75 degrees,
     * and turns his back by an eighth of a turn a tick. The round is counted from when the client learns of it, 2 ticks on:
     * the server sends a change a tick late, and a body is drawn up to a tick behind. It trails by the packet's way alone.
     */
    @Override
    public void tick() {
        super.tick();
        turned = act() == TURNS ? Math.max(turned, 2) + 1 : 0;
        if (level().isClientSide && windingUp()) {
            turnTo(Vec3.directionFromRotation(0.0F, Mth.approachDegrees(yBodyRotO, handAt(turned), 45.0F)));
        }
        if (level() instanceof ServerLevel server) {
            if (act() == CHOKES && (isBeaten() || server.getGameTime() >= chokesUntil)
                    || act() == CHANGES && (climbed >= RELEASE_TICKS || !isImmobile())) {
                endWindUp();
            } else if (act() == CHOKES) {
                SpiritSenses.particles(server, ResurreccionEvents.dust(PALE), getX(), getY(0.6), getZ(), 4, 0.3, 0.4, 0.3, 0);
            } else if (act() == CHANGES) {
                double high = ++climbed * 2.2 / RELEASE_TICKS;
                SpiritSenses.particles(server, ResurreccionEvents.dust(PALE), getX(), getY() + high * 0.5, getZ(), 12, 0.35,
                        high * 0.25, 0.35, 0.0);
            }
            keepRing(server);
            breath.tick(server);
        }
    }

    /** Heard as it opens and as it shuts; and open, its edge is seen and his foes in it are slowed, ten ticks at a time. */
    private void keepRing(ServerLevel server) {
        if (open != ringOpen()) {
            open = !open;
            SpiritSenses.play(this, ModSounds.BARAGGAN_RING.get(), getSoundSource(), 1.5F, open ? 1.0F : 0.7F, false);
        }
        if (open) {
            edge(server);
            if (tickCount % 5 == 0) {
                foesInRing().forEach(foe -> HushEffect.give(foe, this));
            }
        }
    }

    /** How far his ring reaches in his form now. */
    private double ring() {
        return isReleased() ? RELEASED_RING : RING;
    }

    /**
     * Whether his ring is open: while he is up. Neither Bakudō nor Sekkiseki shuts it, as it is no art of his hands nor a
     * shot that stone could undo; what holds him whole does, a Negación or a Caja ({@link #isImmobile}).
     */
    private boolean ringOpen() {
        return !isBeaten() && !isImmobile();
    }

    /** Whether any height of this creature is in his ring, which begins at his feet: one on a lower step of his dais is. */
    private boolean inRing(Entity each) {
        Vec3 off = each.position().subtract(position());
        return each.level() == level() && off.horizontalDistance() <= ring() && off.y < RING_HEIGHT
                && off.y + each.getBbHeight() > 0.0;
    }

    /** Whether this place on the floor is in his ring, and that open. */
    boolean inRing(Vec3 at) {
        return ringOpen() && at.subtract(position()).horizontalDistance() <= ring();
    }

    /** Whom he may fight of those in his ring: no Número, no villager, nobody in creative. */
    private List<LivingEntity> foesInRing() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(ring()),
                each -> inRing(each) && canAttack(each) && CeroBeam.mayStrike(this, each));
    }

    /** Two motes a tick of the 38 about its edge, or 44 released, a block apart, a hand over whatever floor is there. */
    private void edge(ServerLevel server) {
        int side = isReleased() ? 22 : 19;
        for (int half = 0; half < 2; half++) {
            Vec3 at = position().add(Vec3.directionFromRotation(0.0F, (tickCount * 7 % side + side * half) * 180.0F / side)
                    .scale(ring()));
            BlockHitResult floor = SpiritClip.clip(server, new ClipContext(at.add(0.0, 1.5, 0.0), at.add(0.0, -1.5, 0.0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
            SpiritSenses.particles(server, ResurreccionEvents.dust(PALE), at.x, 0.2
                    + (floor.getType() == HitResult.Type.MISS ? at.y : floor.getLocation().y), at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /**
     * A blow is dust when who struck it stands outside his open ring as it lands, wherever it flew from; its soul is told,
     * once a second at most. A command or the void, and a blow that would have passed through him, are not his to stop.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || !ringOpen() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !(source.getEntity() instanceof LivingEntity striker) || inRing(striker)
                || SpiritEvents.cannotTouch(striker, this)) {
            return false;
        }
        Vec3 at = position().add(striker.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize());
        SpiritSenses.particles(server, ResurreccionEvents.dust(PALE), at.x, getY(0.6), at.z, 12, 0.2, 0.3, 0.2, 0.0);
        if (striker instanceof Player soul && tickCount - told.getOrDefault(soul.getUUID(), -20) >= 20) {
            told.put(soul.getUUID(), tickCount);
            soul.displayClientMessage(Component.translatable("message.bleach.baraggan.dust").withStyle(ChatFormatting.GRAY),
                    true);
        }
        return true;
    }

    /** Lays so many more of his years on this creature. A soul is told plainly, the first time, what enough of them do. */
    void ages(LivingEntity foe, int years) {
        if (YearsEffect.give(foe, years, this) >= GIVES_BACK && foe instanceof Player soul && aged.add(soul.getUUID())) {
            soul.displayClientMessage(Component.translatable("message.bleach.baraggan.years").withStyle(ChatFormatting.GRAY),
                    true);
        }
    }

    /**
     * A blow that took health of his, from one who carries enough of his years, gives them back to him. One that brought
     * his release or his fall gives none, nor does one while he chokes: who struck it keeps them.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        byte form = form();
        boolean landed = super.hurt(source, amount);
        if (getHealth() < before && isAlive() && !isBeaten() && form() == form && act() != CHOKES
                && level() instanceof ServerLevel server && source.getEntity() instanceof LivingEntity giver
                && YearsEffect.of(giver) >= GIVES_BACK) {
            chokes(server, giver);
        }
        return landed;
    }

    /**
     * Its years go, he drops all he does and chokes, and last they do him their harm, as a blow of its own that may bring his
     * fall. What a great difference of reiatsu would take is put on first, so a small soul's years do him as much.
     */
    private void chokes(ServerLevel server, LivingEntity giver) {
        double harm = BleachConfig.get(BleachConfig.BARAGGAN_YEARS_RETURNED) * YearsEffect.of(giver);
        giver.removeEffect(ModEffects.YEARS);
        stopAll();
        setAct(CHOKES, getYRot());
        chokesUntil = server.getGameTime() + CHOKE_TICKS;
        SpiritSenses.play(this, ModSounds.BARAGGAN_BREATH.get(), getSoundSource(), 2.0F, 1.5F, false);
        hurt(CeroBeam.sourceOf(server, giver, null, new CeroBeam.Kind(RETURNED_DAMAGE, true, 1)),
                (float) harm / SoulLogic.reiatsuDamageMultiplier(SoulLogic.reiatsu(giver) * QuincyLogic.reiatsuFactor(giver),
                        SoulLogic.reiatsu(this)));
    }

    /** Whatever he was at ends with his goals, a choke too, which none of them holds, and what lies of his breath. */
    @Override
    protected void stopAll() {
        endWindUp();
        breath.clear();
        super.stopAll();
    }

    /** Held as he releases, he is drawn sealed yet, as dust climbs round him; it falls, and he is a king of bone. */
    @Override
    public void release(int untouchableTicks) {
        byte form = form();
        super.release(untouchableTicks);
        if (form() != form && untouchableTicks > 0) {
            climbed = 0;
            setAct(CHANGES, getYRot());
        }
    }

    /** His released share is the config's, {@code baraggan_released_health_share}, read as he releases. */
    @Override
    protected float healthShare(byte form) {
        return form == SEALED ? super.healthShare(form)
                : (float) BleachConfig.get(BleachConfig.BARAGGAN_RELEASED_HEALTH_SHARE);
    }

    /** His coat, until the hold of his release is over. */
    @Override
    public ArmorMaterial.Layer uniform() {
        return act() == CHANGES ? look().uniform() : super.uniform();
    }

    /** Released, his taunt is another. */
    @Override
    protected void say(List<? extends Player> souls, String line) {
        super.say(souls, isReleased() && line.equals("taunt") ? "taunt_released" : line);
    }

    /**
     * Sealed, with a foe but none within his axe's reach for {@code baraggan_sonido_seconds}, he is 2.5 off the one he hunts
     * by one Sonído; it is the kind's, over open ground, so he comes on the side he was seen on. Kept from it, or with
     * the one he hunts past its reach and these 2.5, some 18 off, he walks on.
     * While the one he hunts is past his axe, the nearest in his ring is the one he hunts, so none there shields another.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() != null && distanceTo(getTarget()) > HandOfTheClockGoal.REACH) {
            foesInRing().stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(this::setTarget);
        }
        LivingEntity foe = getTarget();
        alone = foe == null || !foe.isAlive() || foeWithin(HandOfTheClockGoal.REACH) ? 0 : alone + 1;
        borne = alone > 0 && inRing(foe) ? borne + 1 : 0;
        int wait = BleachConfig.get(BleachConfig.BARAGGAN_SONIDO_SECONDS) * 20;
        if (wait > 0 && alone >= wait && alone % 10 == 0 && !isReleased() && mayFight()) {
            Vec3 toward = foe.position().subtract(position());
            double step = toward.horizontalDistance() - 2.5;
            super.sonido(toward, step, Math.max(1.0, step - 0.5));
        }
    }

    /** To every other call, no: he steps neither aside from a blow, nor up to his foe, nor away, and released not at all. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return false;
    }

    /** Whether anyone he may strike, the one he hunts or another, is so near him. */
    boolean foeWithin(double reach) {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach),
                each -> distanceTo(each) <= reach && CeroBeam.mayStrike(this, each)).isEmpty();
    }

    @Override
    protected boolean strikesByHand() {
        return false;
    }

    @Override
    public boolean raisesArm(boolean main) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(windingUp() ? HandOfTheClockGoal.REACH : 0.0);
    }

    /** No Cero, in any form: every Cero's goal asks this before it begins one. */
    @Override
    public boolean keepsCharging() {
        return false;
    }

    /** No Bala, in any form: his arts go on to his Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }

    /**
     * Holds him while he has a foe, so that he never strolls: he walks to it, 2 blocks a second (a step goes by the square of
     * its speed) in either form, whatever a release adds, though not whatever slows him, and stands facing it with any within
     * his axe's reach, or while he bears it in his ring. At half pace a soul still outwalks him, by 0.16 a second: it is
     * never held. One that carries his years might not, so to it he never walks.
     */
    private final class WalkGoal extends Goal {
        WalkGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && mayFight();
        }

        @Override
        public void tick() {
            LivingEntity foe = getTarget();
            if (foe == null || alone == 0 || borne > 0 && borne < BEARS_TICKS || YearsEffect.of(foe) > 0) {
                getNavigation().stop();
            } else if (tickCount % 10 < 2) {
                AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
                AttributeModifier haste = speed.getModifier(ArrancarLogic.SPEED_ID);
                getNavigation().moveTo(foe, 0.2152 / Math.max(speed.getValue(),
                        speed.getBaseValue() * (haste == null ? 1.0 : 1.0 + haste.amount())));
            }
            if (foe != null) {
                getLookControl().setLookAt(foe, 10.0F, 30.0F);
            }
        }
    }
}
