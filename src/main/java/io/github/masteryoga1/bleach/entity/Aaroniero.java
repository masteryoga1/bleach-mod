package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;

/**
 * Aaroniero Arruruerie, the Noveno Espada, the one of the ten risen from a Gillian. A tall white mask of eight holes
 * hides his head and a frilled collar his neck, over the Arrancar's white, and he holds his sealed blade, Glotonería. He
 * is kept at his post in the dark of his hall ({@code EspadaKeeper.AARONIERO}), and an operator's summons may make
 * another. He fights with what every Arrancar NPC has and no art of his own.
 */
public class Aaroniero extends NamedEspada {
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("aaroniero_uniform"));
    /**
     * The ninth seat, a Gillian's origin, and 1,600 maximum reiryoku: over the Espada's line of 1,500 and under
     * Grimmjow's. His health is {@code [bosses.espada] aaroniero_health}, his bar is purple, and his ground is his hall in
     * Las Noches. His clothes and mask hide his hole and his 9, so neither is drawn on him, and Glotonería's name is in a
     * pale purple, drawn in the Arrancar blade's model 2. He names no release, so he is one phase, whole to his fall. His
     * numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(9, HollowTier.GILLIAN, 1_600.0F, BleachConfig.AARONIERO_HEALTH,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.RED, EspadaGround.AARONIERO,
            new Look(-1, null, UNIFORM, UNIFORM, "glotoneria", 0xA57BC4, 2, 9), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    public Aaroniero(EntityType<? extends Aaroniero> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }
}
