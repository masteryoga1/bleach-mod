package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One of Grimmjow's five, his since they were Hollows: they stand at no post, but go where he goes, told to or not. */
public abstract class Raider extends Fraccion {
    protected Raider(EntityType<? extends Raider> type, Level level) {
        super(type, level);
    }

    /** The row of one of them with a release. */
    protected static Row row(String id, int number, float maxReiryoku, BossEvent.BossBarColor colour, String blade, int bladeColour) {
        return row(id, number, maxReiryoku, BleachConfig.GRIMMJOW_FRACCION_HEALTH, colour, BossEvent.BossBarColor.RED,
                EspadaGround.SEXTA, blade, bladeColour);
    }

    /** The row of one of them without. */
    protected static Row row(String id, int number, float maxReiryoku, BossEvent.BossBarColor colour) {
        return row(id, number, maxReiryoku, BleachConfig.GRIMMJOW_FRACCION_HEALTH, colour, EspadaGround.SEXTA, 0xD8D8D8);
    }

    /** Beside him, were he to bring any to his post. */
    @Override
    protected Vec3 place() {
        return Vec3.ZERO;
    }

    /** As far into its fight as this body of it was, whose chunk went from under it. Server side, once in the world. */
    public void goesOnFrom(Raider was) {
        takesUp(was);
    }

    @Override
    protected String milestone() {
        return Milestones.GRIMMJOW_FRACCION;
    }
}
