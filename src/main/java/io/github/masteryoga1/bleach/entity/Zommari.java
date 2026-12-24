package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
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
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Zommari Rureaux, the Séptima Espada: dark-skinned, his head shaved, with a low row of short points over its crown,
 * eight short lines on his brow and a mark at each side of his jaw, small white earrings, a string of white beads, a
 * loose, high-collared white jacket and hakama, and his sealed blade, Brujería, in his hand. He is kept at his post among
 * his hall's pillars ({@code EspadaKeeper.ZOMMARI}), and an operator's summons may make another. He fights with what
 * every Arrancar NPC has, but his Sonído comes again sooner, a blow by hand may find only an image he left
 * ({@link #catches}), and he may stand in five places at once ({@link GemelosGoal}).
 *
 * <p>At half his health he lays his hands together, his head to one side, and releases Brujería ({@link #release}): a skull
 * of a hood, a white covering full of open eyes, and a great ribbed bulb where his legs were. From then on the swiftest of
 * them takes no step but a walk: he leaves no image and never stands in five places. His eyes are what is to be feared
 * then: one of the seven opens on a soul and takes its leg, or near him its blade hand ({@link AmorGoal}), for as long as
 * it sees it ({@link #tick}) and no blow shuts it ({@link #hurt}).
 *
 * <p>At two fifths, once, the ribs of the bulb shut over him: El Embrión ({@link #shell}). It costs him the eyes of his
 * body; his brow's open in their place, and take the leg and the hand together, for less long.
 */
public class Zommari extends NamedEspada {
    /** His width, height and eyes released, in blocks at his size of 1, and his pace then, as a share of his sealed. */
    public static final float RELEASED_WIDTH = 1.8F, RELEASED_HEIGHT = 3.5F, RELEASED_EYES = 3.1F, RELEASED_PACE = 0.4F;
    private static final EntityDimensions RELEASED_SIZE =
            EntityDimensions.scalable(RELEASED_WIDTH, RELEASED_HEIGHT).withEyeHeight(RELEASED_EYES);
    /**
     * The great eyes of his release. The middle of each is this far to his left, up from his feet and ahead of him, in
     * blocks at his size of 1, before what bears it and still as his body stands; it looks this far round from ahead to his
     * right, in radians, and is this wide, in blocks. His look draws each from here, a part by itself. The last is the eight
     * of his brow, taken as one: his head bears and turns it, and it opens once the seven have shut for good.
     */
    public enum Eye {
        THROAT(0.0F, 2.76F, 0.35F, 0.0F, 0.25F),
        RIGHT_SHOULDER(-0.42F, 2.94F, 0.26F, 0.2F, 0.25F), LEFT_SHOULDER(0.42F, 2.94F, 0.26F, -0.2F, 0.25F),
        RIGHT_CHEST(-0.16F, 2.5F, 0.23F, 0.0F, 0.25F), LEFT_CHEST(0.16F, 2.5F, 0.23F, 0.0F, 0.25F),
        RIGHT_BULB(-0.54F, 1.1F, 0.74F, Mth.TWO_PI / 10.0F, 0.48F), LEFT_BULB(0.54F, 1.1F, 0.74F, -Mth.TWO_PI / 10.0F, 0.48F),
        BROW(0.0F, 3.24F, 0.28F, 0.0F, 0.5F);

        public final float left, up, ahead, turn, width;

        Eye(float left, float up, float ahead, float turn, float width) {
            this.left = left;
            this.up = up;
            this.ahead = ahead;
            this.turn = turn;
            this.width = width;
        }
    }

    /** The cut of his uniform, and his covering, with nothing on the legs he then has not. Declared before his row. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("zommari_uniform")),
            COVERING = new ArmorMaterial.Layer(BleachMod.id("zommari_uniform"), "_released", false);
    /**
     * The seventh seat and 1,800 maximum reiryoku, between Szayelaporro's and Grimmjow's, as his health is ({@code
     * [bosses.espada] zommari_health}). An Adjuchas's origin only because a row needs one: what Menos he was is stated
     * nowhere, nor claimed anywhere here. His number's place was found in no source, so no mark is drawn on him. His bar
     * is yellow, his ground his hall, and Brujería's name in the amber of his eyes, drawn in the Arrancar blade's model 5.
     * His one release comes at half his health and leaves him as much as he had; his bar is pink from then on. His numbers
     * are a Privaron Espada's in both forms, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(7, HollowTier.ADJUCHAS, 1_800.0F, BleachConfig.ZOMMARI_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PINK, EspadaGround.ZOMMARI,
            new Look(-1, null, UNIFORM, COVERING, "brujeria", 0xE3B34F, 5, 7), List.of(RELEASE_SHARE), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);
    /** The damage type of the blades of his five. */
    public static final ResourceKey<DamageType> GEMELOS_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("gemelos"));
    /** Which art he winds up to, for the clients: none, his five, or an eye. Never saved. */
    static final byte NOTHING = 0, GEMELOS = 1, AMOR = 2;
    static final EntityDataAccessor<Byte> DATA_ART = SynchedEntityData.defineId(Zommari.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_EYE =
            SynchedEntityData.defineId(Zommari.class, EntityDataSerializers.BYTE);
    /** El Embrión, for his look too, never saved: still to come, shut over him, or spent, with his brow's eyes open. */
    public static final byte WHOLE = 0, SHUT = 1, SPENT = 2;
    private static final EntityDataAccessor<Byte> DATA_EMBRION =
            SynchedEntityData.defineId(Zommari.class, EntityDataSerializers.BYTE);
    /** The share of his health at which it shuts, and how long its ribs take to close, in ticks. */
    private static final float EMBRION_SHARE = 0.4F, RIBS_CLOSE = 10.0F;
    /** For how many ticks he begins no art once it is broken, and for how many his brow holds a soul at most. */
    private static final int BROKEN_TICKS = 100, BROW_TICKS = 40;
    /** How far an eye reaches, in blocks. */
    private static final double AMOR_REACH = 20.0;
    /** How wide an open eye is to a blow, in blocks at his size of 1. */
    private static final double EYE_BOX = 0.7;
    /** For how many ticks after an eye takes a limb he begins no Cero and no Bala. */
    private static final int REST_TICKS = 40;
    /** How long an image he leaves at a blow stands, in ticks. */
    private static final int IMAGE_TICKS = 20;
    /** The white motes that climb about him as he releases: in how many places, and how many turns they make. */
    private static final int SWIRL = 60, TURNS = 3;

    /** The age at which his hands part again, on a client: past from the first for one who did not see him release. */
    private int partsAt;
    /** The age at which El Embrión last changed, on either side, and the harm of the blows that have landed on it. */
    private int shutAt;
    private float borne;
    /** Whose limb his open eye holds, if anyone's, by which effects and for how many ticks it has. On the server. */
    @Nullable
    private Player taken;
    private List<Holder<MobEffect>> limbs = List.of();
    private int heldFor;
    /** The game time from which he may begin a Cero or a Bala again. */
    private long restsUntil;

    public Zommari(EntityType<? extends Zommari> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ART, NOTHING);
        builder.define(DATA_EYE, NOTHING);
        builder.define(DATA_EMBRION, WHOLE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_EMBRION.equals(key)) {
            shutAt = tickCount;
        }
    }

    /** His own goals after his Cero's, at its priority, so that one wins a tie. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GemelosGoal(this));
        goalSelector.addGoal(1, new AmorGoal(this));
    }

    @Override
    public boolean windingUp() {
        return entityData.get(DATA_ART) != NOTHING;
    }

    @Override
    protected void endWindUp() {
        entityData.set(DATA_ART, NOTHING);
        if (taken == null) {
            open(0);
        }
    }

    /**
     * A blow that harms him while the five of him stand ends them at once, with nothing struck. One aimed at his open eye
     * ({@link #atEye}), whoever's it is, shuts it, so it takes nothing, or lets go what it holds; one anywhere else does not.
     * El Embrión lets a share of a blow by, before his floor is asked, and breaks at so much harm as struck; what passes
     * invulnerability passes it whole.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean shell = embrion() == SHUT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY), aimed = atEye(source);
        boolean landed = super.hurt(source,
                shell ? (float) (amount * BleachConfig.get(BleachConfig.ZOMMARI_EMBRION_HARM)) : amount);
        if (getHealth() < before && (aimed || entityData.get(DATA_ART) == GEMELOS)) {
            taken = null;
            endWindUp();
        }
        if (shell && landed && (borne += amount) >= BleachConfig.get(BleachConfig.ZOMMARI_EMBRION_HEALTH)) {
            artsFreeAt = level().getGameTime() + BROKEN_TICKS;
            unshut();
        }
        return landed;
    }

    /**
     * Whether this harm comes at his open eye: a projectile's flight, or the look of the player whose blow or art it is,
     * from before the eye through a box {@link #EYE_BOX} wide about it. The line is followed on into him, as an arrow's
     * tick may end between his skin and the eye; one from behind the eye meets the rest of him first, and is no blow at it.
     * Nor is what thorned armour gives him back for a blow of his own.
     */
    private boolean atEye(DamageSource source) {
        boolean flies = source.getDirectEntity() instanceof Projectile;
        Entity by = flies ? source.getDirectEntity() : source.getEntity();
        if (eye() == 0 || !flies && !(by instanceof Player) || source.is(DamageTypes.THORNS)) {
            return false;
        }
        Vec3 from = flies ? by.position() : by.getEyePosition();
        Vec3 way = flies ? by.getDeltaMovement() : by.getViewVector(1.0F);
        Vec3 at = eyeSpot(eye(), 1.0F);
        Eye his = Eye.values()[eye() - 1];
        Vec3 looks = Vec3.directionFromRotation(0.0F, (his == Eye.BROW ? yHeadRot : yBodyRot) + his.turn * Mth.RAD_TO_DEG);
        double wide = EYE_BOX * getScale();
        return way.dot(looks) < 0.0 && HollowMask.meets(AABB.ofSize(at, wide, wide, wide), from,
                from.add(way.normalize().scale(from.distanceTo(at) + wide)));
    }

    /** No Cero of his begins in the rest after an eye has taken a limb, so none is a sure one; none gathers as it takes. */
    @Override
    public boolean keepsCharging() {
        return embrion() != SHUT && level().getGameTime() >= restsUntil && super.keepsCharging();
    }

    /** Nor does a Bala leave him in that rest. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return embrion() != SHUT && level().getGameTime() >= restsUntil && super.fireBala(target);
    }

    /** Shut in El Embrión he stands as in his release's hold: no goal of his runs, so no step, no blow and no art. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || embrion() == SHUT;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isReleased() ? RELEASED_SIZE : super.getDefaultDimensions(pose);
    }

    /** Of an age already, he releases before their eyes; one a client first sees released comes to it so, unaged. */
    @Override
    protected void formChanged() {
        refreshDimensions();
        partsAt = tickCount > 0 ? tickCount + RELEASE_TICKS : 0;
    }

    /** Whether his hands are laid together and his head is to one side, as while his release holds him. Client side. */
    public boolean folded() {
        return isReleased() && tickCount < partsAt;
    }

    /**
     * White motes climb about him in a swirl as he calls it, he says a word more, and instead of the pace every other's
     * release gains, he keeps {@link #RELEASED_PACE} of his sealed.
     */
    @Override
    public void release(int untouchableTicks) {
        boolean sealed = !isReleased();
        super.release(untouchableTicks);
        if (!sealed || !isReleased() || !(level() instanceof ServerLevel server)) {
            return;
        }
        AttributeInstance pace = getAttribute(Attributes.MOVEMENT_SPEED);
        if (pace != null) {
            pace.addOrUpdateTransientModifier(new AttributeModifier(ArrancarLogic.SPEED_ID, RELEASED_PACE - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        for (int i = 0; i < SWIRL; i++) {
            float up = (i + 0.5F) / SWIRL, way = up * TURNS * Mth.TWO_PI;
            SpiritSenses.particles(server, ResurreccionEvents.dust(0xFFFFFF), getX() + Mth.sin(way) * RELEASED_WIDTH * 0.7,
                    getY() + up * RELEASED_HEIGHT, getZ() + Mth.cos(way) * RELEASED_WIDTH * 0.7, 1, 0.05, 0.05, 0.05, 0.0);
        }
        say(hearers(server), "still");
    }

    /** Which of his great eyes is open, as its place in {@link Eye} counted from 1, or 0 for none. Both sides. */
    public int eye() {
        return entityData.get(DATA_EYE);
    }

    /** Opens this eye of his, or shuts it with 0. Public for the smoke test, where one stands open and holds no one. */
    public void open(int eye) {
        entityData.set(DATA_EYE, (byte) eye);
    }

    /** Where the middle of this eye is, open or not, this far through the tick: on both sides, as its bearer is turned. */
    public Vec3 eyeSpot(int eye, float partialTick) {
        Eye his = Eye.values()[eye - 1];
        Vec3 at = new Vec3(his.left, his.up, his.ahead);
        float way = Mth.rotLerp(partialTick, yBodyRotO, yBodyRot);
        if (his == Eye.BROW) {
            // Nodding about his neck, 2.85 up.
            at = at.subtract(0.0, 2.85, 0.0).xRot(-getViewXRot(partialTick) * Mth.DEG_TO_RAD).add(0.0, 2.85, 0.0);
            way = getViewYRot(partialTick);
        }
        return getPosition(partialTick).add(at.scale(getScale()).yRot(-way * Mth.DEG_TO_RAD));
    }

    /** How El Embrión stands: {@link #WHOLE}, {@link #SHUT} or {@link #SPENT}. Both sides. */
    public byte embrion() {
        return entityData.get(DATA_EMBRION);
    }

    /** Sets that and no more. Public for the smoke test, where one stands with his brow's eyes open. */
    public void embrion(byte state) {
        entityData.set(DATA_EMBRION, state);
    }

    /** How far the ribs have closed over him, from 0 to 1, at this age in ticks; they fall open at once. Client side. */
    public float shuts(float age) {
        return embrion() == SHUT ? Mth.clamp((age - shutAt) / RIBS_CLOSE, 0.0F, 1.0F) : 0.0F;
    }

    /**
     * El Embrión, asked every tick: the first at which he is released, at or under {@link #EMBRION_SHARE} of his health,
     * neither held nor at an art or a Cero, with a foe or none. What an eye held is let go, his goals stop as at his release,
     * and he is shut in for {@code zommari_embrion_ticks}, whatever holds him meanwhile. With 0 it is over as it comes.
     */
    private void shell(ServerLevel server) {
        int ticks = BleachConfig.get(BleachConfig.ZOMMARI_EMBRION_TICKS);
        if (embrion() == WHOLE && isReleased() && getHealth() <= getMaxHealth() * EMBRION_SHARE && !isBeaten()
                && !isImmobile() && !BakudoEffect.held(this) && !windingUp() && charging == null) {
            goalSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning).toList().forEach(WrappedGoal::stop);
            getNavigation().stop();
            taken = null;
            open(0);
            embrion(ticks > 0 ? SHUT : SPENT);
            if (ticks > 0) {
                say(hearers(server), "embrion");
                SpiritSenses.play(this, ModSounds.ZOMMARI_EMBRION_SHUTS.get(), getSoundSource(), 1.0F, 1.0F, false);
            }
        }
        if (embrion() == SHUT && (isBeaten() || tickCount - shutAt >= ticks)) {
            unshut();
        }
    }

    /** Its end, whichever it is: it never shuts again, and from now on his brow's eyes open and no others. */
    private void unshut() {
        embrion(SPENT);
        SpiritSenses.play(this, ModSounds.ZOMMARI_EMBRION_OPENS.get(), getSoundSource(), 1.0F, 1.0F, false);
    }

    /**
     * Whether an eye looking from here may take this soul's limb, or still hold it: he is released, neither beaten nor in a
     * Bakudō; it is one he may harm, in reach on his ground and in no Negación; and between them is no block, no Dankū that
     * would stop a Hadō and no other body but what it rides. His images are no creatures, so none counts.
     */
    boolean mayTake(@Nullable Player soul, Vec3 from) {
        if (soul == null || !isReleased() || !isAlive() || isBeaten() || isImmobile() || BakudoEffect.bound(this)
                || BakudoEffect.held(this) || soul.level() != level() || distanceTo(soul) > AMOR_REACH
                || !onHisGround(soul) || !canAttack(soul) || !CeroBeam.mayStrike(this, soul) || isAlliedTo(soul)
                || Negacion.held(soul)) {
            return false;
        }
        Vec3 eyes = soul.getEyePosition();
        ClipContext sight = new ClipContext(from, eyes, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
        return SpiritClip.clip(level(), sight).block().getType() == HitResult.Type.MISS
                && !DankuWall.shelters(level(), from, eyes, this, DankuWall.Art.HADO)
                && level().getEntitiesOfClass(LivingEntity.class, new AABB(from, eyes), other -> other != this
                && other != soul && other != soul.getVehicle() && other.isAlive() && !other.isSpectator()
                // A line that begins in a box meets no side of it on its way in, so one over the eye is asked first.
                && (other.getBoundingBox().contains(from) || other.getBoundingBox().clip(from, eyes).isPresent())).isEmpty();
    }

    /** This eye takes these limbs of this soul's, the leg, the hand or both: {@link #tick} holds them, from this tick on. */
    void take(Player soul, int eye, List<Holder<MobEffect>> limbs) {
        taken = soul;
        this.limbs = limbs;
        heldFor = 0;
        restsUntil = level().getGameTime() + REST_TICKS;
        open(eye);
        soul.displayClientMessage(Component.translatable("message.bleach.amor.taken" + (limbs.size() > 1 ? ".both"
                : limbs.contains(ModEffects.AMOR_ARM) ? ".arm" : "")), true);
        SpiritSenses.play(soul, ModSounds.ZOMMARI_AMOR_TAKES.get(), getSoundSource(), 1.0F, 1.0F, false);
    }

    /**
     * The hold, asked every tick as the wind-up was ({@link #mayTake}). Its time over, its sight broken or a limb freed, as
     * by Ransōtengai's threads, the eye shuts, and what is left of the last ten ticks runs out.
     */
    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && !isRemoved()) {
            shell(server);
        }
        if (taken == null || isRemoved()) {
            return;
        }
        int most = BleachConfig.get(BleachConfig.ZOMMARI_AMOR_HOLD_TICKS);
        int left = (limbs.size() > 1 ? Math.min(BROW_TICKS, most) : most) - heldFor;
        if (left <= 0 || heldFor > 0 && !limbs.stream().allMatch(taken::hasEffect) || !mayTake(taken, eyeSpot(eye(), 1.0F))) {
            taken = null;
            open(0);
        } else if (heldFor++ % 5 == 0) {
            for (Holder<MobEffect> limb : limbs) {
                taken.addEffect(new MobEffectInstance(limb, Math.min(10, left), 0, false, false, false), this);
                thread(taken, limb);
            }
        }
    }

    /** A thread of motes from his open eye to this limb of the soul's, a block apart, each further on than the last time. */
    void thread(Player soul, Holder<MobEffect> limb) {
        boolean arm = limb == ModEffects.AMOR_ARM;
        // The hand of a hanging arm: at the main arm's side, and lower than half its height.
        Vec3 side = Vec3.directionFromRotation(0.0F, soul.yBodyRot + (soul.getMainArm() == HumanoidArm.RIGHT ? 90 : -90));
        Vec3 from = eyeSpot(eye(), 1.0F), line = soul.position().add(0.0, soul.getBbHeight() * (arm ? 0.4 : 0.25), 0.0)
                .add(side.scale(arm ? soul.getBbWidth() * 0.6 : 0.0)).subtract(from);
        for (double far = line.length(), at = tickCount % 4 / 4.0; at < far; at++) {
            Vec3 mote = from.add(line.scale(at / far));
            SpiritSenses.particles((ServerLevel) level(), ResurreccionEvents.dust(look().bladeColour()), mote.x, mote.y,
                    mote.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Released he takes none, for any cause. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !isReleased() && super.sonido(direction, distance, minDistance);
    }

    /** His own ({@code [bosses.espada] zommari_sonido_ticks}), not a Privaron Espada's. */
    @Override
    protected int sonidoWait() {
        return BleachConfig.get(BleachConfig.ZOMMARI_SONIDO_TICKS);
    }

    /**
     * Sealed, a creature's own blow by hand finds an image he left: he has stepped behind whoever struck, or aside, and
     * turned to them. It is never chance. It takes a Sonído, so the next blow lands until {@link #sonidoWait} is over since
     * any step of his, as does one where he can step nowhere, one struck while he is bound or held, gathers a Cero or winds
     * up, and one inside his immunity after a blow. An art always finds him. Server side, anywhere.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel) || !BakudoEffect.ownBlow(source)
                || !(source.getEntity() instanceof LivingEntity striker) || isReleased() || !sonidoReady()
                || invulnerableTime > Grimmjow.IMMUNE_ABOVE || charging != null || BakudoEffect.bound(this)
                || BakudoEffect.bound(striker) || SpiritEvents.cannotTouch(striker, this)) {
            return false;
        }
        Vec3 stood = position(), toward = striker.position().subtract(stood), aside = new Vec3(-toward.z, 0.0, toward.x);
        double across = toward.horizontalDistance();
        float faced = yBodyRot;
        // Two blocks past them, a block at least to end clear of them; or else three aside, to one hand or the other.
        if (!sonido(toward, across + 2.0, across + 1.0) && !sonido(aside, 3.0, SONIDO_MIN_STEP)
                && !sonido(aside.reverse(), 3.0, SONIDO_MIN_STEP)) {
            return false;
        }
        SonidoImage.leave(this, stood, faced, IMAGE_TICKS);
        turnTo(striker.position().subtract(position()));
        return true;
    }
}
