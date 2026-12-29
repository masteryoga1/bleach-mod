package io.github.masteryoga1.bleach.world;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

/**
 * The Soul King Palace's plan, the Reiōkyū high over Soul Society: seven round islands in an empty sky, the same in every
 * world. In the middle lies the front approach, about it in a ring the five discs of the Royal Guard, each a little higher
 * than the last, and high over the approach the Great Palace. No bridge joins them: from a dais on each a soul is thrown to
 * the next. x and z are blocks from the centre column, north is -z, and a height is the y a soul stands at, one above the
 * top block.
 */
public final class ReiokyuPlan {
    /** The way from the middle to a disc's middle. */
    public static final int RING = 150;
    /** Whoever falls below this has fallen off the palace. */
    public static final int FALL_Y = 28;
    /** How wide an island's paved rim is, and how far in from the edge a dais stands. */
    public static final int RIM = 3, DAIS_IN = 8;
    /** The approach's avenue to each side of its axis, and the plaza about its middle. */
    public static final int AVENUE_HALF_WIDTH = 6, PLAZA = 13;
    /** The great stair: its half-width, where its foot and its head lie on the axis, and so how high the terrace is. */
    public static final int STAIR_HALF_WIDTH = 9, STAIR_FOOT = -16, TERRACE_UP = 24, STAIR_HEAD = STAIR_FOOT - TERRACE_UP;
    /** The terrace's half-width. */
    public static final int TERRACE_HALF_WIDTH = 24;
    /** Ichibē's mountain: how far out each of its terraces reaches, the lowest first, and how high each lies over the last. */
    public static final int[] MOUNTAIN = {36, 28, 20};
    public static final int MOUNTAIN_STEP = 8, MOUNTAIN_UP = MOUNTAIN.length * MOUNTAIN_STEP;
    /** Where a soul stands that has come up to the palace: on the avenue, before the great stair. */
    public static final Vec3 LANDING = new Vec3(0.5, Island.APPROACH.y, 38.5);

    /** The islands, in the order a soul is shown them. Each one's x and z is the column its middle lies on. */
    public enum Island {
        /** The front approach, a pillared plain with the great stair. */
        APPROACH(0, 0, 96, 64, 40),
        /** Tenjirō Kirinji's: the healing springs. */
        KIRINDEN(216, 108),
        /** Kirio Hikifune's: the kitchens. */
        GATONDEN(288, 120),
        /** Ōetsu Nimaiya's: the forge. */
        HOODEN(72, 132),
        /** Senjumaru Shutara's: the looms. */
        SENJUMARU(144, 144),
        /** Ichibē Hyōsube's: the mountain. */
        ICHIBE(0, 156),
        /** The Great Palace, where the Soul King is. */
        GREAT_PALACE(0, 0, 212, 46, 30);

        public final int x, z, y, radius, depth;

        Island(int x, int z, int y, int radius, int depth) {
            this.x = x;
            this.z = z;
            this.y = y;
            this.radius = radius;
            this.depth = depth;
        }

        /** One of the five discs, on this bearing from the middle, in degrees from the north round by the east. */
        Island(int bearing, int y) {
            this((int) Math.round(Math.sin(Math.toRadians(bearing)) * RING), (int) -Math.round(Math.cos(Math.toRadians(bearing)) * RING),
                    y, 50, 32);
        }

        /** How far the middle of this column lies from the island's. */
        public double out(int x, int z) {
            return Math.hypot(x - this.x, z - this.z);
        }

        public boolean holds(int x, int z) {
            return out(x, z) < radius;
        }

        /** How its buildings are turned: their front, north in their own terms, looks to the dais a soul comes to. */
        public Rotation front() {
            return this == GATONDEN ? Rotation.CLOCKWISE_90 : this == HOODEN ? Rotation.COUNTERCLOCKWISE_90 : Rotation.NONE;
        }

        /** A place in its buildings' own terms, x and z from its middle and y from its ground, as one of the world. */
        public BlockPos place(int x, int y, int z) {
            return new BlockPos(x, y, z).rotate(front()).offset(this.x, this.y, this.z);
        }

        public MutableComponent title() {
            return Component.translatable("reiokyu.bleach." + name().toLowerCase(Locale.ROOT));
        }

