package io.github.masteryoga1.bleach.hide;

import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.race.RacePlan;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/**
 * The playgrounds of hide-and-seek, in Yukio's world, far from his stages and from the race tracks: every block of each, and where one
 * may hide in it. All is written from the middle, where the den is at which the seeker counts, and whose floor is one under 0.
 */
public enum HidePlace {
    /** Four corners of a little old town at night: a house to hide in, one to hide under, a market and a shrine among trees. */
    STREET(21) {
        @Override
        void lay(Scenery scene) {
            scene.ground(21, (x, z) -> Math.abs(x) <= 2 || Math.abs(z) <= 2 ? Scenery.grain(x, 0, z) < 4 ? Blocks.ANDESITE : Scenery.grain(x, 0, z) < 9 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE
                    : Scenery.grain(x, 1, z) < 3 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK);
            scene.round(22, 4, (along, y) -> y == 3 ? ModBlocks.ROOF_TILES.get() : y == 0 || along % 5 == 0 ? ModBlocks.BLACK_PLASTER.get() : ModBlocks.WHITE_PLASTER.get());
            for (int side = -1; side <= 1; side += 2) {
                scene.post(3 * side, 3 * side, side < 0 ? Direction.EAST : Direction.WEST, ModBlocks.PAPER_LANTERN.get());
                scene.post(3 * side, 13 * side, side < 0 ? Direction.EAST : Direction.WEST, ModBlocks.RED_FESTIVAL_LANTERN.get());
                scene.post(13 * side, -3 * side, side < 0 ? Direction.SOUTH : Direction.NORTH, ModBlocks.RED_FESTIVAL_LANTERN.get());
            }
            house(scene);
            stilts(scene);
            market(scene);
            shrine(scene);
        }

        /** The north-east: a house of three rooms, with a closet, a screen and a kitchen to hide in. */
        private static void house(Scenery scene) {
            scene.fill(6, -1, -18, 18, -1, -6, ModBlocks.TATAMI.get());
            scene.walls(6, -18, 18, -6, 0, 4);
            // Its ways in: from the street on two sides, and by the back.
            scene.clear(9, 0, -6, 10, 2, -6);
            scene.clear(6, 0, -12, 6, 2, -11);
            scene.clear(15, 0, -18, 15, 2, -18);
            for (int x = 7; x <= 17; x++) {
                for (int y = 0; y <= 2; y++) {
                    if (x != 11 && x != 12) {
                        scene.set(x, y, -11, Scenery.paper(true));
                    }
                }
            }
            for (int z = -17; z <= -12; z++) {
                for (int y = 0; y <= 2; y++) {
                    if (z != -14) {
                        scene.set(13, y, z, Scenery.paper(false));
                    }
                }
            }
            // The closet in the corner, and a screen that stands in the room.
            scene.fill(7, 0, -16, 9, 2, -16, Blocks.DARK_OAK_PLANKS);
            scene.clear(9, 0, -16, 9, 1, -16);
            scene.spot(7, 0, -17, Direction.EAST);
            scene.fill(16, 0, -9, 16, 1, -8, Blocks.BARREL);
            scene.spot(17, 0, -8, Direction.NORTH);
            scene.fill(14, 0, -15, 15, 1, -15, Blocks.DARK_OAK_PLANKS);
            scene.spot(14, 0, -16, Direction.EAST);
            scene.set(9, 0, -9, ModBlocks.LOW_TABLE.get());
            scene.set(12, 0, -8, ModBlocks.CUSHION.get());
            scene.set(9, 0, -13, ModBlocks.CUSHION.get());
            scene.fill(7, 3, -17, 17, 3, -7, Blocks.DARK_OAK_PLANKS);
            for (int[] at : new int[][] {{9, -8}, {15, -8}, {10, -14}, {16, -13}}) {
                scene.set(at[0], 2, at[1], Scenery.hung(ModBlocks.PAPER_LANTERN.get()));
            }
            scene.roof(6, -18, 18, -6, 4, 7);
            // Between the house and the wall.
            scene.fill(19, 0, -14, 20, 1, -14, Blocks.BARREL);
            scene.clear(20, 0, -14, 20, 1, -14);
            scene.spot(19, 0, -15, Direction.NORTH);
            scene.bush(5, -20, Blocks.FLOWERING_AZALEA_LEAVES, Direction.EAST);
        }

        /** The north-west: a house on stilts, with a stair up to it, and room enough under it for one who crouches. */
        private static void stilts(Scenery scene) {
            scene.walls(-18, -18, -6, -7, 2, 4);
            for (int x = -18; x <= -6; x++) {
                for (int z = -18; z <= -7; z++) {
                    scene.set(x, 1, z, Scenery.slab(Blocks.SPRUCE_SLAB, true));
                    if ((x + 18) % 4 == 0 && (z + 18) % 4 == 3 || (x == -18 || x == -6) && (z == -18 || z == -7)) {
                        scene.set(x, 0, z, Scenery.log(Blocks.SPRUCE_LOG, Direction.Axis.Y));
                    }
                }
            }
            // A walk before it, and the stair; some of it is shut off below, so that nobody is seen there from the den.
            for (int x = -18; x <= -6; x++) {
                for (int z = -6; z <= -5; z++) {
                    scene.set(x, 1, z, Scenery.slab(Blocks.SPRUCE_SLAB, true));
                }
            }
            scene.fill(-10, 0, -5, -6, 1, -5, Blocks.SPRUCE_PLANKS);
            scene.fill(-6, 0, -14, -6, 1, -10, Blocks.SPRUCE_PLANKS);
            for (int x = -13; x <= -11; x++) {
                scene.set(x, 1, -4, Scenery.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
                scene.set(x, 0, -4, Blocks.SPRUCE_PLANKS);
                scene.set(x, 0, -3, Scenery.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            }
            scene.clear(-13, 2, -7, -11, 4, -7);
            scene.clear(-18, 2, -12, -18, 4, -12);
            for (int y = 2; y <= 4; y++) {
                for (int z = -17; z <= -8; z++) {
                    if (z != -10 && z != -9 && z != -16) {
                        scene.set(-10, y, z, Scenery.paper(false));
                    }
                }
            }
            scene.fill(-17, 5, -17, -7, 5, -8, Blocks.DARK_OAK_PLANKS);
            scene.fill(-16, 2, -15, -14, 3, -15, Blocks.BARREL);
            scene.spot(-15, 2, -16, Direction.EAST);
            scene.fill(-9, 2, -12, -8, 3, -12, Blocks.BOOKSHELF);
            scene.spot(-7, 2, -13, Direction.SOUTH);
            scene.set(-13, 2, -11, ModBlocks.LOW_TABLE.get());
            scene.set(-14, 2, -11, ModBlocks.CUSHION.get());
            scene.set(-8, 2, -16, ModBlocks.CUSHION.get());
            for (int[] at : new int[][] {{-14, -10}, {-8, -10}, {-13, -15}}) {
                scene.set(at[0], 4, at[1], Scenery.hung(ModBlocks.PAPER_LANTERN.get()));
            }
            scene.roof(-18, -18, -6, -7, 6, 6);
            // Under it: nobody who stands upright gets there, and no computer player.
            scene.spot(-12, 0, -13, Direction.SOUTH, false);
            scene.spot(-8, 0, -16, Direction.EAST, false);
            scene.spot(-16, 0, -9, Direction.SOUTH, false);
            // A ladder's worth of boxes by the back way.
            scene.set(-19, 0, -12, Blocks.SPRUCE_PLANKS);
            scene.set(-19, 0, -11, Scenery.slab(Blocks.SPRUCE_SLAB, false));
            scene.set(-20, 0, -14, Blocks.HAY_BLOCK);
            scene.set(-19, 0, -14, Blocks.HAY_BLOCK);
            scene.set(-19, 1, -14, Blocks.HAY_BLOCK);
            scene.set(-20, 1, -14, Blocks.HAY_BLOCK);
            scene.spot(-20, 0, -16, Direction.NORTH);
        }

        /** The south-west: three stalls, a heap of boxes with a hole in it, and a cart of hay. */
        private static void market(Scenery scene) {
            Block[] cloths = {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.YELLOW_WOOL};
            for (int which = 0; which < 3; which++) {
                int x = -18 + which * 5;
                scene.fill(x, 0, 5, x + 3, 0, 5, Blocks.BARREL);
                scene.fill(x, 0, 8, x + 3, 1, 8, Blocks.SPRUCE_PLANKS);
                scene.fill(x, 1, 5, x, 2, 5, Blocks.DARK_OAK_FENCE);
                scene.fill(x + 3, 2, 5, x + 3, 2, 5, Blocks.DARK_OAK_FENCE);
                scene.fill(x + 3, 0, 5, x + 3, 1, 7, Blocks.SPRUCE_PLANKS);
                scene.fill(x, 2, 8, x, 2, 8, Blocks.DARK_OAK_FENCE);
                scene.fill(x + 3, 2, 8, x + 3, 2, 8, Blocks.DARK_OAK_FENCE);
                for (int dx = 0; dx <= 3; dx++) {
                    scene.fill(x + dx, 3, 4, x + dx, 3, 8, (dx & 1) == 0 ? cloths[which] : Blocks.WHITE_WOOL);
                }
                scene.set(x + 1, 1, 5, which == 0 ? Blocks.MELON : which == 1 ? Blocks.PUMPKIN : ModBlocks.GOLDFISH_BOWL.get());
                // Behind the counter.
                scene.spot(x + 1, 0, 6, Direction.EAST);
            }
            // The heap, whose middle is hollow: in by the south.
            scene.fill(-10, 0, 12, -5, 1, 17, Blocks.SPRUCE_PLANKS);
            for (int x = -10; x <= -5; x++) {
                for (int z = 12; z <= 17; z++) {
                    int high = 2 + (Scenery.grain(x, 2, z) >> 2) % 2;
                    for (int y = 0; y < high; y++) {
                        scene.set(x, y, z, (x + y + z) % 3 == 0 ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.SOUTH) : Scenery.of((x ^ z) % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_LOG));
                    }
                }
            }
            scene.fill(-9, 2, 13, -6, 2, 17, Blocks.SPRUCE_PLANKS);
            scene.clear(-8, 0, 14, -8, 1, 17);
            scene.clear(-7, 0, 14, -6, 1, 14);
            scene.spot(-6, 0, 14, Direction.WEST);
            // The cart, with one side of its load dug out.
            scene.fill(-18, 0, 13, -15, 0, 16, Blocks.SPRUCE_PLANKS);
            scene.fill(-18, 1, 13, -15, 2, 16, Blocks.HAY_BLOCK);
            scene.clear(-17, 1, 14, -16, 2, 16);
            scene.set(-17, 0, 17, Scenery.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            scene.set(-16, 0, 17, Scenery.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            scene.spot(-17, 1, 14, Direction.SOUTH);
            scene.fill(-20, 0, 19, -20, 1, 19, Blocks.BARREL);
            scene.fill(-19, 0, 19, -19, 0, 19, Blocks.BARREL);
            scene.spot(-20, 0, 20, Direction.EAST);
            scene.bush(-13, 19, Blocks.AZALEA_LEAVES, Direction.EAST);
            scene.post(-4, 9, Direction.WEST, ModBlocks.PAPER_LANTERN.get());
        }

        /** The south-east: a red gate, a path to a little shrine, and trees and tall grass about it. */
        private static void shrine(Scenery scene) {
            for (int z = 3; z <= 12; z++) {
                scene.fill(11, -1, z, 13, -1, z, Blocks.POLISHED_ANDESITE);
            }
            for (int side = -1; side <= 1; side += 2) {
                scene.fill(12 + side * 2, 0, 4, 12 + side * 2, 4, 4, Blocks.RED_CONCRETE);
                scene.set(12 + side * 2, 0, 9, ModBlocks.STONE_LANTERN.get());
            }
            scene.fill(9, 5, 4, 15, 5, 4, Blocks.BLACK_CONCRETE);
            scene.fill(10, 3, 4, 14, 3, 4, Blocks.RED_CONCRETE);
            // The shrine on its step, open in front; behind its altar is room for one.
            scene.fill(8, 0, 13, 16, 0, 19, Blocks.POLISHED_ANDESITE);
            for (int x = 11; x <= 13; x++) {
                scene.set(x, 0, 12, Scenery.stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.SOUTH, false));
            }
            scene.walls(9, 14, 15, 18, 1, 4);
            scene.clear(11, 1, 14, 13, 3, 14);
            scene.fill(10, 0, 15, 14, 0, 17, ModBlocks.TATAMI.get());
            scene.fill(11, 1, 16, 13, 2, 16, Blocks.DARK_OAK_PLANKS);
            scene.set(12, 2, 16, Blocks.GOLD_BLOCK);
            scene.fill(10, 4, 15, 14, 4, 17, Blocks.DARK_OAK_PLANKS);
            scene.set(10, 3, 15, Scenery.hung(ModBlocks.RED_FESTIVAL_LANTERN.get()));
            scene.set(14, 3, 15, Scenery.hung(ModBlocks.RED_FESTIVAL_LANTERN.get()));
            scene.spot(12, 1, 17, Direction.WEST);
            scene.roof(9, 14, 15, 18, 5, 4);
            scene.spot(17, 0, 18, Direction.NORTH);
            scene.tree(6, 9, 6, 3, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES);
            scene.tree(18, 10, 7, 3, Blocks.DARK_OAK_LOG, ModBlocks.LEAVES.get(GardenTree.MAPLE).get());
            scene.bush(5, 14, Blocks.AZALEA_LEAVES, Direction.SOUTH);
            scene.bush(18, 5, Blocks.FLOWERING_AZALEA_LEAVES, Direction.EAST);
            // Grass as tall as a player, in a corner.
            for (int x = 15; x <= 21; x++) {
                for (int z = 19; z <= 21; z++) {
                    if (x > 16 || z > 19) {
                        scene.tall(x, 0, z, Scenery.grain(x, 3, z) < 7 ? Blocks.LARGE_FERN : Blocks.TALL_GRASS);
                    }
                }
            }
            for (int x = 4; x <= 7; x++) {
                for (int z = 18; z <= 21; z++) {
                    scene.tall(x, 0, z, Scenery.grain(x, 3, z) < 7 ? Blocks.LARGE_FERN : Blocks.TALL_GRASS);
                }
            }
            scene.spot(20, 0, 20, Direction.WEST);
            scene.spot(5, 0, 20, Direction.NORTH);
        }
    },
    /** One great hall full of shelves and boxes, with a loft over one corner of it. */
    STORE(21) {
        @Override
        void lay(Scenery scene) {
            scene.ground(21, (x, z) -> Math.floorMod(x, 7) == 3 || Math.floorMod(z, 7) == 3 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
            scene.round(22, 9, (along, y) -> y == 0 || y == 8 || Math.floorMod(along, 7) == 3 ? ModBlocks.BLACK_PLASTER.get() : ModBlocks.WHITE_PLASTER.get());
            // The roof, its beams, and the lanterns that hang from them.
            scene.fill(-22, 9, -22, 22, 9, 22, Blocks.DARK_OAK_PLANKS);
            for (int along = -18; along <= 18; along += 9) {
                scene.fill(-21, 8, along, 21, 8, along, Blocks.STRIPPED_SPRUCE_LOG);
                for (int x = -18; x <= 18; x += 9) {
                    scene.fill(x, 6, along, x, 7, along, Blocks.CHAIN);
                    scene.set(x, 5, along, Scenery.hung((x + along) % 2 == 0 ? ModBlocks.PAPER_LANTERN.get() : ModBlocks.RED_FESTIVAL_LANTERN.get()));
                }
            }
            scene.fill(-2, -1, -2, 2, -1, 2, Blocks.RED_WOOL);
            shelves(scene);
            boxes(scene);
            loft(scene);
            corner(scene);
        }

        /** All the east: rows of shelves, each with a way through and with a board left out that one fits in. */
        private static void shelves(Scenery scene) {
            for (int row = 0; row < 4; row++) {
                int x = 6 + row * 4, gap = row % 2 == 0 ? -7 : 6, hole = row % 2 == 0 ? 9 - row : -14 + row;
                for (int z = -19; z <= 19; z++) {
                    if (Math.abs(z - gap) <= 1 || Math.abs(z) <= 1) {
                        continue;
                    }
                    for (int y = 0; y <= 4; y++) {
                        int grain = Scenery.grain(x, y, z);
                        scene.set(x, y, z, Math.floorMod(z, 5) == 4 ? Scenery.log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Y) : y == 4 ? Scenery.slab(Blocks.DARK_OAK_SLAB, false)
                                : grain < 5 ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST) : Scenery.of(grain < 9 ? Blocks.BOOKSHELF : grain < 11 ? Blocks.HAY_BLOCK : grain < 13 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_OAK_WOOD));
                    }
                }
                scene.clear(x, 0, hole, x, 1, hole);
                // Shut on the far side, so that it can be seen from one only.
                scene.fill(x + 1, 0, hole, x + 1, 1, hole, Blocks.BARREL);
                scene.spot(x, 0, hole, Direction.WEST);
            }
            scene.fill(20, 0, -16, 21, 1, -16, Blocks.BARREL);
            scene.clear(20, 0, -16, 20, 1, -16);
            scene.fill(20, 0, -18, 20, 1, -17, Blocks.SPRUCE_PLANKS);
            scene.spot(21, 0, -18, Direction.NORTH);
            scene.fill(20, 0, 17, 20, 2, 18, Blocks.HAY_BLOCK);
            scene.spot(21, 0, 18, Direction.SOUTH);
        }

        /** The north-west: a hill of boxes that one can climb, and two ways into it. */
        private static void boxes(Scenery scene) {
            for (int x = -19; x <= -6; x++) {
                for (int z = -19; z <= -6; z++) {
                    int in = Math.min(Math.min(x + 20, -5 - x), Math.min(z + 20, -5 - z)), high = Math.min(4, in) - (Scenery.grain(x, 5, z) < 2 ? 1 : 0);
                    for (int y = 0; y < high; y++) {
                        int grain = Scenery.grain(x, y, z);
                        scene.set(x, y, z, grain < 5 ? Scenery.of(Blocks.BARREL) : Scenery.of(grain < 10 ? Blocks.SPRUCE_PLANKS : grain < 13 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.OAK_PLANKS));
                    }
                }
            }
            scene.fill(-17, 2, -17, -8, 2, -8, Blocks.SPRUCE_PLANKS);
            // From the east in, round a corner; and from the south.
            scene.clear(-11, 0, -14, -6, 1, -14);
            scene.clear(-11, 0, -16, -11, 1, -14);
            scene.spot(-11, 0, -16, Direction.SOUTH);
            scene.clear(-15, 0, -10, -15, 1, -6);
            scene.clear(-17, 0, -10, -15, 1, -10);
            scene.spot(-17, 0, -10, Direction.EAST);
            // A dip on its top.
            scene.fill(-14, 3, -14, -11, 3, -11, Blocks.SPRUCE_PLANKS);
            scene.fill(-14, 4, -14, -11, 4, -14, Blocks.BARREL);
            scene.fill(-14, 4, -13, -14, 4, -11, Blocks.BARREL);
            scene.clear(-13, 3, -13, -12, 3, -12);
            scene.spot(-13, 3, -13, Direction.EAST);
            scene.spot(-21, 0, -20, Direction.EAST);
        }

        /** The south-west: a loft on posts with a stair up to it, paper screens on it, and sacks and tubs under it. */
        private static void loft(Scenery scene) {
            for (int x = -21; x <= -7; x++) {
                for (int z = 8; z <= 21; z++) {
                    scene.set(x, 3, z, Scenery.slab(Blocks.SPRUCE_SLAB, true));
                }
            }
            for (int x = -21; x <= -7; x += 7) {
                for (int z = 8; z <= 20; z += 6) {
                    scene.fill(x, 0, z, x, 3, z, Blocks.DARK_OAK_LOG);
                }
            }
            for (int step = 0; step < 4; step++) {
                for (int z = 10; z <= 11; z++) {
                    scene.set(-3 - step, step, z, Scenery.stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
                    if (step > 0) {
                        scene.fill(-3 - step, 0, z, -3 - step, step - 1, z, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
            // Its rail, but for the head of the stair.
            for (int x = -21; x <= -7; x++) {
                scene.set(x, 4, 8, ModBlocks.BLACK_PLASTER_WALL.get());
            }
            for (int z = 8; z <= 21; z++) {
                if (z != 10 && z != 11) {
                    scene.set(-7, 4, z, ModBlocks.BLACK_PLASTER_WALL.get());
                }
            }
            for (int x = -20; x <= -10; x++) {
                for (int y = 4; y <= 6; y++) {
                    if (x != -15 && x != -16) {
                        scene.set(x, y, 14, Scenery.paper(true));
                    }
                }
            }
            for (int y = 4; y <= 6; y++) {
                scene.fill(-13, y, 15, -13, y, 18, Blocks.DARK_OAK_PLANKS);
            }
            scene.spot(-12, 4, 15, Direction.SOUTH);
            scene.fill(-20, 4, 18, -18, 5, 18, Blocks.HAY_BLOCK);
            scene.spot(-20, 4, 20, Direction.EAST);
            scene.set(-11, 4, 11, ModBlocks.LOW_TABLE.get());
            scene.set(-12, 4, 11, ModBlocks.CUSHION.get());
            scene.set(-17, 4, 16, ModBlocks.CUSHION.get());
            scene.spot(-20, 4, 12, Direction.EAST);
            scene.fill(-20, 4, 10, -18, 5, 10, Blocks.BARREL);
            scene.fill(-19, 4, 11, -19, 4, 11, Blocks.BARREL);
            // Under it.
            scene.fill(-19, 0, 12, -16, 1, 12, Blocks.HAY_BLOCK);
            scene.fill(-16, 0, 13, -16, 1, 15, Blocks.HAY_BLOCK);
            scene.spot(-17, 0, 13, Direction.SOUTH);
            scene.fill(-12, 0, 16, -9, 1, 16, Blocks.BARREL);
            scene.fill(-12, 0, 17, -12, 1, 19, Blocks.BARREL);
            scene.spot(-11, 0, 17, Direction.EAST);
            scene.fill(-5, 0, 12, -5, 1, 13, Blocks.BARREL);
            scene.spot(-6, 0, 13, Direction.SOUTH);
        }

        /** About the middle, and along the north and south walls: tubs, screens and a counter. */
        private static void corner(Scenery scene) {
            scene.fill(-3, 0, -12, 2, 1, -12, Blocks.BARREL);
            scene.spot(0, 0, -13, Direction.EAST);
            for (int x = -3; x <= 3; x++) {
                for (int y = 0; y <= 2; y++) {
                    scene.set(x, y, -18, Scenery.paper(true));
                }
            }
            scene.spot(0, 0, -20, Direction.EAST);
            scene.fill(-2, 0, 16, 2, 0, 16, Blocks.SPRUCE_PLANKS);
            scene.fill(-2, 1, 16, 2, 1, 16, Blocks.DARK_OAK_PLANKS);
            scene.fill(2, 0, 17, 2, 1, 18, Blocks.SPRUCE_PLANKS);
            scene.spot(1, 0, 17, Direction.WEST);
            scene.fill(-20, 0, -1, -17, 1, -1, Blocks.HAY_BLOCK);
            scene.fill(-17, 0, 0, -17, 1, 1, Blocks.HAY_BLOCK);
            scene.spot(-18, 0, 1, Direction.SOUTH);
        }
    },
    /** A garden under the moon: hedges, a pond with a bridge, a cave behind falling water, and trees whose blossoms hang to the ground. */
    GARDEN(21) {
        private static final String[] HEDGES = {
                "#######.#######.#####",
                "#.....#.#.....#.#...#",
                "#.###.#.#.###.#.#.#.#",
                "#.#...#...#.#.....#..",
                "#.#.#######.#####.###",
                "#.#.......#.....#....",
                "#.#######.#.###.####.",
                "#.........#.#.#......",
                "###.#####.#.#.######.",
                "....#...#.....#......"};

        @Override
        void lay(Scenery scene) {
            scene.ground(21, (x, z) -> Blocks.GRASS_BLOCK);
            scene.round(22, 5, (along, y) -> y == 4 ? ModBlocks.ROOF_TILES.get() : y == 0 ? Blocks.STONE_BRICKS : ModBlocks.WHITE_PLASTER.get());
            // A path of stones from the den to each side.
            for (int along = 2; along <= 20; along++) {
                if (along % 2 == 0) {
                    for (int[] way : new int[][] {{0, 1}, {1, 0}, {-1, 0}}) {
                        scene.set(way[0] * along, -1, way[1] * along, Blocks.POLISHED_ANDESITE);
                    }
                }
            }
            scene.fill(-2, -1, -2, 2, -1, 2, Blocks.POLISHED_ANDESITE);
            hedges(scene);
            pond(scene);
            cave(scene);
            teahouse(scene);
            moon(scene);
        }

        /** All the north: hedges higher than a head, with many ways through and a few that end. */
        private static void hedges(Scenery scene) {
            for (int row = 0; row < HEDGES.length; row++) {
                for (int column = 0; column < HEDGES[row].length(); column++) {
                    if (HEDGES[row].charAt(column) != '#') {
                        continue;
                    }
                    int x = -20 + column * 2, z = -20 + row * 2 - (row > 4 ? 1 : 0);
                    hedge(scene, x, z);
                    if (column + 1 < HEDGES[row].length() && HEDGES[row].charAt(column + 1) == '#') {
                        hedge(scene, x + 1, z);
                    }
                    if (row + 1 < HEDGES.length && HEDGES[row + 1].charAt(column) == '#') {
                        hedge(scene, x, z + 1);
                    }
                }
            }
            for (int[] at : new int[][] {{-15, -15, 3}, {-9, -18, 3}, {1, -15, 0}, {11, -18, 3}, {17, -14, 3}, {-13, -8, 1}, {5, -8, 0}}) {
                scene.spot(at[0], 0, at[1], Direction.from2DDataValue(at[2]));
            }
        }

        private static void hedge(Scenery scene, int x, int z) {
            for (int y = 0; y <= 2; y++) {
                scene.set(x, y, z, Scenery.leaves(Scenery.grain(x, y, z) < 4 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
            }
        }

        /** The east: a pond one deep, a bridge over it with room under it, and lotus. */
        private static void pond(Scenery scene) {
            for (int x = 5; x <= 20; x++) {
                for (int z = 1; z <= 13; z++) {
                    double out = Math.pow((x - 12.5) / 7.6, 2) + Math.pow((z - 7) / 5.6, 2) + Scenery.grain(x, 4, z) * 0.008;
                    if (out < 1.0) {
                        scene.set(x, -2, z, Blocks.GRAVEL);
                        scene.set(x, -1, z, Blocks.WATER);
                        if (Scenery.grain(x, 6, z) == 3 && Math.abs(x - 12) > 2) {
                            scene.set(x, 0, z, Scenery.grain(x, 7, z) < 8 ? ModBlocks.PINK_LOTUS.get() : ModBlocks.WHITE_LOTUS.get());
                        }
                    } else if (out < 1.3) {
                        scene.set(x, -1, z, Scenery.grain(x, 4, z) < 6 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRASS_BLOCK);
                    }
                }
            }
            // From the north to the south over it, up and down in steps of half a block.
            int[] rises = {1, 2, 3, 4, 4, 4, 4, 4, 4, 4, 3, 2, 1};
            for (int step = 0; step < rises.length; step++) {
                int z = 1 + step, half = rises[step];
                for (int x = 11; x <= 13; x++) {
                    scene.set(x, (half - 1) / 2, z, Scenery.slab(Blocks.MANGROVE_SLAB, half % 2 == 0));
                }
                for (int x = 10; x <= 14; x += 4) {
                    scene.set(x, (half - 1) / 2, z, Blocks.MANGROVE_PLANKS);
                    if (step % 3 == 0) {
                        scene.set(x, (half - 1) / 2 + 1, z, Blocks.MANGROVE_FENCE);
                    }
                }
            }
            // What it stands on, without which a head under it was seen from the den.
            for (int x = 10; x <= 14; x += 4) {
                for (int z = 6; z <= 8; z += 2) {
                    scene.fill(x, -1, z, x, 0, z, Blocks.MANGROVE_LOG);
                }
            }
            scene.spot(12, -1, 7, Direction.EAST);
            for (int[] at : new int[][] {{5, 3}, {19, 2}, {20, 12}}) {
                scene.set(at[0], 0, at[1], ModBlocks.STONE_LANTERN.get());
            }
        }

        /** The south-east: rocks with a cave in them, and water that falls before one of its mouths. */
        private static void cave(Scenery scene) {
            for (int x = 6; x <= 21; x++) {
                for (int z = 14; z <= 21; z++) {
                    double round = Math.pow((x - 15) / 8.0, 2) + Math.pow((z - 20) / 5.6, 2);
                    int high = (int) Math.round(6.5 * (1.0 - round) + Scenery.grain(x, 8, z) * 0.08);
                    for (int y = 0; y < high; y++) {
                        scene.set(x, y, z, Scenery.grain(x, y, z) < 4 ? Blocks.MOSSY_COBBLESTONE : Scenery.grain(x, y, z) < 9 ? Blocks.ANDESITE : Blocks.STONE);
                    }
                    if (high > 0) {
                        scene.set(x, high - 1, z, Scenery.grain(x, 9, z) < 9 ? Blocks.MOSS_BLOCK : Blocks.STONE);
                    }
                }
            }
            scene.clear(15, 0, 14, 16, 1, 19);
            scene.clear(11, 0, 19, 16, 1, 20);
            scene.clear(7, 0, 19, 10, 1, 19);
            scene.clear(17, 0, 17, 18, 1, 17);
            scene.fill(11, 2, 18, 17, 2, 20, Blocks.STONE);
            scene.fill(15, 2, 16, 18, 2, 18, Blocks.STONE);
            scene.set(13, 2, 19, Blocks.SHROOMLIGHT);
            scene.spot(18, 0, 17, Direction.WEST);
            scene.spot(12, 0, 20, Direction.EAST);
        }

        /** The south-west: a tea house open to the south, tall grass, and trees whose crowns hang down all about them. */
        private static void teahouse(Scenery scene) {
            scene.fill(-19, -1, 3, -11, -1, 10, ModBlocks.TATAMI.get());
            scene.walls(-19, 3, -11, 10, 0, 4);
            scene.clear(-17, 0, 10, -13, 2, 10);
            scene.clear(-11, 0, 5, -11, 2, 6);
            for (int z = 4; z <= 7; z++) {
                for (int y = 0; y <= 2; y++) {
                    scene.set(-15, y, z, Scenery.paper(false));
                }
            }
            scene.spot(-16, 0, 4, Direction.SOUTH);
            scene.fill(-13, 0, 8, -12, 1, 8, Blocks.BARREL);
            scene.spot(-12, 0, 9, Direction.WEST);
            scene.set(-17, 0, 7, ModBlocks.LOW_TABLE.get());
            scene.set(-18, 0, 7, ModBlocks.CUSHION.get());
            scene.fill(-18, 3, 4, -12, 3, 9, Blocks.DARK_OAK_PLANKS);
            scene.set(-17, 2, 8, Scenery.hung(ModBlocks.PAPER_LANTERN.get()));
            scene.set(-13, 2, 5, Scenery.hung(ModBlocks.PAPER_LANTERN.get()));
            scene.roof(-19, 3, -11, 10, 4, 5);
            scene.spot(-20, 0, 7, Direction.NORTH);
            tent(scene, -6, 16, ModBlocks.LEAVES.get(GardenTree.WISTERIA).get(), Direction.EAST);
            tent(scene, -16, 16, Blocks.CHERRY_LEAVES, Direction.NORTH);
            for (int x = -12; x <= -9; x++) {
                for (int z = 17; z <= 21; z++) {
                    scene.tall(x, 0, z, Scenery.grain(x, 3, z) < 7 ? Blocks.LARGE_FERN : Blocks.TALL_GRASS);
                }
            }
            scene.spot(-11, 0, 20, Direction.NORTH);
            for (int x = 1; x <= 5; x++) {
                for (int z = 16; z <= 21; z++) {
                    if (x > 1 || z > 18) {
                        scene.tall(x, 0, z, Scenery.grain(x, 3, z) < 7 ? Blocks.LARGE_FERN : Blocks.TALL_GRASS);
                    }
                }
            }
            scene.spot(3, 0, 20, Direction.WEST);
            scene.set(-3, 0, 4, ModBlocks.STONE_LANTERN.get());
            scene.set(3, 0, -3, ModBlocks.STONE_LANTERN.get());
        }

        /** A tree whose crown comes down to the ground all round, with a gap on this side: one sits inside against its trunk. */
        private static void tent(Scenery scene, int x, int z, Block leaves, Direction in) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int out = dx * dx + dz * dz;
                    for (int y = 0; y <= 6; y++) {
                        double wide = y < 4 ? 11.5 : 15.0 - (y - 3) * 4.0;
                        boolean shell = y >= 4 || out > 5;
                        boolean gap = y < 2 && dx * in.getStepX() + dz * in.getStepZ() == 3 && Math.abs(dx * in.getStepZ() + dz * in.getStepX()) == 0;
                        if (out <= wide && shell && !gap) {
                            scene.set(x + dx, y, z + dz, Scenery.leaves(leaves));
                        }
                    }
                }
            }
            scene.fill(x, 0, z, x, 5, z, Blocks.DARK_OAK_LOG);
            // Behind the trunk from where one comes in.
            scene.spot(x - in.getStepX(), 0, z - in.getStepZ(), in);
        }

        /** A great round moon over the corner of the hedges. */
        private static void moon(Scenery scene) {
            for (int x = -7; x <= 7; x++) {
                for (int y = -7; y <= 7; y++) {
                    if (x * x + y * y <= 52) {
                        scene.set(x - 25, 24 + y, -36, Scenery.grain(x >> 1, y >> 1, 3) < 3 ? Blocks.OCHRE_FROGLIGHT : Blocks.PEARLESCENT_FROGLIGHT);
                    }
                }
            }
        }
    };

    /**
     * Where one may hide.
     *
     * @param at    for its feet
     * @param yaw   which way one looks out of it
     * @param roomy whether one can walk in upright, as a computer player does
     */
    public record Spot(Vec3 at, float yaw, boolean roomy) {
    }

    /** How many play at most, with those the computer plays. */
    public static final int MOST = 10;
    private static final int APART = 1024, FAR = 6144, HIGH = 64;
    /** How far from the middle those who are to hide stand before it begins. */
    private static final double RING = 2.0;
    /** How far under the floor one has fallen out. */
    private static final int FALLEN = 9;

    private static final IntFunction<HidePlace> BY_ID = ByIdMap.continuous(HidePlace::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, HidePlace> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, HidePlace::ordinal);

    private final int half;
    @Nullable
    private Scenery scene;

    HidePlace(int half) {
        this.half = half;
    }

    abstract void lay(Scenery scene);

    // ---- What is asked of it ----

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("hide.bleach." + key());
    }

    public BlockPos middle() {
        return new BlockPos(ordinal() * APART, HIGH, FAR);
    }

    /** Whether this place is where the playgrounds are, and not the tracks or the stages of the same world. */
    public static boolean isFar(double z) {
        return z > FAR - APART;
    }

    /** Whether a body here is still in it, and has not fallen out. */
    public boolean holds(Vec3 at) {
        Vec3 off = at.subtract(den());
        return Math.abs(off.x) <= half + 2.0 && Math.abs(off.z) <= half + 2.0 && off.y > -FALLEN;
    }

    /** Where the seeker counts. */
    public Vec3 den() {
        return Vec3.atBottomCenterOf(middle());
    }

    /** Where the one of this number stands before it begins, about the den and looking away from it. */
    public Vec3 start(int which) {
        double turn = Math.PI * 2.0 * which / MOST;
        return den().add(-Math.sin(turn) * RING, 0.0, Math.cos(turn) * RING);
    }

    public float startYaw(int which) {
        return 360.0F * which / MOST;
    }

    private synchronized Scenery scene() {
        if (scene == null) {
            Scenery fresh = new Scenery(middle());
            lay(fresh);
            scene = fresh;
        }
        return scene;
    }

    /** All its blocks. Server side. */
    public RacePlan plan() {
        return scene().plan;
    }

    /** Where one may hide in it. */
    public List<Spot> spots() {
        return scene().spots();
    }
}
