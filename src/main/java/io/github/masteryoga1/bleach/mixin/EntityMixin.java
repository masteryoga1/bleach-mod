package io.github.masteryoga1.bleach.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.soul.Duel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Friends are allies, as on one of vanilla's teams, so that a sweeping blade beside them does not shove them about ({@link Friends}); and a step on a snow day sounds like one in snow. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyReturnValue(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
    private boolean bleach$friendsAreAllies(boolean allied, Entity other) {
        return (allied || (Object) this instanceof Player player && Friends.spares(player, other)) && !Duel.opposed((Entity) (Object) this, other);
    }

    /** It crunches where the town's snow lies, which is no block. */
    @WrapOperation(method = "playStepSound", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getSoundType(Lnet/minecraft/world/level/LevelReader;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/level/block/SoundType;"))
    private SoundType bleach$stepOnSnow(BlockState state, LevelReader level, BlockPos pos, Entity entity, Operation<SoundType> original) {
        return level instanceof Level here && SnowGround.lies(here, pos) ? SoundType.SNOW : original.call(state, level, pos, entity);
    }
}
