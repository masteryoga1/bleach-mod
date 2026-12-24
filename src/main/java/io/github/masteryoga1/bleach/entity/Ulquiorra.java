package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Sonido;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ulquiorra Cifer, the Cuarta Espada: thin and very pale, with short, untidy black hair, half a horned helmet on the left of
 * his head, a green line down his face from each eye and his hole at his throat, in a long white coat with a high collar
 * and two tails. He is kept at his post on the terrace about the fifth tower ({@code EspadaKeeper.ULQUIORRA}), on real
 * night, and an operator's summons may make another.
 *
 * <p>He has to be made to draw ({@link #hasDrawn}): until then he walks, a hand in his pocket, strikes by hand and takes no
 * Sonído. Either way his free hand comes up now and then to a foe near him and turns one full blow from before him
 * ({@link #catches}); and however it falls, he is open for a second.
 *
 * <p>His ground ends in a drop, as no other's does, and he may leave it: a hard blow lifts him over the rail, or he goes
 * after a foe, as any mob with one drops as far as its health would bear. The frame walks him home only with no foe, and
 * only where his path finds one of the two stairs; his Sonído never climbs. So he goes home by himself
 * ({@link #mustGoBack}).
 */
public class Ulquiorra extends NamedEspada {
    /** How long he may be off his ground at home before he is set back at his post, in ticks: 2 seconds. */
    public static final int OFF_GROUND_TICKS = 40;
    /** His blade's name, and his Cero as he fires it sealed, brighter. */
    static final int BLADE_GREEN = 0x3FBF7F, CERO_GREEN = 0x5CF08C;
    /** What he holds up to be seen: nothing, his free hand open to turn a blow, or its finger as his Cero gathers there. */
    public static final byte NOTHING = 0, HAND = 1, FINGER = 2;
    private static final EntityDataAccessor<Byte> DATA_WINDS =
            SynchedEntityData.defineId(Ulquiorra.class, EntityDataSerializers.BYTE);
    /** His hand is up this long at most, and once it falls he strikes nothing for this long, in ticks. */
    public static final int HAND_UP_TICKS = 30, HAND_OPEN_TICKS = 20;
    /** How near a foe it comes up to; and the share of his pace he has undrawn, 3.2 blocks a second to a soul's 4.3. */
    public static final double HAND_REACH = 6.0, WALK = 0.7;
    /**
     * His shove: this far, and down this fast, over a leap's height (1.25); and at home none that would end further out from
     * the axis than this, 1.3 short of the nearest face of his terrace's rail.
     */
    public static final double SHOVE = 1.5, SHOVE_DOWN = 1.3, SHOVE_WITHIN = 27.0;
    /** His fingertip, past where a hand of his is taken to be, along his gaze and up: an arm held out at the shoulder. */
    private static final double FINGERTIP = 0.2;
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("ulquiorra_uniform"));
    /**
     * The fourth seat, 2,400 maximum reiryoku and 480 health, over Nnoitra's. An Adjuchas's origin only because a row needs
     * one: what Hollow he was is told nowhere. His hole is at his throat, and his coat hides his number. He names no
     * release, so he is one phase, with a Privaron Espada's numbers and no Gran Rey Cero. His sealed blade is model 7.
     */
    public static final Row ROW = new Row(4, HollowTier.ADJUCHAS, 2_400.0F, BleachConfig.ULQUIORRA_HEALTH,
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.PURPLE, EspadaGround.ULQUIORRA,
            new Look(0, null, UNIFORM, UNIFORM, "murcielago", BLADE_GREEN, 7, 4), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks on end he has been off his ground at home; never saved. */
    private int offGround;
    /** The game times his hand falls by itself, may come up again, and he strikes again after it. Never saved. */
    private long handUntil, handReadyAt, strikesAt;
    /** Whether he has said that he draws, since he was last whole. */
    private boolean toldDraw;

    public Ulquiorra(EntityType<? extends Ulquiorra> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WINDS, NOTHING);
    }

    /**
     * Whether he has his sword in his hand: released, or at {@code ulquiorra_draw_share} of his health or under. Both sides,
     * as his health is synced and so is the server's config: no state of his own, so mended over it he has put it up again.
     */
    public boolean hasDrawn() {
        return isReleased() || getHealth() <= getMaxHealth() * BleachConfig.get(BleachConfig.ULQUIORRA_DRAW_SHARE);
    }

    /** Until he draws, his blow has {@code ulquiorra_hand_share} of his strength, and his pace {@link #WALK} of itself. */
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        double value = super.getAttributeValue(attribute);
        // These two first: whether he has drawn asks his greatest health, an attribute too.
        double share = attribute == Attributes.ATTACK_DAMAGE ? BleachConfig.get(BleachConfig.ULQUIORRA_HAND_SHARE)
                : attribute == Attributes.MOVEMENT_SPEED ? WALK : 1.0;
        return share == 1.0 || hasDrawn() ? value : value * share;
    }

    /** Until he draws he takes none, for any cause. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return hasDrawn() && super.sonido(direction, distance, minDistance);
    }

    /** The frame's; and the blow that makes him draw, unless it fells him, is answered by his line, once in a fight. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean byHand = !hasDrawn();
        boolean landed = super.hurt(source, amount);
        if (byHand && !toldDraw && hasDrawn() && isAlive() && !isBeaten() && level() instanceof ServerLevel server) {
            toldDraw = true;
            say(audience(server), "draw");
        }
        return landed;
    }

    /** Which of those he holds up. Both sides. */
    public byte winds() {
        return entityData.get(DATA_WINDS);
    }

    /** Server side; public for the tests and the smoke test. */
    public void setWinds(byte shown) {
        entityData.set(DATA_WINDS, shown);
    }

    /** His free arm alone, while its hand is up. */
    @Override
    public boolean raisesArm(boolean main) {
        return !main && winds() == HAND;
    }

    /**
     * What his free hand does at this game time, each tick he thinks. Sealed, it comes up to a foe near him unless it was up
     * too lately; a Cero gathering in it, or a bind on his arms, keeps it down or puts it down. Server side; public for the
     * tests.
     */
    public void keepHand(long now) {
        byte shown = winds();
        LivingEntity foe = getTarget();
        boolean free = charging == null && !isReleased() && !BakudoEffect.bound(this);
        if (shown == HAND && (!free || now >= handUntil)) {
            lowerHand(now);
        } else if (shown == FINGER && charging == null) {
            setWinds(NOTHING);
        } else if (shown == NOTHING && charging != null) {
            setWinds(FINGER);
        } else if (shown == NOTHING && free && now >= handReadyAt && foe != null && foe.isAlive()
                && closerThan(foe, HAND_REACH)) {
            handUntil = now + HAND_UP_TICKS;
            setWinds(HAND);
        }
    }

    /** Puts it down, for {@code ulquiorra_hand_seconds}, the first {@link #HAND_OPEN_TICKS} of which leave him open. */
    private void lowerHand(long now) {
        setWinds(NOTHING);
        handReadyAt = now + 20L * BleachConfig.get(BleachConfig.ULQUIORRA_HAND_SECONDS);
        strikesAt = now + HAND_OPEN_TICKS;
    }

    /** No foe is, just after his hand fell: so he does not so much as swing at one. */
    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity foe) {
        return level().getGameTime() >= strikesAt && super.isWithinMeleeAttackRange(foe);
    }

    /**
     * Sealed, his hand up, he turns a creature's own blow, fist or blade, struck from within 60 degrees of where he looks: a
     * full one with a clang, shoving its striker, and his hand is spent; a light one, clicked fast or most of a sword's side
     * blows, and it stays, so that opens nothing. An art, an arrow and a blow from behind land, as does one inside his
     * immunity after a blow. Server side, anywhere.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || winds() != HAND || isReleased() || !isAlive()
                || !BakudoEffect.ownBlow(source) || !(source.getEntity() instanceof LivingEntity striker)
                || invulnerableTime > Grimmjow.IMMUNE_ABOVE || BakudoEffect.bound(this) || BakudoEffect.bound(striker)
                || SpiritEvents.cannotTouch(striker, this) || !CajaNegacion.sees(this, striker)) {
            return false;
        }
        boolean full = !(striker instanceof Player soul) || Grimmjow.fullSwing(soul, amount);
        float light = full ? 0.0F : 0.4F;
        SpiritSenses.play(this, ModSounds.ULQUIORRA_HAND.get(), getSoundSource(), 1.0F - light, 1.0F + light, false);
        if (!full) {
            return true;
        }
        lowerHand(server.getGameTime());
        swing(InteractionHand.OFF_HAND);
        Vec3 hand = hand(getMainArm().getOpposite(), 1.0F);
        SpiritSenses.particles(server, ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 12, 0.15, 0.15, 0.15, 0.0);
        Vec3 shove = shove(striker.position(), striker.position().subtract(position()), striker.onGround(),
                server.dimension() == BleachWorlds.HUECO_MUNDO);
        if (!shove.equals(Vec3.ZERO)) {
            striker.setDeltaMovement(shove);
            striker.hurtMarked = true;
        }
        return true;
    }

    /**
     * The motion his shove gives a striker who stands here, this way across the ground: {@link #SHOVE} blocks and never up.
     * On plain ground a body keeps 0.546 of its pace each tick, so it goes 2.2 times its first step; one in the air is set
     * down by that step, whose drop is moved before its way across, and goes 3 times it. No motion where it would end near
     * the rail at home: one course of it stops only what is on the floor and steps up less than a block.
     */
    public static Vec3 shove(Vec3 from, Vec3 way, boolean grounded, boolean home) {
        Vec3 flat = new Vec3(way.x, 0.0, way.z).normalize().scale(SHOVE);
        return home && from.add(flat).horizontalDistance() > SHOVE_WITHIN ? Vec3.ZERO
                : flat.scale(grounded ? 1.0 - 0.546 : 1.0 / 3.0).subtract(0.0, SHOVE_DOWN, 0.0);
    }

    /** The tip of his free hand's finger, held out along his gaze, short of a wall: his Cero and Bala leave it. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        double out = FINGERTIP * getScale();
        return shortOfWall(hand(getMainArm().getOpposite(), partialTick).add(getViewVector(partialTick).scale(out))
                .add(0.0, out, 0.0), partialTick);
    }

    @Override
    protected InteractionHand firingHand() {
        return InteractionHand.OFF_HAND;
    }

    /** A Bala puts his hand down, as it leaves it. */
    @Override
    public boolean fireBala(LivingEntity target) {
        boolean fired = super.fireBala(target);
        if (fired && winds() == HAND) {
            lowerHand(level().getGameTime());
        }
        return fired;
    }

    @Override
    protected void falls(ServerLevel server) {
        setWinds(NOTHING);
    }

    /** The frame's, at home or away, in his green. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec(spec.damage(), spec.range(), spec.radius(), spec.blastRadius(), spec.blastShare(),
                spec.maxBlocks(), spec.knockback(), CERO_GREEN, spec.chargeTicks(), spec.aimLockTicks(), spec.breaksBlocks());
    }

    /**
     * Whether, in Hueco Mundo, this long off his ground sends him home from this cell: 2 seconds anywhere off it, in the
     * doorway too, and never on it, a stair's lowest step included. How high he stands is not asked: his ground says it.
     */
    public static boolean mustGoBack(BlockPos cell, int ticks) {
        return ticks >= OFF_GROUND_TICKS && !onTerrace(cell);
    }

    /** On his ground and within the terrace's round: its columns hold a few cells of bare dome too, at its wall's foot. */
    private static boolean onTerrace(BlockPos cell) {
        return ROW.ground().palace().holds(cell.getX(), cell.getY(), cell.getZ())
                && HuecoMundoPlan.radius(cell.getX(), cell.getZ()) < HuecoMundoPlan.ULQUIORRA_CROWN_RADIUS;
    }

    /** At home he is set back at his post when he must be, once its chunk ticks: in one that does not, he would be lost. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        keepHand(level().getGameTime());
        toldDraw &= getHealth() < getMaxHealth();
        offGround = level().dimension() != BleachWorlds.HUECO_MUNDO || isBeaten() || onTerrace(blockPosition())
                ? 0 : offGround + 1;
        Vec3 post = ROW.ground().post();
        if (mustGoBack(blockPosition(), offGround) && level() instanceof ServerLevel server
                && server.isPositionEntityTicking(BlockPos.containing(post))) {
            setBack(server, post);
        }
    }

    /**
     * Stands him at this post at once, off whatever he rides, his fall and his motion ended, in a Sonído's dust where he was
     * and where he is. His foe and the harm done him stay, so the fight goes on. Public for the tests.
     */
    public void setBack(ServerLevel server, Vec3 post) {
        Vec3 start = position();
        stopRiding();
        teleportTo(post.x, post.y, post.z);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        Sonido.effects(server, start);
        Sonido.effects(server, post);
    }
}
