package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Sonido;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ulquiorra Cifer, the Cuarta Espada: thin and very pale, with short, untidy black hair, half a horned helmet on the left of
 * his head, a green line down his face from each eye and his hole at his throat, in a long white coat with a high collar
 * and two tails. He is kept at his post on the terrace about the fifth tower ({@code EspadaKeeper.ULQUIORRA}), on real
 * night, and an operator's summons may make another.
 *
 * <p>His ground ends in a drop, as no other's does, and he may leave it: a hard blow lifts him over the rail, or he goes
 * after a foe, as any mob with one drops as far as its health would bear. The frame walks him home only with no foe, and
 * only where his path finds one of the two stairs; his Sonído never climbs. So he goes home by himself
 * ({@link #mustGoBack}).
 */
public class Ulquiorra extends NamedEspada {
    /** How long he may be off his ground at home before he is set back at his post, in ticks: 2 seconds. */
    public static final int OFF_GROUND_TICKS = 40;
    /** His blade's name, and his Cero as he fires it sealed, brighter. */
    static final int BLADE_GREEN = 0x3FBF7F, CERO_GREEN = 0x5CF08C;
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("ulquiorra_uniform"));
    /**
     * The fourth seat, 2,400 maximum reiryoku and 480 health, over Nnoitra's. An Adjuchas's origin only because a row needs
     * one: what Hollow he was is told nowhere. His hole is at his throat, and his coat hides his number. He names no
     * release, so he is one phase, with a Privaron Espada's numbers and no Gran Rey Cero.
     */
    public static final Row ROW = new Row(4, HollowTier.ADJUCHAS, 2_400.0F, BleachConfig.ULQUIORRA_HEALTH,
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.PURPLE, EspadaGround.ULQUIORRA,
            new Look(0, null, UNIFORM, UNIFORM, "murcielago", BLADE_GREEN, 0, 4), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** The ticks on end he has been off his ground at home; never saved. */
    private int offGround;

    public Ulquiorra(EntityType<? extends Ulquiorra> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    /** The frame's, at home or away, in his green. */
    @Override
    public CeroBeam.Spec ceroSpec() {
        CeroBeam.Spec spec = super.ceroSpec();
        return new CeroBeam.Spec(spec.damage(), spec.range(), spec.radius(), spec.blastRadius(), spec.blastShare(),
                spec.maxBlocks(), spec.knockback(), CERO_GREEN, spec.chargeTicks(), spec.aimLockTicks(), spec.breaksBlocks());
    }

    /**
     * Whether, in Hueco Mundo, this long off his ground sends him home from this cell: 2 seconds anywhere off it, in the
     * doorway too, and never on it, a stair's lowest step included. How high he stands is not asked: his ground says it.
     */
    public static boolean mustGoBack(BlockPos cell, int ticks) {
        return ticks >= OFF_GROUND_TICKS && !onTerrace(cell);
    }

    /** On his ground and within the terrace's round: its columns hold a few cells of bare dome too, at its wall's foot. */
    private static boolean onTerrace(BlockPos cell) {
        return ROW.ground().palace().holds(cell.getX(), cell.getY(), cell.getZ())
                && HuecoMundoPlan.radius(cell.getX(), cell.getZ()) < HuecoMundoPlan.ULQUIORRA_CROWN_RADIUS;
    }

    /** At home he is set back at his post when he must be, once its chunk ticks: in one that does not, he would be lost. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        offGround = level().dimension() != BleachWorlds.HUECO_MUNDO || isBeaten() || onTerrace(blockPosition())
                ? 0 : offGround + 1;
        Vec3 post = ROW.ground().post();
        if (mustGoBack(blockPosition(), offGround) && level() instanceof ServerLevel server
                && server.isPositionEntityTicking(BlockPos.containing(post))) {
            setBack(server, post);
        }
    }

    /**
     * Stands him at this post at once, off whatever he rides, his fall and his motion ended, in a Sonído's dust where he was
     * and where he is. His foe and the harm done him stay, so the fight goes on. Public for the tests.
     */
    public void setBack(ServerLevel server, Vec3 post) {
        Vec3 start = position();
        stopRiding();
        teleportTo(post.x, post.y, post.z);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        Sonido.effects(server, start);
        Sonido.effects(server, post);
    }
}
