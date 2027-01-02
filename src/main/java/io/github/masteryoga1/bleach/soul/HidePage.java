package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideRecord;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The page of hide-and-seek, off the page of fun things and with {@code /hide}: each playground with this player's stars, and the ways in. The server's side of it. */
public final class HidePage {
    /** What a player's page asks for: a mere look, a game with those the computer plays, one with its friends, the way into one that waits for it, or home. */
    public enum Act {
        LOOK, ALONE, FRIENDS, JOIN, STOP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** How a playground stands for this player: its stars as one that hides and as one that seeks, and whether others play there now. */
    public record Ground(int hides, int seeks, boolean taken) {
        static final StreamCodec<ByteBuf, Ground> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ground::hides, ByteBufCodecs.VAR_INT, Ground::seeks, ByteBufCodecs.BOOL, Ground::taken, Ground::new);
    }

    /** One who waits for others to play. */
    public record Mate(UUID id, String name, HidePlace place) {
        static final StreamCodec<ByteBuf, Mate> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mate::id, ByteBufCodecs.STRING_UTF8, Mate::name, HidePlace.STREAM_CODEC, Mate::place, Mate::new);
    }

    /**
     * All of it.
     *
     * @param grounds one for each playground, in their order
     * @param playing whether it is in a game now that is not over
     * @param not     why it may not play now, in words, or empty
     */
    public record Board(List<Ground> grounds, List<Mate> mates, boolean playing, Optional<Component> not) {
        /** What a page opened before the server has said anything shows. */
        public static final Board EMPTY = new Board(List.of(), List.of(), false, Optional.of(Component.empty()));
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(Ground.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::grounds,
                Mate.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::mates, ByteBufCodecs.BOOL, Board::playing, ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::not, Board::new);

        public Board {
            grounds = List.copyOf(grounds);
            mates = List.copyOf(mates);
        }

        public Ground ground(HidePlace place) {
            return place.ordinal() < grounds.size() ? grounds.get(place.ordinal()) : new Ground(0, 0, false);
        }
    }

    private HidePage() {
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player) {
        HideRecord record = HideGame.record(player);
        HideGame now = HideGame.of(player);
        // Once it is over one may go on to another from there.
        boolean playing = now != null && now.part() != HideView.Part.OVER;
        List<Mate> mates = new ArrayList<>();
        if (!playing) {
            Friends friends = Friends.get(player.server);
            for (HideGame game : HideGame.open()) {
                // One of its own team, if one is in it, and else whoever called everybody.
                ServerPlayer host = game.host(each -> friends.together(player.getUUID(), each.getUUID()));
                if (host != null) {
                    mates.add(new Mate(host.getUUID(), host.getGameProfile().getName(), game.place()));
                }
            }
            // The page has room for a few: its own team's come first.
            mates.sort(Comparator.comparing(mate -> !friends.together(player.getUUID(), mate.id())));
        }
        String not = playing ? null : HideGame.refusal(player);
        return new Board(Arrays.stream(HidePlace.values()).map(place -> new Ground(record.stars(place, false), record.stars(place, true), HideGame.taken(place))).toList(),
                mates, playing, Optional.ofNullable(not == null ? null : words("not." + not)));
    }

    /** Opens the page for this player. */
    public static void open(ServerPlayer player) {
        makeAhead(player);
        BleachNetwork.sendHidePage(player, of(player), true, null);
    }

    /** Has the land of each place to play in made while this one looks at the page, or all in the world stand still as it begins. */
    private static void makeAhead(ServerPlayer player) {
        ServerLevel games = BleachWorlds.level(player.server, BleachWorlds.DIGITAL_SPACE);
        for (HidePlace place : HidePlace.values()) {
            TravelEvents.makeAhead(games, Vec3.atCenterOf(place.middle()), 1);
        }
    }

    /** Does what a player's page asks for, and sends the page back as it stands then, unless the player is off to a game. */
    public static void act(ServerPlayer player, Act act, HidePlace place, HideWish wish, UUID friend) {
        ServerPlayer mate = act == Act.JOIN ? player.server.getPlayerList().getPlayer(friend) : null;
        Component not = switch (act) {
            case LOOK -> {
                makeAhead(player);
                yield null;
            }
            case ALONE, FRIENDS -> start(player, place, wish, act == Act.FRIENDS);
            case JOIN -> mate == null ? words("gone") : join(player, mate);
            case STOP -> stop(player);
        };
        if (act == Act.LOOK || not != null) {
            BleachNetwork.sendHidePage(player, of(player), false, not);
        }
    }

    /** Begins a game for this one; or why not, in words. */
    @Nullable
    public static Component start(ServerPlayer player, HidePlace place, HideWish wish, boolean friends) {
        String not = HideGame.refusal(player);
        return not != null ? words("not." + not) : HideGame.taken(place) ? words("not.taken", place.title()) : HideGame.begin(player, place, wish, friends) ? null : words("not.full");
    }

    /** Takes this one into the game its friend is in; or why not, in words. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String not = HideGame.refusal(player);
        HideGame game = HideGame.of(friend);
        return not != null ? words("not." + not) : game == null ? words("no_game", friend.getDisplayName()) : game.part() != HideView.Part.WAIT ? words("running", friend.getDisplayName())
                : HideGame.join(player, friend) ? null : words("not.full");
    }

    /** Plays once more; or why not, in words. One who is home already gets the page to choose from. */
    @Nullable
    public static Component again(ServerPlayer player) {
        HideGame game = HideGame.of(player);
        if (game == null) {
            open(player);
            return null;
        }
        return HideGame.again(player) ? null : "off".equals(HideGame.refusal(player)) ? words("not.off") : game.part() != HideView.Part.OVER ? words("not_over") : words("not.taken", game.place().title());
    }

    /** Takes this one home from its game; or why not, in words. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        return HideGame.of(player) != null && XcutionGame.leave(player) ? null : words("none");
    }

    private static Component words(String last, Object... about) {
        return Component.translatable("message.bleach.hide." + last, about);
    }
}
