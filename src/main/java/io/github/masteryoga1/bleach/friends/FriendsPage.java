package io.github.masteryoga1.bleach.friends;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/**
 * What a player is shown of its friends: the page on the soul screen, with everybody in the game and what may be asked of each,
 * and how its friends are, in the corner of the screen, wherever they are. The server works both out; the screen draws them.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class FriendsPage {
    /** How often a player hears how its friends are, in ticks. */
    private static final int TELL_TICKS = 10;
    /** The most rows the page carries, and the longest name. */
    public static final int MAX_ROWS = 128, MAX_NAME = 32;

    /** Who hears of its friends now, so that one whose last friend goes is told of none, once. */
    private static final Set<UUID> TOLD = new HashSet<>();

    /** What one on the page is to the player who looks at it, in the order they stand there. */
    public enum Bond {
        /** Waits for this player's answer. */
        ASKS,
        /** On its team, in the game or away. */
        MATE, AWAY,
        /** On no team: free to be asked, or asked and still thinking. */
        FREE, ASKED,
        /** On another team. */
        TAKEN;

        static final StreamCodec<ByteBuf, Bond> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Bond::ordinal);
    }

    /** Whether one on the page and the player who looks at it have asked each other for a duel ({@link DuelCommand}). */
    public enum Dare {
        NONE, ASKS, ASKED;

        static final StreamCodec<ByteBuf, Dare> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Dare::ordinal);
    }

    /** What a press on the page asks for. Sent by ordinal, so new ones go last. */
    public enum Act {
        LOOK, INVITE, YES, NO, REMOVE, LEAVE, DUEL, DUEL_YES, DUEL_NO;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One on the page; {@code leads} is whether it leads the team it is on. */
    public record Row(UUID soul, String name, Bond bond, boolean leads, Dare dare) {
        public static final StreamCodec<ByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Row::soul, ByteBufCodecs.stringUtf8(MAX_NAME), Row::name, Bond.STREAM_CODEC, Row::bond,
                ByteBufCodecs.BOOL, Row::leads, Dare.STREAM_CODEC, Row::dare, Row::new);

        /** Whether it waits for an answer, of either kind. */
        public boolean asks() {
            return bond == Bond.ASKS || dare == Dare.ASKS;
        }
    }

    /** How a friend is now: its health and its reiryoku, each of its whole, and where it is. */
    public record Mate(UUID soul, String name, float health, float reiryoku, ResourceLocation world, Vector3f at) {
        public static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Mate::soul, ByteBufCodecs.stringUtf8(MAX_NAME), Mate::name, ByteBufCodecs.FLOAT, Mate::health,
                ByteBufCodecs.FLOAT, Mate::reiryoku, ResourceLocation.STREAM_CODEC, Mate::world, ByteBufCodecs.VECTOR3F, Mate::at, Mate::new);
    }

    private FriendsPage() {
    }

    // ---- The page ----

    /** The page as this player sees it: who asks it first, then its team, then everybody else in the game. */
    public static List<Row> rows(ServerPlayer viewer) {
        Friends friends = Friends.get(viewer.server);
        List<Row> rows = new ArrayList<>();
        Map<UUID, String> team = friends.team(viewer.getUUID());
        team.forEach((soul, name) -> {
            if (!soul.equals(viewer.getUUID())) {
                ServerPlayer mate = viewer.server.getPlayerList().getPlayer(soul);
                rows.add(row(friends, soul, name, mate != null ? Bond.MATE : Bond.AWAY, dare(viewer, mate)));
            }
        });
        for (ServerPlayer each : viewer.server.getPlayerList().getPlayers()) {
            if (each != viewer && !team.containsKey(each.getUUID())) {
                rows.add(row(friends, each.getUUID(), each.getGameProfile().getName(), FriendsEvents.asks(each, viewer) ? Bond.ASKS
                        : !friends.team(each.getUUID()).isEmpty() ? Bond.TAKEN : FriendsEvents.asks(viewer, each) ? Bond.ASKED : Bond.FREE, dare(viewer, each)));
            }
        }
        rows.sort(Comparator.comparing((Row row) -> !row.asks()).thenComparing(Row::bond));
        return rows;
    }

    private static Row row(Friends friends, UUID soul, String name, Bond bond, Dare dare) {
        return new Row(soul, shown(name), bond, friends.leads(soul), dare);
    }

    private static Dare dare(ServerPlayer viewer, @Nullable ServerPlayer other) {
        return other == null ? Dare.NONE : DuelCommand.asks(other, viewer) ? Dare.ASKS : DuelCommand.asks(viewer, other) ? Dare.ASKED : Dare.NONE;
    }

    private static String shown(String name) {
        return name.length() <= MAX_NAME ? name : name.substring(0, MAX_NAME);
    }

    /** What this player pressed on the page, about this one; the page comes back as it then stands. */
    public static void act(ServerPlayer player, Act act, UUID about) {
        ServerPlayer other = player.server.getPlayerList().getPlayer(about);
        switch (act) {
            case LOOK -> {
            }
            case INVITE -> {
                if (other != null) {
                    FriendsEvents.invite(player, other);
                }
            }
            case YES -> FriendsEvents.answer(player, about, true);
            case NO -> FriendsEvents.answer(player, about, false);
            case REMOVE -> FriendsEvents.sendAway(player, about);
            case LEAVE -> FriendsEvents.leave(player);
            case DUEL -> {
                if (other != null) {
                    DuelCommand.challenge(player, other);
                }
            }
            case DUEL_YES -> DuelCommand.answer(player, about, true);
            case DUEL_NO -> DuelCommand.answer(player, about, false);
        }
        BleachNetwork.sendFriendsPage(player, rows(player), Friends.get(player.server).leads(player.getUUID()));
    }

    // ---- How the friends are ----

    /** How each friend of this player's is that is in the game now. */
    public static List<Mate> mates(ServerPlayer player) {
        return Friends.mates(player).stream().map(mate -> {
            SoulData data = mate.getData(SoulAttachments.SOUL);
            return new Mate(mate.getUUID(), shown(mate.getGameProfile().getName()), share(mate.isAlive() ? mate.getHealth() : 0.0F, mate.getMaxHealth()),
                    share(data.reiryoku(), data.maxReiryoku()), mate.level().dimension().location(), mate.position().toVector3f());
        }).toList();
    }

    private static float share(float has, float whole) {
        return whole <= 0.0F ? 0.0F : Mth.clamp(has / whole, 0.0F, 1.0F);
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % TELL_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            List<Mate> mates = mates(player);
            if (mates.isEmpty() ? TOLD.remove(player.getUUID()) : TOLD.add(player.getUUID()) || true) {
                BleachNetwork.sendMates(player, mates);
            }
        }
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
    }
}
