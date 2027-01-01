package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The Hollows that players make up themselves ({@link HollowDesign}), one a soul, kept with what it is as a Hollow
 * ({@link HollowProgress#design}): so a soul that is purified, tears its mask off or beats the Hollow inside it has it still, and
 * shows it again as soon as it has a Hollow to show. A soul that never made one looks as its id says, as ever.
 */
public final class OwnHollows {
    private OwnHollows() {
    }

    /** Whether there is a Hollow in this soul to make its own: it is one, tore its mask off, or has beaten the one inside it. */
    public static boolean has(SoulData data) {
        return data.state() == SoulState.HOLLOW || data.state() == SoulState.ARRANCAR || VisoredLogic.isVisored(data);
    }

    /** What others see of its own Hollow, if it made one and has it now. */
    public static Optional<HollowDesign.Look> look(SoulData data) {
        return data.hollow().design().filter(design -> has(data)).map(HollowDesign::look);
    }

    /** What an Arrancar's released Hollow is named, the word it is called with, and the colour of its power. */
    public record Called(Component name, Component call, int colour) {
    }

    /** What this Arrancar calls its Hollow: as it made it up itself, or as its id has it. */
    public static Called called(Player soul) {
        return soul.getData(SoulAttachments.SOUL).hollow().design().map(own -> new Called(
                Component.literal(own.name()).withColor(own.look().power()), Component.literal(own.call()), own.look().power())).orElseGet(() -> {
                    ArrancarLogic.Blade blade = ArrancarLogic.blade(soul.getUUID());
                    return new Called(blade.displayName(), blade.command(), blade.colour());
                });
    }

    /** Why this soul may not make or change its own Hollow now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(Player soul, SoulData data) {
        if (!BleachConfig.get(BleachConfig.OWN_HOLLOWS)) {
            return "off";
        }
        if (!has(data)) {
            return "no_hollow";
        }
        // A duel gives back the record it began with, and one whose Hollow holds the body has no say in this.
        return Duel.isGuest(soul) || VisoredLogic.takenOver(data) ? "not_here" : null;
    }

    /**
     * Makes this the soul's own Hollow, in place of the one it made before; or, with none, lets it look as it did at first.
     *
     * @return why it did not, as the end of the words' key, or null when it did
     */
    @Nullable
    public static String make(Player soul, SoulData data, Optional<HollowDesign> design) {
        String no = refusal(soul, data);
        long now = soul.level().getGameTime();
        HollowPowers powers = data.hollow().powers();
        HollowDesign.Arts arts = design.map(HollowDesign::arts).orElse(null);
        boolean other = arts != null && !powers.own().arts().equals(Optional.of(arts));
        if (no == null && other && rests(data, now) > 0L) {
            return "rests";
        }
        if (no == null && !design.equals(data.hollow().design())) {
            HollowProgress next = data.hollow().withDesign(design);
            data.setHollow(other ? next.withPowers(powers.withOwn(powers.own().made(arts, now))) : next);
            if (other && data.going instanceof OwnGift.Mine) {
                AspectEvents.stop(soul, data);
            }
            if (other) {
                OwnGift.tellMade(soul, data, design.get());
            }
            if (soul instanceof ServerPlayer player) {
                BleachNetwork.syncSoul(player, data);
            }
        }
        return no;
    }

    /** Ticks until its own Hollow may be made to do something else: 0 when it may. */
    public static long rests(SoulData data, long now) {
        long since = data.hollow().powers().own().changedAt();
        return now < since ? 0L : Math.max(0L, since + 1200L * BleachConfig.get(BleachConfig.OWN_HOLLOW_WAIT_MINUTES) - now);
    }

    /** Nothing of it waits any more, nor of what waits with it. For the command. */
    public static void rested(SoulData data) {
        HollowPowers powers = data.hollow().powers().called(0L, 0);
        data.setHollow(data.hollow().withPowers(powers.withOwn(powers.own().rested())));
        if (ArrancarLogic.isArrancar(data)) {
            AspectLogic.set(data, AspectLogic.record(data).rested());
        }
    }

    /** Why not, in words, for the soul itself. */
    public static Component told(String no, SoulData data, long now) {
        return Component.translatable("message.bleach.own_hollow." + no, (rests(data, now) + 1199L) / 1200L);
    }
}
