package io.github.masteryoga1.bleach.story;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.material.MapColor;

/** The jars of dreams Mugi gives to whoever has been through a chapter, one for each and in their order: each in a ribbon of its own colour. Named in {@code tools/art/story.py} too. */
public enum DreamJar implements StringRepresentable {
    PINK(MapColor.COLOR_PINK, 0xFF9CCB),
    GREEN(MapColor.COLOR_LIGHT_GREEN, 0xA4F09C),
    BLUE(MapColor.COLOR_LIGHT_BLUE, 0x8CCBFF),
    GOLD(MapColor.GOLD, 0xFFDC7A),
    VIOLET(MapColor.COLOR_PURPLE, 0xC79CFF);

    private final MapColor map;
    private final int glow;

    DreamJar(MapColor map, int glow) {
        this.map = map;
        this.glow = glow;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String block() {
        return getSerializedName() + "_dream_jar";
    }

    public MapColor map() {
        return map;
    }

    /** The colour of what flies up out of it. */
    public int glow() {
        return glow;
    }
}
