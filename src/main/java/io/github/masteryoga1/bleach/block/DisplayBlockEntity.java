package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The things on a {@link DisplayBlock}, one to a place. Clients are told of each change, as they draw them. */
public final class DisplayBlockEntity extends BlockEntity implements Clearable {
    /** What nobody sees of a thing from outside: what is in it, or written in it. */
    private static final List<DataComponentType<?>> UNSEEN = List.of(DataComponents.CONTAINER, DataComponents.BUNDLE_CONTENTS, DataComponents.WRITTEN_BOOK_CONTENT,
            DataComponents.WRITABLE_BOOK_CONTENT, DataComponents.BLOCK_ENTITY_DATA, DataComponents.ENTITY_DATA);
    private final NonNullList<ItemStack> items;

    public DisplayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISPLAY.get(), pos, state);
        items = NonNullList.withSize(((DisplayBlock) state.getBlock()).spots().size(), ItemStack.EMPTY);
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    /** This place if it is free (or, if not free is asked for, taken), else the first that is, else -1. */
    int near(int spot, boolean free) {
        if (items.get(spot).isEmpty() == free) {
            return spot;
        }
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty() == free) {
                return i;
            }
        }
        return -1;
    }

    /** Puts this in a place and gives back what was there. */
    ItemStack set(int spot, ItemStack stack) {
        ItemStack before = items.set(spot, stack);
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return before;
    }

    /** Commands empty it before they take it away, or a clone that moves it would leave its things behind as well. */
    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    /** The things as they look: a chest's worth of full books would be more than a chunk's packet may hold, and throw the client out. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        NonNullList<ItemStack> seen = NonNullList.withSize(items.size(), ItemStack.EMPTY);
        for (int i = 0; i < seen.size(); i++) {
            if (!items.get(i).isEmpty()) {
                ItemStack stack = items.get(i).copy();
                UNSEEN.forEach(stack::remove);
                seen.set(i, stack);
            }
        }
        return ContainerHelper.saveAllItems(new CompoundTag(), seen, registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
