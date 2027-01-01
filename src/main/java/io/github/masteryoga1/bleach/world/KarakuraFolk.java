package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.TownFolk;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalPlan;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.world.KarakuraPlan.Kind;
import io.github.masteryoga1.bleach.world.KarakuraPlan.Lot;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Who is about in Karakura Town: those with a name at their posts by the hour ({@link BystanderKeeper}), and passers-by out of
 * the houses wherever a player is there to see them. None of them is ever saved, so a town of an older build gets them too.
 */
public final class KarakuraFolk {
    /** Where one of them stands, in the town's own terms, how they face, and the name of the place in {@code place.bleach.karakura}. */
    public record Post(Vec3 at, float yaw, String place) {
    }

    /** The hours: when school is out, when most go home, and when only a few are left. */
    private static final int EVENING = 11500, NIGHT = 13500, DEEP = 18000, MORNING = 23500;
    /** An hour of each part of the day in which one of them may be elsewhere. */
    private static final long[] HOURS = {6000, 12500, 18000};
    private static final int LOOK_TICKS = 20, STREET_TICKS = 30;
    /** What part of them is out while there is a festival: more than by any day. */
    private static final double FESTIVE = 1.4;
    /** How near a player a passer-by comes out of a door at the nearest, and at the furthest, and how near two of them count. */
    private static final double NEAREST = 14.0, FURTHEST = 64.0;

    /** The day somebody last died in the streets, and how many did on it, whom nobody replaces that day. Not saved. */
    private static long mourned = Long.MIN_VALUE;
    private static int lost;

    private KarakuraFolk() {
    }

    // ---- The hours ----

    private static int hour(long dayTime) {
        return (int) Math.floorMod(dayTime, (long) Level.TICKS_PER_DAY);
    }

    /** Whether it is so late that whoever is still out wishes they were not. */
    public static boolean late(long dayTime) {
        int hour = hour(dayTime);
        return hour >= NIGHT && hour < MORNING;
    }

    /** What part of the most passers-by there may be is out at this hour. */
    private static double part(long dayTime) {
        int hour = hour(dayTime);
        return hour >= MORNING || hour < 1000 ? 0.5 : hour < EVENING ? 1.0 : hour < NIGHT ? 0.7 : hour < DEEP ? 0.3 : 0.1;
    }

    /** Where this one is at this hour of the day, or null for nowhere to be found. */
    @Nullable
    public static Post post(Person person, long dayTime) {
        int hour = hour(dayTime);
        boolean day = hour < EVENING || hour >= MORNING, night = hour >= NIGHT && hour < MORNING;
        return switch (person) {
            case ISSHIN -> in(Kind.CLINIC, 9, 0, 6, 90.0F, "clinic");
            case YUZU -> in(Kind.CLINIC, 15, 0, 4, 45.0F, "kitchen");
            case KARIN -> day ? new Post(new Vec3(22.5, KarakuraPlan.ground(22, 34) + 1.0, 34.5), -90.0F, "pitch")
                    : in(Kind.CLINIC, 16, 0, 7, 90.0F, "kitchen");
            case TATSUKI -> night ? null : in(Kind.DOJO, 6, 0, 4, 0.0F, "dojo");
            case KEIGO -> day ? in(Kind.SCHOOL, 14, 15, 10, -90.0F, "roof") : night ? null : in(Kind.RAMEN, 2, 0, 8, 180.0F, "ramen");
            case MIZUIRO -> day ? in(Kind.SCHOOL, 17, 15, 10, 90.0F, "roof") : night ? null : in(Kind.RAMEN, 5, 0, 8, 180.0F, "ramen");
            case OCHI -> day ? in(Kind.SCHOOL, 10, 5, 10, -90.0F, "class") : null;
            case IKUMI -> in(Kind.ODD_JOBS, 4, 0, 4, 0.0F, "odd_jobs");
            case RYUKEN -> in(Kind.HOSPITAL, 29, 12, 12, 180.0F, "director");
            case KANONJI -> in(Kind.OLD_HOSPITAL, 16, 0, 26, 0.0F, "old_hospital");
            case ZENNOSUKE -> in(Kind.PARK, 18, 0, 13, 0.0F, "park");
            // Fish bite at any hour. At the water's edge, a little north of the bridge.
            case NAGI -> new Post(new Vec3(16.5, KarakuraPlan.ground(16, 62) + 1.0, 62.5), 90.0F, "river");
        };
    }

    /** The same at this moment in this world: some of them spend a festival's evening by the river. */
    @Nullable
    public static Post post(Person person, ServerLevel level) {
        Post festive = Festival.on(level) ? FestivalPlan.post(person) : null;
        return festive == null ? post(person, level.getServer().overworld().getDayTime()) : festive;
    }

