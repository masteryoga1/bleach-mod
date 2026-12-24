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
 * Tier Harribel, the Tercera Espada: tanned, with green eyes, short, untidy fair hair and three thin braids, a piece of bone
 * along her jaw, in a white jacket shut from its very high collar to its black sash. She is kept at her post on the court
 * outside the dome ({@code EspadaKeeper.HARRIBEL}), and an operator's summons may make another.
 */
public class Harribel extends NamedEspada {
    /** The cut of her uniform, whatever her form. Declared before her row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("harribel_uniform"));
    /**
     * The third seat, 2,600 maximum reiryoku and 540 health, over Ulquiorra's. An Adjuchas's origin only because a row needs
     * one: what Hollow she was is told nowhere. Neither hole nor number is drawn on her. She names no release, so she
     * is one phase, with a Privaron Espada's numbers and no Gran Rey Cero.
     */
    public static final Row ROW = new Row(3, HollowTier.ADJUCHAS, 2_600.0F, BleachConfig.HARRIBEL_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.BLUE, EspadaGround.HARRIBEL,
            new Look(-1, null, UNIFORM, UNIFORM, "tiburon", 0x3F9FD8, 8, 3), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    public Harribel(EntityType<? extends Harribel> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** No Cero sealed: every Cero's goal asks this before it begins one. */
    @Override
    public boolean keepsCharging() {
        return isReleased() && super.keepsCharging();
    }

    /** No Bala, in any form: her arts go on to her Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }
}
