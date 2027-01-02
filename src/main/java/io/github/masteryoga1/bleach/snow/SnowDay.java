package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SnowFort;
import io.github.masteryoga1.bleach.entity.SnowHill;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A snow day in Karakura Town: once in every few days, in the morning, it begins to snow there, whatever the season, and everything is
 * white until the evening, when it melts ({@link SnowCourse}). It lasts {@link SnowCourse#END} ticks, whoever is there. While it is on
 * the town is left in peace, and the living see everybody, as at the festival ({@code world.TownPeace}).
 */
public final class SnowDay {
    /** The last hour at which one may begin by itself, and the first day of a world that may have one. */
    public static final int LATEST = 3000, FIRST = 2;
    private static final int LOOK_TICKS = 20;
    /** How often whatever melted snowmen wore goes back to its owners, in ticks. */
    private static final int DELIVERS = 40;
    /** How far about the town nothing disturbs it. */
    private static final int PEACE = 48;

    /** Who has come to the one that is on. Not saved. */
    private static final Set<UUID> CAME = new HashSet<>();

    private SnowDay() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> {
            if (!(event.getServer() instanceof GameTestServer)) {
                tick(event.getServer().overworld());
                if (event.getServer().getTickCount() % DELIVERS == 0) {
                    SnowMark.get(event.getServer().overworld()).deliver(event.getServer());
                }
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                BleachNetwork.sendSnow(player, SnowGround.in(player.server.overworld()));
                SnowBattle.greet();
            }
        });
        bus.addListener((ServerStoppedEvent event) -> {
            CAME.clear();
            SnowPlay.forget();
            SnowBattle.forget();
        });
        SnowPlay.register(bus);
    }

    // ---- When it is ----

    private static long day(long dayTime) {
        return Math.floorDiv(dayTime, (long) Level.TICKS_PER_DAY);
    }

    private static int hour(long dayTime) {
        return (int) Math.floorMod(dayTime, (long) Level.TICKS_PER_DAY);
    }

    /** Whether it snows on this server's town, or the snow there is not gone yet. */
    public static boolean on(ServerLevel level) {
        return SnowMark.get(level.getServer().overworld()).on();
    }

    /** How long the one that is on has been, in ticks, or -1 if none is. */
    public static int age(ServerLevel overworld) {
        SnowMark mark = SnowMark.get(overworld);
        return mark.on() ? (int) Math.clamp(overworld.getGameTime() - mark.began(), 0L, SnowCourse.END) : -1;
    }

    /** Whether it has begun to snow on this very day, and so can't again. */
    public static boolean had(ServerLevel overworld) {
        return SnowMark.get(overworld).last() == day(overworld.getDayTime());
    }

    /**
     * Whether it snows by itself on this day: on one day of every so many, which nobody can tell beforehand, and never on a day whose
     * evening has a festival, unless each has.
     */
    public static boolean falls(long seed, long day, int every) {
        if (every <= 0 || day < FIRST) {
            return false;
        }
        long block = Math.floorDiv(day, (long) every);
        long first = block * every;
        int drawn = RandomSource.create(seed ^ block * 0x9E3779B97F4A7C15L).nextInt(every);
        for (int later = 0; later < every; later++) {
            long that = first + (drawn + later) % every;
            if (!Festival.byTheDays(that)) {
                return that == day;
            }
        }
        return first + drawn == day;
    }

    /** In how many days it snows again, 0 for this morning, or -1 if it does not by itself. */
    public static int next(ServerLevel overworld) {
        int every = BleachConfig.get(BleachConfig.SNOW_DAYS);
        long now = overworld.getDayTime(), today = day(now);
        for (int days = hour(now) < LATEST && SnowMark.get(overworld).last() != today ? 0 : 1; days <= every * 2 + FIRST; days++) {
            if (falls(overworld.getSeed(), today + days, every)) {
                return days;
            }
        }
        return -1;
    }

    /** Whether nothing that fights may come to this soul by itself, since it is out in the snow. */
    public static boolean near(ServerPlayer soul) {
        if (soul.level().dimension() != Level.OVERWORLD || !on(soul.serverLevel())) {
            return false;
        }
        BlockPos corner = KarakuraTown.corner(soul.serverLevel());
        return corner != null && KarakuraPlan.out(soul.getBlockX() - corner.getX(), soul.getBlockZ() - corner.getZ()) <= PEACE;
    }

    // ---- Its course ----

    /** One tick of this world. Public for tests. */
    public static void tick(ServerLevel overworld) {
        BlockPos corner = KarakuraTown.corner(overworld);
        if (corner == null) {
            return;
        }
        SnowMark mark = SnowMark.get(overworld);
        long now = overworld.getGameTime(), time = overworld.getDayTime();
        if (!mark.on()) {
            if (now % LOOK_TICKS == 0 && hour(time) < LATEST && mark.last() != day(time) && falls(overworld.getSeed(), day(time), BleachConfig.get(BleachConfig.SNOW_DAYS))
                    && TownTrouble.active() == null) {
                begin(overworld, corner);
            }
            return;
        }
        if (now - mark.began() >= SnowCourse.END || now < mark.began()) {
            end(overworld);
        } else if (now % LOOK_TICKS == 0) {
            overworld.players().forEach(player -> visit(player, corner));
            SnowHill.look(overworld, corner, age(overworld));
            SnowFort.look(overworld, corner, age(overworld));
        }
        SnowBattle.tick();
    }

    /** It begins to snow on the town of this corner, and everybody in its world is told. Public for the command and for tests. */
    public static void begin(ServerLevel overworld, BlockPos corner) {
        SnowMark.get(overworld).begin(overworld.getGameTime(), day(overworld.getDayTime()));
        CAME.clear();
        if (overworld.isRaining() && overworld.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            overworld.setWeatherParameters(SnowCourse.END, 0, false, false);
        }
        tell(overworld);
        BlockPos middle = corner.offset(KarakuraPlan.SIZE / 2, 1, KarakuraPlan.SIZE / 2);
        for (ServerPlayer player : overworld.players()) {
            player.sendSystemMessage(Component.translatable("message.bleach.snow.begins", place(middle)).withStyle(ChatFormatting.AQUA));
        }
    }

    /** All of it is gone. Public for the command and for tests. */
    public static void end(ServerLevel overworld) {
        SnowBattle.stop();
        SnowMark.get(overworld).end();
        tell(overworld);
        for (ServerPlayer player : overworld.players()) {
            if (CAME.contains(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.bleach.snow.ends").withStyle(ChatFormatting.AQUA));
            }
        }
        CAME.clear();
    }

    /** Lets the one that is on go on from this age, for the command and for tests. */
    public static void skipTo(ServerLevel overworld, int age) {
        SnowMark mark = SnowMark.get(overworld);
        mark.begin(overworld.getGameTime() - age, mark.last());
        tell(overworld);
    }

    private static void tell(ServerLevel overworld) {
        SnowGround.Fall fall = SnowGround.in(overworld);
        overworld.getServer().getPlayerList().getPlayers().forEach(player -> BleachNetwork.sendSnow(player, fall));
    }

    /** One look at a player while it is on: who comes to the town is welcomed. */
    private static void visit(ServerPlayer player, BlockPos corner) {
        if (player.isSpectator() || !player.isAlive() || KarakuraPlan.out(player.getBlockX() - corner.getX(), player.getBlockZ() - corner.getZ()) > KarakuraPlan.MARGIN
                || !CAME.add(player.getUUID())) {
            return;
        }
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.bleach.snow.sub")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.bleach.snow").withStyle(ChatFormatting.AQUA)));
        player.sendSystemMessage(Component.translatable("message.bleach.snow.welcome").withStyle(ChatFormatting.WHITE));
        Milestones.grant(player, Milestones.SNOW_DAY);
    }

    // ---- Calling for one ----

    /** Has it begin to snow there and then, and tells everyone who called for it; or says why that is not to be. */
    @Nullable
    public static Component call(ServerPlayer caller) {
        ServerLevel overworld = caller.server.overworld();
        BlockPos corner = KarakuraTown.corner(overworld);
        String not = corner == null ? "no_town" : on(overworld) ? "already" : TownTrouble.active() != null ? "trouble"
                : had(overworld) ? "today" : null;
        if (not != null) {
            return Component.translatable("message.bleach.snow." + not);
        }
        caller.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.bleach.snow.called", caller.getDisplayName()).withStyle(ChatFormatting.AQUA), false);
        begin(overworld, corner);
        return null;
    }

    /** When and where it is, in a few words. */
    public static Component news(ServerLevel overworld) {
        BlockPos corner = KarakuraTown.corner(overworld);
        if (corner == null) {
            return Component.translatable("message.bleach.snow.no_town");
        }
        Component place = place(corner.offset(KarakuraPlan.SIZE / 2, 1, KarakuraPlan.SIZE / 2));
        int age = age(overworld), days = next(overworld);
        String when = age >= SnowCourse.FALLS ? "melts" : age >= 0 ? "on" : days < 0 ? "none" : days == 0 ? "today" : days == 1 ? "tomorrow" : "days";
        return (when.equals("days") ? Component.translatable("message.bleach.snow.news.days", place, days) : Component.translatable("message.bleach.snow.news." + when, place))
                .withStyle(ChatFormatting.AQUA);
    }

    private static MutableComponent place(BlockPos at) {
        return Component.literal(at.getX() + " " + at.getY() + " " + at.getZ()).withStyle(ChatFormatting.WHITE);
    }
}
