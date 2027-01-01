package io.github.masteryoga1.bleach.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * What comes of it that players near each other dance: notes rise from them on the beat, and where two are at it or more, the ground under them lights up in
 * colours like the floor of a dance hall, with a new pattern on every beat. To one who stands by it is told with which key it can join in. Only what this client's
 * player can see counts. The music to it is {@link DanceMusic}.
 */
final class DanceParty {
    static final ResourceLocation ID = BleachMod.id("dance");
    /** How far off dancers count, how near each other they are together, and how near the eye their floor is drawn, in blocks. */
    private static final double SEEN = 40.0, TOGETHER = 8.0;
    /** How far about each the floor is lit, in blocks, and how long that takes to come and go, in ticks. */
    private static final double LIT = 1.9;
    private static final float FADE = 10.0F;
    /** How long one is told that it can join in, in ticks. */
    private static final int TOLD = 200;
    private static final int[] COLOURS = {0xFF3B6B, 0xFFB02E, 0xF7F052, 0x4DE06A, 0x3CC8FF, 0xB45CFF};
    /** Nearer than this to the ground the floor would flicker in it, and a little more so the further off it is. */
    private static final double OVER = 0.012, FURTHER = 0.0016;

    private static List<AbstractClientPlayer> dancers = List.of();
    /** How much the floor under each is lit, from 0 to 1, by the very player. */
    private static final Map<AbstractClientPlayer, Float> LIGHT = new MapMaker().weakKeys().makeMap();
    /** Whom this client's player can join, and for how long it has been told so. */
    @Nullable
    private static AbstractClientPlayer host;
    private static int told;

    private DanceParty() {
    }

    /** All who dance here, as far as this client's player sees them. */
    static List<AbstractClientPlayer> dancers() {
        return dancers;
    }

    /** Whom the player can join now in what it does, or null: the nearest it sees that poses or dances, while it does neither itself. */
    @Nullable
    static AbstractClientPlayer host() {
        return host;
    }

    private static boolean sees(LocalPlayer player, AbstractClientPlayer other, double far) {
        return other.isAlive() && !other.isSpectator() && (other == player || !other.isInvisibleTo(player)) && other.distanceToSqr(player) <= far * far && !ClientSouls.isHiddenFromViewer(other);
    }

    /** Once a tick, with the clock that all dances go by, before and now. */
    static void tick(Minecraft minecraft, ClientLevel level, LocalPlayer player, double before, double now) {
        dancers = level.players().stream().filter(each -> ClientEmotes.of(each) instanceof Emote emote && emote.isDance() && sees(player, each, SEEN)).toList();
        dancers.forEach(each -> LIGHT.putIfAbsent(each, 0.0F));
        LIGHT.replaceAll((each, light) -> Mth.clamp(light + (together(each) ? 1.0F : -1.0F) / FADE, 0.0F, 1.0F));
        // The light does not show where one is whom the player no longer sees.
        LIGHT.entrySet().removeIf(each -> each.getValue() <= 0.0F || !sees(player, each.getKey(), SEEN));
        if (Mth.floor(now / Emote.BEAT) != Mth.floor(before / Emote.BEAT)) {
            dancers.forEach(each -> beat(level, each, Mth.floor(now / Emote.BEAT)));
        }
        AbstractClientPlayer last = host;
        host = player.tickCount % 5 != 0 ? host : ClientEmotes.of(player) != null || player.isPassenger() || player.isSpectator() ? null : level.players().stream()
                .filter(each -> each != player && ClientEmotes.of(each) != null && sees(player, each, Emotes.NEAR) && player.hasLineOfSight(each)).min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (host != null && (ClientEmotes.of(host) == null || host.isRemoved() || ClientEmotes.of(player) != null)) {
            host = null;
        }
        DanceCamera.tick(minecraft, player, ClientEmotes.isOutside(), level.players().stream().filter(each -> each != player && ClientEmotes.of(each) != null && sees(player, each, TOGETHER * 2.0)).toList());
        told = host == null ? 0 : host == last ? told + 1 : 1;
        DanceMusic.tick(minecraft, player, before, now);
        DanceGuests.tick(level, dancers, player.tickCount % 5 == 0);
    }

    /** Whether someone dances beside this dancer. */
    static boolean together(AbstractClientPlayer dancer) {
        return dancers.contains(dancer) && dancers.stream().anyMatch(other -> other != dancer && other.distanceToSqr(dancer) <= TOGETHER * TOGETHER);
    }

    /** A note rises from one that dances alone on every other beat, and from each of more on every one. */
    private static void beat(ClientLevel level, AbstractClientPlayer dancer, int beat) {
        boolean together = together(dancer);
        if (together || beat % 2 == 0) {
            double turn = level.random.nextDouble() * Math.PI * 2.0, wide = dancer.getBbWidth() * 0.6;
            level.addParticle(ParticleTypes.NOTE, dancer.getX() + Math.cos(turn) * wide, dancer.getY() + dancer.getBbHeight() * 1.05 + 0.2, dancer.getZ() + Math.sin(turn) * wide, level.random.nextInt(25) / 24.0, 0.0, 0.0);
        }
    }

