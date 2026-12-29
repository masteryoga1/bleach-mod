package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.world.OrihimeKeeper;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Orihime Inoue, a living human whom anyone sees, kept in Las Noches and staying there so that her friends are left alone.
 * She fights nobody and nothing harms her. While Loly or Menoly stands at the foot of her tower she only begs a visitor to go;
 * else she puts it under her shield, Sōten Kisshun, once a day for each soul ({@code orihime_days}), and rejects whatever has
 * befallen it: its wounds, what ails it, the reiryoku it spent and the wear of what it holds. {@link OrihimeKeeper} keeps
 * her in her cell, and she is never saved.
 */
public class Orihime extends Mob {
    /** How long her shield takes, in ticks, how far from her the soul may go meanwhile, and how wide the shield is. */
    public static final int REJECTS = 60;
    public static final double NEAR = 5.0, WIDE = 1.5;
    private static final double TALK_RANGE_SQR = 64.0;
    private static final EntityDataAccessor<Boolean> DATA_REJECTS = SynchedEntityData.defineId(Orihime.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions SHIELD = new DustParticleOptions(new Vector3f(1.0F, 0.66F, 0.2F), 0.9F);

    /** Who is under her shield, and for how many ticks. Server side. */
    @Nullable
    private ServerPlayer under;
    private int since;

    public Orihime(EntityType<? extends Orihime> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true); // So that no soul's reiatsu weighs on her either.
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_REJECTS, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F, 1.0F));
    }

    /** Whether she holds her shield over someone now. Both sides. */
    public boolean rejects() {
        return entityData.get(DATA_REJECTS);
    }

    // ---- What she does for a visitor ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor && !visitor.isSpectator() && SoulLogic.hasSoul(visitor)
                && distanceToSqr(visitor) <= TALK_RANGE_SQR) {
            asked(visitor);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** This soul has turned to her: she tells it to go, or that she cannot now, or puts it under her shield. Server side. */
    public void asked(ServerPlayer visitor) {
        String line = under != null ? under == visitor ? null : "busy"
                : OrihimeKeeper.watched((ServerLevel) level()) ? "hush"
                : !hurts(visitor) ? "whole"
                : visitor.getData(SoulAttachments.ORIHIME) > today() ? "spent" : greeting(SoulLogic.get(visitor));
        if (line == null) {
            return;
        }
        say(visitor, line);
        if (line.startsWith("greets")) {
            say(visitor, "rejects");
            under = visitor;
            since = 0;
            entityData.set(DATA_REJECTS, true);
            level().playSound(null, visitor.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.8F, 1.6F);
        }
    }

    /** Her first words to a soul she can help, by what it is. */
    private static String greeting(SoulData soul) {
        return switch (soul.state()) {
            case HOLLOW, ARRANCAR -> "greets.hollow";
            case SHINIGAMI -> "greets.shinigami";
            case PLUS, RUKONGAI -> "greets.soul";
            case HUMAN -> "greets.human";
        };
    }

    /** Whether there is anything about this soul for her to reject. */
    private static boolean hurts(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        return soul.getHealth() < soul.getMaxHealth() || data.reiryoku() < data.maxReiryoku() || data.quincy().poison() > 0.0F
                || !ills(soul).isEmpty() || soul.getMainHandItem().isDamaged();
    }

    private static List<MobEffectInstance> ills(ServerPlayer soul) {
        return soul.getActiveEffects().stream().filter(ill -> ill.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).toList();
    }

    private long today() {
        return KidoLogic.lessonDay(level().getGameTime(), level().getDayTime());
    }

    private void say(ServerPlayer to, String line) {
        to.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(), Component.translatable("message.bleach.orihime." + line)));
    }

    @Override
    public void tick() {
        super.tick();
        if (under != null && level() instanceof ServerLevel server) {
            shields(server, under);
        }
    }

    /** One more tick of her shield over this soul, which breaks if it leaves. */
    private void shields(ServerLevel server, ServerPlayer soul) {
        if (!soul.isAlive() || soul.isRemoved() || soul.level() != server || distanceTo(soul) > NEAR) {
            ends();
            if (!soul.hasDisconnected()) {
                say(soul, "left");
            }
            return;
        }
        getLookControl().setLookAt(soul, 30.0F, 30.0F);
        for (int i = 0; i < 14; i++) { // A dome, drawn from its foot up and over.
            double round = random.nextDouble() * Mth.TWO_PI, high = random.nextDouble() * Mth.HALF_PI * Math.min(1.0, since / 15.0);
            server.sendParticles(SHIELD, soul.getX() + Math.cos(round) * Math.cos(high) * WIDE, soul.getY() + Math.sin(high) * WIDE * 1.5,
                    soul.getZ() + Math.sin(round) * Math.cos(high) * WIDE, 1, 0.0, 0.0, 0.0, 0.0);
        }
        // Ayame and Shun'ō, one at each end of it.
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = new Vec3(side * WIDE, 0.5, 0.0).yRot(since * 0.08F);
            server.sendParticles(ParticleTypes.END_ROD, soul.getX() + at.x, soul.getY() + at.y, soul.getZ() + at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (since % 20 == 0) {
            server.playSound(null, soul.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 0.8F + 0.2F * since / 20.0F);
        }
        if (++since >= REJECTS) {
            ends();
            reject(soul);
        }
    }

    private void ends() {
        under = null;
        entityData.set(DATA_REJECTS, false);
    }

    /** None of what befell this soul has befallen it. */
    private void reject(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        ills(soul).forEach(ill -> soul.removeEffect(ill.getEffect()));
        if (data.quincy().poison() > 0.0F) {
            data.setQuincy(data.quincy().withPoison(0.0F));
        }
        soul.setHealth(soul.getMaxHealth());
        soul.clearFire();
        soul.setTicksFrozen(0);
        data.setReiryoku(data.maxReiryoku());
        ItemStack held = soul.getMainHandItem();
        if (held.isDamaged()) {
            held.setDamageValue(0);
        }
        soul.setData(SoulAttachments.ORIHIME, today() + BleachConfig.get(BleachConfig.ORIHIME_DAYS));
        level().playSound(null, soul.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 0.8F, 1.6F);
        say(soul, "done");
        BleachTriggers.SOUL_MILESTONE.get().trigger(soul, Milestones.ORIHIME);
    }

    // ---- She stays as she is ----

    /** Only {@code /kill} and the void reach her. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isRemoved() || !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD);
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
