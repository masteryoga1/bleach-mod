package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.KisukeUrahara;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** The Urahara Shop, {@code bleach:urahara_shop}: one in each Overworld ({@link RingHouse}), 170 to 870 blocks from its centre. */
public final class UraharaShop {
    /** The template before its turn: 13 wide, 13 high and 16 deep, its open front at z 0. */
    public static final Vec3i SIZE = new Vec3i(13, 13, 16);
    /** Where Kisuke Urahara stands in the template before its turn: behind the counter, facing the door. */
    public static final BlockPos KEEPER = new BlockPos(4, 1, 9);
    /** Before the doorway, outside the template: where a creature the stamp builds the shop over is set down. */
    public static final BlockPos DOOR = new BlockPos(6, 0, -1);
    public static final RingHouse HOUSE = new RingHouse("urahara_shop", "The Urahara Shop", SIZE, DOOR,
            living -> living instanceof KisukeUrahara);
    public static final ResourceKey<Structure> STRUCTURE = HOUSE.structure();
    public static final ResourceKey<StructureSet> SET = HOUSE.set();
    public static final ResourceLocation TEMPLATE = HOUSE.template();
    public static final long LIVED_IN_TICKS = RingHouse.LIVED_IN_TICKS;

    private UraharaShop() {
    }

    /** The ring's one spot for the shop in this world, or null where it has none. */
    @Nullable
    public static ChunkPos spot(ServerLevel overworld, ChunkGeneratorStructureState state) {
        return HOUSE.spot(overworld, state);
    }

    /** About where this server's shop stands or will stand, or null where there is none ({@link RingHouse#whereabouts}). */
    @Nullable
    public static BlockPos whereabouts(MinecraftServer server) {
        return HOUSE.whereabouts(server);
    }

    /** The shop's site at this spot, as worldgen lays it out there; null if none lays out. */
    @Nullable
    public static SeireiteiPlan.Site site(ServerLevel overworld, ChunkPos spot) {
        return HOUSE.site(overworld, spot);
    }

    /** The stamp for the shop at this site, keeping its choice in this mark and telling a refusal to this line. */
    public static SiteStamp stamp(SeireiteiPlan.Site site, BuildMark mark, Consumer<String> warn) {
        return HOUSE.stamp(site, mark, warn);
    }
}
