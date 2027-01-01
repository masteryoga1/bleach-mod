package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.client.FestivalPropRenderer.Patch;
import io.github.masteryoga1.bleach.client.FestivalPropRenderer.Pen;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.festival.FestivalGame;
import io.github.masteryoga1.bleach.festival.FestivalGame.Target;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What is played with at the festival's games, as it is at this moment of the round: each thing where {@link FestivalGame} says it is,
 * without those that are hit already. While nobody plays the fish swim on, and the shelves stand still.
 */
final class FestivalGameDrawing {
    private static final int WHITE = FestivalPropRenderer.WHITE, INK = 0xFF18141C;
    /** The targets of the rounds seen last, since a stall is drawn many times in each. */
    private static final Map<Integer, List<Target>> KNOWN = new HashMap<>();
    private static final int KEPT = 32;

    private FestivalGameDrawing() {
    }

    private static List<Target> targets(FestivalGame game, int seed) {
        if (KNOWN.size() > KEPT) {
            KNOWN.clear();
        }
        return KNOWN.computeIfAbsent(seed * 4 + game.ordinal(), any -> game.targets(seed));
    }

    /** The time of its round, or of none. */
    private static float time(FestivalProp stall, float partialTick, float idle) {
        // This side's clock may be a little before or after the server's.
        return stall.begins() == 0L ? idle : Mth.clamp(stall.level().getGameTime() - stall.begins() + partialTick, -FestivalGame.READY, FestivalGame.LASTS);
    }

    private static boolean gone(FestivalProp stall, int target) {
        return (stall.gone() >> target & 1L) != 0;
    }

    // ---- Goldfish ----

    /** A wide basin of blue wood, with the fish in it, and a few scoops on its rim. */
    static void goldfish(Pen pen, FestivalProp stall, float partialTick) {
        int wood = 0xFF3C8CC8, inside = 0xFF9CDCF0;
        float west = -2.05F, east = 2.05F, north = 0.0F, south = 1.42F, rim = 0.74F;
        pen.box(west, 0.0F, north, east, 0.42F, south, Patch.PLANK, WHITE);
        pen.box(west + 0.08F, 0.42F, north + 0.08F, east - 0.08F, 0.44F, south - 0.08F, Patch.PLAIN, inside);
        pen.box(west, 0.4F, north, east, rim, north + 0.08F, Patch.PLAIN, wood);
        pen.box(west, 0.4F, south - 0.08F, east, rim, south, Patch.PLAIN, wood);
        pen.box(west, 0.4F, north + 0.08F, west + 0.08F, rim, south - 0.08F, Patch.PLAIN, wood);
        pen.box(east - 0.08F, 0.4F, north + 0.08F, east, rim, south - 0.08F, Patch.PLAIN, wood);
        FestivalGame game = FestivalGame.GOLDFISH;
        List<Target> fish = targets(game, stall.seed());
        float time = stall.begins() == 0L ? idle(stall.level().getGameTime() + partialTick) : time(stall, partialTick, 0.0F);
        for (int i = 0; i < fish.size(); i++) {
            if (!gone(stall, i)) {
                Target one = fish.get(i);
                Vec3 at = place(game, one, time), ahead = place(game, one, time + 0.5F).subtract(place(game, one, time - 0.5F));
                pen.push();
                pen.move((float) at.x, FestivalGame.WATER - 0.1F - 0.012F * (i % 4), (float) at.z);
                pen.turnY((float) Math.toDegrees(Math.atan2(ahead.x, ahead.z)));
                pen.scale(one.kind() == 2 ? 0.95F : 1.15F);
                fish(pen, one.kind(), time + i * 7.0F, 0.9F + 20.0F * (float) ahead.length());
                pen.pop();
            }
        }
        for (float x : new float[] {-1.5F, 1.55F}) {
            pen.box(x - 0.11F, rim, 1.27F, x + 0.11F, rim + 0.02F, 1.49F, Patch.PLAIN, 0xFFF06078);
            pen.box(x - 0.08F, rim + 0.005F, 1.3F, x + 0.08F, rim + 0.03F, 1.46F, Patch.PLAIN, WHITE);
            pen.box(x + 0.11F, rim, 1.36F, x + 0.33F, rim + 0.02F, 1.4F, Patch.PLAIN, 0xFFF06078);
        }
    }

