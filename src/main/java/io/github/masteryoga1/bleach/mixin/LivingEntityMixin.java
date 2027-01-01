package io.github.masteryoga1.bleach.mixin;

import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.HollowMutations;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.Sakasama;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Hollow's hide bears no armour. Asked where an item goes, a Hollow player under survival's rules
 * answers "in the hand" for any armour it refuses (see {@link HollowPlayerLogic#refusesArmour}), so
 * every path that asks the entity agrees: the armour slots, shift-clicks, right-click wearing and
 * dispensers. Runs on both sides, so the inventory screen agrees with the server.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    // At RETURN, so NeoForge's early return of the stack's own slot is caught too. Player does not override it.
    @Inject(method = "getEquipmentSlotForItem", at = @At("RETURN"), cancellable = true)
    private void bleach$hollowsWearNoArmour(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> cir) {
        if (HollowPlayerLogic.refusesArmour((LivingEntity) (Object) this, stack, cir.getReturnValue())) {
            cir.setReturnValue(EquipmentSlot.MAINHAND);
        }
    }

    // A Hollow with a spider's legs climbs any wall as if it bore a ladder. Both sides: the client moves its own player.
    @Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
    private void bleach$spiderLegsClimb(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (LivingEntity) (Object) this instanceof Player player && HollowMutations.climbs(player)) {
            cir.setReturnValue(true);
        }
    }

    // Those who race go through each other. Both sides: the client shoves its own player.
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void bleach$racersDoNotShove(CallbackInfoReturnable<Boolean> cir) {
        if ((LivingEntity) (Object) this instanceof Player player && Race.isThere(player)) {
            cir.setReturnValue(false);
        }
    }

    // A leg Zommari has taken: a client whose key is held sprints anew each tick, after the effect's own tick stopped it.
    @Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
    private void bleach$takenLegsDoNotSprint(boolean sprinting, CallbackInfo ci) {
        if (sprinting && ((LivingEntity) (Object) this).hasEffect(ModEffects.AMOR_LEG)) {
            ci.cancel();
        }
    }

    // In Sakanade's inverted world a creature goes the other way than it means to.
    @ModifyArg(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;travel(Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 bleach$invertedSteps(Vec3 way) {
        return Sakasama.steps((LivingEntity) (Object) this, way);
    }
}
