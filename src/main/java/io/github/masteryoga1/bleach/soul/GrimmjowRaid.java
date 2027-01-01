package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.Raider;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Grimmjow's five Fracción come by night for one strong soul, without leave, as they came to the Human World: the least of
 * them first, by twos, and Shawlong last and alone. Each wave comes out of a Garganta once the last is beaten. It is won when
 * Shawlong is, by every soul that stands there, and lost once none has stood within {@link #REACH} blocks of where it began
 * for {@link #GONE_TICKS}, or a wave has stood for {@link #LATE_TICKS}. Kept in memory only, as those who come are.
 */
public final class GrimmjowRaid {
    /** Who comes, wave by wave. */
    private static final List<List<Supplier<? extends EntityType<? extends Raider>>>> WAVES = List.of(
            List.of(ModEntities.DI_ROY, ModEntities.NAKEEM), List.of(ModEntities.EDRAD, ModEntities.YYLFORDT),
            List.of(ModEntities.SHAWLONG));
    /** How far from where it began it is fought. */
    public static final double REACH = 64.0;
    /** Ticks from the call to the first wave, and from a wave's fall to the next. */
    public static final int FIRST_TICKS = 100, REST_TICKS = 160;
    /** Ticks with nobody there after which they go, and of one wave after which its last are lit up, and after which they go. */
    static final int GONE_TICKS = 600, LIT_TICKS = 2400, LATE_TICKS = 9600;
    /** By when whoever a tear let fall is here, or never came. */
    private static final int LANDED_BY = GargantaRift.END_AGE + 20;
    /** How far about a soul the tears open, the tries for each, how far over or under it, and how high over the ground. */
    private static final double NEAREST = 12.0, FURTHEST = 24.0;
    private static final int TRIES = 24, RISE = 12, HIGH = 6;
    /** How high over a soul the last tear opens, that nobody comes out of, and how large it is. */
    private static final double LAST_HIGH = 14.0;
    private static final float LAST_SIZE = 2.0F;
    /** What standing it out is worth: the experience, and as the fall of one with this reiatsu. */
    private static final int EXPERIENCE = 150;
    private static final float WORTH = 1200.0F;
    /** When it comes by itself: how often it is drawn for, how long a night is, and how long one soul is let be after it. */
    private static final int LOOK_TICKS = 600, NIGHT = 10000, REST = 36000;

    private static final List<GrimmjowRaid> ACTIVE = new ArrayList<>();
    /** The world's time until which each soul is left alone. */
    private static final Map<UUID, Long> RESTS = new ConcurrentHashMap<>();

    /** One of them, the wave's tick it was sent on, and the body it was before, till it is here to go on from that, or null. */
    private record Sent(Raider raider, int since, @Nullable Raider was) {
    }

    private final ServerLevel level;
    private final Vec3 centre;
    private final double nearest, furthest;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("event.bleach.grimmjow_raid"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    /** Those of the last wave not yet beaten, on their way or here. */
    private final List<Sent> sent = new ArrayList<>();
    /** The waves begun, the ticks until the next, or since it came, and for how long nobody has been there. */
    private int wave, wait, waveAge, gone;
    private boolean over;

    private GrimmjowRaid(ServerLevel level, Vec3 centre, int wait, double nearest, double furthest) {
        this.level = level;
        this.centre = centre;
        this.wait = wait;
        this.nearest = nearest;
        this.furthest = furthest;
    }

    public static void register(IEventBus bus) {
        bus.addListener(GrimmjowRaid::onServerTick);
        bus.addListener((ServerStoppedEvent event) -> {
            ACTIVE.clear();
            RESTS.clear();
        });
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!ACTIVE.isEmpty()) {
            List.copyOf(ACTIVE).forEach(GrimmjowRaid::tick);
            ACTIVE.removeIf(each -> each.over);
        }
        if (server.getTickCount() % LOOK_TICKS != 0 || server instanceof GameTestServer) {
            return;
        }
        for (ServerPlayer soul : server.getPlayerList().getPlayers()) {
            long now = soul.level().getGameTime();
            if (now >= RESTS.getOrDefault(soul.getUUID(), 0L) && draws(soul) && !Festival.near(soul)
                    && soul.getRandom().nextDouble() < chance(BleachConfig.get(BleachConfig.RAID_NIGHTS))
                    && Invasion.at(soul.serverLevel(), soul.position(), Invasion.REACH * 2.0) == null
                    && begin(soul, FIRST_TICKS) != null) {
                RESTS.put(soul.getUUID(), now + REST);
            }
        }
    }

    // ---- Its beginning ----

    /** The chance of one look at night, for what comes about once in this many nights; 0 for never. */
    public static double chance(double nights) {
        return nights <= 0.0 ? 0.0 : Math.min(1.0, LOOK_TICKS / (nights * NIGHT));
    }

    /** Whether they would come for this soul by themselves here and now: by night in the Human World, with mobs spawning. */
    private static boolean draws(ServerPlayer soul) {
        ServerLevel level = soul.serverLevel();
        return level.dimension() == Level.OVERWORLD && level.isNight()
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) && worthIt(soul);
    }

    /** Whether they would leave home for it: one for whom Arrancar may come at all, and strong enough ({@code raid_least_reiryoku}). */
    public static boolean worthIt(ServerPlayer soul) {
        return mayCome(soul) && BleachConfig.get(BleachConfig.ARRANCAR_NPC_ARRIVALS) && ArrancarNpcLogic.mayComeFor(SoulLogic.get(soul))
                && SoulLogic.get(soul).maxReiryoku() >= BleachConfig.get(BleachConfig.RAID_LEAST_REIRYOKU);
    }

    /**
     * Whether they can come for this soul here and now: not in Peaceful, nor for one they do not hunt, nor twice at once, nor
     * in Hueco Mundo, where they fight nobody off Grimmjow's ground.
     */
    public static boolean mayCome(ServerPlayer soul) {
        return soul.level().getDifficulty() != Difficulty.PEACEFUL && soul.level().dimension() != BleachWorlds.HUECO_MUNDO && fights(soul)
                && at(soul.serverLevel(), soul.position(), REACH * 2.0) == null;
    }

    /** Whether they would go for this soul. */
    private static boolean fights(ServerPlayer soul) {
        return soul.isAlive() && SoulLogic.seesSpirits(soul) && ArrancarNpcLogic.isPrey(soul);
    }

    /** Begins one about this soul, its first wave this many ticks off; or null if none can come ({@link #mayCome}). */
    @Nullable
    public static GrimmjowRaid begin(ServerPlayer soul, int wait) {
        return begin(soul, wait, NEAREST, FURTHEST);
    }

    /** As {@link #begin(ServerPlayer, int)}, its tears opening between these distances from a soul. */
    @Nullable
    public static GrimmjowRaid begin(ServerPlayer soul, int wait, double nearest, double furthest) {
        if (!mayCome(soul)) {
            return null;
        }
        GrimmjowRaid begun = new GrimmjowRaid(soul.serverLevel(), soul.position(), wait, nearest, furthest);
        ACTIVE.add(begun);
        begun.tell("begins");
        return begun;
    }

    /** The raid fought within this distance of this place, or null. */
    @Nullable
    public static GrimmjowRaid at(ServerLevel level, Vec3 place, double distance) {
        return ACTIVE.stream().filter(each -> !each.over && each.level == level && each.centre.closerThan(place, distance))
                .findFirst().orElse(null);
    }

    // ---- Its course ----

    private void tick() {
        List<ServerPlayer> souls = souls();
        gone = souls.isEmpty() ? gone + 1 : 0;
        if (gone >= GONE_TICKS || level.getDifficulty() == Difficulty.PEACEFUL) {
            end(false);
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            show();
        }
        if (wait > 0) {
            // Nowhere for them to come out: tried again each second.
            if (!souls.isEmpty() && --wait == 0 && !send(souls)) {
                wait = 20;
            }
            return;
        }
        waveAge++;
        sent.removeIf(each -> beaten(each.raider));
        sent.replaceAll(each -> {
            if (each.was == null || !each.raider.isAddedToLevel()) {
                return each;
            }
            each.raider.goesOnFrom(each.was);
            return new Sent(each.raider, each.since, null);
        });
        double left = sent.stream().mapToDouble(each -> each.raider.getHealth() / each.raider.getMaxHealth()).sum();
        bar.setProgress(Mth.clamp((float) left / WAVES.get(wave - 1).size(), 0.0F, 1.0F));
        if (sent.isEmpty()) {
            if (wave >= WAVES.size()) {
                win(souls);
            } else {
                wait = REST_TICKS;
                tell("wave_over");
            }
            return;
        }
        if (souls.isEmpty()) {
            return;
        }
        if (waveAge % 40 == 0) {
            for (Sent each : List.copyOf(sent)) {
                if (lost(each)) {
                    comeAgain(each, souls.getFirst());
                } else {
                    press(each.raider, souls);
                }
            }
        }
        if (waveAge == LIT_TICKS) {
            sent.forEach(each -> each.raider.addEffect(new MobEffectInstance(MobEffects.GLOWING, LATE_TICKS, 0, false, false)));
        } else if (waveAge >= LATE_TICKS) {
            end(false);
        }
    }

    /** Whether it kneels, or has gone, or died: not one whose chunk went from under it. */
    private static boolean beaten(Raider raider) {
        return raider.isBeaten() || raider.isRemoved() && raider.getRemovalReason() != Entity.RemovalReason.UNLOADED_TO_CHUNK;
    }

    /** Whether its chunk went from under it, or its tear did before it fell out. */
    private boolean lost(Sent each) {
        return each.raider.isRemoved() || waveAge - each.since > LANDED_BY && !each.raider.isAddedToLevel();
    }

    /** One that is lost comes out of another tear, as far into its fight as it was; its first tear lets nobody fall any more. */
    private void comeAgain(Sent lost, ServerPlayer soul) {
        Raider again = make(lost.raider.getType());
        if (open(soul, List.of(again))) {
            lost.raider.discard();
            sent.remove(lost);
            sent.add(new Sent(again, waveAge, lost.was != null ? lost.was : lost.raider));
        }
    }

    /** One who has nobody in mind goes for the nearest soul, seen or not. */
    private static void press(Raider raider, List<ServerPlayer> souls) {
        if (raider.getTarget() == null || !raider.getTarget().isAlive()) {
            souls.stream().filter(raider::canAttack)
                    .min((a, b) -> Double.compare(a.distanceToSqr(raider), b.distanceToSqr(raider))).ifPresent(raider::setTarget);
        }
    }

    /** Whoever fights it: the souls there that they would go for. */
    public List<ServerPlayer> souls() {
        return level.getPlayers(each -> each.position().closerThan(centre, REACH) && fights(each));
    }

    /** Sends the next wave, out of one tear. Whether there was room for it. */
    private boolean send(List<ServerPlayer> souls) {
        List<Raider> comes = new ArrayList<>();
        WAVES.get(wave).forEach(type -> comes.add(make(type.get())));
        if (!open(souls.get(level.random.nextInt(souls.size())), comes)) {
            return false;
        }
        waveAge = 0;
        comes.forEach(each -> sent.add(new Sent(each, 0, null)));
        wave++;
        bar.setName(Component.translatable("event.bleach.grimmjow_raid.wave", wave, WAVES.size()));
        return true;
    }

    private Raider make(EntityType<?> type) {
        Raider raider = (Raider) type.create(level);
        raider.setUp(ArrancarRank.NONE, level.random, ArrancarNpc.NEVER);
        return raider;
    }

    /** Opens a tear about this soul that lets these fall, over open ground or any floor near. False if there is none. */
    private boolean open(ServerPlayer soul, List<Raider> comes) {
        EntityType<?> type = comes.getLast().getType();
        float scale = (float) comes.stream().mapToDouble(Raider::getScale).max().orElse(1.0);
        Vec3 spot = SpawnSpots.openGround(level, soul, type, scale, nearest, furthest, TRIES, RISE);
        if (spot == null) {
            spot = SpawnSpots.floorNear(level, soul, type, Math.min(4.0, nearest), furthest, TRIES, RISE);
        }
        if (spot == null) {
            return false;
        }
        Vec3 at = spot.add(0.0, SpawnSpots.clearAbove(level, type, scale, spot, HIGH), 0.0);
        return level.addFreshEntity(GargantaRift.arrival(level, at, level.getGameTime(), List.of(), soul, GargantaEvents.ARRIVAL_SIZE)
                .carrying(comes));
    }

    // ---- Its end ----

    private void win(List<ServerPlayer> souls) {
        for (ServerPlayer soul : souls) {
            SoulData data = SoulLogic.get(soul);
            SoulLogic.grow(data, HollowLogic.killGrowth(WORTH, data.maxReiryoku(), false));
            soul.giveExperiencePoints(EXPERIENCE);
            Milestones.grant(soul, Milestones.GRIMMJOW_RAID);
        }
        end(true);
        // One more tear high above, for him they came without: he looks down, if he is up, and goes.
        if (!souls.isEmpty() && !EspadaKeeper.away(level.getServer(), Grimmjow.ROW.seat(), level.getServer().overworld().getGameTime())) {
            level.addFreshEntity(GargantaRift.arrival(level, souls.getFirst().position().add(0.0, LAST_HIGH, 0.0), level.getGameTime(),
                    List.of(), null, LAST_SIZE));
            Component said = Component.translatable("chat.type.text", ModEntities.GRIMMJOW.get().getDescription(),
                    Component.translatable("message.bleach.grimmjow_raid.grimmjow"));
            about().forEach(each -> each.sendSystemMessage(said));
        }
    }

    /** Ends it now: whoever is left of them goes back through a tear, and those about are told how it went. */
    public void end(boolean won) {
        if (over) {
            return;
        }
        over = true;
        for (Sent each : sent) {
            if (each.raider.isAddedToLevel()) {
                each.raider.depart();
            } else {
                each.raider.discard(); // Its tear lets nobody fall.
            }
        }
        sent.clear();
        tell(won ? "won" : "lost");
        bar.removeAllPlayers();
    }

    public boolean over() {
        return over;
    }

    /** How many waves have come. */
    public int wave() {
        return wave;
    }

    /** Those of its last wave not yet beaten, on their way or here. */
    public List<Raider> raiders() {
        return sent.stream().map(Sent::raider).toList();
    }

    private void show() {
        List<ServerPlayer> about = about();
        for (ServerPlayer shown : List.copyOf(bar.getPlayers())) {
            if (about.stream().noneMatch(each -> each == shown)) {
                bar.removePlayer(shown);
            }
        }
        about.forEach(bar::addPlayer);
    }

    /** Everyone about who sees spirits: nobody else would know what is going on. */
    private List<ServerPlayer> about() {
        return level.getPlayers(each -> each.position().closerThan(centre, REACH) && SoulLogic.seesSpirits(each));
    }

    private void tell(String key) {
        about().forEach(each -> each.sendSystemMessage(Component.translatable("message.bleach.grimmjow_raid." + key)
                .withStyle(ChatFormatting.GRAY)));
    }
}