    /** While nobody plays they swim through a round and back again, without a jump. */
    private static float idle(double time) {
        float most = FestivalGame.READY + FestivalGame.LASTS, at = (float) (time * 0.6 % (2.0 * most));
        return (at < most ? at : 2.0F * most - at) - FestivalGame.READY;
    }

    private static Vec3 place(FestivalGame game, Target target, float time) {
        return game.place(target, Mth.clamp(time, target.from(), target.until()));
    }

    /** One fish, its head towards z: red, black with great eyes, or gold. */
    private static void fish(Pen pen, int kind, float time, float quick) {
        int body = kind == 0 ? 0xFFF04828 : kind == 1 ? 0xFF2C2834 : 0xFFFFC828, fin = kind == 0 ? 0xFFFF9068 : kind == 1 ? 0xFF504858 : 0xFFFFE890;
        float wag = 22.0F * Mth.sin(time * 0.5F * quick);
        pen.turnY(wag * 0.2F);
        pen.box(-0.055F, -0.05F, -0.1F, 0.055F, 0.05F, 0.12F, Patch.PLAIN, body);
        pen.box(-0.075F, -0.035F, -0.06F, 0.075F, 0.035F, 0.07F, Patch.PLAIN, body);
        pen.box(-0.035F, -0.03F, 0.12F, 0.035F, 0.03F, 0.16F, Patch.PLAIN, kind == 0 ? WHITE : body);
        pen.box(-0.012F, 0.05F, -0.07F, 0.012F, 0.09F, 0.05F, Patch.PLAIN, fin);
        float eye = kind == 1 ? 0.03F : 0.016F;
        for (float side : new float[] {-1.0F, 1.0F}) {
            pen.box(side * 0.06F - eye, 0.0F, 0.08F - eye, side * 0.06F + eye, eye * 2.0F, 0.08F + eye, Patch.PLAIN, kind == 1 ? 0xFFE8E0F0 : INK);
            pen.push();
            pen.move(side * 0.07F, -0.01F, 0.01F);
            pen.turnY(side * (35.0F + wag * 0.5F));
            pen.box(-0.01F, -0.01F, -0.07F, 0.01F, 0.015F, 0.0F, Patch.PLAIN, fin);
            pen.pop();
        }
        pen.move(0.0F, 0.0F, -0.1F);
        pen.turnY(wag);
        for (float side : new float[] {-1.0F, 1.0F}) {
            pen.push();
            pen.turnY(side * 24.0F);
            pen.box(-0.03F, -0.015F, -0.15F, 0.03F, 0.03F, 0.0F, Patch.PLAIN, fin);
            pen.pop();
        }
    }

    /** The water, which one sees them through, with a few lights that wander on it. */
    static void water(Pen pen, float time) {
        pen.box(-1.97F, 0.45F, 0.08F, 1.97F, FestivalGame.WATER, 1.34F, Patch.PLAIN, 0x5050B4E8);
        for (int i = 0; i < 7; i++) {
            float x = -1.6F + i * 0.53F + 0.12F * Mth.sin(time * 0.03F + i * 2.0F), z = 0.3F + 0.8F * (i * 0.37F % 1.0F) + 0.06F * Mth.cos(time * 0.04F + i);
            pen.box(x, FestivalGame.WATER, z, x + 0.22F, FestivalGame.WATER + 0.004F, z + 0.025F, Patch.PLAIN, 0x90FFFFFF);
        }
    }

    // ---- Bop the Hollow ----

