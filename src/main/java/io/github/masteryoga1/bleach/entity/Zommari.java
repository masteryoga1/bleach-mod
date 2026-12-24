package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Zommari Rureaux, the Séptima Espada: dark-skinned, his head shaved, with a low row of short points over its crown,
 * eight short lines on his brow and a mark at each side of his jaw, small white earrings, a string of white beads, a
 * loose, high-collared white jacket and hakama, and his sealed blade, Brujería, in his hand. He is kept at his post among
 * his hall's pillars ({@code EspadaKeeper.ZOMMARI}), and an operator's summons may make another. He fights with what
 * every Arrancar NPC has, but his Sonído comes again sooner, and a blow by hand may find only an image he left
 * ({@link #catches}).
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
    /** How long an image he leaves at a blow stands, in ticks. */
    private static final int IMAGE_TICKS = 20;

    public Zommari(EntityType<? extends Zommari> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** His own ({@code [bosses.espada] zommari_sonido_ticks}), not a Privaron Espada's. */
    @Override
    protected int sonidoWait() {
        return BleachConfig.get(BleachConfig.ZOMMARI_SONIDO_TICKS);
    }

    /**
     * Sealed, a creature's own blow by hand finds an image he left: he has stepped behind whoever struck, or aside, and
     * turned to them. It is never chance. It takes a Sonído, so the next blow lands until {@link #sonidoWait} is over since
     * any step of his, as does one where he can step nowhere, one struck while he is bound or held, gathers a Cero or winds
     * up, and one inside his immunity after a blow. An art always finds him. Server side, anywhere.
     */
    @Override
    protected boolean catches(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel) || !BakudoEffect.ownBlow(source)
                || !(source.getEntity() instanceof LivingEntity striker) || isReleased() || !sonidoReady()
                || invulnerableTime > Grimmjow.IMMUNE_ABOVE || charging != null || BakudoEffect.bound(this)
                || BakudoEffect.bound(striker) || SpiritEvents.cannotTouch(striker, this)) {
            return false;
        }
        Vec3 stood = position(), toward = striker.position().subtract(stood), aside = new Vec3(-toward.z, 0.0, toward.x);
        double across = toward.horizontalDistance();
        float faced = yBodyRot;
        // Two blocks past them, a block at least to end clear of them; or else three aside, to one hand or the other.
        if (!sonido(toward, across + 2.0, across + 1.0) && !sonido(aside, 3.0, SONIDO_MIN_STEP)
                && !sonido(aside.reverse(), 3.0, SONIDO_MIN_STEP)) {
            return false;
        }
        SonidoImage.leave(this, stood, faced, IMAGE_TICKS);
        turnTo(striker.position().subtract(position()));
        return true;
    }
}
