package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import io.github.masteryoga1.bleach.camera.Picture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.server.packs.resources.ResourceManager;

/** A picture a camera took, as something to draw with: always drawn smoothly, from near and from afar, whatever draws it. Made and used on the render thread. */
final class PictureTexture extends AbstractTexture {
    /** How many times it is halved, for where it is seen small. */
    private static final int SMALLER = 3;

    PictureTexture(Picture picture) {
        NativeImage image = new NativeImage(picture.width(), picture.height(), false);
        for (int y = 0; y < picture.height(); y++) {
            for (int x = 0; x < picture.width(); x++) {
                int point = picture.points()[y * picture.width() + x];
                image.setPixelRGBA(x, y, 0xFF000000 | (point & 0xFF) << 16 | point & 0xFF00 | point >> 16 & 0xFF);
            }
        }
        TextureUtil.prepareImage(getId(), SMALLER, picture.width(), picture.height());
        NativeImage[] sizes = MipmapGenerator.generateMipLevels(new NativeImage[] {image}, SMALLER);
        bind();
        for (int size = 0; size < sizes.length; size++) {
            // What is uploaded is not needed here any more.
            sizes[size].upload(size, 0, 0, 0, 0, sizes[size].getWidth(), sizes[size].getHeight(), true, true, true, true);
        }
        setFilter(true, true);
    }

    @Override
    public void load(ResourceManager manager) {
    }

    /** What draws in the world asks for hard points, as the game's own pictures have; this one has none. */
    @Override
    public void setFilter(boolean blur, boolean mipmap) {
        super.setFilter(true, true);
    }

    @Override
    public void close() {
        releaseId();
    }
}
