package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.HideGame;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.WaveArena;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A squad's cheer: a horn, its name for all near to read, and paper bits in its flag's colours over each of its own who is near. It helps in no fight. */
public final class SquadCheer {
    /** How long after one a player may cheer again, in ticks; and how far it is heard and its own take part, in blocks. */
    private static final int REST = 160;
    private static final double HEARD = 40.0, WITH = 24.0;
    /** How many colours the bits have, and how many of each fly over one. */
    private static final int COLOURS = 4, BITS = 9;

    private SquadCheer() {
    }

    /** Cheers, or says why not. */
    @Nullable
    public static Component cheer(ServerPlayer player) {
        Squad squad = Squads.flownBy(player);
        int now = player.server.getTickCount(), rest = player.getData(SoulAttachments.SQUAD_CHEERED) + REST - now;
        // Bits over every friend would show a seeker where each of them hides.
        HideGame hide = HideGame.of(player);
        boolean hides = hide != null && (hide.part() == HideView.Part.HIDE || hide.part() == HideView.Part.SEEK);
        boolean held = !player.isAlive() || player.isSpectator() || hides;
        if (!SquadPage.enabled() || squad == null || held || rest > 0) {
            return !SquadPage.enabled() ? SquadPage.words("off") : squad == null ? SquadPage.words("none") : held ? SquadPage.words("held") : SquadPage.words("rest", Mth.positiveCeilDiv(rest, 20));
        }
        player.setData(SoulAttachments.SQUAD_CHEERED, now);
        if (Emotes.refusal(player) == null) {
            Emotes.start(player, Emote.VICTORY);
        }
        List<ServerPlayer> own = new ArrayList<>(Friends.mates(player));
        own.removeIf(mate -> mate.level() != player.level() || mate.distanceToSqr(player) > WITH * WITH || mate.isSpectator());
        own.add(player);
        Component name = Component.literal(squad.look().name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        int[] colours = squad.look().flag().colours(COLOURS);
        for (ServerPlayer viewer : player.serverLevel().players()) {
            if (viewer.distanceToSqr(player) > HEARD * HEARD || viewer != player && !Emotes.sees(viewer, player)) {
                continue;
            }
            viewer.connection.send(new ClientboundSoundPacket(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(own.size() % 4), SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 2.0F, 1.1F, player.getRandom().nextLong()));
            for (ServerPlayer each : own) {
                if (each == viewer || Emotes.sees(viewer, each)) {
                    bits(viewer, each, colours);
                }
            }
            if (own.contains(viewer) && !busy(viewer)) {
                viewer.connection.send(new ClientboundSetTitlesAnimationPacket(4, 30, 12));
                viewer.connection.send(new ClientboundSetSubtitleTextPacket(own.size() > 1 ? SquadPage.words("together") : Component.empty()));
                viewer.connection.send(new ClientboundSetTitleTextPacket(name));
            } else {
                viewer.displayClientMessage(SquadPage.words("cheers", player.getDisplayName(), name), true);
            }
        }
        return null;
    }

    /** Whether it fights on a stage, races or is about to: nothing may lie over the middle of its screen then. */
    private static boolean busy(ServerPlayer soul) {
        Race race = Race.of(soul);
        WaveArena arena = WaveArena.of(soul);
        return Duel.of(soul) != null || race != null && race.needsEyes(soul) || arena != null && arena.fights() && !arena.isDown(soul);
    }

    private static void bits(ServerPlayer viewer, ServerPlayer over, int[] colours) {
        double up = over.getY() + over.getBbHeight() + 0.5;
        for (int colour : colours) {
            viewer.serverLevel().sendParticles(viewer, new DustParticleOptions(Vec3.fromRGB24(colour).toVector3f(), 1.3F), false, over.getX(), up, over.getZ(), BITS, 0.7, 0.35, 0.7, 0.0);
        }
    }
}
