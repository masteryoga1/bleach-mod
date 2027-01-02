package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.command.RaceCommand;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.race.RaceMedal;
import io.github.masteryoga1.bleach.race.RaceRecord;
import io.github.masteryoga1.bleach.race.RaceScores;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.race.RaceView;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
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

/**
 * A race through glowing rings on one of the tracks of Yukio's world ({@link RaceTrack}), alone against the clock or with others:
 * who is through all of them first. Several races may go on at once on one track, and none gets in another's way.
 *
 * <p>It is the same for every kind of soul. All that a player has and is is noted down before it, as for a {@link Duel}, and it
 * races as a plain body with a plain soul, with nothing in its bag and with its clothes for their looks alone. Its step key does a
 * {@link RaceStep}: in the look of its own kind, but as far and as often as everybody's. So nobody is ahead by what it is or has.
 *
 * <p>The way home is {@link XcutionGame}'s, as are the rules of the world. Nothing harms anybody in a race.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class Race {
    private static final String WORDS = "message.bleach.race.";
    private static final int SECOND_TICKS = 20;
    /** The count before the start, the longer one while others may still come, and how long one that came last has to look about. */
    private static final int COUNT_TICKS = 5 * SECOND_TICKS, CALL_TICKS = 25 * SECOND_TICKS, LATEST_TICKS = 4 * SECOND_TICKS, LAST_SECONDS = 3;
    /** How long a race goes on at most, how long after the first is through, and how long all are left there to read how it went. */
    private static final int MOST_TICKS = 6 * 60 * SECOND_TICKS, AFTER_FIRST_TICKS = 60 * SECOND_TICKS, AFTER_TICKS = 15 * SECOND_TICKS;
    /** How often the track is held anew, well before a hold ends by itself, and how many of its chunks are looked through in a tick. */
    private static final int HOLD_TICKS = 100, LAID_A_TICK = 6;
    /** A step asked for so few ticks too early is made as soon as it may be. */
    private static final int EARLY_TICKS = 5;
    /** How long one that fell makes no step: what it still asked for as it fell would take it straight down again. */
    private static final int CALM_TICKS = 15;
    /** How fast a soul goes on after a step, in blocks a tick: as it runs, and a little up, so that it does not drop at once. */
    private static final double ONWARD = 0.3, LIFT = 0.15;
    /** How long one is not rung for again by the same soul: who goes home and begins anew would else ring for all the world each time. */
    private static final int CALL_AGAIN_TICKS = 15 * SECOND_TICKS;
    /** How often it is looked at who is ahead. */
    private static final int PLACE_TICKS = 5;
    /** What is noted down for the way home: how many races it has been through to the end, and whether it was in one with others. */
    private static final String DONE = "races", TOGETHER = "races_together";
    /** Experience for a medal, for each step of what that is worth. */
    private static final int MEDAL_POINTS = 10;
    /** How far under where it is set down again the ground may be. */
    private static final double UNEVEN = 2.0;
    /** What holds one at the start: it can neither run nor jump. */
    public static final ResourceLocation STANDS = BleachMod.id("race_start");
    /** Those that go on now. Server thread only. */
    private static final List<Race> RACES = new ArrayList<>();
    /** When somebody was last rung for by somebody, in ticks of the server. */
    private static final Map<Call, Integer> CALLED = new HashMap<>();

    /** Who was called to a race, and by whom. */
    private record Call(UUID by, UUID whom) {
    }

    /** One who races. */
    private static final class Racer {
        private final String name;
        private final RaceStep step;
        private final int start, best;
        private int passed, place = 1;
        /** What it took, in thousandths of a second, or -1 while it races; and whether it gave up or ran out of time. */
        private int time = -1;
        private boolean late;
        /** Where it was last looked at, and when that was, in ticks since the start. */
        private Vec3 at;
        private double since;
        private long readyAt;
        /** The step it asked for too early: until when it still wants it, and which way it steered. */
        private long wantsUntil;
        private float forward, left;
        @Nullable
        private RaceView told;

        private Racer(ServerPlayer soul, RaceStep step, int start, int best, Vec3 at) {
            name = soul.getGameProfile().getName();
            this.step = step;
            this.start = start;
            this.best = best;
            this.at = at;
        }

        private boolean races() {
            return time < 0 && !late;
        }
    }

    private final ServerLevel level;
    private final RaceTrack track;
    private final boolean called;
    private final Map<UUID, Racer> racers = new LinkedHashMap<>();
    /** Those who were called and have not come. */
    private final Set<UUID> awaited = new HashSet<>();
    /** Those who have joined it, whether or not they are still in it. */
    private final Set<UUID> came = new HashSet<>();
    private final Deque<ChunkPos> unlaid;
    private long goesAt;
    private boolean running;
    /** When the first was through, and when the race was over; 0 before that. */
    private long firstAt, overAt;
    /** The race some of them went on to. */
    @Nullable
    private Race next;
    private int starts;

    private Race(ServerLevel level, RaceTrack track, boolean called) {
        this.level = level;
        this.track = track;
        this.called = called;
        unlaid = new ArrayDeque<>(track.plan().chunks());
        goesAt = level.getGameTime() + (called ? CALL_TICKS : COUNT_TICKS);
    }

    // ---- Who is in one ----

    /** The race this player is in, or null. Server side; a client knows its own by {@link RaceView}. */
    @Nullable
    public static Race of(@Nullable Entity soul) {
        return soul instanceof ServerPlayer && !RACES.isEmpty() ? RACES.stream().filter(race -> race.racers.containsKey(soul.getUUID())).findFirst().orElse(null) : null;
    }

    /** The races others may still come to, on any track. */
    public static List<Race> open() {
        return RACES.stream().filter(race -> !race.running && race.called && race.racers.size() < RaceTrack.MOST).toList();
    }

    public RaceTrack track() {
        return track;
    }

    /** Whether the count is over. */
    public boolean running() {
        return running;
    }

    /** Whether all of them are through, or have no more time. */
    public boolean over() {
        return overAt > 0;
    }

    /** Whether this one must see what is before it: it races, or the last seconds are counted. */
    public boolean needsEyes(ServerPlayer soul) {
        Racer racer = racers.get(soul.getUUID());
        return racer != null && racer.races() && (running || goesAt - level.getGameTime() <= 2 * LAST_SECONDS * SECOND_TICKS);
    }

    /** How many rings this one has been through. */
    public int passed(ServerPlayer soul) {
        Racer racer = racers.get(soul.getUUID());
        return racer == null ? 0 : racer.passed;
    }

    /** What it took this one, in thousandths of a second, or -1. */
    public int time(ServerPlayer soul) {
        Racer racer = racers.get(soul.getUUID());
        return racer == null ? -1 : racer.time;
    }

    /** One of those who wait at its start: the first that this is so of, or the first of all; null if nobody is there. */
    @Nullable
    ServerPlayer host(Predicate<ServerPlayer> is) {
        List<ServerPlayer> all = racers.keySet().stream().map(this::player).filter(Objects::nonNull).toList();
        return all.stream().filter(is).findFirst().orElse(all.isEmpty() ? null : all.getFirst());
    }

    /** The names of those in it. */
    public List<String> names() {
        return racers.values().stream().map(racer -> racer.name).toList();
    }

    /** Whether this body is where the races are: there nobody is pushed about, and everybody sees everybody. On both sides. */
    public static boolean isThere(Entity body) {
        return body.level().dimension() == BleachWorlds.DIGITAL_SPACE && RaceTrack.isFar(body.getZ());
    }

    public static RaceRecord record(Entity soul) {
        return soul.getData(SoulAttachments.RACES);
    }

    // ---- In ----

    /** Why this player may begin or join no race now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(ServerPlayer soul) {
        Race now = of(soul);
        return !BleachConfig.get(BleachConfig.RACES) ? "off" : now != null && now.over() ? null : Duel.hindrance(soul);
    }

    /** Begins a race for this one, whom nothing hinders ({@link #refusal}), and calls its friends to it, or not; false if it could not be taken there, and it is as it was. */
    public static boolean begin(ServerPlayer soul, RaceTrack track, boolean friends) {
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        if (level == null) {
            return false;
        }
        Race race = new Race(level, track, friends);
        race.hold();
        // What it is set down on, and what it sees first, is there before it is.
        ChunkPos first = new ChunkPos(BlockPos.containing(track.start(0)));
        for (ChunkPos each : List.copyOf(race.unlaid)) {
            if (each.getChessboardDistance(first) <= 1) {
                track.plan().lay(level, level.getChunk(each.x, each.z));
                race.unlaid.remove(each);
            }
        }
        RACES.add(race);
        if (!race.enter(soul)) {
            RACES.remove(race);
            return false;
        }
        if (friends) {
            race.call(soul);
        }
        return true;
    }

    /** Tells its friends, or everybody where it has none, that a race is to begin. */
    private void call(ServerPlayer soul) {
        List<ServerPlayer> friends = Friends.mates(soul);
        List<ServerPlayer> all = (friends.isEmpty() ? level.getServer().getPlayerList().getPlayers() : friends).stream().filter(each -> each != soul && of(each) != this).toList();
        int ticks = level.getServer().getTickCount();
        for (ServerPlayer each : all) {
            awaited.add(each.getUUID());
            Call call = new Call(soul.getUUID(), each.getUUID());
            Integer before = CALLED.get(call);
            // The word it has from a moment ago brings it to this race as well.
            if (before != null && ticks - before < CALL_AGAIN_TICKS) {
                continue;
            }
            CALLED.put(call, ticks);
            each.sendSystemMessage(words("calls", soul.getDisplayName(), track.title()).withStyle(ChatFormatting.GOLD).append(" ")
                    .append(click("click.join", "join " + soul.getGameProfile().getName())));
            each.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        if (all.isEmpty()) {
            soonest(level.getGameTime() + COUNT_TICKS);
            tell(soul, ChatFormatting.GRAY, "nobody");
        } else {
            soul.sendSystemMessage(words("called", CALL_TICKS / SECOND_TICKS).withStyle(ChatFormatting.GRAY).append(" ").append(click("click.go", "go")));
        }
    }

    /** Takes this one, whom nothing hinders, into the race this other one is in, if that has not begun; whether it did. */
    public static boolean join(ServerPlayer soul, ServerPlayer friend) {
        Race race = of(friend);
        if (race == null || race.running || race.racers.containsKey(soul.getUUID()) || race.racers.size() >= RaceTrack.MOST || !race.enter(soul)) {
            return false;
        }
        long now = race.level.getGameTime();
        race.awaited.remove(soul.getUUID());
        if (race.awaited.isEmpty()) {
            race.soonest(now + COUNT_TICKS);
        }
        // But once for each: nobody keeps the others waiting by going and coming again.
        if (race.came.add(soul.getUUID())) {
            race.latest(now + LATEST_TICKS);
        }
        race.all(each -> {
            if (each != soul) {
                tell(each, ChatFormatting.AQUA, "joined", soul.getDisplayName());
            }
        });
        return true;
    }

    /** Begins the race this one waits in without those who have not come; whether it was in one that waits. */
    public static boolean go(ServerPlayer soul) {
        Race race = of(soul);
        if (race == null || race.running) {
            return false;
        }
        race.awaited.clear();
        race.soonest(race.level.getGameTime() + LAST_SECONDS * SECOND_TICKS);
        return true;
    }

    /** Races once more on the same track, with those of the last race who want to as well; whether it may. */
    public static boolean again(ServerPlayer soul) {
        Race last = of(soul);
        if (last == null || !last.over() || !BleachConfig.get(BleachConfig.RACES)) {
            return false;
        }
        if (last.next != null && !last.next.running && RACES.contains(last.next) && last.next.racers.size() < RaceTrack.MOST) {
            last.next.latest(last.level.getGameTime() + LATEST_TICKS);
            return last.next.enter(soul);
        }
        Race next = new Race(last.level, last.track, last.racers.size() > 1);
        // Who is still there may come along; nobody else is called.
        next.goesAt = last.level.getGameTime() + (last.racers.size() > 1 ? 2 : 1) * COUNT_TICKS;
        next.hold();
        RACES.add(next);
        last.next = next;
        if (!next.enter(soul)) {
            RACES.remove(next);
            return false;
        }
        last.all(each -> each.sendSystemMessage(words("again", soul.getDisplayName()).withStyle(ChatFormatting.GOLD).append(" ").append(click("click.again", "again"))));
        return true;
    }

    private void soonest(long at) {
        goesAt = Math.min(goesAt, at);
    }

    private void latest(long at) {
        goesAt = Math.max(goesAt, at);
    }

    /** As a portal does, for a while: the whole track stays loaded, however far off it those who race are. */
    private void hold() {
        for (ChunkPos each : track.plan().chunks()) {
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, each, 1, each.getWorldPosition());
        }
    }

    /** Takes this one to the start, with all it has and is noted down, if it does not come from a race that is over. */
    private boolean enter(ServerPlayer soul) {
        Race before = of(soul);
        int start = starts++;
        Vec3 spot = track.start(start);
        Racer racer;
        if (before != null) {
            racer = new Racer(soul, before.racers.remove(soul.getUUID()).step, start, record(soul).best(track), spot);
            racers.put(soul.getUUID(), racer);
            set(soul, spot, track.yaw(0));
        } else {
            soul.closeContainer();
            racer = new Racer(soul, RaceStep.of(SoulLogic.get(soul)), start, record(soul).best(track), spot);
            Duel.noteDown(soul);
            racers.put(soul.getUUID(), racer);
            if (!Duel.bring(level, soul, spot, track.yaw(0), Race::plain)) {
                racers.remove(soul.getUUID());
                XcutionGame.leave(soul);
                Duel.putBack(soul);
                return false;
            }
            undress(soul);
        }
        modify(soul, true);
        soul.sendSystemMessage(words("begun", track.title(), track.length()).withStyle(ChatFormatting.GRAY));
        soul.sendSystemMessage(words("how", Component.keybind("key.bleach.flash_step").withStyle(ChatFormatting.YELLOW), racer.step.title()).withStyle(ChatFormatting.GRAY));
        return true;
    }

    /**
     * A soul like any other, in place of this one while it races: a living Human with no power and nothing learnt. It still knows where
     * its body lies and who is of its pack, as those go on without it meanwhile ({@link Duel#putBack}).
     */
    static SoulData plain(SoulData own) {
        SoulData plain = new SoulData();
        SoulLogic.initialize(plain);
        // Nobody asks it what blood it is of.
        plain.setQuincy(plain.quincy().withDecided(true));
        if (own.body().kind().isApart()) {
            plain.setBody(own.body());
        }
        plain.setHollow(plain.hollow().withPowers(plain.hollow().powers().withPack(own.hollow().powers().pack())));
        return plain;
    }

    /** Leaves it nothing but its clothes, for their looks: what is worn has no charm on it and does nothing. */
    static void undress(ServerPlayer soul) {
        Map<EquipmentSlot, ItemStack> worn = new LinkedHashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = soul.getItemBySlot(slot);
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !stack.isEmpty() && !(stack.getItem() instanceof ElytraItem)) {
                ItemStack look = stack.copyWithCount(1);
                look.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                look.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
                worn.put(slot, look);
            }
        }
        Duel.strip(soul);
        worn.forEach(soul::setItemSlot);
    }

    /** Holds it where it stands until the start, or lets it go. */
    static void modify(ServerPlayer soul, boolean stands) {
        for (AttributeInstance each : new AttributeInstance[] {soul.getAttribute(Attributes.MOVEMENT_SPEED), soul.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (each != null) {
                each.removeModifier(STANDS);
                if (stands) {
                    each.addTransientModifier(new AttributeModifier(STANDS, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            }
        }
    }

    /** Sets it down here, at rest, looking so. */
    static void set(ServerPlayer soul, Vec3 spot, float yaw) {
        soul.teleportTo(soul.serverLevel(), spot.x, spot.y, spot.z, yaw, 0.0F);
        soul.resetFallDistance();
        soul.connection.send(new ClientboundSetEntityMotionPacket(soul.getId(), Vec3.ZERO));
    }

    // ---- Its ticks ----

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        for (Race race : List.copyOf(RACES)) {
            race.tick();
        }
    }

    private void tick() {
        for (UUID each : List.copyOf(racers.keySet())) {
            ServerPlayer soul = player(each);
            if (soul == null || !XcutionGame.plays(soul) || soul.level() != level || !RaceTrack.isFar(soul.getZ())) {
                gone(each);
            }
        }
        if (racers.isEmpty()) {
            RACES.remove(this);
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
        if (!running) {
            count(now);
        } else {
            run(now);
        }
        for (Map.Entry<UUID, Racer> each : racers.entrySet()) {
            Racer racer = each.getValue();
            RaceView view = new RaceView(track, running, goesAt, racer.passed, racer.late ? 0 : racer.time, racer.place, racers.size(), racer.best, racer.readyAt, racer.step);
            if (!view.equals(racer.told)) {
                racer.told = view;
                BleachNetwork.sendRace(player(each.getKey()), view);
            }
        }
    }

    /** Looks through the next of its chunks that are there. */
    private void lay() {
        for (int tries = Math.min(unlaid.size(), LAID_A_TICK); tries > 0; tries--) {
            ChunkPos each = unlaid.poll();
            LevelChunk chunk = level.getChunkSource().getChunkNow(each.x, each.z);
            if (chunk == null) {
                unlaid.add(each);
            } else {
                track.plan().lay(level, chunk);
            }
        }
    }

    private void count(long now) {
        if (!unlaid.isEmpty()) {
            goesAt = Math.max(goesAt, now + LAST_SECONDS * SECOND_TICKS + 1);
        }
        for (Map.Entry<UUID, Racer> each : racers.entrySet()) {
            ServerPlayer soul = player(each.getKey());
            if (soul.position().distanceToSqr(track.start(each.getValue().start)) > 1.0) {
                set(soul, track.start(each.getValue().start), track.yaw(0));
            }
        }
        long to = goesAt - now;
        if (to <= 0) {
            running = true;
            goesAt = now;
            all(soul -> {
                modify(soul, false);
                XcutionGame.title(soul, words("go").withStyle(ChatFormatting.GREEN), Component.empty(), SECOND_TICKS / 2);
                soul.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 1.6F);
            });
        } else if (to % SECOND_TICKS == 0) {
            long seconds = to / SECOND_TICKS;
            all(soul -> {
                if (seconds <= LAST_SECONDS) {
                    XcutionGame.title(soul, Component.literal(String.valueOf(seconds)).withStyle(ChatFormatting.GOLD), words("hint", Component.keybind("key.bleach.flash_step")), SECOND_TICKS);
                    soul.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
                } else {
                    soul.displayClientMessage((racers.size() > 1 ? words("starts", seconds, racers.size()) : words("starts.alone", seconds)).withStyle(ChatFormatting.YELLOW), true);
                }
            });
        }
    }

    private void run(long now) {
        for (UUID each : List.copyOf(racers.keySet())) {
            ServerPlayer soul = player(each);
            Racer racer = racers.get(each);
            if (racer.wantsUntil >= now && now >= racer.readyAt) {
                step(soul, racer, now);
            }
            advance(soul, racer, soul.position(), now - goesAt);
            if (track.fell(racer.races() ? racer.passed : 0, soul.getY())) {
                back(soul, racer, now);
            }
        }
        if (over()) {
            if (now - overAt > AFTER_TICKS) {
                List.copyOf(racers.keySet()).forEach(each -> XcutionGame.leave(player(each)));
            }
            return;
        }
        if (now % PLACE_TICKS == 0) {
            places();
        }
        if (now - goesAt > MOST_TICKS || firstAt > 0 && now - firstAt > AFTER_FIRST_TICKS) {
            for (Map.Entry<UUID, Racer> each : racers.entrySet()) {
                if (each.getValue().races()) {
                    each.getValue().late = true;
                    XcutionGame.title(player(each.getKey()), words("late").withStyle(ChatFormatting.GOLD), words("late.under"), 3 * SECOND_TICKS);
                }
            }
        }
        if (racers.values().stream().noneMatch(Racer::races)) {
            finish(now);
        }
    }

    /** Goes along the way this one has come since it was last looked at, through every ring that is its next one. */
    private void advance(ServerPlayer soul, Racer racer, Vec3 to, double now) {
        Vec3 from = racer.at;
        double since = racer.since;
        racer.at = to;
        racer.since = now;
        while (racer.races()) {
            double share = track.next(racer.passed).crossed(from, to);
            if (share < 0.0) {
                return;
            }
            from = from.lerp(to, share);
            since = Mth.lerp(share, since, now);
            racer.passed++;
            if (racer.passed >= track.length()) {
                through(soul, racer, Math.max(1, (int) Math.round(since * 50.0)));
            } else {
                boolean lap = racer.passed % track.rings().size() == 0;
                soul.playNotifySound(lap ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, lap ? 1.5F : 0.8F + 0.7F * racer.passed / track.length());
                if (lap) {
                    soul.displayClientMessage(words("lap", racer.passed / track.rings().size() + 1, RaceTrack.LAPS, RaceRecord.read((int) Math.round(since * 50.0))).withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
    }

    /** It fell: it is back at the last ring it went through, at rest and, once it has looked about, with its step ready. */
    private void back(ServerPlayer soul, Racer racer, long now) {
        Vec3 over = racer.races() ? track.back(racer.passed) : track.start(racer.start);
        // On its feet, where the ground is uneven.
        Vec3 spot = over.add(Entity.collideBoundingBox(soul, new Vec3(0.0, -UNEVEN, 0.0), soul.getDimensions(soul.getPose()).makeBoundingBox(over), level, List.of()));
        set(soul, spot, racer.races() ? track.yaw(racer.passed) : track.yaw(0));
        racer.at = spot;
        racer.readyAt = now + CALM_TICKS;
        racer.wantsUntil = 0L;
        soul.playNotifySound(SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
        if (racer.races()) {
            soul.displayClientMessage(words("fell").withStyle(ChatFormatting.GRAY), true);
        }
    }

    private void places() {
        List<Map.Entry<UUID, Racer>> order = new ArrayList<>(racers.entrySet());
        order.sort(Comparator.comparingInt((Map.Entry<UUID, Racer> each) -> each.getValue().time < 0 ? Integer.MAX_VALUE : each.getValue().time)
                .thenComparingInt(each -> -each.getValue().passed)
                .thenComparingDouble(each -> each.getValue().at.distanceToSqr(track.next(each.getValue().passed).middle())));
        for (int i = 0; i < order.size(); i++) {
            order.get(i).getValue().place = i + 1;
        }
    }

    // ---- The step ----

    /** The step key of one that is where the races are: a step, if it races and may; whether it is there, and so steps no other way. */
    static boolean step(ServerPlayer soul, float forward, float left) {
        Race race = of(soul);
        if (race == null) {
            return Duel.isGuest(soul) && isThere(soul);
        }
        Racer racer = race.racers.get(soul.getUUID());
        long now = race.level.getGameTime();
        racer.forward = forward;
        racer.left = left;
        if (race.running && now >= racer.readyAt) {
            race.step(soul, racer, now);
        } else if (race.running && racer.readyAt - now <= EARLY_TICKS) {
            racer.wantsUntil = racer.readyAt;
        }
        return true;
    }

    private void step(ServerPlayer soul, Racer racer, long now) {
        racer.wantsUntil = 0L;
        boolean grounded = soul.onGround();
        Vec3 from = soul.position(), way = FlashStep.direction(soul.getYRot(), soul.getXRot(), racer.forward, racer.left, !grounded);
        FlashStep.DashPath path = FlashStep.sweep(level, soul, soul.getBoundingBox(), way, RaceStep.FAR, grounded);
        if (!FlashStep.reachable(from, path.end())) {
            FlashStep.refuse(soul, "message.bleach.flash_step.blocked");
            return;
        }
        racer.readyAt = now + RaceStep.WAIT;
        advance(soul, racer, from, racer.since);
        soul.teleportTo(path.end().x, path.end().y, path.end().z);
        soul.resetFallDistance();
        advance(soul, racer, path.end(), racer.since);
        // It runs on the way it stepped.
        Vec3 flat = way.multiply(1.0, 0.0, 1.0), on = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(ONWARD);
        soul.connection.send(new ClientboundSetEntityMotionPacket(soul.getId(), on.add(0.0, grounded && path.supported() ? 0.0 : way.y < 0.0 ? way.y * ONWARD : LIFT, 0.0)));
        racer.step.leaves(level, soul, from, path.end());
    }

    // ---- Its end ----

    /** This one is through the last ring, after so long. */
    private void through(ServerPlayer soul, Racer racer, int time) {
        racer.time = time;
        if (firstAt == 0L) {
            firstAt = level.getGameTime();
        }
        places();
        boolean best = racer.best < 0 || time < racer.best;
        soul.setData(SoulAttachments.RACES, record(soul).done(track, time));
        CompoundTag prize = Duel.prize(soul);
        prize.putInt(DONE, prize.getInt(DONE) + 1);
        if (racers.size() > 1) {
            prize.putBoolean(TOGETHER, true);
        }
        RaceMedal medal = RaceMedal.of(track, time), had = RaceMedal.of(track, racer.best);
        Component read = Component.literal(RaceRecord.read(time)).withStyle(ChatFormatting.GOLD);
        XcutionGame.title(soul, racers.size() > 1 ? words("place." + Math.min(racer.place, 4), racer.place) : words("done").withStyle(ChatFormatting.GREEN), best ? words("best", read) : read, 3 * SECOND_TICKS);
        soul.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        all(each -> {
            if (each != soul) {
                tell(each, ChatFormatting.AQUA, "in", soul.getDisplayName(), read);
            }
        });
        if (medal != null && (had == null || medal.worth() > had.worth())) {
            tell(soul, ChatFormatting.YELLOW, "medal", medal.title());
        }
        if (RaceScores.get(level.getServer()).enter(track, soul.getUUID(), racer.name, record(soul).best(track)) == 1) {
            tell(soul, ChatFormatting.GOLD, "fastest", track.title());
        }
        if (racers.size() == 1) {
            tell(soul, best ? ChatFormatting.GREEN : ChatFormatting.GRAY, racer.best < 0 ? "first_time" : best ? "new_best" : "not_best", read, RaceRecord.read(Math.abs(time - Math.max(0, racer.best))));
        } else if (racers.values().stream().anyMatch(Racer::races)) {
            tell(soul, ChatFormatting.GRAY, "wait");
        }
    }

    /** All are through, or out of time: how it went is told, and what one may do now. */
    private void finish(long now) {
        overAt = now;
        places();
        List<Racer> order = racers.values().stream().sorted(Comparator.comparingInt(racer -> racer.place)).toList();
        all(soul -> {
            if (order.size() > 1) {
                tell(soul, ChatFormatting.GOLD, "results", track.title());
                for (Racer racer : order) {
                    tell(soul, racer == racers.get(soul.getUUID()) ? ChatFormatting.WHITE : ChatFormatting.GRAY, "result", racer.place, racer.name, racer.late ? words("not_through") : RaceRecord.read(racer.time));
                }
            }
            soul.sendSystemMessage(click("click.again", "again").append(" ").append(click("click.home", "stop")));
        });
    }

    /** This one leaves the race it is in, if it is in one, and has what it is lent taken off. */
    static void leaves(ServerPlayer soul) {
        Race race = of(soul);
        if (race != null) {
            race.gone(soul.getUUID());
        }
    }

    private void gone(UUID each) {
        Racer racer = racers.remove(each);
        ServerPlayer soul = player(each);
        if (soul != null) {
            modify(soul, false);
            BleachNetwork.sendRace(soul, null);
        }
        awaited.remove(each);
        if (racer != null && !over()) {
            all(other -> tell(other, ChatFormatting.GRAY, "left", racer.name));
        }
        if (racers.isEmpty()) {
            RACES.remove(this);
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        RACES.clear();
        CALLED.clear();
    }

    // ---- What it gives ----

    /** Gives a player who is home again what it has learnt and won, and tells it all of that: what its races taught its feet, and once for each medal the prize of that. */
    static void pay(ServerPlayer soul, SoulData data, CompoundTag prize) {
        int done = prize.getInt(DONE);
        if (done <= 0) {
            return;
        }
        List<Component> gifts = new ArrayList<>();
        int lesson = done * BleachConfig.get(BleachConfig.RACE_LESSON_XP), worth = 0;
        if (lesson > 0) {
            gifts.add(Missions.reward("xp", lesson, Stat.HOHO.displayName()));
            SoulLogic.addStatXp(soul, data, Stat.HOHO, lesson);
        }
        RaceRecord record = record(soul);
        for (RaceTrack each : RaceTrack.values()) {
            worth += record.due(each).stream().mapToInt(RaceMedal::worth).sum();
        }
        soul.setData(SoulAttachments.RACES, record.paid());
        // A Hollow has no use for emeralds.
        if (worth > 0 && data.state() == SoulState.HOLLOW) {
            gifts.addAll(Missions.gifts(data, Mission.Side.HOLLOW, worth));
            Missions.gift(soul, data, Mission.Side.HOLLOW, worth);
        } else if (worth * BleachConfig.get(BleachConfig.RACE_PAY) > 0) {
            gifts.add(Missions.reward("pay", worth * BleachConfig.get(BleachConfig.RACE_PAY)));
            TownFavours.pay(soul, worth * BleachConfig.get(BleachConfig.RACE_PAY));
        }
        soul.giveExperiencePoints(worth * MEDAL_POINTS);
        if (!gifts.isEmpty()) {
            tell(soul, ChatFormatting.AQUA, "won", ComponentUtils.formatList(gifts, Component.literal(", ")));
        }
        Milestones.grant(soul, Milestones.RACE);
        SquadStars.earn(soul, done);
        if (prize.getBoolean(TOGETHER)) {
            Milestones.grant(soul, Milestones.RACE_FRIENDS);
        }
        long gold = Arrays.stream(RaceTrack.values()).filter(each -> record.medal(each) == RaceMedal.GOLD).count();
        if (gold > 0) {
            Milestones.grant(soul, Milestones.RACE_GOLD);
        }
        if (gold == RaceTrack.values().length) {
            Milestones.grant(soul, Milestones.RACE_GOLD_ALL);
        }
        SoulEvents.refresh(soul);
    }

    // ---- Words ----

    @Nullable
    private ServerPlayer player(UUID soul) {
        return level.getServer().getPlayerList().getPlayer(soul);
    }

    private void all(Consumer<ServerPlayer> what) {
        for (UUID each : List.copyOf(racers.keySet())) {
            ServerPlayer soul = player(each);
            if (soul != null) {
                what.accept(soul);
            }
        }
    }

    /** Words to click, which do as if this were typed after the races' command. */
    private static MutableComponent click(String words, String typed) {
        String command = "/" + RaceCommand.NAME + " " + typed;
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
