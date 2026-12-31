package io.github.masteryoga1.bleach.world;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Where Karakura Town stands in this world, saved with it: not yet known, here, or nowhere, as no land would hold it. */
public final class KarakuraMark extends SavedData {
    private static final String NAME = "bleach_karakura", CORNER = "Corner", NOWHERE = "Nowhere";
    private static final SavedData.Factory<KarakuraMark> FACTORY = new SavedData.Factory<>(KarakuraMark::new, KarakuraMark::load, null);
    /** Its north-west corner, at a chunk's, at the lowest block over its streets. */
    @Nullable
    private BlockPos corner;
    private boolean nowhere;

    static KarakuraMark get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** As saved. Public for tests. */
    public static KarakuraMark load(CompoundTag tag, HolderLookup.Provider registries) {
        KarakuraMark mark = new KarakuraMark();
        mark.corner = tag.contains(CORNER, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(CORNER)) : null;
        mark.nowhere = tag.getBoolean(NOWHERE);
        return mark;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (corner != null) {
            tag.putLong(CORNER, corner.asLong());
        }
        if (nowhere) {
            tag.putBoolean(NOWHERE, true);
        }
        return tag;
    }

    @Nullable
    public BlockPos corner() {
        return corner;
    }

    public boolean decided() {
        return corner != null || nowhere;
    }

    /** It stands with its corner here, or, with null, nowhere. Public for tests. */
    public void decide(@Nullable BlockPos corner) {
        this.corner = corner == null ? null : corner.immutable();
        this.nowhere = corner == null;
        setDirty();
    }
}
