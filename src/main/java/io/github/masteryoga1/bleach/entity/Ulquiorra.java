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
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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
 * <p>At 0.6 of his health he releases Murciélago: a whole helmet of two horns, long hair, a white robe, two black wings and
 * a lance of light at his right arm, which reaches a block further than his hand. His free hand turns nothing then, and his
 * Cero is Cero Oscuras, black, wide, long and slow to gather ({@link #ceroSpec}). He is no taller, and he does not fly but
 * for one art, his dive ({@link DiveGoal}).
 *
 * <p>At 0.3 of what he has then, his bar as empty as at a fall, comes his Segunda Etapa, a second release with no command,
 * told to nobody before: helmet, robe, lance and dive gone, two long horns up from his brow, black fur on his shoulders,
 * his forearms and his legs, a larger hole in his bare chest, his eyes yellow, his hands bare and a tenth more pace. He
 * keeps the wings and the black Cero, and is still no taller; and he has a long tail, which goes low round him at a foe
 * near him ({@link TailGoal}), and a spear of light for a foe who stands off ({@link LanzaGoal}). Only in it is he beaten.
 *
 * <p>Once in each release he may mend himself, told and soon stopped ({@link MendGoal}). Beaten, he is lifted by no light: a
 * hand held out to the soul who did him the most harm, he goes to dust where he stands ({@link #goes}).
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
    /** Cero Oscuras: loud, bursting and on through every creature in its way, as a Cero, but with a harm of its own. */
    public static final ResourceKey<DamageType> OSCURAS_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("cero_oscuras"));
    private static final CeroBeam.Kind OSCURAS = new CeroBeam.Kind(OSCURAS_DAMAGE, false, Integer.MAX_VALUE);
    /** Its half-width and its reach, in blocks, and how long before it leaves him its aim is locked, in ticks. */
    private static final float OSCURAS_RADIUS = 1.2F;
    private static final double OSCURAS_RANGE = 48.0;
    private static final int OSCURAS_LOCK_TICKS = 12;
    /** How loudly it gathers: heard for 16 blocks times this, all its reach. */
    private static final float OSCURAS_VOLUME = 3.0F;
    /** What he holds up to be seen: nothing, his free hand open to turn a blow, or its finger as his Cero gathers there. */
    public static final byte NOTHING = 0, HAND = 1, FINGER = 2;
    /**
     * As he rises for his dive, hangs, and falls from it and kneels. In the same byte, as he shows one thing at a time: so
     * each puts his free hand down as it begins, and what he weighs and how he is drawn cannot differ.
     */
    public static final byte RISE = 3, HANG = 4, SPENT = 5;
    /** His tail drawn back, and then as it goes round him: one byte, as a client counts its ticks ({@link #lashed}). */
    public static final byte TAIL = 6;
    /** His spear of light growing between his raised hands, as a client counts its ticks ({@link #gathered}). */
    public static final byte LANCE = 7;
    /** His arms hanging as he mends; and, beaten, a hand held out as he goes to dust: no wind-up, so nothing ends it. */
    public static final byte MEND = 8, END = 9;
    /** The ticks from his fall till he is gone, and till the first of the ten parts that leave him does, one each so many. */
    public static final int END_TICKS = 50, FADE_FROM = 10, FADE_EACH = 4;
    /** Whence the dust rises, for each two of those, and then for the rest: how far behind him, how high, wide and tall. */
    private static final double[][] DUST = {{0.5, 1.3, 0.7, 0.4}, {0.4, 1.0, 0.2, 0.4}, {0.0, 0.5, 0.2, 0.25},
            {0.0, 0.9, 0.3, 0.25}, {0.0, 1.8, 0.25, 0.25}, {0.0, 1.0, 0.25, 0.5}};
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
    /** How much further his lance reaches than his hand, and how far his wings are drawn past his box, in blocks. */
    private static final double LANCE_REACH = 1.0, WINGS = 2.0;
    /**
     * How far from his terrace's axis he may stand to release: the souls it throws are within 4 blocks of him, so no more
     * than 23 out, where one thrown from the floor, or in a leap on the spot, is down again before the rail at 28.3.
     */
    public static final double RELEASE_WITHIN = 19.0;
    /** How much more pace his Segunda Etapa has than Murciélago. */
    public static final double SEGUNDA_PACE = 1.1;
    /** The cuts of his uniform, a form each. Declared before his row, which reads the first two. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("ulquiorra_uniform")),
            ROBE = new ArmorMaterial.Layer(BleachMod.id("ulquiorra_uniform"), "_released", false),
            DARK = new ArmorMaterial.Layer(BleachMod.id("ulquiorra_uniform"), "_segunda", false);
    /**
     * The fourth seat, 2,400 maximum reiryoku and 480 health, over Nnoitra's. An Adjuchas's origin only because a row needs
     * one: what Hollow he was is told nowhere. His hole is at his throat, and his coat hides his number, whose place his
     * larger hole takes in his Segunda Etapa. He releases at 0.6 of his health, to 0.6 of it, and again at 0.3 of that, to
     * half of what he had sealed, as the config may set both ({@link #healthShare}), with a Privaron Espada's numbers and
     * no Gran Rey Cero. His sealed blade is model 7.
     */
    public static final Row ROW = new Row(4, HollowTier.ADJUCHAS, 2_400.0F, BleachConfig.ULQUIORRA_HEALTH,
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.PURPLE, EspadaGround.ULQUIORRA,
            new Look(0, null, UNIFORM, ROBE, "murcielago", BLADE_GREEN, 7, 4), List.of(0.6F, 0.3F), 0.6F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks on end he has been off his ground at home; never saved. */
    private int offGround;
    /** The game times his hand falls by itself, may come up again, and he strikes again after it. Never saved. */
    private long handUntil, handReadyAt, strikesAt;
    /** The game time an art of his, or a Cero gathering, last held him: {@link MendGoal} waits from it. Never saved. */
    long actedAt;
    /** Whether he has said that he draws, since he was last whole. */
    private boolean toldDraw;
    /** How many ticks of his tail's art he is drawn at, and of his spear's gathering. Client side. */
    private int lashed, gathered;
    /** How many ticks he has shown {@link #END}: each side's own, a client's from when it first saw him so. */
    private int ended;

    public Ulquiorra(EntityType<? extends Ulquiorra> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new DiveGoal(this));
        goalSelector.addGoal(1, new TailGoal(this));
        goalSelector.addGoal(1, new LanzaGoal(this));
        goalSelector.addGoal(1, new MendGoal(this)); // The last, so any other he may begin goes first.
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

    /**
     * Until he draws, his blow has {@code ulquiorra_hand_share} of his strength, and his pace {@link #WALK} of itself; in his
     * Segunda Etapa his pace has {@link #SEGUNDA_PACE}.
     */
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        double value = super.getAttributeValue(attribute);
        if (attribute == Attributes.MOVEMENT_SPEED && form() == SECOND) {
            return value * SEGUNDA_PACE;
        }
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

    /** The frame's; and the blow that makes him draw, unless it is his release, is answered by his line, once in a fight. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean byHand = !hasDrawn();
        float before = getHealth();
        boolean landed = super.hurt(source, amount);
        if (winds() == HANG && getHealth() < before) {
            setWinds(SPENT); // Harmed over his ring he comes down where he is, on nobody.
        } else if (winds() == MEND && getHealth() < before) {
            setWinds(NOTHING);
        }
        if (byHand && !toldDraw && hasDrawn() && isAlive() && !isReleased() && level() instanceof ServerLevel server) {
            toldDraw = true;
            say(audience(server), "draw");
        }
        return landed;
    }

    /** Released, he taunts with a line of its own. */
    @Override
    protected void say(List<? extends Player> souls, String line) {
        super.say(souls, isReleased() && line.equals("taunt") ? "taunt_released" : line);
    }

    /** Which of those he holds up. Both sides. */
    public byte winds() {
        return entityData.get(DATA_WINDS);
    }

    /** Server side; public for the tests and the smoke test. */
    public void setWinds(byte shown) {
        entityData.set(DATA_WINDS, shown);
    }

    /** His dive, till he is off his knee, his tail's round, his spear and his mending: no Bala then, and no step. */
    @Override
    public boolean windingUp() {
        return winds() >= RISE && winds() != END;
    }

    @Override
    protected void endWindUp() {
        if (windingUp()) {
            setWinds(NOTHING);
        }
    }

    /**
     * He has no weight exactly while he rises or hangs, neither held, bound nor beaten. Asked on every tick, and not by his
     * dive as it ends, so that nothing that ends it leaves him hanging, nor a body read back from the tag it had there.
     *
     * <p>On a client, he faces the way the server has him while his tail is drawn back, which vanilla's own turning would
     * trail, and then whirls once round with it, clockwise as seen from above, a quarter on each tick as it strikes. The
     * ticks are counted from 2 on, as Baraggan's axe has them ({@link Baraggan#tick}). So he does with his hand held out.
     */
    @Override
    public void tick() {
        if (!level().isClientSide()) {
            setNoGravity((winds() == RISE || winds() == HANG) && !isImmobile() && !isBeaten() && !BakudoEffect.bound(this)
                    && !BakudoEffect.held(this));
        }
        ended = winds() == END ? ended + 1 : 0;
        if (ended > 0) {
            setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0); // No push moves him: he can only fall.
        }
        super.tick();
        lashed = level().isClientSide() && winds() == TAIL ? Math.max(lashed, 2) + 1 : 0;
        gathered = level().isClientSide() && winds() == LANCE ? gathered + 1 : 0;
        if (lashed > 0 || ended > 0 && level().isClientSide()) {
            float round = Mth.clamp((lashed + 1 - TailGoal.BACK_TICKS) / (float) TailGoal.ROUND_TICKS, 0.0F, 1.0F);
            setYBodyRot(getYRot() + 360.0F * round);
            setYHeadRot(yBodyRot);
        }
    }

    /** How many ticks into his tail's art a client draws him at this part of a tick; below 0, he is not in it. */
    public float lashed(float partialTick) {
        return lashed - 1 + partialTick;
    }

    /** How many ticks his spear has gathered, as a client draws it at this part of a tick; below 0, not yet one. */
    public float gathered(float partialTick) {
        return gathered - 1 + partialTick;
    }

    /** How many ticks his hand has been held out, as a client draws it at this part of a tick; below 0, not yet one. */
    public float ended(float partialTick) {
        return ended - 1 + partialTick;
    }

    /** How many of his parts have left him by now, by this side's count. */
    public int faded() {
        return Mth.clamp((ended - FADE_FROM + FADE_EACH) / FADE_EACH, 0, 10);
    }

    /** His free arm alone, while its hand is up; and both while his spear gathers between them. */
    @Override
    public boolean raisesArm(boolean main) {
        return winds() == LANCE || !main && winds() == HAND;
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
            if (isReleased()) {
                SpiritSenses.play(this, ModSounds.ULQUIORRA_OSCURAS.get(), getSoundSource(), OSCURAS_VOLUME, 1.0F, false);
            }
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

    /**
     * Whatever he held up, his hand goes out to the soul who did him the most harm, if it lives within 16 blocks, and stays
     * out to where it is now, as he sees nothing more; else the way he faces.
     */
    @Override
    protected void falls(ServerLevel server) {
        setWinds(END);
        audience(server).stream().max(Comparator.comparingDouble(this::harmBy)).filter(soul -> soul.isAlive()
                && soul.level() == server && closerThan(soul, 16.0)).ifPresent(soul ->
                lookAt(EntityAnchorArgument.Anchor.EYES, soul.getEyePosition()));
    }

    /** Going to dust he stands as he fell: nothing of his thinks, so nothing puts that hand down. */
    @Override
    public boolean isImmobile() {
        return super.isImmobile() || winds() == END;
    }

    /**
     * He stands where he fell, or comes down to it, as pale dust rises from his wings, his back and then the rest of him, a
     * part at a time, till the last of him goes at once; or on his next tick, if a command kills him meanwhile. His fall has
     * told all there is to tell, so if his chunk or the server goes first, nothing is owed.
     */
    @Override
    protected boolean goes(ServerLevel server) {
        boolean gone = ended >= END_TICKS || !isAlive();
        if (ended == FADE_FROM) {
            SpiritSenses.play(this, ModSounds.ULQUIORRA_DUST.get(), getSoundSource(), 1.0F, 1.0F, false);
        }
        if (faded() > 0 || gone) {
            double[] from = DUST[gone ? DUST.length - 1 : (faded() - 1) / 2];
            Vec3 at = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(-from[0]));
            SpiritSenses.particles(server, ParticleTypes.WHITE_SMOKE, at.x, at.y + from[1], at.z, gone ? 60 : 5, from[2],
                    from[3], from[2], 0.01);
        }
        return gone;
    }

    /** Each release's share is the config's own, read as he releases. */
    @Override
    protected float healthShare(byte form) {
        return form == SEALED ? super.healthShare(form) : (float) BleachConfig.get(form == SECOND
                ? BleachConfig.ULQUIORRA_SEGUNDA_HEALTH_SHARE : BleachConfig.ULQUIORRA_RELEASED_HEALTH_SHARE);
    }

    // His second release has a uniform, a name and a colour on his bar, and words of its own; the rest is the frame's.

    @Override
    public ArmorMaterial.Layer uniform() {
        return form() == SECOND ? DARK : super.uniform();
    }

    /** None is drawn on him then, as the skin he is drawn in then ({@code ulquiorra_segunda.png}) has it, larger. */
    @Override
    public int holePlace() {
        return form() == SECOND ? -1 : super.holePlace();
    }

    @Override
    protected String barName() {
        return form() == SECOND ? "bossbar.bleach.ulquiorra.segunda" : super.barName();
    }

    @Override
    protected BossEvent.BossBarColor barColour() {
        return form() == SECOND ? BossEvent.BossBarColor.RED : super.barColour();
    }

    /** Canon gives it no command, so none is called: he says what it is. */
    @Override
    protected void call(ServerLevel server) {
        if (form() == SECOND) {
            say(audience(server), "segunda");
        } else {
            super.call(server);
        }
    }

    /**
     * The frame's; but first he leaves his terrace's edge ({@link #leavesTheEdge}), as it throws every soul near him, and
     * puts his hand down, as he thinks of nothing while it holds him; and if it took, the {@link #shower} falls about him.
     */
    @Override
    public void release(int untouchableTicks) {
        byte before = form();
        if (form() < row().lastForm() && !isBeaten() && level() instanceof ServerLevel server) {
            leavesTheEdge(server);
            setWinds(NOTHING);
        }
        super.release(untouchableTicks);
        if (form() > before && level() instanceof ServerLevel server) {
            shower(server);
        }
    }

    /**
     * Black motes falling about him, over some 12 blocks, for those who see spirits. One packet to each, at once: the dust
     * begins 3 to 9 blocks over his feet and comes down by itself, through the 2 seconds his release holds him and after.
     */
    private void shower(ServerLevel server) {
        SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.FALLING_DUST,
                Blocks.BLACK_CONCRETE_POWDER.defaultBlockState()), getX(), getY() + 6.0, getZ(), 240, 3.0, 1.5, 3.0, 0.0);
    }

    /** At home, on his terrace, he steps in from its edge, and nowhere else. A test stands a terrace of its own in here. */
    protected void leavesTheEdge(ServerLevel server) {
        if (server.dimension() == BleachWorlds.HUECO_MUNDO && onTerrace(blockPosition())) {
            stepIn(server, ROW.ground().post(), Vec3.ZERO);
        }
    }

    /** Stands him where {@link #steppedIn} says, as {@link #setBack} does, if that is not where he is. For the tests too. */
    public void stepIn(ServerLevel server, Vec3 post, Vec3 axis) {
        Vec3 in = steppedIn(position(), post, axis);
        if (!in.equals(position())) {
            setBack(server, in);
        }
    }

    /** From here, {@link #RELEASE_WITHIN} out from this axis the same way, at this post's height; or here, if as near. */
    public static Vec3 steppedIn(Vec3 at, Vec3 post, Vec3 axis) {
        Vec3 out = new Vec3(at.x - axis.x, 0.0, at.z - axis.z);
        return out.length() <= RELEASE_WITHIN ? at
                : out.normalize().scale(RELEASE_WITHIN).add(axis.x, post.y, axis.z);
    }

    /** In Murciélago his lance reaches further than a man's hand, all round him; after it his hands are bare again. */
    @Override
    protected AABB getAttackBoundingBox() {
        AABB hand = super.getAttackBoundingBox();
        return form() == RELEASED ? hand.inflate(LANCE_REACH, 0.0, LANCE_REACH) : hand;
    }

    /** Released, his wings are drawn past his box, which is a man's in every form, and then his tail as far as it goes. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB man = super.getBoundingBoxForCulling();
        return form() == SECOND ? man.inflate(TailGoal.REACH) : isReleased() ? man.inflate(WINGS) : man;
    }

    /**
     * The frame's, at home or away, in his green. Released, Cero Oscuras in its place, with the config's harm and gather. It
     * breaks no block anywhere. Its burst and its push stay the frame's, and do not grow with its width: his ground ends in
     * a drop.
     */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        if (isReleased()) {
            return new CeroBeam.Spec((float) (BleachConfig.get(BleachConfig.ULQUIORRA_CERO_OSCURAS_DAMAGE)
                    * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER)), OSCURAS_RANGE, OSCURAS_RADIUS,
                    spec.blastRadius(), spec.blastShare(), 0, spec.knockback(), CeroBeam.OSCURAS_EDGE,
                    BleachConfig.get(BleachConfig.ULQUIORRA_CERO_OSCURAS_CHARGE_TICKS), OSCURAS_LOCK_TICKS, false);
        }
        return new CeroBeam.Spec(spec.damage(), spec.range(), spec.radius(), spec.blastRadius(), spec.blastShare(),
                spec.maxBlocks(), spec.knockback(), CERO_GREEN, spec.chargeTicks(), spec.aimLockTicks(), spec.breaksBlocks());
    }

    @Override
    protected CeroBeam.Kind ceroKind() {
        return isReleased() ? OSCURAS : super.ceroKind();
    }

    @Override
    protected int ceroWaitSeconds() {
        return isReleased() ? BleachConfig.get(BleachConfig.ULQUIORRA_CERO_OSCURAS_SECONDS) : super.ceroWaitSeconds();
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
        actedAt = windingUp() || charging != null ? level().getGameTime() : actedAt;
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