    /** A table with seven holes in it, and who looks out of them. */
    static void bop(Pen pen, FestivalProp stall, float partialTick) {
        float top = FestivalGame.TABLE;
        pen.box(-2.2F, 0.0F, 0.05F, 2.2F, top - 0.06F, 1.42F, Patch.DARK, WHITE);
        pen.box(-2.28F, top - 0.06F, 0.0F, 2.28F, top, 1.5F, Patch.PLAIN, 0xFF54A860);
        for (float[] hole : FestivalGame.HOLES) {
            pen.box(hole[0] - 0.24F, top, hole[1] - 0.2F, hole[0] + 0.24F, top + 0.012F, hole[1] + 0.2F, Patch.CAP, WHITE);
            pen.box(hole[0] - 0.2F, top, hole[1] - 0.24F, hole[0] + 0.2F, top + 0.012F, hole[1] + 0.24F, Patch.CAP, WHITE);
        }
        // The hammer, until somebody takes it.
        if (stall.begins() == 0L) {
            pen.push();
            pen.move(0.1F, top, 0.78F);
            pen.turnY(25.0F);
            pen.box(-0.03F, 0.06F, -0.03F, 0.62F, 0.12F, 0.03F, Patch.WOOD, WHITE);
            pen.box(-0.14F, 0.0F, -0.2F, 0.08F, 0.2F, 0.2F, Patch.PLAIN, 0xFFE84848);
            pen.box(-0.15F, -0.005F, -0.23F, 0.09F, 0.21F, -0.17F, Patch.PLAIN, 0xFFFFE070);
            pen.box(-0.15F, -0.005F, 0.17F, 0.09F, 0.21F, 0.23F, Patch.PLAIN, 0xFFFFE070);
            pen.pop();
            return;
        }
        FestivalGame game = FestivalGame.BOP;
        List<Target> heads = targets(game, stall.seed());
        float time = time(stall, partialTick, 0.0F);
        for (int i = 0; i < heads.size(); i++) {
            Target one = heads.get(i);
            Vec3 at = gone(stall, i) ? null : game.place(one, time);
            if (at != null && at.y > top - 0.18F) {
                pen.push();
                pen.move((float) at.x, (float) at.y, (float) at.z);
                pen.turnZ(5.0F * Mth.sin(time * 0.35F + i));
                if (one.kind() == 1) {
                    cat(pen, top - (float) at.y);
                } else {
                    hollow(pen, one.kind() == 2, top - (float) at.y);
                }
                pen.pop();
            }
        }
    }

    /** A small Hollow's head, white or golden, from no lower than this. */
    private static void hollow(Pen pen, boolean golden, float from) {
        int bone = golden ? 0xFFFFD040 : 0xFFF8F4E8, line = golden ? 0xFFB06010 : 0xFFC83030, fur = golden ? 0xFF9C5A10 : 0xFF3C3448;
        float foot = Math.max(-0.2F, from);
        pen.box(-0.17F, foot, -0.16F, 0.17F, 0.2F, 0.1F, Patch.PLAIN, fur);
        pen.box(-0.18F, foot, 0.06F, 0.18F, 0.17F, 0.17F, Patch.PLAIN, bone);
        pen.box(-0.14F, 0.17F, 0.07F, 0.14F, 0.22F, 0.16F, Patch.PLAIN, bone);
        for (float side : new float[] {-1.0F, 1.0F}) {
            pen.box(side * 0.09F - 0.05F, 0.02F, 0.165F, side * 0.09F + 0.05F, 0.1F, 0.18F, Patch.PLAIN, INK);
            pen.box(side * 0.09F - 0.018F, 0.04F, 0.175F, side * 0.09F + 0.018F, 0.075F, 0.19F, Patch.PLAIN, 0xFFFFE040);
            pen.box(side * 0.1F - 0.015F, 0.1F, 0.165F, side * 0.1F + 0.015F, 0.18F, 0.178F, Patch.PLAIN, line);
            pen.box(side * 0.19F - 0.03F, 0.14F, -0.04F, side * 0.19F + 0.03F, 0.28F, 0.04F, Patch.PLAIN, bone);
        }
        if (foot < -0.06F) {
            pen.box(-0.12F, Math.max(foot, -0.13F), 0.165F, 0.12F, -0.05F, 0.178F, Patch.PLAIN, INK);
            for (int i = 0; i < 4; i++) {
                pen.box(-0.105F + i * 0.06F, Math.max(foot, -0.12F), 0.17F, -0.075F + i * 0.06F, -0.06F, 0.185F, Patch.PLAIN, WHITE);
            }
        }
    }

