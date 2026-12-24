package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;

/**
 * Nnoitra Gilga, the Quinto Espada: very tall, thin and long-limbed, with long black hair, a wide grin, a white patch over
 * his left eye, a great round hood behind his head, a white jacket open at the chest, wide hakama and boots with curled
 * toes, his sealed blade, Santa Teresa, a pole taller than he is, in his hand. He is kept at his post on bare floor ({@code
 * EspadaKeeper.NNOITRA}), and an operator's summons may make another. He fights with what every Arrancar NPC has.
 */
public class Nnoitra extends NamedEspada {
    /** How large he is beside any Arrancar NPC: 2.07 blocks tall. His box, eyes, muzzle and drawing all follow it. */
    public static final float SIZE = 1.15F;
    /** His blade's name and his Cero, which every other Arrancar NPC fires red. */
    private static final int GOLD = 0xE8C84A;
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("nnoitra_uniform"));
    /**
     * The fifth seat and 2,200 maximum reiryoku, over Grimmjow's, as his health is. An Adjuchas's origin only because a row
     * needs one: what Menos he was is stated nowhere, nor claimed anywhere here. No hole, number or mark is drawn on him.
     * His bar is white, and Santa Teresa is the Arrancar blade's model 6. He names no release, so he is one phase, whole to
     * his fall. His numbers are a Privaron Espada's, and he never fires the Gran Rey Cero.
     */
    public static final Row ROW = new Row(5, HollowTier.ADJUCHAS, 2_200.0F, BleachConfig.NNOITRA_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.YELLOW, EspadaGround.NNOITRA,
            new Look(-1, null, UNIFORM, UNIFORM, "santa_teresa", GOLD, 6, 5), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** His size stands from the first: a body just made has its type's until its dimensions are asked for again. */
    public Nnoitra(EntityType<? extends Nnoitra> type, Level level) {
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

    /** The frame's, at home or away, in his gold. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec(spec.damage(), spec.range(), spec.radius(), spec.blastRadius(), spec.blastShare(),
                spec.maxBlocks(), spec.knockback(), GOLD, spec.chargeTicks(), spec.aimLockTicks(), spec.breaksBlocks());
    }
}
