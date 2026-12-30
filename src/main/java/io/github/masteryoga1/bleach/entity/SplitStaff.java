package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Hozukimaru;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hōzukimaru come apart, three staves on two chains, for show, as {@link LongBlade} is: whom it strikes is
 * {@link Hozukimaru}'s. This stands where its spearhead is. The hand that swings it holds only the first stave the while.
 */
public class SplitStaff extends LongBlade {
    /** Where the spearhead was the tick before, for the staves to trail behind it. */
    private Vec3 before = Vec3.ZERO;

    public SplitStaff(EntityType<? extends SplitStaff> type, Level level) {
        super(type, level);
    }

    /** One of this wielder's, its spearhead here, added to the level. */
    public static SplitStaff out(ServerLevel level, Player wielder, Vec3 at) {
        SplitStaff staff = new SplitStaff(ModEntities.SPLIT_STAFF.get(), level);
        staff.leave(wielder, at);
        level.addFreshEntity(staff);
        return staff;
    }

    @Override
    protected boolean held(Player wielder) {
        return Hozukimaru.holds(wielder, this);
    }

    @Override
    public void tick() {
        before = position();
        super.tick();
    }

    /** The way its spearhead went in the last tick. */
    public Vec3 went() {
        return before.equals(Vec3.ZERO) ? Vec3.ZERO : position().subtract(before);
    }
}
