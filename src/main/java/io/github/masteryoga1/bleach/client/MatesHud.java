package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * How this player's friends are, in the top left corner: their squad's flag and name, if they have one, and each one's face and name, its health over its reiryoku, and which way
 * and how far off it is, or in which world. The server tells it twice a second; one who is in sight is read as it stands.
 */
public final class MatesHud {
    public static final ResourceLocation ID = BleachMod.id("mates");

    private static final int LEFT = 4, TOP = 4, ROW = 20, FACE = 8, BAR = 56, NAMED = 100, FLAG_WIDE = 16, FLAG_HIGH = 10;
    private static final int HEALTH = 0xFFD8403A, HURT = 0xFFFF8A3A, REIRYOKU = 0xFF8FD8FF;
    private static final int NAME = 0xFFFFFF, FALLEN = 0xA05050, WAY = 0xC8C8C8, SQUAD = 0xFFD27F;
    /** Under this share of its health a friend's bar and name warn. */
    private static final float LOW = 0.35F;
    /** The arrow as it points ahead: how far each of its rows reaches to both sides, from its tip down. */
    private static final int[] ARROW = {0, 1, 2, 3, 1, 1, 1};

    private static List<FriendsPage.Mate> mates = List.of();

    private MatesHud() {
    }

    static void set(List<FriendsPage.Mate> now) {
        mates = now;
    }

    static List<FriendsPage.Mate> mates() {
        return mates;
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (mates.isEmpty() || player == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()
                || !BleachClientConfig.matesShown() || TournamentHud.shows() || HideHud.secret()) {
            return;
        }
        int y = TOP;
        Squad squad = SquadBook.flies(player.getUUID());
        if (squad != null) {
            graphics.fill(LEFT - 1, y - 1, LEFT + FLAG_WIDE + 1, y + FLAG_HIGH + 1, 0xC0000000);
            graphics.blit(FlagTextures.of(squad.look().flag()), LEFT, y, FLAG_WIDE, FLAG_HIGH, 0.0F, 0.0F, SquadFlag.WIDE, SquadFlag.HIGH, SquadFlag.WIDE, SquadFlag.HIGH);
            graphics.drawString(minecraft.font, squad.look().name(), LEFT + FLAG_WIDE + 4, y + 1, SQUAD);
            y += FLAG_HIGH + 4;
        }
        for (FriendsPage.Mate mate : mates) {
            if (y + ROW > graphics.guiHeight() / 2) {
                return;
            }
            row(graphics, minecraft, player, mate, y);
            y += ROW;
        }
    }

    private static void row(GuiGraphics graphics, Minecraft minecraft, LocalPlayer player, FriendsPage.Mate mate, int y) {
        Font font = minecraft.font;
        Player seen = player.level().getPlayerByUUID(mate.soul());
        float health = seen == null ? mate.health() : Mth.clamp(seen.getHealth() / seen.getMaxHealth(), 0.0F, 1.0F);
        PlayerInfo info = player.connection.getPlayerInfo(mate.soul());
        if (info != null) {
            PlayerFaceRenderer.draw(graphics, info.getSkin(), LEFT, y, FACE);
        }
        int x = LEFT + FACE + 3;
        graphics.drawString(font, mate.name(), x, y, health <= 0.0F ? FALLEN : NAME);
        bar(graphics, LEFT, y + 10, 3, health, health < LOW ? HURT : HEALTH);
        bar(graphics, LEFT, y + 14, 2, mate.reiryoku(), REIRYOKU);
        where(graphics, font, player, mate, seen, LEFT + BAR + 5, y + 9);
    }

    private static void bar(GuiGraphics graphics, int x, int y, int high, float share, int colour) {
        PageLook.bar(graphics, x + 1, y, BAR - 2, high, share, colour);
    }

    /** An arrow the way it is from where this player looks and the blocks to it, or the world it is in. */
    private static void where(GuiGraphics graphics, Font font, LocalPlayer player, FriendsPage.Mate mate, @Nullable Player seen, int x, int y) {
        ResourceLocation world = mate.world();
        if (!world.equals(player.level().dimension().location())) {
            String called = Component.translatableWithFallback("hud.bleach.friends.in." + world.getPath(), world.getPath()).getString();
            graphics.drawString(font, font.plainSubstrByWidth(called, NAMED), x, y, WAY);
            return;
        }
        Vec3 to = (seen != null ? seen.position() : new Vec3(mate.at())).subtract(player.position());
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + 3.5F, y + 3.5F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - player.getYRot()));
        pose.translate(-0.5F, -3.5F, 0.0F);
        for (int row = 0; row < ARROW.length; row++) {
            graphics.fill(-ARROW[row], row, ARROW[row] + 1, row + 1, 0xFF000000 | WAY);
        }
        pose.popPose();
        graphics.drawString(font, Long.toString(Math.round(to.length())), x + 11, y, WAY);
    }
}
