package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * One of the little stories of Karakura Town ({@link TownStories}) as it happens to one soul: who plays in it, how far it
 * has got, and the bar that says what to do and which way to go. It is played in {@link TownTales}. Kept in memory only and
 * none of its cast saved: a soul that logs off in the middle, or is gone from the town for a minute, asks for it again.
 */
abstract class TownStory {
    /** How long the soul may be out of the town, and how far outside still counts as in it. */
    static final int AWAY_TICKS = 1200, MARGIN = 48;
    /** No part of a story lasts longer. */
    static final int STAGE_TICKS = 24_000;
    /** How near one has to come to be spoken to. */
    static final double SPEAKS = 6.0;
    /** The health of a ghost in a story, more than a Plus has, so that there is time to save it. */
    static final double GHOST_HEALTH = 60.0;
    private static final double DROP_NEAREST = 7.0, DROP_FURTHEST = 20.0;
    private static final int DROP_TRIES = 30, DROP_RISE = 3, DROP_HEIGHT = 5, DROP_TICKS = 200;

    final ServerLevel level;
    final BlockPos corner;
    final TownStories.Tale tale;
    private final UUID soul;
    private final ServerBossEvent bar;
    /** What has got to go when it ends. */
    private final List<Entity> cast = new ArrayList<>();
    private final List<Hollow> hollows = new ArrayList<>();
    private int stage, age, away, beaten, came, droppedAt;
    private boolean over;
    /** The ghost it is about, if it is about one and the ghost has come. */
    @Nullable
    PlusSpirit ghost;

