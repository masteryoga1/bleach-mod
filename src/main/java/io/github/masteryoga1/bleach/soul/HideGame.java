package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.command.HideCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.HidePal;
import io.github.masteryoga1.bleach.festival.FestivalMask;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideRecord;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.hide.HideView.Heat;
import io.github.masteryoga1.bleach.hide.HideView.Loud;
import io.github.masteryoga1.bleach.hide.HideView.Part;
import io.github.masteryoga1.bleach.hide.HideView.Role;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.network.SensedPayload;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Hide-and-seek on one of the playgrounds of Yukio's world ({@link HidePlace}). One counts at the den with its eyes shut while the
 * others hide, and then seeks them with its eyes and with the spirit sense: the Sense key feels for all of them at once, and each
 * is felt from as far off as its power is loud. Who runs is felt from all over, who stands still from nearer, and who sneaks holds
 * its power in and is hardly felt at all, for as long as its breath lasts. Whoever is found helps to find the rest.
 *
 * <p>It is the same for every kind of soul: as in a {@link Race}, all play as plain bodies, and what each has and is waits for it.
 * But what is felt of one has the colour of its true kind. The way home and the rules of the world are {@link XcutionGame}'s, and
 * nothing harms anybody in it.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class HideGame {
    private static final String WORDS = "message.bleach.hide.";
    private static final int SECOND_TICKS = 20;
    /** How long it is waited for others, before one alone begins, and for one that came last to look about. */
    private static final int CALL_TICKS = 25 * SECOND_TICKS, ALONE_TICKS = 6 * SECOND_TICKS, LATEST_TICKS = 5 * SECOND_TICKS, LAST_SECONDS = 3;
    /** How long they may hide, while the seeker counts. */
    public static final int HIDE_TICKS = 25 * SECOND_TICKS;
    /** How long all are left there to read how it went. */
    private static final int AFTER_TICKS = 20 * SECOND_TICKS;
    private static final int HOLD_TICKS = 100, LAID_A_TICK = 6, CALL_AGAIN_TICKS = 15 * SECOND_TICKS;
    /** What a seeker's feeling takes before it reaches anybody, which those who hide are warned by; how soon it may again, and one that only helps. */
    public static final int GATHER_TICKS = 26, WAIT_TICKS = 10 * SECOND_TICKS, HELPER_WAIT_TICKS = 14 * SECOND_TICKS;
    /** How long after the count nobody may feel for anybody. */
    public static final int START_TICKS = 3 * SECOND_TICKS;
    /** How long those felt are seen through walls, and how long a seeker is told how near it is. */
    private static final int SHOWN_TICKS = 3 * SECOND_TICKS, HEAT_TICKS = 5 * SECOND_TICKS;
    /** How far off one is felt, in blocks: power held in, and how much further at the end of the game; at rest; as it walks; as it runs. */
    public static final double HELD = 5.0, HELD_LATE = 5.0, STILL = 14.0, WALKS = 22.0, LOUD = 64.0;
    /** How much further one is felt that moves as it holds its power in. */
    private static final double CREEPS = 3.0;
    /** How fast one goes, in blocks a tick, that is not at rest any more, and that runs. */
    private static final double MOVES = 0.03, GOES = 0.1, RUNS = 0.24;
    /** Breath: all there is, what a tick of holding it takes and a tick without gives back, and how long one is out of it. */
    static final int BREATH = 800;
    private static final int HOLDS = 5, BREATHES = 8, PUFF_TICKS = 2 * SECOND_TICKS;
    /** What it takes one that hides to feel for the seekers, for how long it is loud by it, how soon it may again and how long it sees them. */
    private static final int PEEK = 200, PEEK_LOUD = SECOND_TICKS, PEEK_WAIT = 8 * SECOND_TICKS, PEEK_TICKS = 2 * SECOND_TICKS;
    /** How near the nearest is where it is hot, and where it is warm. */
    private static final double HOT = 7.0, WARM = 15.0;
    /** How near a seeker is when one that hides hears its own heart, and how often it beats. */
    static final double HEART = 9.0;
    private static final int BEAT_TICKS = 18;
    /** How near one is that is seen in spite of leaves and grass, squared. */
    private static final double NEAR_SQR = 2.4 * 2.4;
    /** How near two bodies are that touch. */
    private static final double TOUCH = 0.06;
    /** How many hide at the least: where there are not so many, the computer plays the others. */
    public static final int HIDERS = 5;
    /** In what is noted down of a player: how many games it has played to the end, and whether others were with it in one. */
    private static final String DONE = "hides", TOGETHER = "hides_together";
    /** Experience for the first star; the second is worth twice and the third three times as much. */
    private static final int STAR_POINTS = 10;
    /** Who seeks is a little faster than who runs from it. */
    private static final ResourceLocation SWIFT = BleachMod.id("hide_seeker");
    private static final double SWIFTER = 0.12;
    /** Those that go on now. Server thread only. */
    private static final List<HideGame> GAMES = new ArrayList<>();
    /** When somebody was last rung for by somebody, in ticks of the server. */
    private static final Map<Call, Integer> CALLED = new HashMap<>();

    /** Who was called to a game, and by whom. */
    private record Call(UUID by, UUID whom) {
    }

    /** One who plays: a player, or one that the computer plays. */
    static final class Member {
        private final UUID id;
        private final Component name;
        private final SoulKind kind;
        final int start;
        Role role = Role.HIDER;
        /** Where it was last looked at, and how fast it goes. */
        Vec3 at;
        double speed;
        int breath = BREATH;
        /** Until when its power is loud whatever it does, and when it may feel for the others again. */
        long loudUntil, readyAt;
        /** When what it feels for reaches them, or 0. */
        long pulseAt;
        /** What the computer plays it with, or null for a player. */
        @Nullable
        HideWits wits;
        private Heat heat = Heat.NONE;
        private long heatUntil;
        /** When it was found, in ticks since it was sought, or -1, and by whom; and how many it found itself. */
        private int foundAt = -1, found;
        private Component by = Component.empty();
        @Nullable
        private HideView told;

        private Member(UUID id, Component name, SoulKind kind, int start, Vec3 at) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.start = start;
            this.at = at;
        }

        boolean hides() {
            return !role.seeks();
        }

        /** Whether it is out of the game: only players who were found help. */
        boolean rests() {
            return wits != null && role == Role.HELPER;
        }

        boolean seeks() {
            return role.seeks() && !rests();
        }
    }

    private final ServerLevel level;
    private final HidePlace place;
    private final HideWish wish;
    private final boolean called;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    /** Those who were called and have not come, and those who have come, whether or not they are still there. */
    private final Set<UUID> awaited = new HashSet<>(), came = new HashSet<>();
    private final Deque<ChunkPos> unlaid;
    private Part part = Part.WAIT;
    /** When this part of it began, and when it ends. */
    private long since, ends;
    /** How many hid, and whose turn it is to seek in the next game: who was found first. */
    private int hiders;
    @Nullable
    private UUID turn;
    /** The game some of them went on to. */
    @Nullable
    private HideGame next;
    private int starts;
    /** How good those are that the computer plays, from 1 to 3, or 0 to have it follow from the stars of who began the game; and how many hide at the least. */
    private int wits, least = HIDERS;

    private HideGame(ServerLevel level, HidePlace place, HideWish wish, boolean called) {
        this.level = level;
        this.place = place;
        this.wish = wish;
        this.called = called;
        unlaid = new ArrayDeque<>(place.plan().chunks());
        since = level.getGameTime();
        ends = since + (called ? CALL_TICKS : ALONE_TICKS);
    }

    // ---- Who is in one ----

    /** The game this player is in, or null. Server side; a client knows its own by {@link HideView}. */
    @Nullable
    public static HideGame of(@Nullable Entity body) {
        return body == null || GAMES.isEmpty() || body.level().isClientSide ? null : GAMES.stream().filter(game -> game.members.containsKey(body.getUUID())).findFirst().orElse(null);
    }

    /** What this player has won so far. */
    public static HideRecord record(Entity soul) {
        return soul.getData(SoulAttachments.HIDES);
    }

    /** The games others may still come to, on any playground. */
    public static List<HideGame> open() {
        return GAMES.stream().filter(game -> game.part == Part.WAIT && game.called && game.members.size() < HidePlace.MOST).toList();
    }

    /** Whether others play here now, or are about to: two games on one playground would find each other. */
    public static boolean taken(HidePlace place) {
        return GAMES.stream().anyMatch(game -> game.place == place && game.part != Part.OVER);
    }

    public HidePlace place() {
        return place;
    }

    public Part part() {
        return part;
    }

    /** What this one is in it. */
    public Role role(Entity body) {
        return members.get(body.getUUID()).role;
    }

    /** How many are still hidden. */
    public int hidden() {
        return (int) members.values().stream().filter(Member::hides).count();
    }

    /** How long this one can still hold its power in, from 0 to 1. */
    public double breath(Entity body) {
        return members.get(body.getUUID()).breath / (double) BREATH;
    }

    /** The names of those in it. */
    public List<String> names() {
        return members.values().stream().map(member -> member.name.getString()).toList();
    }

    /** One of those who wait for it to begin: the first that this is so of, or the first of all; null if nobody is there. */
    @Nullable
    ServerPlayer host(Predicate<ServerPlayer> is) {
        List<ServerPlayer> all = members.keySet().stream().map(this::player).filter(Objects::nonNull).toList();
        return all.stream().filter(is).findFirst().orElse(all.isEmpty() ? null : all.getFirst());
    }

    // ---- In ----

    /** Why this player may begin or join no game now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(ServerPlayer soul) {
        HideGame now = of(soul);
        return !BleachConfig.get(BleachConfig.HIDE) ? "off" : now != null && now.part == Part.OVER ? null : Duel.hindrance(soul);
    }

    /** Begins a game for this one, whom nothing hinders ({@link #refusal}), and calls its friends to it, or not; false if it could not be taken there, and it is as it was. */
    public static boolean begin(ServerPlayer soul, HidePlace place, HideWish wish, boolean friends) {
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        if (level == null || taken(place)) {
            return false;
        }
        HideGame game = new HideGame(level, place, wish, friends);
        game.hold();
        // What it is set down on, and what it sees first, is there before it is.
        ChunkPos first = new ChunkPos(place.middle());
        for (ChunkPos each : List.copyOf(game.unlaid)) {
            if (each.getChessboardDistance(first) <= 1) {
                place.plan().lay(level, level.getChunk(each.x, each.z));
                game.unlaid.remove(each);
            }
        }
        GAMES.add(game);
        if (!game.enter(soul)) {
            GAMES.remove(game);
            return false;
        }
        if (friends) {
            game.call(soul);
        }
        return true;
    }

    /** Tells its friends, or everybody where it has none, that a game is to begin. */
    private void call(ServerPlayer soul) {
        List<ServerPlayer> friends = Friends.mates(soul);
        List<ServerPlayer> all = (friends.isEmpty() ? level.getServer().getPlayerList().getPlayers() : friends).stream().filter(each -> each != soul && of(each) != this).toList();
        int ticks = level.getServer().getTickCount();
        for (ServerPlayer each : all) {
            awaited.add(each.getUUID());
            Call call = new Call(soul.getUUID(), each.getUUID());
            Integer before = CALLED.get(call);
            // The word it has from a moment ago brings it to this game as well.
            if (before != null && ticks - before < CALL_AGAIN_TICKS) {
                continue;
            }
            CALLED.put(call, ticks);
            each.sendSystemMessage(words("calls", soul.getDisplayName(), place.title()).withStyle(ChatFormatting.GOLD).append(" ")
                    .append(click("click.join", "join " + soul.getGameProfile().getName())));
            each.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        if (all.isEmpty()) {
            soonest(level.getGameTime() + ALONE_TICKS);
            tell(soul, ChatFormatting.GRAY, "nobody");
        } else {
            soul.sendSystemMessage(words("called", CALL_TICKS / SECOND_TICKS).withStyle(ChatFormatting.GRAY).append(" ").append(click("click.go", "go")));
        }
    }

    /** Takes this one, whom nothing hinders, into the game this other one is in, if that has not begun; whether it did. */
    public static boolean join(ServerPlayer soul, ServerPlayer friend) {
        HideGame game = of(friend);
        if (game == null || game.part != Part.WAIT || game.members.containsKey(soul.getUUID()) || game.members.size() >= HidePlace.MOST || !game.enter(soul)) {
            return false;
        }
        long now = game.level.getGameTime();
        game.awaited.remove(soul.getUUID());
        if (game.awaited.isEmpty()) {
            game.soonest(now + ALONE_TICKS);
        }
        // But once for each: nobody keeps the others waiting by going and coming again.
        if (game.came.add(soul.getUUID())) {
            game.latest(now + LATEST_TICKS);
        }
        game.all(each -> {
            if (each != soul) {
                tell(each, ChatFormatting.AQUA, "joined", soul.getDisplayName());
            }
        });
        return true;
    }

    /** Begins the game this one waits in without those who have not come; whether it was in one that waits. */
    public static boolean go(ServerPlayer soul) {
        HideGame game = of(soul);
        if (game == null || game.part != Part.WAIT) {
            return false;
        }
        game.awaited.clear();
        game.soonest(game.level.getGameTime() + LAST_SECONDS * SECOND_TICKS);
        return true;
    }

    /** Plays once more on the same playground, with those of the last game who want to as well; whether it may. */
    public static boolean again(ServerPlayer soul) {
        HideGame last = of(soul);
        if (last == null || last.part != Part.OVER || !BleachConfig.get(BleachConfig.HIDE)) {
            return false;
        }
        if (last.next != null && last.next.part == Part.WAIT && GAMES.contains(last.next) && last.next.members.size() < HidePlace.MOST) {
            last.next.latest(last.level.getGameTime() + LATEST_TICKS);
            return last.next.enter(soul);
        }
        if (taken(last.place)) {
            return false;
        }
        HideGame next = new HideGame(last.level, last.place, last.wish, last.players() > 1);
        // Who is still there may come along; nobody else is called.
        next.ends = last.level.getGameTime() + (last.players() > 1 ? 2 : 1) * ALONE_TICKS;
        next.turn = last.wish == HideWish.HIDE ? null : last.turn;
        next.wits = last.wits;
        next.least = last.least;
        next.hold();
        GAMES.add(next);
        last.next = next;
        if (!next.enter(soul)) {
            GAMES.remove(next);
            return false;
        }
        last.all(each -> each.sendSystemMessage(words("again", soul.getDisplayName()).withStyle(ChatFormatting.GOLD).append(" ").append(click("click.again", "again"))));
        return true;
    }

    private int players() {
        return (int) members.keySet().stream().filter(each -> player(each) != null).count();
    }

    private void soonest(long at) {
        ends = Math.min(ends, at);
    }

    private void latest(long at) {
        ends = Math.max(ends, at);
    }

    /** As a portal does, for a while: all of the playground stays loaded, and who the computer plays goes about in it wherever the players are. */
    private void hold() {
        for (ChunkPos each : place.plan().chunks()) {
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, each, 2, each.getWorldPosition());
        }
    }

    /** Takes this one to the den, with all it has and is noted down, if it does not come from a game that is over. */
    private boolean enter(ServerPlayer soul) {
        HideGame before = of(soul);
        int start = starts++ % HidePlace.MOST;
        Vec3 spot = place.start(start);
        Component name = Component.literal(soul.getGameProfile().getName());
        if (before != null) {
            Member was = before.members.remove(soul.getUUID());
            members.put(soul.getUUID(), new Member(soul.getUUID(), name, was.kind, start, spot));
            plain(soul);
            Race.set(soul, spot, place.startYaw(start));
        } else {
            soul.closeContainer();
            Member member = new Member(soul.getUUID(), name, SoulKind.of(soul), start, spot);
            Duel.noteDown(soul);
            members.put(soul.getUUID(), member);
            if (!Duel.bring(level, soul, spot, place.startYaw(start), Race::plain)) {
                members.remove(soul.getUUID());
                XcutionGame.leave(soul);
                Duel.putBack(soul);
                return false;
            }
            Race.undress(soul);
        }
        soul.sendSystemMessage(words("begun", place.title()).withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** Takes off this one what marks who seeks. */
    private static void plain(ServerPlayer soul) {
        Race.modify(soul, false);
        swift(soul, false);
        soul.removeEffect(ModEffects.SENSELESS);
        if (soul.getItemBySlot(EquipmentSlot.HEAD).is(mask())) {
            soul.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        }
    }

    private static Item mask() {
        return ModItems.FESTIVAL_MASKS.get(FestivalMask.FOX).get();
    }

    private static void swift(LivingEntity body, boolean swift) {
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SWIFT);
            if (swift) {
                speed.addTransientModifier(new AttributeModifier(SWIFT, SWIFTER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    // ---- Its ticks ----

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        for (HideGame game : List.copyOf(GAMES)) {
            game.tick();
        }
    }

    private void tick() {
        for (Member each : List.copyOf(members.values())) {
            ServerPlayer soul = player(each.id);
            if (each.wits != null ? each.wits.pal.isRemoved() : soul == null || !XcutionGame.plays(soul) || soul.level() != level || !HidePlace.isFar(soul.getZ())) {
                gone(each.id);
            }
        }
        if (players() == 0) {
            close();
            return;
        }
        long now = level.getGameTime();
        if (now % HOLD_TICKS == 0) {
            hold();
        }
        if (now % SECOND_TICKS == 0) {
            all(soul -> soul.getFoodData().setFoodLevel(20));
        }
        lay();
        for (Member each : members.values()) {
            moves(each, body(each));
        }
        for (Member each : List.copyOf(members.values())) {
            if (each.wits != null) {
                each.wits.tick(part, now);
            }
        }
        switch (part) {
            case WAIT -> waits(now);
            case HIDE -> counts(now);
            case SEEK -> seeks(now);
            case OVER -> {
                if (now >= ends) {
                    all(XcutionGame::leave);
                }
            }
        }
        for (Member each : members.values()) {
            ServerPlayer soul = player(each.id);
            HideView view = view(each, now);
            if (soul != null && !view.equals(each.told)) {
                each.told = view;
                BleachNetwork.sendHide(soul, view);
            }
        }
    }

    /** How it stands for this one. */
    private HideView view(Member member, long now) {
        long pulse = member.hides() ? members.values().stream().filter(each -> each.pulseAt > now).mapToLong(each -> each.pulseAt).min().orElse(0L) : member.pulseAt;
        return new HideView(place, part, ends, member.role, part == Part.WAIT ? members.size() : hidden(), hiders, Mth.positiveCeilDiv(member.breath * HideView.BREATH, BREATH),
                member.hides() ? loud(member, now) : Loud.STILL, member.readyAt, pulse, now < member.heatUntil ? member.heat : Heat.NONE);
    }

    /** Looks through the next of its chunks that are there. */
    private void lay() {
        for (int tries = Math.min(unlaid.size(), LAID_A_TICK); tries > 0; tries--) {
            ChunkPos each = unlaid.poll();
            LevelChunk chunk = level.getChunkSource().getChunkNow(each.x, each.z);
            if (chunk == null) {
                unlaid.add(each);
            } else {
                place.plan().lay(level, chunk);
            }
        }
    }

    /** How fast this one goes, and whether it is still on the playground. */
    private void moves(Member member, LivingEntity body) {
        Vec3 to = body.position(), way = to.subtract(member.at);
        member.at = to;
        // Its steps come two at once and then none, when the way to the server is bad.
        member.speed = Mth.lerp(0.3, member.speed, Math.max(way.horizontalDistance(), Math.abs(way.y) * 0.5));
        if (!place.holds(to)) {
            put(member, place.start(member.start), place.startYaw(member.start));
        }
    }

    private void put(Member member, Vec3 spot, float yaw) {
        if (body(member) instanceof ServerPlayer soul) {
            Race.set(soul, spot, yaw);
        } else if (member.wits != null) {
            member.wits.pal.moveTo(spot.x, spot.y, spot.z, yaw, 0.0F);
            member.wits.pal.faces(yaw);
        }
        member.at = spot;
    }

    /** Nobody is left but those the computer plays, if any: they go with their game. */
    private void close() {
        GAMES.remove(this);
        for (Member each : members.values()) {
            if (each.wits != null) {
                each.wits.pal.discard();
            }
        }
        members.clear();
    }

    private void waits(long now) {
        if (!unlaid.isEmpty()) {
            ends = Math.max(ends, now + LAST_SECONDS * SECOND_TICKS + 1);
        }
        long to = ends - now;
        if (to > 0) {
            if (to % SECOND_TICKS == 0 && to <= LAST_SECONDS * SECOND_TICKS) {
                all(soul -> soul.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.0F, 1.0F));
            }
            return;
        }
        deal(now);
    }

    /** Who seeks is told, and the others hide. */
    private void deal(long now) {
        Member seeker = fill();
        begins(Part.HIDE, now, HIDE_TICKS);
        hiders = members.size() - 1;
        turn = null;
        for (Member each : members.values()) {
            LivingEntity body = body(each);
            each.breath = BREATH;
            if (each == seeker) {
                becomes(each, Role.SEEKER);
                put(each, place.den(), 0.0F);
                shuts(each, now);
                continue;
            }
            put(each, place.start(each.start), place.startYaw(each.start));
            if (body instanceof ServerPlayer soul) {
                XcutionGame.title(soul, words("hide").withStyle(ChatFormatting.GREEN), words("hide.under", seeker.name), 2 * SECOND_TICKS);
                soul.sendSystemMessage(words("how.hide", Component.keybind("key.sneak").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
            }
        }
        all(soul -> soul.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 1.2F));
    }

    /** One that is to seek stands at the den until it has counted, and neither sees nor hears where the others go. */
    private void shuts(Member member, long now) {
        if (body(member) instanceof ServerPlayer soul) {
            int left = (int) (ends - now);
            Race.modify(soul, true);
            soul.addEffect(new MobEffectInstance(ModEffects.SENSELESS, left + SECOND_TICKS, 0, false, false, false));
            XcutionGame.title(soul, words("count").withStyle(ChatFormatting.GOLD), words("count.under", left / SECOND_TICKS), 2 * SECOND_TICKS);
        }
    }

    /** Brings as many as are wanting of those the computer plays, as good at it as the next star is hard to win; who is to seek, one of them or a player. */
    private Member fill() {
        int players = members.size();
        boolean seeks = wish == HideWish.HIDE || wish == HideWish.LOTS && players == 1 && !members.containsKey(turn) && level.random.nextBoolean();
        Member host = members.values().iterator().next(), seeker = seeks ? null : drawn();
        int good = wits > 0 ? wits : Math.min(HideWits.BEST, 1 + record(body(host)).stars(place, host == seeker));
        int more = Math.min(HidePlace.MOST - players, (seeks ? 1 : 0) + Math.max(0, least - players + (seeks ? 0 : 1)));
        List<Contender> who = Util.shuffledCopy(Contender.values(), level.random);
        for (int i = 0; i < more; i++) {
            HidePal pal = Objects.requireNonNull(ModEntities.HIDE_PAL.get().create(level));
            int start = starts++ % HidePlace.MOST;
            pal.setWho(who.get(i));
            pal.moveTo(place.start(start).x, place.start(start).y, place.start(start).z, place.startYaw(start), 0.0F);
            level.addFreshEntity(pal);
            Member member = new Member(pal.getUUID(), who.get(i).called(), kind(who.get(i)), start, pal.position());
            member.wits = new HideWits(this, member, pal, good);
            members.put(member.id, member);
            if (seeker == null) {
                seeker = member;
            }
        }
        return seeker == null ? drawn() : seeker;
    }

    /** What one that the computer plays feels like, by what it fights with in the tournament. */
    private static SoulKind kind(Contender who) {
        return switch (who.gear()) {
            case Contender.Gear.Sword sword -> SoulKind.SHINIGAMI;
            case Contender.Gear.Bow bow -> SoulKind.QUINCY;
            case Contender.Gear.Mask mask -> SoulKind.HOLLOW;
            case Contender.Gear.Thing thing -> SoulKind.FULLBRINGER;
        };
    }

    /** Which player is to seek: whose turn it is after the last game, and else the one who began it, if it wished to, or anyone. */
    private Member drawn() {
        if (turn != null && members.containsKey(turn)) {
            return members.get(turn);
        }
        List<Member> players = members.values().stream().filter(each -> each.wits == null).toList();
        return wish == HideWish.SEEK ? players.getFirst() : Util.getRandom(players, level.random);
    }

    private void begins(Part next, long now, int ticks) {
        part = next;
        since = now;
        ends = now + ticks;
    }

    /** From now on it seeks, and all see that by its mask. */
    private void becomes(Member member, Role role) {
        member.role = role;
        LivingEntity body = body(member);
        swift(body, member.seeks() && member.wits == null);
        if (member.wits != null) {
            member.wits.pal.crouches(false);
        }
        body.setItemSlot(EquipmentSlot.HEAD, member.seeks() ? new ItemStack(mask()) : ItemStack.EMPTY);
    }

    /** One counts at the den, and sees nothing. */
    private void counts(long now) {
        for (Member each : members.values()) {
            if (each.role.seeks() && body(each).position().distanceToSqr(place.den()) > 1.0) {
                put(each, place.den(), body(each).getYRot());
            }
        }
        long to = ends - now;
        if (to <= 0) {
            begins(Part.SEEK, now, BleachConfig.get(BleachConfig.HIDE_SEEK_SECONDS) * SECOND_TICKS);
            for (Member each : members.values()) {
                // Nobody is felt before the words on the screen are gone.
                each.readyAt = now + START_TICKS;
                if (body(each) instanceof ServerPlayer soul) {
                    Race.modify(soul, false);
                    soul.removeEffect(ModEffects.SENSELESS);
                    Component key = Component.keybind("key.bleach.sense").withStyle(ChatFormatting.YELLOW);
                    XcutionGame.title(soul, each.hides() ? words("comes").withStyle(ChatFormatting.GOLD) : words("seek").withStyle(ChatFormatting.GREEN),
                            each.hides() ? words("comes.under", Component.keybind("key.sneak")) : words("seek.under", key), 2 * SECOND_TICKS);
                    if (!each.hides()) {
                        soul.sendSystemMessage(words("how.seek", key).withStyle(ChatFormatting.GRAY));
                    }
                }
            }
            level.playSound(null, place.middle(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 20.0F, 1.3F);
        } else if (to % SECOND_TICKS == 0 && to <= 5 * SECOND_TICKS) {
            // As the game's own, which one without any senses hears too.
            all(soul -> soul.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.MASTER, 1.0F, 1.0F));
        }
    }

    private void seeks(long now) {
        List<Member> hiding = members.values().stream().filter(Member::hides).toList(), seeking = members.values().stream().filter(Member::seeks).toList();
        for (Member each : hiding) {
            breathe(each, now);
            if (now % BEAT_TICKS == 0 && body(each) instanceof ServerPlayer soul) {
                double near = seeking.stream().mapToDouble(seeker -> seeker.at.distanceTo(each.at)).min().orElse(HEART);
                if (near < HEART) {
                    soul.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, (float) (1.2 - near / HEART), 1.0F);
                }
            }
        }
        for (Member each : seeking) {
            if (now % SECOND_TICKS == 0 && !body(each).getItemBySlot(EquipmentSlot.HEAD).is(mask())) {
                body(each).setItemSlot(EquipmentSlot.HEAD, new ItemStack(mask()));
            }
            if (each.pulseAt > 0 && now >= each.pulseAt) {
                each.pulseAt = 0L;
                feels(each, now);
            }
            for (Member hider : hiding) {
                if (hider.hides() && body(each).getBoundingBox().inflate(TOUCH).intersects(body(hider).getBoundingBox())) {
                    found(hider, each);
                }
            }
        }
        // The last ones to be found, or the last one left, may have ended it.
        if (part == Part.SEEK && now >= ends) {
            over(now);
        }
    }

    // ---- Its power ----

    /** One that sneaks holds its power in until it has no more breath; then that bursts out of it. */
    private void breathe(Member member, long now) {
        if (now < member.loudUntil || !body(member).isShiftKeyDown()) {
            member.breath = Math.min(BREATH, member.breath + BREATHES);
            return;
        }
        member.breath -= HOLDS;
        if (member.breath <= 0) {
            member.breath = 0;
            member.loudUntil = now + PUFF_TICKS;
            LivingEntity body = body(member);
            level.playSound(null, body.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.CLOUD, body.getX(), body.getEyeY(), body.getZ(), 8, 0.2, 0.1, 0.2, 0.03);
            if (body instanceof ServerPlayer soul) {
                soul.displayClientMessage(words("puff").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    private Loud loud(Member member, long now) {
        return now < member.loudUntil || member.speed > RUNS ? Loud.LOUD : member.breath > 0 && body(member).isShiftKeyDown() ? Loud.HELD : member.speed > GOES ? Loud.WALKS : Loud.STILL;
    }

    /** From how far off this one is felt now, in blocks: in the long run nobody holds all of it in. */
    private double reach(Member member, long now) {
        return switch (loud(member, now)) {
            case HELD -> HELD + HELD_LATE * Mth.clamp((now - since) / (double) Math.max(1L, ends - since), 0.0, 1.0) + (member.speed > MOVES ? CREEPS : 0.0);
            case STILL -> STILL;
            case WALKS -> WALKS;
            case LOUD -> LOUD;
        };
    }

    /** The same, for the tests. */
    public double reach(Entity body) {
        return reach(members.get(body.getUUID()), level.getGameTime());
    }

    /** How good those are that the computer plays, and how many are to hide at the least, for the tests. */
    public void sets(int wits, int least) {
        this.wits = wits;
        this.least = least;
    }

    /** The bodies of all that play, for the tests. */
    public List<LivingEntity> bodies() {
        return members.values().stream().map(this::body).toList();
    }

    /** Whether this one sees that one, for the tests. */
    public boolean inSight(LivingEntity one, LivingEntity other) {
        return sees(one, other);
    }

    /** Ends this part of it so soon, for the tests. */
    public void endsIn(int ticks) {
        ends = level.getGameTime() + ticks;
    }

    /** The Sense key of one who plays, which feels for the others the way it does here; whether it plays. */
    static boolean sense(Player player, boolean down) {
        HideGame game = of(player);
        if (game == null) {
            return false;
        }
        if (down && game.part == Part.SEEK) {
            game.press(game.members.get(player.getUUID()), game.level.getGameTime());
        }
        return true;
    }

    void press(Member member, long now) {
        ServerPlayer soul = player(member.id);
        if (now < member.readyAt) {
            if (soul != null) {
                soul.displayClientMessage(words("not_yet", (member.readyAt - now + SECOND_TICKS - 1) / SECOND_TICKS).withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }
        if (member.hides()) {
            peeks(member, soul, now);
            return;
        }
        member.pulseAt = now + GATHER_TICKS;
        member.readyAt = now + (member.role == Role.SEEKER ? WAIT_TICKS : HELPER_WAIT_TICKS);
        // Those who hide feel it come, and have a moment to hold their power in.
        for (Member each : members.values()) {
            if (body(each) instanceof ServerPlayer one) {
                one.playNotifySound(each.hides() ? SoundEvents.BELL_RESONATE : ModSounds.SENSE.get(), SoundSource.PLAYERS, each == member || each.hides() ? 1.0F : 0.3F, each.hides() ? 1.4F : 0.8F);
            } else if (each.wits != null && each.hides()) {
                each.wits.warned(now, member.pulseAt);
            }
        }
    }

    /** One that hides feels where those are who seek it, and is felt by it. */
    private void peeks(Member member, @Nullable ServerPlayer soul, long now) {
        if (member.breath < PEEK) {
            if (soul != null) {
                soul.displayClientMessage(words("no_breath").withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }
        member.breath -= PEEK;
        member.loudUntil = now + PEEK_LOUD;
        member.readyAt = now + PEEK_WAIT;
        if (soul != null) {
            BleachNetwork.sendSensed(soul, members.values().stream().filter(Member::seeks).map(each -> new SensedPayload.Mark(body(each).getId(), each.kind)).toList(), PEEK_TICKS);
            soul.playNotifySound(ModSounds.SENSE.get(), SoundSource.PLAYERS, 0.5F, 1.3F);
            soul.displayClientMessage(words("peek").withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** What this seeker has felt for reaches them all: whoever is louder than it is far is seen through every wall. */
    private void feels(Member seeker, long now) {
        List<SensedPayload.Mark> marks = new ArrayList<>();
        List<Member> all = new ArrayList<>();
        double nearest = Double.MAX_VALUE;
        for (Member each : members.values()) {
            if (!each.hides()) {
                continue;
            }
            double far = each.at.distanceTo(seeker.at);
            nearest = Math.min(nearest, far);
            boolean felt = far <= reach(each, now);
            if (felt) {
                marks.add(new SensedPayload.Mark(body(each).getId(), each.kind));
                all.add(each);
            }
            if (each.wits != null) {
                each.wits.wasFelt(felt, now);
            } else if (body(each) instanceof ServerPlayer soul) {
                soul.displayClientMessage(words(felt ? "felt" : "not_felt", seeker.name).withStyle(felt ? ChatFormatting.RED : ChatFormatting.GREEN), true);
                soul.playNotifySound(felt ? SoundEvents.NOTE_BLOCK_BASS.value() : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, felt ? 0.6F : 1.4F);
            }
        }
        seeker.heat = nearest < HOT ? Heat.HOT : nearest < WARM ? Heat.WARM : Heat.COLD;
        seeker.heatUntil = now + HEAT_TICKS;
        LivingEntity body = body(seeker);
        for (int i = 0; i < 48; i++) {
            double turn = Math.PI * 2.0 * i / 48;
            level.sendParticles(ParticleTypes.SCULK_SOUL, body.getX(), body.getY() + 0.8, body.getZ(), 0, Math.sin(turn), 0.0, Math.cos(turn), 0.45);
        }
        if (seeker.wits != null) {
            seeker.wits.feels(all, seeker.heat == Heat.HOT);
        } else if (body instanceof ServerPlayer soul) {
            BleachNetwork.sendSensed(soul, marks, SHOWN_TICKS);
            soul.displayClientMessage((marks.isEmpty() ? words("feels.none") : words("feels", marks.size())).append(" ").append(words("heat." + seeker.heat.name().toLowerCase(Locale.ROOT)))
                    .withStyle(seeker.heat == Heat.HOT ? ChatFormatting.RED : seeker.heat == Heat.WARM ? ChatFormatting.GOLD : ChatFormatting.AQUA), true);
            if (!marks.isEmpty()) {
                soul.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
            }
        }
    }

    // ---- Found ----

    /** A seeker lays its hand on this one; whether both play, so that it means nothing else. */
    private static boolean tags(Player by, Entity whom) {
        HideGame game = of(by);
        if (game == null) {
            return false;
        }
        Member seeker = game.members.get(by.getUUID()), hider = game.members.get(whom.getUUID());
        if (game.part == Part.SEEK && hider != null && !seeker.hides() && hider.hides()) {
            game.found(hider, seeker);
        }
        return true;
    }

    /** One the computer plays has seen this one, and is after it. */
    void spotted(Member hider, Member by) {
        if (body(hider) instanceof ServerPlayer soul) {
            XcutionGame.title(soul, Component.empty(), words("spotted", by.name).withStyle(ChatFormatting.RED), SECOND_TICKS);
            soul.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0F, 1.8F);
        }
    }

    void found(Member hider, Member by) {
        long now = level.getGameTime();
        hider.foundAt = (int) (now - since);
        hider.by = by.name;
        by.found++;
        if (turn == null && hider.wits == null) {
            turn = hider.id;
        }
        LivingEntity body = body(hider);
        level.playSound(null, body.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.4F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, body.getX(), body.getY() + 1.0, body.getZ(), 14, 0.4, 0.6, 0.4, 0.0);
        becomes(hider, Role.HELPER);
        int left = hidden();
        if (body instanceof ServerPlayer soul) {
            XcutionGame.title(soul, words("found").withStyle(ChatFormatting.GOLD), left > 0 ? words("found.under", by.name) : words("found.by", by.name), 2 * SECOND_TICKS);
        }
        all(each -> tell(each, ChatFormatting.AQUA, left > 0 ? "finds" : "finds.last", by.name, hider.name, left));
        if (left == 0) {
            over(now);
        }
    }

    // ---- Its end ----

    /** Either all are found, or those who are not have won. */
    private void over(long now) {
        List<Member> won = members.values().stream().filter(Member::hides).toList();
        begins(Part.OVER, now, AFTER_TICKS);
        // Who seeks has won nothing where all have but left.
        boolean together = players() > 1, any = members.values().stream().anyMatch(each -> each.found > 0);
        for (Member each : members.values()) {
            each.pulseAt = 0L;
        }
        for (Member each : members.values()) {
            if (!(body(each) instanceof ServerPlayer soul)) {
                continue;
            }
            Race.modify(soul, false);
            soul.removeEffect(ModEffects.SENSELESS);
            boolean wins = won.isEmpty() ? any && each.role == Role.SEEKER : each.hides();
            XcutionGame.title(soul, words(wins ? "won" : won.isEmpty() ? "all_found" : "time_up").withStyle(wins ? ChatFormatting.GREEN : ChatFormatting.GOLD),
                    wins ? words(each.hides() ? "won.hider" : "won.seeker") : words(won.isEmpty() ? "all_found.under" : "time_up.under", won.size()), 3 * SECOND_TICKS);
            soul.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, wins ? 1.0F : 0.7F);
            // Here they were.
            BleachNetwork.sendSensed(soul, won.stream().filter(one -> one != each).map(one -> new SensedPayload.Mark(body(one).getId(), one.kind)).toList(), AFTER_TICKS / 2);
            tell(soul, ChatFormatting.GOLD, "results", place.title());
            for (Member one : members.values()) {
                ChatFormatting colour = one == each ? ChatFormatting.WHITE : ChatFormatting.GRAY;
                if (one.hides()) {
                    tell(soul, colour, "result.hidden", one.name);
                } else if (one.foundAt >= 0) {
                    tell(soul, colour, "result.found", one.name, time(one.foundAt), one.by);
                } else {
                    tell(soul, colour, "result.seeker", one.name, one.found);
                }
            }
            notes(soul, each, wins, together);
            soul.sendSystemMessage(click("click.again", "again").append(" ").append(click("click.home", "stop")));
        }
    }

    /** What this game was to one who played it to the end: a star if it has won, and what it has for it at home. */
    private void notes(ServerPlayer soul, Member member, boolean wins, boolean together) {
        HideRecord before = record(soul), record = before.played();
        boolean seeks = member.role == Role.SEEKER;
        if (wins) {
            record = record.won(place, seeks);
            int stars = record.stars(place, seeks);
            if (stars > before.stars(place, seeks)) {
                tell(soul, ChatFormatting.YELLOW, seeks ? "star.seek" : "star.hide", stars, HideRecord.MOST, place.title());
                if (stars < HideRecord.MOST) {
                    tell(soul, ChatFormatting.GRAY, "star.next");
                }
            }
        }
        soul.setData(SoulAttachments.HIDES, record);
        CompoundTag prize = Duel.prize(soul);
        prize.putInt(DONE, prize.getInt(DONE) + 1);
        if (together) {
            prize.putBoolean(TOGETHER, true);
        }
    }

    /** Gives a player who is home again what it has learnt and won, and tells it all of that: what it felt and held in, and once for each star the prize of that. */
    static void pay(ServerPlayer soul, SoulData data, CompoundTag prize) {
        int done = prize.getInt(DONE);
        if (done <= 0) {
            return;
        }
        List<Component> gifts = new ArrayList<>();
        int lesson = done * BleachConfig.get(BleachConfig.HIDE_LESSON_XP);
        if (lesson > 0) {
            gifts.add(Missions.reward("xp", lesson, Stat.REIATSU_CONTROL.displayName()));
            SoulLogic.addStatXp(soul, data, Stat.REIATSU_CONTROL, lesson);
        }
        HideRecord record = record(soul);
        int worth = record.due(), emeralds = worth * BleachConfig.get(BleachConfig.HIDE_PAY);
        soul.setData(SoulAttachments.HIDES, record.settled());
        // A Hollow has no use for emeralds.
        if (worth > 0 && data.state() == SoulState.HOLLOW) {
            gifts.addAll(Missions.gifts(data, Mission.Side.HOLLOW, worth));
            Missions.gift(soul, data, Mission.Side.HOLLOW, worth);
        } else if (emeralds > 0) {
            gifts.add(Missions.reward("pay", emeralds));
            TownFavours.pay(soul, emeralds);
        }
        soul.giveExperiencePoints(worth * STAR_POINTS);
        if (!gifts.isEmpty()) {
            tell(soul, ChatFormatting.AQUA, "gifts", ComponentUtils.formatList(gifts, Component.literal(", ")));
        }
        Milestones.grant(soul, Milestones.HIDE);
        SquadStars.earn(soul, done);
        if (prize.getBoolean(TOGETHER)) {
            Milestones.grant(soul, Milestones.HIDE_FRIENDS);
        }
        if (record.stars(false) > 0) {
            Milestones.grant(soul, Milestones.HIDE_UNSEEN);
        }
        if (record.stars(true) > 0) {
            Milestones.grant(soul, Milestones.HIDE_FOUND);
        }
        if (record.stars(false) + record.stars(true) == HideRecord.ALL) {
            Milestones.grant(soul, Milestones.HIDE_STARS);
        }
        SoulEvents.refresh(soul);
    }

    /** This one leaves the game it is in, if it is in one, and has what it is lent taken off. */
    static void leaves(ServerPlayer soul) {
        HideGame game = of(soul);
        if (game != null) {
            game.gone(soul.getUUID());
        }
    }

    private void gone(UUID each) {
        Member member = members.remove(each);
        ServerPlayer soul = player(each);
        if (soul != null) {
            plain(soul);
            BleachNetwork.sendHide(soul, null);
        }
        awaited.remove(each);
        if (players() == 0) {
            close();
            return;
        }
        if (member == null || part == Part.OVER) {
            return;
        }
        all(other -> tell(other, ChatFormatting.GRAY, "left", member.name));
        if (part == Part.WAIT) {
            return;
        }
        List<Member> hiding = members.values().stream().filter(Member::hides).toList();
        boolean sought = members.values().stream().anyMatch(Member::seeks);
        if (hiding.isEmpty() || !sought && hiding.size() < 2) {
            over(level.getGameTime());
        } else if (!sought) {
            // One of those who hide does it now, from the den on.
            Member seeker = Util.getRandom(hiding, level.random);
            becomes(seeker, Role.SEEKER);
            hiders--;
            put(seeker, place.den(), 0.0F);
            if (part == Part.HIDE) {
                shuts(seeker, level.getGameTime());
            }
            all(other -> tell(other, ChatFormatting.GOLD, "seeks_now", seeker.name));
        }
    }

    // ---- Events ----

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        GAMES.clear();
        CALLED.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onStrike(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && tags(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onTouch(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && tags(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    /** No barrel is opened there, nor is anything else used: it is all there to hide behind. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && of(event.getEntity()) != null) {
            event.setCanceled(true);
        }
    }

    /** Nothing lies about there: what is thrown away is but a mask, or the look of what waits at home. */
    @SubscribeEvent
    static void onToss(ItemTossEvent event) {
        if (of(event.getPlayer()) != null) {
            event.setCanceled(true);
        }
    }

    // ---- Words ----

    @Nullable
    private ServerPlayer player(UUID soul) {
        return level.getServer().getPlayerList().getPlayer(soul);
    }

    LivingEntity body(Member member) {
        return member.wits != null ? member.wits.pal : Objects.requireNonNull(player(member.id));
    }

    List<Member> members() {
        return List.copyOf(members.values());
    }

    /** Whether this one sees that one, where it looks there: who is in the leaves or the long grass is not seen, but from right before it. */
    boolean sees(LivingEntity one, LivingEntity other) {
        Vec3 eye = one.getEyePosition(), middle = other.getBoundingBox().getCenter();
        ClipContext.Block by = eye.distanceToSqr(middle) < NEAR_SQR ? ClipContext.Block.COLLIDER : ClipContext.Block.OUTLINE;
        return clear(eye, other.getEyePosition(), by) || clear(eye, middle, by);
    }

    boolean clear(Vec3 from, Vec3 to) {
        return clear(from, to, ClipContext.Block.OUTLINE);
    }

    private boolean clear(Vec3 from, Vec3 to, ClipContext.Block by) {
        ClipContext look = new ClipContext(from, to, by, ClipContext.Fluid.NONE, CollisionContext.empty());
        return level.clip(look).getType() == HitResult.Type.MISS;
    }

    private void all(Consumer<ServerPlayer> what) {
        for (UUID each : List.copyOf(members.keySet())) {
            ServerPlayer soul = player(each);
            if (soul != null) {
                what.accept(soul);
            }
        }
    }

    /** So many ticks, in minutes and seconds. */
    private static String time(int ticks) {
        String read = RaceRecord.read(ticks * 50);
        return read.substring(0, read.indexOf('.'));
    }

    /** Words to click, which do as if this were typed after the game's command. */
    private static MutableComponent click(String words, String typed) {
        String command = "/" + HideCommand.NAME + " " + typed;
        return ComponentUtils.wrapInSquareBrackets(words(words)).withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", command))));
    }

    private static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    private static void tell(ServerPlayer soul, ChatFormatting colour, String last, Object... about) {
        soul.sendSystemMessage(words(last, about).withStyle(colour));
    }
}
