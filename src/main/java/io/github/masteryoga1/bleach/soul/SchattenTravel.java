package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The ways into the Schatten Bereich, the Quincy's city in Seireitei's shadow, and out of it. A soul comes in by the gate
 * its bearing lies nearest, on that gate's avenue; the Gates of the Sun let it out again to where it came in, at any time
 * and for nothing.
 */
public final class SchattenTravel {
    private SchattenTravel() {
    }

    /** Sets this soul down in the Schatten Bereich, looking at the palace; whether it was moved. */
    public static boolean enter(ServerPlayer soul) {
        ServerLevel shadow = BleachWorlds.level(soul.server, BleachWorlds.SCHATTEN_BEREICH);
        if (shadow == null || soul.level() == shadow || Negacion.held(soul)) {
            return false;
        }
        Direction gate = SchattenPlan.gate(soul.getX(), soul.getZ());
        GlobalPos from = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        if (!TravelEvents.carry(soul, shadow, landing(soul, shadow, gate), gate.getOpposite().toYRot())) {
            return false;
        }
        soul.setData(SoulAttachments.TRAVEL, soul.getData(SoulAttachments.TRAVEL).withShadow(from));
        soul.sendSystemMessage(Component.translatable("message.bleach.schatten.arrived").withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** The first place on this gate's avenue, from the gate in, that will hold it; null if none does. */
    @Nullable
    private static Vec3 landing(ServerPlayer soul, ServerLevel shadow, Direction gate) {
        for (int i = 0; i < SchattenPlan.LANDINGS; i++) {
            Vec3 spot = SafeLanding.landingSpot(soul, shadow, SchattenPlan.landing(gate, i));
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    /** Lets this soul out of the shadow, to where it came in or, if that will not hold it, as a Garganta home. */
    public static boolean leave(ServerPlayer soul) {
        if (soul.level().dimension() != BleachWorlds.SCHATTEN_BEREICH) {
            return false;
        }
        Optional<GlobalPos> from = soul.getData(SoulAttachments.TRAVEL).shadow();
        ServerLevel back = from.map(at -> BleachWorlds.level(soul.server, at.dimension())).orElse(null);
        Vec3 spot = back == null || back == soul.level() ? null
                : SafeLanding.landingSpot(soul, back, Vec3.atBottomCenterOf(from.get().pos()));
        if (spot == null) {
            back = BleachWorlds.level(soul.server, Level.OVERWORLD);
            spot = back == null ? null : TravelEvents.gargantaHomeward(soul, back);
        }
        return back != null && TravelEvents.carry(soul, back, spot, soul.getYRot());
    }

    /** This soul's body is in the light of a Gate of the Sun: it is let out, or told once a second that it cannot be. */
    public static void step(ServerPlayer soul) {
        if (soul.level().dimension() == BleachWorlds.SCHATTEN_BEREICH && soul.isAlive() && !soul.isOnPortalCooldown() && !leave(soul)) {
            soul.setPortalCooldown(20);
            soul.displayClientMessage(Component.translatable("message.bleach.schatten.shut").withStyle(ChatFormatting.GRAY), true);
        }
    }
}
