package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Grimmjow Jaegerjaquez, the Sexta Espada, risen from an Adjuchas, in a look of his own: blue hair, a jaw of bone along
 * his right cheek, the hole through his belly under an open jacket, the 6 low on his back and his sealed blade, Pantera,
 * in his right hand. He is kept at his post in his palace ({@code EspadaKeeper.GRIMMJOW}), and an operator's summons
 * may make another.
 *
 * <p>Struck by a full swing of a blade from in front, now and then he catches it bare-handed ({@link #catches}); his
 * Cero and his Gran Rey Cero gather in his free hand, the left, the blood for the second spilt there, and his Bala
 * leaves it ({@link #hand}).
 *
 * <p>Released, he looses the blade on each forearm as darts, his Garra de la Pantera ({@link #garra}), and his blades
 * are gone from his forearms until they grow back; a goal of his own begins it ({@link GarraGoal}).
 */
public class Grimmjow extends NamedEspada {
    /**
     * The sixth seat, an Adjuchas's origin, and 2,000 maximum reiryoku: over the Espada's line of 1,500 and under a
     * Vasto Lorde's 2,500. His health is {@code [bosses.espada] grimmjow_health}, his bar is blue, as his hair, and white
     * once released, and his ground is the Sexta's palace in Las Noches. His hole is through his belly and his 6 on the
     * right of his lower back, his uniform his own cut, once released plates of bone and a white hakama, and Pantera's
     * name is in his hair's blue, drawn in the Arrancar blade's model 1.
     */
    public static final Row ROW = new Row(6, HollowTier.ADJUCHAS, 2_000.0F, BleachConfig.GRIMMJOW_HEALTH,
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.WHITE, EspadaGround.SEXTA, new Look(2,
            ArrancarRank.Spot.LOWER_BACK_RIGHT, new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform"), "_released", false), "pantera", 0x549CD6, 1));
    /** How long his hand takes to be ready again after a catch, in ticks: 3 seconds. */
    public static final int CATCH_WAIT_TICKS = 60;
    /** How hard a caught blade's soul is thrown back: twice a plain blow's knockback. */
    public static final float CATCH_THROW = 0.8F;
    /**
     * How full a swing he catches must be: a server player's charge at least this, as NeoForge keeps it until the blow
     * has landed, and the blow at least this share of its soul's attack damage, which also turns away most sweeps' side
     * blows and a weak blow said to be a soul's. A half swung blade, sharpened or not, he never catches.
     */
    public static final float CATCH_FULL_SWING = 0.9F;
    /** Told to a soul whose blade he caught. */
    public static final String CAUGHT = "message.bleach.grimmjow.caught";
    /** Where a hand of his is from his eyes, in blocks at his size of 1: ahead, aside and down. */
    public static final double HAND_AHEAD = 0.5, HAND_SIDE = 0.35, HAND_DROP = 0.45;
    /** Where the blade on his forearm is, his arm hanging, in blocks at his size of 1: aside and up from his feet. */
    public static final double FOREARM_SIDE = 0.63, FOREARM_UP = 0.97;
    /**
     * How many darts each forearm's blade makes in a Garra de la Pantera, and how wide its fan is, in degrees: narrow
     * enough that at {@link #GARRA_MAX_RANGE} every dart still meets a foe as wide as a player that it is aimed at.
     */
    public static final int DARTS_PER_ARM = 2;
    public static final float DART_FAN = 2.0F;
    /** How near and how far his foe stands for a Garra de la Pantera: past arm's length, well in the darts' flight. */
    public static final double GARRA_MIN_RANGE = 3.0, GARRA_MAX_RANGE = 20.0;
    /** The ticks from the start of one art of his release before any may begin: 2 seconds, so never two at once. */
    public static final int ARTS_GAP_TICKS = 40;
    /** Above this many ticks of his immunity after a blow, the game refuses the next or lets through only its excess. */
    private static final int IMMUNE_ABOVE = 10;
    private static final int CATCH_SPARKS = 8;
    private static final double CATCH_SPARK_SPREAD = 0.1;
    /** The bits of his synced arts: his forearm blades gone, loosed as darts. */
    private static final byte BLADES_GONE = 1;
    private static final EntityDataAccessor<Byte> DATA_ARTS =
            SynchedEntityData.defineId(Grimmjow.class, EntityDataSerializers.BYTE);

    /** The game time his hand is ready to catch again. Server side; never saved, as he is not. */
    private long catchReadyAt;
    /** The game time his blades are back on his forearms after a volley. Server side; never saved. */
    private long bladesBackAt;
    /** The game time either art of his release may begin, at the soonest. Server side; never saved. */
    private long artsFreeAt;

    public Grimmjow(EntityType<? extends Grimmjow> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ARTS, (byte) 0);
    }

    /** His arts' goals after his Gran Rey Cero's and his Cero's, at their priority, so each of those wins a tie. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GarraGoal(this));
    }

    /** Server side, with no AI too: his blades grow back on his forearms once their time after a volley is over. */
    @Override
    public void tick() {
        super.tick();
        if (!isRemoved() && bladesGone() && level() instanceof ServerLevel server
                && server.getGameTime() >= bladesBackAt) {
            setArt(BLADES_GONE, false);
        }
    }

    /** Whether his forearm blades are gone, loosed as darts and not yet grown back. Both sides, as it is synced. */
    public boolean bladesGone() {
        return (entityData.get(DATA_ARTS) & BLADES_GONE) != 0;
    }

    private void setArt(byte bit, boolean on) {
        byte arts = entityData.get(DATA_ARTS);
        entityData.set(DATA_ARTS, (byte) (on ? arts | bit : arts & ~bit));
    }

    /**
     * His catch: a soul's own full swing of a blade (a sword or a zanpakutō), struck from within 60 degrees of where he
     * looks, he seizes bare-handed now and then ({@code [bosses.espada] grimmjow_catch_chance}), once in
     * {@link #CATCH_WAIT_TICKS}: it does nothing, and its soul is thrown back, away from him, and told so. Never once
     * released, as it is his sealed fight's, nor inside his immunity after a blow, with his arms bound, a Cero gathering
     * in his hand, or a soul of more reiryoku than his striking. Server side, anywhere.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || !(source.getEntity() instanceof Player striker)
                || source.getDirectEntity() != striker || !source.is(DamageTypes.PLAYER_ATTACK)
                || amount < CATCH_FULL_SWING * striker.getAttributeValue(Attributes.ATTACK_DAMAGE)
                || striker instanceof ServerPlayer served && served.getAttackStrengthScale(0.5F) < CATCH_FULL_SWING
                || !SoulEvents.isZanjutsuWeapon(striker.getMainHandItem()) || isReleased() || !isAlive()
                || invulnerableTime > IMMUNE_ABOVE && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)
                || BakudoEffect.bound(this) || charging != null || server.getGameTime() < catchReadyAt
                || !CajaNegacion.sees(this, striker)
                || SoulLogic.hasSoul(striker) && SoulLogic.get(striker).maxReiryoku() > soul().maxReiryoku()
                || random.nextDouble() >= BleachConfig.get(BleachConfig.GRIMMJOW_CATCH_CHANCE)) {
            return false;
        }
        catchReadyAt = server.getGameTime() + CATCH_WAIT_TICKS;
        striker.knockback(CATCH_THROW, getX() - striker.getX(), getZ() - striker.getZ());
        striker.hurtMarked = true;
        swing(InteractionHand.OFF_HAND);
        Vec3 hand = hand(getMainArm().getOpposite(), 1.0F);
        SpiritSenses.particles(server, ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, CATCH_SPARKS,
                CATCH_SPARK_SPREAD, CATCH_SPARK_SPREAD, CATCH_SPARK_SPREAD, 0.0);
        SpiritSenses.play(this, ModSounds.HIERRO.get(), getSoundSource(), 0.7F, 0.8F, false);
        striker.displayClientMessage(Component.translatable(CAUGHT, getDisplayName()).withStyle(ChatFormatting.GRAY), true);
        return true;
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

    /** His Cero gathers in his free hand, short of a wall between it and his eyes. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return shortOfWall(hand(getMainArm().getOpposite(), partialTick), partialTick);
    }

    /** His Bala leaves his free hand, as his Cero does. */
    @Override
    protected InteractionHand firingHand() {
        return InteractionHand.OFF_HAND;
    }

    /**
     * Where the blade on this forearm of his is, as near as an art needs: to that side of the way his body faces and up
     * from his feet, his arms hanging, all as far as his size makes it. Both sides.
     */
    public Vec3 forearm(HumanoidArm arm, float partialTick) {
        return onBody(arm, partialTick, FOREARM_SIDE, FOREARM_UP);
    }

    /** A point to this side of the way his body faces and up from his feet, in blocks at his size of 1. */
    private Vec3 onBody(HumanoidArm arm, float partialTick, double aside, double up) {
        float yaw = Mth.rotLerp(partialTick, yBodyRotO, yBodyRot);
        Vec3 side = Vec3.directionFromRotation(0.0F, yaw + (arm == HumanoidArm.RIGHT ? 90.0F : -90.0F));
        double size = getScale();
        return getPosition(partialTick).add(side.scale(aside * size)).add(0.0, up * size, 0.0);
    }

    /** Turns him, head and body, the way of this line across the ground, at once. */
    private void turnTo(Vec3 way) {
        if (way.x * way.x + way.z * way.z < 1.0E-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /**
     * His Garra de la Pantera, now: the blade on each forearm loosed as {@link #DARTS_PER_ARM} darts, fanned
     * {@link #DART_FAN} degrees across about the line from that forearm to {@code at}, each dealing
     * {@code [bosses.espada] grimmjow_garra_damage}; his blades are then gone from his forearms until half of
     * {@code grimmjow_garra_seconds} is over. Server side; public for the tests and the smoke test. Returns how many
     * darts the level took.
     */
    public int garra(Vec3 at) {
        if (!(level() instanceof ServerLevel server)) {
            return 0;
        }
        float damage = (float) BleachConfig.get(BleachConfig.GRIMMJOW_GARRA_DAMAGE);
        int loosed = 0;
        for (HumanoidArm arm : HumanoidArm.values()) {
            Vec3 from = forearm(arm, 1.0F), aim = at.subtract(from);
            for (int i = 0; i < DARTS_PER_ARM && aim.lengthSqr() > 1.0E-6; i++) {
                float turn = DART_FAN * ((float) i / (DARTS_PER_ARM - 1) - 0.5F);
                if (PanteraDart.launch(server, this, from, aim.yRot(turn * Mth.DEG_TO_RAD), damage) != null) {
                    loosed++;
                }
            }
        }
        if (loosed > 0) {
            swing(InteractionHand.MAIN_HAND);
            setArt(BLADES_GONE, true);
            bladesBackAt = server.getGameTime() + BleachConfig.get(BleachConfig.GRIMMJOW_GARRA_SECONDS) * 10L;
            SpiritSenses.play(this, ModSounds.GRIMMJOW_GARRA.get(), getSoundSource(), 1.0F, 1.0F, false);
        }
        return loosed;
    }

    /**
     * Whether an art of his release may begin now at this foe: released, alive, not held (his release's hold, a
     * Negación) and not beaten, his arms free and no Cero gathering in his hand, 2 seconds since his last art began, at
     * a living foe he may fight ({@link #canAttack}, {@link #mayFight}) whom his Cero would strike, in sight. Server
     * side.
     */
    boolean mayArt(@Nullable LivingEntity target) {
        return isReleased() && isAlive() && !isImmobile() && !isBeaten() && charging == null && !BakudoEffect.bound(this)
                && level().getGameTime() >= artsFreeAt && target != null && target.isAlive() && canAttack(target)
                && mayFight() && CeroBeam.mayStrike(this, target) && hasLineOfSight(target);
    }

    /**
     * His Garra de la Pantera's goal: once released, at a foe {@link #GARRA_MIN_RANGE} (times his size) to
     * {@link #GARRA_MAX_RANGE} blocks off whom an art of his may meet ({@link #mayArt}), its wait over
     * ({@code [bosses.espada] grimmjow_garra_seconds} from the start of the last), he stops, turns to the foe and looses
     * it at once. Its first wait is his release's hold. Public for the tests.
     */
    public static final class GarraGoal extends Goal {
        private final Grimmjow grimmjow;
        /** The game time its wait is over: from his release on, at first. */
        private long readyAt;

        GarraGoal(Grimmjow grimmjow) {
            this.grimmjow = grimmjow;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = grimmjow.getTarget();
            if (grimmjow.level().getGameTime() < readyAt || !grimmjow.mayArt(target)) {
                return false;
            }
            double reach = grimmjow.distanceTo(target);
            return reach >= GARRA_MIN_RANGE * grimmjow.getScale() && reach <= GARRA_MAX_RANGE;
        }

        /** It is over as it begins: the darts fly by themselves. */
        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity target = grimmjow.getTarget();
            if (target == null) {
                return;
            }
            long now = grimmjow.level().getGameTime();
            readyAt = now + BleachConfig.get(BleachConfig.GRIMMJOW_GARRA_SECONDS) * 20L;
            grimmjow.artsFreeAt = now + ARTS_GAP_TICKS;
            grimmjow.getNavigation().stop();
            Vec3 at = target.getBoundingBox().getCenter();
            grimmjow.turnTo(at.subtract(grimmjow.position()));
            grimmjow.garra(at);
        }
    }
}
