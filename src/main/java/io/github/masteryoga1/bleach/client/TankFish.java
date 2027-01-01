package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.DisplayBlock;
import io.github.masteryoga1.bleach.block.DisplayBlock.Spot;
import io.github.masteryoga1.bleach.block.DisplayBlockEntity;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.item.SpiritFishItem;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * The fish of a tank ({@code FishTankBlock}). Each swims to and fro before whoever looks in from the front, and turns at the glass. It is
 * its picture from the bag, cut into strips from head to tail that swing one after another. Nothing of it is saved or sent: where one is
 * goes by the time, in whole rounds a day so that none jumps as the day starts over.
 */
final class TankFish {
    private static final int STRIPS = 8, DAY = 24_000;
    /** How much larger a choosy one is than a common one, and a king. */
    private static final float[] LARGER = {1.0F, 1.15F, 1.6F};
    /** Half the room there is between the glass, in blocks. */
    private static final float HALF = 0.47F;

    private TankFish() {
    }

    static void draw(DisplayBlockEntity tank, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (tank.getLevel() == null) {
            return;
        }
        List<Spot> spots = ((DisplayBlock) tank.getBlockState().getBlock()).spots();
        int seed = (int) Math.floorMod(Mth.getSeed(tank.getBlockPos()) >> 16, 97L);
        float time = tank.getLevel().getGameTime() % DAY + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - tank.getBlockState().getValue(DisplayBlock.FACING).toYRot()));
        for (int i = 0; i < spots.size(); i++) {
            if (tank.items().get(i).getItem() instanceof SpiritFishItem item) {
                swim(item.fish(), spots.get(i), i, seed, time, pose, buffers, light);
            }
        }
        pose.popPose();
    }

    private static void swim(SpiritFish fish, Spot spot, int place, int seed, float time, PoseStack pose, MultiBufferSource buffers, int light) {
        float size = spot.size() * LARGER[fish.rank().ordinal()];
        // So many rounds a day; the large ones are slower.
        int rounds = (fish.isKing() ? 84 : 110) + 9 * ((place * 5 + seed) % 7);
        float round = Mth.TWO_PI * (time * rounds / DAY + place * 0.27F + seed / 97.0F);
        float reach = Math.max(0.05F, HALF - size / 2.0F - 0.02F), side = Mth.sin(round);
        // A king needs the middle, or it would turn through the glass.
        float deep = Mth.clamp((float) spot.z() / 16.0F - 0.5F, size / 2.0F - HALF, HALF - size / 2.0F);
        float high = Mth.clamp((float) spot.y() / 16.0F + 0.025F * Mth.sin(round * 2.0F + place), 0.2F + size * 0.4F, 0.9F - size * 0.4F);
        pose.pushPose();
        pose.translate(reach * Mth.cos(round), high, deep);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F - 90.0F * Mth.clamp(side * 4.0F, -1.0F, 1.0F)));
        pose.scale(size, size, size);
        VertexConsumer to = buffers.getBuffer(RenderType.entityCutoutNoCull(BleachMod.id("textures/item/" + fish.getSerializedName() + ".png")));
        float beat = Mth.TWO_PI * time * (fish.isKing() ? 1100 : 1700) / DAY + place;
        for (int i = 0; i < STRIPS; i++) {
            float from = i / (float) STRIPS, till = (i + 1) / (float) STRIPS, a = bend(from, beat), b = bend(till, beat);
            PoseStack.Pose last = pose.last();
            corner(to, last, from, 1.0F, a, light);
            corner(to, last, till, 1.0F, b, light);
            corner(to, last, till, 0.0F, b, light);
            corner(to, last, from, 0.0F, a, light);
        }
        pose.popPose();
    }

    /** How far a part swings to the side, the more the nearer it is to the tail. */
    private static float bend(float along, float beat) {
        return 0.11F * along * along * Mth.sin(beat - along * 3.2F);
    }

    private static void corner(VertexConsumer to, PoseStack.Pose pose, float u, float v, float bend, int light) {
        to.addVertex(pose, u - 0.5F, 0.5F - v, bend).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
