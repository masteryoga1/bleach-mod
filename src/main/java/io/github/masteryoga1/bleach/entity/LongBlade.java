package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Shinso;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Shinsō's blade while it is out: drawn from its wielder's hand to where its tip is, which is where this stands. It is only
 * for show, as {@link ZabimaruLash} is; what the blade does is {@link Shinso}'s. Once its wielder has it out no longer it
 * runs back to his hand, and is gone.
 */
public class LongBlade extends ZabimaruLash {
    /** Blocks it runs back in a tick, and how near his hand it is home. */
    private static final double BACK = 9.0;
    /** Where the server last had the tip, for a client to run it to over the tick and not at a jump. */
    @Nullable
    private Vec3 heard;

    public LongBlade(EntityType<? extends LongBlade> type, Level level) {
        super(type, level);
    }

    /** One in this wielder's hand, its tip here, added to the level. */
    public static LongBlade out(ServerLevel level, Player wielder, Vec3 tip) {
        LongBlade blade = new LongBlade(ModEntities.LONG_BLADE.get(), level);
        blade.leave(wielder, tip);
        level.addFreshEntity(blade);
        return blade;
    }

    /** Whether its wielder still has it out. Asked on the server. */
    protected boolean held(Player wielder) {
        return Shinso.holds(wielder, this);
    }

    @Override
    public int lifeTicks() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        heard = new Vec3(x, y, z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (heard != null) {
                setPos(heard);
            }
        } else {
            mind();
        }
    }

    /** Each tick on the server: it is there for as long as its wielder has it out. */
    protected void mind() {
        Entity owner = owner();
        if (!(owner instanceof Player wielder) || owner.level() != level() || !owner.isAlive()) {
            discard();
        } else if (!held(wielder)) {
            Vec3 home = wielder.getEyePosition().subtract(position());
            if (home.length() <= BACK) {
                discard();
            } else {
                setPos(position().add(home.normalize().scale(BACK)));
            }
        }
    }
}
