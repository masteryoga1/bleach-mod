package io.github.masteryoga1.bleach.hunt;

import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraPlan.Kind;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The places a riddle may be about, each with where something lies hidden there, out of doors: Karakura Town's in the town's own terms
 * ({@link KarakuraPlan}), Seireitei's in the world's. The riddle is {@code hunt.bleach.place.<name>}, its answer the same with {@code .is}.
 * A new one needs those and a spot with a floor under it and room over it; {@code HuntTests} looks at the town's.
 */
public enum HuntPlace {
    SLIDE(Kind.PARK, 27, 0, 7), SWINGS(Kind.PARK, 30, 0, 13), SANDBOX(Kind.PARK, 25, 0, 24), POND(Kind.PARK, 8, 0, 12),
    SCHOOL(Kind.SCHOOL, 22, 0, 20), CLINIC(Kind.CLINIC, 14, 0, 12), MART(Kind.MART, 4, 0, 13), BAKERY(Kind.BAKERY, 4, 0, 13),
    ODD_JOBS(Kind.ODD_JOBS, 4, 0, 13), RAMEN(Kind.RAMEN, 4, 0, 13), BOOKS(Kind.BOOKS, 4, 0, 13), DOJO(Kind.DOJO, 5, 0, 12),
    HOSPITAL(Kind.HOSPITAL, 16, 0, 20), SHRINE(Kind.SHRINE, 21, 0, 14), GRAVES(Kind.SHRINE, 6, 0, 12), OLD_HOSPITAL(Kind.OLD_HOSPITAL, 16, 0, 21),
    BRIDGE(HuntLand.TOWN, () -> new BlockPos(19, 0, KarakuraPlan.MAIN_FROM + 1)),
    STATION(HuntLand.TOWN, () -> new BlockPos(KarakuraPlan.RAILWAY + 1, 1, 90)),
    PITCH(HuntLand.TOWN, () -> new BlockPos(22, KarakuraPlan.ground(22, 34) + 1, 34)),

    EAST_GATE(HuntLand.SOCIETY, () -> new BlockPos(SeireiteiPlan.SEIREITEI_RADIUS - 20, SeireiteiPlan.PLATEAU_Y, 2)),
    SOUTH_GATE(HuntLand.SOCIETY, () -> new BlockPos(2, SeireiteiPlan.PLATEAU_Y, SeireiteiPlan.SEIREITEI_RADIUS - 20)),
    WEST_GATE(HuntLand.SOCIETY, () -> new BlockPos(20 - SeireiteiPlan.SEIREITEI_RADIUS, SeireiteiPlan.PLATEAU_Y, 2)),
    NORTH_GATE(HuntLand.SOCIETY, () -> new BlockPos(2, SeireiteiPlan.PLATEAU_Y, 20 - SeireiteiPlan.SEIREITEI_RADIUS)),
    HILL(HuntLand.SOCIETY, () -> new BlockPos(4, SeireiteiPlan.MESA_TOP_Y, -30)),
    SPRING(HuntLand.SOCIETY, () -> new BlockPos(14, SeireiteiPlan.CAVERN_FLOOR_Y, 8)),
    TOWER(HuntLand.SOCIETY, () -> new BlockPos(116, SeireiteiPlan.PLATEAU_Y, 0)),
    ACADEMY(HuntLand.SOCIETY, () -> new BlockPos(SeireiteiPlan.ACADEMY_X + 4, SeireiteiPlan.PLATEAU_Y, SeireiteiPlan.ACADEMY_Z + 7)),
    COURT(HuntLand.SOCIETY, () -> new BlockPos(SeireiteiPlan.SENKAIMON_COURT_X + 3, SeireiteiPlan.PLATEAU_Y, SeireiteiPlan.SENKAIMON_COURT_Z + 9)),
    FIRST(0), SECOND(1), THIRD(2), FOURTH(3), FIFTH(4), SIXTH(5), SEVENTH(6), EIGHTH(7), NINTH(8), TENTH(9), ELEVENTH(10), TWELFTH(11), THIRTEENTH(12);

    private final HuntLand land;
    private final Supplier<BlockPos> spot;

    HuntPlace(HuntLand land, Supplier<BlockPos> spot) {
        this.land = land;
        this.spot = spot;
    }

    /** On a lot of the town, in its own terms. */
    HuntPlace(Kind lot, int x, int y, int z) {
        this(HuntLand.TOWN, () -> KarakuraPlan.lot(lot).at(x, y, z));
    }

    /** On the paved path to the gate of a division's barracks. */
    HuntPlace(int division) {
        this(HuntLand.SOCIETY, () -> {
            BoundingBox path = SeireiteiPlan.gatePaths().get(division);
            return path.getCenter().atY(SeireiteiPlan.PLATEAU_Y);
        });
    }

    public HuntLand land() {
        return land;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent riddle() {
        return Component.translatable("hunt.bleach.place." + key());
    }

    public MutableComponent answer() {
        return Component.translatable("hunt.bleach.place." + key() + ".is");
    }

    /** Where in this world that is, or null in one without the town. */
    @Nullable
    public BlockPos at(ServerLevel level) {
        return land == HuntLand.TOWN ? KarakuraTown.at(level, spot.get()) : spot.get();
    }

    public static List<HuntPlace> of(HuntLand land) {
        return Arrays.stream(values()).filter(place -> place.land == land).toList();
    }

    /** The one of this name, or null. */
    @Nullable
    public static HuntPlace of(String key) {
        return Arrays.stream(values()).filter(place -> place.key().equals(key)).findFirst().orElse(null);
    }
}
