package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.GoteiLook;
import io.github.masteryoga1.bleach.squad.Badges;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadPrize;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;

/** The badges of its squad on a player ({@link Badges}): a small flag with a gold edge on the chest, a band with a flag round an arm, and a large flag on the back; and the cape a squad can win. */
public final class BadgeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** How far off the body it lies, on bare skin and over clothes or armour, in the model's dots. */
    private static final float SKIN = 0.32F, CLOTHES = 1.36F;
    private static final float CHEST_WIDE = 3.6F, CHEST_X = 0.3F, CHEST_Y = 1.8F, BACK_WIDE = 7.4F, BACK_Y = 1.4F, ARM_WIDE = 4.4F, ARM_Y = 1.0F, EDGE = 0.3F, BAND_MORE = 0.5F;
    private static final float CAPE_WIDE = 10.4F, CAPE_HIGH = 16.0F, CAPE_FLAG = 8.0F, CAPE_FLAG_Y = 3.0F;
    private static final int GOLD = 0xFFF2C14E;

    /** Badges drawn since the game started, one for each in each frame, for the smoke test. */
    private static int drawn;

    private final boolean slim;

    public BadgeLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        Badges.Worn worn = SquadBook.worn(player.getUUID());
        Squad squad = player.isInvisible() ? null : SquadBook.flies(player.getUUID());
        if (squad == null) {
            return;
        }
        SquadFlag flag = squad.look().flag();
        float off = clothed(player) ? CLOTHES : SKIN;
        boolean caped = worn.on(Badges.CAPE) && SquadPrize.CAPE.isOpen(squad.stars()) && !(Closet.seen(player, EquipmentSlot.CHEST).getItem() instanceof ElytraItem);
        if (caped) {
            cape(pose, buffers, light, player, flag, off, partialTick);
        }
        if (worn.on(Badges.CHEST) || worn.on(Badges.BACK) && !caped) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            if (worn.on(Badges.CHEST)) {
                float high = high(CHEST_WIDE), z = -2.0F - off;
                side(pose, buffers, light, SquadFlag.PLAIN, GOLD, CHEST_X - EDGE, CHEST_Y - EDGE, z + 0.04F, CHEST_X + CHEST_WIDE + EDGE, CHEST_Y + high + EDGE, z + 0.04F);
                side(pose, buffers, light, flag, -1, CHEST_X, CHEST_Y, z, CHEST_X + CHEST_WIDE, CHEST_Y + high, z);
            }
            if (worn.on(Badges.BACK) && !caped) {
                side(pose, buffers, light, flag, -1, BACK_WIDE / 2.0F, BACK_Y, 2.0F + off, -BACK_WIDE / 2.0F, BACK_Y + high(BACK_WIDE), 2.0F + off);
            }
            pose.popPose();
        }
        if (worn.on(Badges.ARM)) {
            // The left arm, unless a token of the Gotei 13 is there.
            boolean right = GoteiLook.token(ClientSouls.appearance(player).goteiLook(), player) != null;
            pose.pushPose();
            (right ? getParentModel().rightArm : getParentModel().leftArm).translateAndRotate(pose);
            float way = right ? -1.0F : 1.0F, near = off - 0.05F, out = ((slim ? 2.0F : 3.0F) + near) * way, in = (-1.0F - near) * way, deep = 2.0F + near, top = ARM_Y - BAND_MORE, foot = ARM_Y + high(ARM_WIDE) + BAND_MORE;
            int band = 0xFF000000 | flag.colours(1)[0];
            side(pose, buffers, light, SquadFlag.PLAIN, band, in, top, -deep, out, foot, -deep);
            side(pose, buffers, light, SquadFlag.PLAIN, band, out, top, deep, in, foot, deep);
            side(pose, buffers, light, SquadFlag.PLAIN, band, out, top, -deep, out, foot, deep);
            side(pose, buffers, light, SquadFlag.PLAIN, band, in, top, deep, in, foot, -deep);
            float flat = out + 0.05F * way, edge = flat - 0.02F * way, half = ARM_WIDE / 2.0F * way, rim = half + EDGE / 2.0F * way;
            side(pose, buffers, light, SquadFlag.PLAIN, GOLD, edge, ARM_Y - EDGE / 2.0F, -rim, edge, ARM_Y + high(ARM_WIDE) + EDGE / 2.0F, rim);
            side(pose, buffers, light, flag, -1, flat, ARM_Y, -half, flat, ARM_Y + high(ARM_WIDE), half);
            pose.popPose();
        }
        drawn++;
    }

    /** A cape in the squad's first colour with a gold hem, its flag across the shoulders: it is blown about as the game's own capes are, and hangs over one. */
    private void cape(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, SquadFlag flag, float off, float partialTick) {
        double x = Mth.lerp(partialTick, player.xCloakO, player.xCloak) - Mth.lerp(partialTick, player.xo, player.getX()), y = Mth.lerp(partialTick, player.yCloakO, player.yCloak) - Mth.lerp(partialTick, player.yo, player.getY()),
                z = Mth.lerp(partialTick, player.zCloakO, player.zCloak) - Mth.lerp(partialTick, player.zo, player.getZ());
        float turn = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD, ahead = Mth.sin(turn), aside = -Mth.cos(turn);
        float rises = Mth.clamp((float) y * 10.0F, -6.0F, 32.0F) + Mth.sin(Mth.lerp(partialTick, player.walkDistO, player.walkDist) * 6.0F) * 32.0F * Mth.lerp(partialTick, player.oBob, player.bob);
        float back = Mth.clamp((float) (x * ahead + z * aside) * 100.0F, 0.0F, 150.0F), side = Mth.clamp((float) (x * aside - z * ahead) * 100.0F, -20.0F, 20.0F);
        boolean other = player.getSkin().capeTexture() != null && player.isModelPartShown(PlayerModelPart.CAPE);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0.0F, 0.0F, (2.0F + off + (other ? 1.1F : 0.0F)) / 16.0F);
        pose.mulPose(Axis.XP.rotationDegrees(6.0F + back / 2.0F + rises));
        pose.mulPose(Axis.ZP.rotationDegrees(side / 2.0F));
        pose.mulPose(Axis.YP.rotationDegrees(-side / 2.0F));
        float half = CAPE_WIDE / 2.0F, flagHalf = CAPE_FLAG / 2.0F;
        side(pose, buffers, light, SquadFlag.PLAIN, 0xFF000000 | flag.colours(1)[0], half, 0.0F, 0.0F, -half, CAPE_HIGH, 0.0F);
        side(pose, buffers, light, SquadFlag.PLAIN, GOLD, half, CAPE_HIGH - 0.8F, 0.03F, -half, CAPE_HIGH, 0.03F);
        side(pose, buffers, light, SquadFlag.PLAIN, GOLD, half, 0.0F, 0.03F, -half, 0.6F, 0.03F);
        side(pose, buffers, light, SquadFlag.PLAIN, GOLD, flagHalf + EDGE, CAPE_FLAG_Y - EDGE, 0.05F, -flagHalf - EDGE, CAPE_FLAG_Y + high(CAPE_FLAG) + EDGE, 0.05F);
        side(pose, buffers, light, flag, -1, flagHalf, CAPE_FLAG_Y, 0.09F, -flagHalf, CAPE_FLAG_Y + high(CAPE_FLAG), 0.09F);
        pose.popPose();
    }

    private static float high(float wide) {
        return wide * SquadFlag.HIGH / SquadFlag.WIDE;
    }

    /** Whether there is something over the skin of its chest and arms, however it came there. */
    private static boolean clothed(AbstractClientPlayer player) {
        ItemStack top = Closet.seen(player, EquipmentSlot.CHEST);
        return top.getItem() instanceof ArmorItem || Closet.isClothes(top) || BankaiLook.worn(player).coat()
                || top.isEmpty() && (ClientSouls.appearance(player).bodyLook() & BodyRecord.LOOK_GARB) != 0;
    }

    /** An upright piece of cloth from its upper left corner, as it is looked at, to its lower right one, in the model's dots. */
    private static void side(PoseStack poses, MultiBufferSource buffers, int light, SquadFlag flag, int colour, float x0, float y0, float z0, float x1, float y1, float z1) {
        VertexConsumer to = buffers.getBuffer(RenderType.armorCutoutNoCull(FlagTextures.of(flag)));
        PoseStack.Pose pose = poses.last();
        float across = x1 - x0, deep = z1 - z0, size = (float) Math.sqrt(across * across + deep * deep), nx = deep / size, nz = -across / size;
        corner(to, pose, light, colour, x0, y0, z0, 0.0F, 0.0F, nx, nz);
        corner(to, pose, light, colour, x0, y1, z0, 0.0F, 1.0F, nx, nz);
        corner(to, pose, light, colour, x1, y1, z1, 1.0F, 1.0F, nx, nz);
        corner(to, pose, light, colour, x1, y0, z1, 1.0F, 0.0F, nx, nz);
    }

    private static void corner(VertexConsumer to, PoseStack.Pose pose, int light, int colour, float x, float y, float z, float u, float v, float nx, float nz) {
        to.addVertex(pose, x / 16.0F, y / 16.0F, z / 16.0F).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, 0.0F, nz);
    }

    /** How many players with badges have been drawn since the game started, one for each in each frame. */
    public static int drawnFrames() {
        return drawn;
    }
}
