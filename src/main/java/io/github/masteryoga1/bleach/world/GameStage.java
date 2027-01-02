package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.block.DivisionBannerBlock;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The stages of Yukio's game, one for each of Xcution, far apart in his world ({@link BleachWorlds#DIGITAL_SPACE}), and the
 * Visored's and the Gotei 13's, which only lie there. Canon has Yukio give each of his a stage of its own to fight in; what
 * each looks like is the mod's own. Every fight loads its stage anew ({@link #load}), so whatever the last one broke is whole
 * again. Walls nobody sees, about it, over it and under it, keep a soul on it.
 */
public enum GameStage {
    /** A road deep in mud between broken walls, and in the middle of it the one clean pool. */
    JACKIE(Person.JACKIE) {
        @Override
        public BlockState at(int x, int y, int z) {
            int wide = Math.max(Math.abs(x), Math.abs(z)), grain = grain(x, z);
            if (y <= 0) {
                return wide <= POOL ? y == 0 ? Blocks.WATER.defaultBlockState() : Blocks.CLAY.defaultBlockState()
                        : y < 0 ? wide <= POOL + 1 ? Blocks.STONE_BRICKS.defaultBlockState() : AIR
                        : wide == POOL + 1 ? (grain % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState()
                        : Math.abs(x) <= 7 || grain % 5 == 0 ? (grain % 4 == 0 ? Blocks.PACKED_MUD : Blocks.MUD).defaultBlockState()
                        : (grain % 4 == 1 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT).defaultBlockState();
            }
            int ax = Math.abs(x), az = Math.abs(z);
            // Four broken corners of houses, and a lamp by each.
            boolean wall = ax == 12 && az >= 10 && az <= 17 || az == 17 && ax >= 12 && ax <= 19;
            if (wall && y <= 1 + grain % 4) {
                return (grain % 7 == 0 ? Blocks.PACKED_MUD : Blocks.MUD_BRICKS).defaultBlockState();
            }
            if (ax == 9 && az == 9 && y <= 4) {
                return (y == 4 ? Blocks.LANTERN : Blocks.DARK_OAK_FENCE).defaultBlockState();
            }
            return y == 1 && !wall && ax > 8 && grain == 11 ? Blocks.DEAD_BUSH.defaultBlockState() : AIR;
        }
    },
    /** The face of a clock as wide as a square, its hands stopped, and gears about it. */
    GIRIKO(Person.GIRIKO) {
        @Override
        public BlockState at(int x, int y, int z) {
            double out = Math.sqrt(x * x + z * z);
            if (y == 0) {
                if (out > 21.5) {
                    return ((x + z & 1) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState();
                }
                // Twelve lies to the north. Every twelfth of the round has its mark, and every fourth of those a longer one.
                double turn = Math.toDegrees(Math.atan2(x, -z)) + 360.0, off = Math.abs((turn + 15.0) % 30.0 - 15.0);
                int hour = (int) Math.round(turn / 30.0) % 12;
                boolean mark = out > (hour % 3 == 0 ? 14.0 : 16.5) && out < 19.5 && Math.sin(Math.toRadians(off)) * out < (hour % 3 == 0 ? 1.4 : 0.8);
                // Ten past ten, as every clock in a shop window shows.
                boolean hand = hand(x, z, 305.0, 9.5, 1.3) || hand(x, z, 60.0, 14.0, 0.8);
                return (out < 2.0 || mark ? Blocks.GOLD_BLOCK : out > 20.0 ? Blocks.POLISHED_BLACKSTONE : hand ? Blocks.BLACK_CONCRETE
                        : Blocks.SMOOTH_QUARTZ).defaultBlockState();
            }
            if (y < 0) {
                return AIR;
            }
            // A gear on its edge against each wall, half of it to be seen.
            int ax = Math.abs(x), az = Math.abs(z), side = Math.min(ax, az);
            if (Math.max(ax, az) == HALF) {
                double high = Math.sqrt(side * side + y * y), turn = Math.toDegrees(Math.atan2(y, side));
                return high < 2.5 ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : high < 9.5 && high > 6.0 || high <= 6.0 && turn % 45.0 < 12.0 ? Blocks.WAXED_CUT_COPPER.defaultBlockState()
                        : high < 11.5 && high >= 9.5 && turn % 30.0 < 15.0 ? Blocks.WAXED_COPPER_BLOCK.defaultBlockState() : AIR;
            }
            return ax == 20 && az == 20 && y <= 5 ? (y == 5 ? Blocks.LANTERN : Blocks.POLISHED_BLACKSTONE_WALL).defaultBlockState() : AIR;
        }
    },
    /** A room of a dollhouse, as large as it is to a doll: toys, a doughnut as high as a house, and four boxes with ribbons on. */
    RIRUKA(Person.RIRUKA) {
        private static final Block[] TOYS = {Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.LIME_CONCRETE};

        @Override
        public BlockState at(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z);
            if (y == 0) {
                // A round rug on a checked floor.
                double out = Math.sqrt(x * x + z * z);
                return (out < 8.5 ? out < 7.0 ? heart(x, z) ? Blocks.RED_WOOL : Blocks.PINK_WOOL : Blocks.WHITE_WOOL
                        : (Math.floorDiv(x, 3) + Math.floorDiv(z, 3) & 1) == 0 ? Blocks.PINK_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState();
            }
            if (y < 0) {
                return AIR;
            }
            if (Math.max(ax, az) == HALF) {
                // The wall is papered as high as a doll's room is, but for the doughnut on the north one.
                double ring = Math.sqrt(x * x + (y - 7) * (y - 7));
                if (z == -HALF && ring < 6.5) {
                    return ring < 2.4 ? AIR : (y - 7 + (grain(x, 0) & 1) > -1 ? grain(x, y) % 5 == 0 ? TOYS[grain(x, y) % 4] : Blocks.PINK_TERRACOTTA : Blocks.BIRCH_PLANKS)
                            .defaultBlockState();
                }
                return y <= 5 ? (y == 1 || y == 5 ? Blocks.WHITE_CONCRETE : (x + z & 3) == 0 ? Blocks.MAGENTA_WOOL : Blocks.PINK_WOOL).defaultBlockState() : AIR;
            }
            if (boxAt(new BlockPos(x, y, z)) >= 0) {
                BlockPos box = box(boxAt(new BlockPos(x, y, z)));
                return (x == box.getX() || z == box.getZ() ? Blocks.WHITE_WOOL : Blocks.MAGENTA_CONCRETE).defaultBlockState();
            }
            // Building blocks somebody has left lying about, one on two.
            for (int side : new int[] {-1, 1}) {
                int bx = side * 18, on = y <= 2 ? 0 : 1;
                if (y <= 4 && Math.abs(x - bx) <= (y <= 2 ? 0 : 1) && Math.abs(z) <= 3 - on * 2) {
                    return TOYS[(Math.floorDiv(z + 4, 2) + on + side + 1) & 3].defaultBlockState();
                }
            }
            return AIR;
        }
    },
    /** The inside of a machine: a black floor with lines of light, and invaders on its walls. */
    YUKIO(Person.YUKIO) {
        private static final String[] INVADER = {"...##.##...", "#.#.....#.#", "#.#######.#", "###########", ".##.###.##.", "..#######..", "...#...#...", "..#.....#.."};
        private static final Block[] LIGHTS = {Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.YELLOW_CONCRETE};

        @Override
        public BlockState at(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z);
            if (y == 0) {
                return (x % 6 == 0 && z % 6 == 0 ? Blocks.SEA_LANTERN : x % 6 == 0 || z % 6 == 0 ? Blocks.CYAN_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState();
            }
            if (y > 0 && Math.max(ax, az) == HALF) {
                int along = az == HALF ? x : z, wall = z == -HALF ? 0 : x == HALF ? 1 : z == HALF ? 2 : 3;
                for (int middle : new int[] {-14, 0, 14}) {
                    int column = along - middle + 5, row = y - 3;
                    if (row >= 0 && row < INVADER.length && column >= 0 && column < 11 && INVADER[row].charAt(column) == '#') {
                        return LIGHTS[wall].defaultBlockState();
                    }
                }
                return y == 1 ? Blocks.CYAN_CONCRETE.defaultBlockState() : AIR;
            }
            return AIR;
        }
    },
    /** A casino: the wheel in the middle of it, dice about it, and a machine that shows three sevens. */
    MOE(Person.MOE) {
        private static final String[] SEVEN = {".#.", ".#.", "..#", "###"};

        @Override
        public BlockState at(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z);
            if (y == 0) {
                double out = Math.sqrt(x * x + z * z);
                if (out < 8.5) {
                    int slot = (int) Math.floor((Math.toDegrees(Math.atan2(x, -z)) + 360.0) % 360.0 / 20.0);
                    return (out < 1.5 || out > 7.4 ? Blocks.GOLD_BLOCK : out < 3.0 ? Blocks.SPRUCE_PLANKS : slot == 0 ? Blocks.GREEN_CONCRETE
                            : slot % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState();
                }
                return (Math.floorMod(x + z, 8) == 0 || Math.floorMod(x - z, 8) == 0 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL).defaultBlockState();
            }
            if (y < 0) {
                return AIR;
            }
            if (z <= -HALF + 1 && ax <= 9 && y <= 10) {
                // The machine: a frame of gold, three windows, and in each a seven.
                int column = Math.floorMod(x + 9, 6), row = y - 4;
                boolean window = y >= 3 && y <= 8 && column >= 1 && column <= 5 && ax <= 8;
                if (window && z == -HALF + 1) {
                    return AIR;
                }
                boolean seven = window && row >= 0 && row < 4 && column >= 2 && column <= 4 && SEVEN[row].charAt(column - 2) == '#';
                return (window ? seven ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE : y == 10 || y == 1 ? Blocks.RED_CONCRETE : Blocks.GOLD_BLOCK).defaultBlockState();
            }
            // Four dice, each with one pip to a side.
            int dx = ax - 15, dz = az - 12;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y <= 3) {
                int out = (dx == 0 ? 0 : 1) + (dz == 0 ? 0 : 1) + (y == 2 ? 0 : 1);
                return (out == 1 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState();
            }
            return ax == 21 && az == 21 && y <= 5 ? (y == 5 ? Blocks.LANTERN : Blocks.GOLD_BLOCK).defaultBlockState() : AIR;
        }
    },
    /** A reading room as large as it is to a bookmark: a book lies open on its floor, a red ribbon in it, and books are its walls. */
    TSUKISHIMA(Person.TSUKISHIMA) {
        private static final Block[] COVERS = {Blocks.RED_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.BLUE_TERRACOTTA};

        @Override
        public BlockState at(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z);
            if (y == 0) {
                boolean ribbon = x == 1 && z >= -10 && z <= 15, book = ax <= 16 && az <= 10;
                // Lines of writing, each as long as it happens to be, with a gap here and there between two words.
                boolean line = z % 2 == 0 && az <= 7 && ax >= 3 && ax <= 13 - (x > 0 ? grain(z, 3) % 5 : 0) && grain(x, z) % 6 != 0;
                return (ribbon ? Blocks.RED_WOOL : !book ? Math.floorMod(x, 6) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS
                        : ax == 16 || az == 10 ? Blocks.BROWN_TERRACOTTA : ax == 0 || line ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SMOOTH_QUARTZ).defaultBlockState();
            }
            if (y < 0) {
                return AIR;
            }
            if (Math.max(ax, az) == HALF) {
                int along = az == HALF ? x : z;
                return (y > 11 ? Blocks.AIR : Math.floorMod(along, 8) == 0 ? Blocks.STRIPPED_DARK_OAK_LOG : y == 6 || y == 11 ? Blocks.DARK_OAK_PLANKS
                        : Blocks.BOOKSHELF).defaultBlockState();
            }
            // Two shelves to a side, a lamp in each corner, and books somebody has not put back.
            if (ax == 20 && az >= 3 && az <= 12 && y <= 4) {
                return (y == 4 ? Blocks.DARK_OAK_PLANKS : Blocks.BOOKSHELF).defaultBlockState();
            }
            if (az >= 16 && az <= 19 && ax >= 7 + y && ax <= 11 + y && y <= 3) {
                return (az == 16 ? Blocks.SMOOTH_QUARTZ : COVERS[(y + (x > 0 ? 1 : 0) + (z > 0 ? 1 : 0)) % 3]).defaultBlockState();
            }
            return ax == 21 && az == 21 && y <= 5 ? (y == 5 ? Blocks.LANTERN : Blocks.DARK_OAK_FENCE).defaultBlockState() : AIR;
        }
    },
    /** A crossing between high houses by night, with lights in some of their windows, and across all of it the X of Xcution. */
    GINJO(Person.GINJO) {
        @Override
        public BlockState at(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z), wide = Math.max(ax, az);
            if (y == 0) {
                boolean cross = Math.abs(ax - az) <= 1 && wide <= 16, road = Math.min(ax, az) <= 8;
                // Stripes to walk on where each road meets the crossing.
                boolean stripes = road && wide >= 18 && wide <= 21 && (ax > az ? az : ax) % 2 == 0;
                return (cross ? Blocks.SEA_LANTERN : stripes ? Blocks.WHITE_CONCRETE : road || wide <= 17 ? grain(x, z) % 9 == 0 ? Blocks.BLACK_CONCRETE
                        : Blocks.GRAY_CONCRETE : Blocks.SMOOTH_STONE).defaultBlockState();
            }
            if (y < 0) {
                return AIR;
            }
            if (wide == HALF) {
                int along = az == HALF ? x : z, house = Math.floorDiv(along + HALF, 7), side = z == -HALF ? 0 : x == HALF ? 1 : z == HALF ? 2 : 3;
                int part = Math.floorMod(along + HALF, 7), high = 8 + grain(house, side) % 7;
                if (y > high) {
                    return AIR;
                }
                boolean window = part >= 1 && part <= 5 && part != 3 && y % 3 != 1 && y < high;
                return (window ? grain(house * 3 + part / 4, y / 3 + side * 5) % 3 == 0 ? Blocks.SHROOMLIGHT : Blocks.BLACK_STAINED_GLASS
                        : (house + side) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS).defaultBlockState();
            }
            // A lamp on each corner, and by it a wall somebody has cut in two.
            if (ax == 18 && az == 18 && y <= 6) {
                return (y == 6 ? Blocks.SEA_LANTERN : Blocks.POLISHED_BLACKSTONE_WALL).defaultBlockState();
            }
            return ax >= 13 && ax <= 16 && az == 20 && y <= (ax == 14 ? 1 : 3) ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : AIR;
        }
    },
    /**
     * The training ground under the Visored's warehouse, which all eight of them share: bare rock under a sky that somebody has
     * painted on its walls and its ceiling.
     */
    VISORED(null) {
        /** Where a pillar of rock stands, how wide its foot is and how high it is. */
        private static final int[][] ROCKS = {{-17, -16, 4, 11}, {18, -14, 3, 7}, {15, 17, 4, 13}, {-18, 13, 3, 8}, {-20, -2, 2, 4}, {21, 3, 2, 5}};

        @Override
        public BlockState at(int x, int y, int z) {
            int wide = Math.max(Math.abs(x), Math.abs(z)), grain = grain(x, z);
            if (y < 0) {
                return AIR;
            }
            if (y == TOP) {
                return sky(x, z);
            }
            if (y == 0) {
                // Worn paler where they have fought for a hundred years.
                double out = Math.sqrt(x * x + z * z) + grain % 4;
                return (out < 10.0 ? grain % 3 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE : grain % 5 == 0 ? Blocks.PACKED_MUD
                        : grain % 2 == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
            }
            for (int[] rock : ROCKS) {
                double dx = x - rock[0], dz = z - rock[1], out = Math.sqrt(dx * dx + dz * dz);
                double foot = rock[2] * (1.0 - 0.55 * y / rock[3]) + (grain(x + y, z - y) & 1) * 0.5;
                if (y <= rock[3] && out <= foot) {
                    return (y % 4 == 3 ? Blocks.ORANGE_TERRACOTTA : (y & 1) == 0 ? Blocks.TERRACOTTA : Blocks.BROWN_TERRACOTTA).defaultBlockState();
                }
            }
            if (wide == HALF) {
                int along = Math.abs(z) == HALF ? x : z;
                // Far hills at its foot, painted like all the rest.
                return y <= 2 + (int) Math.round(1.5 + 1.5 * Math.sin(along * 0.37 + (x > z ? 2.0 : 0.0))) ? Blocks.TERRACOTTA.defaultBlockState()
                        : sky(along + (x + z > 0 ? 31 : 0), y * 2);
            }
            return AIR;
        }

        /** Blue, with clouds that are longer than they are wide. */
        private static BlockState sky(int along, int across) {
            double cloud = Math.sin(along * 0.31 + 1.0) + Math.sin(across * 0.53 + along * 0.11) + 0.5 * Math.sin(along * 0.9 - across * 0.7);
            return (cloud > 1.25 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE).defaultBlockState();
        }
    },
    /**
     * The great training hall of the Gotei 13, in which those who lead its divisions cross blades: straw mats in a floor of dark
     * boards, white walls with paper windows, and the banner of every division.
     */
    GOTEI(null) {
        @Override
        public BlockState at(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z), wide = Math.max(ax, az);
            if (y < 0) {
                return AIR;
            }
            if (y == 0) {
                // The mats lie as mats do, two by one, and every other pair turned.
                boolean turned = (Math.floorDiv(x + 9, 2) + Math.floorDiv(z + 13, 2) & 1) == 0;
                return ax <= 9 && az <= 13 ? ModBlocks.TATAMI.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, turned ? Direction.NORTH : Direction.EAST)
                        : (ax == 10 && az <= 14 || az == 14 && ax <= 10 ? Blocks.DARK_OAK_PLANKS : wide >= HALF - 1 ? ModBlocks.BLACK_PLASTER.get() : Blocks.SPRUCE_PLANKS).defaultBlockState();
            }
            boolean pillar = ax == PILLARS && (az == 6 || az == 18);
            if (y == TOP || y == TOP - 1 && wide < HALF) {
                // Beams from wall to wall under the boards of the ceiling.
                return y == TOP ? Blocks.SPRUCE_PLANKS.defaultBlockState() : pillar || az % 12 == 6 ? beam(Direction.Axis.X)
                        : ax == PILLARS ? beam(Direction.Axis.Z) : AIR;
            }
            if (pillar) {
                return beam(Direction.Axis.Y);
            }
            // A lamp by each pillar, hung over the way round the mats.
            if (ax == PILLARS - 2 && (az == 6 || az == 18) && y >= 8) {
                return y > 8 ? Blocks.CHAIN.defaultBlockState() : Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            }
            int along = az == HALF || az == HALF - 1 && ax < HALF ? x : z, bay = Math.floorMod(along, 8);
            if (wide == HALF) {
                return bay == 0 ? beam(Direction.Axis.Y) : y == 7 ? beam(az == HALF ? Direction.Axis.X : Direction.Axis.Z)
                        : (y == 1 ? ModBlocks.BLACK_PLASTER.get() : y <= 5 && bay >= 2 && bay <= 6 && y >= 3 ? Blocks.SHROOMLIGHT : ModBlocks.WHITE_PLASTER.get()).defaultBlockState();
            }
            if (wide == HALF - 1) {
                Direction in = az == HALF - 1 ? z < 0 ? Direction.SOUTH : Direction.NORTH : x < 0 ? Direction.EAST : Direction.WEST;
                // The light of day behind the paper.
                if (y >= 3 && y <= 5 && bay >= 2 && bay <= 6 && Math.min(ax, az) < HALF - 1) {
                    Direction.Axis across = in.getClockWise().getAxis();
                    return ModBlocks.SHOJI.get().defaultBlockState().setValue(IronBarsBlock.EAST, across == Direction.Axis.X).setValue(IronBarsBlock.WEST, across == Direction.Axis.X)
                            .setValue(IronBarsBlock.NORTH, across == Direction.Axis.Z).setValue(IronBarsBlock.SOUTH, across == Direction.Axis.Z);
                }
                int whose = y == 9 && Math.min(ax, az) < HALF - 1 ? banner(in, along) : 0;
                if (whose != 0) {
                    return ModBlocks.DIVISION_BANNER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, in)
                            .setValue(DivisionBannerBlock.DIVISION, DivisionBannerBlock.Division.values()[whose - 1]);
                }
            }
            return AIR;
        }

        /** The First's hangs in the middle of the north wall, the next six down the west one, and the last six down the east one. */
        private static int banner(Direction in, int along) {
            int place = Math.floorMod(along, 8) == 4 ? Math.floorDiv(along + HALF, 8) : -1;
            return in == Direction.SOUTH && along == 0 ? 1 : place < 0 ? 0 : in == Direction.EAST ? 2 + place : in == Direction.WEST ? 8 + place : 0;
        }

        private static BlockState beam(Direction.Axis axis) {
            return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        }
    },
    /** Four more for two players who practise on each other ({@link io.github.masteryoga1.bleach.soul.Duel}), each the like of one above. */
    DUEL_HALL(null) {
        @Override
        public BlockState at(int x, int y, int z) {
            return GOTEI.at(x, y, z);
        }
    },
    DUEL_CAVERN(null) {
        @Override
        public BlockState at(int x, int y, int z) {
            return VISORED.at(x, y, z);
        }
    },
    DUEL_MACHINE(null) {
        @Override
        public BlockState at(int x, int y, int z) {
            return YUKIO.at(x, y, z);
        }
    },
    DUEL_BOOK(null) {
        @Override
        public BlockState at(int x, int y, int z) {
            return TSUKISHIMA.at(x, y, z);
        }
    },
    /** Three alike for the Hollow arena ({@link io.github.masteryoga1.bleach.soul.WaveArena}): a round floor with a mask on it, in high stands. */
    ARENA(null, GameStage.ARENA_TOP) {
        private static final String[] MASK = {"....#######....", "..###r#r####...", ".####r#r#####..", ".###r##r######.", "####r##r#######", "###r##r########",
                "###ooo###ooo###", "##ooooo#ooooo##", "###ooo###ooo###", "###############", "#######o#######", ".#####ooo#####.", ".#############.",
                "..#o#o#o#o#o#..", "..#o#o#o#o#o#..", "...o#o#o#o#o...", "....#######...."};

        @Override
        public BlockState at(int x, int y, int z) {
            double out = Math.sqrt(x * x + z * z);
            int grain = grain(x, z), narrow = Math.min(Math.abs(x), Math.abs(z));
            if (y < 0) {
                return AIR;
            }
            if (y == 0 && out < RING) {
                int row = z + MASK.length / 2, column = x + 7;
                char drawn = row >= 0 && row < MASK.length && column >= 0 && column < 15 ? MASK[row].charAt(column) : '.';
                return (drawn == '#' ? Blocks.WHITE_CONCRETE : drawn == 'r' ? Blocks.RED_CONCRETE : drawn == 'o' || out >= 11.5 && out < 12.6 ? Blocks.BLACK_CONCRETE
                        : grain % 4 == 0 ? Blocks.SMOOTH_STONE : grain % 7 == 0 ? Blocks.ANDESITE : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
            }
            if (out < RING) {
                // Four broken pillars to get behind, no two as high as each other.
                int px = Math.abs(x) - 11, pz = Math.abs(z) - 11, high = 3 + (x > 0 ? 1 : 0) + (z > 0 ? 2 : 0);
                return px >= 0 && px <= 1 && pz >= 0 && pz <= 1 && y <= high - (px + pz == 2 ? 1 : 0) ? Blocks.BONE_BLOCK.defaultBlockState() : AIR;
            }
            if (out < RING + 1.2) {
                // The wall about it, a dark gate in each of its four sides, and above it one that nobody sees.
                boolean gate = narrow <= 2 && y <= 4;
                return y > RAIL ? WALL : (gate ? Blocks.BLACK_CONCRETE : narrow == 3 ? Blocks.BONE_BLOCK : y == RAIL ? Blocks.QUARTZ_BRICKS
                        : grain % 6 == 0 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.SMOOTH_QUARTZ).defaultBlockState();
            }
            int step = step(out);
            return y <= step ? ((step & 1) == 0 ? Blocks.DEEPSLATE_TILES : Blocks.QUARTZ_BRICKS).defaultBlockState()
                    : y == step + 1 && grain == 3 ? Blocks.SOUL_LANTERN.defaultBlockState() : AIR;
        }
    },
    ARENA_SECOND(null, GameStage.ARENA_TOP) {
        @Override
        public BlockState at(int x, int y, int z) {
            return ARENA.at(x, y, z);
        }
    },
    ARENA_THIRD(null, GameStage.ARENA_TOP) {
        @Override
        public BlockState at(int x, int y, int z) {
            return ARENA.at(x, y, z);
        }
    },
    /** Two alike for tournaments: as round as an arena and as high, with nothing to get behind, and a star of eight points on its floor, one for each who begins. */
    CUP(null, GameStage.ARENA_TOP) {
        @Override
        public BlockState at(int x, int y, int z) {
            double out = Math.sqrt(x * x + z * z), turn = (Math.toDegrees(Math.atan2(x, -z)) + 360.0) % 360.0;
            int grain = grain(x, z), narrow = Math.min(Math.abs(x), Math.abs(z));
            if (y < 0) {
                return AIR;
            }
            if (y == 0 && out < RING) {
                // From the tip of a point, 15 out, its edge runs in to where it meets the next.
                double off = Math.abs((turn + 22.5) % 45.0 - 22.5) / 22.5, star = 15.0 - 9.0 * Math.sqrt(off);
                return (out < 2.5 ? Blocks.GOLD_BLOCK : out < 4.5 ? Blocks.RED_CONCRETE : out < star ? (turn + 360.0) % 45.0 < 22.5 ? Blocks.YELLOW_CONCRETE : Blocks.ORANGE_CONCRETE
                        : out >= 17.5 && out < 18.6 ? Blocks.RED_CONCRETE : grain % 5 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.WHITE_CONCRETE).defaultBlockState();
            }
            if (out < RING) {
                return AIR;
            }
            if (out < RING + 1.2) {
                // Stripes all about it, as on a tent, under an edge of gold; four gates, and above it a wall that nobody sees.
                boolean gate = narrow <= 2 && y <= 4;
                return y > RAIL ? WALL : (gate ? Blocks.BLACK_CONCRETE : y == RAIL || narrow == 3 ? Blocks.GOLD_BLOCK : (int) (turn / 7.5) % 2 == 0 ? Blocks.RED_CONCRETE
                        : Blocks.WHITE_CONCRETE).defaultBlockState();
            }
            int step = step(out);
            return y <= step ? ((step & 1) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState()
                    : y == step + 1 && grain == 3 && IntStream.range(0, STANDS).noneMatch(each -> row(each, true) == x && row(each, false) == z) ? Blocks.LANTERN.defaultBlockState() : AIR;
        }
    },
    CUP_SECOND(null, GameStage.ARENA_TOP) {
        @Override
        public BlockState at(int x, int y, int z) {
            return CUP.at(x, y, z);
        }
    };

    /** Those that players duel on. */
    public static final List<GameStage> DUELS = List.of(DUEL_HALL, DUEL_CAVERN, DUEL_MACHINE, DUEL_BOOK);
    /** Those that Hollows come to in waves. */
    public static final List<GameStage> ARENAS = List.of(ARENA, ARENA_SECOND, ARENA_THIRD);
    /** Those that tournaments are fought on. */
    public static final List<GameStage> CUPS = List.of(CUP, CUP_SECOND);

    /** From its middle to its edge, the height of what stands on it, and half of Jackie's pool. */
    public static final int HALF = 24, TOP = 14, POOL = 3;
    /** From an arena's middle to its wall, the height of that wall, and that of an arena: a Gillian has room in it. */
    public static final double RING = 21.5;
    private static final int RAIL = 5, ARENA_TOP = 22;
    /** How many places there are to look on from in the stands of a cup's. */
    public static final int STANDS = 12;
    /** Over an arena's roof, which nobody sees, those who are down for now look on from here: half as wide as this, and so high. */
    private static final int GALLERY = 6, GALLERY_HIGH = 17;
    /** How far the pillars of the Gotei 13's hall stand from its middle, to the west and to the east. */
    private static final int PILLARS = 17;
    /** The lowest that anything of one lies, from its floor. */
    private static final int DEEP = -1;
    /** How many toy boxes there are on Riruka's, how far out each stands, and half its width: it is as high as it is wide. */
    public static final int BOXES = 4;
    private static final int BOX_OUT = 13, BOX_HALF = 1;
    /** How high every floor lies, and how far one stage lies from the next. */
    static final int FLOOR = 64, APART = 512;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), WALL = Blocks.BARRIER.defaultBlockState();
    /** How far from its middle the two that fight on it are set, to the north and to the south. */
    private static final double MARK = 11.0;

    @Nullable
    private final Person person;
    private final int top;

    GameStage(@Nullable Person person) {
        this(person, TOP);
    }

    GameStage(@Nullable Person person, int top) {
        this.person = person;
        this.top = top;
    }

    /** The one this person fights on, or null for one who has none yet. */
    @Nullable
    public static GameStage of(Person person) {
        return Arrays.stream(values()).filter(stage -> stage.person == person).findFirst().orElse(null);
    }

    /** The one of Xcution it belongs to, or null for the Visored's and the Gotei 13's. */
    @Nullable
    public Person person() {
        return person;
    }

    /** What stands here, from the middle of its floor. */
    public abstract BlockState at(int x, int y, int z);

    /** The block in the middle of its floor. */
    public BlockPos middle() {
        return new BlockPos((person == null ? ordinal() : person.ordinal()) * APART, FLOOR, 0);
    }

    /** Where the one it belongs to stands as a game begins, and the soul that plays, facing it. */
    public Vec3 mark(boolean player) {
        return Vec3.atBottomCenterOf(middle().above()).add(0.0, 0.0, player ? MARK : -MARK);
    }

    /** The height of what stands on it: its roof lies over that. */
    public int top() {
        return top;
    }

    /** All that is on it, up to its roof. */
    public AABB room() {
        return new AABB(middle()).inflate(HALF, 0.0, HALF).expandTowards(0.0, top, 0.0);
    }

    /** Whether players alone are on it: they duel, fight what comes in waves, or have a tournament. */
    public boolean isPlayers() {
        return DUELS.contains(this) || ARENAS.contains(this) || CUPS.contains(this);
    }

    /** How high the stands of a round stage are so far from its middle. */
    private static int step(double out) {
        return RAIL + (int) (out - RING - 1.2);
    }

    /** How far along x, or along z, this place to look on from is: three to each corner, one corner after the other. */
    private static int row(int stand, boolean x) {
        int far = stand / 4 % 3 == 0 ? 18 : stand / 4 % 3 == 1 == x ? 21 : 15;
        return (x ? stand & 1 : stand + 1 >> 1 & 1) == 0 ? far : -far;
    }

    /** Where one looks on from on a cup's, by its number from 0. */
    public Vec3 stand(int number) {
        int x = row(number, true), z = row(number, false);
        return Vec3.atBottomCenterOf(middle().offset(x, step(Math.sqrt(x * x + z * z)) + 1, z));
    }

    /** Whether this lies within the wall of a round stage, and not in its stands. */
    public boolean inRing(Vec3 at) {
        return at.subtract(Vec3.atBottomCenterOf(middle())).horizontalDistance() < RING + 1.2;
    }

    /** What lies over an arena's roof, for those who look on. */
    public AABB gallery() {
        return new AABB(middle().above(top + 2)).inflate(GALLERY, 0.0, GALLERY).expandTowards(0.0, GALLERY_HIGH, 0.0);
    }

    /** Where one who is down stands there. */
    public Vec3 seat() {
        return Vec3.atBottomCenterOf(middle().above(top + 2));
    }

    /** How high it is built: an arena with its gallery. */
    private int high() {
        return ARENAS.contains(this) ? top + GALLERY_HIGH + 2 : top + 1;
    }

    /** The block of this stage here, with what closes it in. */
    BlockState block(int x, int y, int z) {
        int wide = Math.max(Math.abs(x), Math.abs(z));
        return y > top + 1 ? wide > GALLERY + 1 || wide <= GALLERY && y < high() ? AIR : WALL : wide > HALF || y > top || y < DEEP ? WALL : at(x, y, z);
    }

    /** Loads the stage: every block of it is what it was, and none who fought here before, and nothing they left, is on it. */
    public void load(ServerLevel level) {
        BlockPos middle = middle();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -HALF - 1; x <= HALF + 1; x++) {
            for (int z = -HALF - 1; z <= HALF + 1; z++) {
                // Over the roof there is nothing but the gallery.
                int high = Math.max(Math.abs(x), Math.abs(z)) > GALLERY + 1 ? top + 1 : high();
                for (int y = DEEP - 1; y <= high; y++) {
                    BlockState state = block(x, y, z);
                    if (level.getBlockState(at.setWithOffset(middle, x, y, z)) != state) {
                        level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
        clear(level);
    }

    /** Takes all off it that is no player. */
    public void clear(ServerLevel level) {
        level.getEntities((Entity) null, room().expandTowards(0.0, high() - top, 0.0), entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }

    /** The middle of the foot of this box of Riruka's, from 0, on her floor. */
    public static BlockPos box(int number) {
        return new BlockPos((number & 1) == 0 ? -BOX_OUT : BOX_OUT, 0, (number & 2) == 0 ? -BOX_OUT : BOX_OUT);
    }

    /** Which box of Riruka's this block is one of, or -1; from the middle of her floor. */
    public static int boxAt(BlockPos at) {
        for (int box = 0; box < BOXES; box++) {
            BlockPos off = at.subtract(box(box));
            if (Math.abs(off.getX()) <= BOX_HALF && Math.abs(off.getZ()) <= BOX_HALF && off.getY() >= 1 && off.getY() <= 2 * BOX_HALF + 1) {
                return box;
            }
        }
        return -1;
    }

    /** Whether a heart that points south lies here, in the middle of a rug. */
    private static boolean heart(int x, int z) {
        int ax = Math.abs(x);
        return z >= -3 && z <= 4 && (z < -1 ? ax >= (z == -3 ? 1 : 0) && ax <= (z == -3 ? 3 : 4) : ax <= 4 - Math.max(0, z));
    }

    /** From 0 to 15, always the same for the same column. */
    private static int grain(int x, int z) {
        int mixed = x * 73428767 ^ z * 91278341;
        return (mixed ^ mixed >>> 13) >>> 5 & 15;
    }

    /** Whether a clock's hand turned so far from the north, so long and with half such a width, lies here. */
    private static boolean hand(int x, int z, double turned, double length, double half) {
        double sin = Math.sin(Math.toRadians(turned)), cos = -Math.cos(Math.toRadians(turned)), along = x * sin + z * cos;
        return along > 0.0 && along < length && Math.abs(x * cos - z * sin) < half;
    }
}
