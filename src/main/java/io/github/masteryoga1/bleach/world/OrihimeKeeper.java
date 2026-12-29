package io.github.masteryoga1.bleach.world;

import java.util.List;

import io.github.masteryoga1.bleach.entity.Orihime;
import io.github.masteryoga1.bleach.entity.Warden;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Keeps Orihime in her cell ({@link HuecoMundoPlan#ORIHIME_POST}), and tells whether anyone watches her there. */
public final class OrihimeKeeper {
    private OrihimeKeeper() {
    }

    /** One look at this place for her ({@link BystanderKeeper#keep}). */
    @Nullable
    public static Orihime keep(ServerLevel hueco, Vec3 post) {
        return BystanderKeeper.keep(hueco, post, HuecoMundoPlan.ORIHIME_YAW, ModEntities.ORIHIME.get(), Orihime.class);
    }

    /** Whether Loly or Menoly stands at her post in this world, not beaten. */
    public static boolean watched(ServerLevel level) {
        return List.of(EspadaKeeper.LOLY, EspadaKeeper.MENOLY).stream()
                .anyMatch(keeper -> level.getEntity(BossLedger.get(level.getServer()).keptId(keeper.id())) instanceof Warden warden
                        && warden.isAlive() && !warden.isBeaten());
    }
}
