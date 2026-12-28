package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The advanced arts of Hohō and Hakuda. Nobody teaches one: a soul trained in the Shinigami arts comes to it by itself, as
 * its stats reach what the art asks, and is told so then.
 */
public enum AdvancedArt {
    /** The flash step that leaves an image behind (see {@link Utsusemi}). */
    UTSUSEMI("key.bleach.flash_step", Map.of(Stat.HOHO, BleachConfig.UTSUSEMI_MIN_HOHO_LEVEL));

    private final String key;
    private final Map<Stat, ModConfigSpec.IntValue> asks;

    AdvancedArt(String key, Map<Stat, ModConfigSpec.IntValue> asks) {
        this.key = key;
        this.asks = asks;
    }

    /** Whether this soul knows it: trained in the Shinigami arts, with every level it asks. */
    public boolean knownTo(SoulData data) {
        return ShinigamiLogic.spirituallyTrained(data)
                && asks.entrySet().stream().allMatch(ask -> data.level(ask.getKey()) >= BleachConfig.get(ask.getValue()));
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
