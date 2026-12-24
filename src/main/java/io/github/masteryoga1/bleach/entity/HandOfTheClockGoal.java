package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Baraggan's axe, the hand of a clock: at a bell he turns his back on his foe, the axe held straight out in both hands, then
 * turns once round where he stands ({@link Baraggan#handAt}), so that it comes to who stood before him halfway. It follows
 * nobody, and goes its round whoever is left. Released, it is told 2 ticks less and goes round quicker. Public for the tests.
 */
public final class HandOfTheClockGoal extends WindUpGoal {
    /** How near one he fights must be as he begins, and how far the line strikes: the axe is drawn to 3.9 from him. */
    public static final double REACH = 4.0;
    /** The foot and the top of its head as drawn, over his feet: crouched, or half a step up or down, a soul is in it. */
    private static final double LOW = 0.6, HIGH = 1.6;
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(Baraggan.AXE_DAMAGE, true, Integer.MAX_VALUE);
    private final Baraggan his;
    private final Set<LivingEntity> met = new HashSet<>();

    HandOfTheClockGoal(Baraggan his) {
        super(his, BleachConfig.BARAGGAN_AXE_SECONDS, () -> Math.max(1,
                BleachConfig.get(BleachConfig.BARAGGAN_AXE_WIND_UP_TICKS) - (his.isReleased() ? 2 : 0)));
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return his.foeWithin(REACH);
    }

    /** He has been turned to his foe, and turns right about. */
    @Override
    protected void begins() {
        met.clear();
        relock(Vec3.directionFromRotation(0.0F, his.getYRot() + 180.0F));
        his.setAct(Baraggan.BACK, his.getYRot());
        SpiritSenses.play(his, ModSounds.BARAGGAN_BELL.get(), his.getSoundSource(), 1.5F, 1.0F, false);
    }

    /** A row of motes under the axe, two abreast, as far out as it goes before stone. */
    @Override
    protected void winds(int ticks) {
        NnoitraArts.trace((ServerLevel) his.level(), his, Vec3.directionFromRotation(0.0F, his.getYRot()), 4.0F, 1.0, REACH,
                LOW, ResurreccionEvents.dust(Baraggan.ROW.look().bladeColour()));
    }

    /** It strikes already who stands where it has been held. */
    @Override
    protected void loose(Vec3 way) {
        his.setAct(Baraggan.TURNS, his.handAt(0.0F));
        passes(his.handAt(0.0F));
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < his.turnTicks();
    }

    @Override
    protected void follows(int ticks, Vec3 way) {
        relock(Vec3.directionFromRotation(0.0F, his.handAt(ticks)));
        winds(ticks);
        if (his.temper) {
            his.breath.wake(his.handAt(ticks), 360.0F / his.turnTicks());
        }
        passes(his.handAt(ticks));
    }

    /**
     * Strikes, once each though the round ends where it began, whom his Cero would, in the open from his chest, that the line
     * meets: aside of it by no more than half its width and half the line's own step, so none on foot runs through between.
     */
    private void passes(float hand) {
        ServerLevel server = (ServerLevel) his.level();
        Vec3 chest = AaronieroArts.chest(his);
        // About a line straight up, so that every side of him is asked.
        for (LivingEntity each : CeroBeam.inCone(server, his, chest, new Vec3(0, 1, 0), REACH, 360.0F)) {
            Vec3 off = each.position().subtract(his.position());
            float aside = Mth.wrapDegrees((float) (Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG) - 90.0F - hand);
            double wide = Mth.atan2(each.getBbWidth() * 0.5, off.horizontalDistance()) * Mth.RAD_TO_DEG;
            if (Math.abs(aside) <= wide + 180.0 / his.turnTicks() && off.y <= HIGH
                    && off.y + each.getBbHeight() >= LOW && met.add(each)
                    && each.hurt(CeroBeam.sourceOf(server, his, AaronieroArts.standIn(server, chest), BLOW),
                    (float) BleachConfig.get(BleachConfig.BARAGGAN_AXE_DAMAGE))) {
                // Level and away from him, some block and a half, but not into a wall, nor over a drop or lava.
                Vec3 way = new Vec3(off.x, 0.0, off.z).normalize();
                if (server.noCollision(each, each.getBoundingBox().expandTowards(way.scale(1.5)))
                        && VisoredEvents.safeOutward(server, each, way)) {
                    each.push(way.scale(0.7 * (1.0 - each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))));
                    each.hurtMarked = true;
                }
            }
        }
    }
}
