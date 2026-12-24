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
 * Zommari Rureaux, the Séptima Espada: dark-skinned, his head shaved, with a low row of short points over its crown,
 * eight short lines on his brow and a mark at each side of his jaw, small white earrings, a string of white beads, a
 * loose, high-collared white jacket and hakama, and his sealed blade, Brujería, in his hand. He is kept at his post among
 * his hall's pillars ({@code EspadaKeeper.ZOMMARI}), and an operator's summons may make another. He fights with what
 * every Arrancar NPC has and no art of his own.
 */
public class Zommari extends NamedEspada {
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("zommari_uniform"));
    /**
     * The seventh seat and 1,800 maximum reiryoku, between Szayelaporro's and Grimmjow's, as his health is ({@code
     * [bosses.espada] zommari_health}). An Adjuchas's origin only because a row needs one: what Menos he was is stated
     * nowhere, nor claimed anywhere here. His number's place was found in no source, so no mark is drawn on him. His bar
     * is yellow, his ground his hall, and Brujería's name in the amber of his eyes, drawn in the Arrancar blade's model 5.
     * He names no release, so he is one phase, whole to his fall. His numbers are a Privaron Espada's, and he never fires
     * the Gran Rey Cero.
     */
    public static final Row ROW = new Row(7, HollowTier.ADJUCHAS, 1_800.0F, BleachConfig.ZOMMARI_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PINK, EspadaGround.ZOMMARI,
            new Look(-1, null, UNIFORM, UNIFORM, "brujeria", 0xE3B34F, 5, 7), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    public Zommari(EntityType<? extends Zommari> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }
}
