package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Yammy Llargo, the Diez Espada, the tallest of them sealed: tan, bald, bushy black hair at the sides of his head, the
 * lower jaw of his mask along his chin, the 10 on his left shoulder, and a white jacket open on the hole in his chest. He is
 * kept at his post on bare floor ({@code EspadaKeeper.YAMMY}), and an operator's summons may make another. He carries his
 * blade, Ira, but it is drawn sheathed at his hip, never in his hand ({@code YammyModel}). His fight is his kind's.
 */
public class Yammy extends NamedEspada {
    /** How large he is beside any Arrancar NPC: 0.77 by 2.3 blocks. His box, eyes, muzzle and drawing all follow it. */
    public static final float SIZE = 1.278F;
    /** How far his mouth is under his eyes, in blocks at a size of 1. */
    public static final double MOUTH_DROP = 0.1;
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("yammy_uniform"));
    /**
     * The tenth seat, 1,500 maximum reiryoku, as little as a seat asks by default, and 360 health, both under Aaroniero's.
     * An Adjuchas's origin only because a row needs one: what Hollow he was is told nowhere. He names no release, so he is
     * one phase, with a Privaron Espada's numbers and no Gran Rey Cero, and his Cero is the frame's own red.
     */
    public static final Row ROW = new Row(10, HollowTier.ADJUCHAS, 1_500.0F, BleachConfig.YAMMY_HEALTH,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PURPLE, EspadaGround.YAMMY,
            new Look(1, ArrancarRank.Spot.SHOULDER_LEFT, UNIFORM, UNIFORM, "ira", 0xC1442E, 0, 10), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** His size stands from the first, as {@link Nnoitra}'s does. */
    public Yammy(EntityType<? extends Yammy> type, Level level) {
        super(type, level);
        refreshDimensions();
    }

    /** An Arrancar NPC's, at his size. */
    public static AttributeSupplier.Builder createAttributes() {
        return ArrancarNpc.createAttributes().add(Attributes.SCALE, SIZE);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** Before his mouth, where another's gathers before its eyes, and short of a wall as theirs. Both sides. */
    @Override
    public Vec3 ceroMuzzle(float partialTick) {
        return shortOfWall(getEyePosition(partialTick).add(0.0, -MOUTH_DROP * getScale(), 0.0)
                .add(getViewVector(partialTick).scale(MUZZLE_AHEAD * getScale())), partialTick);
    }
}
