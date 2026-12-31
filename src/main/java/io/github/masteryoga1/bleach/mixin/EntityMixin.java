package io.github.masteryoga1.bleach.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.soul.Duel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Friends are allies, as on one of vanilla's teams, so that a sweeping blade beside them does not shove them about ({@link Friends}). */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyReturnValue(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
    private boolean bleach$friendsAreAllies(boolean allied, Entity other) {
        return (allied || (Object) this instanceof Player player && Friends.spares(player, other)) && !Duel.opposed((Entity) (Object) this, other);
    }
}
