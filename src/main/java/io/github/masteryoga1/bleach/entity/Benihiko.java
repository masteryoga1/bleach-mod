package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.Suzumushi;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Benihikō, the blades that Suzumushi rains on a place, which is where this stands. It is only for show, as
 * {@link ZabimaruLash} is: whom they strike is {@link Suzumushi}'s. They hang over it in an arc, and come down some at a
 * time, and stand in the ground a moment.
 */
public class Benihiko extends ZabimaruLash {
    /** The ticks until the first of them are down, from those to the next, and how many times some come down. */
    public static final int FIRST = 12, EACH = 12, TIMES = 5;
    /** The ticks they take to fall, and those they stand in the ground. */
    public static final int FALL = 5, STAND = 18;
    /** How many come down at a time, from how high, and how far to every side of its middle. */
    public static final int BLADES = 16;
    public static final float HIGH = 9.0F, WIDE = 3.5F;
    private static final int ENDS = FIRST + EACH * (TIMES - 1);
    /** Client side: where each comes down, from here. */
    @Nullable
    private Vec3[] places;

    public Benihiko(EntityType<? extends Benihiko> type, Level level) {
        super(type, level);
    }

    /** One rain over this place, added to the level. */
    public static Benihiko over(ServerLevel level, Player wielder, Vec3 at) {
        Benihiko blades = new Benihiko(ModEntities.BENIHIKO.get(), level);
        blades.leave(wielder, at);
        level.addFreshEntity(blades);
        return blades;
    }

    @Override
    public int lifeTicks() {
        return ENDS + STAND;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && !isRemoved() && age() < ENDS - 1
                && !Suzumushi.rains(owner() instanceof Player wielder ? wielder : null, this)) {
            discard();
        }
    }

    /** Where the blade of this number comes down, from here: on the ground there, if that is near. Client side. */
    public Vec3 place(int blade) {
        if (places == null) {
            RandomSource random = RandomSource.create(getId());
            places = new Vec3[BLADES * TIMES];
            for (int i = 0; i < places.length; i++) {
                float turn = random.nextFloat() * Mth.TWO_PI, off = WIDE * Mth.sqrt(random.nextFloat());
                Vec3 at = position().add(off * Mth.cos(turn), 0.0, off * Mth.sin(turn));
                HitResult ground = SpiritClip.clip(level(), new ClipContext(at.add(0.0, 2.0, 0.0),
                        at.subtract(0.0, 4.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
                places[i] = (ground.getType() == HitResult.Type.MISS ? at : ground.getLocation()).subtract(position());
            }
        }
        return places[blade];
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(WIDE + 2.0, 1.0, WIDE + 2.0).expandTowards(0.0, HIGH + 2.0, 0.0);
    }
}
