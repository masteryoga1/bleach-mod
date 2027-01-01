package io.github.masteryoga1.bleach.festival;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What this world remembers of its festivals: since when one is on, the day of the last, and the day a poster calls for one. A world of an older build has had none. */
public final class FestivalMark extends SavedData {
    private static final String NAME = "bleach_festival", BEGAN = "Began", FORCED = "Forced", HELD = "Held", CALLED = "Called";
    private static final SavedData.Factory<FestivalMark> FACTORY = new SavedData.Factory<>(FestivalMark::new, FestivalMark::load, null);
    /** Never, for a time and for a day. */
    static final long NEVER = Long.MIN_VALUE;

    private long began = NEVER, held = NEVER, called = NEVER;
    /** The world's time at which the last one ended. Not saved. */
    private long ended = NEVER;
    private boolean forced;

    public static FestivalMark get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** As saved. Public for tests. */
    public static FestivalMark load(CompoundTag tag, HolderLookup.Provider registries) {
        FestivalMark mark = new FestivalMark();
        mark.began = tag.contains(BEGAN) ? tag.getLong(BEGAN) : NEVER;
        mark.held = tag.contains(HELD) ? tag.getLong(HELD) : NEVER;
        mark.called = tag.contains(CALLED) ? tag.getLong(CALLED) : NEVER;
        mark.forced = tag.getBoolean(FORCED);
        return mark;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (began != NEVER) {
            tag.putLong(BEGAN, began);
            tag.putBoolean(FORCED, forced);
        }
        if (held != NEVER) {
            tag.putLong(HELD, held);
        }
        if (called != NEVER) {
            tag.putLong(CALLED, called);
        }
        return tag;
    }

    public boolean on() {
        return began != NEVER;
    }

    /** The world's time at which the one that is on began. */
    public long began() {
        return began;
    }

    /** Whether it was begun by a command, and so goes on whatever the hour. */
    public boolean forced() {
        return forced;
    }

    /** The day the last one was on. */
    public long held() {
        return held;
    }

    public long called() {
        return called;
    }

    public void begin(long at, boolean forced) {
        began = at;
        this.forced = forced;
        setDirty();
    }

    /** Whether the last one ended so few ticks ago, by this time of the world. */
    public boolean endedWithin(long ticks, long now) {
        return ended != NEVER && now >= ended && now - ended < ticks;
    }

    public void end(long day, long now) {
        began = NEVER;
        ended = now;
        forced = false;
        held = day;
        setDirty();
    }

    public void call(long day) {
        called = day;
        setDirty();
    }

    /** None was ever held, called or begun. For tests. */
    public void forget() {
        began = held = called = ended = NEVER;
        forced = false;
        setDirty();
    }
}