    private static Post in(Kind kind, int x, int y, int z, float yaw, String place) {
        Lot lot = KarakuraPlan.lot(kind);
        return new Post(Vec3.atBottomCenterOf(lot.at(x, y, z)), Mth.wrapDegrees(lot.turned() ? yaw + 180.0F : yaw), place);
    }

    // ---- Those with a name ----

    /** Once a second those with a name, a little less often the passers-by; never on the game-test server, whose tests do so by hand. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        BlockPos corner = event.getServer() instanceof GameTestServer ? null : KarakuraTown.corner(overworld);
        if (corner == null) {
            return;
        }
        int now = event.getServer().getTickCount();
        if (now % LOOK_TICKS == 0) {
            for (Person person : Person.values()) {
                keep(overworld, corner, person, overworld.getDayTime());
            }
        }
        if (now % STREET_TICKS == 0) {
            fill(overworld, corner, overworld.getRandom());
        }
    }

    /** One look for this one, who after it stands at their post of this hour, if the town is built there. Public for tests. */
    @Nullable
    public static TownFolk keep(ServerLevel overworld, BlockPos corner, Person person, long dayTime) {
        Post festive = FestivalPlan.post(person), post = festive != null && Festival.on(overworld) ? festive : post(person, dayTime);
        // A name for each of their places: one whose chunk is gone keeps its own taken until that is back.
        for (Post other : new Post[] {post(person, HOURS[0]), post(person, HOURS[1]), post(person, HOURS[2]), festive}) {
            if (other != null && (post == null || !other.place().equals(post.place())) && overworld.getEntity(UUID.nameUUIDFromBytes(
                    name(person, other).getBytes(StandardCharsets.UTF_8))) instanceof TownFolk standing) {
                standing.discard();
            }
        }
        if (post == null) {
            return null;
        }
        Vec3 at = Vec3.atLowerCornerOf(corner).add(post.at());
        TownFolk one = BystanderKeeper.keep(overworld, at.add(0.0, carpet(overworld, BlockPos.containing(at)), 0.0), post.yaw(),
                (person.spirit() ? ModEntities.KARAKURA_SPIRIT : ModEntities.KARAKURA_FOLK).get(), TownFolk.class, name(person, post));
        if (one != null && (one.person() != person || one.getScale() != (float) person.look().size())) {
            one.setPerson(person);
        }
        return one;
    }

    private static String name(Person person, Post post) {
        return "karakura@" + person.key() + "@" + post.place();
    }

    /**
     * How thick a carpet or mat lies in this block, or 0 while its chunk is not made. {@code isLoaded} would not do: it is
     * true of a chunk only asked for, and to read a block there holds the whole server until that chunk is made.
     */
    private static double carpet(ServerLevel level, BlockPos at) {
        if (level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null) {
            return 0.0;
        }
        VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
        return shape.isEmpty() ? 0.0 : Math.min(shape.max(Direction.Axis.Y), 0.5);
    }

    // ---- Passers-by ----

    /** Before the doors of all the houses that have somebody in them, in the town's own terms. */
    public static List<BlockPos> doors() {
        List<BlockPos> doors = new ArrayList<>();
        for (Lot lot : KarakuraPlan.LOTS) {
            switch (lot.kind()) {
                case HOUSE -> doors.add(lot.at(6, 0, 9));
                case CLINIC -> doors.add(lot.at(14, 0, 10));
                case MART, BAKERY, RAMEN, BOOKS -> doors.add(lot.at(4, 0, 12));
                case APARTMENTS -> {
                    for (int x : new int[] {3, 9, 15}) {
                        doors.add(lot.at(x, 0, 10));
                    }
                }
                case SCHOOL -> doors.add(lot.at(22, 0, 16));
                case HOSPITAL -> doors.add(lot.at(16, 0, 16));
                default -> {
                }
            }
        }
        return doors;
    }

    /** Somewhere to go from here, in the town's own terms: along the pavements, or to a place people like. */
    public static BlockPos somewhere(RandomSource random, BlockPos from) {
        BlockPos best = null;
        // The nearest of three, so that most walk to the next corner and few across the town.
        for (int tries = 0; tries < 3; tries++) {
            BlockPos to = anywhere(random);
            double far = to.distSqr(from);
            if (far > 64.0 && (best == null || far < best.distSqr(from))) {
                best = to;
            }
        }
        return best == null ? anywhere(random) : best;
    }