    TownStory(TownStories.Tale tale, ServerPlayer soul, BlockPos corner) {
        this.tale = tale;
        this.level = soul.serverLevel();
        this.corner = corner;
        this.soul = soul.getUUID();
        this.bar = new ServerBossEvent(tale.title(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        bar.addPlayer(soul);
    }

    // ---- What a tale fills in ----

    /** One tick of this part of it, {@link #age} ticks in. */
    abstract void play(ServerPlayer player);

    /** Where to go now, or null for nowhere. */
    @Nullable
    abstract Vec3 aim();

    /** The soul has used its hand, with whatever is in it, on one of the cast. True if that was all there is to it. */
    abstract boolean touched(ServerPlayer player, Entity whom);

    /** How full the bar is. */
    float progress() {
        return 1.0F;
    }

    /** What the bar's line names beside the way. */
    Object[] details() {
        return new Object[0];
    }

    /** Whether its ghost has nothing left to fear, and may be sent on. */
    boolean freed() {
        return false;
    }

    /** What else has to go when it is over before its good end. */
    void cleared() {
    }

    // ---- Its course ----

    /** One tick of it. */
    final void tick() {
        ServerPlayer player = player();
        if (over) {
            return;
        }
        if (player == null) {
            end();
            return;
        }
        // Fallen, in another world or too far off: it waits a while.
        boolean out = player.level() != level || !TownTrouble.fights(player)
                || KarakuraPlan.out(player.getBlockX() - corner.getX(), player.getBlockZ() - corner.getZ()) > MARGIN;
        away = out ? away + 1 : 0;
        if (away >= AWAY_TICKS || age > STAGE_TICKS || level.getDifficulty() == Difficulty.PEACEFUL) {
            tell(player, "broken");
            end();
            return;
        }
        if (ghost != null && !ghost.isDeparting() && !ghost.isAlive()) {
            if (ghost.isDeadOrDying()) {
                tell(player, "lost");
                end();
                return;
            }
            // Gone with its chunk: it is there again once that is.
            ghost = null;
        }
        if (out) {
            return;
        }
        age++;
        if (!bar.getPlayers().contains(player)) {
            // Whoever comes back from death is another player to the bar.
            bar.removeAllPlayers();
            bar.addPlayer(player);
        }
        play(player);
        if (!over && age % 10 == 0) {
            show(player);
        }
    }

    @Nullable
    final ServerPlayer player() {
        return level.getServer().getPlayerList().getPlayer(soul);
    }

    final int stage() {
        return stage;
    }

    /** Ticks into this part of it. */
    final int age() {
        return age;
    }

    /** This tick does not count: somebody it needs is not there. */
    final void hold() {
        age--;
    }

    /** On to this part of it. */
    final void go(int to) {
        stage = to;
        age = 0;
        beaten = 0;
        came = 0;
        droppedAt = 0;
    }

    final boolean over() {
        return over;
    }

    private void show(ServerPlayer player) {
        bar.setName(line(player));
        bar.setProgress(Mth.clamp(progress(), 0.0F, 1.0F));
        Vec3 aim = aim();
        if (aim != null && !player.position().closerThan(aim, 3.0)) {
            // A thread of light over whom or what it is after.
            level.sendParticles(player, ParticleTypes.END_ROD, true, aim.x, aim.y + 3.0, aim.z, 3, 0.05, 0.8, 0.05, 0.0);
        }
    }

    /** What there is to do now, and which way that is. */
    final MutableComponent line(ServerPlayer player) {
        MutableComponent line = Component.translatable(tale.words("event", stage), details());
        Vec3 aim = aim();
        double dx = aim == null ? 0.0 : aim.x - player.getX(), dz = aim == null ? 0.0 : aim.z - player.getZ(), far = Math.hypot(dx, dz);
        return far < 8.0 ? line : Component.translatable("event.bleach.karakura.story.way", line,
                ShinigamiLogic.roundedDistance(far, 5L), Component.translatable(ShinigamiLogic.compassKey(dx, dz)));
    }

    /** It is over now, however it went: the cast goes. */
    final void end() {
        if (over) {
            return;
        }
        over = true;
        bar.removeAllPlayers();
        cast.stream().filter(one -> !(one instanceof PlusSpirit plus && plus.isDeparting())).forEach(Entity::discard);
        for (Hollow hollow : hollows) {
            if (hollow.isAddedToLevel()) {
                hollow.depart();
            } else {
                hollow.discard();
            }
        }
        cleared();
    }

    /** It has come to its good end. */
    final void finish(ServerPlayer player) {
        end();
        TownStories.told(player, tale);
    }

    // ---- What they say ----

    /** One of them says a line of this tale to the soul. */
    final void say(ServerPlayer player, Component who, String line) {
        player.sendSystemMessage(Component.translatable("chat.type.text", who, Component.translatable(tale.words("message", line))));
    }

    final void say(ServerPlayer player, Entity who, String line) {
        say(player, who.getDisplayName(), line);
    }

    /** What happens, in nobody's voice. */
    final void tell(ServerPlayer player, String line) {
        String key = line.equals("broken") || line.equals("lost") ? "message.bleach.karakura.story." + line : tale.words("message", line);
        player.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    // ---- Who plays in it ----

    /** This place of the town, in its own terms, in the world. */
    final Vec3 at(BlockPos place) {
        return Vec3.atBottomCenterOf(corner.offset(place));
    }

    /** Whether the soul is within speaking distance of this. */
    static boolean near(ServerPlayer player, @Nullable Entity whom) {
        return whom != null && player.closerThan(whom, SPEAKS);
    }

    /** Puts one of the cast into the world, at the nearest free spot to this. False if the land there is not awake, or full. */
    final boolean enter(Entity one, Vec3 place) {
        if (!level.isPositionEntityTicking(BlockPos.containing(place))) {
            return false;
        }
        BlockPos middle = BlockPos.containing(place);
        for (BlockPos each : BlockPos.withinManhattan(middle, 2, 2, 2)) {
            if (each.getY() >= middle.getY()) {
                one.moveTo(each.getX() + 0.5, each.getY(), each.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                if (level.noCollision(one)) {
                    cast.add(one);
                    return level.addFreshEntity(one);
                }
            }
        }
        return false;
    }

    /** The ghost it is about, who is there from now on; or null as long as nobody can be. */
    @Nullable
    final PlusSpirit haunt(Vec3 place, TownLook look, int radius) {
        if (ghost == null) {
            PlusSpirit plus = ModEntities.PLUS.get().create(level);
            if (plus == null) {
                return null;
            }
            EventHooks.finalizeMobSpawn(plus, level, level.getCurrentDifficultyAt(BlockPos.containing(place)), MobSpawnType.EVENT, null);
            plus.setTale();
            plus.setTownLook(look);
            plus.setCustomName(Component.translatable(tale.words("message", "ghost")));
            plus.startChain(1.0F);
            plus.getAttribute(Attributes.MAX_HEALTH).setBaseValue(GHOST_HEALTH);
            plus.setHealth(plus.getMaxHealth());
            plus.bindTo(BlockPos.containing(place), radius);
            if (enter(plus, place)) {
                ghost = plus;
            }
        }
        return ghost;
    }

    /**
     * The ghost, with nothing left to fear, is sent on: by Konsō from a soul that can perform it ({@link ShinigamiEvents#konsoPlus}
     * does it once this says false), and else it finds the way by itself.
     */
    final boolean sendOn(ServerPlayer player) {
        if (ShinigamiLogic.canPerformKonso(SoulLogic.get(player), level.getGameTime())) {
            if (player.isSecondaryUseActive() && player.getMainHandItem().is(BleachTags.ZANPAKUTO)) {
                return false;
            }
            hint(player, "message.bleach.karakura.story.konso");
        } else if (ghost != null) {
            ghost.startDeparture(PlusSpirit.RISING);
        }
        return true;
    }

    /** It stands still and looks at the soul that is near it, so that it is easy to send on. */
    final void waits(ServerPlayer player, @Nullable PlusSpirit one) {
        if (near(player, one) && !one.isDeparting()) {
            one.getNavigation().stop();
            one.getLookControl().setLookAt(player);
            if (age % 40 == 0) {
                hint(player, "message.bleach.karakura.story." + (ShinigamiLogic.canPerformKonso(SoulLogic.get(player), level.getGameTime()) ? "konso" : "bye"));
            }
        }
    }

    private static void hint(ServerPlayer player, String line) {
        player.displayClientMessage(Component.translatable(line).withStyle(ChatFormatting.AQUA), true);
    }

    // ---- What hunts them ----

    /** The Hollows of it that are in the world, or on their way into it. */
    final List<Hollow> hollows() {
        return hollows;
    }

    /** How many of this part's Hollows have been beaten. */
    final int beaten() {
        return beaten;
    }

    /**
     * A tick of a hunt by so many Hollows of the kind this picks, so many at a time. True once all are beaten. One that goes
     * unbeaten, with its chunk or its tear, comes again.
     */
    final boolean hunt(ServerPlayer player, int many, int atOnce, Supplier<Hollow> next) {
        for (Hollow hollow : List.copyOf(hollows)) {
            if (hollow.isDeadOrDying()) {
                hollows.remove(hollow);
                beaten++;
            } else if (hollow.isRemoved()) {
                hollows.remove(hollow);
                came--;
            } else if (!hollow.isAddedToLevel() && age - droppedAt > DROP_TICKS) {
                // It went with its tear.
                hollow.discard();
            }
        }
        if (beaten >= many) {
            return true;
        }
        if (came < many && hollows.size() < atOnce && age % 30 == 0) {
            Hollow hollow = next.get();
            if (hollow != null) {
                joins(hollow);
            }
        }
        if (age % 40 == 0) {
            press(player);
        }
        if (age == 1200) {
            hollows.forEach(each -> each.addEffect(new MobEffectInstance(MobEffects.GLOWING, STAGE_TICKS, 0, false, false)));
        }
        return false;
    }

    /** Whichever of them has nobody in mind, or a soul it can't get at, goes for the ghost, or for the soul if there is none. */
    private void press(ServerPlayer player) {
        LivingEntity prey = ghost != null && ghost.isAlive() ? ghost : player;
        for (Hollow each : hollows) {
            LivingEntity after = each.getTarget();
            if (each.isAddedToLevel() && (after == null || !after.isAlive()
                    || after instanceof Player && (!after.closerThan(each, 16.0) || !each.hasLineOfSight(after)))) {
                each.setTarget(prey);
            }
        }
    }

    /** One of this kind drops out of a tear near this one, or null if there is no room for it now. */
    @Nullable
    final Hollow drop(Entity about, HollowKind kind) {
        EntityType<? extends Hollow> type = ModEntities.hollowType(kind);
        Vec3 landing = SpawnSpots.openGround(level, about, type, kind.scaleMax, DROP_NEAREST, DROP_FURTHEST, DROP_TRIES, DROP_RISE);
        Hollow hollow = landing == null ? null : type.create(level);
        if (hollow == null) {
            return null;
        }
        // At its biggest until it drops and rolls its size, so the tear seeks room enough for it.
        hollow.applySpawnStats(level.getDifficulty(), kind.scaleMax);
        hollow.setRaider();
        Vec3 at = landing.add(0.0, SpawnSpots.clearAbove(level, type, kind.scaleMax, landing, DROP_HEIGHT), 0.0);
        return level.addFreshEntity(GargantaRift.arrival(level, at, level.getGameTime(), List.of(), null, GargantaEvents.riftSize(kind))
                .carrying(List.of(hollow))) ? hollow : null;
    }

    /** One more Hollow of it, on its way into the world or there already. */
    final void joins(Hollow hollow) {
        hollows.add(hollow);
        came++;
        droppedAt = age;
    }

    /** Black smoke and a howl where this one stands. */
    final void turning(Entity one) {
        SpiritSenses.particles(level, ParticleTypes.SQUID_INK, one.getX(), one.getY(0.5), one.getZ(), 12, 0.4, 0.6, 0.4, 0.05);
        SpiritSenses.play(one, SoundEvents.CHAIN_BREAK, one.getSoundSource(), 1.0F, 0.6F, false);
    }
}