    /** A cat's, that only wants to see what is going on. */
    private static void cat(Pen pen, float from) {
        int fur = 0xFFF0A040, pale = 0xFFFFF0D8;
        float foot = Math.max(-0.2F, from);
        pen.box(-0.17F, foot, -0.14F, 0.17F, 0.16F, 0.13F, Patch.PLAIN, fur);
        pen.box(-0.08F, foot, 0.13F, 0.08F, 0.0F, 0.18F, Patch.PLAIN, pale);
        pen.box(-0.025F, -0.02F, 0.175F, 0.025F, 0.015F, 0.195F, Patch.PLAIN, 0xFFFF88A0);
        for (float side : new float[] {-1.0F, 1.0F}) {
            pen.box(side * 0.085F - 0.035F, 0.03F, 0.125F, side * 0.085F + 0.035F, 0.1F, 0.14F, Patch.PLAIN, 0xFF40B060);
            pen.box(side * 0.085F - 0.012F, 0.03F, 0.13F, side * 0.085F + 0.012F, 0.1F, 0.148F, Patch.PLAIN, INK);
            pen.box(side * 0.11F - 0.055F, 0.16F, -0.03F, side * 0.11F + 0.055F, 0.23F, 0.05F, Patch.PLAIN, fur);
            pen.box(side * 0.11F - 0.03F, 0.23F, -0.02F, side * 0.11F + 0.03F, 0.29F, 0.04F, Patch.PLAIN, fur);
            pen.box(side * 0.17F - 0.09F, -0.03F, 0.14F, side * 0.17F + 0.09F, -0.02F, 0.15F, Patch.PLAIN, WHITE);
        }
        pen.box(-0.03F, 0.16F, -0.1F, 0.03F, 0.168F, 0.1F, Patch.PLAIN, 0xFFB86820);
    }

    // ---- Cork shooting ----

    /** Three shelves before the back wall with what goes by on them, and the guns on the counter. */
    static void corks(Pen pen, FestivalProp stall, float partialTick) {
        float from = FestivalGame.SHELF_FROM - 0.12F, to = FestivalGame.SHELF_FROM + FestivalGame.SHELF + 0.12F, deep = FestivalGame.SHELF_Z;
        for (int row = 0; row < FestivalGame.SHELVES; row++) {
            float y = FestivalGame.shelf(row);
            pen.box(from, y - 0.06F, deep - 0.2F, to, y, deep + 0.2F, Patch.WOOD, WHITE);
            pen.box(from, y - 0.1F, deep + 0.2F, to, y + 0.02F, deep + 0.24F, Patch.PLAIN, row == 0 ? 0xFFE84848 : row == 1 ? 0xFFFFE070 : 0xFF48A0E8);
        }
        for (float x : new float[] {from, to - 0.06F}) {
            pen.box(x, 0.0F, deep - 0.2F, x + 0.06F, 2.35F, deep + 0.22F, Patch.DARK, WHITE);
        }
        FestivalGame game = FestivalGame.CORKS;
        List<Target> things = targets(game, stall.seed());
        float time = time(stall, partialTick, 0.0F);
        for (int i = 0; i < things.size(); i++) {
            Target one = things.get(i);
            Vec3 at = gone(stall, i) ? null : game.place(one, Math.min(time, FestivalGame.LASTS));
            if (at == null) {
                continue;
            }
            // They come out from behind one end, and go behind the other.
            float edge = (float) Math.min(at.x - FestivalGame.SHELF_FROM, FestivalGame.SHELF_FROM + FestivalGame.SHELF - at.x);
            pen.push();
            pen.move((float) at.x, (float) at.y, (float) at.z);
            pen.scale(Mth.clamp(edge / 0.14F, 0.05F, 1.0F));
            switch (one.kind()) {
                case 0 -> tin(pen, i);
                case 1 -> doll(pen);
                default -> bell(pen, time + i);
            }
            pen.pop();
        }
        for (int i = 0; i < 3; i++) {
            float x = -1.4F + i * 1.3F;
            pen.push();
            pen.move(x, 1.02F, 1.2F);
            pen.turnY(8.0F - 7.0F * i);
            pen.box(-0.03F, 0.03F, -0.38F, 0.03F, 0.09F, 0.1F, Patch.IRON, 0xFFB0B8C8);
            pen.box(-0.04F, 0.0F, -0.08F, 0.04F, 0.08F, 0.26F, Patch.WOOD, WHITE);
            pen.box(-0.025F, 0.035F, -0.43F, 0.025F, 0.085F, -0.38F, Patch.PLAIN, 0xFFD8B078);
            pen.pop();
        }
    }

