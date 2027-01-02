package io.github.masteryoga1.bleach.snow;

import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Where the town's snow lies, asked the same way on the server and on a client ({@link SnowCourse}). */
public final class SnowGround {
    /** What a client has been told. Always null on a server of its own. */
    @Nullable
    private static volatile Fall told;
    /** How far snow falls past leaves and wires to what is under them, in blocks. */
    public static final int FALLS_PAST = 32;
    /** Which blocks snow falls past: plants, and what covers less than half of its place. */
    private static final Map<BlockState, Boolean> THIN = new ConcurrentHashMap<>();

    private SnowGround() {
    }

    /**
     * It snows, or the snow melts, on the town of this corner.
     *
     * @param began the world's time at which it began to snow
     */
    public record Fall(BlockPos corner, long began) {
        public static final StreamCodec<ByteBuf, Fall> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Fall::corner, ByteBufCodecs.VAR_LONG, Fall::began, Fall::new);

        public int age(Level level) {
            return (int) Math.clamp(level.getGameTime() - began, 0L, SnowCourse.END);
        }

        public int step(Level level) {
            return SnowCourse.step(age(level));
        }

        /** How deep it lies on this column of the world at this step, in sixteenths of a block. */
        public int depth(int x, int z, int step) {
            return SnowCourse.depth(x - corner.getX(), z - corner.getZ(), step);
        }

        /** How far out of the town this column is. */
        public int out(int x, int z) {
            return KarakuraPlan.out(x - corner.getX(), z - corner.getZ());
        }
    }

    /** What falls in this world, or null. */
    @Nullable
    public static Fall in(Level level) {
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        if (level instanceof ServerLevel here) {
            SnowMark mark = SnowMark.get(here);
            BlockPos corner = mark.on() ? KarakuraTown.corner(here) : null;
            return corner == null ? null : new Fall(corner, mark.began());
        }
        return level.isClientSide ? told : null;
    }

    /** What the server says falls. Only for a client. */
    public static void tell(@Nullable Fall fall) {
        told = fall;
    }

    /** Whether the town's snow lies on this block: nothing is over it that keeps the snow off, and it is no water. */
    public static boolean lies(Level level, BlockPos at) {
        Fall fall = in(level);
        if (fall == null || fall.depth(at.getX(), at.getZ(), fall.step(level)) == 0 || !holds(level, at, level.getBlockState(at))) {
            return false;
        }
        BlockPos.MutableBlockPos over = at.mutable();
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - 1;
        if (top - at.getY() > FALLS_PAST) {
            return false;
        }
        for (int y = at.getY() + 1; y <= top; y++) {
            over.setY(y);
            if (!lets(level, over, level.getBlockState(over))) {
                return false;
            }
        }
        return true;
    }

    /** Whether snow falls past this block to what is under it: past leaves, grass and flowers, and past what is thin, as a wire, a fence or a lamp. */
    public static boolean lets(BlockGetter level, BlockPos at, BlockState state) {
        return state.isAir() || state.getFluidState().isEmpty() && (state.is(BlockTags.LEAVES) || THIN.computeIfAbsent(state, one -> one.getCollisionShape(level, at).isEmpty() || thin(one.getShape(level, at))));
    }

    private static boolean thin(VoxelShape shape) {
        if (shape.isEmpty()) {
            return true;
        }
        double covered = 0.0;
        DoubleList xs = shape.getCoords(Direction.Axis.X), zs = shape.getCoords(Direction.Axis.Z);
        for (int x = 0; x + 1 < xs.size(); x++) {
            for (int z = 0; z + 1 < zs.size(); z++) {
                if (shape.max(Direction.Axis.Y, (xs.getDouble(x) + xs.getDouble(x + 1)) / 2.0, (zs.getDouble(z) + zs.getDouble(z + 1)) / 2.0) > 0.0) {
                    covered += (xs.getDouble(x + 1) - xs.getDouble(x)) * (zs.getDouble(z + 1) - zs.getDouble(z));
                }
            }
        }
        return covered < 0.5;
    }

    /** Whether snow can lie on this block, if any falls on it: grass and flowers look out of it, a rug is in its way, and so is the world's own snow. */
    public static boolean holds(BlockGetter level, BlockPos at, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty() || state.getBlock() instanceof BushBlock && state.getCollisionShape(level, at).isEmpty()) {
            return false;
        }
        BlockState above = level.getBlockState(at.above());
        return !above.is(BlockTags.SNOW) && above.getFluidState().isEmpty() && (above.isAir() || above.canBeReplaced() || above.getBlock() instanceof BushBlock || above.getShape(level, at.above()).isEmpty());
    }
}
