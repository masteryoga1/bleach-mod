package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** What is in a fridge. It makes ice as well: of a bucket of water in it, one block at a time, and the bucket stays full. */
public final class FridgeBlockEntity extends RandomizableContainerBlockEntity {
    private static final int SIZE = 27;
    /** How long a block of ice takes. */
    public static final int FREEZES = 600;
    /** How far off a stove's cook reaches into it, in blocks across and up or down. */
    public static final int NEAR = 6, NEAR_UP = 3;
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            turn(level, pos, true, SoundEvents.IRON_TRAPDOOR_OPEN);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            turn(level, pos, false, SoundEvents.IRON_TRAPDOOR_CLOSE);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == FridgeBlockEntity.this;
        }
    };
    private int freezing;

    public FridgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FRIDGE.get(), pos, state);
    }

    /** Both halves' doors. */
    private static void turn(Level level, BlockPos pos, boolean open, SoundEvent sound) {
        for (BlockPos half : List.of(pos, pos.above())) {
            BlockState state = level.getBlockState(half);
            if (state.getBlock() instanceof FridgeBlock) {
                level.setBlock(half, state.setValue(FridgeBlock.OPEN, open), Block.UPDATE_ALL);
            }
        }
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.4F, 1.4F);
    }

    /** All fridges whose things a cook at this stove can use. */
    public static List<FridgeBlockEntity> near(ServerLevel level, BlockPos stove) {
        List<FridgeBlockEntity> near = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(stove.getX() - NEAR); x <= SectionPos.blockToSectionCoord(stove.getX() + NEAR); x++) {
            for (int z = SectionPos.blockToSectionCoord(stove.getZ() - NEAR); z <= SectionPos.blockToSectionCoord(stove.getZ() + NEAR); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().forEach((pos, each) -> {
                        if (each instanceof FridgeBlockEntity fridge && Math.abs(pos.getX() - stove.getX()) <= NEAR && Math.abs(pos.getZ() - stove.getZ()) <= NEAR && Math.abs(pos.getY() - stove.getY()) <= NEAR_UP) {
                            near.add(fridge);
                        }
                    });
                }
            }
        }
        return near;
    }

    /** The very stacks in it. */
    public List<ItemStack> stacks() {
        unpackLootTable(null);
        return items;
    }

    /** A comparator at the upper half hears of it too. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null) {
            level.updateNeighbourForOutputSignal(worldPosition.above(), getBlockState().getBlock());
        }
    }

    void tick() {
        if (++freezing >= FREEZES) {
            freezing = 0;
            if (items.stream().anyMatch(stack -> stack.is(Items.WATER_BUCKET))) {
                freeze();
            }
        }
    }

    private void freeze() {
        ItemStack ice = new ItemStack(Items.ICE);
        for (ItemStack stack : items) {
            if (ItemStack.isSameItemSameComponents(stack, ice) && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                setChanged();
                return;
            }
        }
        for (int i = 0; i < SIZE; i++) {
            if (items.get(i).isEmpty()) {
                setItem(i, ice);
                return;
            }
        }
    }

    @Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.decrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    void recheckOpen() {
        if (!remove) {
            openers.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> with) {
        items = with;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.bleach.fridge");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }
}
