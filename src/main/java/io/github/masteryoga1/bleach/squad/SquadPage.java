package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** The page of a player's squad, off the page of fun things, off the Friends page and with {@code /squad}: its name, its flag and who is in it. The server's side of it. */
public final class SquadPage {
    private static final int MAX_MEMBERS = 64, MAX_NAME = 32, TOLD_REST = 200;

    /** What a player's page asks for: a mere look, or a cheer. Sent by ordinal, so new ones go last. */
    public enum Act {
        LOOK, CHEER;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** One in the squad, and whether it is in the game now. */
    public record Member(UUID soul, String name, boolean here) {
        static final StreamCodec<ByteBuf, Member> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Member::soul, ByteBufCodecs.stringUtf8(MAX_NAME), Member::name,
                ByteBufCodecs.BOOL, Member::here, Member::new);
    }

    /**
     * All of it.
     *
     * @param flies   the squad the player goes with now, its own or its team's
     * @param own     what the player made itself, which rests while it goes with another
     * @param members its team, the leader first, or the player alone
     * @param said    what is to be told of what was last asked for
     */
    public record Board(Optional<Squad> flies, Optional<SquadLook> own, List<Member> members, Optional<Component> said) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(Squad.STREAM_CODEC), Board::flies,
                ByteBufCodecs.optional(SquadLook.STREAM_CODEC), Board::own, Member.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_MEMBERS)), Board::members,
                ComponentSerialization.OPTIONAL_STREAM_CODEC, Board::said, Board::new);

        public Board {
            members = List.copyOf(members);
        }
    }

    private SquadPage() {
    }

    static MutableComponent words(String last, Object... about) {
        return Component.translatable("message.bleach.squad." + last, about);
    }

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.SQUADS);
    }

    /** The page as it stands now for this player. */
    public static Board of(ServerPlayer player, @Nullable Component said) {
        List<Member> members = new ArrayList<>();
        Map<UUID, String> team = Friends.get(player.server).team(player.getUUID());
        (team.isEmpty() ? Map.of(player.getUUID(), player.getGameProfile().getName()) : team).forEach((soul, name) -> {
            if (members.size() < MAX_MEMBERS) {
                members.add(new Member(soul, name.substring(0, Math.min(name.length(), MAX_NAME)), player.server.getPlayerList().getPlayer(soul) != null));
            }
        });
        return new Board(Optional.ofNullable(Squads.flownBy(player)), Optional.ofNullable(Squads.get(player.server).of(player.getUUID())).map(Squad::look), members, Optional.ofNullable(said));
    }

    /** Opens the page for this player, or says why not. */
    public static boolean open(ServerPlayer player) {
        if (!enabled()) {
            player.sendSystemMessage(words("off").withStyle(ChatFormatting.RED));
            return false;
        }
        BleachNetwork.sendSquadPage(player, of(player, null), true);
        return true;
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static void act(ServerPlayer player, Act act) {
        if (!enabled()) {
            BleachNetwork.sendSquadPage(player, new Board(Optional.empty(), Optional.empty(), List.of(), Optional.of(words("off"))), false);
            return;
        }
        Component said = act == Act.CHEER ? SquadCheer.cheer(player) : null;
        if (act == Act.CHEER && said == null) {
            // They cheer: no page is to stand before that.
            player.closeContainer();
            return;
        }
        BleachNetwork.sendSquadPage(player, of(player, said), false);
    }

    /** Gives this player's own squad this name and flag, and makes it if it has none; and sends the page back. */
    public static void make(ServerPlayer player, SquadLook look) {
        BleachNetwork.sendSquadPage(player, of(player, enabled() ? put(player, look) : words("off")), false);
    }

    /** Gives the flag of this player's own squad this style, as far as the squad has the stars for it. Every client is told of it as of a new flag. */
    public static void style(ServerPlayer player, FlagStyle style) {
        if (enabled()) {
            Squads.get(player.server).style(player.getUUID(), style);
        }
    }

    /** The same without the page; returns what is to be told of it. */
    public static Component put(ServerPlayer player, SquadLook look) {
        Squads squads = Squads.get(player.server);
        Squad before = squads.of(player.getUUID());
        if (!squads.put(player.getUUID(), player.getGameProfile().getName(), look)) {
            return words("same");
        }
        Milestones.grant(player, Milestones.SQUAD);
        boolean called = before == null || !before.look().name().equals(look.name());
        Squad flies = Squads.flownBy(player);
        int now = player.server.getTickCount();
        // Whoever paints and paints does not fill their chat.
        if (flies != null && flies.owner().equals(player.getUUID()) && now - player.getData(SoulAttachments.SQUAD_TOLD) >= TOLD_REST) {
            player.setData(SoulAttachments.SQUAD_TOLD, now);
            Component name = Component.literal(look.name()).withStyle(ChatFormatting.GOLD);
            for (ServerPlayer mate : Friends.mates(player)) {
                mate.sendSystemMessage(words(called ? "mates.name" : "mates.flag", player.getDisplayName(), name).withStyle(ChatFormatting.AQUA));
            }
        }
        return words(before == null ? "made" : called ? "renamed" : "painted", look.name());
    }
}
