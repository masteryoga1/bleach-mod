package io.github.masteryoga1.bleach.mixin;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads who threw a thing that lies about. {@link ItemEntity#getOwner} knows that one only while it is in the same world. */
@Mixin(ItemEntity.class)
public interface ItemEntityAccessor {
    @Nullable
    @Accessor("thrower")
    UUID bleach$getThrower();
}
