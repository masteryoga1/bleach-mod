package io.github.masteryoga1.bleach.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.masteryoga1.bleach.client.SenseKeys;
import io.github.masteryoga1.bleach.client.SnowSky;
import io.github.masteryoga1.bleach.soul.SoulKind;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A soul this player has just felt is outlined in its kind's colour, not its team's (see {@link SenseKeys#marked}); and snow falls on a town on its snow day. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @WrapOperation(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int bleach$kindColour(Entity entity, Operation<Integer> original) {
        SoulKind kind = SenseKeys.marked(entity);
        return kind != null ? kind.colour() : original.call(entity);
    }

    // Snow on a town on a snow day, which the world's own weather knows nothing of (SnowSky).

    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float bleach$snowsHere(ClientLevel level, float partialTick, Operation<Float> original) {
        return SnowSky.fall(level, original.call(level, partialTick), partialTick);
    }

    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;hasPrecipitation()Z"))
    private boolean bleach$somethingFalls(Biome biome, Operation<Boolean> original, @Local BlockPos.MutableBlockPos pos) {
        return original.call(biome) || SnowSky.falls(pos.getX(), pos.getZ());
    }

    @WrapOperation(method = {"renderSnowAndRain", "tickRain"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation bleach$snowFalls(Biome biome, BlockPos pos, Operation<Biome.Precipitation> original) {
        return SnowSky.what(original.call(biome, pos), pos.getX(), pos.getZ());
    }
}
