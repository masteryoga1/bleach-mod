package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The Fullbrings that players make up themselves ({@link FullbringDesign}), one a soul, kept with what it is as a Fullbringer
 * ({@link FullbringProgress#design}), and not with the object, so it stays when another is cherished. While the cherished object is
 * drawn out it looks as that says, and a Complete Fullbring's armour is in its colours. The object's own gifts stay as they were; what
 * it does beside them is in {@link FullbringArts}. A soul that never made one draws out what it always did.
 */
public final class OwnFullbrings {
    private OwnFullbrings() {
    }

    /** Whether this soul has a Fullbring that it may make its own. */
    public static boolean has(SoulData data) {
        return FullbringLogic.isAwakened(data);
    }

    /** What others see of it, if it made one and has it now. */
    public static Optional<FullbringDesign.Look> look(SoulData data) {
        return data.fullbring().design().filter(design -> has(data)).map(FullbringDesign::look);
    }

    /** Whether this is the object of this player with its soul drawn out, which then looks as the player made it up. */
    public static boolean isOut(Player player, ItemStack stack) {
        return FullbringLogic.bond(stack).filter(FullbringBond::released).filter(bond -> bond.ownedBy(player.getUUID())).isPresent();
    }

    /** What it is called for its bearer: as it was made up, or as the object is. */
    static Component named(SoulData data, ItemStack object) {
        return data.fullbring().design().<Component>map(own -> Component.literal(own.name()).withColor(own.look().light())).orElseGet(object::getHoverName);
    }

    /** Why this soul may not make or change its own Fullbring now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(Player soul, SoulData data) {
        if (!BleachConfig.get(BleachConfig.OWN_FULLBRINGS)) {
            return "off";
        }
        if (!has(data)) {
            return "no_fullbring";
        }
        // A duel gives back the record it began with, and one whose Hollow holds the body has no say in this.
        return Duel.isGuest(soul) || VisoredLogic.takenOver(data) ? "not_here" : null;
    }

    /**
     * Makes this the soul's own Fullbring, in place of the one it made before; or, with none, gives it back the one it had at first.
     *
     * @return why it did not, as the end of the words' key, or null when it did
     */
    @Nullable
    public static String make(Player soul, SoulData data, Optional<FullbringDesign> design) {
        String no = refusal(soul, data);
        long now = soul.level().getGameTime();
        Craft<FullbringDesign.Arts> craft = data.fullbring().craft();
        FullbringDesign.Arts arts = design.map(FullbringDesign::arts).orElse(null);
        boolean other = arts != null && craft.differs(arts, data.fullbring().design().map(FullbringDesign::arts));
        if (no == null && other && rests(data, now) > 0L) {
            return "rests";
        }
        if (no == null && !design.equals(data.fullbring().design())) {
            data.setFullbring(data.fullbring().withDesign(design).withCraft(other ? craft.made(arts, now) : craft));
            OwnMove.end(soul, data);
            if (other) {
                FullbringArts.tellMade(soul, design.get());
            }
            if (soul instanceof ServerPlayer player) {
                BleachNetwork.syncSoul(player, data);
            }
        }
        return no;
    }

    /** Ticks until its own Fullbring may be made to do something else: 0 when it may. */
    public static long rests(SoulData data, long now) {
        return data.fullbring().craft().rests(now, BleachConfig.get(BleachConfig.OWN_FULLBRING_WAIT_MINUTES));
    }

    /** Nothing of it waits any more, and no share of somebody else's, which has the same rest. For the command. */
    public static void rested(SoulData data) {
        data.setFullbring(data.fullbring().withCraft(data.fullbring().craft().rested()).withShares(data.fullbring().shares().rested()));
    }

    /** Why not, in words, for the soul itself. */
    public static Component told(String no, SoulData data, long now) {
        return Component.translatable("message.bleach.own_fullbring." + no, (rests(data, now) + 1199L) / 1200L);
    }
}
