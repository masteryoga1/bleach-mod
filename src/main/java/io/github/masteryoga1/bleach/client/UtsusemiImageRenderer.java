package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.UtsusemiImage;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Pose;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * The image a soul left behind it: a still double of the player, made as the image comes and given the
 * player's skin, look, armour and what it held then, so that it is drawn by the game's own player renderer with every layer
 * the mod puts on a player. The double is in no world. One whose player this client does not have is not drawn.
 */
public final class UtsusemiImageRenderer extends EntityRenderer<UtsusemiImage> {
    private static int lastDrawn = -1;

    public UtsusemiImageRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public void render(UtsusemiImage image, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(image.twin instanceof RemotePlayer twin)) {
            return;
        }
        twin.tickCount = image.tickCount;
        entityRenderDispatcher.getRenderer(twin).render(twin, entityYaw, partialTick, poseStack, buffer, packedLight);
        lastDrawn = image.getId();
    }

    /** Makes the double on the image's first tick here, looked at or not: a moment later its soul may hold something else. */
    static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof UtsusemiImage image && image.twin == null && image.level().isClientSide()) {
            image.twin = twin(image);
        }
    }

    @Nullable
    private static RemotePlayer twin(UtsusemiImage image) {
        if (!(image.owner() instanceof AbstractClientPlayer soul) || !(image.level() instanceof ClientLevel level)) {
            return null;
        }
        RemotePlayer twin = new RemotePlayer(level, soul.getGameProfile());
        // The skin's second layer, the main hand and the rest a player's own data tells.
        var told = soul.getEntityData().getNonDefaultValues();
        if (told != null) {
            twin.getEntityData().assignValues(told);
        }
        twin.setPose(Pose.STANDING);
        twin.setShiftKeyDown(false);
        twin.getInventory().replaceWith(soul.getInventory());
        twin.setData(SoulAttachments.APPEARANCE, ClientSouls.appearance(soul));
        twin.moveTo(image.position(), image.getYRot(), image.getXRot());
        twin.setOldPosAndRot();
        twin.xCloak = twin.xCloakO = twin.getX();
        twin.yCloak = twin.yCloakO = twin.getY();
        twin.zCloak = twin.zCloakO = twin.getZ();
        twin.yBodyRot = twin.yBodyRotO = twin.yHeadRot = twin.yHeadRotO = image.getYRot();
        return twin;
    }

    /** The id of the image last drawn, or -1: the smoke test reads it. */
    static int lastDrawn() {
        return lastDrawn;
    }

    /** Never asked, as the player's renderer uses its own. */
    @Override
    public ResourceLocation getTextureLocation(UtsusemiImage image) {
        return DefaultPlayerSkin.getDefaultTexture();
    }
}
