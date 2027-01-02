package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.block.SquadFlagBlock;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadMark;
import io.github.masteryoga1.bleach.squad.Squads;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.Level;

/** A squad's flag, to carry about and to put up. One with no mark yet becomes that of the squad of whoever has it. */
public final class SquadFlagItem extends StandingAndWallBlockItem {
    private final SquadFlagBlock.Size size;

    public SquadFlagItem(SquadFlagBlock standing, SquadFlagBlock hung, Properties properties) {
        super(standing, hung, properties, Direction.DOWN);
        size = standing.size();
    }

    public SquadFlagBlock.Size size() {
        return size;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof ServerPlayer player && !stack.has(ModComponents.SQUAD)) {
            Squad flies = Squads.flownBy(player);
            if (flies != null) {
                stack.set(ModComponents.SQUAD, new SquadMark(flies.owner(), flies.by()));
            }
        }
    }
}
