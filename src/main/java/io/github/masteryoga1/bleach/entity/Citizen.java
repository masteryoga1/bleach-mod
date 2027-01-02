package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalPlan;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.TownPeace;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of the many of Karakura Town who have no name here: {@code KarakuraFolk} has them come out of a door when somebody is
 * about to see them, they walk from place to place, stop for a word, run from Hollows without knowing what they run from, and
 * go in at a door when it is late. Never saved. One a Hollow kills leaves its soul behind, as villagers do.
 */
public final class Citizen extends PathfinderMob implements TownLook.Wearer {
    private static final EntityDataAccessor<Byte> LOOK = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DANCES = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.BOOLEAN);
    /** How many lines each kind of them has: {@code message.bleach.karakura.passer.<kind>.N}. */
    public static final int LINES = 5;
    /** How many a passer-by has for a festival night, which has more to talk about. */
    public static final int FESTIVAL_LINES = 12;
    /** And for a snow day. */
    public static final int SNOW_LINES = 8;

    /** How long one stops for a word, and between two of its words. */
    private static final int STOPS = 70;
    /** How far the nearest player may be before it goes, there being nobody to see it. */
    private static final double SEEN = 96.0;

    /** How long one may be on its way home, or out of the town, before it is given up. */
    private static final int LOST = 1200;
    /** How long it says no more about the snowballs that hit it. */
    private static final int LAUGHS = 160;

    /** The door it is on its way in at, or null while it is out. */
    @Nullable
    private BlockPos home;
    @Nullable
    private Player talksTo;
    private int stopped, lost;
    /** At whom it throws snowballs, and how many more it will ({@link SnowFight}); and how long until it says something about that again. */
    @Nullable
    private LivingEntity foe;
    private int balls, laughed;
    /** Whether Hollows are in the town ({@code TownTrouble}): it neither goes home nor is taken away till they are gone. */
    private boolean staysOut;

    public Citizen(EntityType<? extends Citizen> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, (byte) TownLook.MAN.ordinal());
        builder.define(DANCES, false);
    }

    /** Whether it has stopped to dance along with somebody near; known to the client, which does the rest. */
    public boolean dances() {
        return entityData.get(DANCES);
    }

    @Override
    public TownLook look() {
        return TownLook.of(entityData.get(LOOK));
    }

    public void setLook(TownLook look) {
        entityData.set(LOOK, (byte) look.ordinal());
        getAttribute(Attributes.SCALE).setBaseValue(look.size());
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.bleach.karakura." + look().key());
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation ways = new GroundPathNavigation(this, level);
        ways.setCanOpenDoors(true);
        ways.setCanPassDoors(true);
        ways.setCanFloat(true);
        return ways;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Hollow.class, 14.0F, 1.0, 1.2));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 10.0F, 1.0, 1.2, Citizen::frightens));
        goalSelector.addGoal(2, new PanicGoal(this, 1.3));
        goalSelector.addGoal(3, new Stop());
        goalSelector.addGoal(3, new Gaze());
        goalSelector.addGoal(3, new SnowFight());
        goalSelector.addGoal(4, new Dance());
        goalSelector.addGoal(5, new Walk());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F, 0.02F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** A soul that looks a Hollow, which the living feel though they do not see it. */
    private static boolean frightens(LivingEntity entity) {
        return entity instanceof Player player && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && SoulLogic.hasSoul(player)
                && HollowPlayerLogic.seenAsHollow(SoulLogic.get(player)) && !TownPeace.allAreSeen(player.level());
    }

    /** Has it go in at this door, and be gone. */
    public void goHome(BlockPos door) {
        home = staysOut ? null : door.immutable();
    }

    /** Hollows are about: it stays, whatever the hour, until {@link #comeBack}. */
    public void stayOut() {
        staysOut = true;
        home = null;
    }

    public void comeBack() {
        staysOut = false;
    }

    public boolean goesHome() {
        return home != null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (stopped > 0) {
            stopped--;
        }
        if (laughed > 0) {
            laughed--;
        }
        lost = !staysOut && (home != null || astray()) ? lost + 1 : 0;
        if (lost > LOST || home != null && home.closerToCenterThan(position(), 1.6) || !staysOut && tickCount % 100 == 99
                && level().getNearestPlayer(getX(), getY(), getZ(), SEEN, false) == null) {
            discard();
        }
    }

    /** Whether it has run, or was carried, out of the town that stands in its world. */
    private boolean astray() {
        return level() instanceof ServerLevel town && KarakuraTown.corner(town.getServer().overworld()) != null
                && !KarakuraTown.contains(town, blockPosition());
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel town && isDeadOrDying()) {
            KarakuraFolk.mourn(town);
        }
    }

    // ---- A word with a stranger ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor && !visitor.isSpectator() && stopped <= STOPS - 20) {
            answer(visitor);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** How many lines a passer-by has of this kind. */
    public static int lines(String kind) {
        return kind.equals("festival") ? FESTIVAL_LINES : kind.equals("snow") ? SNOW_LINES : LINES;
    }

    /** Says something to this soul, if it is one the living can see, as all are at a festival. Public for tests. */
    public void answer(ServerPlayer visitor) {
        if (SoulLogic.hasSoul(visitor) && SoulLogic.get(visitor).isSpirit() && !TownPeace.allAreSeen(level())) {
            visitor.displayClientMessage(Component.translatable("message.bleach.karakura.unseen", getDisplayName())
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        stopped = STOPS;
        talksTo = visitor;
        boolean festive = level() instanceof ServerLevel town && Festival.on(town) && random.nextInt(4) > 0;
        boolean snowy = level() instanceof ServerLevel town && SnowDay.on(town) && random.nextInt(4) > 0;
        // Out in the rain, one time in two it is the talk. Asked at the eyes, as the feet may sink into a path or a slab.
        boolean wet = level().isRainingAt(BlockPos.containing(getX(), getEyeY(), getZ())) && random.nextBoolean();
        String kind = festive ? "festival" : snowy ? "snow"
                : visitor.getData(SoulAttachments.TOWN).guarded() > 0 && random.nextInt(3) == 0 ? "thanks"
                : wet ? "rain"
                : KarakuraFolk.late(level().getDayTime()) ? "late"
                : look().child() ? "child"
                : look().pupil() ? "pupil"
                : "grown";
        say(visitor, kind);
    }

    private void say(ServerPlayer visitor, String kind) {
        visitor.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(),
                Component.translatable("message.bleach.karakura.passer." + kind + "." + (1 + random.nextInt(lines(kind))))));
    }

    /** A snowball has hit it, on a snow day: it laughs, and throws some back at whoever that was. */
    public void pelted(@Nullable LivingEntity thrower) {
        if (thrower == null || home != null || staysOut) {
            return;
        }
        // What somebody of the town threw brings fewer, so that they come to an end.
        int back = thrower instanceof Citizen ? random.nextInt(2) : look().child() ? 3 + random.nextInt(3) : 1 + random.nextInt(3);
        if (back > balls) {
            balls = back;
            foe = thrower;
        }
        if (thrower instanceof ServerPlayer player && laughed <= 0) {
            laughed = LAUGHS;
            say(player, "pelted");
        }
    }

    /** Whether it has snowballs for somebody. For tests. */
    public boolean throwsSnow() {
        return balls > 0 && foe != null;
    }

    // ---- Its body ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    /** Stands and looks at whoever spoke to it. */
    private final class Stop extends Goal {
        private Stop() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return stopped > 0 && talksTo != null && talksTo.isAlive() && talksTo.level() == level();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(talksTo, 30.0F, 30.0F);
        }

        @Override
        public void stop() {
            talksTo = null;
        }
    }

    /** Stops on the festival's grass and looks up at the fireworks over the water: now and then, and for as long as the great ones last. */
    private final class Gaze extends Goal {
        private int looks;

        private Gaze() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return home == null && random.nextInt(5) == 0 && level() instanceof ServerLevel town && Festival.on(town)
                    && (Festival.finale(town) || Festival.age(town.getServer().overworld()) > Festival.DARK && random.nextInt(40) == 0)
                    && KarakuraTown.corner(town.getServer().overworld()) instanceof BlockPos corner && FestivalPlan.GROUNDS.move(corner).contains(position());
        }

        @Override
        public boolean canContinueToUse() {
            return home == null && --looks > 0;
        }

        @Override
        public void start() {
            looks = adjustedTickDelay(100 + random.nextInt(80));
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(getX() - 40.0, getEyeY() + 30.0, getZ(), 10.0F, 40.0F);
        }
    }

    /**
     * Throws snowballs on a snow day: back at whoever hit it, and a child, now and then, at a player who plays with them too or at another
     * child. They fly wide as often as not.
     */
    private final class SnowFight extends Goal {
        private static final double SEES = 18.0, STARTS = 11.0, COMES = 9.0;

        private int waits;

        private SnowFight() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (home != null || staysOut || !(level() instanceof ServerLevel town) || !SnowDay.on(town)) {
                balls = 0;
                return false;
            }
            if (balls <= 0 && look().child() && random.nextInt(reducedTickDelay(300)) == 0) {
                foe = town.getNearestPlayer(getX(), getY(), getZ(), STARTS, player -> !player.isSpectator() && player instanceof Player one && SnowPlay.plays(one));
                if (foe == null) {
                    foe = town.getNearestEntity(town.getEntitiesOfClass(Citizen.class, getBoundingBox().inflate(STARTS, 3.0, STARTS), other -> other != Citizen.this && other.look().child() && other.home == null),
                            TargetingConditions.forNonCombat().range(STARTS), Citizen.this, getX(), getY(), getZ());
                }
                balls = foe == null ? 0 : 1 + random.nextInt(3);
            }
            return canContinueToUse();
        }

        @Override
        public boolean canContinueToUse() {
            return balls > 0 && home == null && !staysOut && foe != null && foe.isAlive() && !foe.isSpectator() && foe.level() == level() && distanceToSqr(foe) < SEES * SEES;
        }

        @Override
        public void start() {
            waits = adjustedTickDelay(12 + random.nextInt(14));
            getNavigation().stop();
            setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL));
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(foe, 30.0F, 30.0F);
            if (distanceToSqr(foe) > COMES * COMES || !hasLineOfSight(foe)) {
                getNavigation().moveTo(foe, 1.2);
            } else {
                getNavigation().stop();
            }
            if (--waits <= 0) {
                waits = adjustedTickDelay(look().child() ? 14 + random.nextInt(14) : 22 + random.nextInt(18));
                // One that cannot see whom it is after gives up in time.
                balls--;
                if (hasLineOfSight(foe)) {
                    hurl(foe);
                }
            }
        }

        @Override
        public void stop() {
            if (balls <= 0 || foe == null || !foe.isAlive()) {
                balls = 0;
                foe = null;
            }
            setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            getNavigation().stop();
        }
    }

    private void hurl(LivingEntity at) {
        swing(InteractionHand.MAIN_HAND);
        Snowball ball = new Snowball(level(), this);
        double x = at.getX() - getX(), z = at.getZ() - getZ(), y = at.getY() + at.getBbHeight() * 0.7 - ball.getY();
        ball.shoot(x, y + Math.sqrt(x * x + z * z) * 0.16, z, 1.1F, 7.0F);
        playSound(SoundEvents.SNOWBALL_THROW, 0.6F, 0.5F + random.nextFloat() * 0.3F);
        level().addFreshEntity(ball);
    }

    /** Stops by one who dances, turns to it and dances along, which the client sees to; after a while it has places to be. */
    private final class Dance extends Goal {
        private static final double COMES = 6.5, STAYS = 7.0;

        @Nullable
        private ServerPlayer dancer;
        private int left, rests;

        private Dance() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (home != null || staysOut || --rests > 0) {
                return false;
            }
            rests = adjustedTickDelay(10);
            dancer = Emotes.dancerNear(Citizen.this, COMES);
            return dancer != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (home != null || staysOut || --left <= 0) {
                return false;
            }
            // Where one of many stops, it turns to the next.
            dancer = Emotes.dancerNear(Citizen.this, STAYS);
            return dancer != null;
        }

        @Override
        public void start() {
            left = adjustedTickDelay(400 + random.nextInt(400));
            entityData.set(DANCES, true);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(dancer, 20.0F, 20.0F);
        }

        @Override
        public void stop() {
            dancer = null;
            entityData.set(DANCES, false);
            // Gone on its way, it does not stop again at the next step.
            rests = left > 0 ? 0 : adjustedTickDelay(300);
        }
    }

    /** Walks to one place of the town after another, with a rest at each; home without a rest. */
    private final class Walk extends Goal {
        private int rests;

        private Walk() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return home != null || --rests <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void start() {
            rests = adjustedTickDelay(60 + random.nextInt(200));
            BlockPos to = home;
            if (to == null && level() instanceof ServerLevel town) {
                BlockPos corner = KarakuraTown.corner(town.getServer().overworld());
                to = corner == null || town.dimension() != Level.OVERWORLD ? null
                        : corner.offset(Festival.on(town) && random.nextInt(8) > 0 ? FestivalPlan.somewhere(random) : KarakuraFolk.somewhere(random, blockPosition().subtract(corner)));
            }
            if (to != null) {
                Vec3 at = Vec3.atBottomCenterOf(to);
                getNavigation().moveTo(at.x, at.y, at.z, look().child() ? 1.25 : 1.0);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
