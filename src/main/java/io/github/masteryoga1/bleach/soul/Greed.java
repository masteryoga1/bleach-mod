package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.HarribelArts;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Greed, Aaroniero's: long arms shoot out of their bearer, seize the nearest foes, drag them close and bite, which mends it. In
 * the second release they reach further, all about it, and there are more.
 */
final class Greed implements AspectArt {
    static final AspectArt ART = new Greed();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Aaroniero.GLOTONERIA_DAMAGE, true, 1);
    private static final double REACH = 10.0, FULL_REACH = 14.0;
    private static final float ARC = 120.0F, THICK = 0.13F;
    private static final int MOST = 3, FULL_MOST = 6;
    /** Ticks they drag, how near, how fast in blocks a tick, and how far one may get before they lose it. */
    private static final int DRAGS = 12;
    private static final double NEAR = 2.2, PACE = 0.6, PLAYER_PACE = 0.5, SLIPS = 4.0;
    /** Ticks between two pictures of the arms, and how long each is seen. */
    private static final int SHOWN = 2, SEEN = 4;

    private Greed() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        double reach = full ? FULL_REACH : REACH;
        // All round, about a line straight up: about another it may lose what is right behind.
        List<LivingEntity> met = CeroBeam.inCone(level, bearer, middle(bearer), full ? new Vec3(0.0, 1.0, 0.0)
                : bearer.getLookAngle(), reach, full ? 360.0F : ARC);
        if (met.isEmpty()) {
            return Component.translatable("message.bleach.aspect.greed.nobody");
        }
        data.going = new Arms(List.copyOf(met.subList(0, Math.min(met.size(), full ? FULL_MOST : MOST))), reach + SLIPS, full);
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, ModSounds.AARONIERO_LASH.get(), SoundSource.PLAYERS, 1.2F, 0.8F, false);
        return null;
    }

    private static Vec3 middle(Player bearer) {
        return bearer.position().add(0.0, bearer.getBbHeight() * 0.6, 0.0);
    }

    private static final class Arms implements Going {
        private final List<LivingEntity> prey;
        private final double reach;
        private final boolean full;
        private int age;

        private Arms(List<LivingEntity> prey, double reach, boolean full) {
            this.prey = prey;
            this.reach = reach;
            this.full = full;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            boolean bites = ++age > DRAGS;
            for (LivingEntity each : prey) {
                if (!each.isAlive() || each.isRemoved() || each.level() != level || bearer.distanceTo(each) > reach
                        || !CeroBeam.mayStrike(bearer, each)
                        || !CeroBeam.inTheOpen(level, middle(bearer), each.getBoundingBox())) {
                    continue;
                }
                if (bites) {
                    bite(level, bearer, data, each);
                } else {
                    drags(level, bearer, each);
                }
                if (bites || age % SHOWN == 1) {
                    CeroBeam.trace(level, null, new CeroBeam.Shot(middle(bearer), each.getBoundingBox().getCenter(), false, false,
                            List.of(), 0), THICK, DeathAspect.GREED.colour(), SEEN);
                }
            }
            return !bites;
        }

        /** A tick's pull, less by what it resists. A player is pulled now and then, and over no edge. */
        private void drags(ServerLevel level, Player bearer, LivingEntity each) {
            Vec3 way = bearer.position().subtract(each.position());
            if (way.length() <= NEAR + each.getBbWidth() / 2.0) {
                return;
            }
            if (each instanceof Player) {
                if (age % 4 == 1) {
                    HarribelArts.safePush(level, each, way, PLAYER_PACE);
                }
                return;
            }
            double pace = PACE * (1.0 - each.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (pace > 0.0) {
                each.setDeltaMovement(way.normalize().scale(pace).add(0.0, 0.06, 0.0));
                each.resetFallDistance();
                each.hurtMarked = true;
            }
        }

        private void bite(ServerLevel level, Player bearer, SoulData data, LivingEntity each) {
            float had = each.getHealth();
            Vec3 at = each.getBoundingBox().getCenter();
            boolean hurt = BankaiArts.strikeBeside(level, bearer, each, KIND, middle(bearer),
                    AspectLogic.harm(data, DeathAspect.GREED, full));
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 1.0F, 0.6F, false);
            if (hurt) {
                SpiritSenses.particles(level, ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.1);
                bearer.heal((float) (Math.max(0.0F, had - Math.max(0.0F, each.getHealth()))
                        * BleachConfig.get(BleachConfig.GREED_MENDS)));
                bearer.getFoodData().eat(2, 0.3F);
            }
        }
    }
}
