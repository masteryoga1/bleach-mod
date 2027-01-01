package io.github.masteryoga1.bleach.garden;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.material.MapColor;

/**
 * The trees of a garden, whose leaves come down all the time. Each is a sapling, leaves, and what has fallen of them, to lay on the
 * ground; the wood is vanilla's. How one grows is in {@code worldgen/configured_feature/garden_<name>.json}, and what it looks like in
 * {@code tools/art/garden.py}.
 */
public enum GardenTree implements StringRepresentable {
    /** Red as in autumn. */
    MAPLE(MapColor.COLOR_RED, "fallen_maple_leaves"),
    /** Golden. */
    GINKGO(MapColor.COLOR_YELLOW, "fallen_ginkgo_leaves"),
    /** Purple blossoms that hang down from it. */
    WISTERIA(MapColor.COLOR_MAGENTA, "fallen_wisteria_petals");

    private final MapColor colour;
    private final String fallen;
    private final TreeGrower grower;

    GardenTree(MapColor colour, String fallen) {
        this.colour = colour;
        this.fallen = fallen;
        this.grower = new TreeGrower(BleachMod.id(getSerializedName()).toString(), Optional.empty(),
                Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, BleachMod.id("garden_" + getSerializedName()))), Optional.empty());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MapColor colour() {
        return colour;
    }

    public TreeGrower grower() {
        return grower;
    }

    /** The names of its blocks. */
    public String sapling() {
        return getSerializedName() + "_sapling";
    }

    public String leaves() {
        return getSerializedName() + "_leaves";
    }

    public String potted() {
        return "potted_" + sapling();
    }

    public String fallen() {
        return fallen;
    }

    /** The name of the particle that comes down from it. */
    public String falling() {
        return "falling_" + getSerializedName();
    }
}
