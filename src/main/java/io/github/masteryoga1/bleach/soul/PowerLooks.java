package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModParticles;
import io.github.masteryoga1.bleach.registry.PowerParticle;
import io.github.masteryoga1.bleach.registry.PowerTint;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * What power looks like as it is used, for those who see spirits. Each of these is one small packet: the client throws the
 * flames and the sparks itself ({@link ModParticles}). Does nothing on the client.
 */
public final class PowerLooks {
    /** How strong an art looks that a soul calls on, a Shikai's release, and a Bankai's or a Resurrección's. */
    public static final float ART = 0.6F;
    public static final float SHIKAI = 1.0F;
    public static final float BANKAI = 2.1F;

    private PowerLooks() {
    }

    /** A power called out by this body: rings, a flash and a pillar of flame, as strong as this. */
    public static void release(LivingEntity body, PowerTint tint, float strength) {
        about(body, tint.of(ModParticles.RELEASE.get(), strength, 8 + Math.round(10.0F * strength)));
    }

    /** Reiatsu that burns about this body for so many ticks. */
    public static void aura(LivingEntity body, PowerTint tint, float strength, int ticks) {
        about(body, tint.of(ModParticles.AURA.get(), strength, ticks));
    }

    /** Reiatsu drawn in to this body's hand for so many ticks. */
    public static void gather(LivingEntity body, PowerTint tint, float strength, int ticks) {
        about(body, tint.of(ModParticles.GATHER.get(), strength, ticks));
    }

    /** Reiatsu drawn in to this place for so many ticks. */
    public static void gatherAt(ServerLevel level, Vec3 at, PowerTint tint, float strength, int ticks) {
        SpiritSenses.particles(level, tint.of(ModParticles.GATHER.get(), strength, ticks), at.x, at.y, at.z, 0, 0.0, 0.0, 0.0, 0.0);
    }

    /** What bursts where a power strikes, about this many blocks round. */
    public static void blast(ServerLevel level, Vec3 at, PowerTint tint, float radius) {
        SpiritSenses.particles(level, tint.of(ModParticles.BLAST.get(), radius, 6), at.x, at.y, at.z, 0, 0.0, 0.0, 0.0, 0.0);
    }

    /** A burst this wide from the blade in this body's hand, as it swings an art out. */
    public static void flourish(LivingEntity body, PowerTint tint, float radius) {
        if (body.level() instanceof ServerLevel level) {
            double side = body.getMainArm() == HumanoidArm.RIGHT ? 0.45 : -0.45;
            Vec3 right = Vec3.directionFromRotation(0.0F, body.getYRot() + 90.0F);
            blast(level, body.getEyePosition().add(body.getLookAngle().scale(1.3)).add(right.scale(side)).subtract(0.0, 0.35, 0.0), tint, radius);
        }
    }

    /** One of the drawn ones here, sent this way. */
    public static void one(ServerLevel level, ParticleOptions what, Vec3 at, Vec3 way) {
        SpiritSenses.particles(level, what, at.x, at.y, at.z, 0, way.x, way.y, way.z, 1.0);
    }

    /** The mark of a cut on this body, on the side of it that faces who cut it. */
    public static void cut(LivingEntity struck, LivingEntity striker, PowerTint tint, float size) {
        if (struck.level() instanceof ServerLevel level) {
            Vec3 middle = struck.getBoundingBox().getCenter(), toward = striker.getEyePosition().subtract(middle);
            double out = Math.min(toward.length() * 0.6, struck.getBbWidth() * 0.5 + 0.35);
            one(level, tint.slash(size, 7), middle.add(toward.normalize().scale(out)), Vec3.ZERO);
        }
    }

    /** What a step leaves where it began or ended, on its way there. */
    public static PowerParticle step(PowerTint tint) {
        return tint.of(ModParticles.STEP.get(), 1.0F, 3);
    }

    /**
     * What this soul's reiatsu looks like: black behind a mask; in its own zanpakutō's colour, if it holds that; or as the
     * souls of its kind are felt.
     */
    public static PowerTint reiatsu(Player player, SoulData data) {
        if (VisoredLogic.isMasked(data) || VisoredLogic.takenOver(data)) {
            return PowerTint.BLACK;
        }
        ItemStack held = player.getMainHandItem();
        return ZanpakutoLogic.isOwnBlade(held, player) && ZanpakutoItem.blade(held).spirit().isPresent()
                ? PowerTint.blade(held) : PowerTint.of(SoulKind.of(data).colour());
    }

    /** One that goes with the body: its way names the body, by its id. */
    private static void about(LivingEntity body, PowerParticle what) {
        if (body.level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, what, body.getX(), body.getY(), body.getZ(), 0, body.getId(), 0.0, 0.0, 1.0);
        }
    }
}
