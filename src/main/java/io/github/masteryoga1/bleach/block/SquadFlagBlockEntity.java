package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.squad.SquadMark;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a flag that was put up remembers: whose squad's it is. */
public final class SquadFlagBlockEntity extends BlockEntity {
    private static final String MARK = "squad";
    @Nullable
    private SquadMark mark;

    public SquadFlagBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SQUAD_FLAG.get(), pos, state);
    }

    /** Null for one that no player put up. */
    @Nullable
    public SquadMark mark() {
        return mark;
    }

    public void mark(SquadMark mark) {
        this.mark = mark;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (mark != null) {
            tag.put(MARK, SquadMark.CODEC.encodeStart(NbtOps.INSTANCE, mark).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mark = SquadMark.CODEC.parse(NbtOps.INSTANCE, tag.get(MARK)).result().orElse(null);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        mark = input.get(ModComponents.SQUAD);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.SQUAD, mark);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(MARK);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