        /** The one that holds this column at about this height, or null over open sky. */
        @Nullable
        public static Island at(Vec3 place) {
            for (Island island : values()) {
                if (island.holds(Mth.floor(place.x), Mth.floor(place.z)) && place.y > island.y - island.depth && place.y < island.y + 100) {
                    return island;
                }
            }
            return null;
        }
    }

    /**
     * A dais: the block a soul stands on to be thrown to another island, the island it is on, and the one it throws to, or
     * none for the one that lets a soul down out of the palace.
     */
    public record Dais(Island on, @Nullable Island to, BlockPos block) {
        /** Where a soul stands on it. */
        public Vec3 stand() {
            return Vec3.atBottomCenterOf(block.above());
        }

        /** The one a soul thrown from this one comes down on. */
        public Dais other() {
            return DAISES.stream().filter(dais -> dais.on == to && dais.to == on).findFirst().orElseThrow();
        }
    }

    /** A hot spring of the Kirinden: its middle in its buildings' own terms, and about how far it reaches from there. */
    public record Spring(int x, int z, double radius) {
        /** Whether this column, in the buildings' own terms, lies in it: a pool with a wavy edge. */
        public boolean holds(int x, int z) {
            double angle = Math.atan2(z - this.z, x - this.x);
            return Math.hypot(x - this.x, z - this.z) < radius + Math.sin(angle * 3.0 + radius) + Math.cos(angle * 5.0) * 0.7;
        }

        /** Whether this block is of its water, or just over it. */
        public boolean wets(BlockPos at) {
            return at.getY() >= Island.KIRINDEN.y - SPRING_DEPTH && at.getY() <= Island.KIRINDEN.y
                    && holds(at.getX() - Island.KIRINDEN.x, at.getZ() - Island.KIRINDEN.z);
        }
    }

    /** How deep the springs are, and the two of them: the white one that heals, and the red one that draws the reiatsu out. */
    public static final int SPRING_DEPTH = 2;
    public static final Spring WHITE_SPRING = new Spring(-21, 4, 9.5), BLOOD_SPRING = new Spring(21, 10, 7.5);
    /** How far south of its island's middle the Great Palace's keep stands. */
    public static final int KEEP_Z = 2;
    /** The Soul King's crystal over the middle of its hall: the height of its middle, how far it reaches up and down, and out. */
    public static final int CRYSTAL_Y = 15, CRYSTAL_TALL = 9;
    public static final double CRYSTAL_WIDE = 4.5;
    /** Where the Soul King hangs in it, by his feet, had he any; and how far his hall reaches from its middle, inside its walls. */
    public static final Vec3 THRONE = new Vec3(0.5, Island.GREAT_PALACE.y + CRYSTAL_Y - 3.0, KEEP_Z + 0.5);
    public static final double HALL_WIDE = 26.0, HALL_HIGH = 25.0;
    /** How deep under the Hōōden's ground the floor of its forge lies. */
    public static final int PIT_DEPTH = 13;
    /** Where each of the Royal Guard is to be found, standing there with their back to what they keep. */
    public static final Map<Island, BlockPos> SEATS = Map.of(
            Island.KIRINDEN, Island.KIRINDEN.place(0, 0, 16),
            Island.GATONDEN, Island.GATONDEN.place(0, 0, 32),
            Island.HOODEN, Island.HOODEN.place(20, -PIT_DEPTH, 5),
            Island.SENJUMARU, Island.SENJUMARU.place(0, 0, 31),
            Island.ICHIBE, Island.ICHIBE.place(0, MOUNTAIN_UP, -2));

    /** Whether this block lies on the top of Ichibē's mountain, where his dojo stands and the air is thick with reishi. */
    public static boolean thick(BlockPos at) {
        return at.getY() >= Island.ICHIBE.y + MOUNTAIN_UP - 1 && Island.ICHIBE.holds(at.getX(), at.getZ());
    }

    /** Whether this place is in the Soul King's hall. */
    public static boolean inTheHall(Vec3 at) {
        return at.y >= Island.GREAT_PALACE.y - 1.0 && at.y < Island.GREAT_PALACE.y + HALL_HIGH && Math.hypot(at.x - THRONE.x, at.z - THRONE.z) < HALL_WIDE;
    }

