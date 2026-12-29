package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/** Hell's sky: none, only the red dark of its biome's fog, with no sun, moon or cloud. */
public final class HellEffects extends DimensionSpecialEffects {
    /** The id Hell's dimension type names as its effects. */
    public static final ResourceLocation ID = BleachMod.id("hell");

    public HellEffects() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    /** Registers Hell's sky; on the mod bus, on the client only. */
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ID, new HellEffects());
    }

    /** The biome's fog colour as it is, at any hour, as in the Nether. */
    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor;
    }

    /** Its fog stands as far off as the world is seen, so that the great chains show from a long way. */
    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
