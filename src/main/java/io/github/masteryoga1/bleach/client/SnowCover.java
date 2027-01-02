package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowSides;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent.SectionRenderingContext;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The snow that lies on Karakura Town on a snow day. It is no block: each client draws it over the highest block of every column as it
 * builds that part of the world ({@link AddSectionGeometryEvent}), on steps and fences as on roofs and trees, with a white edge that
 * hangs down where a roof or a wall ends. As it grows and melts, the parts it lies on are built anew, a few each tick.
 */
public final class SnowCover {
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("block/snow"), FRINGE = BleachMod.id("block/snow_fringe");
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    /** A part of the world and one column more on each side. */
    private static final int WIDE = SectionPos.SECTION_SIZE + 2;
    /** So many chunks are built anew in a tick, or so many when it has all to be gone, or there, at once. */
    private static final int CHUNKS_A_TICK = 2, IN_A_HURRY = 5;
    /** How far the white edge hangs down, and how far before the wall. */
    private static final float HANGS = 0.25F, BEFORE = 0.008F;
    /** The colour of its low edges, alpha first and red last. */
    private static final int EDGE = 0xFFF2E6DE;
    private static final BlockState LAYER = Blocks.SNOW.defaultBlockState();

    /** The step that was last asked to be drawn, for which town, and the chunks that still have to be. */
    private static int shown;
    @Nullable
    private static BlockPos town;
    private static final ArrayDeque<ChunkPos> WAITING = new ArrayDeque<>();
    private static int each = CHUNKS_A_TICK;

    private SnowCover() {
    }

    /** What the server says falls, or null. */
    static void set(@Nullable SnowGround.Fall fall) {
        SnowGround.tell(fall);
    }

    /** Left the world. */
    static void forget() {
        SnowGround.tell(null);
        SnowSides.tell(Map.of(), false);
        WAITING.clear();
        shown = 0;
        town = null;
    }

