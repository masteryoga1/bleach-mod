package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Rage, Yammy's: its bearer stamps, and grows with its anger for a while; nothing throws it about, and its own blows land the
 * harder the more it is hurt. In the second release it is a giant, for longer.
 */
final class Rage implements AspectArt {
    static final AspectArt ART = new Rage();
    static final ResourceLocation ID = BleachMod.id("rage");
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Yammy.STAMP_DAMAGE, true, 1);
    private static final double REACH = 4.5, FULL_REACH = 7.0, THROWS = 0.9;
    /** How much bigger it gets, and by how much a tick. */
    private static final double GROWS = 0.35, FULL_GROWS = 0.9, STEP = 0.07;
    /** The share of its harder blows it has unhurt. */
    private static final float UNHURT = 0.25F;
    private static final double STEADY = 0.7;

    private Rage() {
    }

    @Override
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        double reach = full ? FULL_REACH : REACH;
        Vec3 at = bearer.position().add(0.0, 0.3, 0.0);
        float harm = AspectLogic.harm(data, DeathAspect.RAGE, full);
        for (LivingEntity each : BankaiArts.within(level, bearer, at, reach)) {
            if (BankaiArts.strikeBeside(level, bearer, each, KIND, at, harm)) {
                each.knockback(THROWS, bearer.getX() - each.getX(), bearer.getZ() - each.getZ());
                each.hurtMarked = true;
            }
        }
        SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 6, reach * 0.4, 0.2, reach * 0.4, 0.0);
        SpiritSenses.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 20, reach * 0.4, 0.1, reach * 0.4, 0.02);
        SpiritSenses.play(bearer, ModSounds.YAMMY_STAMP.get(), SoundSource.PLAYERS, 1.5F, 1.0F, false);
        SpiritSenses.play(bearer, ModSounds.YAMMY_SHOUT.get(), SoundSource.PLAYERS, 1.5F, full ? 0.8F : 1.0F, false);
        double lasts = BleachConfig.get(BleachConfig.RAGE_SECONDS) * (full ? 30.0 : 20.0);
        data.going = new Fury(full ? FULL_GROWS : GROWS, now + Math.round(lasts));
        return null;
    }

    /** Its own blows land harder, the most next to death. */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (BakudoEffect.ownBlow(event.getSource()) && event.getSource().getEntity() instanceof Player bearer
                && !bearer.level().isClientSide() && SoulLogic.hasSoul(bearer) && SoulLogic.get(bearer).going instanceof Fury) {
            float hurt = 1.0F - Math.clamp(bearer.getHealth() / bearer.getMaxHealth(), 0.0F, 1.0F);
            event.setAmount(event.getAmount() * (1.0F + (float) BleachConfig.get(BleachConfig.RAGE_BLOWS)
                    * AspectLogic.strength(SoulLogic.get(bearer), DeathAspect.RAGE) * (UNHURT + (1.0F - UNHURT) * hurt)));
        }
    }

    private static final class Fury implements Going {
        private final double most;
        private final long until;
        private double grown;

        private Fury(double most, long until) {
            this.most = most;
            this.until = until;
        }

        @Override
        public boolean tick(ServerLevel level, Player bearer, SoulData data, long now) {
            if (now >= until) {
                return false;
            }
            // Only into room, and smaller again where there is none, as a Menos.
            double next = Math.min(most, grown + STEP);
            if (grown > 0.0 && !MenosBody.roomFor(bearer, bearer.getBoundingBox().deflate(1.0E-3))) {
                size(bearer, Math.max(0.0, grown - STEP));
            } else if (next > grown && MenosBody.roomFor(bearer, MenosBody.standingBox(bearer, 1.0 + next))) {
                size(bearer, next);
            }
            if (now % 4 == 0L) {
                SpiritSenses.particles(level, AspectEvents.dust(DeathAspect.RAGE, 1.5F), bearer.getX(), bearer.getY(0.6),
                        bearer.getZ(), 5, bearer.getBbWidth() * 0.5, bearer.getBbHeight() * 0.3, bearer.getBbWidth() * 0.5, 0.0);
                SpiritSenses.particles(level, ParticleTypes.LARGE_SMOKE, bearer.getX(), bearer.getY(0.9), bearer.getZ(), 1,
                        bearer.getBbWidth() * 0.4, 0.2, bearer.getBbWidth() * 0.4, 0.01);
            }
            return true;
        }

        @Override
        public boolean needsArms() {
            return false;
        }

        @Override
        public void ended(Player bearer) {
            size(bearer, 0.0);
        }

        /** So much bigger than a person, with the reach, the step and the footing of it. */
        private void size(Player bearer, double more) {
            boolean shrinks = more < grown;
            grown = more;
            set(bearer, Attributes.SCALE, more);
            set(bearer, Attributes.ENTITY_INTERACTION_RANGE, MenosBody.EYE_PER_SCALE * more);
            set(bearer, Attributes.BLOCK_INTERACTION_RANGE, MenosBody.EYE_PER_SCALE * more);
            set(bearer, Attributes.STEP_HEIGHT, 0.5 * more);
            set(bearer, Attributes.SAFE_FALL_DISTANCE, 3.0 * more);
            set(bearer, Attributes.KNOCKBACK_RESISTANCE, more > 0.0 ? STEADY : 0.0);
            bearer.refreshDimensions();
            if (shrinks) {
                bearer.resetFallDistance();
            }
        }

        private static void set(Player bearer, Holder<Attribute> attribute, double amount) {
            HollowBody.setModifier(bearer, attribute, ID, amount, AttributeModifier.Operation.ADD_VALUE);
        }
    }
}
