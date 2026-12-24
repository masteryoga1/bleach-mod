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
 * Szayelaporro Granz, the Octava Espada: pink hair to his shoulders, a spectacle frame with no lenses, a high collar with
 * three stripes over a long coat of the Arrancar's white, white gloves, and his sealed blade, Fornicarás, in his hand. He
 * is kept at his post in his laboratory under the halls' floor ({@code EspadaKeeper.SZAYELAPORRO}), and an operator's
 * summons may make another. He fights with what every Arrancar NPC has and no art of his own.
 */
public class Szayelaporro extends NamedEspada {
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("szayelaporro_uniform"));
    /**
     * The eighth seat, an Adjuchas's origin, and 1,700 maximum reiryoku, between Aaroniero's and Grimmjow's, as his health
     * is ({@code [bosses.espada] szayelaporro_health}). His bar is pink, and his ground is his laboratory. His number's
     * place was never shown, so no mark is drawn on him. Fornicarás's name is in the pink of his hair, drawn in the
     * Arrancar blade's model 4, for 3 is Aaroniero's Nejibana. He names no release, so he is one phase, whole to his fall.
     * His numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(8, HollowTier.ADJUCHAS, 1_700.0F, BleachConfig.SZAYELAPORRO_HEALTH,
            BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.PURPLE, EspadaGround.SZAYELAPORRO,
            new Look(-1, null, UNIFORM, UNIFORM, "fornicaras", 0xE58FB4, 4, 8), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    public Szayelaporro(EntityType<? extends Szayelaporro> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }
}
