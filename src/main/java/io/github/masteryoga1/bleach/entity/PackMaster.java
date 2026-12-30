package io.github.masteryoga1.bleach.entity;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Whose wolves of light a {@link PackWolf} may be: Starrk's, or those of an Arrancar player that has his aspect. Server side. */
public interface PackMaster {
    /** Whose pack it is. */
    LivingEntity body();

    /** Whether a wolf of its may run on. */
    boolean hasPack();

    /** Whether a wolf of its may go for this one still. */
    boolean canAttack(LivingEntity soul);

    /** Whom a wolf goes for next, its own prey gone, or null: then it goes home. */
    @Nullable
    default LivingEntity another(PackWolf wolf) {
        return null;
    }

    /** Whether a wolf may stand here. */
    boolean mayLand(ServerLevel server, Vec3 at);

    /** Whether a wolf may crouch at this one now, as it then does. */
    boolean crouchAt(LivingEntity soul);

    /** So many motes of its light about here, as far out as this. */
    void motes(ServerLevel server, Vec3 at, int count, double out);

    /** What a wolf's burst does. */
    float wolfHarm();
}
