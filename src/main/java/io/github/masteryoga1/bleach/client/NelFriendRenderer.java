package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.NelFriend;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Nel, Pesche or Dondochakka, each in its own mesh and sheet; one that fell lies on its face. */
public final class NelFriendRenderer extends MobRenderer<NelFriend, NelFriendModel> {
    private final ResourceLocation texture;

    public NelFriendRenderer(EntityRendererProvider.Context context, NelFriend.Who who, ModelLayerLocation mesh, float shadow) {
        super(context, new NelFriendModel(context.bakeLayer(mesh)), shadow);
        texture = BleachMod.id("textures/entity/" + who.id() + ".png");
    }

    @Override
    protected void setupRotations(NelFriend friend, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(friend, poseStack, bob, yBodyRot, partialTick, scale);
        if (friend.mood() == NelFriend.Mood.TRIPPED) {
            poseStack.translate(0.0F, friend.getBbWidth() * 0.3F, friend.getBbHeight() * 0.5F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(NelFriend friend) {
        return texture;
    }
}
