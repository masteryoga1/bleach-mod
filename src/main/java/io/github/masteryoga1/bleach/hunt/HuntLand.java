package io.github.masteryoga1.bleach.hunt;

import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Where a treasure may be hunted for: in Karakura Town, in the Human World's wilds, in Soul Society and on Hueco Mundo's sand. A hunt
 * begins where the player is, so that each kind of soul has one in whatever world it can come to. In the town and inside Seireitei
 * the clues are riddles about places ({@link HuntPlace}); everywhere else they say how many steps to go and which way, so they need
 * no land of a certain kind, and worlds of any age will do.
 */
public enum HuntLand implements StringRepresentable {
    TOWN(Level.OVERWORLD), WILD(Level.OVERWORLD), SOCIETY(BleachWorlds.SOUL_SOCIETY), SANDS(BleachWorlds.HUECO_MUNDO);

    public static final StringRepresentable.EnumCodec<HuntLand> CODEC = StringRepresentable.fromEnum(HuntLand::values);
    public static final StreamCodec<ByteBuf, HuntLand> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], HuntLand::ordinal);
    /** How far under the open ground one may be as a hunt over land begins: further down is a cave, and no clue leads out of one. */
    private static final int UNDER = 14;
    /** How far from Las Noches' wall and from the Seireiheki a hunt over land keeps. */
    private static final int CLEAR = 6;

    private final ResourceKey<Level> world;

    HuntLand(ResourceKey<Level> world) {
        this.world = world;
    }

    public ResourceKey<Level> world() {
        return world;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("hunt.bleach.land." + getSerializedName());
    }

    /** The little treasures that lie here. */
    public List<Curio> curios() {
        return Arrays.stream(Curio.values()).filter(curio -> curio.land() == this).toList();
    }

    /** The one this player is in, or null where there is nothing to hunt for. */
    @Nullable
    public static HuntLand at(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() == Level.OVERWORLD) {
            BlockPos corner = KarakuraTown.corner(level), here = player.blockPosition();
            return corner != null && KarakuraPlan.out(here.getX() - corner.getX(), here.getZ() - corner.getZ()) <= KarakuraPlan.MARGIN ? TOWN : WILD;
        }
        return is(level, BleachWorlds.SOUL_SOCIETY) ? SOCIETY : is(level, BleachWorlds.HUECO_MUNDO) ? SANDS : null;
    }

    /** Whether this is that world, or what stands in for it in a test. */
    private static boolean is(ServerLevel level, ResourceKey<Level> world) {
        return level == BleachWorlds.level(level.getServer(), world);
    }

    /** Whether the clues of a hunt begun here are riddles about places. */
    public boolean riddles(BlockPos here) {
        return this == TOWN || this == SOCIETY && SeireiteiPlan.radius(here.getX(), here.getZ()) < SeireiteiPlan.SEIREITEI_RADIUS;
    }

    /** Whether a hunt over land may lead to this column. */
    boolean open(int x, int z) {
        double r = SeireiteiPlan.radius(x, z);
        return switch (this) {
            case TOWN, WILD -> true;
            case SOCIETY -> r >= SeireiteiPlan.WALL_OUTER_RADIUS + CLEAR;
            case SANDS -> r >= HuecoMundoPlan.WALL_OUTER_RADIUS + CLEAR;
        };
    }

    /** Why no hunt can begin right where this player is, though this is the land for it, as the end of the words' key; or null. */
    @Nullable
    String hindrance(ServerPlayer player) {
        BlockPos here = player.blockPosition();
        if (riddles(here)) {
            return null;
        }
        if (!open(here.getX(), here.getZ())) {
            return this == SANDS ? "las_noches" : "wall";
        }
        int ground = player.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, here.getX(), here.getZ());
        return here.getY() < ground - UNDER ? "under" : null;
    }
}
