package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.block.SquadFlagBlock;
import io.github.masteryoga1.bleach.block.SquadFlagBlockEntity;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadMark;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws a squad's flag that was put up, as its squad's flag looks now. One whose squad is not known or is gone is white. */
final class SquadFlagRenderer implements BlockEntityRenderer<SquadFlagBlockEntity> {
    /** How thick the pole of a small one and of a giant one is, and from how far each is seen. */
    private static final float THIN = 0.11F, THICK = 0.25F;
    private static final int SEEN = 96, SEEN_FAR = 256;

    SquadFlagRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** What is painted on the flag of this mark's squad. */
    static SquadFlag painted(@Nullable SquadMark mark) {
        Squad squad = mark == null ? null : SquadBook.look(mark.owner());
        return squad == null ? SquadFlag.PLAIN : squad.look().flag();
    }

    @Override
    public void render(SquadFlagBlockEntity flag, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = flag.getLevel();
        if (level == null || !(flag.getBlockState().getBlock() instanceof SquadFlagBlock block)) {
            return;
        }
        boolean giant = block.size() == SquadFlagBlock.Size.GIANT, hung = block instanceof SquadFlagBlock.Wall;
        BlockPos pos = flag.getBlockPos();
        float time = level.getGameTime() % 24000L + partialTick + (Mth.getSeed(pos) & 0xFFL), thick = giant ? THICK : THIN;
        pose.pushPose();
        pose.translate(0.5F, hung ? 1.0F - thick / 2.0F : 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-block.yaw(flag.getBlockState())));
        if (hung) {
            pose.translate(0.0F, 0.0F, thick / 2.0F - 0.5F + 0.005F);
        }
        // High up it is often lighter than at its foot.
        int lit = hung ? light : lighter(light, LevelRenderer.getLightColor(level, pos.above(Mth.floor(block.size().pole() - block.size().high() / 2.0F))));
        FlagCloth cloth = new FlagCloth(pose.last(), buffers, lit, overlay);
        if (hung) {
            cloth.hanging(painted(flag.mark()), thick, block.size().wide(), time, giant);
        } else {
            cloth.standing(painted(flag.mark()), block.size().pole(), thick, block.size().wide(), time, giant);
        }
        pose.popPose();
    }

    private static int lighter(int one, int two) {
        return LightTexture.pack(Math.max(LightTexture.block(one), LightTexture.block(two)), Math.max(LightTexture.sky(one), LightTexture.sky(two)));
    }

    private static boolean isGiant(SquadFlagBlockEntity flag) {
        return flag.getBlockState().getBlock() instanceof SquadFlagBlock block && block.size() == SquadFlagBlock.Size.GIANT;
    }

    /** A giant one flies high over the block it stands on, which may be out of sight. */
    @Override
    public boolean shouldRenderOffScreen(SquadFlagBlockEntity flag) {
        return isGiant(flag);
    }

    @Override
    public boolean shouldRender(SquadFlagBlockEntity flag, Vec3 eye) {
        return Vec3.atCenterOf(flag.getBlockPos()).closerThan(eye, isGiant(flag) ? SEEN_FAR : SEEN);
    }

    @Override
    public int getViewDistance() {
        return SEEN_FAR;
    }

    @Override
    public AABB getRenderBoundingBox(SquadFlagBlockEntity flag) {
        AABB box = new AABB(flag.getBlockPos());
        if (!(flag.getBlockState().getBlock() instanceof SquadFlagBlock block)) {
            return box;
        }
        SquadFlagBlock.Size size = block.size();
        return block instanceof SquadFlagBlock.Wall ? box.inflate(size.wide() / 2.0F, 0.0, size.wide() / 2.0F).expandTowards(0.0, -size.high(), 0.0)
                : box.inflate(size.wide(), 0.0, size.wide()).expandTowards(0.0, size.pole(), 0.0);
    }
}
