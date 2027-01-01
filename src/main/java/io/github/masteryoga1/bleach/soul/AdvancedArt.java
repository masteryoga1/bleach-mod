package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The advanced arts of Hohō and Hakuda. Nobody teaches one: a soul trained in the Shinigami arts comes to it by itself, as
 * its stats reach what the art asks, and is told so then.
 */
public enum AdvancedArt {
    /** The flash step that leaves an image behind (see {@link Utsusemi}). */
    UTSUSEMI("key.bleach.flash_step", Map.of(Stat.HOHO, BleachConfig.UTSUSEMI_MIN_HOHO_LEVEL)),
    /** The flash step behind a foe with two thrusts at its end (see {@link Senka}). */
    SENKA("key.bleach.advanced_art", Map.of(Stat.HOHO, BleachConfig.SENKA_MIN_HOHO_LEVEL,
            Stat.ZANJUTSU, BleachConfig.SENKA_MIN_ZANJUTSU_LEVEL)),
    /** Kidō driven into the limbs, for bare hands (see {@link Shunko}). */
    SHUNKO("key.bleach.advanced_art", Map.of(Stat.HAKUDA, BleachConfig.SHUNKO_MIN_HAKUDA_LEVEL,
            Stat.KIDO, BleachConfig.SHUNKO_MIN_KIDO_LEVEL));

    private final String key;
    private final Map<Stat, ModConfigSpec.IntValue> asks;

    AdvancedArt(String key, Map<Stat, ModConfigSpec.IntValue> asks) {
        this.key = key;
        this.asks = asks;
    }

    /** The advanced art key: the move of a Hollow one made up itself, the power of an Arrancar's seat, one a Hollow has eaten, a share of another's Fullbring, a Quincy's letter, or else what the hand holds says which art it asks for. */
    public static void onKey(ServerPlayer player) {
        if (!SoulLogic.hasSoul(player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        if (OwnGift.onKey(player, data)) {
            return;
        }
        if (AspectEvents.claimsKey(player, data)) {
            AspectEvents.onKey(player, data);
        } else if (HollowGifts.claimsKey(data)) {
            HollowGifts.onKey(player, data);
        } else if (ShareEvents.claimsKey(player, data)) {
            ShareEvents.onKey(player, data);
        } else if (SchriftEvents.claimsKey(player, data)) {
            SchriftEvents.onKey(player, data);
        } else if (Senka.armed(player)) {
            Senka.perform(player, data);
        } else if (player.getMainHandItem().isEmpty()) {
            Shunko.toggle(player, data);
        } else if (ShareEvents.sleeps(player, data)) {
            ShareEvents.onKey(player, data);
        } else {
            FlashStep.refuse(player, "message.bleach.advanced_art.hands");
        }
    }

    /** Whether this soul knows it: trained in the Shinigami arts, with every level it asks. */
    public boolean knownTo(SoulData data) {
        return ShinigamiLogic.spirituallyTrained(data)
                && asks.entrySet().stream().allMatch(ask -> data.level(ask.getKey()) >= BleachConfig.get(ask.getValue()));
    }

    /** Tells a soul that asked for it what it asks. */
    void tellUnlearned(ServerPlayer player) {
        MutableComponent levels = Component.empty();
        for (Stat stat : Stat.values()) {
            if (asks.containsKey(stat)) {
                levels.append(levels.getSiblings().isEmpty() ? "" : ", ").append(stat.displayName())
                        .append(" " + BleachConfig.get(asks.get(stat)));
            }
        }
        FlashStep.refuse(player, "message.bleach.advanced_art.unlearned",
                Component.translatable("art.bleach." + name().toLowerCase(Locale.ROOT)), levels);
    }

    /** Tells this soul of each art that this stat's rise, by so many levels, has just brought it. */
    static void tellLearned(Player player, SoulData data, Stat risen, int by) {
        for (AdvancedArt art : values()) {
            ModConfigSpec.IntValue asked = art.asks.get(risen);
            if (asked != null && data.level(risen) - by < BleachConfig.get(asked) && art.knownTo(data)) {
                player.sendSystemMessage(Component.translatable("message.bleach.advanced_art."
                        + art.name().toLowerCase(Locale.ROOT), Component.keybind(art.key)).withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
