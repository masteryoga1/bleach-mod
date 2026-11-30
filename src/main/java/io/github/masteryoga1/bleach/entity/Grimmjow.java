package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SoulEvents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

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
 * are gone from his forearms until they grow back; a goal of his own begins it ({@link GarraGoal}). Near a foe he
 * raises his hands and rakes ten claws of blue across the arc before him, his Desgarrón ({@link DesgarronGoal}).
 */
public class Grimmjow extends NamedEspada {
    /**
     * The sixth seat, an Adjuchas's origin, and 2,000 maximum reiryoku: over the Espada's line of 1,500 and under a
     * Vasto Lorde's 2,500. His health is {@code [bosses.espada] grimmjow_health}, his bar is blue, as his hair, and white
     * once released, and his ground is the Sexta's palace in Las Noches. His hole is through his belly and his 6 on the
     * right of his lower back, his uniform his own cut, once released plates of bone and a white hakama, and Pantera's
     * name is in his hair's blue, drawn in the Arrancar blade's model 1. He is released once, at half his health, his
     * health released as sealed; his numbers are a Privaron Espada's, he alone fires the Gran Rey Cero, and he bears
     * his 6 released too.
     */
    public static final Row ROW = new Row(6, HollowTier.ADJUCHAS, 2_000.0F, BleachConfig.GRIMMJOW_HEALTH,
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.WHITE, EspadaGround.SEXTA, new Look(2,
            ArrancarRank.Spot.LOWER_BACK_RIGHT, new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform")),
            new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform"), "_released", false), "pantera", 0x549CD6, 1, 6),
            List.of(RELEASE_SHARE), 1.0F, BleachConfig.ARRANCAR_NPC_PRIVARON, true);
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
    /** Where a fingertip of his is, his arms raised, in blocks at his size of 1: aside and up from his feet. */
    public static final double FINGERTIP_SIDE = 0.375, FINGERTIP_UP = 2.15;
    /** His Desgarrón: five claws a hand, seen this many ticks and this wide; his fingertips glow this often. */
    public static final int CLAWS_PER_HAND = 5, CLAW_TICKS = 10, GLOW_EVERY = 4;
    public static final float CLAW_RADIUS = 0.08F;
    /** His Desgarrón's reach before his chest, his foe's nearness for it and his chest's height, at his size of 1. */
    public static final double DESGARRON_REACH = 6.0, DESGARRON_WITHIN = 4.0, CHEST = 1.1;
    /** Its arc, in degrees: under half a turn, so it reaches nothing beside or behind him. */
    public static final float DESGARRON_ARC = 150.0F;
    /** The claws' damage type, and their kind: as a quiet shot's, one blow to each creature in the arc. */
    public static final ResourceKey<DamageType> DESGARRON_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("desgarron"));
    private static final CeroBeam.Kind DESGARRON = new CeroBeam.Kind(DESGARRON_DAMAGE, true, Integer.MAX_VALUE);
    /** Above this many ticks of his immunity after a blow, the game refuses the next or lets through only its excess. */
    private static final int IMMUNE_ABOVE = 10;
    private static final int CATCH_SPARKS = 8;
    private static final double CATCH_SPARK_SPREAD = 0.1;
    /** The bits of his synced arts: his forearm blades gone, loosed as darts. */
    private static final byte BLADES_GONE = 1;
    /** And his hands raised over his head for a Desgarrón. */
    private static final byte CLAWS_RAISED = 2;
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
        goalSelector.addGoal(1, new DesgarronGoal(this));
    }

    /** Server side, with no AI too: his blades grow back on his forearms once their time after a volley is over. */
    @Override
    public void tick() {
        super.tick();
        if (!isRemoved() && bladesGone() && level() instanceof ServerLevel server
                && server.getGameTime() >= bladesBackAt) {
            setArt(BLADES_GONE, false);
        }
        // Held (his release's hold, a Negación) or beaten, he runs no goal: his raised hands lower here.
        if (!isRemoved() && raisesArms() && level() instanceof ServerLevel && (isImmobile() || isBeaten())) {
            raiseClaws(false);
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

    /** Where a fingertip of this hand is, his arms raised for his Desgarrón, as a forearm's blade is. Both sides. */
    public Vec3 fingertip(HumanoidArm arm, float partialTick) {
        return onBody(arm, partialTick, FINGERTIP_SIDE, FINGERTIP_UP);
    }

    /** Raises his hands for a Desgarrón, or lowers them. Server side; public for the tests and the smoke test. */
    public void raiseClaws(boolean raised) {
        setArt(CLAWS_RAISED, raised);
    }

    /** Whether his hands are raised over his head for a Desgarrón, and drawn so. Both sides, as it is synced. */
    @Override
    public boolean raisesArms() {
        return (entityData.get(DATA_ARTS) & CLAWS_RAISED) != 0;
    }

    /** No Sonído or Bala while his hands are raised; a step so refused waits for his next try, as any refused one. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return !raisesArms() && super.sonido(direction, distance, minDistance);
    }

    @Override
    public boolean fireBala(LivingEntity target) {
        return !raisesArms() && super.fireBala(target);
    }

    /**
     * His Desgarrón, now: ten claws of Pantera's blue from his fingertips rake {@link #DESGARRON_ARC} degrees about this
     * way, {@link #DESGARRON_REACH} blocks before his chest, striking once ({@code grimmjow_desgarron_damage}), as a shot,
     * each creature there his Cero would, in the open from his chest ({@link CeroBeam#inCone}). His hands lower. Server
     * side; public for the tests and the smoke test. Returns the creatures struck, nearest first.
     */
    public List<LivingEntity> desgarron(Vec3 way) {
        setArt(CLAWS_RAISED, false);
        if (!(level() instanceof ServerLevel server) || way.x * way.x + way.z * way.z < 1.0E-6) {
            return List.of();
        }
        Vec3 axis = new Vec3(way.x, 0.0, way.z).normalize();
        double size = getScale(), reach = DESGARRON_REACH * size;
        Vec3 apex = position().add(0.0, CHEST * size, 0.0);
        // As for a beam, the claws and not his hand are what a shield meets: a marker at his chest, never added.
        Marker claws = new Marker(EntityType.MARKER, server);
        claws.setPos(apex);
        DamageSource source = CeroBeam.sourceOf(server, this, claws, DESGARRON);
        float damage = (float) BleachConfig.get(BleachConfig.GRIMMJOW_DESGARRON_DAMAGE);
        List<LivingEntity> struck = new ArrayList<>();
        // A body a Negación holds takes no blow (Negacion's own guard), so the claws pass it.
        for (LivingEntity target : CeroBeam.inCone(server, this, apex, axis, reach, DESGARRON_ARC)) {
            if (target.hurt(source, damage)) {
                struck.add(target);
            }
        }
        for (HumanoidArm arm : HumanoidArm.values()) {
            Vec3 from = fingertip(arm, 1.0F);
            for (int i = 0; i < CLAWS_PER_HAND; i++) {
                // Turned to the right is a negative turn about the way: the right hand's five fan over the right half.
                float share = ((arm == HumanoidArm.RIGHT ? 0 : CLAWS_PER_HAND) + i + 0.5F) / (2 * CLAWS_PER_HAND);
                Vec3 far = apex.add(axis.yRot((share - 0.5F) * DESGARRON_ARC * Mth.DEG_TO_RAD).scale(reach));
                SpiritClip.Hit wall = SpiritClip.clip(server, new ClipContext(from, far, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, CollisionContext.empty()));
                CeroBeam.Shot shot = new CeroBeam.Shot(from, wall.block().getLocation(), false, false, List.of(), 0);
                CeroBeam.trace(server, this, shot, CLAW_RADIUS, look().bladeColour(), CLAW_TICKS);
            }
        }
        swing(InteractionHand.MAIN_HAND);
        SpiritSenses.play(server, apex.x, apex.y, apex.z, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.0F, 0.6F,
                false);
        return struck;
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
                if (Dart.launch(server, Dart.Kind.GARRA, this, from, aim.yRot(turn * Mth.DEG_TO_RAD), damage) != null) {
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

    /**
     * His Desgarrón's goal: at a foe within {@link #DESGARRON_WITHIN} blocks whom an art may meet ({@link #mayArt}),
     * its wait over ({@code grimmjow_desgarron_seconds}), he turns to it and raises his hands, rooted, for
     * {@code grimmjow_desgarron_wind_up_ticks}, then rakes the way he then faced; his bound arms, a Negación or his fall
     * end it unraked. Public for the tests.
     */
    public static final class DesgarronGoal extends Goal {
        private final Grimmjow grimmjow;
        /** The game time its wait is over: from his release on, at first. */
        private long readyAt;
        /** The ticks since it began, how many its wind-up holds as the config said then, and the way it then locked. */
        private int ticks, windUp;
        private Vec3 way = Vec3.ZERO;

        DesgarronGoal(Grimmjow grimmjow) {
            this.grimmjow = grimmjow;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = grimmjow.getTarget();
            return grimmjow.level().getGameTime() >= readyAt && grimmjow.mayArt(target)
                    && grimmjow.distanceTo(target) <= DESGARRON_WITHIN * grimmjow.getScale();
        }

        /** Whether his wind-up holds: alive, neither held nor beaten, his arms free and his hands still raised. */
        private boolean holds() {
            return grimmjow.isAlive() && !grimmjow.isImmobile() && !grimmjow.isBeaten() && !BakudoEffect.bound(grimmjow)
                    && grimmjow.raisesArms();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < windUp && holds();
        }

        @Override
        public void start() {
            LivingEntity target = grimmjow.getTarget();
            long now = grimmjow.level().getGameTime();
            readyAt = now + BleachConfig.get(BleachConfig.GRIMMJOW_DESGARRON_SECONDS) * 20L;
            grimmjow.artsFreeAt = now + ARTS_GAP_TICKS;
            windUp = BleachConfig.get(BleachConfig.GRIMMJOW_DESGARRON_WIND_UP_TICKS);
            ticks = 0;
            Vec3 toward = target != null ? target.position().subtract(grimmjow.position()) : grimmjow.getViewVector(1.0F);
            way = new Vec3(toward.x, 0.0, toward.z);
            // A foe straight over or under him: the way his body faces.
            if (way.lengthSqr() < 1.0E-6) {
                way = Vec3.directionFromRotation(0.0F, grimmjow.yBodyRot);
            }
            grimmjow.getNavigation().stop();
            grimmjow.turnTo(way);
            grimmjow.raiseClaws(true);
            SpiritSenses.play(grimmjow, ModSounds.GRIMMJOW_DESGARRON.get(), grimmjow.getSoundSource(), 1.0F, 1.0F, false);
        }

        /** Counts its wind-up, raking on its last tick if it still holds, else lowering his hands unraked. */
        @Override
        public void tick() {
            if (ticks >= windUp) {
                return;
            }
            if (!holds()) {
                grimmjow.raiseClaws(false);
                return;
            }
            grimmjow.getNavigation().stop();
            grimmjow.turnTo(way);
            if (grimmjow.level() instanceof ServerLevel server && ticks % GLOW_EVERY == 0) {
                for (HumanoidArm arm : HumanoidArm.values()) {
                    Vec3 tip = grimmjow.fingertip(arm, 1.0F);
                    SpiritSenses.particles(server, ParticleTypes.SOUL_FIRE_FLAME, tip.x, tip.y, tip.z, 2, 0.1, 0.1, 0.1,
                            0.0);
                }
            }
            if (++ticks == windUp) {
                grimmjow.desgarron(way);
            }
        }

        @Override
        public void stop() {
            grimmjow.raiseClaws(false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }
    }
}
