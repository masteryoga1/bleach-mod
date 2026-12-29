package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One of the six of Baraggan's Fracción, who come two at a time, down on the floor of his hall before his throne. */
public abstract class Vasallo extends Fraccion {
    protected Vasallo(EntityType<? extends Vasallo> type, Level level) {
        super(type, level);
    }

    /** The row of one of them, on his ground. */
    protected static Row row(String id, int number, float maxReiryoku, BossEvent.BossBarColor colour, String blade, int bladeColour) {
        return row(id, number, maxReiryoku, BleachConfig.BARAGGAN_FRACCION_HEALTH, colour, BossEvent.BossBarColor.RED,
                EspadaGround.BARAGGAN, blade, bladeColour);
    }

    /** Whether it stands at his left hand, or at his right. */
    protected abstract boolean atHisLeft();

    /** His post is up on his seat, two blocks over the floor. */
    @Override
    protected Vec3 place() {
        return new Vec3(-8.0, -2.0, atHisLeft() ? 4.0 : -4.0);
    }

    @Override
    protected String milestone() {
        return Milestones.BARAGGAN_FRACCION;
    }
}
