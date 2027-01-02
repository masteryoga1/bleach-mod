package io.github.masteryoga1.bleach.mixin.client;

import io.github.masteryoga1.bleach.client.CameraView;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player who takes a picture of itself is looked at from in front by the camera it holds ({@link CameraView#place}). */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 at);

    @Shadow
    protected abstract void setRotation(float turn, float down, float roll);

    @Inject(method = "setup", at = @At("TAIL"))
    private void bleach$atTheCamera(BlockGetter level, Entity seen, boolean detached, boolean mirrored, float partialTick, CallbackInfo call) {
        CameraView.Placed placed = CameraView.place(seen, detached, partialTick);
        if (placed != null) {
            setRotation(placed.turn(), placed.down(), 0.0F);
            setPosition(placed.at());
        }
    }
}
