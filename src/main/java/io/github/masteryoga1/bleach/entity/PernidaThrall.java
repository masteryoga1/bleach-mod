package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Something of {@link Pernida}'s own that has come away from it: it goes when Pernida does, bears no arms, and is never saved. */
public abstract class PernidaThrall extends WandenreichQuincy {
    @Nullable
    protected Pernida whose;

    protected PernidaThrall(EntityType<? extends PernidaThrall> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    /** Is this one's from now on. */
    protected void belong(Pernida to) {
        whose = to;
        setVisiting();
        setUp();
    }

    @Override
    protected void setUp() {
        ensoul(1, 60.0F);
    }

    @Override
    public String milestone() {
        return Milestones.SOLDAT;
    }

    /** Whether it has nobody to belong to any more. */
    protected final boolean orphaned() {
        return whose == null || whose.isRemoved() || !whose.isAlive() || whose.level() != level();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (orphaned()) {
            withdraw();
        } else if (level() instanceof ServerLevel server) {
            serve(server, whose);
        }
    }

    /** What it does, each tick. */
    protected abstract void serve(ServerLevel level, Pernida master);

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.COMPULSORY_TWITCHES.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.COMPULSORY_SNAPS.get();
    }

    // ---- It bears no arms ----

    @Override
    public boolean wantsToShoot(LivingEntity target) {
        return false;
    }

    @Override
    public int shotInterval() {
        return 20;
    }

    @Override
    public float minRange() {
        return 0.0F;
    }

    @Override
    public float maxRange() {
        return 0.0F;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
    }
}
