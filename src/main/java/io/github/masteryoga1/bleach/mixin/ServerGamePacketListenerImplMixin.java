package io.github.masteryoga1.bleach.mixin;

import io.github.masteryoga1.bleach.entity.SnowHill;
import io.github.masteryoga1.bleach.soul.ShakonmakuEvents;
import java.util.Set;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player's own moves, and its moves of what it steers, are judged against the Shakonmaku once the server has taken
 * them: from where it stood as the packet came in, on the server's thread, to where the server let it go.
 *
 * <p>And a fall is no flight. A server that does not allow flying throws out whoever hangs in the air for 80 ticks, and
 * vanilla means to count no tick in which the player sinks, as it counts none for a vehicle; but it sets that measure to 0
 * just before it reads it, so every long fall counts, and every Slow Falling of some 25 blocks. This mod sends souls down
 * slowly from far higher (out of the Dangai, onto the Royal Realm), and into worlds that a client on a slow line needs
 * longer than those 80 ticks to load. Nor is it one to stand or ride on the town's {@link SnowHill}, which is no block.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;
    @Shadow
    private boolean clientIsFloating;
    @Shadow
    private int aboveGroundTickCount;
    @Shadow
    private int tickCount;
    @Shadow
    private double vehicleLastGoodX;
    @Shadow
    private double vehicleLastGoodY;
    @Shadow
    private double vehicleLastGoodZ;
    @Shadow
    private boolean clientVehicleIsFloating;
    @Shadow
    private int aboveGroundVehicleTickCount;
    /** Where the player stood as its move packet came in; null between packets. */
    @Unique
    private Vec3 bleach$walkedFrom;
    /** How far the player had fallen as its move packet came in. */
    @Unique
    private float bleach$fallenBefore;
    /** Where the player was set down in the world it came into; null once its client has moved it from there. */
    @Unique
    private Vec3 bleach$arrivedAt;
    /** The tick it was set down there. */
    @Unique
    private int bleach$arrivedTick;
    /** What the player steered as its vehicle's packet came in; null between packets. */
    @Unique
    private Entity bleach$steered;
    /** Where that stood then. */
    @Unique
    private Vec3 bleach$steeredFrom;
    /** How far that had fallen then. */
    @Unique
    private float bleach$steeredFallen;
    /** A move down by more than this is a fall: vanilla's own measure for a vehicle, and the one it means for a player. */
    @Unique
    private static final double BLEACH$SINKS = 0.03125;
    /** The ticks a client is given to load the world it came into, as long as its own loading screen waits. */
    @Unique
    private static final int BLEACH$LOADING_TICKS = 600;

    /** NeoForge's own step after it moves a vehicle back: the player is set on it again, keeping where it looks. */
    @Shadow
    private void resyncPlayerWithVehicle(Entity vehicle) {
    }

    /** Notes where the player stands, and how far it has fallen, before the server takes its move. */
    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/"
                    + "Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void bleach$noteWalk(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        bleach$walkedFrom = player.position();
        bleach$fallenBefore = player.fallDistance;
    }

    /** Once the server has taken the move, or refused it, the membrane judges where it went. */
    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void bleach$judgeWalk(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        Vec3 from = bleach$walkedFrom;
        bleach$walkedFrom = null;
        if (from != null && ShakonmakuEvents.walked(player, from, bleach$fallenBefore)) {
            // The move vanilla took marked the soul as floating; set back, it is not, so the membrane never counts as flight.
            clientIsFloating = false;
            aboveGroundTickCount = 0;
        }
        if (from != null && (player.getY() - from.y < -BLEACH$SINKS || bleach$stillArriving() || SnowHill.bears(player))) {
            clientIsFloating = false;
        }
    }

    /**
     * Notes where a player is set down that joins or changes worlds. Its client answers at once, but moves only when it has
     * the land there, so until then it does not fall, and what it did in the world it left says nothing about this one.
     */
    @Inject(method = "teleport(DDDFFLjava/util/Set;)V", at = @At("RETURN"))
    private void bleach$noteArrival(double x, double y, double z, float yaw, float pitch, Set<RelativeMovement> relative,
            CallbackInfo ci) {
        if (player.isChangingDimension() || tickCount == 0) {
            bleach$arrivedAt = player.position();
            bleach$arrivedTick = tickCount;
            clientIsFloating = false;
        } else if (bleach$arrivedAt != null) {
            bleach$arrivedAt = player.position(); // Set down elsewhere before its client had the land there: it still waits for it.
            clientIsFloating = false;
        }
    }

    /** Whether the player's client has not moved it yet since it came into this world, and may still be loading it. */
    @Unique
    private boolean bleach$stillArriving() {
        if (bleach$arrivedAt != null && (!player.position().equals(bleach$arrivedAt)
                || tickCount - bleach$arrivedTick > BLEACH$LOADING_TICKS)) {
            bleach$arrivedAt = null;
        }
        return bleach$arrivedAt != null;
    }

    /** Notes what the player steers, where, and how far it has fallen, before the server takes its move. */
    @Inject(method = "handleMoveVehicle", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/"
                    + "Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void bleach$noteRide(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        bleach$steered = player.getRootVehicle();
        bleach$steeredFrom = bleach$steered.position();
        bleach$steeredFallen = bleach$steered.fallDistance;
    }

    /** Once the server has taken the vehicle's move, the membrane judges it, unless the player has left it since. */
    @Inject(method = "handleMoveVehicle", at = @At("RETURN"))
    private void bleach$judgeRide(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        Entity vehicle = bleach$steered;
        Vec3 from = bleach$steeredFrom;
        bleach$steered = null;
        bleach$steeredFrom = null;
        if (vehicle != null && vehicle != player && vehicle == player.getRootVehicle()
                && ShakonmakuEvents.rode(player, vehicle, from, bleach$steeredFallen)) {
            // As after NeoForge's own refusal: the rider is set on its mount again, the next move this tick is measured
            // from where the stack went back to, and the floating that move marked is forgotten.
            resyncPlayerWithVehicle(vehicle);
            vehicleLastGoodX = from.x;
            vehicleLastGoodY = from.y;
            vehicleLastGoodZ = from.z;
            clientVehicleIsFloating = false;
            aboveGroundVehicleTickCount = 0;
        }
        if (vehicle != null && SnowHill.bears(vehicle)) {
            clientVehicleIsFloating = false;
        }
    }
}
