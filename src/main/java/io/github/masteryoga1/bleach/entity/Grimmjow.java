package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;

/**
 * Grimmjow Jaegerjaquez, the Sexta Espada, risen from an Adjuchas, in a look of his own: blue hair, a jaw of bone along
 * his right cheek, the hole through his belly under an open jacket, the 6 low on his back and his sealed blade, Pantera,
 * in his right hand. He is kept at his post in his palace ({@code EspadaKeeper.GRIMMJOW}), and an operator's summons
 * may make another.
 */
public class Grimmjow extends NamedEspada {
    /**
     * The sixth seat, an Adjuchas's origin, and 2,000 maximum reiryoku: over the Espada's line of 1,500 and under a
     * Vasto Lorde's 2,500. His health is {@code [bosses.espada] grimmjow_health}, his bar is blue, as his hair, and his
     * ground is the Sexta's palace in Las Noches. His hole is through his belly and his 6 on the right of his lower back,
     * his uniform his own cut, and Pantera's name is in his hair's blue, drawn in the Arrancar blade's model 1.
     */
    public static final Row ROW = new Row(6, HollowTier.ADJUCHAS, 2_000.0F, BleachConfig.GRIMMJOW_HEALTH,
            BossEvent.BossBarColor.BLUE, EspadaGround.SEXTA, new Look(2, ArrancarRank.Spot.LOWER_BACK_RIGHT,
            new ArmorMaterial.Layer(BleachMod.id("grimmjow_uniform")), "pantera", 0x549CD6, 1));

    public Grimmjow(EntityType<? extends Grimmjow> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }
}
