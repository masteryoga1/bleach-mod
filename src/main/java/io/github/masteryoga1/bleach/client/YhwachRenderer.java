package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Yhwach;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** Yhwach, on his feet, or asleep on his throne. */
public final class YhwachRenderer extends SternritterRenderer<Yhwach> {
    /** How far a sitter's body comes down till its thighs lie on what it stood on, at a man's size. */
    private static final double SITS = 0.6;

    public YhwachRenderer(EntityRendererProvider.Context context) {
        super(context, BleachModelLayers.YHWACH, BleachMod.id("textures/entity/yhwach.png"), NO_WINGS);
    }

    @Override
    public Vec3 getRenderOffset(Yhwach king, float partialTick) {
        Vec3 offset = super.getRenderOffset(king, partialTick);
        return king.asleep() ? offset.add(0.0, -SITS * king.getScale(), 0.0) : offset;
    }
}
