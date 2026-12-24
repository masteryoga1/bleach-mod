package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Baraggan's touch: a slow breath, and his free hand held out at the one he hunts, a grey light in its palm. One that still
 * stands before him then takes a light blow, and with it three of his years. Public for the tests.
 */
public final class TouchOfYearsGoal extends WindUpGoal {
    /** How near his foe must be as he begins, how far his hand reaches, and how wide before him, in degrees. */
    public static final double WITHIN = 2.5, REACH = 3.0;
    private static final float ARC = 90.0F;
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(Baraggan.TOUCH_DAMAGE, true, Integer.MAX_VALUE);
    private final Baraggan his;
    @Nullable
    private LivingEntity foe;

    TouchOfYearsGoal(Baraggan his) {
        super(his, BleachConfig.BARAGGAN_TOUCH_SECONDS, BleachConfig.BARAGGAN_TOUCH_WIND_UP_TICKS);
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return his.distanceTo(target) <= WITHIN;
    }

    @Override
    protected void begins() {
        foe = his.getTarget();
        his.setAct(Baraggan.TOUCHES, his.getYRot());
        SpiritSenses.play(his, ModSounds.BARAGGAN_BREATH.get(), his.getSoundSource(), 1.5F, 1.0F, false);
    }

    @Override
    protected void winds(int ticks) {
        Vec3 palm = his.hand(his.getMainArm().getOpposite(), 1.0F);
        SpiritSenses.particles((ServerLevel) his.level(), ResurreccionEvents.dust(Baraggan.PALE), palm.x, palm.y, palm.z, 2,
                0.05, 0.05, 0.05, 0.0);
    }

    /** From his chest, as his axe strikes, so stone, a Dankū and a raised shield stop it: a blow refused lays no year. */
    @Override
    protected void loose(Vec3 way) {
        ServerLevel server = (ServerLevel) his.level();
        Vec3 chest = AaronieroArts.chest(his);
        if (foe != null && his.distanceTo(foe) <= REACH && CeroBeam.inCone(server, his, chest, way, REACH, ARC).contains(foe)
                && foe.hurt(CeroBeam.sourceOf(server, his, AaronieroArts.standIn(server, chest), BLOW),
                (float) BleachConfig.get(BleachConfig.BARAGGAN_TOUCH_DAMAGE)) && foe.isAlive()) {
            his.ages(foe, 3);
        }
    }
}
