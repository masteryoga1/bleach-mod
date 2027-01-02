package io.github.masteryoga1.bleach.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.client.EmotePose;
import io.github.masteryoga1.bleach.client.SquadBook;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player that poses or dances is drawn so, also where another body is drawn in place of its own (see {@link EmotePose}). */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private PlayerRendererMixin(EntityRendererProvider.Context context, PlayerModel<AbstractClientPlayer> model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void bleach$beginEmote(AbstractClientPlayer player, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffer, int light, CallbackInfo callback) {
        EmotePose.begin(player, partialTick);
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("RETURN"))
    private void bleach$endEmote(AbstractClientPlayer player, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffer, int light, CallbackInfo callback) {
        EmotePose.end();
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("RETURN"))
    private void bleach$placeEmote(AbstractClientPlayer player, PoseStack stack, float bob, float bodyYaw, float partialTick, float scale, CallbackInfo callback) {
        EmotePose.place(player, stack);
    }

    /** The name of its squad stands under a player's own, wherever that is seen. */
    @Inject(method = "renderNameTag(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void bleach$squadName(AbstractClientPlayer player, Component name, PoseStack stack, MultiBufferSource buffer, int light, float partialTick, CallbackInfo callback) {
        Component squad = SquadBook.over(player.getUUID());
        if (squad != null) {
            super.renderNameTag(player, squad, stack, buffer, light, partialTick);
            stack.translate(0.0F, 9.0F * 1.15F * 0.025F, 0.0F);
        }
    }
}
