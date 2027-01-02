package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One of the people of the story adventure, drawn as the town's are. It stands where it is, and looks at whoever comes. */
public final class StoryFolk extends StoryFigure implements TownLook.Wearer {
    private static final double LOOKS = 12.0, RUNS = 0.44;
    private static final int FLEES_TICKS = 24;

    /** Where it runs to, and for how much longer one sees it run. */
    private Vec3 to = Vec3.ZERO;
    private int flees;

    public StoryFolk(EntityType<? extends StoryFolk> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    static StoryFolk of(ServerLevel level, StoryRun run, StoryFace face, BlockPos at, ServerPlayer towards) {
        StoryFolk folk = new StoryFolk(ModEntities.STORY_FOLK.get(), level);
        folk.plays(run, face);
        folk.getAttribute(Attributes.SCALE).setBaseValue(folk.look().size());
        Vec3 spot = at.getBottomCenter();
        float yaw = (float) Math.toDegrees(Mth.atan2(spot.x - towards.getX(), towards.getZ() - spot.z));
        folk.moveTo(spot.x, spot.y, spot.z, yaw, 0.0F);
        folk.setYHeadRot(yaw);
        folk.setYBodyRot(yaw);
        return folk;
    }

    @Override
    public TownLook look() {
        TownLook look = face().look();
        return look == null ? TownLook.MAN : look;
    }

    /** It runs off that way, and is gone in a puff. */
    void flees(Vec3 there) {
        to = there;
        flees = FLEES_TICKS;
    }

    boolean isFleeing() {
        return flees > 0;
    }

    @Override
    protected void customServerAiStep() {
        if (flees > 0) {
            float yaw = (float) Math.toDegrees(Mth.atan2(getX() - to.x, to.z - getZ()));
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            if (--flees == 0) {
                ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 14, 0.25, 0.35, 0.25, 0.03);
                discard();
            }
            return;
        }
        LivingEntity near = nearest(LOOKS);
        if (near != null) {
            getLookControl().setLookAt(near, 20.0F, 30.0F);
            if (isTalking()) {
                setYBodyRot(Mth.approachDegrees(yBodyRot, getYHeadRot(), 8.0F));
            }
        }
    }

    /** Nothing carries it off, but its own feet when it flees. */
    @Override
    public void travel(Vec3 input) {
        if (flees > 0) {
            Vec3 way = to.subtract(position()).multiply(1.0, 0.0, 1.0);
            setDeltaMovement((way.lengthSqr() < 0.25 ? Vec3.ZERO : way.normalize().scale(RUNS)).add(0.0, -0.4, 0.0));
            move(MoverType.SELF, getDeltaMovement());
        }
        setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(false);
    }

    /** It gets over what is no higher than a wall's foot. */
    @Override
    public float maxUpStep() {
        return 1.1F;
    }
}
