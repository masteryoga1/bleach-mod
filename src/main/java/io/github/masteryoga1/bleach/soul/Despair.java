package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * Despair, Nnoitra's: great scythes cut to one side of their bearer and the other, and while they do its hide is harder than
 * ever. In the second release there are more of them, and the last goes all the way round.
 */
final class Despair implements AspectArt {
    static final AspectArt ART = new Despair();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Nnoitra.SWEEP_DAMAGE, true, 1);
    private static final int CUTS = 4, FULL_CUTS = 6, EACH = 7;
    private static final double REACH = 4.8, FULL_REACH = 5.8, PUSHES = 0.2, THROWS = 1.0;
    /** A cut's arc and how far to the side its middle is, in degrees. */
    private static final float ARC = 170.0F, ASIDE = 30.0F;
    /** How thick a blade is seen, how much higher one end of its way is, and for how long. */
    private static final float THICK = 0.12F, TILT = 1.4F;
    private static final int SEEN = 6;

    private Despair() {
    }

    @Override
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        data.going = new Scythes(full);
        SpiritSenses.play(bearer, ModSounds.NNOITRA_SCYTHES.get(), SoundSource.PLAYERS, 1.2F, 1.0F, false);
        return null;
    }

    /** While they cut, a blow does less. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player bearer && !bearer.level().isClientSide() && SoulLogic.hasSoul(bearer)
                && SoulLogic.get(bearer).going instanceof Scythes && event.getSource().getEntity() != null
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * (1.0F - (float) BleachConfig.get(BleachConfig.DESPAIR_HIDE)));
        }
    }

    private static final class Scythes implements Going {
        private final boolean full;
        private int age;

        private Scythes(boolean full) {
            this.full = full;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            int cuts = full ? FULL_CUTS : CUTS;
            if (age % EACH == 0) {
                cut(level, bearer, data, age / EACH % 2 == 0, full && age / EACH == cuts - 1);
            }
            return ++age <= (cuts - 1) * EACH;
        }

        private void cut(ServerLevel level, Player bearer, SoulData data, boolean right, boolean round) {
            Vec3 middle = bearer.position().add(0.0, bearer.getBbHeight() * 0.55, 0.0);
            double reach = (full ? FULL_REACH : REACH) * bearer.getScale();
            float yaw = bearer.getYRot() + (right ? ASIDE : -ASIDE), arc = round ? 360.0F : ARC;
            // All round, about a line straight up: about a level one it may lose what is right behind.
            Vec3 axis = round ? new Vec3(0.0, 1.0, 0.0) : Vec3.directionFromRotation(0.0F, yaw);
            float harm = AspectLogic.harm(data, DeathAspect.DESPAIR, full);
            for (LivingEntity each : CeroBeam.inCone(level, bearer, middle, axis, reach, arc)) {
                Vec3 moved = each.getDeltaMovement();
                if (BankaiArts.strikeBeside(level, bearer, each, KIND, middle, harm)) {
                    // Not thrown out from under the next.
                    each.setDeltaMovement(moved);
                    each.knockback(round ? THROWS : PUSHES, bearer.getX() - each.getX(), bearer.getZ() - each.getZ());
                    each.hurtMarked = true;
                }
            }
            shows(level, middle, yaw, arc, reach, right);
            bearer.swing(right ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            SpiritSenses.play(bearer, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, round ? 0.4F : 0.6F, false);
        }

        /** A blade of light along the arc, high at one end and low at the other, with the wind of it within. */
        private static void shows(ServerLevel level, Vec3 middle, float yaw, float arc, double reach, boolean right) {
            DustParticleOptions gold = AspectEvents.dust(DeathAspect.DESPAIR, 1.2F);
            int steps = Math.round(arc / 17.0F);
            Vec3 last = null;
            for (int i = 0; i <= steps; i++) {
                float share = (float) i / steps - 0.5F;
                Vec3 at = middle.add(Vec3.directionFromRotation(0.0F, yaw + share * arc).scale(reach))
                        .add(0.0, (right ? share : -share) * TILT, 0.0);
                if (last != null) {
                    // Thickest in its middle, as a crescent is.
                    CeroBeam.trace(level, null, new CeroBeam.Shot(last, at, false, false, List.of(), 0),
                            0.05F + THICK * Mth.cos((share - 0.5F / steps) * Mth.PI), DeathAspect.DESPAIR.colour(), SEEN);
                }
                last = at;
                SpiritSenses.particles(level, gold, at.x, at.y, at.z, 2, 0.15, 0.1, 0.15, 0.0);
                if (i % 2 == 1) {
                    Vec3 within = middle.lerp(at, 0.6);
                    SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, within.x, within.y, within.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }
}
