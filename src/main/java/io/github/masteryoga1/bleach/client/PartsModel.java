package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * An item's model laid together out of others, each drawn in greys and given a colour of its own here, so that one of a player's
 * own making needs no model for itself. A part may shine, and is then as bright in the dark as at noon.
 */
final class PartsModel extends BakedModelWrapper<BakedModel> {
    /** One of them, in this RGB colour. What comes later lies over what came before. */
    record Part(BakedModel model, int colour, boolean shines) {
    }

    private final List<BakedQuad> quads = new ArrayList<>();
    private final float size;

    /**
     * @param held one that is held as this is to be
     * @param size how many times as big it is in a hand
     */
    PartsModel(BakedModel held, List<Part> parts, float size) {
        super(held);
        this.size = size;
        for (Part part : parts) {
            IQuadTransformer coloured = QuadTransformers.applyingColor(0xFF000000 | part.colour);
            IQuadTransformer how = part.shines ? coloured.andThen(QuadTransformers.settingMaxEmissivity()) : coloured;
            quads.addAll(how.process(part.model.getQuads(null, null, RandomSource.create(42L))));
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return side == null ? quads : List.of();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        return getQuads(state, side, random);
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
        super.applyTransform(context, pose, left);
        if (context != ItemDisplayContext.GUI) { // Its picture keeps to its slot.
            pose.scale(size, size, size);
        }
        return this; // And not the one it is held as.
    }

    @Override
    public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
        return List.of(this);
    }
}