    // ---- The word to one who stands by ----

    static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (host == null || told > TOLD || minecraft.options.hideGui || minecraft.screen != null || !(ClientEmotes.of(host) instanceof Emote emote) || BleachClient.EMOTE_KEY.isUnbound()) {
            return;
        }
        Component key = BleachClient.EMOTE_KEY.getTranslatedKeyMessage(), words = Component.translatable("hud.bleach.emote." + (emote.isDance() ? "dance" : "pose"), host.getDisplayName());
        int cap = Math.max(PageLook.CAP + 1, minecraft.font.width(key) + 8), room = graphics.guiWidth() - 24 - cap, wide = cap + 5 + Math.min(room, minecraft.font.width(words));
        int x = (graphics.guiWidth() - wide) / 2, y = graphics.guiHeight() - 92;
        graphics.fill(x - 4, y - 3, x + wide + 4, y + 16, 0x90000000);
        PageLook.key(graphics, minecraft.font, key, x, y, cap, true);
        PageLook.fitted(graphics, minecraft.font, words, x + cap + 5, y + 3, room, 0xFFFFFF);
    }

    // ---- The floor ----

    static void onRenderStage(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIGHT.isEmpty() || level == null) {
            return;
        }
        double clock = ClientEmotes.clock(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        int beat = Mth.floor(clock / Emote.BEAT);
        // Bright on the beat, and then it sinks.
        float flash = 0.55F + 0.45F * (float) Math.pow(1.0 - (clock / Emote.BEAT - beat), 1.5);
        Map<BlockPos, Tile> tiles = new HashMap<>();
        LIGHT.forEach((dancer, light) -> {
            if (!dancer.isRemoved() && dancer.level() == level) {
                lay(level, tiles, dancer.position(), light);
            }
        });
        if (tiles.isEmpty()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        tiles.forEach((at, tile) -> {
            int which = Math.floorMod(Mth.murmurHash3Mixer(at.getX() * 31 + at.getZ() * 17 + beat * 7919), COLOURS.length);
            double x = at.getX() - eye.x, z = at.getZ() - eye.z, y = tile.top - eye.y;
            y += OVER + FURTHER * Math.sqrt(x * x + y * y + z * z);
            square(buffer, x, y, z, 0.03, COLOURS[which], 0.85F * tile.light * flash, 0.5F * tile.light * flash);
        });
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** One block of it: how high its top is, and how much it is lit. */
    private record Tile(double top, float light) {
    }

    /** Lights what ground there is at the height of these feet, round about them and less to the rim. */
    private static void lay(ClientLevel level, Map<BlockPos, Tile> tiles, Vec3 feet, float light) {
        for (int x = Mth.floor(feet.x - LIT); x <= Mth.floor(feet.x + LIT); x++) {
            for (int z = Mth.floor(feet.z - LIT); z <= Mth.floor(feet.z + LIT); z++) {
                BlockPos at = BlockPos.containing(x, feet.y - 0.05, z);
                double off = Math.sqrt(Mth.square(x + 0.5 - feet.x) + Mth.square(z + 0.5 - feet.z));
                float lit = light * Mth.clamp((float) (LIT + 0.6 - off), 0.0F, 1.0F);
                Tile there = tiles.get(at);
                if (lit <= 0.0F || there != null && there.light >= lit) {
                    continue;
                }
                VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
                double top = shape.isEmpty() ? Double.NEGATIVE_INFINITY : at.getY() + shape.max(Direction.Axis.Y);
                // Only level with the feet, and with nothing that stands on it.
                if (Math.abs(top - feet.y) < 0.02 && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
                    tiles.put(at, new Tile(top, lit));
                }
            }
        }
    }

    /** A square with a gap about it, lighter in its middle, as with a lamp under it. */
    private static void square(BufferBuilder buffer, double x, double y, double z, double gap, int colour, float middle, float rim) {
        double[][] corners = {{gap, gap}, {gap, 1.0 - gap}, {1.0 - gap, 1.0 - gap}, {1.0 - gap, gap}};
        int pale = FastColor.ARGB32.lerp(0.45F, 0xFF000000 | colour, 0xFFFFFFFF) & 0xFFFFFF;
        for (int i = 0; i < 4; i++) {
            double[] from = corners[i], to = corners[(i + 1) % 4];
            vertex(buffer, x + from[0], y, z + from[1], colour, rim);
            vertex(buffer, x + to[0], y, z + to[1], colour, rim);
            vertex(buffer, x + 0.5, y, z + 0.5, pale, middle);
            vertex(buffer, x + 0.5, y, z + 0.5, pale, middle);
        }
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z, int colour, float alpha) {
        buffer.addVertex((float) x, (float) y, (float) z).setColor(FastColor.ARGB32.color((int) (255.0F * Mth.clamp(alpha, 0.0F, 1.0F)), colour));
    }

    static void clear() {
        dancers = List.of();
        LIGHT.clear();
        host = null;
        told = 0;
        DanceMusic.clear();
        DanceGuests.clear();
    }
}
