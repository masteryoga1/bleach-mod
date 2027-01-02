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
 * What it does is in {@link BowArts}. A soul that never made one draws the bows it always did.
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
        long now = soul.level().getGameTime();
        Craft<BowDesign.Arts> craft = data.quincy().craft();
        BowDesign.Arts arts = design.map(BowDesign::arts).orElse(null);
        boolean other = arts != null && craft.differs(arts, data.quincy().bow().map(BowDesign::arts));
        if (no == null && other && rests(data, now) > 0L) {
            return "rests";
        }
        if (no == null && !design.equals(data.quincy().bow())) {
            data.setQuincy(data.quincy().withBow(design).withCraft(other ? craft.made(arts, now) : craft));
            OwnMove.end(soul, data);
            if (other) {
                BowArts.tellMade(soul, design.get());
            }
            if (soul instanceof ServerPlayer player) {
                BleachNetwork.syncSoul(player, data);
            }
        }
        return no;
    }

    /** Ticks until its own bow may be made to do something else: 0 when it may. */
    public static long rests(SoulData data, long now) {
        return data.quincy().craft().rests(now, BleachConfig.get(BleachConfig.OWN_BOW_WAIT_MINUTES));
    }

    /** Nothing of it waits any more. For the command. */
    public static void rested(SoulData data) {
        data.setQuincy(data.quincy().withCraft(data.quincy().craft().rested()));
    }

    /** Why not, in words, for the soul itself. */
    public static Component told(String no, SoulData data, long now) {
        return Component.translatable("message.bleach.own_bow." + no, (rests(data, now) + 1199L) / 1200L);
    }
}
