package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Chōsoku Saisei, the regeneration at high speed that all Arrancar but Ulquiorra gave up for strength, and that a Menos which
 * keeps its mask keeps: on the Seal key an Adjuchas or a Vasto Lorde grows back a great share of its health in
 * two seconds, for soul hunger and reiryoku. A Vasto Lorde whose regrowth is ready lives through a blow that would kill it,
 * and then rests far longer. A blow that cracks its mask stops what is growing.
 */
public final class Regrowth {
    /** What came of a try. Every one but {@link #GROWING} is told in grey. */
    public enum Result {
        GROWING, TOO_LOW, ALREADY, WHOLE, WOVEN, RESTING, HUNGRY, TOO_WEAK;

        /** {@code message.bleach.regrowth.<name>}. */
        public String messageKey() {
            return MESSAGE + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String MESSAGE = "message.bleach.regrowth.";
    /** How long the flesh takes to grow, and the share of it that is there at once. */
    public static final int GROW_TICKS = 40;
    private static final float AT_ONCE = 0.25F;
    /** What a deadly blow leaves of it. */
    private static final float LEFT = 1.0F;
    private static final PowerTint TINT = PowerTint.black(0xE4DCC4);

    private Regrowth() {
    }

    public static void register(IEventBus bus) {
        // Last, so it sees the blow as it will land, after a cast-off tail has halved it.
        bus.addListener(EventPriority.LOWEST, Regrowth::onDamage);
    }

    // ---- Numbers ----

    /** The share of its health that grows back. */
    public static double share(SoulData data) {
        return BleachConfig.get(HollowCrown.wears(data) ? BleachConfig.CROWN_REGROWTH_SHARE
                : HollowTier.of(data) == HollowTier.VASTO_LORDE ? BleachConfig.REGROWTH_VASTO_SHARE : BleachConfig.REGROWTH_SHARE);
    }

    public static float cost(SoulData data) {
        return (float) (BleachConfig.get(BleachConfig.REGROWTH_COST) * data.maxReiryoku());
    }

    /** How long it rests after one, in ticks: longer if it lived through a deadly blow by it. */
    public static int restTicks(SoulData data, boolean deadly) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round(BleachConfig.get(BleachConfig.REGROWTH_REST_SECONDS) * 20.0 * HollowCrown.rest(data)
                * (deadly ? BleachConfig.get(BleachConfig.REGROWTH_DEADLY_REST) : 1.0)));
    }

    /** Whether flesh is growing back on this soul now. */
    public static boolean growing(SoulData data) {
        return data.regrowLeft > 0;
    }

    /** What keeps it from growing its flesh back now, or {@link Result#GROWING} for nothing. Whether it is hurt is asked by {@link #press}. */
    public static Result refusal(Player player, SoulData data, long now) {
        if (!Pounce.knows(data)) {
            return Result.TOO_LOW;
        }
        if (growing(data)) {
            return Result.ALREADY;
        }
        if (QuincyRansotengai.woven(player)) {
            return Result.WOVEN;
        }
        if (now < data.hollow().powers().regrowReadyAt()) {
            return Result.RESTING;
        }
        if (HollowBody.satiety(data) <= BleachConfig.get(BleachConfig.REGROWTH_SATIETY)) {
            return Result.HUNGRY;
        }
        return data.reiryoku() - cost(data) < 0.5F ? Result.TOO_WEAK : Result.GROWING;
    }

    // ---- Growing ----

    /** The Seal key, with no mask being torn: the flesh grows back, or the player is told why not. */
    public static Result press(Player player, SoulData data, long now) {
        Result result = refusal(player, data, now);
        if (result == Result.GROWING && !player.isHurt()) {
            result = Result.WHOLE;
        }
        if (result != Result.GROWING) {
            MutableComponent line = switch (result) {
                case RESTING -> Component.translatable(result.messageKey(), secondsLeft(data, now));
                case HUNGRY -> Component.translatable(result.messageKey(), Math.round(BleachConfig.get(BleachConfig.REGROWTH_SATIETY)));
                default -> Component.translatable(result.messageKey());
            };
            player.displayClientMessage(line.withStyle(ChatFormatting.GRAY), true);
            return result;
        }
        begin(player, data, now, false);
        return result;
    }

    /** Seconds until it may grow back again, or 0. */
    public static long secondsLeft(SoulData data, long now) {
        return Math.max(0L, (data.hollow().powers().regrowReadyAt() - now + 19L) / 20L);
    }

    private static void begin(Player player, SoulData data, long now, boolean deadly) {
        data.setReiryoku(data.reiryoku() - cost(data));
        HollowBody.addDebt(data, (float) BleachConfig.get(BleachConfig.REGROWTH_SATIETY));
        HollowBody.flushDebt(data);
        data.setHollow(data.hollow().withPowers(data.hollow().powers().regrown(now, restTicks(data, deadly))));
        float whole = (float) (player.getMaxHealth() * share(data));
        // The deadly blow has still to land, so then all of it grows after.
        float atOnce = deadly ? 0.0F : whole * AT_ONCE;
        data.regrowLeft = GROW_TICKS;
        data.regrowPerTick = (whole - atOnce) / GROW_TICKS;
        data.regrowStartedAt = now;
        player.heal(atOnce);
        PowerLooks.release(player, TINT, deadly ? PowerLooks.SHIKAI : PowerLooks.ART);
        PowerLooks.aura(player, TINT, 0.8F, GROW_TICKS);
        SpiritSenses.play(player, ModSounds.HOLLOW_REGROW.get(), SoundSource.PLAYERS, 1.0F, deadly ? 0.8F : 1.0F, false);
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.REGROWTH);
        }
    }

    /** A living Hollow's tick: what is growing grows on, unless a blow has cracked its mask since. */
    static void tick(Player player, SoulData data) {
        if (!growing(data)) {
            return;
        }
        if (data.hollowFreshCrackAt > data.regrowStartedAt || QuincyRansotengai.woven(player)) {
            stop(data);
            player.displayClientMessage(Component.translatable(MESSAGE + "stopped").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        data.regrowLeft--;
        player.heal(data.regrowPerTick);
    }

    /** What was growing on it grows no more. */
    static void stop(SoulData data) {
        data.regrowLeft = 0;
        data.regrowPerTick = 0.0F;
    }

    /** A Vasto Lorde whose regrowth is ready lives through a blow that would kill it, but not through starving or what nothing survives. */
    private static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !SoulLogic.hasSoul(player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getSource().is(HollowBody.SOUL_HUNGER)) {
            return;
        }
        float whole = player.getHealth() + player.getAbsorptionAmount();
        // No blow of a bout or a duel kills: it is lost instead, and nothing need be spent.
        if (event.getNewDamage() < whole || !player.isAlive() || Bout.of(player) != null || Duel.isGuest(player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        long now = player.level().getGameTime();
        if (HollowTier.of(data) != HollowTier.VASTO_LORDE || refusal(player, data, now) != Result.GROWING) {
            return;
        }
        event.setNewDamage(Math.max(0.0F, whole - LEFT));
        begin(player, data, now, true);
        player.sendSystemMessage(Component.translatable(MESSAGE + "deadly", restTicks(data, true) / 20).withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** The soul screen's words for how its regrowth stands. */
    public static Component screenLine(SoulData data, long now, Component pounce, Component regrow) {
        long left = secondsLeft(data, now);
        return left > 0L ? Component.translatable("screen.bleach.soul.hollow_powers.resting", pounce, regrow, left)
                : Component.translatable("screen.bleach.soul.hollow_powers", pounce, regrow);
    }
}
