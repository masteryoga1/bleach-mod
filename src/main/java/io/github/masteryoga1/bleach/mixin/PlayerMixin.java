package io.github.masteryoga1.bleach.mixin;

import io.github.masteryoga1.bleach.entity.CajaNegacion;
import io.github.masteryoga1.bleach.entity.RideRay;
import io.github.masteryoga1.bleach.friends.Friends;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sneaking never lets a player out of a Caja Negación: it tears its own way out when its time comes. This is the
 * one place the server's sneak dismount is decided (Player.rideTick asks it, on the server only), so every other way
 * off a mount (logging out, death, another world, {@code /ride}) still frees a held player, and Negación's light,
 * which {@link CajaNegacion#locks} does not read, still lets its rider sneak out. Nor does it throw one off a sky ray in
 * the air, which it takes down ({@link RideRay#holdsOn}). And one team's players spare each other
 * ({@link Friends}).
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void bleach$shutInCaja(CallbackInfoReturnable<Boolean> cir) {
        if (CajaNegacion.locks((Player) (Object) this) || ((Player) (Object) this).getVehicle() instanceof RideRay ray && ray.holdsOn()) {
            cir.setReturnValue(false);
        }
    }

    /** Friends do each other no harm, by hand or by any art that asks whom it may strike. */
    @Inject(method = "canHarmPlayer", at = @At("HEAD"), cancellable = true)
    private void bleach$sparesFriends(Player other, CallbackInfoReturnable<Boolean> cir) {
        if (Friends.spares((Player) (Object) this, other)) {
            cir.setReturnValue(false);
        }
    }
}
