package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.masteryoga1.bleach.client.SnowSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The sky and its clouds are pale over a town on which it snows ({@link SnowSky}). */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3 bleach$paleSky(Vec3 colour, Vec3 pos, float partialTick) {
        return SnowSky.pale((ClientLevel) (Object) this, colour, partialTick, 0.9F);
    }

    @ModifyReturnValue(method = "getCloudColor", at = @At("RETURN"))
    private Vec3 bleach$paleClouds(Vec3 colour, float partialTick) {
        return SnowSky.pale((ClientLevel) (Object) this, colour, partialTick, 0.7F);
    }
}
