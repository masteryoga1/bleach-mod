package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.PictureFrame;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** A printed picture as an item, which shows what is on it ({@link FramedPicture}) wherever an item is drawn. */
final class PictureItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final float BORDER = 0.06F;
    /** What is drawn of one that nothing is printed on. */
    private static final Print NOTHING = new Print(new Photo(new UUID(0L, 0L), "", "", 1L, false), PictureFrame.PAPER);

    private PictureItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static void register(IEventBus bus) {
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private PictureItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new PictureItemRenderer();
                }
                return renderer;
            }
        }, ModItems.PICTURE.get()));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Print print = Print.of(stack) == null ? NOTHING : Print.of(stack);
        int[] lights = new int[4];
        Arrays.fill(lights, light);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F - FramedPicture.DEPTH / 2.0F);
        FramedPicture.draw(pose, buffers, print, print.photo().tall() ? 0.75F : 1.0F, print.photo().tall() ? 1.0F : 0.75F, BORDER, lights, overlay);
        pose.popPose();
    }
}
