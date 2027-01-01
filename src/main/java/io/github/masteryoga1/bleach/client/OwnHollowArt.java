package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.HollowDesign;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAppearance;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a Hollow that a player made up ({@link HollowDesign.Look}) on whatever body it has: each part is drawn in greys and laid on
 * in one of the look's four colours. Whoever draws a soul that has one draws this in place of what its id would give
 * ({@link SoulLayer}, {@link HollowBodyLayer}, {@link OwnHollowLayer}); a Gillian looks like any other.
 */
final class OwnHollowArt {
    private static final int HUNGRY_EYES = 0xE22828, GLOW = 15728640;
    private static final String SHEETS = "textures/entity/own_hollow/";
    private static final ResourceLocation CRACK = sheet("crack"), BONE = sheet("bone"), BEHIND = sheet("behind");

    /** What it is all put together from, baked again with every resource reload. */
    @Nullable
    private static OwnHollowModel model;
    /** The look whose mask was drawn last, for the client smoke test. */
    @Nullable
    private static HollowDesign.Look last;

    private OwnHollowArt() {
    }

    static void bake(EntityModelSet models) {
        model = new OwnHollowModel(models);
    }

    private static ResourceLocation sheet(String name) {
        return BleachMod.id(SHEETS + name + ".png");
    }

    static int solid(int colour) {
        return 0xFF000000 | colour;
    }

    static boolean drew(HollowDesign.Look look) {
        return look.equals(last);
    }

