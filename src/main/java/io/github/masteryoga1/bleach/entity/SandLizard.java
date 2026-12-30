package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Sand Lizard Hollow: one of the little Hollows that live on the reishi in Hueco Mundo's sand and hunt nobody. It
 * scurries about the dunes, dives into the sand when a soul comes near, and bolts when it is all but trodden on. A Hollow
 * can swallow one whole.
 */
public class SandLizard extends SandHollow {
    /** How near a soul must come for it to hide, and to scare it out of the sand again; how far off lets it come out. */
    public static final double HIDE_RANGE = 9.0;
    public static final double BOLT_RANGE = 1.6;
    private static final double SAFE_RANGE = 14.0;
    /** How long it runs before it may hide again. */
    private static final int BOLT_TICKS = 100;

    public SandLizard(EntityType<? extends SandLizard> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HollowKind.LIZARD.attributes();
    }

    @Override
    public HollowKind kind() {
        return HollowKind.LIZARD;
    }

    /** It neither bites nor hunts: it hides, runs and wanders. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HideGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.5));
        goalSelector.addGoal(3, new RunGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Nothing to hunt, whoever would set it on them. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return false;
    }

    /** The nearest soul it would hide from within this range: any that sees it, another Hollow above all. */
    @Nullable
    private Player near(double range) {
        return level() instanceof ServerLevel server ? server.getNearestPlayer(getX(), getY(), getZ(), range,
                entity -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && SoulLogic.seesSpirits((Player) entity)) : null;
    }

    /** A small voice. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 2.0F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    /** Up out of the sand with a soul near, it runs from them, fastest when they are close. */
    private static final class RunGoal extends Goal {
        private final SandLizard lizard;

        RunGoal(SandLizard lizard) {
            this.lizard = lizard;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player soul = lizard.near(HIDE_RANGE);
            Vec3 away = soul == null ? null : DefaultRandomPos.getPosAway(lizard, 12, 5, soul.position());
            return away != null && soul.distanceToSqr(away) > soul.distanceToSqr(lizard)
                    && lizard.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
        }

        @Override
        public boolean canContinueToUse() {
            return !lizard.getNavigation().isDone();
        }

        @Override
        public void stop() {
            lizard.getNavigation().stop();
        }
    }

    /** It goes into the sand as a soul comes near, and stays till that soul has gone, or all but treads on it. */
    private static final class HideGoal extends Goal {
        private final SandLizard lizard;

        HideGoal(SandLizard lizard) {
            this.lizard = lizard;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return lizard.mayBury() && lizard.near(HIDE_RANGE) != null && lizard.near(BOLT_RANGE) == null;
        }

        @Override
        public boolean canContinueToUse() {
            return lizard.isBuried() && lizard.near(SAFE_RANGE) != null && lizard.near(BOLT_RANGE) == null;
        }

        @Override
        public void start() {
            lizard.bury();
        }

        @Override
        public void stop() {
            if (lizard.isBuried()) {
                lizard.unbury(BOLT_TICKS);
            }
        }
    }
}
