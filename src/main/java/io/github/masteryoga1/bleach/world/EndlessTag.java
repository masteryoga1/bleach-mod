package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.NelFriend;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.NelBond;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Endless Tag, the game little Nel plays with Pesche and Dondochakka all over Hueco Mundo. Now and then the three come
 * running over the dunes to a soul that sees spirits, and play about it, one after the others and never done, until it asks
 * to join: then it is the one who chases, and who touches all three before the time is out has won, and is Nel's friend
 * ({@link NelBond}). One object of this class is three of them together, kept in memory only and moved from here.
 */
public final class EndlessTag {
    /** How long they stay about a soul that does nothing, and after a game, in ticks. */
    private static final int STAY_TICKS = 7200, AFTER_TICKS = 2400;
    /** How long after a game begins nobody can be caught yet. */
    public static final int HEAD_START = 40;
    /** How long one struck runs before all three are gone. */
    public static final int AWAY_TICKS = 80;
    /** How long whoever is touched among themselves stands before it chases. */
    private static final int COUNT_TICKS = 25;
    /** How near is a touch, over half of both widths; and how near a soul may come before they stop to look at it. */
    private static final double TOUCH = 0.45, SHY = 5.0;
    /** From how far off a blow is still a touch: an arm's and a blade's length. */
    private static final double ARM = 6.0;
    /** How far from the middle of their ground they run, and how far off the one who chases must be for them to rest. */
    private static final double KEEP = 13.0, REST = 15.0;
    /** How far from the soul they come from, and play; and how far off the last soul may be before they go. */
    private static final double FROM_LEAST = 34.0, FROM_MOST = 44.0, PLAY = 9.0, HEARD = 72.0;
    /** No others come to a soul this near three of them. */
    private static final double APART = 160.0;
    /** The open sand: well outside the wall of Las Noches. */
    private static final double OPEN = HuecoMundoPlan.WALL_OUTER_RADIUS + 16.0;
    private static final int TRIES = 8, SECOND = 20;

    private static final List<EndlessTag> BANDS = new ArrayList<>();

    private final ServerLevel level;
    private final List<NelFriend> three;
    private final Vec3 ground;
    private final double keep;
    private int stay = STAY_TICKS, it, count, away = -1, age;
    private boolean greeted;
    @Nullable
    private UUID chaser;
    /** Ticks since the soul's game began, and how many it has. */
    private int played, given;

    private EndlessTag(ServerLevel level, List<NelFriend> three, Vec3 ground, double keep) {
        this.level = level;
        this.three = three;
        this.ground = ground;
        this.keep = keep;
    }

    // ---- When they come ----

