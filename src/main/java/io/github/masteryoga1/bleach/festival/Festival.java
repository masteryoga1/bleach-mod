package io.github.masteryoga1.bleach.festival;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.entity.StallKeeper;
import io.github.masteryoga1.bleach.item.SparklerItem;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.world.BystanderKeeper;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The festival by Karakura Town's river: every few days, as the sun goes down, lanterns and stalls stand on the grass
 * ({@link FestivalPlan}), the town comes to it, and there are fireworks over the water ({@link FestivalShow}). It lasts
 * {@link #END} ticks, whoever is there, and leaves nothing behind. While it is on the town is left in peace.
 */
public final class Festival {
    /** The hour it begins at, and the last hour at which one that is late may still begin. */
    public static final int START = 11800, LATEST = 17000;
    /** In ticks since it began: when it is dark enough for fireworks, when the great ones begin, how long they last, and when all go home. */
    public static final int DARK = 1200, FINALE = 6200, FINALE_TICKS = 900, END = 8200;
    private static final int LOOK_TICKS = 20, MUSIC_TICKS = 160;
    /** How much of the great fireworks one has to have seen. */
    private static final int WATCHED = 500;
    /** How far about the town nothing disturbs it, and how far from the grass one still sees the fireworks well. */
    private static final int PEACE = 48, WATCHES = 64;
    /** How long it is still quiet after the last of it, in ticks, so that all get home. */
    public static final int HOMEWARD = 1200;

    /** Who has been told of the festival of which day, and who has come to the one that is on. Not saved. */
    private static final Map<UUID, Long> TOLD = new HashMap<>();
    private static final Set<UUID> CAME = new HashSet<>();

    private Festival() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> {
            if (!(event.getServer() instanceof GameTestServer)) {
                tick(event.getServer().overworld());
            }
        });
        bus.addListener((PlayerSpawnPhantomsEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && near(player)) {
                event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
            }
        });
        // One that was lit burns down though its holder leaves.
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity().isUsingItem() && event.getEntity().getUseItem().getItem() instanceof SparklerItem) {
                event.getEntity().stopUsingItem();
            }
        });
        bus.addListener(EventPriority.LOWEST, Festival::reachPast);
        bus.addListener((ServerStoppedEvent event) -> forget());
    }

    /**
     * A hand held out to a stall gets there past another player who stands before it, unless it does something to that one: an offer
     * made or accepted comes first, as this is asked last, and a cube that shuts others in is let be, in either hand. So it does past
     * a beast that somebody else has left there. On both sides, so that what is in the hand is not used too.
     */
    private static void reachPast(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || player.isSpectator() || !(event.getTarget() instanceof Player || event.getTarget() instanceof RideBeast beast && beast.isNothingTo(player)) || player.isHolding(ModItems.CAJA_NEGACION.get())) {
            return;
        }
        FestivalProp stall = FestivalProp.behindOthers(player, false);
        if (stall != null) {
            event.setCancellationResult(stall.interact(player, event.getHand()));
            event.setCanceled(true);
        }
    }

    private static void forget() {
        TOLD.clear();
        CAME.clear();
        FestivalStalls.forget();
        FestivalRound.forgetAll();
    }

    // ---- When it is ----

    private static long day(long dayTime) {
        return Math.floorDiv(dayTime, (long) Level.TICKS_PER_DAY);
    }

    private static int hour(long dayTime) {
        return (int) Math.floorMod(dayTime, (long) Level.TICKS_PER_DAY);
    }

    /** Whether one is on in this server's Human World. */
    public static boolean on(ServerLevel level) {
        return FestivalMark.get(level.getServer().overworld()).on();
    }

    /** Whether the living see every soul here, and run from none, as on the one night of a festival. */
    public static boolean allAreSeen(Level level) {
        return level instanceof ServerLevel here && on(here);
    }

    /** How long the one that is on has been, in ticks, or -1 if none is. */
    public static int age(ServerLevel overworld) {
        FestivalMark mark = FestivalMark.get(overworld);
        return mark.on() ? (int) Math.clamp(overworld.getGameTime() - mark.began(), 0L, END) : -1;
    }

    /** Whether the great fireworks are going up. */
    public static boolean finale(ServerLevel level) {
        int age = age(level.getServer().overworld());
        return age >= FINALE && age < FINALE + FINALE_TICKS;
    }

    /** Whether there is a festival on this day's evening: by the days, or because somebody called for it. */
    public static boolean isOn(FestivalMark mark, long day) {
        return mark.held() != day && (mark.called() == day || byTheDays(day));
    }

    /** Whether this day is one of those whose evening has one by itself. */
    public static boolean byTheDays(long day) {
        int every = BleachConfig.get(BleachConfig.FESTIVAL_DAYS);
        return every > 0 && Math.floorMod(day, (long) every) == every / 2;
    }

    /** In how many days the next one is, 0 for this evening, or -1 if none is to come. */
    public static int next(ServerLevel overworld) {
        FestivalMark mark = FestivalMark.get(overworld);
        long now = overworld.getDayTime(), today = day(now);
        int most = Math.max(2, BleachConfig.get(BleachConfig.FESTIVAL_DAYS) * 2);
        for (int days = hour(now) < LATEST ? 0 : 1; days <= most; days++) {
            if (isOn(mark, today + days)) {
                return days;
            }
        }
        return -1;
    }

    /** Whether nothing that fights may come to this soul by itself, since it is at a festival, or on its way home from one. */
    public static boolean near(ServerPlayer soul) {
        if (soul.level().dimension() != Level.OVERWORLD || !on(soul.serverLevel()) && !FestivalMark.get(soul.serverLevel()).endedWithin(HOMEWARD, soul.level().getGameTime())) {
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
        FestivalMark mark = FestivalMark.get(overworld);
        long now = overworld.getGameTime(), time = overworld.getDayTime();
        int hour = hour(time);
        if (!mark.on()) {
            if (now % LOOK_TICKS == 0 && hour >= START && hour < LATEST && isOn(mark, day(time)) && TownTrouble.active() == null) {
                // Hollows that are in the town already are driven off first.
                begin(overworld, corner, hour - START, false);
            } else if (now % (LOOK_TICKS * 5) == 0 && hour < START && isOn(mark, day(time))) {
                overworld.getServer().getPlayerList().getPlayers().forEach(player -> promise(player, day(time)));
            }
            return;
        }
        // Who sleeps through it wakes to an empty river bank.
        if (now - mark.began() >= END || now < mark.began() || !mark.forced() && (hour < START - LOOK_TICKS || hour > START + END + LOOK_TICKS)) {
            end(overworld);
            return;
        }
        int age = age(overworld);
        if (now % LOOK_TICKS == 0) {
            set(overworld, corner);
            FestivalRound.look();
            for (ServerPlayer player : overworld.players()) {
                visit(player, corner, age);
            }
        }
        if (now % MUSIC_TICKS == 0 && age < FINALE) {
            Vec3 drum = FestivalPlan.SPOTS.getFirst().at().add(Vec3.atLowerCornerOf(corner));
            overworld.playSound(null, drum.x, drum.y + 1.5, drum.z, ModSounds.FESTIVAL_MUSIC.get(), SoundSource.RECORDS, 2.6F, 1.0F);
        }
        FestivalShow.tick(overworld, corner, age);
    }

    /** Begins one that has been on for so many ticks already, whatever the hour if it is forced. Public for the command and for tests. */
    public static void begin(ServerLevel overworld, BlockPos corner, int age, boolean forced) {
        FestivalMark.get(overworld).begin(overworld.getGameTime() - age, forced);
        CAME.clear();
        FestivalStalls.forget();
        if (overworld.isRaining() && overworld.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            overworld.setWeatherParameters(END * 2, 0, false, false);
        }
        BlockPos gate = corner.offset(BlockPos.containing(FestivalPlan.SPOTS.get(3).at()));
        for (ServerPlayer player : overworld.players()) {
            player.sendSystemMessage(Component.translatable("message.bleach.festival.begins", place(gate)).withStyle(ChatFormatting.GOLD));
        }
    }

    /** All go home: the stalls and the lanterns look for themselves whether there is a festival, and are gone. Public for tests. */
    public static void end(ServerLevel overworld) {
        FestivalMark mark = FestivalMark.get(overworld);
        // One that began before midnight and was slept through belongs to the day it began on.
        long began = overworld.getDayTime() - Math.max(0L, overworld.getGameTime() - mark.began());
        long today = day(overworld.getDayTime());
        boolean evening = hour(overworld.getDayTime()) >= START;
        // And one begun by a command on the evening of another is that one: no second follows it at once.
        mark.end(mark.forced() ? evening && isOn(mark, today) ? today : mark.held() : evening ? day(Math.max(began, 0L)) : today - 1, overworld.getGameTime());
        for (ServerPlayer player : overworld.players()) {
            if (CAME.contains(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.bleach.festival.ends").withStyle(ChatFormatting.GOLD));
            }
        }
        CAME.clear();
        FestivalStalls.forget();
    }

    /** Tells a player who knows the town, once a day, that there is one tonight. */
    private static void promise(ServerPlayer player, long day) {
        Long told = TOLD.get(player.getUUID());
        if ((told == null || told != day) && Milestones.has(player, Milestones.KARAKURA)) {
            TOLD.put(player.getUUID(), day);
            player.sendSystemMessage(Component.translatable("message.bleach.festival.tonight").withStyle(ChatFormatting.GOLD));
        }
    }

    /** One look at a player while it is on, so old: who comes to the river is welcomed, and who sees the great fireworks has seen them. */
    private static void visit(ServerPlayer player, BlockPos corner, int age) {
        AABB grounds = FestivalPlan.GROUNDS.move(corner);
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        if (grounds.contains(player.position()) && CAME.add(player.getUUID())) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.bleach.festival.sub")));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.bleach.festival").withStyle(ChatFormatting.GOLD)));
            player.sendSystemMessage(Component.translatable(SoulLogic.hasSoul(player) && SoulLogic.get(player).isSpirit()
                    ? "message.bleach.festival.welcome.spirit" : "message.bleach.festival.welcome").withStyle(ChatFormatting.YELLOW));
            Milestones.grant(player, Milestones.FESTIVAL);
        }
        if (grounds.inflate(WATCHES).contains(player.position())) {
            if (age >= FINALE - LOOK_TICKS * 5 && age < FINALE - LOOK_TICKS * 4) {
                player.displayClientMessage(Component.translatable("message.bleach.festival.finale").withStyle(ChatFormatting.GOLD), false);
            }
            if (age >= FINALE + WATCHED && age < FINALE + FINALE_TICKS + LOOK_TICKS) {
                Milestones.grant(player, Milestones.FESTIVAL_FINALE);
            }
        }
    }

    // ---- What stands there ----

    /** One look at all that belongs to it: what is missing is set down where its land is there and free. Public for tests. */
    public static void set(ServerLevel overworld, BlockPos corner) {
        for (FestivalPlan.Spot spot : FestivalPlan.SPOTS) {
            FestivalProp prop = prop(overworld, corner, spot);
            if (prop != null && spot.keeper() != null) {
                keeper(overworld, prop, spot);
            }
        }
        for (BlockPos light : FestivalPlan.LIGHTS) {
            BlockPos at = corner.offset(light);
            if (overworld.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null && overworld.getBlockState(at).is(Blocks.AIR)) {
                overworld.setBlock(at, ModBlocks.FESTIVAL_LIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Whether a light is to burn in this block. */
    public static boolean lights(ServerLevel level, BlockPos at) {
        BlockPos corner = level.dimension() == Level.OVERWORLD && on(level) ? KarakuraTown.corner(level) : null;
        return corner != null && FestivalPlan.LIGHTS.contains(at.subtract(corner));
    }

    @Nullable
    private static FestivalProp prop(ServerLevel level, BlockPos corner, FestivalPlan.Spot spot) {
        Vec3 at = Vec3.atLowerCornerOf(corner).add(spot.at());
        ChunkPos chunk = new ChunkPos(BlockPos.containing(at));
        if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null || !level.areEntitiesLoaded(chunk.toLong()) || !level.isPositionEntityTicking(chunk.getWorldPosition())) {
            return null;
        }
        UUID id = UUID.nameUUIDFromBytes(("festival@" + spot.name()).getBytes(StandardCharsets.UTF_8));
        if (level.getEntity(id) instanceof FestivalProp standing) {
            return standing;
        }
        if (!free(level, spot, corner)) {
            return null;
        }
        FestivalProp prop = FestivalProp.of(ModEntities.FESTIVAL_PROP.get(), level, spot.thing(), at.x, at.y, at.z, spot.yaw());
        prop.setUUID(id);
        return level.addFreshEntity(prop) ? prop : null;
    }

    /** Whether there is ground under it in the town of this corner, and nothing where it is to stand, be it a tree or what a player has built. Public for tests. */
    public static boolean free(ServerLevel level, FestivalPlan.Spot spot, BlockPos corner) {
        Vec3 at = Vec3.atLowerCornerOf(corner).add(spot.at());
        if (spot.thing() == FestivalThing.LANTERNS_OVER) {
            // Its pole stands at its far end.
            at = at.add(Vec3.directionFromRotation(0.0F, spot.yaw()).scale(spot.thing().length()));
        }
        BlockPos pos = BlockPos.containing(at);
        BlockState below = level.getBlockState(pos.below());
        if (spot.thing() == FestivalThing.RIVER) {
            return !level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.below()).isEmpty();
        }
        if (!below.blocksMotion()) {
            return false;
        }
        AABB room = spot.thing().solid() ? spot.thing().room(at.x, at.y, at.z, spot.yaw()).deflate(0.1) : AABB.ofSize(at.add(0.0, 1.5, 0.0), 0.2, 2.8, 0.2);
        return level.noBlockCollision(null, room);
    }

    /** Has somebody stand in this stall, behind its counter, or beside the drum. */
    private static void keeper(ServerLevel level, FestivalProp prop, FestivalPlan.Spot spot) {
        boolean drum = spot.thing() == FestivalThing.DRUM;
        // Not before the shelves that corks are shot at.
        Vec3 off = new Vec3(drum ? 1.5 : spot.thing() == FestivalThing.CORKS ? 1.9 : 0.0, 0.0, drum ? 0.2 : -0.35).yRot((float) Math.toRadians(-spot.yaw()));
        StallKeeper keeper = BystanderKeeper.keep(level, prop.position().add(off), spot.yaw(), ModEntities.STALL_KEEPER.get(), StallKeeper.class, "festival@keeper@" + spot.name());
        if (keeper != null && keeper.look() != spot.keeper()) {
            keeper.setLook(spot.keeper());
        }
    }

    // ---- Calling for one ----

    /** Calls the town to one on the evening to come, and tells everyone; or why that is not to be. */
    @Nullable
    public static Component call(ServerPlayer caller) {
        ServerLevel overworld = caller.server.overworld();
        if (KarakuraTown.corner(overworld) == null) {
            return Component.translatable("message.bleach.festival.no_town");
        }
        if (on(overworld)) {
            return Component.translatable("message.bleach.festival.already");
        }
        FestivalMark mark = FestivalMark.get(overworld);
        long now = overworld.getDayTime(), today = day(now);
        boolean past = hour(now) >= LATEST || mark.held() == today;
        long day = past ? today + 1 : today;
        if (isOn(mark, day)) {
            return Component.translatable("message.bleach.festival.planned." + (past ? "tomorrow" : "tonight"));
        }
        mark.call(day);
        caller.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.bleach.festival.called." + (past ? "tomorrow" : "tonight"), caller.getDisplayName())
                .withStyle(ChatFormatting.GOLD), false);
        return null;
    }

    /** When and where it is, in a few words. */
    public static Component news(ServerLevel overworld) {
        BlockPos corner = KarakuraTown.corner(overworld);
        if (corner == null) {
            return Component.translatable("message.bleach.festival.no_town");
        }
        Component place = place(corner.offset(BlockPos.containing(FestivalPlan.SPOTS.get(3).at())));
        int age = age(overworld), days = next(overworld);
        String when = age >= FINALE + FINALE_TICKS ? "over" : age >= FINALE ? "great" : age >= 0 ? "on" : days < 0 ? "none" : days == 0 ? "tonight" : days == 1 ? "tomorrow" : "days";
        return (when.equals("on") ? Component.translatable("message.bleach.festival.news.on", place, Math.max(1, Math.round((FINALE - age) / 1200.0F)))
                : when.equals("days") ? Component.translatable("message.bleach.festival.news.days", place, days) : Component.translatable("message.bleach.festival.news." + when, place))
                .withStyle(ChatFormatting.GOLD);
    }

    private static MutableComponent place(BlockPos at) {
        return Component.literal(at.getX() + " " + at.getY() + " " + at.getZ()).withStyle(ChatFormatting.AQUA);
    }

    /** Lets the one that is on go on from this age, for the command and for tests. */
    public static void skipTo(ServerLevel overworld, int age) {
        FestivalMark mark = FestivalMark.get(overworld);
        mark.begin(overworld.getGameTime() - age, mark.forced());
    }
}
