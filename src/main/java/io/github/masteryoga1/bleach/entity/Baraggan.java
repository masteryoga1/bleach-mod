package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;

/**
 * Baraggan Louisenbairn, the Segunda Espada: an old, broad king with white hair swept back and a heavy moustache, an old scar
 * over his shut right eye and a crown of bone on his brow, in a long white coat with a collar of dark fur, a great axe in his
 * hand. He is kept at his post before the throne of a hall with no roof, outside the dome ({@code EspadaKeeper.BARAGGAN}),
 * and an operator's summons may make another.
 */
public class Baraggan extends NamedEspada {
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("baraggan_uniform"));
    /**
     * The second seat, 2,800 maximum reiryoku and 600 health, over every seat's below his. An Adjuchas's origin only because
     * a row needs one: what Hollow he was is told nowhere. Neither hole nor number is drawn on him: his coat hides the one,
     * and where he bears the other is not known. He names no release, so he is one phase, with a Privaron Espada's numbers
     * and no Gran Rey Cero.
     */
    public static final Row ROW = new Row(2, HollowTier.ADJUCHAS, 2_800.0F, BleachConfig.BARAGGAN_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.PURPLE, EspadaGround.BARAGGAN,
            new Look(-1, null, UNIFORM, UNIFORM, "arrogante", 0x4B3B63, 10, 2), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    public Baraggan(EntityType<? extends Baraggan> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** No Cero, in any form: every Cero's goal asks this before it begins one. */
    @Override
    public boolean keepsCharging() {
        return false;
    }

    /** No Bala, in any form: his arts go on to his Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }
}