    /** Every dais of the palace, the way down first. */
    public static final List<Dais> DAISES = List.of(
            new Dais(Island.APPROACH, null, new BlockPos(0, Island.APPROACH.y - 1, 52)),
            towards(Island.APPROACH, Island.KIRINDEN), towards(Island.KIRINDEN, Island.APPROACH),
            towards(Island.APPROACH, Island.GATONDEN), towards(Island.GATONDEN, Island.APPROACH),
            towards(Island.APPROACH, Island.HOODEN), towards(Island.HOODEN, Island.APPROACH),
            towards(Island.APPROACH, Island.SENJUMARU), towards(Island.SENJUMARU, Island.APPROACH),
            new Dais(Island.APPROACH, Island.ICHIBE, new BlockPos(0, Island.APPROACH.y + TERRACE_UP - 1, STAIR_HEAD - 11)),
            towards(Island.ICHIBE, Island.APPROACH),
            new Dais(Island.ICHIBE, Island.GREAT_PALACE, new BlockPos(0, Island.ICHIBE.y + MOUNTAIN_UP - 1, Island.ICHIBE.z - 14)),
            towards(Island.GREAT_PALACE, Island.ICHIBE));

    private ReiokyuPlan() {
    }

    /** The dais at an island's edge, on the side another lies on. */
    private static Dais towards(Island on, Island to) {
        double far = Math.hypot(to.x - on.x, to.z - on.z), out = on.radius - DAIS_IN;
        return new Dais(on, to, new BlockPos(on.x + (int) Math.round((to.x - on.x) / far * out), on.y - 1,
                on.z + (int) Math.round((to.z - on.z) / far * out)));
    }

    /** The dais whose block this is, or null. */
    @Nullable
    public static Dais dais(BlockPos block) {
        return DAISES.stream().filter(dais -> dais.block.equals(block)).findFirst().orElse(null);
    }

    /** How far the middle of this column lies from the nearest dais on this island at this height. */
    public static double toDais(Island island, int x, int z, int y) {
        double near = Double.MAX_VALUE;
        for (Dais dais : DAISES) {
            if (dais.on == island && dais.block.getY() == y - 1) {
                near = Math.min(near, Math.hypot(x - dais.block.getX(), z - dais.block.getZ()));
            }
        }
        return near;
    }

    /** How far this column's rock hangs under an island's ground, at least a few blocks: a bowl, with teeth of rock on it. */
    public static int hangs(Island island, int x, int z) {
        double in = 1.0 - Mth.square(island.out(x, z) / island.radius);
        double wave = Math.sin(x * 0.19 + island.y) * Math.cos(z * 0.23) * 4.0 + Math.sin((x + z) * 0.47) * 1.5;
        int tooth = Math.floorMod(x * 73 + z * 151 + x * z * 7, 23);
        return 4 + Math.max(0, (int) (Math.pow(Math.max(0.0, in), 0.75) * island.depth + wave * in + (tooth == 0 ? 6.0 * in : tooth < 4 ? 2.0 * in : 0.0)));
    }

    /** Whether this column lies on the approach's paved ways: its avenue, its plaza, and the paths to its daises. */
    public static boolean paved(int x, int z) {
        if (Math.abs(x) <= AVENUE_HALF_WIDTH && z > STAIR_FOOT || Math.hypot(x, z) < PLAZA || toDais(Island.APPROACH, x, z, Island.APPROACH.y) < 5.5) {
            return true;
        }
        for (Dais dais : DAISES) {
            if (dais.on == Island.APPROACH && dais.block.getY() == Island.APPROACH.y - 1 && toLine(x, z, dais.block.getX(), dais.block.getZ()) < 2.6) {
                return true;
            }
        }
        return false;
    }

    /** How far a column lies from the line from the middle to this one. */
    private static double toLine(double x, double z, double toX, double toZ) {
        double along = Mth.clamp((x * toX + z * toZ) / (toX * toX + toZ * toZ), 0.0, 1.0);
        return Math.hypot(x - toX * along, z - toZ * along);
    }

    /** Whether this column lies under the approach's terrace, or its stair. */
    public static boolean terrace(int x, int z) {
        return z <= STAIR_HEAD && Math.abs(x) <= TERRACE_HALF_WIDTH && Island.APPROACH.out(x, z) < Island.APPROACH.radius - 1
                || z <= STAIR_FOOT && z > STAIR_HEAD && Math.abs(x) <= STAIR_HALF_WIDTH + 1;
    }
}
