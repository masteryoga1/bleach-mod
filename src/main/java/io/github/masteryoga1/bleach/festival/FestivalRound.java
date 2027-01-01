package io.github.masteryoga1.bleach.festival;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.festival.FestivalGame.Shot;
import io.github.masteryoga1.bleach.festival.FestivalGame.Target;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * One round of a game at a stall, on the server: who lays a hand on the stall while nobody plays begins it, whoever does so after that
 * plays along, and all hit at the same things, first come, first served. Everybody has points and tries of their own, and gets tickets
 * for them at the end, one more for having played with somebody.
 */
public final class FestivalRound {
    /** The shortest time between two tries of one player, and how much later than it was made a click may come, in ticks. */
    private static final int PAUSE = 4, LATE = 12;
    /** So much of a round must be left, in ticks, for somebody to join in. */
    private static final int JOINS = 100;
    /** Which round each player is in: one at a time. */
    private static final Map<UUID, FestivalRound> PLAYS = new HashMap<>();
    /** When each player last clicked at a stall; one that comes sooner than this after the last is of a button held down, or of somebody still clicking away at the round before. */
    private static final Map<UUID, Long> CLICKS = new HashMap<>();
    private static final int HELD = 10;

    /** What one of those who play has done. */
    private static final class Hand {
        private final Component name;
        /** What it has so far and how long it goes on, over the top of its screen. */
        private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        private int points, tries;
        private long last;
        private boolean clicked, played;

        private Hand(Component name) {
            this.name = name;
        }
    }

    private final FestivalProp stall;
    private final ServerLevel level;
    private final FestivalGame game;
    private final long begins;
    private final List<Target> targets;
    private final Map<UUID, Hand> hands = new LinkedHashMap<>();
    private long gone;
    private boolean over;

    private FestivalRound(FestivalProp stall, FestivalGame game, int seed) {
        this.stall = stall;
        this.level = (ServerLevel) stall.level();
        this.game = game;
        this.begins = level.getGameTime() + FestivalGame.READY;
        this.targets = game.targets(seed);
        stall.show(begins, seed);
    }

    /** One begun by this player at this stall, or null for who plays at another one. */
    @Nullable
    public static FestivalRound begin(ServerPlayer player, FestivalProp stall, FestivalGame game) {
        if (elsewhere(player, null)) {
            return null;
        }
        FestivalRound round = new FestivalRound(stall, game, stall.level().getRandom().nextInt(1 << 20));
        round.join(player);
        return round;
    }

    public boolean over() {
        return over;
    }

    /** What this one has by now, or -1 for who does not play. For tests. */
    public int points(ServerPlayer player) {
        Hand hand = hands.get(player.getUUID());
        return hand == null ? -1 : hand.points;
    }

    /** What is to be hit. For tests. */
    public List<Target> targets() {
        return targets;
    }

    private int time() {
        return (int) (level.getGameTime() - begins);
    }

    /** Notes down a click of this player, and whether it is one of many in a row. */
    public static boolean holds(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = CLICKS.put(player.getUUID(), now);
        return last != null && now >= last && now - last < HELD;
    }

    /** Whether this one is in another round than this, which it is told. */
    private static boolean elsewhere(ServerPlayer player, @Nullable FestivalRound here) {
        FestivalRound other = PLAYS.get(player.getUUID());
        if (other == null || other == here || other.over) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.bleach.festival.game.elsewhere").withStyle(ChatFormatting.RED), true);
        return true;
    }

    /** One look at all who play, by the festival and not by their stalls, whose land may be asleep: who has walked off, or left the world, plays no more. */
    public static void look() {
        Map.copyOf(PLAYS).forEach((id, round) -> {
            if (round.over || !(round.level.getPlayerByUUID(id) instanceof ServerPlayer player) || !FestivalStalls.serves(player, round.stall)) {
                round.leave(id);
            }
        });
    }

    /** As the server stops. */
    static void forgetAll() {
        PLAYS.clear();
        CLICKS.clear();
    }

    private void leave(UUID id) {
        PLAYS.remove(id, this);
        Hand hand = hands.remove(id);
        if (hand == null || over) {
            return;
        }
        hand.bar.removeAllPlayers();
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
        if (player != null) {
            stall.tellPlayed(player, false);
            player.connection.send(new ClientboundClearTitlesPacket(true));
            player.displayClientMessage(Component.translatable("message.bleach.festival.game.left").withStyle(ChatFormatting.YELLOW), true);
        }
        if (hands.isEmpty()) {
            stop();
        }
    }

