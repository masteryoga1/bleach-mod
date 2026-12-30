package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Invader;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;

/** A Fullbringer calls on the share of another's Fullbring that it has won, or takes up another. Server side. */
public final class ShareEvents {
    private static final String MESSAGE = "message.bleach.share.";
    /** What a call that did something adds to the mastery of the share. */
    private static final int LEARNS = 2;
    private static final int HEEDS = 20;

    private ShareEvents() {
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, ShareArts::onIncomingDamage);
    }

    /**
     * Whether the advanced art key is a share's for this soul: one that has any, in its own body; but one with another art on
     * that key, a Substitute's or a Quincy's, only while its Fullbring is drawn out or as it sneaks. A lit Shunkō is let go first.
     */
    static boolean claimsKey(Player player, SoulData data) {
        return (FullbringLogic.canRelease(data) || data.robbed) && !ShareLogic.won(data).isEmpty() && !(data.shunko && player.getMainHandItem().isEmpty())
                && (FullbringLogic.isDrawnOut(player, data) || AspectEvents.switches(player)
                || !ShinigamiLogic.spirituallyTrained(data) && !SchriftEvents.claimsKey(player, data));
    }

    /** Whether this soul has a borrowed power, and what it loves at hand but not drawn out: the press may tell it so, if nothing else answers. */
    static boolean sleeps(Player player, SoulData data) {
        return FullbringLogic.canRelease(data) && !ShareLogic.won(data).isEmpty() && !FullbringLogic.atHand(player, data).isEmpty();
    }

    /** The key goes down: sneaking, the next share is taken up, else the one borne is called on. */
    static void onKey(ServerPlayer player, SoulData data) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return;
        }
        if (AspectEvents.switches(player)) {
            next(player, data);
        } else {
            press(player, data, player.level().getGameTime());
        }
    }

    /**
     * Calls on the share this Fullbringer bears, if its own Fullbring is drawn out and its reiryoku and the last call allow it.
     * The first check that fails is told, and nothing is paid.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        if (!(player.level() instanceof ServerLevel level) || Negacion.refused(player)) {
            return false;
        }
        FullbringShare share = ShareLogic.borne(data).orElse(null);
        long rests = ShareLogic.record(data).readyAt() - now;
        Component refusal = share == null ? Component.translatable(MESSAGE + "none")
                : data.robbed ? Component.translatable("message.bleach.fullbring.robbed")
                : !FullbringLogic.isDrawnOut(player, data) ? Component.translatable(MESSAGE + "sealed", Component.keybind("key.bleach.zanpakuto_release"))
                : AspectEvents.armsShut(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : data.going != null ? Component.translatable(MESSAGE + "going")
                : rests > 0L ? Component.translatable(MESSAGE + "rests", (rests + 19L) / 20L)
                // Enough is kept back that its Fullbring does not run dry on the next tick.
                : data.reiryoku() - ShareLogic.cost(data, share) < ZanpakutoLogic.RESERVE ? Component.translatable(MESSAGE + "reiryoku")
                : ShareArts.of(share).press(level, player, data, FullbringLogic.isComplete(data), now);
        if (refusal != null) {
            AspectEvents.tell(player, refusal, ChatFormatting.GRAY);
            return false;
        }
        SoulLogic.trySpend(player, data, ShareLogic.cost(data, share));
        ShareLogic.set(data, ShareLogic.record(data).resting(now, ShareLogic.rest(data, share)));
        SpiritSenses.particles(level, AspectEvents.dust(share.colour(), 1.2F), player.getX(), player.getY(0.6), player.getZ(), 24, 0.45, 0.6, 0.45, 0.0);
        if (player instanceof ServerPlayer soul) {
            Milestones.grant(soul, Milestones.SHARE);
        }
        learn(player, data, share, LEARNS);
        AspectEvents.sync(player, data);
        return true;
    }

    /** This share is mastered so much more, up to all there is, which is told once. */
    private static void learn(Player player, SoulData data, FullbringShare share, int points) {
        ShareRecord record = ShareLogic.record(data);
        int before = record.mastered(share);
        if (before >= ShareRecord.FULL) {
            return;
        }
        ShareLogic.set(data, record.withMastered(share, before + points));
        if (before + points >= ShareRecord.FULL) {
            player.sendSystemMessage(Component.translatable(MESSAGE + "mastered", share.displayName()).withStyle(ChatFormatting.GREEN));
            if (player instanceof ServerPlayer soul) {
                Milestones.grant(soul, Milestones.SHARE_MASTERED);
            }
        }
    }

    // ---- Which one ----

    /** The next share it has is taken up, or it is told of the only one. */
    static void next(Player player, SoulData data) {
        List<FullbringShare> won = ShareLogic.won(data);
        if (!won.isEmpty()) {
            take(player, data, won.get((won.indexOf(ShareLogic.borne(data).orElseThrow()) + 1) % won.size()));
            AspectEvents.sync(player, data);
        }
    }

    /** This share is taken up, and its bearer told what it does. */
    public static void take(Player player, SoulData data, FullbringShare share) {
        ShareLogic.set(data, ShareLogic.record(data).withTaken(share));
        player.sendSystemMessage(Component.translatable(MESSAGE + "taken", share.displayName().copy()
                .withStyle(style -> style.withColor(share.colour())), share.does()));
    }

    /** An awakened Fullbringer has a share of each of Xcution it has beaten, however long ago, and is told of a new one. */
    public static void heed(ServerPlayer player, SoulData data) {
        if (!FullbringLogic.isAwakened(data)) {
            return;
        }
        ShareRecord had = ShareLogic.record(data);
        XcutionRecord beaten = player.getData(SoulAttachments.XCUTION);
        ShareRecord now = had.withWon(beaten.beaten());
        if (now.equals(had)) {
            return;
        }
        ShareLogic.set(data, now);
        for (FullbringShare share : FullbringShare.values()) {
            if (now.has(share) && !had.has(share)) {
                ShareLogic.set(data, ShareLogic.record(data).withTaken(share));
                player.sendSystemMessage(Component.translatable(MESSAGE + "won", Component.translatable("entity.bleach.xcution." + share.person().key()),
                        share.displayName(), Component.keybind(AspectEvents.KEY)).withStyle(ChatFormatting.GREEN));
            }
        }
        AspectEvents.sync(player, data);
    }

    // ---- What goes on ----

    /** One tick of a Fullbringer: its shares, and an art of theirs that takes a while, which ends with its Fullbring. */
    static void tick(ServerPlayer player, SoulData data) {
        if (player.tickCount % HEEDS == 0) {
            heed(player, data);
        }
        AspectArt.Going going = data.going;
        if (going != null && going instanceof ShareArts.Shared && (!FullbringEvents.hasRelease(player) || going.needsArms() && AspectEvents.armsShut(player)
                || !going.tick(player.serverLevel(), player, data, player.level().getGameTime()))) {
            AspectEvents.stop(player, data);
        }
    }

    /** Whether this invader goes about this player still. */
    public static boolean guards(Player player, Invader invader) {
        return SoulLogic.hasSoul(player) && SoulLogic.get(player).going instanceof ShareArts.Guard guard && guard.has(invader);
    }
}
