package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.SnowKid;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.squad.SquadStars;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A snowball fight of two sides on the pitch by the river, while it snows on the town ({@link SnowPitch}). Whoever clicks a fort is of its
 * side; children of the town join until both sides are as many. Each snowball that hits one of the others is a point, and whoever was hit
 * cannot be again for a moment. There is one fight at a time, and nothing of it is saved but who has won how often.
 */
public final class SnowBattle {
    /** How long others may still join, how long it lasts, and how long is cheered, in ticks. */
    public static final int WAITS = 240, LASTS = 1800, CHEERS = 100;
    /** How long whoever was hit is left in peace, in ticks. */
    public static final int WHITE = 30;
    /** How many there are on each side at least, and at most. */
    public static final int LEAST = 3, MOST = 8;
    /** With how many snowballs one begins, and how many hits in one fight are a feat. */
    private static final int BALLS = 16, FEAT = 10;
    /** How far one may go from the pitch, and for how long, in ticks. */
    private static final double FAR = 10.0;
    private static final int AWAY = 160;

    @Nullable
    private static SnowBattle on;

    /** Somebody in it. */
    private static final class Fighter {
        private SnowSide side;
        private long white;
        private int hits, away;

        private Fighter(SnowSide side) {
            this.side = side;
        }
    }

    /** What a snowball does to somebody: nothing that this fight knows of, fly past a friend, no more than make a mess, or a point. */
    public enum Strike {
        NONE, PASSES, MESS, POINT
    }

    private enum Part {
        WAIT, FIGHT, CHEER
    }

    private final ServerLevel town;
    private final BlockPos corner;
    private final Map<UUID, Fighter> fighters = new LinkedHashMap<>();
    private final List<SnowKid> kids = new ArrayList<>();
    private final int[] points = new int[SnowSide.values().length];
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    private Part part = Part.WAIT;
    private int left = WAITS;

    private SnowBattle(ServerLevel town, BlockPos corner) {
        this.town = town;
        this.corner = corner;
    }

    // ---- Who is in it ----

    /** The side this one is on, or null if it is in none. */
    @Nullable
    public static SnowSide side(Entity one) {
        Fighter fighter = on == null ? null : on.fighters.get(one.getUUID());
        return fighter == null ? null : fighter.side;
    }

    /** Whether one is fought right now. */
    public static boolean fights() {
        return on != null && on.part == Part.FIGHT;
    }

    /** Whether one is fought, or its winners are cheered. */
    public static boolean begun() {
        return on != null && on.part != Part.WAIT;
    }

    /** The one this child of the town is in, or null. */
    @Nullable
    public static SnowBattle of(SnowKid kid) {
        return on != null && on.kids.contains(kid) ? on : null;
    }

    /** What each side has, or null if none is on. For tests. */
    @Nullable
    public static int[] points() {
        return on == null ? null : on.points.clone();
    }

    public static List<SnowKid> kids() {
        return on == null ? List.of() : List.copyOf(on.kids);
    }

    /** Lets this player in on this side, and begins one if none is on; or says why not. */
    @Nullable
    public static Component join(ServerPlayer player, SnowSide side) {
        ServerLevel town = player.server.overworld();
        SnowGround.Fall fall = SnowGround.in(town);
        int age = SnowDay.age(town);
        if (fall == null || player.level() != town || Duel.isGuest(player) || player.isSpectator() || !player.isAlive()) {
            return say("not_now");
        }
        if (on == null) {
            if (age < SnowCourse.COVERED || age + WAITS + LASTS > SnowCourse.FALLS) {
                return say(age < SnowCourse.COVERED ? "more_snow" : "melts");
            }
            on = new SnowBattle(town, fall.corner());
            on.cry(SoundEvents.NOTE_BLOCK_BELL, 1.0F);
            for (ServerPlayer other : town.players()) {
                if (other != player && on.near(other)) {
                    other.sendSystemMessage(say("calls", player.getDisplayName()).withStyle(ChatFormatting.AQUA));
                }
            }
        }
        return on.enter(player, side);
    }

