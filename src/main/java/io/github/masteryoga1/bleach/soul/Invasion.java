package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BluePillar;
import io.github.masteryoga1.bleach.entity.HellGate;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * An invasion of the Wandenreich, come for one soul: pillars of blue flame rise about it and set down soldiers, in
 * {@link #WAVES} waves, each once the last has fallen, one of the {@link Sternritter} with the last. It is won when the last wave falls, by every soul that stands
 * there, and lost once none has stood within {@link #REACH} blocks of where it began for {@link #GONE_TICKS}. It is kept
 * in memory only, and its soldiers are never saved: a closed world ends it.
 */
public final class Invasion {
    /** How far from where it began it is fought. */
    public static final double REACH = 64.0;
    /** How many soldiers come in each wave for one soul; {@link #EACH_MORE} more for each other soul there. */
    static final int[] WAVES = {3, 5, 6};
    private static final int EACH_MORE = 2;
    /** Ticks from the call to the first wave, and from a wave's fall to the next. */
    public static final int FIRST_TICKS = 100, REST_TICKS = 100;
    /** Ticks with nobody there after which they go, and of one wave after which its last are lit up, and after which they go. */
    static final int GONE_TICKS = 600, LIT_TICKS = 1800, LATE_TICKS = 6000;
    /** How long the shadow they came out of stays open once they are beaten. */
    public static final int WON_SHADOW_TICKS = 1200;
    /** How far about a soul the pillars rise, the tries for each, and how far over or under it. */
    private static final double NEAREST = 9.0, FURTHEST = 20.0;
    private static final int TRIES = 24, RISE = 12;
    /** What standing it out is worth: the experience, and as the fall of one with this reiatsu. */
    private static final int EXPERIENCE = 150;
    private static final float WORTH = 1200.0F;

    private static final List<Invasion> ACTIVE = new ArrayList<>();

    private final ServerLevel level;
    private final Vec3 centre;
    private final double nearest, furthest;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("event.bleach.invasion"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<WandenreichQuincy> soldiers = new ArrayList<>();
    /** Those of its last wave whose chunk went from under them, as they were. */
    private final List<WandenreichQuincy> away = new ArrayList<>();
    /** The waves begun, how many the last one set down, and the ticks until the next, or since it came. */
    private int wave, sent, wait, waveAge, gone;
    private boolean over;
    /** Where the last of them that fell did. */
    @Nullable
    private Vec3 lastFell;

    private Invasion(ServerLevel level, Vec3 centre, int wait, double nearest, double furthest) {
        this.level = level;
        this.centre = centre;
        this.wait = wait;
        this.nearest = nearest;
        this.furthest = furthest;
    }

    public static void register(IEventBus bus) {
        bus.addListener(Invasion::onServerTick);
        bus.addListener(Invasion::onServerStopped);
    }

    // ---- Its beginning ----

    /** Why none can come for this soul here and now, or null if one can. */
    @Nullable
    public static Component refusal(Player soul) {
        if (soul.level().getDifficulty() == Difficulty.PEACEFUL) {
            return Component.translatable("message.bleach.invasion.peaceful");
        }
        if (WandenreichQuincy.passes(soul)) {
            return Component.translatable("message.bleach.invasion.their_own");
        }
        return soul.level() instanceof ServerLevel level && at(level, soul.position(), REACH * 2.0) != null
                ? Component.translatable("message.bleach.invasion.already") : null;
    }

    /** Begins one about this soul, its first wave this many ticks off; or null if none can come ({@link #refusal}). */
    @Nullable
    public static Invasion begin(ServerPlayer soul, int wait) {
        return begin(soul, wait, NEAREST, FURTHEST);
    }

    /** As {@link #begin(ServerPlayer, int)}, its pillars rising between these distances from a soul. */
    @Nullable
    public static Invasion begin(ServerPlayer soul, int wait, double nearest, double furthest) {
        if (refusal(soul) != null) {
            return null;
        }
        Invasion begun = new Invasion(soul.serverLevel(), soul.position(), wait, nearest, furthest);
        ACTIVE.add(begun);
        begun.tell("message.bleach.invasion.begins", ChatFormatting.AQUA);
        return begun;
    }

    /** The invasion fought within this distance of this place, or null. */
    @Nullable
    public static Invasion at(ServerLevel level, Vec3 place, double distance) {
        return ACTIVE.stream().filter(each -> !each.over && each.level == level && each.centre.closerThan(place, distance))
                .findFirst().orElse(null);
    }

    // ---- Its course ----

    private static void onServerTick(ServerTickEvent.Post event) {
        if (!ACTIVE.isEmpty()) {
            List.copyOf(ACTIVE).forEach(Invasion::tick);
            ACTIVE.removeIf(each -> each.over);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    private void tick() {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            end(false);
            return;
        }
        List<ServerPlayer> souls = souls();
        gone = souls.isEmpty() ? gone + 1 : 0;
        if (gone >= GONE_TICKS) {
            end(false);
            return;
        }
        for (WandenreichQuincy each : List.copyOf(soldiers)) {
            if (each.isRemoved() || !each.isAlive()) {
                soldiers.remove(each);
                // One whose chunk went from under it has not fallen: it comes again.
                if (each.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
                    away.add(each);
                } else {
                    lastFell = each.position();
                }
            }
        }
        if (level.getGameTime() % 20 == 0) {
            show();
        }
        bar.setProgress(sent == 0 ? 1.0F : Mth.clamp((soldiers.size() + away.size()) / (float) sent, 0.0F, 1.0F));
        if (souls.isEmpty()) {
            return;
        }
        if (wait > 0) {
            if (--wait == 0 && !send(souls)) {
                // Nowhere for even one of them to stand: tried again each second.
                wait = 20;
            }
            return;
        }
        if (!away.isEmpty() && level.getGameTime() % 20 == 0) {
            sendAgain(souls);
        }
        if (soldiers.isEmpty() && away.isEmpty()) {
            if (wave >= WAVES.length) {
                win(souls);
            } else {
                wait = REST_TICKS;
                tell("message.bleach.invasion.wave_over", ChatFormatting.GRAY);
            }
            return;
        }
        if (++waveAge % 40 == 0) {
            press(souls);
        }
        if (waveAge == LIT_TICKS) {
            soldiers.forEach(each -> each.addEffect(new MobEffectInstance(MobEffects.GLOWING, LATE_TICKS, 0, false, false)));
        } else if (waveAge == LATE_TICKS) {
            late();
        }
    }

    /** A wave drags on: a few stragglers go, and it is beaten; one hardly fought, or with its Sternritter left, has won. */
    private void late() {
        if ((soldiers.size() + away.size()) * 2 > sent || soldiers.stream().anyMatch(Sternritter.class::isInstance)) {
            end(false);
        } else {
            soldiers.forEach(WandenreichQuincy::withdraw);
        }
    }

    /** Those whose chunk went from under them come again, as they were, about these souls. */
    private void sendAgain(List<ServerPlayer> souls) {
        List<WandenreichQuincy> gone = List.copyOf(away);
        for (int i = 0; i < gone.size(); i++) {
            WandenreichQuincy one = (WandenreichQuincy) gone.get(i).getType().create(level);
            one.load(gone.get(i).saveWithoutId(new CompoundTag()));
            if (bring(souls.get(i % souls.size()), one, one instanceof Sternritter ? BluePillar.GREAT : BluePillar.SMALL)) {
                away.remove(gone.get(i));
            }
        }
    }

    /** Whoever fights it: the souls there that the soldiers would go for. */
    public List<ServerPlayer> souls() {
        return level.getPlayers(each -> each.isAlive() && HollowPlayerLogic.survivalRules(each)
                && each.position().closerThan(centre, REACH) && SoulLogic.seesSpirits(each)
                && (!WandenreichQuincy.passes(each) || soldiers.stream().anyMatch(soldier -> soldier.hunts(each))));
    }

    /** Sends the next wave about these souls. Returns whether at least one of it found where to stand. */
    private boolean send(List<ServerPlayer> souls) {
        int many = WAVES[wave] + (souls.size() - 1) * EACH_MORE;
        for (int i = 0; i < many; i++) {
            Soldat soldier = ModEntities.SOLDAT.get().create(level);
            soldier.become(i % 5 == 1 || i % 5 == 4 ? Soldat.Kind.BLADE : Soldat.Kind.ARCHER);
            bring(souls.get(i % souls.size()), soldier, BluePillar.SMALL);
        }
        if (wave == WAVES.length - 1 && BleachConfig.get(BleachConfig.INVASION_STERNRITTER)) {
            List<EntityType<? extends Sternritter>> knights = ModEntities.sternritter();
            bring(souls.get(0), knights.get(level.random.nextInt(knights.size())).create(level), BluePillar.GREAT);
        }
        if (soldiers.isEmpty()) {
            return false;
        }
        wave++;
        sent = soldiers.size();
        waveAge = 0;
        bar.setName(Component.translatable("event.bleach.invasion.wave", wave, WAVES.length));
        return true;
    }

    /** Raises a pillar about this soul that brings this one, on open ground or any floor near. False if there is none. */
    private boolean bring(ServerPlayer soul, WandenreichQuincy one, float halfWidth) {
        Vec3 spot = SpawnSpots.openGround(level, soul, one.getType(), nearest, furthest, TRIES, RISE);
        if (spot == null) {
            spot = SpawnSpots.floorNear(level, soul, one.getType(), Math.min(4.0, nearest), furthest, TRIES, RISE);
        }
        if (spot == null) {
            one.discard();
            return false;
        }
        one.setVisiting();
        one.moveTo(spot.x, spot.y, spot.z, (float) (Mth.atan2(soul.getZ() - spot.z, soul.getX() - spot.x)
                * Mth.RAD_TO_DEG) - 90.0F, 0.0F);
        one.setYHeadRot(one.getYRot());
        one.setTarget(soul);
        if (BluePillar.raise(level, spot, halfWidth, List.of(one)) == null) {
            return false;
        }
        soldiers.add(one);
        return true;
    }

    /** Whoever of them has nobody in mind goes for the nearest soul, seen or not. */
    private void press(List<ServerPlayer> souls) {
        for (WandenreichQuincy each : soldiers) {
            if (each.getTarget() == null || !each.getTarget().isAlive()) {
                souls.stream().filter(each::canAttack)
                        .min((a, b) -> Double.compare(a.distanceToSqr(each), b.distanceToSqr(each))).ifPresent(each::setTarget);
            }
        }
    }

    // ---- Its end ----

    private void win(List<ServerPlayer> souls) {
        for (ServerPlayer soul : souls) {
            SoulData data = SoulLogic.get(soul);
            SoulLogic.grow(data, HollowLogic.killGrowth(WORTH, data.maxReiryoku(), false));
            soul.giveExperiencePoints(EXPERIENCE);
            Milestones.grant(soul, Milestones.INVASION);
        }
        end(true);
        // The shadow they came out of stays open a while, for whoever would go after them.
        if (SchattenTravel.opensFrom(level.dimension())) {
            Stream.concat(Stream.ofNullable(lastFell), souls.stream().map(ServerPlayer::position))
                    .map(place -> HellGate.walkable(level, place)).filter(Objects::nonNull).findFirst()
                    .filter(place -> ShadowPool.open(level, place, WON_SHADOW_TICKS) != null)
                    .ifPresent(place -> tell("message.bleach.schatten.won", ChatFormatting.AQUA));
        }
        ReiokyuTravel.sendFor(souls);
    }

    /** Ends it now: whoever is left of it goes back into the shadows, and those about are told how it went. */
    public void end(boolean won) {
        if (over) {
            return;
        }
        over = true;
        soldiers.forEach(WandenreichQuincy::withdraw);
        soldiers.clear();
        away.forEach(WandenreichQuincy::withdraw);
        away.clear();
        tell(won ? "message.bleach.invasion.won" : "message.bleach.invasion.lost", won ? ChatFormatting.AQUA : ChatFormatting.GRAY);
        bar.removeAllPlayers();
    }

    public boolean over() {
        return over;
    }

    /** How many waves have come. */
    public int wave() {
        return wave;
    }

    /** Those of its last wave still alive, on their way in a pillar or here. */
    public List<WandenreichQuincy> soldiers() {
        return List.copyOf(soldiers);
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

    /** Everyone about: the empire's soldiers are flesh and blood, so the unaware see it too. */
    private List<ServerPlayer> about() {
        return level.getPlayers(each -> each.position().closerThan(centre, REACH));
    }

    private void tell(String key, ChatFormatting colour) {
        about().forEach(each -> each.sendSystemMessage(Component.translatable(key).withStyle(colour)));
    }
}
