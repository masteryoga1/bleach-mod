package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.HollowMutation;
import io.github.masteryoga1.bleach.soul.HollowMutations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Gliding on a Bat Hollow's wings: while jump is held in the air, the player's own fall is slowed to a sink, and going
 * forwards carries it along. The client moves its own player, so it is done here; the server only spares the landing
 * (see {@link HollowMutations}).
 */
public final class HollowGlide {
    /** What each tick adds along the way it faces: with the air's drag, it comes to about nine blocks a second. */
    private static final double PUSH = 0.022;

    private HollowGlide() {
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(HollowGlide::onPlayerTick);
    }

    /** Whether this player's body is in the air and free to glide, its wings out. Any player's, for drawing it too. */
    public static boolean aloft(Player player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.isPassenger()
                && !player.isFallFlying() && !player.getAbilities().flying && HollowMutations.out(player, HollowMutation.WINGS);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !player.input.jumping || !aloft(player)
                || player.onClimbable() || BakudoEffect.held(player)) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        double sink = -BleachConfig.get(BleachConfig.WINGS_SINK);
        if (motion.y > sink) {
            return;
        }
        Vec3 way = player.input.forwardImpulse > 0.0F ? Vec3.directionFromRotation(0.0F, player.getYRot()).scale(PUSH)
                : Vec3.ZERO;
        player.setDeltaMovement(motion.x + way.x, sink, motion.z + way.z);
    }
}
