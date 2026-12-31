package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.HellGate;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.WahrweltPlan;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The ways into the Schatten Bereich, the Quincy's city in Seireitei's shadow, and out of it. A soul comes in by the gate
 * its bearing lies nearest, on that gate's avenue; the Gates of the Sun let it out again to where it came in, at any time
 * and for nothing.
 */
public final class SchattenTravel {
    /** The ticks one of the Wandenreich calls a shadow for with the Gate key held, and the ones it then lies open. */
    public static final int CALL_TICKS = 30, OPEN_TICKS = 200;
    /** No shadow opens where it is brighter than this, and how far before its caller one opens. */
    private static final int DARK = 7;
    private static final double AHEAD = 2.2;

    private SchattenTravel() {
    }

    // ---- The shadow ----

    /** Whether a shadow in this world leads into the city: in the Human World, Soul Society and Hueco Mundo. */
    public static boolean opensFrom(ResourceKey<Level> world) {
        return world == Level.OVERWORLD || world == BleachWorlds.SOUL_SOCIETY || world == BleachWorlds.HUECO_MUNDO;
    }

    /** The Gate key goes down for one who passes for one of the Wandenreich: the call begins, or why not is told. */
    @Nullable
    static TravelLogic.Refusal press(Player player, SoulData data, ServerLevel level, long now) {
        TravelLogic.Refusal refusal = mayOpen(player, level);
        if (refusal == null) {
            data.senkaimonOpensAt = now + CALL_TICKS;
            player.swing(InteractionHand.MAIN_HAND, true);
            tell(player, "calling");
        }
        return refusal;
    }

    /** Opens a pool of shadow before this player, or at its feet, that leads into the city, or out of it from there; or why not, told. */
    @Nullable
    public static TravelLogic.Refusal open(Player player, ServerLevel level) {
        TravelLogic.Refusal refusal = mayOpen(player, level);
        if (refusal != null) {
            return refusal;
        }
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(AHEAD));
        boolean ground = false;
        for (Vec3 place : new Vec3[] {ahead, player.position()}) {
            Vec3 at = HellGate.walkable(level, place);
            ground |= at != null;
            if (at != null && level.getMaxLocalRawBrightness(BlockPos.containing(at)) <= DARK && ShadowPool.open(level, at, OPEN_TICKS) != null) {
                return null;
            }
        }
        tell(player, ground ? "lit" : "no_ground");
        return TravelLogic.Refusal.NO_SHADOW;
    }

    @Nullable
    private static TravelLogic.Refusal mayOpen(Player player, ServerLevel level) {
        if (!player.isAlive() || player.isSpectator()) {
            return TravelLogic.Refusal.UNABLE;
        }
        if (Negacion.held(player)) {
            Negacion.refused(player);
            return TravelLogic.Refusal.HELD;
        }
        if (stuck(player)) {
            return TravelLogic.Refusal.BOUND;
        }
        if (!opensFrom(level.dimension()) && level.dimension() != BleachWorlds.SCHATTEN_BEREICH) {
            tell(player, "wrong_world");
            return TravelLogic.Refusal.WRONG_WORLD;
        }
        if (ShadowPool.near(level, player.position())) {
            tell(player, "stands");
            return TravelLogic.Refusal.CROWDED;
        }
        return null;
    }

    /** Whether a bind, or a gigai, which lets no art through, keeps this soul from any shadow; if so it is told. */
    static boolean stuck(Player player) {
        if (BakudoEffect.bound(player) || BakudoEffect.held(player)) {
            player.displayClientMessage(Component.translatable("message.bleach.bakudo.bound").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        return SoulForm.gigaiShuts(player);
    }

    /**
     * This soul has sunk in a pool of shadow: it comes into the city, or out of it from there, or, in the one before the
     * emperor's empty throne, after him; whether it did, else told why not.
     */
    public static boolean sink(ServerPlayer soul, boolean onward) {
        if (!SoulLogic.seesSpirits(soul)) {
            tell(soul, "only_shadow");
        } else if (stuck(soul)) {
            return false;
        } else if (Negacion.held(soul)) {
            Negacion.refused(soul);
        } else if (VisoredLogic.takenOver(SoulLogic.get(soul))) {
            soul.displayClientMessage(Component.translatable("message.bleach.visored.takeover.sealed").withStyle(ChatFormatting.GRAY), true);
        } else if (onward && !WahrweltTravel.mayFollow(soul)) {
            WahrweltTravel.tell(soul, "guarded");
        } else if (onward ? WahrweltTravel.enter(soul) : soul.level().dimension() == BleachWorlds.SCHATTEN_BEREICH ? leave(soul) : enter(soul)) {
            return true;
        } else {
            tell(soul, "refused");
        }
        return false;
    }

    /** Has the land made that a pool of shadow here leads to; one in the city itself leads out to land seen before. */
    public static void makeAhead(ServerLevel level, Vec3 pool, boolean onward) {
        if (onward) {
            TravelEvents.makeAhead(BleachWorlds.level(level.getServer(), BleachWorlds.WAHRWELT), WahrweltPlan.LANDING);
        } else if (level.dimension() != BleachWorlds.SCHATTEN_BEREICH) {
            TravelEvents.makeAhead(BleachWorlds.level(level.getServer(), BleachWorlds.SCHATTEN_BEREICH),
                    SchattenPlan.landing(SchattenPlan.gate(pool.x, pool.z), 0));
        }
    }

    public static void tell(Player soul, String line) {
        soul.displayClientMessage(Component.translatable("message.bleach.schatten." + line).withStyle(ChatFormatting.GRAY), true);
    }

    // ---- In and out ----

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
        return soul.level().dimension() == BleachWorlds.SCHATTEN_BEREICH
                && TravelEvents.letBack(soul, soul.getData(SoulAttachments.TRAVEL).shadow());
    }

    /** This soul's body is in the light of a Gate of the Sun: it is let out, or told once a second that it cannot be. */
    public static void step(ServerPlayer soul) {
        boolean beyond = soul.level().dimension() == BleachWorlds.WAHRWELT;
        if ((beyond || soul.level().dimension() == BleachWorlds.SCHATTEN_BEREICH) && soul.isAlive() && !MenosBody.onPortalCooldown(soul)
                && !(beyond ? WahrweltTravel.leave(soul) : leave(soul))) {
            soul.setPortalCooldown(20);
            tell(soul, "shut");
        }
    }
}
