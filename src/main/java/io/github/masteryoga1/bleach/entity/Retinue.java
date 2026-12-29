package io.github.masteryoga1.bleach.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * Those who have come to one body of a named Espada to serve it ({@link NamedEspada#served}). Each comes once for that body,
 * so that one beaten stays away for the whole fight; only one its chunk took is brought again. Server side.
 */
public final class Retinue {
    private final NamedEspada master;
    private final Map<EntityType<?>, Fraccion> came = new HashMap<>();

    Retinue(NamedEspada master) {
        this.master = master;
    }

    /**
     * Brings each who serves him and has not come yet to its place about this spot, where its chunk ticks creatures, in
     * their order and no more than he has stand at once: the next comes as one before it is beaten.
     */
    public void gather(ServerLevel level, Vec3 about) {
        int stand = standing().size();
        for (EntityType<? extends Fraccion> type : master.served()) {
            Fraccion one = came.get(type);
            if (one == null && stand >= master.servedAtOnce()) {
                return;
            }
            if (one == null || one.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
                Fraccion fresh = type.create(level);
                Vec3 at = fresh == null ? about : about.add(fresh.place());
                if (fresh != null && level.isPositionEntityTicking(BlockPos.containing(at)) && fresh.serve(master, level, at)) {
                    came.put(type, fresh);
                    stand++;
                }
            }
        }
    }

    /** Whether some have come, and others will yet. */
    public boolean waits() {
        return !came.isEmpty() && BleachConfig.get(BleachConfig.FRACCION_COME) && !came.keySet().containsAll(master.served());
    }

    /** Whether one of this kind has ever come to him. */
    boolean has(EntityType<?> type) {
        return came.containsKey(type);
    }

    /** One made for him, not of those who came, serves him from here on too. */
    void takes(Fraccion one, ServerLevel level, Vec3 at) {
        came.put(one.getType(), one);
        if (!one.serve(master, level, at)) {
            one.discard();
        }
    }

    /** Those of them who still stand, unbeaten. */
    public List<Fraccion> standing() {
        return came.isEmpty() ? List.of()
                : came.values().stream().filter(one -> one.isAlive() && !one.isRemoved() && !one.isBeaten()).toList();
    }
}
