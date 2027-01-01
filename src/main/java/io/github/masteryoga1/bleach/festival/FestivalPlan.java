package io.github.masteryoga1.bleach.festival;

import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.world.KarakuraFolk.Post;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where all of a festival stands, in the town's own terms ({@link KarakuraPlan}): on the grass between the river and its east
 * bank, south of the bridge, with a gate at the head of the steps that lead down to it from the river road. The stalls stand with
 * their backs to the bank and look over the water, out of which the fireworks seem to rise.
 */
public final class FestivalPlan {
    /** Something that stands there by this name, which way it faces, and who keeps it, if anybody does. */
    public record Spot(String name, FestivalThing thing, Vec3 at, float yaw, @Nullable TownLook keeper) {
    }

    /** The height one stands at on the grass, and the first and last rows of the festival. */
    public static final int GRASS = -4, FROM = 80, TO = 142;
    /** Where the stalls' middles are, and which way they look. */
    private static final double STALLS = 26.8;
    private static final float WEST = 90.0F, EAST = -90.0F, SOUTH = 0.0F;

    /** The one cherry tree that stands in the middle of the grass. */
    private static final BlockPos TREE = new BlockPos(22, GRASS, 116);

    public static final List<Spot> SPOTS = List.of(
            new Spot("drum", FestivalThing.DRUM, new Vec3(STALLS - 0.3, GRASS, 84.0), WEST, TownLook.HAPPI_MAN),
            new Spot("food", FestivalThing.FOOD, new Vec3(STALLS, GRASS, 93.0), WEST, TownLook.HAPPI_WOMAN),
            new Spot("fireworks", FestivalThing.FIREWORKS, new Vec3(STALLS, GRASS, 107.0), WEST, TownLook.HAPPI_GRANDFATHER),
            new Spot("gate", FestivalThing.GATE, new Vec3(37.5, 0.0, 101.0), EAST, null),
            new Spot("river", FestivalThing.RIVER, new Vec3(12.5, KarakuraPlan.WATER + 0.9, 111.0), SOUTH, null),
            along(81), along(89), along(97), along(105), along(113), along(121), along(129),
            across(96), across(103), across(110), across(117), across(124), across(131),
            new Spot("goldfish", FestivalThing.GOLDFISH, new Vec3(STALLS, GRASS, 114.6), WEST, TownLook.HAPPI_WOMAN),
            new Spot("bop", FestivalThing.BOP, new Vec3(STALLS, GRASS, 121.4), WEST, TownLook.HAPPI_MAN),
            new Spot("corks", FestivalThing.CORKS, new Vec3(STALLS, GRASS, 128.2), WEST, TownLook.HAPPI_GRANDFATHER),
            new Spot("prizes", FestivalThing.PRIZES, new Vec3(STALLS, GRASS, 139.4), WEST, TownLook.HAPPI_WOMAN));
    /** The drum and the stalls among them, which those who come go and look at. */
    private static final List<Spot> STANDS = SPOTS.stream().filter(spot -> spot.thing().solid()).toList();

    /** Where its lanterns light the ground: blocks of light in the air. */
    public static final List<BlockPos> LIGHTS = lights();

    /** The grass and the water before it, for whoever looks who has come. */
    public static final AABB GROUNDS = new AABB(KarakuraPlan.BED_FROM, GRASS - 3, FROM - 2, KarakuraPlan.RIVER_ROAD, GRASS + 12, TO + 2);

    private FestivalPlan() {
    }

    /** Lanterns along the water, from this row eight blocks on. */
    private static Spot along(int z) {
        return new Spot("along" + z, FestivalThing.LANTERNS, new Vec3(16.6, GRASS, z + 0.5), SOUTH, null);
    }

    /** Lanterns from the water's edge over the grass to the stalls, at this row. */
    private static Spot across(int z) {
        return new Spot("across" + z, FestivalThing.LANTERNS_OVER, new Vec3(16.6, GRASS, z + 0.5), EAST, null);
    }

    private static List<BlockPos> lights() {
        List<BlockPos> lights = new ArrayList<>();
        for (int z = FROM + 3; z <= TO; z += 8) {
            lights.add(new BlockPos(20, GRASS + 2, z));
        }
        // And before the stalls, where no tree stands.
        for (int z : new int[] {95, 103, 111, 127}) {
            lights.add(new BlockPos(24, GRASS + 3, z));
        }
        lights.add(new BlockPos(32, 1, 101));
        lights.add(new BlockPos(38, 2, 101));
        return List.copyOf(lights);
    }

    /** Somewhere on the grass to go and look, before a stall as often as not. */
    public static BlockPos somewhere(RandomSource random) {
        if (random.nextBoolean()) {
            Vec3 stall = STANDS.get(random.nextInt(STANDS.size())).at();
            return besideTree(BlockPos.containing(stall.x - 4.0 - random.nextInt(2), GRASS, stall.z - 2.0 + random.nextInt(5)));
        }
        return besideTree(new BlockPos(18 + random.nextInt(6), GRASS, FROM + 2 + random.nextInt(TO - FROM - 4)));
    }

    private static BlockPos besideTree(BlockPos to) {
        return to.equals(TREE) ? to.west() : to;
    }

    /** Where those come from who come to it: the river road before the gate. */
    public static List<BlockPos> ways() {
        return List.of(new BlockPos(39, 0, 99), new BlockPos(39, 0, 103), new BlockPos(38, 0, 112), new BlockPos(38, 0, 90));
    }

    /** Where those with a name spend the evening, or null for who stays where they always are. */
    @Nullable
    public static Post post(Person person) {
        return switch (person) {
            case YUZU -> post(22.5, 94.5, EAST);
            case KARIN -> post(22.5, 113.0, EAST);
            case KEIGO -> post(22.5, 120.0, EAST);
            case MIZUIRO -> post(22.5, 91.0, EAST);
            case TATSUKI -> post(22.5, 127.0, EAST);
            case OCHI -> post(19.5, 120.5, WEST);
            case IKUMI -> post(22.5, 105.5, EAST);
            case KANONJI -> post(19.5, 85.0, EAST);
            default -> null;
        };
    }

    private static Post post(double x, double z, float yaw) {
        return new Post(new Vec3(x, GRASS, z), yaw, "festival");
    }
}
