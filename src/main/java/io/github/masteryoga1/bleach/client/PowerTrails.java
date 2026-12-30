package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.HeiligPfeil;
import io.github.masteryoga1.bleach.registry.PowerTint;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * The flames and the sparks that a shot of power sheds as it goes. They are thrown here and not by the shots themselves, as only
 * a client knows whether its player sees spirits, and one who does not would see sparks coming off nothing.
 */
final class PowerTrails {
    /** The most sparks a fired Cero throws in a tick, and how much of its light must be left for it to throw any. */
    private static final int MOST_SPARKS = 10;
    private static final float STILL_BRIGHT = 0.3F;

    private PowerTrails() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(PowerTrails::onEntityTick);
    }

    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity shot = event.getEntity();
        if (!shot.level().isClientSide() || shot.isRemoved()) {
            return;
        }
        if (shot instanceof GetsugaTensho wave) {
            if (!ClientSouls.isHiddenFromViewer(wave)) {
                wake(wave, wave.getRandom());
            }
        } else if (shot instanceof CeroBeam beam) {
            if (beam.isFired() && !ClientSouls.isHiddenFromViewer(beam)) {
                crackle(beam, beam.getRandom());
            }
        } else if (shot instanceof HeiligPfeil arrow && arrow.isFlying() && !ClientSouls.isHiddenFromViewer(arrow)) {
            spark(arrow, arrow.getRandom());
        }
    }

    /** What a Getsuga Tenshō leaves behind as it flies, all along its width. */
    private static void wake(GetsugaTensho wave, RandomSource random) {
        PowerTint tint = wave.tint();
        float charge = wave.charge();
        Vec3 motion = wave.getDeltaMovement();
        Vec3 across = Vec3.directionFromRotation(0.0F, wave.getYRot() + 90.0F).scale(GetsugaTensho.halfWidthFor(charge));
        int flames = 3 + Math.round(3.0F * charge);
        for (int i = 0; i < flames + 2; i++) {
            double side = random.nextDouble() * 2.0 - 1.0;
            Vec3 at = wave.position().add(across.scale(side)).subtract(motion.scale(0.25 + 0.5 * random.nextDouble()))
                    .add(0.0, (random.nextDouble() - 0.5) * GetsugaTensho.halfHeightFor(charge), 0.0);
            Vec3 way = motion.scale(0.12 + 0.1 * random.nextDouble()).add(across.scale(side * 0.03))
                    .add(0.0, (random.nextDouble() - 0.4) * 0.06, 0.0);
            wave.level().addParticle(i < flames ? tint.wisp(0.3F + 0.22F * charge, 7 + random.nextInt(6)) : tint.spark(0.5F, 6 + random.nextInt(5)),
                    at.x, at.y, at.z, way.x, way.y, way.z);
        }
    }

    /** What leaps off a fired Cero, more of it off a longer and a wider one. */
    private static void crackle(CeroBeam beam, RandomSource random) {
        float left = beam.fade(1.0F), radius = beam.radius();
        Vec3 reach = beam.reach();
        if (left <= STILL_BRIGHT) {
            return;
        }
        int most = Math.min(MOST_SPARKS, Math.round((float) reach.length() * radius * 0.5F * left));
        PowerTint tint = CeroBeam.tint(beam.colour());
        Level level = beam.level();
        for (int i = random.nextInt(2); i <= most; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).cross(reach).normalize();
            Vec3 at = beam.position().add(reach.scale(random.nextDouble())).add(out.scale(radius * 0.8));
            Vec3 way = out.scale(0.12 + 0.16 * radius);
            level.addParticle(i % 3 == 0 ? tint.wisp(0.25F + 0.2F * radius, 8) : tint.spark(0.4F, 7), at.x, at.y, at.z, way.x, way.y, way.z);
        }
    }

    /** What an arrow of reishi sheds: a spark each tick, which drifts after it. */
    private static void spark(HeiligPfeil arrow, RandomSource random) {
        Vec3 on = arrow.getDeltaMovement(), at = arrow.position().subtract(on.scale(random.nextDouble()));
        arrow.level().addParticle(PowerTint.REISHI.spark(0.35F + 0.25F * arrow.charge(), 5 + random.nextInt(5)), at.x, at.y, at.z,
                on.x * 0.08 + random.nextGaussian() * 0.025, on.y * 0.08 + random.nextGaussian() * 0.025,
                on.z * 0.08 + random.nextGaussian() * 0.025);
    }
}