    private static void tin(Pen pen, int i) {
        int paper = i % 3 == 0 ? 0xFFE84848 : i % 3 == 1 ? 0xFF3C8CD8 : 0xFF48A860;
        pen.box(-0.13F, -0.18F, -0.09F, 0.13F, 0.18F, 0.09F, Patch.PLAIN, paper);
        pen.box(-0.09F, -0.18F, -0.13F, 0.09F, 0.18F, 0.13F, Patch.PLAIN, paper);
        pen.box(-0.135F, -0.05F, -0.095F, 0.135F, 0.06F, 0.095F, Patch.PLAIN, WHITE);
        pen.box(-0.095F, -0.05F, -0.135F, 0.095F, 0.06F, 0.135F, Patch.PLAIN, WHITE);
        for (float y : new float[] {-0.2F, 0.17F}) {
            pen.box(-0.135F, y, -0.095F, 0.135F, y + 0.03F, 0.095F, Patch.PLAIN, 0xFFC8D0DC);
            pen.box(-0.095F, y, -0.135F, 0.095F, y + 0.03F, 0.135F, Patch.PLAIN, 0xFFC8D0DC);
        }
    }

    /** A daruma: red and round, with a pale face and one eye still to be painted. */
    private static void doll(Pen pen) {
        int red = 0xFFD83030;
        pen.box(-0.15F, -0.18F, -0.1F, 0.15F, 0.1F, 0.1F, Patch.PLAIN, red);
        pen.box(-0.1F, -0.18F, -0.15F, 0.1F, 0.1F, 0.13F, Patch.PLAIN, red);
        pen.box(-0.11F, 0.1F, -0.1F, 0.11F, 0.17F, 0.1F, Patch.PLAIN, red);
        pen.box(-0.1F, -0.06F, 0.12F, 0.1F, 0.1F, 0.15F, Patch.PLAIN, 0xFFFFE8D0);
        pen.box(-0.075F, 0.0F, 0.145F, -0.02F, 0.06F, 0.16F, Patch.PLAIN, WHITE);
        pen.box(0.02F, 0.0F, 0.145F, 0.075F, 0.06F, 0.16F, Patch.PLAIN, WHITE);
        pen.box(-0.06F, 0.015F, 0.155F, -0.035F, 0.045F, 0.166F, Patch.PLAIN, INK);
        pen.box(-0.085F, 0.065F, 0.145F, -0.015F, 0.085F, 0.16F, Patch.PLAIN, INK);
        pen.box(0.015F, 0.065F, 0.145F, 0.085F, 0.085F, 0.16F, Patch.PLAIN, INK);
        pen.box(-0.05F, -0.16F, 0.125F, 0.05F, -0.08F, 0.14F, Patch.PLAIN, 0xFFFFD040);
    }

    /** A little golden bell, that swings. */
    private static void bell(Pen pen, float time) {
        int gold = 0xFFFFC830;
        pen.turnZ(12.0F * Mth.sin(time * 0.3F));
        pen.box(-0.12F, -0.06F, -0.07F, 0.12F, 0.08F, 0.07F, Patch.PLAIN, gold);
        pen.box(-0.07F, -0.06F, -0.12F, 0.07F, 0.08F, 0.12F, Patch.PLAIN, gold);
        pen.box(-0.08F, -0.11F, -0.08F, 0.08F, 0.12F, 0.08F, Patch.PLAIN, gold);
        pen.box(-0.125F, -0.02F, -0.075F, 0.125F, 0.01F, 0.075F, Patch.PLAIN, 0xFFD89018);
        pen.box(-0.075F, -0.02F, -0.125F, 0.075F, 0.01F, 0.125F, Patch.PLAIN, 0xFFD89018);
        pen.box(-0.012F, -0.11F, 0.07F, 0.012F, -0.02F, 0.13F, Patch.PLAIN, INK);
        pen.box(-0.03F, 0.12F, -0.02F, 0.03F, 0.16F, 0.02F, Patch.PLAIN, 0xFFE84848);
    }

    // ---- The prizes ----

