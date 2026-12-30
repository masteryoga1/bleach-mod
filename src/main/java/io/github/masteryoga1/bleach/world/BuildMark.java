package io.github.masteryoga1.bleach.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What a stamp chose for one building of the Overworld's, saved with it: not yet asked, built, or given up. */
public final class BuildMark extends SavedData {
    private static final String STATE = "State";
    private static final int UNDECIDED = 0, BUILT = 1, GIVEN_UP = 2;
    private static final SavedData.Factory<BuildMark> FACTORY = new SavedData.Factory<>(BuildMark::new, BuildMark::load, null);
    private int state = UNDECIDED;

    /** This world's mark saved under this name, made undecided on first asking. */
    static BuildMark get(ServerLevel overworld, String name) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, name);
    }

    /** The mark as saved; a value out of range is undecided. */
    private static BuildMark load(CompoundTag tag, HolderLookup.Provider registries) {
        BuildMark mark = new BuildMark();
        int saved = tag.getInt(STATE);
        mark.state = saved == BUILT || saved == GIVEN_UP ? saved : UNDECIDED;
        return mark;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(STATE, state);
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
}
