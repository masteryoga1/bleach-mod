package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The spirit bows that Quincy make up themselves ({@link BowDesign}), one a soul, kept with what it is as a Quincy
 * ({@link QuincyProgress#bow}). It is drawn in place of the Heilig Bogen and of its greater forms, and all its arrows are its own.
 * A soul that never made one draws the bows it always did.
 */
public final class OwnBows {
    private OwnBows() {
    }

    /** Whether this soul draws a bow that it may make its own. */
    public static boolean has(SoulData data) {
        return QuincyLogic.isAwakened(data);
    }

    /** What others see of its own bow, if it made one and can draw it. */
    public static Optional<BowDesign.Look> look(SoulData data) {
        return data.quincy().bow().filter(design -> has(data)).map(BowDesign::look);
    }

    /** Why this soul may not make or change its own bow now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(Player soul, SoulData data) {
        if (!BleachConfig.get(BleachConfig.OWN_BOWS)) {
            return "off";
        }
        if (!has(data)) {
            return "no_bow";
        }
        // A duel gives back the record it began with, and one whose Hollow holds the body has no say in this.
        return Duel.isGuest(soul) || VisoredLogic.takenOver(data) ? "not_here" : null;
    }

    /**
     * Makes this the soul's own bow, in place of the one it made before; or, with none, gives it back the bow it had at first.
     *
     * @return why it did not, as the end of the words' key, or null when it did
     */
    @Nullable
    public static String make(Player soul, SoulData data, Optional<BowDesign> design) {
        String no = refusal(soul, data);
        if (no == null && !design.equals(data.quincy().bow())) {
            data.setQuincy(data.quincy().withBow(design));
            if (soul instanceof ServerPlayer player) {
                BleachNetwork.syncSoul(player, data);
            }
        }
        return no;
    }

    /** Why not, in words, for the soul itself. */
    public static Component told(String no) {
        return Component.translatable("message.bleach.own_bow." + no);
    }
}
