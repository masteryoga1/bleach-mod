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
 * Coyote Starrk, the Primera Espada: the last of the ten rows, so that no seat is left open. He keeps his post on a bed among
 * ribs of bone, outside the dome, whole in one phase to his fall. Until a power of his own comes he fights as the kind does.
 */
public class Starrk extends NamedEspada {
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("starrk_uniform"));
    /**
     * His row: the first seat; an Adjuchas risen, as the row must name one, though no account says what Hollow he was; the
     * most reiryoku of the ten; neither hole nor number drawn; no release yet; and a Privaron Espada's numbers.
     */
    public static final Row ROW = new Row(1, HollowTier.ADJUCHAS, 3_000.0F, BleachConfig.STARRK_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.BLUE, EspadaGround.STARRK,
            new Look(-1, null, UNIFORM, UNIFORM, "los_lobos", 0x3E7FD6, 11, 1), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    public Starrk(EntityType<? extends Starrk> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }
}
