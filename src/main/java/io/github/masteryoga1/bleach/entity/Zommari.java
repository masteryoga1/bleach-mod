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
 */
public class Zommari extends NamedEspada {
    /** His width, height and eyes released, in blocks at his size of 1, and his pace then, as a share of his sealed. */
    public static final float RELEASED_WIDTH = 1.8F, RELEASED_HEIGHT = 3.5F, RELEASED_EYES = 3.1F, RELEASED_PACE = 0.4F;
    private static final EntityDimensions RELEASED_SIZE =
            EntityDimensions.scalable(RELEASED_WIDTH, RELEASED_HEIGHT).withEyeHeight(RELEASED_EYES);
    /**
     * The great eyes of his release. The middle of each is this far to his left, up from his feet and ahead of him, in
     * blocks at his size of 1, before what bears it and still as his body stands; it looks this far round from ahead to his
     * right, in radians, and is this wide, in blocks. His look draws each from here, a part by itself.
     */
    public enum Eye {
        THROAT(0.0F, 2.76F, 0.35F, 0.0F, 0.25F),
        RIGHT_SHOULDER(-0.42F, 2.94F, 0.26F, 0.2F, 0.25F), LEFT_SHOULDER(0.42F, 2.94F, 0.26F, -0.2F, 0.25F),
        RIGHT_CHEST(-0.16F, 2.5F, 0.23F, 0.0F, 0.25F), LEFT_CHEST(0.16F, 2.5F, 0.23F, 0.0F, 0.25F),
        RIGHT_BULB(-0.54F, 1.1F, 0.74F, Mth.TWO_PI / 10.0F, 0.48F), LEFT_BULB(0.54F, 1.1F, 0.74F, -Mth.TWO_PI / 10.0F, 0.48F);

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
    /** Whose limb his open eye holds, if anyone's, by which effect and for how many ticks it has. On the server. */
    @Nullable
    private Player taken;
    private Holder<MobEffect> limb = ModEffects.AMOR_LEG;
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
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean aimed = atEye(source), landed = super.hurt(source, amount);
        if (getHealth() < before && (aimed || entityData.get(DATA_ART) == GEMELOS)) {
            taken = null;
            endWindUp();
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
        Vec3 looks = Vec3.directionFromRotation(0.0F, yBodyRot + Eye.values()[eye() - 1].turn * Mth.RAD_TO_DEG);
        double wide = EYE_BOX * getScale();
        return way.dot(looks) < 0.0 && HollowMask.meets(AABB.ofSize(at, wide, wide, wide), from,
                from.add(way.normalize().scale(from.distanceTo(at) + wide)));
    }

    /** No Cero of his begins in the rest after an eye has taken a limb, so none is a sure one; none gathers as it takes. */
    @Override
    public boolean keepsCharging() {
        return level().getGameTime() >= restsUntil && super.keepsCharging();
    }

    /** Nor does a Bala leave him in that rest. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return level().getGameTime() >= restsUntil && super.fireBala(target);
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

    /** Where the middle of this eye is, open or not, this far through the tick: on both sides, as his body is turned. */
    public Vec3 eyeSpot(int eye, float partialTick) {
        Eye his = Eye.values()[eye - 1];
        return getPosition(partialTick).add(new Vec3(his.left, his.up, his.ahead).scale(getScale())
                .yRot(-Mth.rotLerp(partialTick, yBodyRotO, yBodyRot) * Mth.DEG_TO_RAD));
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

    /** This eye takes this limb of this soul's, the leg or the hand: {@link #tick} holds it, from this same tick on. */
    void take(Player soul, int eye, Holder<MobEffect> limb) {
        taken = soul;
        this.limb = limb;
        heldFor = 0;
        restsUntil = level().getGameTime() + REST_TICKS;
        open(eye);
        soul.displayClientMessage(Component.translatable(limb == ModEffects.AMOR_ARM ? "message.bleach.amor.taken.arm"
                : "message.bleach.amor.taken"), true);
        SpiritSenses.play(soul, ModSounds.ZOMMARI_AMOR_TAKES.get(), getSoundSource(), 1.0F, 1.0F, false);
    }

    /**
     * The hold, asked every tick as the wind-up was ({@link #mayTake}). Its time over, its sight broken or the limb freed, as
     * by Ransōtengai's threads, the eye shuts, and what is left of the last ten ticks runs out.
     */
    @Override
    public void tick() {
        super.tick();
        if (taken == null || isRemoved()) {
            return;
        }
        int left = BleachConfig.get(BleachConfig.ZOMMARI_AMOR_HOLD_TICKS) - heldFor;
        if (left <= 0 || heldFor > 0 && !taken.hasEffect(limb) || !mayTake(taken, eyeSpot(eye(), 1.0F))) {
            taken = null;
            open(0);
        } else if (heldFor++ % 5 == 0) {
            taken.addEffect(new MobEffectInstance(limb, Math.min(10, left), 0, false, false, false), this);
            thread(taken, limb);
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
