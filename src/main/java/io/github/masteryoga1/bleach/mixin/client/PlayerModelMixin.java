package io.github.masteryoga1.bleach.mixin.client;

import io.github.masteryoga1.bleach.client.EmotePose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The limbs of a player that poses or dances, over how it would stand (see {@link EmotePose}). */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void bleach$emote(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo callback) {
        EmotePose.pose((PlayerModel<?>) (Object) this, entity, headYaw, headPitch);
    }
}
