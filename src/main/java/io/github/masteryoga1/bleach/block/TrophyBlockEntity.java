package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.trophy.WonBy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a trophy that stands somewhere remembers: who won it. */
public final class TrophyBlockEntity extends BlockEntity {
    private static final String WON_BY = "won_by";
    @Nullable
    private WonBy wonBy;

    public TrophyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TROPHY.get(), pos, state);
    }

    /** Null for one that nobody won, as from the creative menu. */
    @Nullable
    public WonBy wonBy() {
        return wonBy;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (wonBy != null) {
            tag.put(WON_BY, WonBy.CODEC.encodeStart(NbtOps.INSTANCE, wonBy).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        wonBy = WonBy.CODEC.parse(NbtOps.INSTANCE, tag.get(WON_BY)).result().orElse(null);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        wonBy = input.get(ModComponents.WON_BY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.WON_BY, wonBy);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(WON_BY);
    }

    /** Clients are told, so that picking the block in creative play gives the same trophy. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
