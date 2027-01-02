package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.soul.Bracket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** The faces of those who fight in a tournament, as small pictures: a contender's own, or its mask, and a player's. */
final class CupFaces {
    private CupFaces() {
    }

    static void draw(GuiGraphics graphics, Contender contender, int x, int y, int size) {
        if (contender.gear() instanceof Contender.Gear.Mask mask) {
            RenderSystem.enableBlend();
            OwnHollowArt.face(graphics, mask.look(), x, y, size, size);
            return;
        }
        draw(graphics, contender.look(), x, y, size);
    }

    /** The face of one who is drawn as the town's people are. */
    static void draw(GuiGraphics graphics, TownLook look, int x, int y, int size) {
        ResourceLocation skin = BleachMod.id("textures/entity/town/" + look.key() + ".png");
        part(graphics, skin, x, y, size, 8, 8, 8, 8);
        RenderSystem.enableBlend();
        part(graphics, skin, x, y, size, 40, 8, 8, 8);
        if (look.has(TownLook.Part.HAIR)) {
            // What hangs over its brow, a little wider than the face.
            part(graphics, skin, x, y, size, 73, 9, 8, 5);
        }
    }

    /** So much of a skin from there, as if its whole were as wide as this is big. */
    private static void part(GuiGraphics graphics, ResourceLocation skin, int x, int y, int size, int u, int v, int wide, int high) {
        graphics.blit(skin, x, y, size, size * high / 8, u, v, wide, high, 128, 96);
    }

    static void draw(GuiGraphics graphics, Bracket.Entry entry, int x, int y, int size) {
        if (entry.contender() != null) {
            draw(graphics, entry.contender(), x, y, size);
            return;
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(entry.name());
        // One that has left the game is still on the bracket.
        if (info != null) {
            PlayerFaceRenderer.draw(graphics, info.getSkin(), x, y, size);
        } else {
            PlayerFaceRenderer.draw(graphics, DefaultPlayerSkin.getDefaultTexture(), x, y, size);
        }
    }
}
