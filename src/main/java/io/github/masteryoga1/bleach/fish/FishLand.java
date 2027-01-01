package io.github.masteryoga1.bleach.fish;

import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

/**
 * Where spirit fish live, and in what: in the river of Karakura Town, in any other water of the Human World, in that of Soul Society, in
 * Hueco Mundo's white sand, and in the lava of Hell, or of the Nether, which every soul can come to. Nothing of it is in the land
 * itself, so worlds of any age have all of it.
 */
public enum FishLand {
    TOWN(Bed.WATER), WILD(Bed.WATER), SOCIETY(Bed.WATER), SANDS(Bed.SAND), HELL(Bed.LAVA);

    /** What a float can rest on that has fish in it. */
    public enum Bed {
        WATER, SAND, LAVA;

        /** What is in this block for a float to rest on, or under it; null for nothing. */
        @Nullable
        public static Bed at(Level level, BlockPos pos) {
            FluidState fluid = level.getFluidState(pos);
            return fluid.is(FluidTags.WATER) ? WATER : fluid.is(FluidTags.LAVA) ? LAVA : level.getBlockState(pos.below()).is(BleachTags.FISH_SAND) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? SAND : null;
        }

        /** How high a float rests over this block's floor. */
        public double top(Level level, BlockPos pos) {
            return this == SAND ? 0.0 : level.getFluidState(pos).getHeight(level, pos);
        }
    }

    private final Bed bed;

    FishLand(Bed bed) {
        this.bed = bed;
    }

    public Bed bed() {
        return bed;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("fish.bleach.land." + key());
    }

    /** Those that live here, the common ones first. */
    public List<SpiritFish> fish() {
        return Arrays.stream(SpiritFish.values()).filter(fish -> fish.land() == this).toList();
    }

    /** The same in a word or two, for a page. */
    public MutableComponent brief() {
        return Component.translatable("fish.bleach.land." + key() + ".brief");
    }

    /** The land whose fish swim in this, here; null where there are none. */
    @Nullable
    public static FishLand at(ServerLevel level, BlockPos pos, Bed bed) {
        FishLand land = here(level, pos);
        return land != null && land.bed == bed ? land : null;
    }

    /** The land whose fish live about here, in whatever they swim in; null where there are none. */
    @Nullable
    public static FishLand here(ServerLevel level, BlockPos pos) {
        if (level.dimension() == Level.OVERWORLD) {
            BlockPos corner = KarakuraTown.corner(level);
            return corner != null && KarakuraPlan.out(pos.getX() - corner.getX(), pos.getZ() - corner.getZ()) <= KarakuraPlan.MARGIN ? TOWN : WILD;
        } else if (is(level, BleachWorlds.SOUL_SOCIETY)) {
            return SOCIETY;
        } else if (is(level, BleachWorlds.HUECO_MUNDO)) {
            return SANDS;
        } else if (level.dimension() == Level.NETHER || is(level, BleachWorlds.HELL)) {
            return HELL;
        }
        return null;
    }

    private static boolean is(ServerLevel level, ResourceKey<Level> world) {
        return level == BleachWorlds.level(level.getServer(), world);
    }
}
