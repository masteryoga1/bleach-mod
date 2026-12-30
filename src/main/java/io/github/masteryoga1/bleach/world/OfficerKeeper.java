package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.SparringShinigami;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * An officer kept in each of the Gotei 13's barracks, and by him who leads the division ({@link Captain}), kept as he is. Once
 * a second, for each division whose post lies in a chunk of Soul
 * Society loaded with its creatures and ticking, its officer is made there if he is missing, and put back if a command
 * has moved him; one sent into a chunk that is not loaded is made anew only when the server has dropped that body. The post
 * is one spot of the plan, in the main hall, so where no compound stands ({@link BarracksSite}) he is there on the lawn, a
 * block lower. Neither Peaceful nor mob spawning is asked. One set to fight ({@link DivisionOfficer#foe}) is let be until
 * that is over, when he goes back by himself. The Captain-Commander is kept as they are, on the First's dais, but goes with
 * a soul he tests to the top of Sōkyoku Hill, and is made anew on the dais once that is over.
 *
 * <p>The officer kept is the one with his division's id ({@link #id}): one made by {@code /summon}, with an id of its own,
 * is left alone. None is saved, so each goes with his chunk and is made anew as it comes back.
 */
public final class OfficerKeeper {
    /** The post in every compound's template but the First's, before its turn: by the middle of the hall. */
    private static final BlockPos SPOT = new BlockPos(16, 1, 16);
    /** The Captain-Commander's, over the First's dais, which is a slab high; and its officer's, by the dais's end. */
    private static final BlockPos DAIS = new BlockPos(16, 2, 18), FIRSTS_SPOT = new BlockPos(20, 1, 16);
    /** The Captain-Commander's id, always the same, as his officer's is ({@link #id}), and not that one. */
    private static final UUID COMMANDER = idOf("bleach:captain_commander");
    /** Where who leads a division stands in its hall, in every template but the First's: a few steps from the officer. */
    private static final BlockPos LEADERS_SPOT = new BlockPos(13, 1, 15);
    /** Where he and his foe stand as a fight begins, either side of the path from the gate: open yard in all thirteen. */
    private static final BlockPos HIS_MARK = new BlockPos(12, 1, 6), FOES_MARK = new BlockPos(20, 1, 6);
    /** Where the Captain-Commander, the soul he tests and the two who watch stand, from the middle between the first two. */
    private static final List<BlockPos> HILL_MARKS = List.of(new BlockPos(-4, 0, 0), new BlockPos(4, 0, 0),
            new BlockPos(-2, 0, 8), new BlockPos(2, 0, 8));
    /** How far that middle may be from the hill's own, along each axis, so that the test keeps off its works and edge. */
    private static final int HILL_REACH = 12;
    /** The most he may stand above his post without a new look for a footing: a block's height, and a fence's. */
    private static final double HIGHEST = 1.5;

    private OfficerKeeper() {
    }

    /** Once a second, never on the game-test server, whose tests keep them by hand: a look at each post. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel soul = event.getServer().getLevel(BleachWorlds.SOUL_SOCIETY);
        if (soul != null && event.getServer().getTickCount() % 20 == 0 && !(event.getServer() instanceof GameTestServer)) {
            for (Division division : Division.values()) {
                keep(soul, division);
                keepLeader(soul, division);
            }
            keepCommander(soul);
        }
    }

    /**
     * One look at this division's post in Soul Society: the officer who stands there after it, or null. There is none while
     * the post's chunk is not ready, nor where nothing in the post's column would hold him, nor with {@code [gotei] enabled}
     * off, when one who stands goes. Loads no chunk.
     */
    @Nullable
    public static DivisionOfficer keep(ServerLevel soul, Division division) {
        return keep(soul, division, DivisionOfficer.Person.NOBODY, id(division), post(division));
    }

    /** One look at the Captain-Commander's post, as at an officer's. */
    @Nullable
    public static DivisionOfficer keepCommander(ServerLevel soul) {
        return keep(soul, Division.FIRST, DivisionOfficer.Person.YAMAMOTO, COMMANDER, commanderPost());
    }

    /**
     * One look at the post of who leads this division ({@link Captain}), as at an officer's. The First's is the
     * Captain-Commander's own, so there is none there.
     */
    @Nullable
    public static Captain keepLeader(ServerLevel soul, Division division) {
        return division == Division.FIRST ? null : keep(soul, ModEntities.CAPTAIN.get(), Captain.class, division,
                leaderId(division), leaderPost(division), captain -> captain.setPerson(Captain.Person.of(division)));
    }

    @Nullable
    private static DivisionOfficer keep(ServerLevel soul, Division division, DivisionOfficer.Person person, UUID id,
                                        Vec3 post) {
        return keep(soul, ModEntities.DIVISION_OFFICER.get(), DivisionOfficer.class, division, id, post, officer -> {
            officer.setDivision(division);
            officer.setPerson(person);
        });
    }

    @Nullable
    private static <T extends SparringShinigami> T keep(ServerLevel soul, EntityType<T> type, Class<T> kind, Division division,
                                                        UUID id, Vec3 post, Consumer<T> made) {
        T standing = kind.isInstance(soul.getEntity(id)) ? kind.cast(soul.getEntity(id)) : null;
        if (!Gotei.enabled()) {
            if (standing != null) {
                standing.discard();
            }
            return null;
        }
        if (!ready(soul, new ChunkPos(BlockPos.containing(post)))) {
            return null;
        }
        if (standing != null && (standing.foe() != null || settled(soul, standing, post))) {
            return standing;
        }
        T officer = standing != null ? standing : type.create(soul);
        if (standing == null && officer != null) {
            made.accept(officer);
        }
        Vec3 spot = officer == null ? null : TravelEvents.landing(officer, soul, post);
        if (spot == null) {
            if (standing != null) {
                standing.discard();
            }
            return null;
        }
        // Set down anew only where he does not stand yet, as it turns his head back from whoever he looks at.
        if (!officer.position().equals(spot)) {
            officer.moveTo(spot.x, spot.y, spot.z, yaw(division), 0.0F);
        }
        if (standing != null) {
            return standing;
        }
        officer.setUUID(id);
        // Unlike addFreshEntity, this logs nothing where the level has his body but cannot find it, as when a command has
        // sent him into a chunk that is not loaded.
        return soul.tryAddFreshEntityWithPassengers(officer) ? officer : null;
    }

    /** Whether this chunk is loaded with its creatures in, and ticks. */
    private static boolean ready(ServerLevel soul, ChunkPos pos) {
        return soul.getChunkSource().getChunkNow(pos.x, pos.z) != null && soul.areEntitiesLoaded(pos.toLong())
                && soul.isNaturalSpawningAllowed(pos);
    }

    /**
     * Whether he may stay as he is: in his post's column, on a floor, with no block in him, and either none between him and
     * the post above him or, on something set in the post, still kept out of it by that. What a soul's landing would shun
     * besides does not trouble him, so water, lava or fire about his feet drives him nowhere.
     */
    private static boolean settled(ServerLevel soul, SparringShinigami officer, Vec3 post) {
        AABB body = officer.getBoundingBox();
        double under = post.y - officer.getY();
        return officer.getX() == post.x && officer.getZ() == post.z
                && !soul.noCollision(officer, body.move(0.0, -0.01, 0.0))
                && soul.noCollision(officer, body.expandTowards(0.0, Math.max(under, 0.0), 0.0))
                && (under >= 0.0 || under >= -HIGHEST && !soul.noCollision(officer, body.move(0.0, under, 0.0)));
    }

    /** Where this division's officer stands, on its hall's floor. */
    public static Vec3 post(Division division) {
        return spot(division, division == Division.FIRST ? FIRSTS_SPOT : SPOT);
    }

    /** Where who leads this division stands, on its hall's floor. */
    public static Vec3 leaderPost(Division division) {
        return spot(division, LEADERS_SPOT);
    }

    /** Where the Captain-Commander stands, or a little over it: half a block over the dais, two over the lawn. */
    public static Vec3 commanderPost() {
        return spot(Division.FIRST, DAIS);
    }

    private static Vec3 spot(Division division, BlockPos inTemplate) {
        SeireiteiPlan.Site site = division.site();
        return Vec3.atBottomCenterOf(new BlockPos(site.x(), SeireiteiPlan.PLATEAU_Y, site.z())
                .offset(inTemplate.rotate(site.rotation())));
    }

    /** The two marks in this division's yard, its officer's and then his foe's, on its floor. */
    public static List<Vec3> marks(Division division) {
        return List.of(spot(division, HIS_MARK), spot(division, FOES_MARK));
    }

    /**
     * Where the two would stand on this officer's marks: there or, where the lawn is all there is, a block lower. None if
     * either is built over or dug out, or if he is not the one kept for his division.
     */
    public static List<Vec3> openMarks(DivisionOfficer officer) {
        if (!(officer.level() instanceof ServerLevel soul) || soul.dimension() != BleachWorlds.SOUL_SOCIETY
                || !officer.getUUID().equals(id(officer.division()))) {
            return List.of();
        }
        List<Vec3> open = new ArrayList<>();
        for (Vec3 mark : marks(officer.division())) {
            Vec3 spot = SafeLanding.landingSpot(officer, soul, mark);
            if (spot == null || mark.y - spot.y > 1.0) {
                return List.of();
            }
            open.add(spot);
        }
        return open;
    }

    /** Whether this is the Captain-Commander kept in the First's hall, and not one who was summoned. */
    public static boolean isCommander(DivisionOfficer officer) {
        return officer.getUUID().equals(COMMANDER);
    }

    /**
     * Where the four of a captain's test ({@link #HILL_MARKS}) would stand on top of Sōkyoku Hill, its chunks loaded for it:
     * as near its middle as all find the hill's own ground open, neither dug out nor under anything but leaves, so clear of
     * its birches and of all that players built. None if there is no such place.
     */
    public static List<Vec3> hillMarks(DivisionOfficer commander) {
        if (commander.level() instanceof ServerLevel soul) {
            for (BlockPos middle : BlockPos.withinManhattan(BlockPos.ZERO.atY(SeireiteiPlan.MESA_TOP_Y), HILL_REACH, 0,
                    HILL_REACH)) {
                List<Vec3> open = HILL_MARKS.stream().map(middle::offset).map(mark -> onTheHill(commander, soul, mark))
                        .filter(Objects::nonNull).toList();
                if (open.size() == HILL_MARKS.size()) {
                    return open;
                }
            }
        }
        return List.of();
    }

    @Nullable
    private static Vec3 onTheHill(DivisionOfficer commander, ServerLevel soul, BlockPos mark) {
        Vec3 spot = TravelEvents.landing(commander, soul, Vec3.atBottomCenterOf(mark));
        return spot != null && spot.y == mark.getY() && soul.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                mark.getX(), mark.getZ()) == mark.getY() ? spot : null;
    }

    /** The way he faces: to the hall's front, its door and the gate beyond it (the First's stands beside that door). */
    public static float yaw(Division division) {
        return division.site().rotation().rotate(Direction.NORTH).toYRot();
    }

    /** The id of the one officer kept for this division, always the same. */
    public static UUID id(Division division) {
        return idOf("bleach:division_officer/" + division.getSerializedName());
    }

    /** The id of the one kept there who leads this division, always the same. */
    public static UUID leaderId(Division division) {
        return idOf("bleach:captain/" + division.getSerializedName());
    }

    private static UUID idOf(String name) {
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    }
}
