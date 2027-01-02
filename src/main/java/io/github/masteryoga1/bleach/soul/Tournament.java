package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.command.TournamentCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.festival.Fireworks;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A tournament on one of the round stages of Yukio's world ({@link GameStage#CUPS}): eight are drawn into a {@link Bracket} and fight
 * one on one, a match after the other, until one of them is the champion. One may play alone or with friends, and {@link Contender}s
 * take the places that are left. Who waits or is out looks on from the stands, and so may who came too late.
 *
 * <p>Each match is a {@link Duel}, which nobody is hurt or loses anything in. All begin every match whole, rested and with the bag
 * they came with. A match of two contenders is not fought but settled at once, so that nobody waits for one.
 *
 * <p>The way home is {@link XcutionGame}'s, as are the rules of the world; what it pays ({@link #pay}) is given there.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Tournament implements Duel.Match {
    private static final String WORDS = "message.bleach.tournament.";
    private static final int SECOND_TICKS = 20;
    /** The wait before the draw, the longer one while others may still come, and how long one that came last has to look about. */
    private static final int COUNT_TICKS = 5 * SECOND_TICKS, CALL_TICKS = 30 * SECOND_TICKS, LATEST_TICKS = 4 * SECOND_TICKS, GO_TICKS = 2 * SECOND_TICKS;
    /** How long all read who meets whom, how long two stand before each other, how long the winner is read, and how long a champion is cheered. */
    private static final int DRAWN_TICKS = 5 * SECOND_TICKS, FACING_TICKS = 2 * SECOND_TICKS, AFTER_TICKS = 3 * SECOND_TICKS, CHEER_TICKS = 9 * SECOND_TICKS;
    /** How often the stage is held anew, well before a hold ends by itself, and how often a rocket goes up over a champion. */
    private static final int HOLD_TICKS = 100, ROCKET_TICKS = 12;
    /** How long one is not rung for again by the same soul. */
    private static final int CALL_AGAIN_TICKS = 15 * SECOND_TICKS;
    /** How much higher than its place the stands are where the greatest body still stands on them. */
    private static final int HIGHEST_ROW = 5;
    /** How high over the floor a rocket bursts at least, how far from the middle, and how big: a champion sees it without looking up. */
    private static final double BURSTS = 7.0, ROCKETS_OUT = 15.0;
    private static final float BURST = 0.5F;
    /** Experience for a match won for the first cup, and the least a champion grows by for it. */
    private static final int WIN_POINTS = 6;
    private static final double GROWTH_LEAST = 4.0;
    /** What is noted down for the way home: the cup, how many matches it won, whether it won all, and whether friends were in it. */
    private static final String CUP = "tournament_cup", WINS = "tournament_wins", CHAMPION = "tournament_champion", TOGETHER = "tournament_together";
    /** Those that go on now. Server thread only. */
    private static final List<Tournament> GAMES = new ArrayList<>();
    /** When somebody was last rung for by somebody, in ticks of the server. */
    private static final Map<Call, Integer> CALLED = new HashMap<>();

    /** Who was called, and by whom. */
    private record Call(UUID by, UUID whom) {
    }

    /** How far it has come. */
    public enum Phase {
        /** Others may still come. */
        CALL,
        /** Something is to be read: who meets whom, or who has won. */
        PAUSE,
        /** The next two stand before each other. */
        FACING, FIGHT,
        /** It has a champion. */
        CHEER
    }

    /** One who is there: its place in the stands, and whether it fights or only looks on. */
    private record Guest(String name, int seat, boolean fights) {
    }

    private final ServerLevel level;
    private final GameStage stage;
    private final Cup cup;
    /** Whether all who are online were called, as whoever has no team calls them. */
    private boolean everybody;
    private final Map<UUID, Guest> guests = new LinkedHashMap<>();
    /** Those who were called and have not come, and those who have come, whether or not they are still there. */
    private final Set<UUID> awaited = new HashSet<>(), came = new HashSet<>();
    /** Those who may be on the floor now: all others are put back in the stands. */
    private final Set<UUID> floor = new HashSet<>();
    private Phase phase = Phase.CALL;
    private long until;
    @Nullable
    private Bracket bracket;
    /** The eight as they are shown, and what each who is there was last told. */
    private List<Bracket.Entry> shown = List.of();
    private final Map<UUID, TournamentView> told = new HashMap<>();
    /** The match that is fought, and the two who fight it, as they stand there; the first is always a player. */
    private int match = -1, onePlace = -1, twoPlace = -1;
    @Nullable
    private UUID one, two;

    private Tournament(ServerLevel level, GameStage stage, Cup cup, boolean called) {
        this.level = level;
        this.stage = stage;
        this.cup = cup;
        until = level.getGameTime() + (called ? CALL_TICKS : COUNT_TICKS);
    }

    // ---- Who is in one ----

    /** The one this player is in, to fight or to look on, or null. Server side. */
    @Nullable
    public static Tournament of(@Nullable Entity soul) {
        return soul instanceof ServerPlayer && !GAMES.isEmpty() ? GAMES.stream().filter(game -> game.guests.containsKey(soul.getUUID())).findFirst().orElse(null) : null;
    }

    /** All that go on now. */
    public static List<Tournament> all() {
        return List.copyOf(GAMES);
    }

    public Cup cup() {
        return cup;
    }

    public Phase phase() {
        return phase;
    }

    /** Who meets whom, or null before the draw. */
    @Nullable
    public Bracket bracket() {
        return bracket;
    }

    /** The number of the match that is fought now, or -1. */
    public int match() {
        return match;
    }

    public GameStage stage() {
        return stage;
    }

    /** Whether who comes now still gets to fight. */
    public boolean hasPlace() {
        return phase == Phase.CALL && names().size() < Bracket.SIZE;
    }

    /** One of those who are there: the first that this is so of, or the first of all where everybody was called; null if nobody is to come. */
    @Nullable
    ServerPlayer host(Predicate<ServerPlayer> is) {
        List<ServerPlayer> all = guests.keySet().stream().map(this::player).filter(Objects::nonNull).toList();
        return all.stream().filter(is).findFirst().orElse(all.isEmpty() || !everybody ? null : all.getFirst());
    }

    /** The names of those who fight or are to. */
    public List<String> names() {
        return guests.values().stream().filter(Guest::fights).map(Guest::name).toList();
    }

    public static TournamentRecord record(Player soul) {
        return soul.getData(SoulAttachments.TOURNAMENTS);
    }

    // ---- In ----

    /** Why this player may begin or join none now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(ServerPlayer soul) {
        return !BleachConfig.get(BleachConfig.TOURNAMENT) ? "off"
                // Nothing that is no player can harm one there.
                : soul.level().getDifficulty() == Difficulty.PEACEFUL ? "peaceful"
                : !SoulLogic.hasSoul(soul) || !SoulLogic.isAware(SoulLogic.get(soul)) ? "blind" : Duel.hindrance(soul);
    }

    /** The stage the next one is fought on, or null while there is none. */
    @Nullable
    static GameStage free(@Nullable ServerLevel level) {
        return level == null ? null : GameStage.CUPS.stream().filter(each -> !taken(level, each)).findFirst().orElse(null);
    }

    /** Begins one for this cup for this one, whom nothing hinders ({@link #refusal}), and calls its friends to it, or not; false if no stage has room for it, and it is as it was. */
    public static boolean begin(ServerPlayer soul, Cup cup, boolean friends) {
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        GameStage stage = free(level);
        if (stage == null) {
            return false;
        }
        Tournament game = new Tournament(level, stage, cup, friends);
        game.hold();
        stage.load(level);
        if (!game.enter(soul)) {
            return false;
        }
        GAMES.add(game);
        if (friends) {
            game.call(soul);
        }
        return true;
    }

    /** Whether this stage has one on it, or somebody who has yet to be let go. */
    public static boolean taken(ServerLevel level, GameStage stage) {
        return GAMES.stream().anyMatch(game -> game.stage == stage) || Duel.taken(level, stage);
    }

    /** Tells its friends, or everybody where it has none, that there is to be one. */
    private void call(ServerPlayer soul) {
        List<ServerPlayer> friends = Friends.mates(soul);
        everybody = friends.isEmpty();
        List<ServerPlayer> all = (friends.isEmpty() ? level.getServer().getPlayerList().getPlayers() : friends).stream().filter(each -> each != soul && of(each) != this).toList();
        int ticks = level.getServer().getTickCount();
        for (ServerPlayer each : all) {
            awaited.add(each.getUUID());
            Call call = new Call(soul.getUUID(), each.getUUID());
            Integer before = CALLED.get(call);
            // The word it has from a moment ago brings it to this one as well.
            if (before != null && ticks - before < CALL_AGAIN_TICKS) {
                continue;
            }
            CALLED.put(call, ticks);
            each.sendSystemMessage(words("calls", soul.getDisplayName(), cup.title()).withStyle(ChatFormatting.GOLD).append(" ")
                    .append(click("click.join", "join " + soul.getGameProfile().getName())));
            each.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        if (all.isEmpty()) {
            until = Math.min(until, level.getGameTime() + COUNT_TICKS);
            tell(soul, ChatFormatting.GRAY, "nobody");
        } else {
            soul.sendSystemMessage(words("called", CALL_TICKS / SECOND_TICKS).withStyle(ChatFormatting.GRAY).append(" ").append(click("click.go", "go")));
        }
    }

    /** Takes this one, whom nothing hinders, into the one this other is in: to fight if that has not begun and has a place left, and else to look on; whether it came. Friends may fight together for a cup that only one of them may begin. */
    public static boolean join(ServerPlayer soul, ServerPlayer friend) {
        Tournament game = of(friend);
        if (game == null || game.phase == Phase.CHEER || of(soul) != null || !game.enter(soul)) {
            return false;
        }
        boolean fights = game.guests.get(soul.getUUID()).fights();
        if (game.phase == Phase.CALL) {
            long now = game.level.getGameTime();
            game.awaited.remove(soul.getUUID());
            if (game.awaited.isEmpty() || game.names().size() >= Bracket.SIZE) {
                game.until = Math.min(game.until, now + COUNT_TICKS);
            }
            // But once for each: nobody keeps the others waiting by going and coming again.
            if (game.came.add(soul.getUUID())) {
                game.until = Math.max(game.until, now + LATEST_TICKS);
            }
        }
        game.all(each -> {
            if (each != soul) {
                tell(each, ChatFormatting.AQUA, fights ? "joined" : "watches", soul.getDisplayName());
            }
        });
        return true;
    }

    /** Begins the one this player waits in without those who have not come; whether it was in one that waits. */
    public static boolean go(ServerPlayer soul) {
        Tournament game = of(soul);
        if (game == null || game.phase != Phase.CALL) {
            return false;
        }
        game.awaited.clear();
        game.until = Math.min(game.until, game.level.getGameTime() + GO_TICKS);
        return true;
    }

    /** As a portal does, for a while. */
    private void hold() {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(stage.middle()), 4, stage.middle());
    }

    /** Notes this one down and sits it in the stands; whether there was room and it came. */
    private boolean enter(ServerPlayer soul) {
        int seat = IntStream.range(0, GameStage.STANDS).filter(each -> guests.values().stream().noneMatch(guest -> guest.seat == each)).findFirst().orElse(-1);
        if (seat < 0 || !Duel.takeIn(level, soul, place(soul, seat), facing(seat))) {
            return false;
        }
        Guest guest = new Guest(soul.getGameProfile().getName(), seat, hasPlace());
        guests.put(soul.getUUID(), guest);
        tell(soul, ChatFormatting.GRAY, guest.fights ? "begun" : "looks_on", cup.title());
        return true;
    }

    /** Where this one is at its place in the stands: a great body stands on the rows behind it. */
    private Vec3 place(ServerPlayer soul, int seat) {
        return IntStream.rangeClosed(0, HIGHEST_ROW).mapToObj(up -> SafeLanding.landingSpot(soul, level, stage.stand(seat).add(0.0, up, 0.0))).filter(Objects::nonNull).findFirst().orElse(stage.stand(seat));
    }

    /** Which way one looks from there to see the middle. */
    private float facing(int seat) {
        Vec3 to = Vec3.atBottomCenterOf(stage.middle()).subtract(stage.stand(seat));
        return (float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90.0F;
    }

    /** Sets it down there, at rest. */
    private void set(ServerPlayer soul, Vec3 spot, float yaw, float pitch) {
        soul.stopRiding();
        soul.teleportTo(level, spot.x, spot.y, spot.z, yaw, pitch);
        soul.resetFallDistance();
        soul.connection.send(new ClientboundSetEntityMotionPacket(soul.getId(), Vec3.ZERO));
    }

    // ---- Its ticks ----

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        for (Tournament game : List.copyOf(GAMES)) {
            game.tick();
        }
    }

    private void tick() {
        for (UUID each : List.copyOf(guests.keySet())) {
            ServerPlayer soul = player(each);
            if (soul == null || !isHere(soul)) {
                gone(each);
            }
        }
        if (guests.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        if (now % HOLD_TICKS == 0) {
            hold();
        }
        guests.forEach((id, guest) -> {
            ServerPlayer soul = player(id);
            if (!floor.contains(id) && stage.inRing(soul.position())) {
                // Who is out sits there whole again.
                Duel.anew(soul);
                set(soul, place(soul, guest.seat), facing(guest.seat), 20.0F);
            }
        });
        if (phase == Phase.CALL && until > now && (until - now) % SECOND_TICKS == 0) {
            long seconds = (until - now) / SECOND_TICKS;
            all(soul -> soul.displayClientMessage((names().size() > 1 ? words("starts", seconds, names().size()) : words("starts.alone", seconds)).withStyle(ChatFormatting.YELLOW), true));
        } else if (phase == Phase.CHEER && now % ROCKET_TICKS == 0) {
            rocket();
        }
        // A match ends by itself, and says so.
        if (now >= until && phase != Phase.FIGHT) {
            switch (phase) {
                case CALL -> draw(now);
                case PAUSE -> next(now);
                case FACING -> fight(now);
                default -> end();
            }
        }
        if (bracket != null) {
            show();
        }
    }

    /** Tells each who is there how it stands, as that changes. */
    private void show() {
        List<Integer> winners = bracket.winners();
        all(soul -> {
            UUID id = soul.getUUID();
            TournamentView view = new TournamentView(cup, shown, winners, match, guests.get(id).fights ? bracket.place(id) : -1, phase == Phase.FIGHT && (id.equals(one) || id.equals(two)));
            if (!view.equals(told.put(id, view))) {
                BleachNetwork.sendTournament(soul, view);
            }
        });
    }

    /** Whether this one is still on the stage, and itself. */
    private boolean isHere(ServerPlayer soul) {
        return XcutionGame.plays(soul) && soul.level() == level && stage.room().inflate(1.0).contains(soul.position()) && !VisoredLogic.takenOver(SoulLogic.get(soul));
    }

    private void pause(long now, int ticks) {
        phase = Phase.PAUSE;
        until = now + ticks;
    }

    /** All who are there to fight have a place, and contenders the rest. */
    private void draw(long now) {
        List<Bracket.Entry> souls = new ArrayList<>();
        guests.forEach((id, guest) -> {
            if (guest.fights) {
                souls.add(new Bracket.Entry(id, null, guest.name));
            }
        });
        bracket = Bracket.draw(souls, cup.contenders(), level.getRandom());
        shown = bracket.entries().stream().map(each -> new Bracket.Entry(null, each.contender(), each.name())).toList();
        for (Bracket.Entry each : souls) {
            ServerPlayer soul = player(each.soul());
            soul.setData(SoulAttachments.TOURNAMENTS, record(soul).withEntered());
            CompoundTag prize = Duel.prize(soul);
            prize.putInt(CUP, cup.ordinal());
            prize.putBoolean(TOGETHER, souls.size() > 1);
        }
        show(words("drawn.title").withStyle(ChatFormatting.GOLD), words("drawn.under"), DRAWN_TICKS - SECOND_TICKS, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F);
        pause(now, DRAWN_TICKS);
    }

    /** The next match that a player is in begins. All before it that nobody can see fought are settled, and if none is left there is a champion. */
    private void next(long now) {
        for (int at = bracket.next(); at >= 0; at = bracket.next()) {
            int first = bracket.side(at, true), second = bracket.side(at, false);
            ServerPlayer his = here(first), hers = here(second);
            if (his == null && hers == null) {
                settle(at, first, second);
            } else if (his != null && hers != null || bracket.entry(his == null ? first : second).contender() != null) {
                // The one that stands against a contender is the first of the two.
                face(now, at, his == null ? second : first, his == null ? first : second);
                return;
            } else {
                // Whom it was to meet has left.
                bracket.won(at, his == null ? second : first);
                wins(his == null ? hers : his, at);
                told(at, "walks");
            }
        }
        cheer(now);
    }

    /** The player of this place, if it is still there: one that left and came again looks on. */
    @Nullable
    private ServerPlayer here(int place) {
        UUID soul = bracket.entry(place).soul();
        return soul != null && guests.containsKey(soul) && guests.get(soul).fights ? player(soul) : null;
    }

    private void settle(int at, int first, int second) {
        boolean his = bracket.entry(first).contender() != null, hers = bracket.entry(second).contender() != null;
        if (his == hers) {
            bracket.settle(at, level.getRandom());
        } else {
            bracket.won(at, his ? first : second);
        }
        told(at, "beat");
    }

    /** Says who has won this match, and against whom. */
    private void told(int at, String how) {
        int won = bracket.winner(at), lost = bracket.side(at, bracket.side(at, true) != won);
        all(soul -> tell(soul, ChatFormatting.GRAY, how, bracket.entry(won).called(), bracket.entry(lost).called()));
    }

    /** These two stand before each other, whole and rested, and all others sit. */
    private void face(long now, int at, int first, int second) {
        match = at;
        onePlace = first;
        twoPlace = second;
        ServerPlayer soul = here(first), other = here(second);
        LivingEntity against = other != null ? other : fighter(bracket.entry(second).contender(), stage.mark(false));
        one = soul.getUUID();
        two = against.getUUID();
        floor.clear();
        floor.add(one);
        floor.add(two);
        Duel.anew(soul);
        set(soul, stage.mark(true), 180.0F, 0.0F);
        if (other != null) {
            Duel.anew(other);
            set(other, stage.mark(false), 0.0F, 0.0F);
        } else {
            ((CupFighter) against).enters(stage, cup.strength(bracket.entry(second).contender(), Bracket.round(at)), cup.toughness(bracket.entry(second).contender(), Bracket.round(at)), cup.arts());
        }
        show(words("round." + Bracket.round(at)).withStyle(ChatFormatting.GOLD), words("meet", bracket.entry(first).title(), bracket.entry(second).title()), FACING_TICKS, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F);
        phase = Phase.FACING;
        until = now + FACING_TICKS;
    }

    /** One of those who fill the places, there on the stage. */
    private CupFighter fighter(Contender who, Vec3 at) {
        CupFighter fighter = Objects.requireNonNull(ModEntities.CUP_FIGHTER.get().create(level));
        fighter.setContender(who);
        fighter.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(fighter);
        return fighter;
    }

    private void fight(long now) {
        ServerPlayer first = here(onePlace), other = here(twoPlace);
        LivingEntity second = other != null ? other : level.getEntity(two) instanceof CupFighter fighter ? fighter : null;
        if (first == null || second == null) {
            sweep();
            // One of them has left, or what stood for one is no longer there: it is looked at anew.
            match = -1;
            next(now);
            return;
        }
        phase = Phase.FIGHT;
        Duel.match(level, stage, first, second, BleachConfig.get(BleachConfig.TOURNAMENT_SECONDS), this);
    }

    @Override
    public List<ServerPlayer> watchers() {
        return guests.keySet().stream().filter(each -> !each.equals(one) && !each.equals(two)).map(this::player).filter(Objects::nonNull).toList();
    }

    @Override
    public void over(UUID beaten, boolean gone) {
        boolean first = beaten.equals(two);
        bracket.won(match, first ? onePlace : twoPlace);
        ServerPlayer winner = here(first ? onePlace : twoPlace), loser = here(first ? twoPlace : onePlace);
        Component name = bracket.entry(bracket.winner(match)).called();
        boolean last = match == Bracket.MATCHES - 1;
        all(soul -> {
            if (!last && soul != winner && soul != loser) {
                XcutionGame.title(soul, words("wins", name).withStyle(ChatFormatting.GOLD), Component.empty(), AFTER_TICKS - SECOND_TICKS);
            }
        });
        if (winner != null) {
            wins(winner, match);
        }
        // One that is gone reads nothing more of it.
        if (loser != null && !gone) {
            if (!last) {
                XcutionGame.title(loser, words("out").withStyle(ChatFormatting.GOLD), words("out.under", name), AFTER_TICKS - SECOND_TICKS);
            }
            loser.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            loser.sendSystemMessage(words("out.chat").withStyle(ChatFormatting.GRAY).append(" ").append(click("click.home", "stop")));
        }
        told(match, gone ? "walks" : "beat");
        match = -1;
        // The last is cheered at once.
        pause(level.getGameTime(), last ? SECOND_TICKS / 2 : AFTER_TICKS);
    }

    /** This player has won this match. */
    private void wins(ServerPlayer winner, int at) {
        winner.setData(SoulAttachments.TOURNAMENTS, record(winner).withWin());
        CompoundTag prize = Duel.prize(winner);
        prize.putInt(WINS, prize.getInt(WINS) + 1);
        if (at < Bracket.MATCHES - 1) {
            XcutionGame.title(winner, words("won").withStyle(ChatFormatting.GREEN), words("won.under." + Bracket.round(at)), AFTER_TICKS - SECOND_TICKS);
        }
        winner.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // ---- Its end ----

    /** Nobody is left to fight: the champion stands in the middle, and all cheer. */
    private void cheer(long now) {
        Bracket.Entry champion = bracket.champion();
        int place = bracket.winner(Bracket.MATCHES - 1);
        ServerPlayer soul = here(place);
        floor.clear();
        Vec3 middle = Vec3.atBottomCenterOf(stage.middle().above());
        if (soul != null) {
            floor.add(soul.getUUID());
            soul.setHealth(soul.getMaxHealth());
            set(soul, middle, 180.0F, 0.0F);
            soul.setData(SoulAttachments.TOURNAMENTS, record(soul).withCup(cup));
            TournamentChampions.get(level.getServer()).won(cup, soul.getUUID(), soul.getGameProfile().getName(), record(soul).won(cup));
            Duel.prize(soul).putBoolean(CHAMPION, true);
        } else if (champion.contender() != null) {
            fighter(champion.contender(), middle);
        }
        show(words("champion").withStyle(ChatFormatting.GOLD), words("champion.under", champion.called(), cup.title()), CHEER_TICKS - 2 * SECOND_TICKS, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
        all(each -> tell(each, ChatFormatting.GOLD, "champion.chat", champion.title(), cup.title()));
        phase = Phase.CHEER;
        until = now + CHEER_TICKS;
    }

    private void rocket() {
        RandomSource random = level.getRandom();
        double turn = random.nextDouble() * Mth.TWO_PI;
        Vec3 from = Vec3.atBottomCenterOf(stage.middle().above()).add(Math.cos(turn) * ROCKETS_OUT, 0.0, Math.sin(turn) * ROCKETS_OUT);
        Firework[] kinds = Firework.values();
        Fireworks.launch(level, from, from.add(0.0, BURSTS + random.nextDouble() * 3.0, 0.0), kinds[random.nextInt(kinds.length)], 16, BURST);
    }

    /** All go home. */
    private void end() {
        GAMES.remove(this);
        sweep();
        List<ServerPlayer> all = guests.keySet().stream().map(this::player).filter(Objects::nonNull).toList();
        guests.clear();
        all.forEach(soul -> {
            BleachNetwork.sendTournament(soul, null);
            XcutionGame.leave(soul);
        });
    }

    /** Clears away all on the stage that is no player. */
    private void sweep() {
        level.getEntities((Entity) null, stage.room(), entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }

    /** This one leaves the one it is in, if it is in one. */
    static void leaves(ServerPlayer soul) {
        Tournament game = of(soul);
        if (game != null) {
            game.gone(soul.getUUID());
        }
    }

    private void gone(UUID each) {
        Guest guest = guests.remove(each);
        awaited.remove(each);
        floor.remove(each);
        told.remove(each);
        ServerPlayer leaver = player(each);
        if (leaver != null) {
            BleachNetwork.sendTournament(leaver, null);
            // Big words of the next match do not go home with it.
            leaver.connection.send(new ClientboundClearTitlesPacket(true));
        }
        if (guest != null && guest.fights && phase != Phase.CHEER) {
            all(soul -> tell(soul, ChatFormatting.GRAY, "left", guest.name));
        }
        if (guests.isEmpty()) {
            GAMES.remove(this);
            sweep();
        } else if (phase == Phase.CALL && names().isEmpty()) {
            // Who came last to look on is not kept waiting for nobody.
            end();
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        GAMES.clear();
        CALLED.clear();
    }

    // ---- What it gives ----

    /** Gives a player who is home again what it has won, and tells it all of that: a little for each match, and a champion's prize once a day or for a cup it had not won before. */
    static void pay(ServerPlayer soul, SoulData data, CompoundTag prize) {
        if (!prize.contains(CUP)) {
            return;
        }
        Cup cup = Cup.of(prize.getInt(CUP));
        int wins = prize.getInt(WINS);
        boolean champion = prize.getBoolean(CHAMPION), first = champion && record(soul).won(cup) == 1;
        soul.giveExperiencePoints(wins * WIN_POINTS * cup.worth());
        if (champion) {
            long today = KidoLogic.lessonDay(soul.level().getGameTime(), soul.server.overworld().getDayTime());
            if (first || record(soul).day() != today) {
                soul.setData(SoulAttachments.TOURNAMENTS, record(soul).prized(today));
                crown(soul, data, cup);
            } else {
                tell(soul, ChatFormatting.GRAY, "tomorrow");
            }
            if (first) {
                treasure(soul, cup);
            }
            Milestones.grant(soul, Milestones.TOURNAMENT_CUPS.get(cup.ordinal()));
        }
        if (wins > 0) {
            Milestones.grant(soul, Milestones.TOURNAMENT);
            SquadStars.earn(soul, champion ? SquadStars.CHAMPION : 1);
        }
        if (prize.getBoolean(TOGETHER)) {
            Milestones.grant(soul, Milestones.TOURNAMENT_FRIENDS);
        }
        Cup next = first && cup.ordinal() + 1 < Cup.values().length ? Cup.of(cup.ordinal() + 1) : null;
        soul.sendSystemMessage((next == null ? words(champion ? "again.won" : "again", wins) : words("opens", next.title())).withStyle(ChatFormatting.YELLOW).append(" ")
                .append(click(next == null ? "click.again" : "click.next", "start " + (next == null ? cup : next).key())));
        SoulEvents.refresh(soul);
    }

    private static void crown(ServerPlayer soul, SoulData data, Cup cup) {
        List<Component> gifts = new ArrayList<>();
        float before = data.maxReiryoku();
        SoulLogic.grow(data, cup.worth() * Math.max(GROWTH_LEAST, before * BleachConfig.get(BleachConfig.TOURNAMENT_GROWTH)));
        int grown = Math.round(data.maxReiryoku() - before), emeralds = data.state() == SoulState.HOLLOW ? 0 : cup.worth() * BleachConfig.get(BleachConfig.TOURNAMENT_PAY);
        if (grown > 0) {
            gifts.add(Missions.reward("growth", grown));
        }
        if (emeralds > 0) {
            gifts.add(Missions.reward("pay", emeralds));
            TownFavours.pay(soul, emeralds);
        }
        List<Mission.Side> sides = Mission.Side.of(data);
        if (!sides.isEmpty()) {
            gifts.addAll(Missions.gifts(data, sides.getFirst(), cup.worth()));
            Missions.gift(soul, data, sides.getFirst(), cup.worth());
        }
        if (!gifts.isEmpty()) {
            tell(soul, ChatFormatting.AQUA, "prize", ComponentUtils.formatList(gifts, Component.literal(", ")));
        }
        ShareEvents.heed(soul, data);
        Milestones.check(soul, data);
    }

    private static void treasure(ServerPlayer soul, Cup cup) {
        List<ItemStack> found = cup.treasure();
        tell(soul, ChatFormatting.LIGHT_PURPLE, "treasure", cup.title(), ComponentUtils.formatList(found, stack -> Component.literal(stack.getCount() + " ").append(stack.getHoverName())));
        found.forEach(stack -> ItemHandlerHelper.giveItemToPlayer(soul, stack));
        soul.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    // ---- Words ----

    @Nullable
    private ServerPlayer player(UUID soul) {
        return level.getServer().getPlayerList().getPlayer(soul);
    }

    private void all(Consumer<ServerPlayer> what) {
        for (UUID each : List.copyOf(guests.keySet())) {
            ServerPlayer soul = player(each);
            if (soul != null) {
                what.accept(soul);
            }
        }
    }

    private void show(Component title, Component under, int ticks, SoundEvent sound, float pitch) {
        all(soul -> {
            XcutionGame.title(soul, title, under, ticks);
            soul.playNotifySound(sound, SoundSource.PLAYERS, 1.0F, pitch);
        });
    }

    /** Words to click, which do as if this were typed after the tournament's command. */
    private static MutableComponent click(String words, String typed) {
        String command = "/" + TournamentCommand.NAME + " " + typed;
        return ComponentUtils.wrapInSquareBrackets(words(words)).withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", command))));
    }

    static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    private static void tell(ServerPlayer soul, ChatFormatting colour, String last, Object... about) {
        soul.sendSystemMessage(words(last, about).withStyle(colour));
    }
}