    /** Where it is drawn, and in what light. */
    record Brush(PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        void lay(ResourceLocation sheet, ModelPart part, int colour) {
            part.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(sheet)), light, overlay, solid(colour));
        }
    }

    /** The whole mask with its horns, in the space of a player's head: the bone, what is painted on it, its holes, a crack, its eyes. */
    static void mask(Brush brush, HollowDesign.Look look, SoulAppearance soul) {
        boolean cracked = (soul.hollowLook() & HollowPlayerLogic.LOOK_MASK_CRACKED) != 0;
        String name = "mask/" + OwnHollowModel.name(look.mask());
        last = look;
        model.setMask(look.mask(), (soul.hollowLook() & HollowPlayerLogic.LOOK_DEVOURING) != 0);
        brush.lay(sheet(name), model.mask, look.bone());
        if (look.marks() != HollowDesign.Marks.NONE) {
            brush.lay(sheet("marks/" + OwnHollowModel.name(look.marks())), model.plate, look.mark());
            brush.lay(sheet(name + "_holes"), model.plate, 0xFFFFFF);
        }
        if (cracked) {
            brush.lay(CRACK, model.plate, 0xFFFFFF);
        }
        model.mask.render(brush.pose, brush.buffer.getBuffer(RenderType.eyes(sheet(name + "_eyes"))), GLOW, OverlayTexture.NO_OVERLAY,
                solid((soul.hollowLook() & HollowPlayerLogic.LOOK_RAVENOUS) != 0 ? HUNGRY_EYES : look.power()));
        horns(brush, look, look.horns());
    }

    /** The front of the mask on a page, without its horns, with what is painted on it. */
    static void face(GuiGraphics graphics, HollowDesign.Look look, int x, int y, int wide, int high) {
        String name = "mask/" + OwnHollowModel.name(look.mask());
        front(graphics, name, look.bone(), x, y, wide, high);
        if (look.marks() != HollowDesign.Marks.NONE) {
            front(graphics, "marks/" + OwnHollowModel.name(look.marks()), look.mark(), x, y, wide, high);
        }
        front(graphics, name + "_holes", 0xFFFFFF, x, y, wide, high);
        front(graphics, name + "_eyes", look.power(), x, y, wide, high);
        if (look.mask() == HollowDesign.Mask.BUG) { // Its eyes stand out from the plate, and have their own place on the sheet.
            for (int over : new int[]{1, 11}) {
                graphics.blit(sheet(name + "_eyes"), x + over * wide / 18, y, 6 * wide / 18, 8 * high / 14, 54.0F, 2.0F, 6, 8, 128, 64);
            }
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void front(GuiGraphics graphics, String name, int colour, int x, int y, int wide, int high) {
        graphics.setColor((colour >> 16 & 0xFF) / 255.0F, (colour >> 8 & 0xFF) / 255.0F, (colour & 0xFF) / 255.0F, 1.0F);
        graphics.blit(sheet(name), x, y, wide, high, 2.0F, 2.0F, 18, 14, 128, 64);
    }

    private static void horns(Brush brush, HollowDesign.Look look, HollowDesign.Horns horns) {
        brush.lay(BONE, model.bones.getChild("horns_" + OwnHollowModel.name(horns)), look.bone());
    }

    /** What a sealed Arrancar keeps of it: on its head, but for the collar, which lies on its body. */
    static void rest(Brush brush, HollowDesign.Look look, PlayerModel<?> body) {
        boolean collar = look.rest() == HollowDesign.Rest.COLLAR;
        brush.pose.pushPose();
        (collar ? body.body : body.head).translateAndRotate(brush.pose);
        switch (look.rest()) {
            case JAW, SIDE -> {
                model.setRest(look.mask(), look.rest() == HollowDesign.Rest.JAW);
                brush.lay(sheet("mask/" + OwnHollowModel.name(look.mask())), model.mask, look.bone());
            }
            // A mask without horns leaves small ones.
            case HORNS -> horns(brush, look, look.horns() == HollowDesign.Horns.NONE ? HollowDesign.Horns.DEVIL : look.horns());
            case CROWN, COLLAR, GLASSES -> brush.lay(BONE, model.bones.getChild("rest_" + OwnHollowModel.name(look.rest())), look.bone());
        }
        brush.pose.popPose();
    }

    private static ResourceLocation hide(HollowDesign.Look look, boolean beast) {
        return sheet((beast ? "beast/" : "hide/") + OwnHollowModel.name(look.skin()));
    }

    private static ResourceLocation bones(HollowDesign.Look look, boolean beast) {
        return sheet((beast ? "beast/" : "hide/") + (look.skin() == HollowDesign.Hide.BONES ? "ribs" : "claws"));
    }

    /** Its body over a player's skin, with the hole where its maker put it, and a Vasto Lorde's bone if it is one. */
    static void body(Brush brush, HollowDesign.Look look, SoulAppearance soul, PlayerModel<?> body) {
        paint(brush, hide(look, false), body, look.hide());
        SoulLayer.renderHole(body, brush.pose, brush.buffer, brush.light, brush.overlay, look.hole().ordinal());
        paint(brush, bones(look, false), body, look.bone());
        if ((soul.hollowLook() & HollowPlayerLogic.LOOK_VASTO_LORDE) != 0) {
            paint(brush, HollowBodyLayer.VASTO_LORDE_TEXTURE, body, look.bone());
        }
    }

    private static void paint(Brush brush, ResourceLocation sheet, PlayerModel<?> body, int colour) {
        body.renderToBuffer(brush.pose, brush.buffer.getBuffer(RenderType.entityCutoutNoCull(sheet)), brush.light, brush.overlay, solid(colour));
    }

    /** The hide and claws on an Adjuchas's body. */
    static void beast(Brush brush, HollowDesign.Look look, ModelPart body) {
        brush.lay(hide(look, true), body, look.hide());
        brush.lay(bones(look, true), body, look.bone());
    }

    /** The hide and claws on the arm that its owner sees, and on the sleeve. */
    static void arm(Brush brush, HollowDesign.Look look, ModelPart... parts) {
        for (ModelPart part : parts) {
            brush.lay(hide(look, false), part, look.hide());
            brush.lay(bones(look, false), part, look.bone());
        }
    }

    /** A part of what hangs behind, as it was made, to be posed. */
    static ModelPart behind(String name) {
        ModelPart part = model.behind.getChild(name);
        part.getAllParts().forEach(ModelPart::resetPose);
        return part;
    }

    static ModelPart spikes() {
        return model.bones.getChild("spikes");
    }

    static ResourceLocation behindSheet() {
        return BEHIND;
    }

    static ResourceLocation boneSheet() {
        return BONE;
    }
}
