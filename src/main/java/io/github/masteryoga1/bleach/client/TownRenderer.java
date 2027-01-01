package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.TownLook;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Somebody of Karakura Town, by their {@link TownLook}. */
public class TownRenderer<T extends Mob & TownLook.Wearer> extends MobRenderer<T, TownModel<T>> {
    private final Map<TownLook, ResourceLocation> skins = new EnumMap<>(TownLook.class);

    public TownRenderer(EntityRendererProvider.Context context) {
        super(context, new TownModel<>(context.bakeLayer(BleachModelLayers.TOWN)), 0.45F);
        for (TownLook look : TownLook.values()) {
            skins.put(look, BleachMod.id("textures/entity/town/" + look.key() + ".png"));
        }
    }

    /** As a player is drawn: a little smaller than their boxes. */
    @Override
    protected void scale(T one, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected void setupRotations(T one, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(one, poseStack, bob, yBodyRot, partialTick, scale);
        DanceGuests.place(one, poseStack, partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(T one) {
        return skins.get(one.look());
    }
}
