package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.food.Meal;
import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import io.github.masteryoga1.bleach.registry.ModComponents;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Who has eaten of a hot pot, and whether it is extra yummy. */
public final class HotPotBlockEntity extends BlockEntity {
    /** How far off those who ate of it still share in its good when another comes to eat. */
    private static final double TOGETHER = 24.0;
    private final Set<UUID> guests = new LinkedHashSet<>();
    private boolean yummy;

    public HotPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOT_POT.get(), pos, state);
    }

    public boolean isYummy() {
        return yummy;
    }

    public boolean hasFed(Player guest) {
        return guests.contains(guest.getUUID());
    }

    /** This one eats of it: all who did, and are still about, get the more hearts the more they are. Returns all of these. */
    public List<ServerPlayer> feed(ServerPlayer guest, ServerLevel world) {
        guests.add(guest.getUUID());
        setChanged();
        List<ServerPlayer> about = new ArrayList<>();
        for (ServerPlayer each : world.players()) {
            if (guests.contains(each.getUUID()) && each.isAlive() && !each.isSpectator() && each.distanceToSqr(worldPosition.getCenter()) <= TOGETHER * TOGETHER) {
                about.add(each);
            }
        }
        for (ServerPlayer each : about) {
            // Who has eaten something else since then keeps the good of that.
            Meal now = Meal.of(each);
            if (each != guest && now != null && now != Meal.COMPANY) {
                continue;
            }
            Meal.COMPANY.give(each, Meal.ticks(yummy), Math.min(about.size(), Meal.MOST_COMPANY) - 1);
        }
        return about;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        yummy = input.getOrDefault(ModComponents.YUMMY, false);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (yummy) {
            components.set(ModComponents.YUMMY, true);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("yummy");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("yummy", yummy);
        UUIDUtil.CODEC.listOf().encodeStart(NbtOps.INSTANCE, List.copyOf(guests)).ifSuccess(list -> tag.put("guests", list));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        yummy = tag.getBoolean("yummy");
        guests.clear();
        UUIDUtil.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("guests")).ifSuccess(guests::addAll);
    }
}