    // ---- When it is drawn anew ----

    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }
        SnowGround.Fall fall = SnowGround.in(level);
        int step = fall == null ? 0 : fall.step(level);
        if (step != shown) {
            if (fall != null) {
                town = fall.corner();
            }
            if (town != null) {
                wake(level, town, minecraft.player.chunkPosition());
            }
            each = Math.abs(step - shown) > 1 ? IN_A_HURRY : CHUNKS_A_TICK;
            shown = step;
        }
        for (int chunk = 0; chunk < each && !WAITING.isEmpty(); chunk++) {
            draw(minecraft, level, WAITING.poll());
        }
    }

    /** All chunks of the town that are here are to be drawn anew, the nearest first. */
    private static void wake(ClientLevel level, BlockPos corner, ChunkPos from) {
        WAITING.clear();
        int first = -SnowCourse.REACH, last = KarakuraPlan.SIZE + SnowCourse.REACH;
        List<ChunkPos> all = new ArrayList<>();
        for (int x = corner.getX() + first >> 4; x <= corner.getX() + last >> 4; x++) {
            for (int z = corner.getZ() + first >> 4; z <= corner.getZ() + last >> 4; z++) {
                if (level.getChunkSource().hasChunk(x, z)) {
                    all.add(new ChunkPos(x, z));
                }
            }
        }
        all.sort(Comparator.comparingInt(from::distanceSquared));
        WAITING.addAll(all);
    }

    /** Has the parts of this chunk drawn anew that snow can lie in. */
    private static void draw(Minecraft minecraft, ClientLevel level, ChunkPos at) {
        if (level.dimension() != Level.OVERWORLD || !level.getChunkSource().hasChunk(at.x, at.z)) {
            return;
        }
        LevelChunk chunk = level.getChunk(at.x, at.z);
        int sections = 0;
        BlockPos.MutableBlockPos here = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), last = Math.max(level.getMinBuildHeight(), y - SnowGround.FALLS_PAST);
                // Down past leaves and wires to where no more of it falls.
                for (; y >= last; y--) {
                    here.set(x, y, z);
                    BlockState state = chunk.getBlockState(here);
                    if (!state.isAir()) {
                        sections |= 1 << Math.min(chunk.getSectionIndex(y), 31);
                    }
                    if (!SnowGround.lets(level, here, state)) {
                        break;
                    }
                }
            }
        }
        for (int index = 0; index < level.getSectionsCount(); index++) {
            if ((sections >> Math.min(index, 31) & 1) != 0) {
                minecraft.levelRenderer.setSectionDirty(at.x, level.getSectionYFromSectionIndex(index), at.z);
            }
        }
    }

    // ---- How it is drawn ----

    static void onSection(AddSectionGeometryEvent event) {
        if (event.getLevel() != Minecraft.getInstance().level) {
            return;
        }
        SnowGround.Fall fall = SnowGround.in(event.getLevel());
        BlockPos origin = event.getSectionOrigin();
        int step = fall == null ? 0 : fall.step(event.getLevel());
        if (step == 0 || fall.out(origin.getX(), origin.getZ()) > SnowCourse.REACH + 16) {
            return;
        }
        // The heights are read here, as the map of them belongs to the game's own thread.
        int[] tops = new int[WIDE * WIDE];
        boolean any = false;
        for (int x = 0; x < WIDE; x++) {
            for (int z = 0; z < WIDE; z++) {
                int top = event.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, origin.getX() + x - 1, origin.getZ() + z - 1) - 1;
                tops[x * WIDE + z] = top;
                any |= x > 0 && z > 0 && x < WIDE - 1 && z < WIDE - 1 && top >= origin.getY() && top - SnowGround.FALLS_PAST < origin.getY() + SectionPos.SECTION_SIZE;
            }
        }
        if (any) {
            BlockPos from = origin.immutable();
            event.addRenderer(context -> new Piece(context, fall, step, from, tops).draw());
        }
    }

    /** One part of the world with the snow on it. */
    private static final class Piece {
        private final SectionRenderingContext context;
        private final BlockAndTintGetter level;
        private final SnowGround.Fall fall;
        private final int step;
        private final BlockPos origin;
        private final int[] tops;
        /** Of each column the lowest block that snow falls on, and the lowest of the leaves over that; read as they are asked for. */
        private final int[] floors = new int[WIDE * WIDE], leaves = new int[WIDE * WIDE];
        private final TextureAtlasSprite snow, fringe;
        private final ModelBlockRenderer renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        private final RandomSource random = RandomSource.create();
        /** What lies over the block and in it, the edges of both, and what hangs down before it. */
        private final List<BakedQuad> above = new ArrayList<>(), within = new ArrayList<>(), edgesAbove = new ArrayList<>(), edgesWithin = new ArrayList<>(), hanging = new ArrayList<>();

        private Piece(SectionRenderingContext context, SnowGround.Fall fall, int step, BlockPos origin, int[] tops) {
            this.context = context;
            this.level = context.getRegion();
            this.fall = fall;
            this.step = step;
            this.origin = origin;
            this.tops = tops;
            var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
            this.snow = atlas.apply(SNOW);
            this.fringe = atlas.apply(FRINGE);
            Arrays.fill(floors, Integer.MAX_VALUE);
        }

        private int column(int x, int z) {
            int at = (x - origin.getX() + 1) * WIDE + z - origin.getZ() + 1;
            if (floors[at] == Integer.MAX_VALUE) {
                BlockPos.MutableBlockPos here = new BlockPos.MutableBlockPos(x, tops[at], z);
                leaves[at] = Integer.MAX_VALUE;
                for (int last = Math.max(level.getMinBuildHeight(), tops[at] - SnowGround.FALLS_PAST); here.getY() > last; here.move(Direction.DOWN)) {
                    BlockState state = level.getBlockState(here);
                    if (!SnowGround.lets(level, here, state)) {
                        break;
                    }
                    if (state.is(BlockTags.LEAVES)) {
                        leaves[at] = here.getY();
                    }
                }
                floors[at] = here.getY();
            }
            return at;
        }

        /** How deep it lies at this height of a column, in blocks: nothing under a roof, and a little less under a tree. */
        private float depth(int x, int y, int z) {
            int at = column(x, z), depth = y < floors[at] || y > tops[at] ? 0 : fall.depth(x, z, step);
            return (depth > 1 && y < leaves[at] ? depth - 1 : depth) / 16.0F;
        }

        private void draw() {
            for (int x = origin.getX(); x < origin.getX() + SectionPos.SECTION_SIZE; x++) {
                for (int z = origin.getZ(); z < origin.getZ() + SectionPos.SECTION_SIZE; z++) {
                    int at = column(x, z), top = Math.min(tops[at], origin.getY() + SectionPos.SECTION_SIZE - 1);
                    if (fall.depth(x, z, step) > 0) {
                        for (int y = Math.max(floors[at], origin.getY()); y <= top; y++) {
                            lie(new BlockPos(x, y, z), depth(x, y, z));
                        }
                    }
                }
            }
        }

        private void lie(BlockPos at, float deep) {
            BlockState state = level.getBlockState(at);
            if (!SnowGround.holds(level, at, state)) {
                return;
            }
            List.of(above, within, edgesAbove, edgesWithin, hanging).forEach(List::clear);
            if (state.isSolidRender(level, at)) {
                top(0.0F, 0.0F, 1.0F, 1.0F, 1.0F, deep);
                for (Direction side : SIDES) {
                    edge(at, side, 0.0F, 1.0F, 1.0F, deep);
                }
            } else {
                shaped(at, state.getShape(level, at), deep);
            }
            lay(at, within, RenderType.solid(), true);
            lay(at, edgesWithin, RenderType.solid(), false);
            lay(at, hanging, RenderType.cutoutMipped(), true);
            lay(at.above(), above, RenderType.solid(), true);
            lay(at.above(), edgesAbove, RenderType.solid(), false);
        }

        /** On a block that is no whole one it lies on each level part of it: a step, the post of a fence. */
        private void shaped(BlockPos at, VoxelShape shape, float deep) {
            if (shape.isEmpty()) {
                return;
            }
            DoubleList xs = shape.getCoords(Direction.Axis.X), zs = shape.getCoords(Direction.Axis.Z);
            int wide = xs.size() - 1, long_ = zs.size() - 1;
            float[][] heights = new float[wide][long_];
            for (int x = 0; x < wide; x++) {
                for (int z = 0; z < long_; z++) {
                    heights[x][z] = (float) shape.max(Direction.Axis.Y, (xs.getDouble(x) + xs.getDouble(x + 1)) / 2.0, (zs.getDouble(z) + zs.getDouble(z + 1)) / 2.0);
                }
            }
            for (int x = 0; x < wide; x++) {
                for (int z = 0; z < long_; z++) {
                    float height = heights[x][z];
                    if (height < 0.0F || height > 1.0F) {
                        continue;
                    }
                    float west = (float) xs.getDouble(x), east = (float) xs.getDouble(x + 1), north = (float) zs.getDouble(z), south = (float) zs.getDouble(z + 1);
                    top(west, north, east, south, height, deep);
                    for (Direction side : SIDES) {
                        int next = side.getAxis() == Direction.Axis.X ? x + side.getStepX() : x, beyond = side.getAxis() == Direction.Axis.Z ? z + side.getStepZ() : z;
                        boolean alongX = side.getAxis() == Direction.Axis.Z;
                        float from = alongX ? west : north, to = alongX ? east : south, border = switch (side) {
                            case NORTH -> north;
                            case SOUTH -> south;
                            case WEST -> west;
                            default -> east;
                        };
                        if (next >= 0 && next < wide && beyond >= 0 && beyond < long_) {
                            if (heights[next][beyond] < height) {
                                side(side, from, to, border, height, height + deep);
                            }
                        } else if (border > 0.001F && border < 0.999F) {
                            // The block itself ends before the next column does.
                            side(side, from, to, border, height, height + deep);
                        } else {
                            edge(at, side, from, to, height, deep);
                        }
                    }
                }
            }
        }

        /** Where the snow on this block ends at the next column: its edge, if that lies lower, and the white that hangs down a wall. */
        private void edge(BlockPos at, Direction side, float from, float to, float height, float deep) {
            BlockPos next = at.relative(side), over = next.above();
            if (level.getBlockState(over).isSolidRender(level, over)) {
                return;
            }
            BlockState beside = level.getBlockState(next);
            float middle = (from + to) / 2.0F;
            VoxelShape shape = beside.getShape(level, next);
            double ground = shape.isEmpty() ? -1.0 : beside.isSolidRender(level, next) ? 1.0 : side.getAxis() == Direction.Axis.X ? shape.max(Direction.Axis.Y, side.getStepX() > 0 ? 0.01 : 0.99, middle)
                    : shape.max(Direction.Axis.Y, middle, side.getStepZ() > 0 ? 0.01 : 0.99);
            float snowed = (float) Math.max(ground, -1.0);
            if (ground >= 0.0 && SnowGround.holds(level, next, beside)) {
                snowed += depth(next.getX(), next.getY(), next.getZ());
            }
            float border = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
            if (snowed < height + deep) {
                side(side, from, to, border, Math.max(height, snowed), height + deep);
            }
            if (height >= 1.0F && ground < 1.0 - HANGS) {
                border += BEFORE * (border > 0.5F ? 1.0F : -1.0F);
                hanging.add(quad(side, fringe, box(side, from, to, border, 1.0F - HANGS, 1.0F), 0.0F, HANGS, -1, true));
            }
        }

        private void top(float west, float north, float east, float south, float height, float deep) {
            float up = height + deep;
            boolean over = up > 1.0F;
            float y = over ? up - 1.0F : up;
            (over ? above : within).add(quad(Direction.UP, snow, new float[] {y, y, north, south, west, east}, 0.0F, 0.0F, -1, true));
        }

        /** An upright strip of it on this side, from one height up to another. The game would draw so low a one almost black, so it has its own shade. */
        private void side(Direction side, float from, float to, float border, float low, float high) {
            if (low < 1.0F && high > 1.0F) {
                side(side, from, to, border, low, 1.0F);
                low = 1.0F;
            }
            boolean over = high > 1.0F;
            float down = over ? 1.0F : 0.0F;
            (over ? edgesAbove : edgesWithin).add(quad(side, snow, box(side, from, to, border, low - down, high - down), 1.0F - (high - low), 1.0F, EDGE, false));
        }

        /** An upright strip as the six faces of a box, in the order of {@link Direction}. */
        private static float[] box(Direction side, float from, float to, float border, float low, float high) {
            return side.getAxis() == Direction.Axis.Z ? new float[] {low, high, border, border, from, to} : new float[] {low, high, from, to, border, border};
        }

        private void lay(BlockPos at, List<BakedQuad> quads, RenderType type, boolean shaded) {
            if (quads.isEmpty()) {
                return;
            }
            PoseStack pose = context.getPoseStack();
            pose.pushPose();
            pose.translate(at.getX() - origin.getX(), at.getY() - origin.getY(), at.getZ() - origin.getZ());
            renderer.tesselateBlock(level, new SimpleBakedModel(List.copyOf(quads), NONE, shaded, true, false, snow, ItemTransforms.NO_TRANSFORMS, ItemOverrides.EMPTY),
                    LAYER, at, pose, context.getOrCreateChunkBuffer(type), false, random, 0L, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static final Map<Direction, List<BakedQuad>> NONE = Map.of(Direction.DOWN, List.of(), Direction.UP, List.of(), Direction.NORTH, List.of(), Direction.SOUTH, List.of(),
            Direction.WEST, List.of(), Direction.EAST, List.of());

    /** One face of this box, its corners in the order the game's own light falls on them, with the picture from this height of it to that on it. */
    private static BakedQuad quad(Direction face, TextureAtlasSprite sprite, float[] box, float top, float bottom, int colour, boolean shade) {
        int[] data = new int[32];
        FaceInfo info = FaceInfo.fromFacing(face);
        for (int corner = 0; corner < 4; corner++) {
            FaceInfo.VertexInfo vertex = info.getVertexInfo(corner);
            float x = box[vertex.xFace], y = box[vertex.yFace], z = box[vertex.zFace];
            float u = face.getAxis() == Direction.Axis.X ? z : x, v;
            if (face.getAxis() == Direction.Axis.Y) {
                v = z;
            } else {
                v = vertex.yFace == Direction.UP.get3DDataValue() ? top : bottom;
            }
            int at = corner * 8;
            data[at] = Float.floatToRawIntBits(x);
            data[at + 1] = Float.floatToRawIntBits(y);
            data[at + 2] = Float.floatToRawIntBits(z);
            data[at + 3] = colour;
            data[at + 4] = Float.floatToRawIntBits(sprite.getU(u));
            data[at + 5] = Float.floatToRawIntBits(sprite.getV(v));
        }
        return new BakedQuad(data, -1, face, sprite, shade);
    }
}
