package io.github.masteryoga1.bleach.mixin;

import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.RukongaiEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every line the server puts on a player's action bar is noted, so the name of a place in Soul Society waits behind it. And two
 * who duel may harm each other, and nobody else, whatever the server and its teams say of players' fights ({@link Duel}).
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"))
    private void bleach$noteActionBar(Component message, boolean overlay, CallbackInfo ci) {
        if (overlay) {
            RukongaiEvents.actionBarShown((ServerPlayer) (Object) this);
        }
    }

    @Inject(method = "canHarmPlayer", at = @At("HEAD"), cancellable = true)
    private void bleach$duels(Player other, CallbackInfoReturnable<Boolean> cir) {
        Duel duel = Duel.of((ServerPlayer) (Object) this);
        if (duel != null || Duel.of(other) != null) {
            cir.setReturnValue(duel != null && duel.running() && Duel.opposed((ServerPlayer) (Object) this, other));
        }
    }
}
