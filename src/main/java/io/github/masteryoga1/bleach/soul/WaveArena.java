package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.command.ArenaCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.apache.commons.lang3.ArrayUtils;

/**
 * The Hollow arena: a stage of Yukio's world ({@link GameStage#ARENAS}) where Hollows come in waves ({@link ArenaWaves}), each
 * harder than the last, and a player of any kind of soul, alone or with its team, sees how many it can beat. All who play are
 * whole and rested at first and mended a little after each wave. One who is brought down looks on from above, and is back for
 * the next wave if a friend beats this one; when nobody stands any more, the game is over.
 *
 * <p>It costs nothing: what a player has and is is noted down before it and put back after it, as for a {@link Duel}. What it
 * has won is kept with that note as each wave is beaten, and given to it once it is home ({@link #pay}), however it leaves.
 *
 * <p>The way home is {@link XcutionGame}'s, as are the rules of the world, and who may harm whom is asked of this by {@link Duel}.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class WaveArena {
    private static final String WORDS = "message.bleach.arena.";
    private static final int SECOND_TICKS = 20;
    /** The count before the first wave: longer with friends in the game, who may still come. */
    private static final int COUNT_SECONDS = 5, COUNT_FRIENDS_SECONDS = 15, LAST_SECONDS = 5;
    /** How far from who fights a tear opens, how far from the middle, how high, and how many come out of one. */
    private static final double TEAR_FROM = 7.0, TEAR_WITHIN = 17.0, TEAR_HIGH = 4.0;
    private static final int TEAR_TRIES = 12, OUT_OF_ONE = 3, TEAR_APART_TICKS = 10;
    /** How often the stage is held anew, well before a hold ends by itself. */
    private static final int HOLD_TICKS = 100;
    /** A foe that is not there so long after its tear opened never came, and is sent again. */
    private static final int LANDS_WITHIN_TICKS = GargantaRift.DROP_AGE + 100;
    /** After so long in a wave the last of it are seen through everything. */
    private static final int SHOWN_AFTER_TICKS = 45 * SECOND_TICKS, SHOWN_LEFT = 4;
    /** Who stays so high over the floor for so long draws those that fly, no more than so many in a wave. */
    private static final double ALOFT = 3.0;
    private static final int ALOFT_TICKS = 5 * SECOND_TICKS, FLIERS_MOST = 4;
    /** What a soul has back after a wave, of its health and reiryoku each, and of its health once it is up again. */
    private static final float MENDED = 0.35F, UP_AGAIN = 0.5F;
    /** How many seconds a foe may stand still, away from whom it is after, before it is brought elsewhere. */
    private static final int CAUGHT_LOOKS = 8;
    /** How much Hollow poison, of a hundred, leaves a Quincy after a wave: it would kill within three, however well they fight. */
    private static final float EASED = QuincyLogic.POISON_BLOCK;
    /** How many times as much a great one that falls gives back of a soul's reiryoku as another. */
    private static final int GREAT_GIVES = 4;
    /** How long nothing harms one that is up again. */
    private static final int UP_AGAIN_TICKS = 3 * SECOND_TICKS;
    /** What the note of a prize holds. */
    private static final String GROWTH = "growth", WAVES = "waves", BEST = "best", NEW = "new", XP = "xp", GREAT = "great";
    /** Those that go on now. Server thread only. */
    private static final List<WaveArena> GAMES = new ArrayList<>();

    /** One who plays. */
    private static final class Fighter {
        private final String name;
        /** The most reiryoku it has at home, by which its growth is measured. */
        private final float reiryoku;
        /** The last wave it has beaten in this game, 0 for none. */
        private int cleared;
        /** Whether it looks on until the next wave, and whether it has yet to be taken up there. */
        private boolean down, toSeat;
        /** Whether it stood when the wave began that is under way. */
        private boolean counts;
        private int aloft;

        private Fighter(ServerPlayer soul, float reiryoku) {
            name = soul.getGameProfile().getName();
            this.reiryoku = reiryoku;
        }
    }

    /** One that was sent, and the time by which it is there. */
    private record Sent(Hollow foe, long by) {
    }

    private final ServerLevel level;
    private final GameStage stage;
    private final Map<UUID, Fighter> fighters = new LinkedHashMap<>();
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final Deque<ArenaWaves.Foe> waiting = new ArrayDeque<>();
    private final List<Sent> sent = new ArrayList<>();
    /** The wave under way, or the next one while they rest. */
    private int wave;
    /** When the next wave comes, and since when this one has been under way; the other is 0. */
    private long comesAt, since;
    /** How many this wave has had in all, how many of them came for one who stayed up, and the most who played together. */
    private int all, fliers, together;

    private WaveArena(ServerLevel level, GameStage stage, int first) {
        this.level = level;
        this.stage = stage;
        wave = first;
        comesAt = level.getGameTime() + COUNT_SECONDS * SECOND_TICKS;
    }

    // ---- Who is in one ----

    /** The game this player is in, or null. Server side; a client knows of none. */
    @Nullable
    public static WaveArena of(@Nullable Entity soul) {
        return soul instanceof ServerPlayer && !GAMES.isEmpty() ? by(soul.getUUID()) : null;
    }

    @Nullable
    private static WaveArena by(@Nullable UUID soul) {
        return soul == null ? null : GAMES.stream().filter(game -> game.fighters.containsKey(soul)).findFirst().orElse(null);
    }

    /** The game this foe came for, or null for one of none, or of one that is over. */
    @Nullable
    private static WaveArena against(@Nullable Entity foe) {
        return !(foe instanceof Hollow hollow) || hollow.arenaFoe() == null ? null
                : GAMES.stream().filter(game -> game.sent.stream().anyMatch(each -> each.foe == hollow)).findFirst().orElse(null);
    }

    /** Whether this soul fights in this game now: it is not down. */
    private boolean stands(@Nullable UUID soul) {
        Fighter fighter = soul == null ? null : fighters.get(soul);
        return fighter != null && !fighter.down;
    }

    /** Whether this foe of the arena goes after this creature: any soul that stands there. */
    static boolean hunts(Hollow foe, LivingEntity target) {
        WaveArena game = target instanceof ServerPlayer soul && XcutionGame.plays(soul) ? against(foe) : null;
        return game != null && game.stands(target.getUUID());
    }

    /**
     * What a blow by this one, or by nobody, on a player in a game is multiplied by; 0 for one that does nothing: only what came
     * for it harms it, or a fall and the like, and nothing at all while it is down.
     */
    static float harm(ServerPlayer struck, @Nullable Entity by) {
        WaveArena game = of(struck);
        return game == null || !game.stands(struck.getUUID()) ? 0.0F : by == null || by == struck ? 1.0F
                : against(by) == game && by instanceof Hollow foe && foe.arenaFoe() != null ? foe.arenaFoe().harm() : 0.0F;
    }

    /** Whether a player stands on this stage, in it or over it, or is to. */
    static boolean taken(ServerLevel level, GameStage stage) {
        return GAMES.stream().anyMatch(game -> game.stage == stage)
                || level.players().stream().anyMatch(soul -> !soul.isSpectator() && (stage.room().contains(soul.position()) || stage.gallery().contains(soul.position())));
    }

    public int wave() {
        return wave;
    }

    /** Whether a wave is under way, and not a rest. */
    public boolean fights() {
        return since > 0;
    }

    public GameStage stage() {
        return stage;
    }

    /** How many of this wave are not beaten yet, those that have still to come too. */
    public int left() {
        return waiting.size() + sent.size();
    }

    /** Those of this wave that are there. */
    public List<Hollow> foes() {
        return sent.stream().map(Sent::foe).filter(foe -> foe.isAlive() && foe.isAddedToLevel()).toList();
    }

    /** Whether this player looks on until the next wave. */
    public boolean isDown(ServerPlayer soul) {
        return fighters.containsKey(soul.getUUID()) && !stands(soul.getUUID());
    }

    // ---- In ----

    /** Why this player may begin no game now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(ServerPlayer soul) {
        return !BleachConfig.get(BleachConfig.ARENA) ? "off"
                : soul.level().getDifficulty() == Difficulty.PEACEFUL ? "peaceful"
                : !SoulLogic.hasSoul(soul) || !SoulLogic.isAware(SoulLogic.get(soul)) ? "blind" : Duel.hindrance(soul);
    }

    public static ArenaRecord record(Player soul) {
        return soul.getData(SoulAttachments.ARENA);
    }

    /** The stage the next one is played on, or null while there is none. */
    @Nullable
    static GameStage free(@Nullable ServerLevel level) {
        return level == null ? null : GameStage.ARENAS.stream().filter(each -> !taken(level, each)).findFirst().orElse(null);
    }

    /** Begins a game for this one, whom nothing hinders ({@link #refusal}), with this wave; false if no stage has room for it, and it is as it was. */
    public static boolean begin(ServerPlayer soul, int first) {
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        GameStage stage = free(level);
        if (stage == null) {
            return false;
        }
        hold(level, stage);
        stage.load(level);
        WaveArena game = new WaveArena(level, stage, Math.max(1, first));
        GAMES.add(game);
        if (!game.enter(soul)) {
            GAMES.remove(game);
            return false;
        }
        List<ServerPlayer> mates = Friends.mates(soul).stream().filter(mate -> of(mate) == null).toList();
        if (!mates.isEmpty()) {
            game.comesAt = level.getGameTime() + COUNT_FRIENDS_SECONDS * SECOND_TICKS;
            mates.forEach(mate -> mate.sendSystemMessage(words("calls", soul.getDisplayName()).withStyle(ChatFormatting.GOLD).append(" ").append(joins(soul))));
            tell(soul, ChatFormatting.GRAY, "called");
        }
        return true;
    }

    /** Takes this one, whom nothing hinders, into the game its friend is in: at once while they rest, or to look on until the wave is over. */
    public static boolean join(ServerPlayer soul, ServerPlayer friend) {
        WaveArena game = of(friend);
        if (game == null || !game.enter(soul)) {
            return false;
        }
        game.all(mate -> mate != soul, mate -> tell(mate, ChatFormatting.AQUA, "joined", soul.getDisplayName()));
        return true;
    }

    /** As a portal does, for a while: the whole stage moves, for whoever has yet to come and however little moves about each player here. */
    private static void hold(ServerLevel level, GameStage stage) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(stage.middle()), 4, stage.middle());
    }

    private boolean enter(ServerPlayer soul) {
        Vec3 spot = fights() ? stage.seat() : place(soul);
        if (spot == null) {
            return false;
        }
        soul.closeContainer();
        Duel.noteDown(soul);
        Fighter fighter = new Fighter(soul, SoulLogic.get(soul).maxReiryoku());
        fighter.down = fights();
        // From here on nobody else harms it.
        fighters.put(soul.getUUID(), fighter);
        if (!Duel.bring(level, soul, spot, 180.0F)) {
            fighters.remove(soul.getUUID());
            XcutionGame.leave(soul);
            Duel.putBack(soul);
            return false;
        }
        together = Math.max(together, fighters.size());
        bar.addPlayer(soul);
        tell(soul, ChatFormatting.GRAY, "begun");
        if (fighter.down) {
            tell(soul, ChatFormatting.GRAY, "look_on");
        }
        return true;
    }

    /** Where this one stands on the floor, each at a place of its own about the middle, or null if it has no room. */
    @Nullable
    private Vec3 place(ServerPlayer soul) {
        int own = List.copyOf(fighters.keySet()).indexOf(soul.getUUID()), at = own < 0 ? fighters.size() : own;
        double angle = at * 2.4, out = at == 0 ? 0.0 : 3.0 + at * 0.25;
        return SafeLanding.landingSpot(soul, level, floor().add(Math.sin(angle) * out, 0.0, Math.cos(angle) * out));
    }

    /** The middle of its floor. */
    private Vec3 floor() {
        return Vec3.atBottomCenterOf(stage.middle().above());
    }

    // ---- Its ticks ----

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        for (WaveArena game : List.copyOf(GAMES)) {
            game.tick();
        }
    }

    private void tick() {
        for (UUID each : List.copyOf(fighters.keySet())) {
            ServerPlayer soul = player(each);
            if (soul == null || !isHere(soul)) {
                gone(each);
            } else if (fighters.get(each).toSeat) {
                seat(soul, fighters.get(each));
            }
        }
        if (!GAMES.contains(this)) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL || fighters.values().stream().allMatch(fighter -> fighter.down)) {
            finish("over");
            return;
        }
        long now = level.getGameTime();
        if (now % HOLD_TICKS == 0) {
            hold(level, stage);
        }
        if (!fights()) {
            rest(now);
            return;
        }
        if (now - since > BleachConfig.get(BleachConfig.ARENA_WAVE_SECONDS) * (long) SECOND_TICKS) {
            finish("late");
            return;
        }
        for (Sent each : List.copyOf(sent)) {
            ArenaWaves.Foe foe = each.foe.arenaFoe();
            if (!each.foe.isAlive() || each.foe.isRemoved()) {
                sent.remove(each);
                fallen(foe.great());
            } else if (now > each.by && !each.foe.isAddedToLevel()) {
                sent.remove(each);
                waiting.add(foe);
            }
        }
        if (!waiting.isEmpty() && now % SECOND_TICKS == 0) {
            send(now);
        }
        if (left() == 0) {
            cleared();
            return;
        }
        if (now % SECOND_TICKS == 0) {
            herd(now);
        }
        aloft();
        bar.setName(Component.translatable("bossbar.bleach.arena", wave, left()));
        bar.setProgress(Mth.clamp((float) left() / Math.max(1, all), 0.0F, 1.0F));
    }

    /** While they rest: the count, and at its end the wave. */
    private void rest(long now) {
        if (!level.isPositionEntityTicking(stage.middle())) {
            comesAt = Math.max(comesAt, now + COUNT_SECONDS * SECOND_TICKS);
            return;
        }
        long to = comesAt - now, seconds = to / SECOND_TICKS;
        if (to <= 0) {
            start(now);
            return;
        }
        bar.setName(Component.translatable("bossbar.bleach.arena.rest", wave, seconds + 1));
        bar.setProgress(1.0F);
        if (to % SECOND_TICKS == 0 && seconds <= LAST_SECONDS) {
            announce(Component.literal(String.valueOf(seconds)).withStyle(ChatFormatting.GOLD), words(ArenaWaves.isGreat(wave) ? "ready.great" : "ready", wave), SECOND_TICKS,
                    SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F);
        }
    }

    private void start(long now) {
        since = now;
        fliers = 0;
        int souls = 0;
        for (Map.Entry<UUID, Fighter> each : fighters.entrySet()) {
            each.getValue().counts = !each.getValue().down;
            souls += each.getValue().down ? 0 : 1;
        }
        waiting.addAll(ArenaWaves.wave(wave, souls, level.getRandom()));
        all = waiting.size();
        boolean great = ArenaWaves.isGreat(wave);
        bar.setColor(great ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        announce(words("wave", wave).withStyle(great ? ChatFormatting.DARK_PURPLE : ChatFormatting.RED), great ? words("great") : Component.empty(), 2 * SECOND_TICKS,
                great ? SoundEvents.WARDEN_EMERGE : SoundEvents.RAID_HORN.value(), great ? 1.4F : 1.0F);
        send(now);
    }

    /** Lets as many come as there is room for beside those that are there, out of tears not too near anybody. */
    private void send(long now) {
        int souls = (int) fighters.values().stream().filter(fighter -> !fighter.down).count(), room = ArenaWaves.atOnce(souls) - sent.size();
        // Not each by itself, but for the last of them and the great ones.
        for (int tears = 0; room > 0 && !waiting.isEmpty(); tears++) {
            List<Hollow> out = new ArrayList<>();
            float size = GargantaEvents.riftSize(waiting.peek().kind());
            do {
                ArenaWaves.Foe foe = waiting.poll();
                Hollow hollow = ModEntities.hollowType(foe.kind()).create(level);
                if (hollow != null) {
                    hollow.makeArenaFoe(foe);
                    out.add(hollow);
                }
                room--;
                if (foe.great()) {
                    break;
                }
            } while (room > 0 && out.size() < OUT_OF_ONE && !waiting.isEmpty());
            long opens = now + (long) tears * TEAR_APART_TICKS;
            GargantaRift rift = GargantaRift.arrival(level, tearSpot().add(0.0, TEAR_HIGH, 0.0), opens, List.of(), anyone(), size).carrying(out);
            rift.setQuiet(true);
            if (level.addFreshEntity(rift)) {
                out.forEach(hollow -> sent.add(new Sent(hollow, opens + LANDS_WITHIN_TICKS)));
            }
        }
    }

    /** A place on the floor for a tear, far enough from everybody if there is one, and clear of the pillars. */
    private Vec3 tearSpot() {
        RandomSource random = level.getRandom();
        Vec3 best = floor();
        double far = -1.0;
        for (int each = 0; each < TEAR_TRIES && far < TEAR_FROM * TEAR_FROM; each++) {
            double angle = random.nextDouble() * Mth.TWO_PI, out = TEAR_WITHIN * Math.sqrt(random.nextDouble()), x = Math.sin(angle) * out, z = Math.cos(angle) * out;
            if (Math.abs(Math.abs(x) - 12.0) < 4.0 && Math.abs(Math.abs(z) - 12.0) < 4.0) {
                continue;
            }
            Vec3 at = floor().add(x, 0.0, z);
            double near = standing().stream().mapToDouble(soul -> soul.position().multiply(1.0, 0.0, 1.0).distanceToSqr(at.multiply(1.0, 0.0, 1.0))).min().orElse(0.0);
            if (near > far) {
                far = near;
                best = at;
            }
        }
        return best;
    }

    /** Each second: whoever has nobody to go after is given the nearest, whoever got out or is caught somewhere is brought back, and the last of a long wave shine. */
    private void herd(long now) {
        boolean show = now - since > SHOWN_AFTER_TICKS && left() <= SHOWN_LEFT;
        for (Hollow foe : foes()) {
            if (!stage.room().contains(foe.position()) || foe.standsCaught(CAUGHT_LOOKS)) {
                Vec3 back = tearSpot();
                foe.moveTo(back.x, back.y, back.z);
            }
            if (foe.getTarget() == null || !foe.canAttack(foe.getTarget())) {
                standing().stream().min(Comparator.comparingDouble(foe::distanceToSqr)).filter(foe::canAttack).ifPresent(foe::setTarget);
            }
            if (show) {
                foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 3 * SECOND_TICKS, 0, false, false));
            }
        }
    }

    /** Who stays out of reach over the floor has those come that fly. */
    private void aloft() {
        for (ServerPlayer soul : standing()) {
            Fighter fighter = fighters.get(soul.getUUID());
            fighter.aloft = soul.getY() > floor().y + ALOFT ? fighter.aloft + 1 : 0;
            if (fighter.aloft >= ALOFT_TICKS && fliers < FLIERS_MOST) {
                fighter.aloft = 0;
                fliers++;
                all++;
                waiting.addFirst(ArenaWaves.flier(wave));
            }
        }
    }

    /** One of them has fallen: all who stand have some of their reiryoku back for it, so that whoever fights on with its powers may go on using them. */
    private void fallen(boolean great) {
        double share = BleachConfig.get(BleachConfig.ARENA_REIRYOKU_BACK) * (great ? GREAT_GIVES : 1);
        for (ServerPlayer soul : standing()) {
            regain(soul, share);
        }
    }

    private static void regain(ServerPlayer soul, double share) {
        SoulData data = SoulLogic.get(soul);
        data.setReiryoku((float) Math.min(data.maxReiryoku(), data.reiryoku() + data.maxReiryoku() * share));
    }

    // ---- A wave is beaten ----

    private void cleared() {
        int beaten = wave++;
        long now = level.getGameTime();
        since = 0;
        comesAt = now + BleachConfig.get(BleachConfig.ARENA_REST_SECONDS) * (long) SECOND_TICKS;
        bar.setColor(BossEvent.BossBarColor.GREEN);
        for (Map.Entry<UUID, Fighter> each : fighters.entrySet()) {
            ServerPlayer soul = player(each.getKey());
            Fighter fighter = each.getValue();
            if (soul == null) {
                continue;
            }
            if (fighter.counts) {
                fighter.cleared = beaten;
                note(soul, fighter, beaten);
            }
            if (fighter.down) {
                rise(soul, fighter);
            }
            soul.heal(soul.getMaxHealth() * MENDED);
            regain(soul, MENDED);
            QuincyLogic.cure(SoulLogic.get(soul), EASED);
            soul.getFoodData().setFoodLevel(20);
            soul.clearFire();
        }
        announce(words("cleared", beaten).withStyle(ChatFormatting.GREEN), words("cleared.under"), 2 * SECOND_TICKS, SoundEvents.PLAYER_LEVELUP, 1.2F);
    }

    /** Notes down what a wave it has beaten is worth to this one, which it is given at home. */
    private void note(ServerPlayer soul, Fighter fighter, int beaten) {
        boolean friends = fighters.values().stream().filter(each -> each.counts).count() > 1;
        ArenaRecord before = record(soul), after = before.withBeaten(beaten, friends);
        CompoundTag prize = Duel.prize(soul);
        prize.putDouble(GROWTH, prize.getDouble(GROWTH) + ArenaWaves.worth(beaten, fighter.reiryoku));
        prize.putInt(XP, prize.getInt(XP) + ArenaWaves.experience(beaten));
        prize.putInt(WAVES, prize.getInt(WAVES) + 1);
        prize.putInt(BEST, beaten);
        if (ArenaWaves.isGreat(beaten)) {
            prize.putIntArray(GREAT, ArrayUtils.add(prize.getIntArray(GREAT), beaten));
        }
        if (after.best() > before.best()) {
            prize.putBoolean(NEW, true);
        }
        soul.setData(SoulAttachments.ARENA, after);
        Milestones.grant(soul, Milestones.ARENA);
        if (friends) {
            Milestones.grant(soul, Milestones.ARENA_FRIENDS);
        }
    }

    // ---- Down, and up again ----

    /** This one would have died: it is down until the wave is beaten; whether it was in a game. */
    static boolean fell(ServerPlayer soul) {
        WaveArena game = of(soul);
        Fighter fighter = game == null ? null : game.fighters.get(soul.getUUID());
        if (fighter != null && !fighter.down) {
            // It is taken up in the next tick, not in the middle of the blow.
            fighter.down = fighter.toSeat = true;
        }
        return game != null;
    }

    private void seat(ServerPlayer soul, Fighter fighter) {
        fighter.toSeat = false;
        SoulData data = SoulLogic.get(soul);
        Duel.calm(soul, data, level.getGameTime());
        soul.removeAllEffects();
        soul.clearFire();
        soul.setHealth(soul.getMaxHealth());
        if (standing().isEmpty()) {
            // The game is over, and is as well read down here.
            return;
        }
        Vec3 seat = stage.seat();
        soul.stopRiding();
        soul.teleportTo(level, seat.x, seat.y, seat.z, soul.getYRot(), 60.0F);
        soul.resetFallDistance();
        soul.setDeltaMovement(Vec3.ZERO);
        XcutionGame.title(soul, words("down").withStyle(ChatFormatting.RED), words("down.under"));
        all(mate -> mate != soul, mate -> tell(mate, ChatFormatting.YELLOW, "down.mate", soul.getDisplayName()));
    }

    private void rise(ServerPlayer soul, Fighter fighter) {
        fighter.down = fighter.toSeat = false;
        Vec3 place = place(soul), at = place == null ? floor() : place;
        soul.teleportTo(level, at.x, at.y, at.z, soul.getYRot(), 0.0F);
        soul.resetFallDistance();
        soul.setHealth(Math.max(1.0F, soul.getMaxHealth() * UP_AGAIN));
        soul.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, UP_AGAIN_TICKS, 4, false, false));
        tell(soul, ChatFormatting.GREEN, "up");
    }

    // ---- Its end ----

    /** This one gives up, leaves the game or is somewhere else; whether it was in one. It is let go by who asks, or as any that plays no more. */
    public static boolean leaves(ServerPlayer soul) {
        WaveArena game = of(soul);
        if (game != null) {
            game.gone(soul.getUUID());
        }
        return game != null;
    }

    private void gone(UUID each) {
        ServerPlayer soul = player(each);
        if (fighters.size() == 1) {
            finish("left");
            return;
        }
        Fighter fighter = fighters.remove(each);
        if (soul != null) {
            bar.removePlayer(soul);
            soul.setData(SoulAttachments.ARENA, record(soul).withGame());
            XcutionGame.sendHome(soul);
        }
        all(mate -> true, mate -> tell(mate, ChatFormatting.YELLOW, "left.mate", fighter.name));
    }

    /** Ends it, once: all who are still in it read how far they came, and are let go. */
    private void finish(String how) {
        if (!GAMES.remove(this)) {
            return;
        }
        bar.removeAllPlayers();
        stage.clear(level);
        int beaten = fighters.values().stream().mapToInt(fighter -> fighter.cleared).max().orElse(0);
        List<UUID> souls = new ArrayList<>();
        List<String> names = new ArrayList<>();
        fighters.forEach((id, fighter) -> {
            if (fighter.cleared == beaten) {
                souls.add(id);
                names.add(fighter.name);
            }
        });
        int place = ArenaScores.get(level.getServer()).enter(souls, names, beaten);
        fighters.forEach((id, fighter) -> {
            ServerPlayer soul = player(id);
            if (soul == null) {
                return;
            }
            soul.setData(SoulAttachments.ARENA, record(soul).withGame());
            XcutionGame.title(soul, words(how).withStyle(ChatFormatting.GOLD), fighter.cleared > 0 ? words("got", fighter.cleared) : words("got.none"));
            soul.playNotifySound(fighter.cleared > 0 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            if (place > 0 && fighter.cleared == beaten) {
                tell(soul, ChatFormatting.LIGHT_PURPLE, "listed", place);
            }
            XcutionGame.sendHome(soul);
        });
    }

    /** Gives a player who is home again what it has won, and tells it all of that. */
    static void pay(ServerPlayer soul, SoulData data, CompoundTag prize) {
        int waves = prize.getInt(WAVES), best = prize.getInt(BEST);
        if (waves <= 0) {
            return;
        }
        tell(soul, ChatFormatting.GOLD, prize.getBoolean(NEW) ? "score.new" : "score", best, record(soul).best());
        List<Component> gifts = new ArrayList<>();
        float before = data.maxReiryoku();
        SoulLogic.grow(data, prize.getDouble(GROWTH));
        int grown = Math.round(data.maxReiryoku() - before), emeralds = data.state() == SoulState.HOLLOW ? 0 : (int) (waves * BleachConfig.get(BleachConfig.ARENA_PAY)), worth = waves / ArenaWaves.GREAT_EVERY;
        if (grown > 0) {
            gifts.add(Missions.reward("growth", grown));
        }
        if (emeralds > 0) {
            gifts.add(Missions.reward("pay", emeralds));
            TownFavours.pay(soul, emeralds);
        }
        List<Mission.Side> sides = Mission.Side.of(data);
        if (worth > 0 && !sides.isEmpty()) {
            gifts.addAll(Missions.gifts(data, sides.getFirst(), worth));
            Missions.gift(soul, data, sides.getFirst(), worth);
        }
        soul.giveExperiencePoints(prize.getInt(XP));
        if (!gifts.isEmpty()) {
            tell(soul, ChatFormatting.AQUA, "won", ComponentUtils.formatList(gifts, Component.literal(", ")));
        }
        SquadStars.earn(soul, worth);
        List<Integer> great = Arrays.stream(prize.getIntArray(GREAT)).boxed().toList();
        // Only now, as each has a trophy to it, which what it carries in there would not keep; and for the great ones alone, or a friend's late game would give all of them for one wave.
        for (int each = 0; each < Milestones.ARENA_TENS.size() && !great.isEmpty() && great.getLast() >= (each + 1) * ArenaWaves.STEP; each++) {
            Milestones.grant(soul, Milestones.ARENA_TENS.get(each));
        }
        Missions.deeds(soul, Mission.Deed.ARENA, waves);
        treasure(soul, great);
        ShareEvents.heed(soul, data);
        Milestones.check(soul, data);
        SoulEvents.refresh(soul);
    }

    /** What lay ready for those of these great waves that it had not beaten before. */
    private static void treasure(ServerPlayer soul, List<Integer> beaten) {
        ArenaRecord record = record(soul);
        List<Integer> fresh = beaten.stream().filter(wave -> !record.prized().contains(wave)).toList();
        List<ItemStack> found = fresh.stream().flatMap(wave -> ArenaWaves.treasure(wave).stream()).toList();
        if (found.isEmpty()) {
            return;
        }
        soul.setData(SoulAttachments.ARENA, record.withPrized(fresh));
        tell(soul, ChatFormatting.LIGHT_PURPLE, "treasure", fresh.getLast(), ComponentUtils.formatList(found, stack -> Component.literal(stack.getCount() + " ").append(stack.getHoverName())));
        found.forEach(stack -> ItemHandlerHelper.giveItemToPlayer(soul, stack));
        soul.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    // ---- Who is there ----

    /** Whether this one is still on the stage or over it, and itself. */
    private boolean isHere(ServerPlayer soul) {
        return XcutionGame.plays(soul) && soul.level() == level && !VisoredLogic.takenOver(SoulLogic.get(soul))
                && (stage.room().inflate(1.0).contains(soul.position()) || stage.gallery().inflate(1.0).contains(soul.position()));
    }

    @Nullable
    private ServerPlayer player(UUID soul) {
        return level.getServer().getPlayerList().getPlayer(soul);
    }

    private List<ServerPlayer> standing() {
        List<ServerPlayer> standing = new ArrayList<>();
        fighters.forEach((id, fighter) -> {
            ServerPlayer soul = fighter.down ? null : player(id);
            if (soul != null) {
                standing.add(soul);
            }
        });
        return standing;
    }

    @Nullable
    private ServerPlayer anyone() {
        List<ServerPlayer> standing = standing();
        return standing.isEmpty() ? null : standing.get(level.getRandom().nextInt(standing.size()));
    }

    /** Makes the next wave of this one's game this one, whatever is under way: for the command. */
    public static boolean skipTo(ServerPlayer soul, int wave) {
        WaveArena game = of(soul);
        if (game == null) {
            return false;
        }
        game.stage.clear(game.level);
        game.waiting.clear();
        game.sent.clear();
        game.since = 0;
        game.wave = Math.max(1, wave);
        game.comesAt = game.level.getGameTime() + COUNT_SECONDS * SECOND_TICKS;
        return true;
    }

    // ---- Events ----

    /** Only those who stand there harm what comes for them, themselves or through what is theirs. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onFoeHurt(LivingIncomingDamageEvent event) {
        Entity by = event.getSource().getEntity();
        if (by != null && event.getEntity() instanceof Hollow foe && foe.arenaFoe() != null) {
            WaveArena game = against(foe);
            if (game == null || !game.stands(Friends.soulOf(by))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        GAMES.clear();
    }

    // ---- Words ----

    private void all(Predicate<ServerPlayer> who, Consumer<ServerPlayer> what) {
        for (UUID each : List.copyOf(fighters.keySet())) {
            ServerPlayer soul = player(each);
            if (soul != null && who.test(soul)) {
                what.accept(soul);
            }
        }
    }

    private void announce(Component title, Component under, int ticks, SoundEvent sound, float pitch) {
        all(soul -> true, soul -> {
            XcutionGame.title(soul, title, under, ticks);
            soul.playNotifySound(sound, SoundSource.PLAYERS, 0.8F, pitch);
        });
    }

    /** The words to click that take a friend into this one's game. */
    private static Component joins(ServerPlayer soul) {
        String typed = "/" + ArenaCommand.NAME + " join " + soul.getGameProfile().getName();
        return ComponentUtils.wrapInSquareBrackets(words("click.join", soul.getDisplayName())).withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, typed))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", typed))));
    }

    private static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    private static void tell(ServerPlayer soul, ChatFormatting colour, String last, Object... about) {
        soul.sendSystemMessage(words(last, about).withStyle(colour));
    }
}
