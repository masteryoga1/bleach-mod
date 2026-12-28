package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * A body turned to liquid, as Mayuri's was once he had run Ashisogi Jizō into himself: he could not be attacked, nor attack.
 * It is a puddle, quick, and small enough for any gap; nothing harms it or takes hold of it, and what hunted it loses it. Its
 * arms do no more than bound ones do ({@link BakudoEffect#bound}). A few seconds of it, for his three days, is ours.
 */
public final class LiquidEffect extends MobEffect {
    /** What is left of its size. */
    private static final double LEFT = 0.15;
    /** How far off those are that lose sight of it, in blocks. */
    private static final double LOST_BY = 48.0;
    private static final DustParticleOptions DROPS = new DustParticleOptions(Vec3.fromRGB24(0x8E4BB0).toVector3f(), 0.7F);

    public LiquidEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8E4BB0);
        AttributeModifier.Operation share = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        addAttributeModifier(Attributes.SCALE, BleachMod.id("liquid_size"), LEFT - 1.0, share);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("liquid_speed"), 0.3, share);
        addAttributeModifier(Attributes.JUMP_STRENGTH, BleachMod.id("liquid_jump"), -0.3, share);
    }

    public static void register(IEventBus bus) {
        bus.addListener(EntityInvulnerabilityCheckEvent.class, event -> {
            if (event.getEntity() instanceof Player player && player.hasEffect(ModEffects.LIQUID)
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setInvulnerable(true);
            }
        });
        bus.addListener(MobEffectEvent.Applicable.class, event -> {
            if (event.getEffectInstance() != null && event.getEntity().hasEffect(ModEffects.LIQUID)
                    && event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        });
        bus.addListener(MobEffectEvent.Expired.class, event -> solid(event.getEntity(), event.getEffectInstance()));
        bus.addListener(MobEffectEvent.Remove.class, event -> solid(event.getEntity(), event.getEffectInstance()));
        // Nobody leaves the world a puddle, in a gap that he would not fit when he is back.
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> event.getEntity().removeEffect(ModEffects.LIQUID));
    }

    /** He turns to liquid for so many ticks: out of the saddle and any hold, his fire out, and gone from every hunter's sight. */
    static void melt(Player player, int ticks) {
        if (!Negacion.held(player)) {
            player.stopRiding();
        }
        player.stopUsingItem();
        player.clearFire();
        player.removeEffect(ModEffects.BAKUDO_HELD);
        player.removeEffect(ModEffects.GRITZ);
        player.addEffect(new MobEffectInstance(ModEffects.LIQUID, ticks, 0, false, false, true));
        long until = player.level().getGameTime() + ticks;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LOST_BY))) {
            KidoSmoke.loseSight(mob, player, until);
        }
        splash(player);
    }

    /** He is himself again, back where he last had the room for it if he has none here. */
    private static void solid(LivingEntity body, @Nullable MobEffectInstance over) {
        if (over == null || !over.is(ModEffects.LIQUID) || !(body instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        Vec3 last = data.solidAt;
        data.solidAt = null;
        if (last != null && player.isAlive() && !fits(player)) {
            player.teleportTo(last.x, last.y, last.z);
        }
        splash(player);
    }

    /** Whether his own body would fit where the puddle is, be it lying down. */
    private static boolean fits(Player player) {
        return player.level().noCollision(player, player.getDefaultDimensions(Pose.SWIMMING)
                .scale((float) (player.getScale() / LEFT)).makeBoundingBox(player.position()).deflate(1.0E-7));
    }

    private static void splash(Player player) {
        SpiritSenses.play(player, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 0.7F, false);
        if (player.level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, DROPS, player.getX(), player.getY() + 0.5, player.getZ(), 30, 0.25, 0.4, 0.25, 0.0);
        }
    }

    /** No sickness: neither milk nor a totem ends it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity body, int amplifier) {
        if (body instanceof Player player && player.level() instanceof ServerLevel level) {
            if (fits(player)) {
                SoulLogic.get(player).solidAt = player.position();
            }
            if (level.getGameTime() % 4L == 0L) {
                SpiritSenses.particles(level, DROPS, player.getX(), player.getY() + 0.05, player.getZ(), 1, 0.3, 0.0, 0.3, 0.0);
            }
        }
        return true;
    }
}
