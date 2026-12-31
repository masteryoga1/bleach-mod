package io.github.masteryoga1.bleach.world;

import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * What a stamp chose for one building of the Overworld's, saved with it: not yet asked, built, or given up; and the other
 * place it was moved to after its first was given up, if it was.
 */
public final class BuildMark extends SavedData {
    private static final String STATE = "State", TRIED = "Tried", SPOT = "Spot";
    private static final int UNDECIDED = 0, BUILT = 1, GIVEN_UP = 2;
    private static final SavedData.Factory<BuildMark> FACTORY = new SavedData.Factory<>(BuildMark::new, BuildMark::load, null);
    private int state = UNDECIDED;
    /** How many of the other places were passed over or taken so far. */
    private int tried;
    /** The other place it was moved to, or null while it is at its first. */
    @Nullable
    private ChunkPos spot;

    /** This world's mark saved under this name, made undecided on first asking. */
    static BuildMark get(ServerLevel overworld, String name) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, name);
    }

    /** The mark as saved; a value out of range is undecided. Public for tests. */
    public static BuildMark load(CompoundTag tag, HolderLookup.Provider registries) {
        BuildMark mark = new BuildMark();
        int saved = tag.getInt(STATE);
        mark.state = saved == BUILT || saved == GIVEN_UP ? saved : UNDECIDED;
        mark.tried = Math.max(0, tag.getInt(TRIED));
        mark.spot = tag.contains(SPOT, Tag.TAG_LONG) ? new ChunkPos(tag.getLong(SPOT)) : null;
        return mark;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(STATE, state);
        if (tried > 0) {
            tag.putInt(TRIED, tried);
        }
        if (spot != null) {
            tag.putLong(SPOT, spot.toLong());
        }
        return tag;
    }

    /** Whether the stamp has chosen, to build it or to give it up. */
    public boolean decided() {
        return state != UNDECIDED;
    }

    /** Whether the stamp built it, or found it standing whole. */
    public boolean built() {
        return state == BUILT;
    }

    /** Takes back a choice to give it up, so it is asked again; what was built stays built. Public for tests. */
    public void askAgain() {
        if (state == GIVEN_UP) {
            state = UNDECIDED;
            setDirty();
        }
    }

    /** Marks it built, or given up; the first choice stands. */
    void decide(boolean build) {
        if (!decided()) {
            state = build ? BUILT : GIVEN_UP;
            setDirty();
        }
    }

    /** Gives it up where it is to stand, as a stamp's refusal does; what was built stays built. Public for tests. */
    public void giveUp() {
        decide(false);
    }

    /** How many of the other places were passed over or taken so far. */
    int tried() {
        return tried;
    }

    /** The other place it was moved to, or null while it is at its first. Public for tests. */
    @Nullable
    public ChunkPos spot() {
        return spot;
    }

    /**
     * After it was given up: this many of the other places are dealt with, and it is moved to the last of them, where it is
     * asked again, or, with null, stays given up as none was left.
     */
    void move(int tried, @Nullable ChunkPos to) {
        if (state == GIVEN_UP) {
            this.tried = tried;
            if (to != null) {
                spot = to;
                state = UNDECIDED;
            }
            setDirty();
        }
    }
}
