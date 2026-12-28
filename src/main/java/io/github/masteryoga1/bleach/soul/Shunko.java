package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Shunkō, the flash cry: Kidō held at high pressure round the back and shoulders and driven into the arms and legs, the
 * highest art of Hakuda. As it comes it throws back whoever stands close. While it is held the soul is quicker, its bare
 * blows strike harder and throw further, and each goes on through what it struck into what stands behind. It takes reiryoku
 * for as long as it lasts, and none comes back meanwhile. It is held in {@link SoulData} and saved nowhere, so it ends with
 * the soul's leaving the world.
 */
public final class Shunko {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("shunko"));
    private static final ResourceLocation SPEED_ID = BleachMod.id("shunko_speed"), THROW_ID = BleachMod.id("shunko_throw");
    /** How far a blow goes on behind what it struck, and how far to either side of its way it is felt, in blocks. */
    private static final double SHOCK_REACH = 3.0, SHOCK_WIDTH = 0.6;
    /** The least share of its drain that Hakuda leaves. */
    private static final double LEAST_DRAIN = 0.5;

    /** A blow that landed this tick, which goes on from here, this way, with this harm. */
    record Shock(LivingEntity struck, Vec3 from, Vec3 way, float harm) {
    }

    private Shunko() {
    }

    static void register(IEventBus bus) {
        bus.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player, SoulLogic.get(player));
            }
        });
    }

    // ---- The key ----

    /** The advanced art key with a bare hand: calls it up, or lets it go. The first check that fails is told, unpaid. */
    static void toggle(ServerPlayer player, SoulData data) {
        long now = player.level().getGameTime();
        if (data.shunko) {
            end(player, data, "message.bleach.shunko.ended");
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping() || SoulForm.gigaiShuts(player)
                || !FlashStep.mayUseArts(player, data, now)) {
            return;
        }
        if (!AdvancedArt.SHUNKO.knownTo(data)) {
            AdvancedArt.SHUNKO.tellUnlearned(player);
            return;
        }
        if (player.hasEffect(ModEffects.BAKUDO_BOUND) || player.hasEffect(ModEffects.AMOR_ARM)) {
            FlashStep.refuse(player, ShikaiEvents.Result.BOUND.messageKey());
            return;
        }
        if (now < data.shunkoReadyAt) {
            FlashStep.refuse(player, "message.bleach.shunko.resting", (data.shunkoReadyAt - now + 19L) / 20L);
            return;
        }
        float cost = (float) (BleachConfig.get(BleachConfig.SHUNKO_CALL_FRACTION) * data.maxReiryoku());
        if (data.reiryoku() - cost < ZanpakutoLogic.RESERVE) {
            FlashStep.refuse(player, "message.bleach.shunko.too_weak");
            return;
        }
        data.setReiryoku(data.reiryoku() - cost);
        data.shunko = true;
        strengthen(player);
        ShikaiEvents.speak(player, Component.translatable("speech.bleach.shunko"));
        burst(player.serverLevel(), player);
        Milestones.grant(player, Milestones.SHUNKO);
    }

    /** It ends: what it gave goes, and it rests a while. Told, if there is a line for it. */
    static void end(ServerPlayer player, SoulData data, String line) {
        data.shunko = false;
        data.shock = null;
        data.shunkoReadyAt = player.level().getGameTime() + 20L * BleachConfig.get(BleachConfig.SHUNKO_REST_SECONDS);
        weaken(player);
        if (line != null) {
            player.displayClientMessage(Component.translatable(line).withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ---- While it lasts ----

    /** One tick of it: whether the soul can still hold it, what it takes, the shock of a blow just landed, and its sparks. */
    static void tick(ServerPlayer player, SoulData data) {
        if (!data.shunko) {
            // A soul made anew by a command holds nothing, but its body is the same one.
            weaken(player);
            return;
        }
        long now = player.level().getGameTime();
        if (!player.isAlive() || player.isSpectator() || player.isSleeping() || SoulForm.artsShut(data)
                || ShinigamiLogic.isPowerLent(data, now) || VisoredLogic.takenOver(data) || !AdvancedArt.SHUNKO.knownTo(data)) {
            end(player, data, null);
            return;
        }
        if (!SoulLogic.drain(player, data, drainPerTick(data))) {
            end(player, data, "message.bleach.shunko.spent");
            return;
        }
        strengthen(player);
        ServerLevel level = player.serverLevel();
        Shock shock = data.shock;
        data.shock = null;
        if (shock != null) {
            goOn(level, player, shock);
        }
        if (now % 2L == 0L) {
            Vec3 back = Vec3.directionFromRotation(0.0F, player.yBodyRot + 180.0F);
            Vec3 at = player.position().add(back.scale(0.3)).add(0.0, 0.75 * player.getBbHeight(), 0.0);
            SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.3, 0.12, 0.3, 0.15);
        }
    }

    /** What a tick of it takes: less with Hakuda, down to half. */
    static float drainPerTick(SoulData data) {
        double left = Math.max(LEAST_DRAIN,
                1.0 - data.level(Stat.HAKUDA) * BleachConfig.get(BleachConfig.SHUNKO_HAKUDA_DRAIN_REDUCTION_PER_LEVEL));
        return (float) (data.maxReiryoku() * BleachConfig.get(BleachConfig.SHUNKO_DRAIN_FRACTION_PER_SECOND) * left / 20.0);
    }

    /** How many times as hard this soul's bare blows strike. */
    static float strength(SoulData data) {
        return data.shunko ? (float) (double) BleachConfig.get(BleachConfig.SHUNKO_BLOW_MULTIPLIER) : 1.0F;
    }

    /** Its speed, and the further throw of a bare hand's blow: a blade throws no further for it. */
    private static void strengthen(ServerPlayer player) {
        give(player, Attributes.MOVEMENT_SPEED, SPEED_ID, BleachConfig.get(BleachConfig.SHUNKO_SPEED_BONUS),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        give(player, Attributes.ATTACK_KNOCKBACK, THROW_ID,
                player.getMainHandItem().isEmpty() ? BleachConfig.get(BleachConfig.SHUNKO_THROW_BONUS) : 0.0,
                AttributeModifier.Operation.ADD_VALUE);
    }

    private static void weaken(ServerPlayer player) {
        give(player, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        give(player, Attributes.ATTACK_KNOCKBACK, THROW_ID, 0.0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void give(ServerPlayer player, Holder<Attribute> what,
                             ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance attribute = player.getAttribute(what);
        if (attribute == null) {
            return;
        }
        if (amount == 0.0) {
            attribute.removeModifier(id); // Nothing is sent if there was none.
        } else {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    // ---- What it does to others ----

    /** As it comes, a gust throws back whoever stands close. It harms nobody. */
    private static void burst(ServerLevel level, ServerPlayer player) {
        Vec3 middle = player.getBoundingBox().getCenter();
        for (LivingEntity each : BankaiArts.within(level, player, middle, BleachConfig.get(BleachConfig.SHUNKO_BURST_RADIUS))) {
            if (each != player) {
                each.knockback(1.0, player.getX() - each.getX(), player.getZ() - each.getZ());
                each.hurtMarked = true;
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(),
                SoundSource.PLAYERS, 1.0F, 0.8F);
        SpiritSenses.play(player, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4F, 1.8F, false);
        SpiritSenses.particles(level, ParticleTypes.GUST, middle.x, middle.y, middle.z, 1, 0.0, 0.0, 0.0, 0.0);
        SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, middle.x, middle.y, middle.z, 30, 0.6, 0.6, 0.6, 0.6);
    }

    /**
     * A bare blow of the soul's did this harm. Its shock goes on at the soul's next tick, not here: this is told in the
     * middle of the blow. The first of a tick counts.
     */
    static void landed(ServerPlayer player, SoulData data, LivingEntity on, float harm) {
        if (!data.shunko || data.shock != null) {
            return;
        }
        Vec3 from = on.getBoundingBox().getCenter();
        Vec3 way = from.subtract(player.position()).multiply(1.0, 0.0, 1.0);
        data.shock = new Shock(on, from, way.lengthSqr() < 1.0E-4 ? player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize()
                : way.normalize(), harm);
        SpiritSenses.play(on, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.35F, 1.7F, false);
        SpiritSenses.particles(player.serverLevel(), ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, 12, 0.2, 0.3, 0.2, 0.5);
    }

    /** Whether this way meets the box. One it begins in, as whoever presses close behind the struck stands in, counts. */
    private static boolean onTheWay(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    /** The shock behind what was struck: a share of the blow for each it meets on a straight way, whom neither stone nor a Dankū keeps from it. */
    private static void goOn(ServerLevel level, ServerPlayer player, Shock shock) {
        float harm = (float) (shock.harm() * BleachConfig.get(BleachConfig.SHUNKO_SHOCK_SHARE));
        if (harm <= 0.0F) {
            return;
        }
        DamageSource source = CeroBeam.sourceOf(level, player, null, new CeroBeam.Kind(DAMAGE, true, 1));
        Vec3 end = shock.from().add(shock.way().scale(SHOCK_REACH));
        for (LivingEntity each : SpiritProjectiles.creaturesIn(level, new AABB(shock.from(), end).inflate(SHOCK_WIDTH),
                each -> each != shock.struck() && each != player && CeroBeam.mayStrike(player, each)
                        && each.getBoundingBox().getCenter().subtract(shock.from()).dot(shock.way()) > 0.0
                        && onTheWay(each.getBoundingBox().inflate(SHOCK_WIDTH), shock.from(), end)
                        && CeroBeam.inTheOpen(level, shock.from(), each.getBoundingBox())
                        && !DankuWall.shelters(level, shock.from(), each.getBoundingBox().getCenter(), player,
                                DankuWall.Art.GETSUGA))) {
            each.hurt(source, harm);
        }
        for (double far = 0.75; far <= SHOCK_REACH; far += 0.75) {
            Vec3 at = shock.from().add(shock.way().scale(far));
            SpiritSenses.particles(level, ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 3, 0.15, 0.15, 0.15, 0.2);
        }
    }
}
