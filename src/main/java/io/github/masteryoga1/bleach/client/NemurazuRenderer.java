package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.story.Nemurazu;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The giant owl, whose eyes shine, and the red light on the sand where he is about to strike. */
public final class NemurazuRenderer extends MobRenderer<Nemurazu, NemurazuModel> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/story/nemurazu.png");
    private static final RenderType EYES = RenderType.eyes(BleachMod.id("textures/entity/story/nemurazu_eyes.png"));
    private static final float SIZE = 1.95F;
    /** How soon he goes over from one look into the next, for each tick. */
    private static final float SOON = 0.16F;
    private static final Map<Nemurazu, Pose> POSES = new WeakHashMap<>();

    /** How far his wings are open and wrapped about him, how he leans and how far his lids are down; and when that was. */
    record Pose(float open, float wrap, float lean, float lids, float when) {
    }

    public NemurazuRenderer(EntityRendererProvider.Context context) {
        super(context, new NemurazuModel(context.bakeLayer(BleachModelLayers.NEMURAZU)), 1.5F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    /** How he looks now, gone over softly from how he looked before. */
    static Pose pose(Nemurazu owl, float partialTick) {
        float now = owl.tickCount + partialTick;
        boolean swoops = owl.doing() == Nemurazu.Doing.SWOOPS;
        Pose meant = new Pose(owl.flies() ? 1.0F : 0.0F, owl.isHiding() ? 1.0F : 0.0F, swoops ? 1.15F : owl.doing() == Nemurazu.Doing.AIMS ? -0.25F : owl.flies() ? 0.35F : 0.0F, owl.lids(), now);
        Pose before = POSES.get(owl);
        if (before != null && now - before.when < 20.0F && now >= before.when) {
            float share = 1.0F - (float) Math.pow(1.0F - SOON * (swoops ? 2.0F : 1.0F), now - before.when);
            meant = new Pose(Mth.lerp(share, before.open, meant.open), Mth.lerp(share, before.wrap, meant.wrap), Mth.lerp(share, before.lean, meant.lean), Mth.lerp(share, before.lids, meant.lids), now);
        }
        POSES.put(owl, meant);
        return meant;
    }

    @Override
    protected void scale(Nemurazu owl, PoseStack pose, float partialTick) {
        pose.scale(SIZE, SIZE, SIZE);
    }

    @Override
    public void render(Nemurazu owl, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        super.render(owl, yaw, partialTick, pose, buffer, light);
        float at = owl.shown(partialTick);
        Vec3 here = owl.getPosition(partialTick);
        if (owl.doing() == Nemurazu.Doing.AIMS || owl.doing() == Nemurazu.Doing.SWOOPS) {
            Vec3 way = Vec3.directionFromRotation(0.0F, owl.way());
            float there = owl.doing() == Nemurazu.Doing.AIMS ? Mth.clamp(at / (Nemurazu.AIMS * 0.5F), 0.0F, 1.0F) : 1.0F, done = owl.doing() == Nemurazu.Doing.SWOOPS ? Mth.clamp(at / Nemurazu.SWOOPS, 0.0F, 1.0F) : 0.0F;
            Vec3 from = here.subtract(way.scale(Nemurazu.SWOOP * done));
            SandMarks.strip(pose, buffer.getBuffer(SandMarks.LIGHT), owl.level(), here, from, way, Nemurazu.SWOOP * there, 1.9F, SandMarks.beat(at, 0.55F));
        } else if (owl.doing() == Nemurazu.Doing.SWELLS) {
            VertexConsumer lines = buffer.getBuffer(SandMarks.LIGHT);
            SandMarks.ring(pose, lines, owl.level(), here, here, 0.0F, Nemurazu.HOOT * Mth.clamp(at / Nemurazu.SWELLS, 0.0F, 1.0F), 0.3F);
            SandMarks.ring(pose, lines, owl.level(), here, here, Nemurazu.HOOT - 0.35F, Nemurazu.HOOT, SandMarks.beat(at, 0.85F));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Nemurazu owl) {
        return SKIN;
    }
}
