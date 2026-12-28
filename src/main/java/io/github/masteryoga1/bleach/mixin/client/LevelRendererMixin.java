package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.masteryoga1.bleach.client.SenseKeys;
import io.github.masteryoga1.bleach.soul.SoulKind;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A soul this player has just felt is outlined in its kind's colour, not its team's (see {@link SenseKeys#marked}). */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @WrapOperation(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int bleach$kindColour(Entity entity, Operation<Integer> original) {
        SoulKind kind = SenseKeys.marked(entity);
        return kind != null ? kind.colour() : original.call(entity);
    }
}
