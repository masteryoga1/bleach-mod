package io.github.masteryoga1.bleach.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The harm of the last blow a creature took, which vanilla keeps to itself: while the blow still guards it, only more harms it. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float bleach$getLastHurt();

    @Accessor("lastHurt")
    void bleach$setLastHurt(float harm);

    /** Whether it wants to jump: for a player that rides, whether its jump key is down, which both sides know. */
    @Accessor("jumping")
    boolean bleach$wantsToJump();
}
