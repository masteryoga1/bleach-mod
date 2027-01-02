package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Spiritual sensing: any soul that sees spirits presses the Sense key and feels those about it at once, moving or still,
 * outlined for it alone through walls for a few seconds, each in its kind's colour ({@link SoulKind}), and is told what they
 * are and where the strongest is. It reaches further with Reiatsu Control, which it trains when it finds someone.
 *
 * <p>Who can be felt at all is {@link Pesquisa}'s rule, whoever asks: never one in a gigai, nor past Sekkiseki. But this is
 * the untrained sense, so how far off a soul is felt is partly its own doing ({@link #reach}): one that lets its reiatsu
 * loose, or is far stronger than the one that feels for it, is felt from further, as by Pesquisa, and one that sneaks holds
 * its reiatsu in and must be near. An Arrancar's Sense key is its Pesquisa's, which nobody hides from so.
 *
 * <p>Nothing is saved; the wait is a transient in the soul. Everything but the key takes a {@link Player}, so game tests
 * can use mock players.
 */
public final class Sensing {
    private static final String MESSAGE = "message.bleach.sensing.";
    /** The least reiryoku it may leave, as for Pesquisa. */
    private static final float MIN_LEFT = 0.5F;
    private static final float VOLUME = 0.5F;

    /** Why a press felt for nobody. Each is told on the action bar, a gigai's by {@link SoulForm}. */
    public enum Refusal {
        UNAWARE, GIGAI, COOLDOWN, TOO_WEAK
    }

    private Sensing() {
    }

    /** The Sense key went down or came up. Coming up means something to an Arrancar only, whose Pesquisa it lets go. */
    public static void onKey(Player player, boolean down) {
        // In hide-and-seek it feels for those who play, as far as each of them is loud.
        if (!SoulLogic.hasSoul(player) || HideGame.sense(player, down)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        long now = player.level().getGameTime();
        if (!down) {
            Pesquisa.release(data);
        } else if (ArrancarLogic.isArrancar(data)) {
            Pesquisa.press(player, data, now);
        } else {
            press(player, data, now);
        }
    }

    /** How far this soul feels one that neither shouts nor hides, in blocks. */
    public static double range(SoulData data) {
        return Math.min(BleachConfig.get(BleachConfig.SENSING_MAX_RANGE), BleachConfig.get(BleachConfig.SENSING_RANGE)
                + BleachConfig.get(BleachConfig.SENSING_RANGE_PER_LEVEL) * data.level(Stat.REIATSU_CONTROL));
    }

    /** What it costs: a share of maximum reiryoku, but never less than the least. */
    public static float cost(SoulData data) {
        return (float) Math.max(BleachConfig.get(BleachConfig.SENSING_MIN_COST),
                BleachConfig.get(BleachConfig.SENSING_COST_FRACTION) * data.maxReiryoku());
    }

    /**
     * Feels for the souls about this one, if it can: pays, starts the wait, and tells and outlines what it found. Nothing
     * happens for the dead or a spectator.
     *
     * @return why not, or null when it did (or nothing was asked)
     */
    @Nullable
    public static Refusal press(Player player, SoulData data, long now) {
        if (!player.isAlive() || player.isSpectator()) {
            return null;
        }
        if (SoulForm.gigaiShuts(player)) {
            return Refusal.GIGAI;
        }
        long left = BleachConfig.get(BleachConfig.SENSING_COOLDOWN_SECONDS) * 20L - (now - data.lastSensedAt);
        if (!SoulLogic.seesSpirits(player)) {
            return refuse(player, Refusal.UNAWARE);
        } else if (left > 0) {
            return refuse(player, Refusal.COOLDOWN, (left + 19L) / 20L);
        } else if (data.reiryoku() - cost(data) < MIN_LEFT || !SoulLogic.trySpend(player, data, cost(data))) {
            return refuse(player, Refusal.TOO_WEAK);
        }
        data.lastSensedAt = now;
        player.playNotifySound(ModSounds.SENSE.get(), SoundSource.PLAYERS, VOLUME, 1.0F);
        Pesquisa.Reading reading = sense(player, now);
        Pesquisa.show(player, data, reading, describe(player, reading),
                reading.sensed().isEmpty() ? 0 : BleachConfig.get(BleachConfig.SENSING_TRAINING_XP),
                BleachConfig.get(BleachConfig.SENSING_MARK_SECONDS));
        return null;
    }

    private static Refusal refuse(Player player, Refusal refusal, Object... arguments) {
        player.displayClientMessage(Component.translatable(MESSAGE + refusal.name().toLowerCase(Locale.ROOT), arguments)
                .withStyle(ChatFormatting.GRAY), true);
        return refusal;
    }

    // ---- Who is felt ----

    /** What this soul feels now, nearest first, and the strongest of them. */
    public static Pesquisa.Reading sense(Player player, long now) {
        double range = range(SoulLogic.get(player));
        return Pesquisa.sense(player, range, range * BleachConfig.get(BleachConfig.SENSING_LOUD_MULTIPLIER),
                target -> senses(player, target, now));
    }

    /** Whether this soul would feel that one now. */
    public static boolean senses(Player player, LivingEntity target, long now) {
        return Pesquisa.senses(player, target, now, reach(player, target),
                BleachConfig.get(BleachConfig.SENSING_MIN_REIATSU));
    }

    /**
     * From how far this soul would feel that one, in blocks: further if its reiatsu is let loose, else less far if it sneaks,
     * else further if it is far stronger, as a captain or a Menos is to most.
     */
    private static double reach(Player player, LivingEntity target) {
        double range = range(SoulLogic.get(player));
        return target instanceof Player && target.isShiftKeyDown() && !Pesquisa.letLoose(target)
                ? range * BleachConfig.get(BleachConfig.SENSING_HELD_IN_MULTIPLIER) : Pesquisa.reach(player, target, range);
    }

    /**
     * The line it is told: how many of each kind, in its colour, then how far off, which way and how strong the strongest is,
     * that word in the colour of its kind. Kept short, as the action bar does not wrap.
     */
    public static Component describe(Player player, Pesquisa.Reading reading) {
        LivingEntity strongest = reading.strongest();
        if (strongest == null) {
            return Component.translatable(MESSAGE + "none", Math.round(reading.range()));
        }
        Map<SoulKind, Integer> counts = new EnumMap<>(SoulKind.class);
        reading.sensed().forEach(felt -> counts.merge(SoulKind.of(felt), 1, Integer::sum));
        MutableComponent kinds = Component.empty();
        counts.forEach((kind, count) -> {
            kinds.append(kinds.getSiblings().isEmpty() ? "" : ", ").append(kind.displayName());
            if (count > 1) {
                kinds.append(Component.translatable(MESSAGE + "times", count).withColor(kind.colour()));
            }
        });
        Object[] where = Pesquisa.where(player, strongest);
        Component strength = Component.translatable(MESSAGE + "strength."
                + Pesquisa.strength(player, reading.strongestReiatsu()).name().toLowerCase(Locale.ROOT));
        if (reading.sensed().size() == 1) {
            return Component.translatable(MESSAGE + "found_one", kinds, where[0], where[1], strength);
        }
        Component word = Component.translatable(MESSAGE + "strongest").withColor(SoulKind.of(strongest).colour());
        return Component.translatable(MESSAGE + "found", kinds, word, where[0], where[1], strength);
    }
}