    private static BlockPos anywhere(RandomSource random) {
        return switch (random.nextInt(12)) {
            case 0 -> KarakuraPlan.lot(Kind.PARK).at(17, 0, 18 + random.nextInt(12));
            case 1 -> KarakuraPlan.lot(Kind.PARK).at(5 + random.nextInt(20), 0, 16);
            case 2 -> KarakuraPlan.lot(Kind.SHRINE).at(21, 0, 14 + random.nextInt(12));
            case 3 -> new BlockPos(6 + random.nextInt(26), 0, random.nextBoolean() ? KarakuraPlan.MAIN_FROM + 2 : KarakuraPlan.MAIN_TO - 2);
            case 4, 5, 6 -> new BlockPos(random.nextBoolean() ? KarakuraPlan.AVENUE + 1 : KarakuraPlan.AVENUE + 9, 0, 3 + random.nextInt(138));
            case 7 -> new BlockPos(KarakuraPlan.STATION_ROAD, 0, 3 + random.nextInt(138));
            case 8 -> new BlockPos(44 + random.nextInt(80), 0, KarakuraPlan.NORTH_STREET + 6);
            case 9 -> new BlockPos(44 + random.nextInt(80), 0, KarakuraPlan.SOUTH_STREET);
            default -> new BlockPos(44 + random.nextInt(80), 0, random.nextBoolean() ? KarakuraPlan.MAIN_FROM : KarakuraPlan.MAIN_TO);
        };
    }

    /** Every passer-by of the town that is out now. */
    public static List<Citizen> out(ServerLevel overworld, BlockPos corner) {
        return overworld.getEntitiesOfClass(Citizen.class, new AABB(corner.getX(), corner.getY() + KarakuraPlan.BOTTOM, corner.getZ(),
                corner.getX() + KarakuraPlan.SIZE, corner.getY() + KarakuraPlan.TOP, corner.getZ() + KarakuraPlan.SIZE), Citizen::isAlive);
    }

    /** Has one come out of a door where too few are about for the hour, or one go home where there are too many. Public for tests. */
    public static void fill(ServerLevel overworld, BlockPos corner, RandomSource random) {
        if (TownTrouble.active() != null) {
            return;
        }
        List<ServerPlayer> there = overworld.players().stream().filter(player -> !player.isSpectator()
                && KarakuraTown.contains(overworld, player.blockPosition())).toList();
        List<Citizen> out = out(overworld, corner);
        int most = there.isEmpty() ? 0 : Math.max(0, Mth.ceil(BleachConfig.get(BleachConfig.TOWN_PASSERS_BY)
                * (Festival.on(overworld) ? FESTIVE : part(overworld.getDayTime()))) - lost(overworld));
        if (out.size() > most) {
            out.stream().filter(citizen -> !citizen.goesHome()).findAny().ifPresent(citizen -> doors().stream()
                    .map(corner::offset).min(Comparator.comparingDouble(door -> door.distSqr(citizen.blockPosition()))).ifPresent(citizen::goHome));
        } else if (out.size() < most) {
            ServerPlayer player = Util.getRandom(there, random);
            List<BlockPos> near = Stream.concat(doors().stream(), Festival.on(overworld) ? FestivalPlan.ways().stream() : Stream.empty()).map(corner::offset).filter(door -> there.stream()
                    .noneMatch(any -> door.closerToCenterThan(any.position(), NEAREST))
                    && door.closerToCenterThan(player.position(), FURTHEST)).toList();
            if (!near.isEmpty()) {
                comeOut(overworld, Util.getRandom(near, random), random);
            }
        }
    }

    /** One of them has died: the streets are emptier by one for the rest of the day, so there is no end of souls to be had. */
    public static void mourn(ServerLevel level) {
        lost = lost(level) + 1;
        mourned = today(level);
    }

    /** A world is left, and its dead with it: another one opened after it mourns nobody. */
    public static void onServerStopped(@Nullable ServerStoppedEvent event) {
        mourned = Long.MIN_VALUE;
        lost = 0;
    }

    /** How many died today. */
    public static int lost(ServerLevel level) {
        return mourned == today(level) ? lost : 0;
    }

    private static long today(ServerLevel level) {
        return KidoLogic.lessonDay(level.getGameTime(), level.getDayTime());
    }

    /** A passer-by before this door, where the ground is loaded and free. */
    @Nullable
    public static Citizen comeOut(ServerLevel overworld, BlockPos door, RandomSource random) {
        if (!overworld.isPositionEntityTicking(new ChunkPos(door).getWorldPosition()) || !overworld.getBlockState(door.below()).blocksMotion()) {
            return null;
        }
        Citizen citizen = ModEntities.KARAKURA_CITIZEN.get().create(overworld);
        if (citizen == null) {
            return null;
        }
        citizen.setLook(Util.getRandom(Festival.on(overworld) && random.nextInt(3) > 0 ? TownLook.FESTIVE : TownLook.PASSERS_BY, random));
        citizen.moveTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        return overworld.noCollision(citizen) && overworld.addFreshEntity(citizen) ? citizen : null;
    }
}