    @Nullable
    private Component enter(ServerPlayer player, SnowSide side) {
        Fighter fighter = fighters.get(player.getUUID());
        if (part != Part.WAIT) {
            return fighter != null ? null : say("is_on", Math.max(1, (left + (part == Part.FIGHT ? CHEERS : 0)) / 20));
        }
        if (fighter != null && fighter.side == side) {
            return null;
        }
        if (fighters.values().stream().filter(one -> one.side == side).count() >= MOST) {
            return say("full", side.title());
        }
        if (fighter == null) {
            fighters.put(player.getUUID(), new Fighter(side));
            bar.addPlayer(player);
        } else {
            fighter.side = side;
        }
        show();
        for (ServerPlayer other : players()) {
            other.sendSystemMessage(say("joins", player.getDisplayName(), side.title()).withStyle(ChatFormatting.WHITE));
        }
        return null;
    }

    private List<ServerPlayer> players() {
        return fighters.keySet().stream().map(id -> town.getServer().getPlayerList().getPlayer(id)).filter(Objects::nonNull).toList();
    }

    private boolean near(ServerPlayer player) {
        return player.level() == town && SnowPitch.out(player.getX() - corner.getX(), player.getZ() - corner.getZ()) <= 48.0;
    }

    private void leave(UUID id, @Nullable ServerPlayer player, String why) {
        fighters.remove(id);
        if (player != null) {
            bar.removePlayer(player);
            player.sendSystemMessage(say(why).withStyle(ChatFormatting.AQUA));
        }
        if (part == Part.FIGHT && !players().isEmpty()) {
            fill();
        }
        show();
    }

    /** Tells every client who is on which side, which they see by the scarves. */
    private void show() {
        Map<UUID, SnowSide> sides = new HashMap<>();
        fighters.forEach((id, fighter) -> sides.put(id, fighter.side));
        town.getServer().getPlayerList().getPlayers().forEach(player -> BleachNetwork.sendSnowSides(player, sides, part != Part.WAIT));
    }

    /** The server has stopped. */
    static void forget() {
        on = null;
    }

    /** Somebody has come into the game, and sees who is on which side if one is on. */
    static void greet() {
        if (on != null) {
            on.show();
        }
    }

    // ---- Its course ----

    /** One tick of the town, while it snows there. */
    static void tick() {
        if (on != null) {
            on.pass();
        }
    }

    /** Ends the one that is on, at once and without a winner. Public for tests. */
    public static void stop() {
        if (on != null) {
            on.clear();
        }
    }

    private void pass() {
        left--;
        for (UUID id : List.copyOf(fighters.keySet())) {
            Fighter fighter = fighters.get(id);
            if (kids.stream().anyMatch(kid -> kid.getUUID().equals(id))) {
                continue;
            }
            ServerPlayer player = town.getServer().getPlayerList().getPlayer(id);
            if (player == null || !player.isAlive() || player.isSpectator() || player.level() != town || Duel.isGuest(player)) {
                leave(id, player, "left");
                continue;
            }
            boolean far = SnowPitch.out(player.getX() - corner.getX(), player.getZ() - corner.getZ()) > FAR;
            fighter.away = far && part != Part.CHEER ? fighter.away + 1 : 0;
            if (fighter.away >= AWAY) {
                leave(id, player, "left");
            } else if (fighter.away % 20 == 1) {
                player.displayClientMessage(say("come_back", (AWAY - fighter.away) / 20 + 1).withStyle(ChatFormatting.RED), true);
            }
        }
        if (players().isEmpty()) {
            clear();
            return;
        }
        switch (part) {
            case WAIT -> {
                bar.setProgress(Mth.clamp((float) left / WAITS, 0.0F, 1.0F));
                bar.setName(say("starts", left / 20 + 1));
                if (left <= 60 && left > 0 && left % 20 == 0) {
                    cry(SoundEvents.NOTE_BLOCK_HAT, 1.0F);
                }
                if (left <= 0) {
                    begin();
                }
            }
            case FIGHT -> {
                bar.setProgress(Mth.clamp((float) left / LASTS, 0.0F, 1.0F));
                if (left % 20 == 0) {
                    tally();
                    if (left <= 100 && left > 0) {
                        cry(SoundEvents.NOTE_BLOCK_HAT, 1.4F);
                    }
                }
                if (left <= 0) {
                    end();
                }
            }
            case CHEER -> {
                SnowSide best = best();
                for (SnowKid kid : kids) {
                    if (side(kid) == best && left % 12 == 0) {
                        kid.cheers();
                    }
                }
                if (left <= 0) {
                    clear();
                }
            }
        }
    }

