package io.github.masteryoga1.bleach.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What sits on a player's shoulders, which vanilla lets nobody else set. */
@Mixin(Player.class)
public interface PlayerAccessor {
    @Invoker("setShoulderEntityLeft")
    void bleach$setShoulderEntityLeft(CompoundTag parrot);

    @Invoker("setShoulderEntityRight")
    void bleach$setShoulderEntityRight(CompoundTag parrot);
}
