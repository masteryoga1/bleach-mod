package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.command.MissionsCommand;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.Menos;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.guide.GuideBook;
import io.github.masteryoga1.bleach.soul.Mission.Brings;
import io.github.masteryoga1.bleach.soul.Mission.Deed;
import io.github.masteryoga1.bleach.soul.Mission.Side;
import io.github.masteryoga1.bleach.soul.MissionRecord.Offer;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.VisoredWarehouse;
import io.github.masteryoga1.bleach.world.XcutionHouse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The missions of every soul with a power of its own, but for a Shinigami, whom its division gives orders ({@link Orders}).
 * There are {@code [missions] a_day} on its board each day, and it starts one of them at a time: only that one counts, and
 * only that one brings its foes near ({@link #call}). It may turn to another whenever it likes, and what it did of the first
 * is kept. Nothing fails one, and none runs out of time but those it never started, which are gone in the morning.
 *
 * <p>All is in {@link MissionRecord}, so it outlives death and log-out. A board is first made as it is first looked at.
 * While the soul's body is not its own, or in a practice duel, nothing counts.
 */
public final class Missions {
    /** Ticks between two looks at the board and what the one under way calls, and where in that cycle, as an order's. */
    private static final int LOOK_TICKS = 200, LOOK_OFFSET = 50, LACK_TICKS = 1_200;
    /** The hardest there are ({@link Mission#worth}), of which a board has one at most while there is anything else. */
    private static final int HARDEST = 3;
    /** How many times a mission of worth 1's growth a whole board done brings on top. */
    private static final int WHOLE_BOARD = 2;
    /** How many make a soul a master of them. */
    public static final int MASTERED = 25;
    /** What a side's own gift is, for each of a mission's worth. */
    private static final int SOULS = 2, SATIETY = 15, TRAINING = 15, FOUGHT_SECONDS = 30, CONTROL_XP = 20;

    private Missions() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Missions::onPlayerTickPre);
    }

    /** As {@link Orders} looks, and not on the game-test server either: a test looks for itself. */
    private static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player.server instanceof GameTestServer) && SoulLogic.hasSoul(player)
                && (player.tickCount + player.getId()) % LOOK_TICKS == LOOK_OFFSET) {
            SoulData data = SoulLogic.get(player);
            wake(player, data, day(player));
            call(player, data, player.level().getGameTime(), player.level().isNight());
        }
    }

    // ---- The board ----

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.MISSIONS) && BleachConfig.get(BleachConfig.MISSIONS_A_DAY) > 0;
    }

    /** The day it is, as for a lesson: a new one comes each morning, or every 20 minutes of play. */
    public static long day(Player player) {
        return KidoLogic.lessonDay(player.level().getGameTime(), player.level().getDayTime());
    }

    public static MissionRecord record(Player player) {
        return player.getData(SoulAttachments.MISSIONS);
    }

    /** Why this soul has no board, as the last part of the words for it, or null if it has one. */
    @Nullable
    public static String refusal(Player player, SoulData data) {
        return !enabled() ? "off" : !Side.of(data).isEmpty() ? null : data.state() != SoulState.SHINIGAMI ? "no_power"
                : !Gotei.enabled() ? "off" : Gotei.division(data) != null ? "orders" : "no_division";
    }

    /** This soul's board as it is today, made anew or put right first if it has to be. */
    public static MissionRecord board(ServerPlayer player, SoulData data) {
        return board(player, data, day(player));
    }

    /**
     * The same on this day. In the morning all goes but the one under way. On the same day only what the soul can do no more
     * goes, because it is another kind of soul now; what it has finished stays there, ticked off. The gaps are filled.
     */
    public static MissionRecord board(ServerPlayer player, SoulData data, long day) {
        MissionRecord record = record(player);
        if (refusal(player, data) != null) {
            return record;
        }
        boolean morning = record.day() != day;
        Mission running = record.onIt();
        List<Offer> offers = new ArrayList<>(record.offers());
        offers.removeIf(offer -> {
            Mission mission = offer.what();
            boolean fits = mission != null && mission.sideOf(data) != null;
            return morning ? !fits || mission != running : !fits && (mission == null || !offer.finished());
        });
        int many = BleachConfig.get(BleachConfig.MISSIONS_A_DAY);
        if (offers.size() < many) {
            fill(offers, many, open(player, data), morning ? record.offers() : List.of(), player);
        }
        MissionRecord now = record.withOffers(day, offers);
        if (!now.equals(record)) {
            player.setData(SoulAttachments.MISSIONS, now);
        }
        return now;
    }

    /**
     * Adds missions to these until there are so many, or no more kinds: an easy one if there is none yet, one of the hardest
     * at most, and none that was finished the day before, as long as there are others.
     */
    private static void fill(List<Offer> offers, int many, List<Mission> kinds, List<Offer> before, Player player) {
        List<Mission> left = new ArrayList<>(kinds);
        offers.forEach(offer -> left.remove(offer.what()));
        while (offers.size() < many && !left.isEmpty()) {
            List<Mission> on = offers.stream().map(Offer::what).toList();
            List<Mission> pick = left;
            pick = orAll(pick, mission -> before.stream().noneMatch(old -> old.finished() && old.what() == mission));
            if (on.stream().noneMatch(mission -> mission.worth() == 1)) {
                pick = orAll(pick, mission -> mission.worth() == 1);
            } else if (on.stream().anyMatch(mission -> mission.worth() == HARDEST)) {
                pick = orAll(pick, mission -> mission.worth() < HARDEST);
            }
            Mission next = pick.get(player.getRandom().nextInt(pick.size()));
            left.remove(next);
            offers.add(Offer.of(next));
        }
        offers.sort(Comparator.comparingInt(offer -> offer.what().worth()));
    }

    /** Those of them that are so, or all if none is. */
    private static List<Mission> orAll(List<Mission> from, Predicate<Mission> so) {
        List<Mission> some = from.stream().filter(so).toList();
        return some.isEmpty() ? from : some;
    }

    /** The missions that this soul could be given now: those for its kind and its strength that this world lets be done. */
    public static List<Mission> open(ServerPlayer player, SoulData data) {
        return Stream.of(Mission.values()).filter(mission -> mission.sideOf(data) != null && data.maxReiryoku() >= mission.from()
                && canBeDone(mission, player, data)).toList();
    }

    private static boolean canBeDone(Mission mission, ServerPlayer player, SoulData data) {
        ServerLevel overworld = player.server.overworld();
        boolean spawning = overworld.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        boolean peaceful = overworld.getDifficulty() == Difficulty.PEACEFUL;
        boolean tears = HollowLogic.worldAllowsArrivals(overworld.getDifficulty(), spawning, true);
        boolean arrancar = data.state() == SoulState.ARRANCAR;
        // What stands about in Hueco Mundo, for one who knows the way there.
        boolean sand = spawning && !peaceful && BleachWorlds.level(player.server, BleachWorlds.HUECO_MUNDO) != null
                && BleachConfig.get(BleachConfig.HUECO_MUNDO_NATURAL_SPAWNS) && (arrancar || Milestones.has(player, "hueco_mundo"));
        if (mission == Mission.CERO && !arrancar && !VisoredLogic.ceroUnlocked(data)
                || mission == Mission.BIG_GAME && HollowTier.of(data) == HollowTier.HOLLOW
                || mission == Mission.NIGHT && !overworld.isNight() && !overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            return false;
        }
        return switch (mission.deed()) {
            case FELLED, CRACKED, EATEN -> arrancar || mission == Mission.SAND ? sand : tears;
            case MENOS, EATEN_MENOS -> arrancar ? sand && BleachConfig.get(BleachConfig.MENOS_MAX_ALIVE) > 0 : tears && menosFor(data, 1.0) != null;
            case EATEN_THERE, THERE -> sand;
            case SENT_ON, EATEN_PLUS -> spawning && BleachConfig.get(BleachConfig.AMBIENT_PLUSES);
            case GAME -> XcutionHouse.HOUSE.whereabouts(player.server) != null;
            case SPAR -> VisoredWarehouse.HOUSE.whereabouts(player.server) != null;
            case ARENA -> !peaceful && BleachConfig.get(BleachConfig.ARENA) && BleachWorlds.level(player.server, BleachWorlds.DIGITAL_SPACE) != null;
            case TOWN -> !peaceful && KarakuraTown.middle(player.server) != null;
        };
    }

    /** The Menos that would come to this soul on this roll, chance aside, or null for one too weak, or where none come. */
    @Nullable
    private static HollowKind menosFor(SoulData data, double adjuchasRoll) {
        return Menos.arrivalKind(data.maxReiryoku(), HollowTier.of(data) != HollowTier.HOLLOW, 0.0, adjuchasRoll);
    }

    /** A look at the board of a soul that has had one: puts it right, and says so when a new day has brought a new one. */
    public static boolean wake(ServerPlayer player, SoulData data, long day) {
        MissionRecord before = record(player);
        if (before.equals(MissionRecord.NONE) || refusal(player, data) != null) {
            return false;
        }
        MissionRecord now = board(player, data, day);
        if (now.day() == before.day() || now.offers().isEmpty() || before.total() == 0 && now.onIt() == null) {
            return false;
        }
        tell(player, false, ChatFormatting.GRAY, "morning", MissionsCommand.opens());
        return true;
    }

    // ---- Starting one ----

    /** This soul turns to this mission of its board, and is told how to do it. False, and told why, if it can't. */
    public static boolean start(ServerPlayer player, SoulData data, @Nullable Mission mission) {
        String refusal = refusal(player, data);
        if (refusal != null) {
            tell(player, false, ChatFormatting.GRAY, "none." + refusal);
            return false;
        }
        MissionRecord record = board(player, data);
        Offer offer = record.offer(mission);
        if (offer == null || offer.finished()) {
            tell(player, false, ChatFormatting.GRAY, offer == null ? "not_there" : "done_already");
            return false;
        }
        player.setData(SoulAttachments.MISSIONS, record.withRunning(mission));
        // A lack told for the last one is news again for this one.
        data.missionLack = "";
        player.sendSystemMessage(Component.translatable("message.bleach.mission.started", mission.title()).withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(mission.how().withStyle(ChatFormatting.GRAY));
        Component way = GuideBook.wayTo(player, mission);
        if (way != null) {
            player.sendSystemMessage(way.copy().withStyle(ChatFormatting.AQUA));
        }
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 0.8F);
        return true;
    }

    /** This soul lets the one under way rest, with what it did of it. False if there is none. */
    public static boolean stop(ServerPlayer player) {
        MissionRecord record = record(player);
        Mission mission = record.onIt();
        if (mission == null) {
            tell(player, false, ChatFormatting.GRAY, "not_on_one");
            return false;
        }
        player.setData(SoulAttachments.MISSIONS, record.withRunning(null));
        tell(player, false, ChatFormatting.GRAY, "stopped", mission.title());
        return true;
    }

    /** Puts this mission on the board, if it is not there, and starts it, whoever it is for: for the command and tests. */
    public static boolean give(ServerPlayer player, SoulData data, Mission mission) {
        if (mission.sideOf(data) == null || !enabled()) {
            return false;
        }
        MissionRecord record = board(player, data);
        List<Offer> offers = new ArrayList<>(record.offers());
        offers.removeIf(offer -> offer.what() == mission);
        offers.add(Offer.of(mission));
        player.setData(SoulAttachments.MISSIONS, record.withOffers(record.day(), offers));
        return start(player, data, mission);
    }

    /** A new board for today, with nothing done: for the command. False for a soul that has none. */
    public static boolean anew(ServerPlayer player, SoulData data) {
        MissionRecord record = record(player);
        player.setData(SoulAttachments.MISSIONS, new MissionRecord(day(player), List.of(), "", record.total()));
        return !board(player, data).offers().isEmpty();
    }

    /** The mission under way, if this soul is still one it is for and nothing keeps it from counting; or null. */
    @Nullable
    public static Mission running(Player player, SoulData data) {
        Mission mission = record(player).onIt();
        return mission != null && enabled() && mission.sideOf(data) != null && !VisoredLogic.takenOver(data) && !FullHollow.wild(data)
                && !Duel.isGuest(player) ? mission : null;
    }

    // ---- What it brings ----

    /**
     * The mission under way brings what it asks for near the soul, if that is due: as an order does ({@link Orders#call}), by
     * the same doors and under the same rules. It waits after an order's last as after its own, but no order waits for it, or
     * a member of a division with both would never see what its order brings. Only in the Human World: in Hueco Mundo enough is about, and to an Arrancar no tear opens. A soul where its mission can't be
     * done, or with no open ground near, is told where to go.
     *
     * @return whether anything came
     */
    public static boolean call(ServerPlayer player, SoulData data, long now, boolean night) {
        Mission mission = running(player, data);
        long wait = BleachConfig.get(BleachConfig.MISSION_TEAR_SECONDS) * 20L;
        if (mission == null || mission.brings() == Brings.NOTHING || !player.isAlive() || !player.gameMode.isSurvival()) {
            return false;
        }
        String lack = lack(player, data, mission, night);
        if (lack != null) {
            tellLack(player, data, lack, now);
            return false;
        }
        if (player.level().dimension() != Level.OVERWORLD || wait == 0L || now - data.orderCalledAt < wait
                || now - data.missionCalledAt < (allGone(player, mission) ? Math.min(wait, BleachConfig.get(BleachConfig.MISSION_NEXT_SECONDS) * 20L) : wait)) {
            return false;
        }
        Offer offer = record(player).offer(mission);
        int left = mission.need() - offer.done();
        boolean may = switch (mission.brings()) {
            case HOLLOWS -> GargantaEvents.mayOpenForOrder(player, data, left, now);
            case PLUS -> PlusEvents.mayWander(player, data) && PlusEvents.plusesNear(player, Orders.CALL_RANGE) < left;
            case MENOS -> GargantaEvents.mayOpenForOrder(player, data, Integer.MAX_VALUE, now) && menosFor(data, 1.0) != null
                    && Menos.mayArrive(player.serverLevel(), player.position());
            case NOTHING -> false;
        };
        if (!may) {
            return false;
        }
        boolean came = switch (mission.brings()) {
            case HOLLOWS -> GargantaEvents.openArrival(player, data, null, now, false);
            case PLUS -> Orders.bringPlus(player);
            case MENOS -> GargantaEvents.openMenosArrival(player, data, menosFor(data, player.getRandom().nextDouble()), 1, now, false);
            case NOTHING -> false;
        };
        if (came) {
            data.missionCalledAt = now;
        } else {
            tellLack(player, data, "open_ground", now);
        }
        return came;
    }

    /** Whether none of what this mission brings is left near the soul, so that it need not stand about for the next; not asked for a Menos. */
    private static boolean allGone(ServerPlayer player, Mission mission) {
        return switch (mission.brings()) {
            case HOLLOWS -> GargantaEvents.hollowsNear(player.serverLevel(), player.position(), Orders.CALL_RANGE) == 0;
            case PLUS -> PlusEvents.plusesNear(player, Orders.CALL_RANGE) == 0;
            case MENOS, NOTHING -> false;
        };
    }

    /** What is wrong with where, when or how this soul is for its mission, or null for nothing. */
    @Nullable
    private static String lack(ServerPlayer player, SoulData data, Mission mission, boolean night) {
        boolean sand = player.level().dimension() == BleachWorlds.HUECO_MUNDO;
        if (data.state() == SoulState.ARRANCAR) {
            return sand ? null : "sand";
        }
        if (player.level().dimension() != Level.OVERWORLD) {
            return sand && mission.brings() != Brings.PLUS && mission != Mission.NIGHT ? null : "human_world";
        }
        return SoulForm.hidden(data) ? "gigai" : mission == Mission.NIGHT && !night ? "night" : null;
    }

    /** Tells it so: at once, and each minute it goes on. */
    private static void tellLack(ServerPlayer player, SoulData data, String lack, long now) {
        if (!lack.equals(data.missionLack) || now - data.missionLackAt >= LACK_TICKS) {
            data.missionLack = lack;
            data.missionLackAt = now;
            tell(player, true, ChatFormatting.GRAY, "lack." + lack);
        }
    }

    // ---- What counts ----

    /**
     * This soul brought a Hollow down, or had a part in it ({@link TookPart}), by the blow of this source. Which Hollows count
     * at all is as for an order ({@link Orders#felled}); a mission's own rule is judged alike for the one who struck last and
     * for those who helped, but some ask for the last blow.
     */
    static void felled(Player soul, Hollow hollow, @Nullable DamageSource source) {
        SoulData data = SoulLogic.get(soul);
        Mission mission = running(soul, data);
        if (mission == null || hollow.kind().isMorsel()) {
            return;
        }
        boolean counts = switch (mission.deed()) {
            case FELLED -> mission.judge(new Duty.Fall(soul, hollow, source, hollow.level().isNight(), hollow.level().getGameTime()));
            case MENOS -> hollow.kind().isMenos();
            case THERE -> hollow.kind() == HollowKind.ADJUCHAS && there(hollow);
            default -> false;
        };
        if (counts) {
            deed(soul, mission.deed());
        } else if (mission.deed() == Deed.FELLED || mission.deed() == Deed.EATEN || mission.deed() == Deed.EATEN_THERE) {
            tellWhyNot(soul, mission);
        }
    }

    /** This soul brought down an Arrancar, or had a part in it. */
    static void felledThere(Player soul, Entity arrancar) {
        if (there(arrancar)) {
            deed(soul, Deed.THERE);
        }
    }

    private static boolean there(Entity fallen) {
        return fallen.level().dimension() == BleachWorlds.HUECO_MUNDO;
    }

    /** This Hollow devoured a soul that it had not had just before. */
    static void ate(Player devourer, DevourLogic.Meal meal) {
        if (meal.prey() == DevourLogic.Prey.PLUS) {
            deed(devourer, Deed.EATEN_PLUS);
        } else if (meal.hollowLike() && (meal.kind() == null || !meal.kind().isMorsel())) {
            // One meal may be several deeds, but a mission counts one kind alone.
            deed(devourer, Deed.EATEN);
            if (there(devourer)) {
                deed(devourer, Deed.EATEN_THERE);
            }
            if (meal.kind() != null && meal.kind().isMenos()) {
                deed(devourer, Deed.EATEN_MENOS);
            }
        }
    }

    /** Tells it, the first time in each mission, why a Hollow it beat is none of those it was to beat. */
    private static void tellWhyNot(Player soul, Mission mission) {
        MissionRecord record = record(soul);
        if (!record.offer(mission).told()) {
            soul.setData(SoulAttachments.MISSIONS, record.with(mission, Offer::withTold));
            soul.sendSystemMessage(Component.translatable("message.bleach.mission.not_so", mission.how()).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Counts one such deed of this soul towards the mission under way, if that asks for it. The last one finishes it. */
    public static void deed(Player soul, Deed deed) {
        deeds(soul, deed, 1);
    }

    /** Counts so many of them at once. */
    static void deeds(Player soul, Deed deed, int times) {
        if (!(soul instanceof ServerPlayer player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        Mission mission = running(player, data);
        if (mission == null || mission.deed() != deed) {
            return;
        }
        MissionRecord record = record(player);
        int done = Math.min(mission.need(), record.offer(mission).done() + times);
        player.setData(SoulAttachments.MISSIONS, record.with(mission, offer -> offer.withDone(done)));
        if (done >= mission.need()) {
            finish(player, data);
        } else {
            tell(player, true, ChatFormatting.GOLD, "counted", mission.title(), mission.need() - done);
        }
    }

    // ---- What it pays ----

    /** Ends the mission under way as done, whatever was left of it, and pays for it. False if there is none. */
    public static boolean finish(ServerPlayer player, SoulData data) {
        Mission mission = running(player, data);
        if (mission == null) {
            return false;
        }
        List<Component> brings = pays(player, data, mission);
        MissionRecord record = record(player).withFinished(mission);
        player.setData(SoulAttachments.MISSIONS, record);
        tell(player, false, ChatFormatting.GOLD, "finished", mission.title(), ComponentUtils.formatList(brings, Component.literal(", ")));
        SoulLogic.grow(data, unit(data) * mission.worth());
        pay(player, data, mission);
        if (record.allFinished()) {
            double before = data.maxReiryoku();
            SoulLogic.grow(data, unit(data) * WHOLE_BOARD);
            long more = Math.round(data.maxReiryoku() - before);
            tell(player, false, ChatFormatting.AQUA, more > 0 ? "all_done" : "all_done.full", more);
        } else {
            tell(player, false, ChatFormatting.GRAY, "next", record.offers().size() - record.finished(), MissionsCommand.opens());
        }
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, record.allFinished() ? 0.8F : 1.2F);
        // Last, as a level gained is told on the action bar.
        SoulLogic.addStatXp(player, data, mission.art(), BleachConfig.get(BleachConfig.MISSION_XP) * mission.worth());
        Milestones.grant(player, Milestones.MISSION);
        if (record.allFinished()) {
            Milestones.grant(player, Milestones.MISSION_DAY);
        }
        if (record.total() >= MASTERED) {
            Milestones.grant(player, Milestones.MISSION_MASTER);
        }
        Milestones.check(player, data);
        return true;
    }

    /** What an easy mission makes this soul's maximum reiryoku grow by: a share of it, and no less than a small soul feels. */
    static double unit(SoulData data) {
        return Math.max(BleachConfig.get(BleachConfig.MISSION_GROWTH_LEAST), data.maxReiryoku() * BleachConfig.get(BleachConfig.MISSION_GROWTH_SHARE));
    }

    /** The emeralds a mission pays: none to a Hollow, who has no use for any. */
    private static int emeralds(Side side, Mission mission) {
        return side == Side.HOLLOW ? 0 : BleachConfig.get(BleachConfig.MISSION_PAY) * mission.worth();
    }

    /** All that this mission gives this soul, in words, for the board and as it is given. */
    public static List<Component> pays(Player player, SoulData data, Mission mission) {
        Side side = mission.sideOf(data);
        int worth = mission.worth(), xp = BleachConfig.get(BleachConfig.MISSION_XP) * worth, pay = emeralds(side, mission);
        List<Component> gifts = new ArrayList<>();
        if (data.maxReiryoku() < BleachConfig.get(BleachConfig.MAX_REIRYOKU)) {
            gifts.add(reward("growth", Math.round(unit(data) * worth)));
        }
        if (xp > 0) {
            gifts.add(reward("xp", xp, mission.art().displayName()));
        }
        if (pay > 0) {
            gifts.add(reward("pay", pay));
        }
        if (side != null && BleachConfig.get(BleachConfig.MISSION_GIFTS)) {
            gifts.addAll(gifts(data, side, worth));
        }
        return gifts;
    }

    /** What a soul of this kind has of its own for something worth so much, in words. */
    static List<Component> gifts(SoulData data, Side side, int worth) {
        List<Component> gifts = new ArrayList<>();
        switch (side) {
            case HOLLOW -> gifts.add(reward("hollow", SOULS * worth));
            case ARRANCAR -> {
                if (fightsFor(data)) {
                    gifts.add(reward("arrancar", FOUGHT_SECONDS * worth));
                }
            }
            case VISORED -> gifts.add(reward("visored", FOUGHT_SECONDS * worth));
            case SUBSTITUTE -> gifts.add(reward("xp", CONTROL_XP * worth, Stat.REIATSU_CONTROL.displayName()));
            case QUINCY -> gifts.add(reward("quincy", TRAINING * worth));
            case FULLBRINGER -> gifts.add(reward("fullbringer", TRAINING * worth));
        }
        return gifts;
    }

    static Component reward(String key, Object... about) {
        return Component.translatable("mission.bleach.reward." + key, about);
    }

    /** Whether fighting still brings this Arrancar nearer to its second release. */
    private static boolean fightsFor(SoulData data) {
        return !SegundaEtapa.record(data).segunda() && SegundaEtapa.record(data).foughtTicks() < SegundaEtapa.ticksNeeded();
    }

    /** Hands over the emeralds and the gift of the kind of soul it is; the same as {@link #pays} says. */
    private static void pay(ServerPlayer player, SoulData data, Mission mission) {
        Side side = mission.sideOf(data);
        int worth = mission.worth(), pay = emeralds(side, mission);
        if (pay > 0) {
            if (player.isAlive()) {
                TownFavours.pay(player, pay);
            } else {
                player.spawnAtLocation(new ItemStack(Items.EMERALD, pay));
            }
        }
        if (side != null && BleachConfig.get(BleachConfig.MISSION_GIFTS)) {
            gift(player, data, side, worth);
        }
        SquadStars.earn(player, 1);
    }

    /** Hands that over, as {@link #gifts} says. */
    static void gift(ServerPlayer player, SoulData data, Side side, int worth) {
        switch (side) {
            case HOLLOW -> {
                HollowBody.addSatiety(data, SATIETY * worth);
                data.setHollow(data.hollow().withSouls(data.hollow().souls() + SOULS * worth));
            }
            case ARRANCAR -> {
                if (fightsFor(data)) {
                    EspadaRecord record = SegundaEtapa.record(data);
                    SegundaEtapa.write(player, data, record.withFoughtTicks(record.foughtTicks() + FOUGHT_SECONDS * worth * 20L));
                }
            }
            case VISORED -> {
                ShinigamiProgress.Visored record = VisoredLogic.record(data);
                VisoredLogic.setRecord(data, record.withMaskTrainedTicks(record.maskTrainedTicks() + FOUGHT_SECONDS * worth * 20L));
            }
            case SUBSTITUTE -> SoulLogic.addStatXp(player, data, Stat.REIATSU_CONTROL, CONTROL_XP * worth);
            case QUINCY -> QuincyEvents.train(player, data, TRAINING * worth);
            case FULLBRINGER -> FullbringEvents.train(player, data, TRAINING * worth);
        }
    }

    private static void tell(Player player, boolean actionBar, ChatFormatting colour, String key, Object... about) {
        player.displayClientMessage(Component.translatable("message.bleach.mission." + key, about).withStyle(colour), actionBar);
    }
}