    /** Masks on the back wall, and boxes with ribbons and a roll of tickets on the counter. */
    static void prizes(Pen pen) {
        for (int i = 0; i < 6; i++) {
            float x = -1.85F + i * 0.74F, y = i % 2 == 0 ? 1.85F : 1.55F;
            if (Math.abs(x) < 0.5F) {
                // Whoever keeps the stall stands there.
                y = 2.2F;
            }
            pen.push();
            pen.move(x, y, -0.86F);
            pen.scale(1.25F);
            if (i % 3 == 0) {
                fox(pen);
            } else if (i % 3 == 1) {
                hollow(pen, false, -1.0F);
            } else {
                cat(pen, -1.0F);
            }
            pen.pop();
        }
        float top = 1.02F;
        int[] papers = {0xFF48A0E8, 0xFFFFE070, 0xFFF078A0, 0xFF58B868, 0xFFA070E0};
        for (int i = 0; i < 5; i++) {
            float x = -1.9F + i * 0.5F, half = 0.15F + 0.02F * (i % 2), high = 0.2F + 0.08F * (i * 2 % 3);
            pen.box(x - half, top, 1.2F - half, x + half, top + high, 1.2F + half, Patch.PLAIN, papers[i]);
            pen.box(x - 0.03F, top, 1.19F - half, x + 0.03F, top + high + 0.01F, 1.21F + half, Patch.PLAIN, WHITE);
            pen.box(x - half - 0.01F, top, 1.17F, x + half + 0.01F, top + high + 0.01F, 1.23F, Patch.PLAIN, WHITE);
            pen.box(x - 0.08F, top + high, 1.16F, x + 0.08F, top + high + 0.06F, 1.24F, Patch.PLAIN, 0xFFE84848);
        }
        for (int i = 0; i < 4; i++) {
            pen.box(1.1F + i * 0.16F, top, 1.08F, 1.24F + i * 0.16F, top + 0.015F, 1.32F, Patch.PLAIN, i % 2 == 0 ? 0xFFFF9C50 : 0xFFFFC070);
        }
        pen.box(1.76F, top, 1.08F, 2.0F, top + 0.24F, 1.32F, Patch.PLAIN, 0xFFFF9C50);
        pen.box(1.82F, top + 0.06F, 1.07F, 1.94F, top + 0.18F, 1.33F, Patch.PLAIN, WHITE);
    }

    /** A painted fox's face with its ears. */
    private static void fox(Pen pen) {
        int paper = WHITE, paint = 0xFFE03030;
        pen.box(-0.17F, -0.12F, 0.0F, 0.17F, 0.18F, 0.06F, Patch.PLAIN, paper);
        pen.box(-0.1F, -0.2F, 0.0F, 0.1F, -0.12F, 0.06F, Patch.PLAIN, paper);
        pen.box(-0.06F, -0.14F, 0.06F, 0.06F, -0.02F, 0.13F, Patch.PLAIN, paper);
        pen.box(-0.025F, -0.05F, 0.125F, 0.025F, -0.015F, 0.145F, Patch.PLAIN, INK);
        for (float side : new float[] {-1.0F, 1.0F}) {
            pen.box(side * 0.09F - 0.045F, 0.03F, 0.055F, side * 0.09F + 0.045F, 0.06F, 0.072F, Patch.PLAIN, INK);
            pen.box(side * 0.1F - 0.05F, 0.065F, 0.055F, side * 0.1F + 0.05F, 0.085F, 0.07F, Patch.PLAIN, paint);
            pen.box(side * 0.13F - 0.03F, -0.06F, 0.055F, side * 0.13F + 0.03F, -0.04F, 0.07F, Patch.PLAIN, paint);
            pen.box(side * 0.12F - 0.05F, 0.18F, 0.0F, side * 0.12F + 0.05F, 0.3F, 0.05F, Patch.PLAIN, paper);
            pen.box(side * 0.12F - 0.025F, 0.18F, 0.045F, side * 0.12F + 0.025F, 0.26F, 0.06F, Patch.PLAIN, paint);
        }
        pen.box(-0.02F, 0.09F, 0.055F, 0.02F, 0.16F, 0.07F, Patch.PLAIN, paint);
    }
}
