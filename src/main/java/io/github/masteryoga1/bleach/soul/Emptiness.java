package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.LanzaGoal;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Emptiness, Ulquiorra's: a black Cero, his Cero Oscuras, through all it meets. In the second release his Lanza del Relámpago
 * instead, a lance of light that bursts where its bearer looked.
 */
final class Emptiness implements AspectArt {
    static final AspectArt ART = new Emptiness();
    private static final CeroBeam.Kind OSCURAS = new CeroBeam.Kind(Ulquiorra.OSCURAS_DAMAGE, false, Integer.MAX_VALUE);
    private static final double RANGE = 48.0, THROW = 40.0, RADIUS = 5.0, HANDS = 2.3;
    private static final float WIDE = 0.9F, BLAST = 2.5F, BLAST_SHARE = 0.5F, THROWS = 1.0F, VOLUME = 2.0F;
    /** Ticks each gathers, and how long the Cero is seen. */
    private static final int GATHERS = 14, GROWS = 24, SEEN = 16;

    private Emptiness() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        Vec3 place = null;
        if (full) {
            HitResult seen = GintoSpells.look(bearer, THROW);
            if (seen == null || seen.getType() == HitResult.Type.MISS) {
                return Component.translatable("message.bleach.aspect.emptiness.far");
            }
            place = LanzaGoal.floor(level, seen instanceof EntityHitResult body
                    ? SpiritProjectiles.bodyOf(body.getEntity()).position() : seen.getLocation(), 0.5);
        }
        data.going = new Gathering(level, place);
        SpiritSenses.play(bearer, full ? ModSounds.ULQUIORRA_LANZA.get() : ModSounds.ULQUIORRA_OSCURAS.get(),
                SoundSource.PLAYERS, VOLUME, 1.0F, false);
        return null;
    }

    /** What gathers in its bearer's hands: a black Cero, or a lance for this place. */
    private static final class Gathering implements Going {
        private final ServerLevel begun;
        @Nullable
        private final Vec3 place;
        private int age;

        private Gathering(ServerLevel begun, @Nullable Vec3 place) {
            this.begun = begun;
            this.place = place;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (place == null) {
                return cero(level, bearer, data);
            }
            // Carried off since, to another world or far from where he aimed, he lets it go.
            return level == begun && bearer.position().closerThan(place, THROW + 10.0) && lance(level, bearer, data, place);
        }

        private boolean cero(ServerLevel level, Player bearer, SoulData data) {
            Vec3 from = CeroBeam.muzzleOf(bearer, 1.0F);
            if (++age < GATHERS) {
                double about = 0.5 * (1.0 - (double) age / GATHERS) + 0.05;
                SpiritSenses.particles(level, ParticleTypes.SQUID_INK, from.x, from.y, from.z, 4, about, about, about, 0.0);
                SpiritSenses.particles(level, AspectEvents.dust(DeathAspect.EMPTINESS, 0.8F), from.x, from.y, from.z, 6, about,
                        about, about, 0.0);
                return true;
            }
            CeroBeam.Spec spec = new CeroBeam.Spec(AspectLogic.harm(data, DeathAspect.EMPTINESS, false), RANGE, WIDE, BLAST,
                    BLAST_SHARE, 0, THROWS, CeroBeam.OSCURAS_EDGE, 1, 0, false);
            CeroBeam.Shot shot = CeroBeam.fire(level, bearer, AaronieroArts.standIn(level, from), from, bearer.getLookAngle(),
                    spec, OSCURAS);
            CeroBeam.trace(level, bearer, shot, WIDE, CeroBeam.OSCURAS_EDGE, SEEN);
            return false;
        }

        private boolean lance(ServerLevel level, Player bearer, SoulData data, Vec3 at) {
            double high = HANDS * bearer.getScale();
            if (age < GROWS) {
                LanzaGoal.rings(level, at, RADIUS, age);
                double grown = 1.5 * ++age / GROWS;
                Vec3 along = Vec3.directionFromRotation(0.0F, bearer.getYRot());
                SpiritSenses.particles(level, ParticleTypes.END_ROD, bearer.getX(), bearer.getY() + high, bearer.getZ(), 5,
                        Math.abs(along.x) * grown, 0.03, Math.abs(along.z) * grown, 0.0);
                return true;
            }
            bearer.swing(InteractionHand.MAIN_HAND, true);
            // No higher than his eyes under a low roof.
            Vec3 hands = CeroBeam.inTheOpen(level, bearer.getEyePosition(), bearer.getBoundingBox().move(0.0, high, 0.0))
                    ? bearer.position().add(0.0, high, 0.0) : bearer.getEyePosition();
            LanzaGoal.falls(level, bearer, hands, at, RADIUS, AspectLogic.harm(data, DeathAspect.EMPTINESS, true), VOLUME);
            return false;
        }
    }
}
