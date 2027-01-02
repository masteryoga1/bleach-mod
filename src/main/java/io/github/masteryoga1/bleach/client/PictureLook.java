package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.camera.Picture;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** How a picture's colours can be changed before it is kept. Its words are {@code screen.bleach.picture.look.<name>}. */
enum PictureLook {
    PLAIN, SUNNY, OLD, GREY, DREAM, HOLLOW;

    Component title() {
        return Component.translatable("screen.bleach.picture.look." + name().toLowerCase(Locale.ROOT));
    }

    /** The same picture in these colours. */
    Picture on(Picture picture) {
        if (this == PLAIN) {
            return picture;
        }
        int wide = picture.width(), high = picture.height();
        int[] points = new int[picture.points().length];
        for (int y = 0; y < high; y++) {
            for (int x = 0; x < wide; x++) {
                int point = picture.points()[y * wide + x];
                float r = (point >> 16 & 0xFF) / 255.0F, g = (point >> 8 & 0xFF) / 255.0F, b = (point & 0xFF) / 255.0F, grey = 0.3F * r + 0.59F * g + 0.11F * b;
                // How far from the middle, 0 there and 1 in the corners.
                float off = Mth.square(2.0F * x / wide - 1.0F) / 2.0F + Mth.square(2.0F * y / high - 1.0F) / 2.0F;
                points[y * wide + x] = switch (this) {
                    case PLAIN -> point;
                    case SUNNY -> colour(strong(r, grey) * 1.12F + 0.03F, strong(g, grey) * 1.04F + 0.01F, strong(b, grey) * 0.86F);
                    case OLD -> shaded(off, 0.45F, grey * 1.05F + 0.11F, grey * 0.9F + 0.06F, grey * 0.68F + 0.02F);
                    case GREY -> shaded(off, 0.2F, sharp(grey), sharp(grey), sharp(grey));
                    case DREAM -> colour(r * 0.75F + 0.27F - 0.1F * off, g * 0.7F + 0.16F - 0.1F * off, b * 0.78F + 0.3F);
                    // The world as a Hollow might see it: all dark and violet, with what is red still red, and what is bright like bone.
                    case HOLLOW -> {
                        float red = Mth.clamp((r - Math.max(g, b)) * 2.5F, 0.0F, 1.0F), bone = sharp(sharp(grey));
                        yield shaded(off, 0.7F, Mth.lerp(red, bone * 0.95F + 0.06F, 0.25F + r), bone * 0.92F * (1.0F - red), Mth.lerp(red, bone * 0.85F + 0.12F, 0.05F));
                    }
                };
            }
        }
        return new Picture(picture.tall(), points);
    }

    /** More of a colour than it was. */
    private static float strong(float part, float grey) {
        return grey + (part - grey) * 1.25F;
    }

    /** Light things lighter and dark ones darker. */
    private static float sharp(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static int shaded(float off, float much, float r, float g, float b) {
        float light = 1.0F - much * off;
        return colour(r * light, g * light, b * light);
    }

    private static int colour(float r, float g, float b) {
        return part(r) << 16 | part(g) << 8 | part(b);
    }

    private static int part(float value) {
        return Mth.clamp(Math.round(value * 255.0F), 0, 255);
    }
}