    /** Ends it, whatever anybody has by then. */
    private void stop() {
        over = true;
        stall.show(0L, stall.seed());
        hands.forEach((id, hand) -> {
            hand.bar.removeAllPlayers();
            PLAYS.remove(id, this);
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) {
                stall.tellPlayed(player, false);
            }
        });
    }

    /** The stall is gone from the world, and nobody gets anything. */
    public void cancel() {
        if (!over) {
            List.copyOf(hands.keySet()).forEach(this::leave);
        }
    }

    private void join(ServerPlayer player) {
        PLAYS.put(player.getUUID(), this);
        Hand hand = new Hand(player.getDisplayName());
        hands.put(player.getUUID(), hand);
        write(hand, time());
        hand.bar.addPlayer(player);
        stall.tellPlayed(player, true);
        if (FestivalStalls.isNew(player, game)) {
            player.sendSystemMessage(Component.translatable("message.bleach.festival.game.how." + game.key()).withStyle(ChatFormatting.YELLOW));
        }
        sound(player.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
    }

    /** A click on the stall: who does not play yet plays from now on, and for everybody else it is a try, judged as the next tick begins, when the server knows where they looked. */
    public void click(ServerPlayer player) {
        Hand hand = hands.get(player.getUUID());
        if (hand == null) {
            if (time() > FestivalGame.LASTS - JOINS) {
                player.displayClientMessage(Component.translatable("message.bleach.festival.game.wait").withStyle(ChatFormatting.YELLOW), true);
            } else if (!elsewhere(player, this)) {
                join(player);
            }
        } else if (time() >= 0 && !out(hand) && level.getGameTime() - hand.last >= PAUSE) {
            hand.clicked = true;
            hand.last = level.getGameTime();
        }
    }

    private boolean out(Hand hand) {
        return game.tries() > 0 && hand.tries >= game.tries();
    }

    public void tick() {
        if (over) {
            return;
        }
        int time = time();
        if (time < 0) {
            if (time >= -60 && time % 20 == 0) {
                title(Component.literal(String.valueOf(-time / 20)).withStyle(ChatFormatting.YELLOW), SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F);
            }
        } else if (time == 0) {
            title(Component.translatable("title.bleach.festival.go").withStyle(ChatFormatting.GREEN), SoundEvents.NOTE_BLOCK_BELL.value(), 1.6F);
        }
        each((player, hand) -> {
            if (hand.clicked) {
                hand.clicked = false;
                attempt(player, hand, time);
            }
        });
        if (time % 4 == 0) {
            each((player, hand) -> {
                write(hand, time);
                // Who died or came back is another to the bar.
                if (!hand.bar.getPlayers().contains(player)) {
                    hand.bar.removeAllPlayers();
                    hand.bar.addPlayer(player);
                }
            });
        }
        if (time >= FestivalGame.LASTS || time > 0 && (hands.values().stream().allMatch(this::out) || left(time) == 0)) {
            finish();
        }
    }

    /** How many are still to be hit from now on. */
    private int left(int time) {
        int left = 0;
        for (int i = 0; i < targets.size(); i++) {
            if ((gone >> i & 1L) == 0 && targets.get(i).until() > time) {
                left++;
            }
        }
        return left;
    }

    private void write(Hand hand, int time) {
        String tries = game.tries() == 0 ? "" : "\u25CF".repeat(game.tries() - hand.tries) + "\u25CB".repeat(hand.tries);
        hand.bar.setName(Component.translatable("message.bleach.festival.game.bar." + game.key(), hand.points, tries));
        hand.bar.setProgress(Mth.clamp(1.0F - time / (float) FestivalGame.LASTS, 0.0F, 1.0F));
    }

    private void attempt(ServerPlayer player, Hand hand, int time) {
        hand.played = true;
        // What they saw as they clicked is as old as the way there and back is long, and no newer: nobody hits what they could not see yet.
        int seen = Math.max(0, time - Mth.clamp(Math.round(player.connection.latency() / 50.0F), 0, LATE));
        Shot shot = game.shoot(targets, gone, stall.inside(player.getEyePosition()), stall.inward(player.getLookAngle()), Math.max(0, seen - 3), Math.min(time, seen + 1));
        if (game == FestivalGame.CORKS) {
            hand.tries++;
            sound(player.position(), SoundEvents.DISPENSER_LAUNCH, 0.7F, 1.7F);
        }
        if (shot == null) {
            if (game == FestivalGame.GOLDFISH) {
                hand.tries++;
                sound(player.position(), out(hand) ? SoundEvents.WOOL_BREAK : SoundEvents.BOOK_PAGE_TURN, 0.9F, 1.3F);
            } else if (game == FestivalGame.BOP) {
                sound(player.position(), SoundEvents.PLAYER_ATTACK_WEAK, 0.6F, 1.2F);
            }
            return;
        }
        Target target = targets.get(shot.target());
        int worth = game.worth(target.kind());
        gone |= 1L << shot.target();
        stall.showGone(gone);
        hand.points = Math.max(0, hand.points + worth);
        Vec3 at = game.place(target, Mth.clamp(time, target.from(), target.until()));
        Vec3 there = stall.outside(at);
        switch (game) {
            case GOLDFISH -> {
                burst(ParticleTypes.SPLASH, there.add(0.0, 0.1, 0.0), 12);
                sound(there, SoundEvents.BUCKET_FILL_FISH, 1.0F, 1.1F);
            }
            case BOP -> {
                burst(worth < 0 ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.CRIT, there.add(0.0, 0.2, 0.0), worth < 0 ? 2 : 10);
                sound(there, worth < 0 ? SoundEvents.CAT_HISS : SoundEvents.SLIME_BLOCK_BREAK, 1.0F, 1.2F);
            }
            case CORKS -> burst(ParticleTypes.CRIT, there, 8);
        }
        if (worth > 0) {
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F + 0.2F * worth);
            if (worth > 2) {
                burst(ParticleTypes.FIREWORK, there, 12);
                sound(there, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 1.5F);
            }
        }
    }

    /** All is over: everybody who is still there gets their tickets. */
    public void finish() {
        if (over) {
            return;
        }
        stop();
        boolean together = hands.values().stream().filter(hand -> hand.played).count() > 1 && hands.values().stream().anyMatch(hand -> hand.points > 0);
        String all = hands.values().stream().filter(hand -> hand.played).map(hand -> hand.name.getString() + " " + hand.points).collect(Collectors.joining(", "));
        List<ServerPlayer> there = new ArrayList<>();
        each((player, hand) -> {
            there.add(player);
            player.connection.send(new ClientboundClearTitlesPacket(true));
            int tickets = game.tickets(hand.points);
            int given = tickets + (together && hand.played ? 1 : 0);
            player.sendSystemMessage(Component.translatable("message.bleach.festival.game." + (given == 0 ? "none" : "done"), Component.translatable("container.bleach.festival." + game.key()), hand.points, given).withStyle(ChatFormatting.GOLD));
            if (given == 0) {
                return;
            }
            if (together) {
                player.sendSystemMessage(Component.translatable("message.bleach.festival.game.together", all).withStyle(ChatFormatting.YELLOW));
            }
            ItemHandlerHelper.giveItemToPlayer(player, ModItems.FESTIVAL_TICKET.toStack(given));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.3F);
            Milestones.grant(player, Milestones.FESTIVAL_GAME);
            if (given >= FestivalGame.MOST_TICKETS) {
                Milestones.grant(player, Milestones.FESTIVAL_BEST + game.key());
            }
        });
        // Of those who played together only the best one may be the night's best, whoever of them is looked at first.
        there.stream().max(Comparator.comparingInt(this::points)).ifPresent(best -> FestivalStalls.best(best, game, points(best), level));
    }

    private void title(Component title, SoundEvent sound, float pitch) {
        each((player, hand) -> {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 14, 5));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        });
        sound(stall.position().add(0.0, 1.5, 0.0), sound, 1.0F, pitch);
    }

    /** Everybody who plays and is still here. */
    private void each(BiConsumer<ServerPlayer, Hand> what) {
        hands.forEach((id, hand) -> {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive()) {
                what.accept(player, hand);
            }
        });
    }

    private void burst(ParticleOptions kind, Vec3 at, int many) {
        level.sendParticles(kind, at.x, at.y, at.z, many, 0.08, 0.05, 0.08, 0.15);
    }

    private void sound(Vec3 at, SoundEvent sound, float loud, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, loud, pitch);
    }
}