    public static void onServerTick(ServerTickEvent.Post event) {
        for (EndlessTag band : List.copyOf(BANDS)) {
            band.tick();
        }
        ServerLevel sands = event.getServer().getLevel(BleachWorlds.HUECO_MUNDO);
        int minutes = BleachConfig.get(BleachConfig.NEL_MINUTES);
        if (sands == null || minutes <= 0 || event.getServer().getTickCount() % SECOND != 0
                || !sands.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        for (ServerPlayer soul : List.copyOf(sands.players())) {
            if (sands.getRandom().nextInt(minutes * 60) == 0 && mayCome(soul)) {
                come(soul);
            }
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        BANDS.clear();
    }

    /** Whether three may come to this soul by themselves: it stands on the open sand, in no fight, and none are near. */
    public static boolean mayCome(ServerPlayer soul) {
        return watches(soul) && open(soul.getBlockX(), soul.getBlockZ()) && soul.getY() > soul.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, soul.getBlockX(), soul.getBlockZ()) - 1.0
                && soul.tickCount - soul.getLastHurtByMobTimestamp() > 200 && soul.tickCount - soul.getLastHurtMobTimestamp() > 200
                && !NelBond.of(soul).along() && near(soul.serverLevel(), soul.position(), APART) == null;
    }

    /** Whether this column is of the dunes they play on: Hueco Mundo's, well outside the wall of Las Noches. */
    public static boolean open(int x, int z) {
        return HuecoMundoPlan.radius(x, z) >= OPEN;
    }

    /** The three together nearest this place and within this range of it, if any. */
    @Nullable
    public static EndlessTag near(ServerLevel level, Vec3 at, double range) {
        return BANDS.stream().filter(band -> band.level == level && band.ground.distanceTo(at) <= range)
                .min(Comparator.comparingDouble(band -> band.ground.distanceToSqr(at))).orElse(null);
    }

    /** Has them come running to this soul from a way off, if a place for them is found: they, or null. */
    @Nullable
    public static EndlessTag come(ServerPlayer soul) {
        ServerLevel level = soul.serverLevel();
        for (int i = 0; i < TRIES && watches(soul); i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, level.getRandom().nextFloat() * 360.0F);
            Vec3 from = place(level, soul.position().add(way.scale(Mth.nextDouble(level.getRandom(), FROM_LEAST, FROM_MOST))), soul.getY());
            Vec3 ground = place(level, soul.position().add(way.scale(PLAY)), soul.getY());
            if (from != null && ground != null) {
                EndlessTag band = gather(level, from, ground, KEEP);
                for (ServerPlayer near : band.watchers()) {
                    near.sendSystemMessage(Component.translatable("message.bleach.nel.comes")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                }
                return band;
            }
        }
        return null;
    }

    /** The place on this column's ground where creatures tick now, dry and not far over or under this height; else null. */
    @Nullable
    private static Vec3 place(ServerLevel level, Vec3 about, double height) {
        BlockPos column = BlockPos.containing(about);
        if (!level.isPositionEntityTicking(column)
                || level.dimension() == BleachWorlds.HUECO_MUNDO && !open(column.getX(), column.getZ())) {
            return null;
        }
        BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        return Math.abs(feet.getY() - height) > 20.0 || !level.getFluidState(feet.below()).isEmpty()
                || !level.noCollision(ModEntities.DONDOCHAKKA.get().getSpawnAABB(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5))
                ? null : Vec3.atBottomCenterOf(feet);
    }

    /** Puts the three down here, Nel first and the others behind her, to play about this ground and this far from its middle; the tests too. */
    public static EndlessTag gather(ServerLevel level, Vec3 from, Vec3 ground, double keep) {
        List<NelFriend> three = new ArrayList<>();
        Vec3 to = ground.subtract(from).multiply(1.0, 0.0, 1.0);
        Vec3 way = to.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : to.normalize();
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        for (EntityType<NelFriend> type : List.of(ModEntities.NEL.get(), ModEntities.PESCHE.get(), ModEntities.DONDOCHAKKA.get())) {
            NelFriend one = new NelFriend(type, level);
            Vec3 behind = from.subtract(way.scale(1.5 * three.size()));
            one.moveTo(behind.x, behind.y, behind.z, yaw, 0.0F);
            if (!level.noCollision(one)) {
                one.moveTo(from.x, from.y, from.z, yaw, 0.0F);
            }
            one.setYHeadRot(yaw);
            level.addFreshEntity(one);
            three.add(one);
        }
        EndlessTag band = new EndlessTag(level, three, ground, keep);
        band.it = 2;
        band.count = COUNT_TICKS;
        BANDS.add(band);
        return band;
    }

    // ---- What a soul does ----

    @Nullable
    private static EndlessTag of(NelFriend one) {
        return BANDS.stream().filter(band -> band.three.contains(one)).findFirst().orElse(null);
    }

    /** A soul has asked this one to play, or touched it in the game; or, her friend and sneaking, has asked Nel along. */
    public static void asked(ServerPlayer soul, NelFriend one) {
        EndlessTag band = of(one);
        if (band == null) {
            NelCompany.asked(soul, one);
            return;
        }
        if (band.away >= 0) {
            return;
        }
        if (band.chaser == null && soul.isShiftKeyDown() && one == band.three.getFirst() && NelBond.of(soul).friend()) {
            one.say(List.of(soul), "comes_along");
            one.cry(false);
            band.three.remove(one);
            band.leave();
            NelCompany.join(soul, one);
        } else if (band.chaser == null) {
            band.begin(soul);
        } else if (band.chaser.equals(soul.getUUID())) {
            band.touch(one);
        } else {
            band.three.getFirst().say(List.of(soul), "wait");
        }
    }

    /** A soul has struck this one: a touch, if it plays with them; else it cries, and they run away from that soul. */
    public static void struck(ServerPlayer soul, NelFriend one, boolean byHand) {
        EndlessTag band = of(one);
        if (band == null && byHand) {
            NelCompany.struck(soul, one); // Beside a friend it takes no offence at what goes wide in a fight.
        }
        if (band == null || band.away >= 0 || soul.isSpectator()) {
            return;
        }
        if (soul.getUUID().equals(band.chaser)) {
            if (soul.distanceTo(one) <= ARM) { // What it throws or fires from afar is no touch.
                band.touch(one);
            }
            return;
        }
        band.away = AWAY_TICKS;
        band.chaser = soul.getUUID();
        one.say(band.watchers(), "struck");
        for (NelFriend each : band.three) {
            each.mood(NelFriend.Mood.CRIES);
            each.cry(true);
        }
    }

    /** From now on this soul is it. */
    private void begin(ServerPlayer soul) {
        chaser = soul.getUUID();
        played = 0;
        given = HEAD_START + BleachConfig.get(BleachConfig.NEL_TAG_SECONDS) * SECOND;
        three.forEach(one -> one.mood(NelFriend.Mood.WELL));
        NelFriend nel = three.getFirst();
        nel.say(List.of(soul), "begins", BleachConfig.get(BleachConfig.NEL_TAG_SECONDS));
        nel.cry(false);
    }

    /** Whether the soul's touch counts yet; the one touched sits the rest of the game out. */
    private void touch(NelFriend one) {
        if (played < HEAD_START || one.mood() == NelFriend.Mood.CAUGHT) {
            return;
        }
        ServerPlayer soul = chaser();
        one.mood(NelFriend.Mood.CAUGHT);
        one.cry(false);
        if (soul == null) {
            return;
        }
        one.say(List.of(soul), "caught");
        if (left() == 0) {
            boolean first = !NelBond.of(soul).friend();
            three.getFirst().say(List.of(soul), first ? "won" : "won_again");
            NelBond bond = NelBond.of(soul);
            NelBond.set(soul, new NelBond(true, bond.along(), bond.rested()));
            if (first) {
                soul.sendSystemMessage(Component.translatable("message.bleach.nel.ask_along").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            Milestones.grant(soul, Milestones.NEL);
            over(true);
        }
    }

    /** The soul's game is done: they are on their feet again, and stay a while. */
    private void over(boolean won) {
        chaser = null;
        stay = AFTER_TICKS;
        it = 2;
        count = 3 * SECOND;
        for (NelFriend one : three) {
            one.mood(NelFriend.Mood.WELL);
            one.cry(false);
            if (won) {
                one.setDeltaMovement(one.getDeltaMovement().add(0.0, 0.42, 0.0));
                SpiritSenses.particles(level, ParticleTypes.HEART, one.getX(), one.getY(1.1), one.getZ(), 4, 0.4, 0.2, 0.4, 0.0);
            }
        }
    }

    // ---- What they do ----

    /** Whether this one sees them, and is no mere onlooker. */
    private static boolean watches(ServerPlayer soul) {
        return !soul.isSpectator() && soul.isAlive() && SoulLogic.seesSpirits(soul);
    }

    private List<ServerPlayer> watchers() {
        return level.players().stream().filter(soul -> watches(soul) && soul.position().distanceTo(ground) <= HEARD).toList();
    }

    /** The soul that chases them, if it still does. */
    @Nullable
    private ServerPlayer chaser() {
        return chaser == null ? null : watchers().stream().filter(soul -> soul.getUUID().equals(chaser)).findFirst().orElse(null);
    }

    /** How many a soul that plays has still to catch. */
    public int left() {
        return (int) three.stream().filter(one -> one.mood() != NelFriend.Mood.CAUGHT).count();
    }

    public List<NelFriend> three() {
        return three;
    }

    /** Whether a soul plays with them now, and whether they are still here. */
    public boolean isPlayed() {
        return chaser != null && away < 0;
    }

    public boolean isHere() {
        return BANDS.contains(this);
    }

    /** Has them gone at once, in a puff of sand. */
    public void leave() {
        BANDS.remove(this);
        for (NelFriend one : three) {
            if (!one.isRemoved()) {
                SpiritSenses.particles(level, ParticleTypes.CLOUD, one.getX(), one.getY(0.5), one.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
                one.discard();
            }
        }
    }

    /** One tick of all this; the tests too. */
    public void tick() {
        age++;
        List<ServerPlayer> watchers = watchers();
        if (three.stream().anyMatch(one -> one.isRemoved() || !one.isAlive()) || watchers.isEmpty()) {
            leave();
            return;
        }
        ServerPlayer soul = chaser();
        if (away >= 0) {
            if (away-- == 0) {
                leave();
                return;
            }
            for (NelFriend one : three) {
                one.run(soul == null ? one.position().subtract(ground) : one.position().subtract(soul.position()));
            }
        } else if (soul != null) {
            play(soul);
        } else if (chaser != null) {
            over(false); // It has gone off in the middle of the game.
        } else if (stay-- <= 0) {
            leave();
        } else {
            among(watchers);
        }
    }

    /** The soul chases: whoever is not caught runs from it, or gets its breath back once it is far off. */
    private void play(ServerPlayer soul) {
        played++;
        for (NelFriend one : three) {
            if (one.mood() == NelFriend.Mood.CAUGHT) {
                one.face(soul);
            } else if (played >= HEAD_START && touches(one, soul)) {
                touch(one);
                if (chaser == null) {
                    return;
                }
            } else if (one.distanceTo(soul) > Math.min(REST, keep) && one.position().distanceTo(ground) < keep) {
                one.face(soul);
            } else {
                one.run(from(one, soul));
            }
        }
        if (played >= given) {
            soul.displayClientMessage(Component.empty(), true);
            three.getFirst().say(List.of(soul), "lost");
            over(false);
        } else if (played % 10 == 0) {
            soul.displayClientMessage(Component.translatable("message.bleach.nel.clock",
                    Mth.positiveCeilDiv(given - played, SECOND), left()).withStyle(ChatFormatting.GREEN), true);
        }
    }

    /** They play among themselves, and stop to look at a soul that comes close. */
    private void among(List<ServerPlayer> watchers) {
        ServerPlayer guest = null;
        for (ServerPlayer soul : watchers) {
            if (three.stream().anyMatch(one -> one.distanceTo(soul) < SHY)) {
                guest = soul;
            }
        }
        if (guest != null) {
            for (NelFriend one : three) {
                one.face(guest);
            }
            if (!greeted) {
                greeted = true;
                three.getFirst().say(List.of(guest), NelBond.of(guest).friend() ? "greets_friend" : "greets");
                three.getFirst().cry(false);
            }
            return;
        }
        NelFriend chasing = three.get(it);
        if (chasing.position().distanceTo(ground) > keep + 6.0) {
            // On their way to their ground, one behind the other.
            three.forEach(one -> one.run(ground.subtract(one.position())));
            return;
        }
        if (count > 0) {
            count--;
        }
        NelFriend prey = null;
        for (NelFriend one : three) {
            if (one != chasing) {
                one.run(from(one, chasing));
                prey = prey == null || chasing.distanceToSqr(one) < chasing.distanceToSqr(prey) ? one : prey;
            }
        }
        if (count > 0) {
            chasing.face(prey);
        } else if (touches(prey, chasing)) {
            it = three.indexOf(prey);
            count = COUNT_TICKS;
            prey.cry(false);
        } else {
            chasing.run(prey.position().subtract(chasing.position()));
        }
    }

    private static boolean touches(NelFriend one, Entity by) {
        double reach = (one.getBbWidth() + by.getBbWidth()) * 0.5 + TOUCH;
        return one.position().subtract(by.position()).horizontalDistance() < reach && Math.abs(one.getY() - by.getY()) < 1.5;
    }

    /** The way this one runs from that: off, weaving, and round again rather than far from the middle of their ground. */
    private Vec3 from(NelFriend one, Entity chaser) {
        Vec3 off = one.position().subtract(chaser.position()).multiply(1.0, 0.0, 1.0);
        off = off.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, one.getId() * 77.0F) : off.normalize();
        Vec3 way = off.yRot(Mth.sin((age + one.getId() * 37) / 20.0F) * 0.6F);
        Vec3 home = ground.subtract(one.position()).multiply(1.0, 0.0, 1.0);
        double far = home.length();
        if (far > keep) {
            way = way.add(home.scale(Math.min(1.6, (far - keep) / 5.0) / far));
            if (way.lengthSqr() < 0.25) {
                way = off.yRot((one.getId() & 1) == 0 ? 1.4F : -1.4F);
            }
        }
        return way;
    }
}
