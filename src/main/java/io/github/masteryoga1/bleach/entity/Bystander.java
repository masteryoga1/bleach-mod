package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.snow.SnowPlay;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody who fights nobody and stays where {@code BystanderKeeper} has set her down, in Las Noches or in the Urahara Shop:
 * nothing harms or moves her, no creature takes her for a foe, and a soul that lays a hand on her is answered. Never saved.
 */
public abstract class Bystander extends Mob {
    private static final double TALK_RANGE_SQR = 64.0;
    /** How long until the next word about snowballs, in ticks. */
    private static final int LAUGHS = 160;

    private long laughed = -LAUGHS;

    protected Bystander(EntityType<? extends Bystander> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true); // So that no soul's reiatsu weighs on her either.
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    /** Set down, her body and head face as she does. */
    @Override
    public void moveTo(double x, double y, double z, float yRot, float xRot) {
        super.moveTo(x, y, z, yRot, xRot);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    /** With no player to look at, her body turns back to where she was set and her head follows it there. */
    @Override
    protected void customServerAiStep() {
        if (!getLookControl().isLookingAtTarget()) {
            yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), 10.0F);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor && talksTo(visitor)) {
            asked(visitor);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Whether this soul is near enough to be answered, and in the game. */
    protected boolean talksTo(ServerPlayer visitor) {
        return isAlive() && visitor.isAlive() && !visitor.isSpectator() && visitor.level() == level() && SoulLogic.hasSoul(visitor)
                && distanceToSqr(visitor) <= TALK_RANGE_SQR;
    }

    /** This soul has turned to her. Server side. */
    public abstract void asked(ServerPlayer visitor);

    /** Says this line of hers, by its key's last part, to that soul alone. */
    protected void say(ServerPlayer to, String line) {
        to.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(),
                Component.translatable("message.bleach." + EntityType.getKey(getType()).getPath() + "." + line)));
    }

    /** A snowball has hit her, on a snow day: one comes back at once. */
    public void pelted(ServerPlayer thrower) {
        SnowPlay.hurl(this, thrower);
        if (level().getGameTime() - laughed >= LAUGHS) {
            laughed = level().getGameTime();
            thrower.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(), Component.translatable("message.bleach.karakura.passer.pelted." + (1 + random.nextInt(5)))));
        }
    }

    // ---- She stays as she is ----

    /** Only {@code /kill} and the void reach her. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return spared(this, source);
    }

    /** The same, for others like her. */
    public static boolean spared(Entity one, DamageSource source) {
        return one.isRemoved() || !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }

    /** No creature takes her for a foe. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    /** She never moves: nothing carries her off. */
    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }
}