    private void begin() {
        part = Part.FIGHT;
        left = LASTS;
        fill();
        for (ServerPlayer player : players()) {
            Fighter fighter = fighters.get(player.getUUID());
            if (player.getMainHandItem().isEmpty()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, BALLS));
            } else if (!player.getInventory().contains(new ItemStack(Items.SNOWBALL))) {
                player.getInventory().add(new ItemStack(Items.SNOWBALL, BALLS));
            }
            title(player, say("go"), say("go.sub", fighter.side.other().title()));
        }
        bar.setColor(BossEvent.BossBarColor.WHITE);
        tally();
        show();
        cry(SoundEvents.NOTE_BLOCK_PLING, 1.6F);
    }

    /** Children of the town come until both sides are as many, and there are enough of them: as it begins, and for a player who leaves. */
    private void fill() {
        int many = LEAST;
        for (SnowSide side : SnowSide.values()) {
            many = Math.max(many, count(side));
        }
        SnowMark mark = SnowMark.get(town);
        // The more often the best of them has won, the better the children throw.
        int skill = players().stream().mapToInt(player -> mark.won(player)).max().orElse(0), look = town.random.nextInt(4);
        for (SnowSide side : SnowSide.values()) {
            List<Integer> spots = free(side, null);
            for (int kid = count(side), place = 0; kid < many; kid++, place++) {
                int at = spots.get(place % spots.size());
                SnowPitch.Spot spot = SnowPitch.SPOTS.get(at);
                SnowKid child = ModEntities.SNOW_KID.get().create(town);
                child.moveTo(corner.getX() + spot.x(), corner.getY() + SnowPitch.GRASS, corner.getZ() + spot.z(), side.north() ? 0.0F : 180.0F, 0.0F);
                child.plays(side, look++ % 4, skill < 2 ? 1 : skill < 6 ? 2 : 3, at, corner);
                kids.add(child);
                fighters.put(child.getUUID(), new Fighter(side));
                town.addFreshEntity(child);
                SnowPlay.puff(town, child.position().add(0.0, 0.8, 0.0), 20);
            }
        }
    }

    /** The spots of this half where no other child is or goes, and no player of this side stands; all of them if there is none. */
    public static List<Integer> free(SnowSide side, @Nullable SnowKid asks) {
        List<Integer> spots = SnowPitch.spots(side.north());
        if (on == null) {
            return spots;
        }
        List<ServerPlayer> mates = on.players().stream().filter(player -> side(player) == side).toList();
        List<Integer> free = spots.stream().filter(spot -> on.kids.stream().noneMatch(kid -> kid != asks && kid.spot() == spot) && mates.stream().noneMatch(mate -> on.crowds(mate, spot))).toList();
        return free.isEmpty() ? spots : free;
    }

    /** Whether who stands at this spot is in this player's way. */
    private boolean crowds(ServerPlayer player, int spot) {
        return Math.hypot(player.getX() - corner.getX() - SnowPitch.SPOTS.get(spot).x(), player.getZ() - corner.getZ() - SnowPitch.SPOTS.get(spot).z()) < 1.6;
    }

    private int count(SnowSide side) {
        return (int) fighters.values().stream().filter(fighter -> fighter.side == side).count();
    }

    private MutableComponent score() {
        return Component.empty().append(SnowSide.RED.title()).append(" " + points[SnowSide.RED.ordinal()] + " : " + points[SnowSide.BLUE.ordinal()] + " ").append(SnowSide.BLUE.title());
    }

    private void tally() {
        int seconds = Math.max(0, left / 20);
        bar.setName(score().append("   " + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60));
        SnowSide best = best();
        bar.setColor(best == null ? BossEvent.BossBarColor.WHITE : best.bar());
    }

    /** The side that has more points, or null. */
    @Nullable
    private SnowSide best() {
        int red = points[SnowSide.RED.ordinal()], blue = points[SnowSide.BLUE.ordinal()];
        return red == blue ? null : red > blue ? SnowSide.RED : SnowSide.BLUE;
    }

    /**
     * A snowball has hit this one: whether that counts.
     *
     * @param thrower who threw it, or null
     */
    static Strike strikes(Entity hit, @Nullable LivingEntity thrower) {
        if (on == null || thrower == null) {
            return Strike.NONE;
        }
        Fighter victim = on.fighters.get(hit.getUUID()), by = on.fighters.get(thrower.getUUID());
        if (victim == null || by == null) {
            return Strike.NONE;
        }
        long now = on.town.getGameTime();
        if (victim.side == by.side) {
            return Strike.PASSES;
        }
        if (on.part != Part.FIGHT || victim.white > now) {
            return Strike.MESS;
        }
        victim.white = now + WHITE;
        by.hits++;
        on.points[by.side.ordinal()]++;
        on.tally();
        on.town.sendParticles(ParticleTypes.SNOWFLAKE, hit.getX(), hit.getY(0.6), hit.getZ(), 24, 0.35, 0.5, 0.35, 0.03);
        if (thrower instanceof ServerPlayer player) {
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.2F);
            if (by.hits == FEAT) {
                Milestones.grant(player, Milestones.SNOW_FIGHT_TEN);
            }
        }
        return Strike.POINT;
    }

    /** Whether this one was hit a moment ago. */
    public static boolean isWhite(Entity one) {
        Fighter fighter = on == null ? null : on.fighters.get(one.getUUID());
        return fighter != null && fighter.white > on.town.getGameTime();
    }

    private void end() {
        part = Part.CHEER;
        left = CHEERS;
        SnowSide best = best();
        SnowMark mark = SnowMark.get(town);
        for (ServerPlayer player : players()) {
            Fighter fighter = fighters.get(player.getUUID());
            title(player, best == null ? say("draw") : say(best == fighter.side ? "won" : "lost").withStyle(best == fighter.side ? ChatFormatting.GOLD : ChatFormatting.AQUA), score());
            player.sendSystemMessage(say("hits", fighter.hits, score()).withStyle(ChatFormatting.AQUA));
            // Who only stood by has not won.
            if (best == fighter.side && fighter.hits > 0) {
                Milestones.grant(player, Milestones.SNOW_FIGHT);
                SquadStars.earn(player, 1);
                if (mark.wins(player)) {
                    player.sendSystemMessage(say("prize").withStyle(ChatFormatting.YELLOW));
                    player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.SNOW_DOLL.get()));
                }
            }
        }
        bar.setName(score());
        show();
        cry(SoundEvents.NOTE_BLOCK_BELL, 1.5F);
        if (best != null) {
            for (UUID id : fighters.keySet()) {
                if (fighters.get(id).side == best && town.getEntity(id) instanceof Entity one) {
                    town.sendParticles(ParticleTypes.FIREWORK, one.getX(), one.getY() + 2.0, one.getZ(), 12, 0.3, 0.3, 0.3, 0.1);
                }
            }
        }
    }

    private void clear() {
        on = null;
        bar.removeAllPlayers();
        for (SnowKid kid : kids) {
            if (!kid.isRemoved()) {
                SnowPlay.puff(town, kid.position().add(0.0, 0.8, 0.0), 20);
                kid.discard();
            }
        }
        town.getServer().getPlayerList().getPlayers().forEach(player -> BleachNetwork.sendSnowSides(player, Map.of(), false));
    }

    private void cry(Holder<SoundEvent> sound, float pitch) {
        for (ServerPlayer player : players()) {
            player.playNotifySound(sound.value(), SoundSource.RECORDS, 1.0F, pitch);
        }
    }

    private static void title(ServerPlayer player, Component title, Component sub) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 15));
        player.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    static MutableComponent say(String what, Object... with) {
        return Component.translatable("message.bleach.snow_battle." + what, with);
    }
}
