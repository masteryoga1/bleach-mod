package io.github.masteryoga1.bleach.snow;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What this world remembers of its snow days: since when it snows, and the day it last began to. A world of an older build has had none. */
public final class SnowMark extends SavedData {
    private static final String NAME = "bleach_snow", BEGAN = "Began", LAST = "Last";
    private static final SavedData.Factory<SnowMark> FACTORY = new SavedData.Factory<>(SnowMark::new, SnowMark::load, null);
    /** Never, for a time and for a day. */
    static final long NEVER = Long.MIN_VALUE;

    private long began = NEVER, last = NEVER;

    public static SnowMark get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** As saved. Public for tests. */
    public static SnowMark load(CompoundTag tag, HolderLookup.Provider registries) {
        SnowMark mark = new SnowMark();
        mark.began = tag.contains(BEGAN) ? tag.getLong(BEGAN) : NEVER;
        mark.last = tag.contains(LAST) ? tag.getLong(LAST) : NEVER;
        return mark;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (began != NEVER) {
            tag.putLong(BEGAN, began);
        }
        if (last != NEVER) {
            tag.putLong(LAST, last);
        }
        return tag;
    }

    public boolean on() {
        return began != NEVER;
    }

    /** The world's time at which it began to snow. */
    public long began() {
        return began;
    }

    /** The day on which it last began to. */
    public long last() {
        return last;
    }

    public void begin(long at, long day) {
        began = at;
        last = day;
        setDirty();
    }

    public void end() {
        began = NEVER;
        setDirty();
    }

    /** It never snowed. For tests. */
    public void forget() {
        began = last = NEVER;
        setDirty();
    }
}
