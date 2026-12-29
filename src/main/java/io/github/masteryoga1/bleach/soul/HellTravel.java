package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HellGate;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.Hell;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The ways into Hell and out of it. A soul goes in by the open Gate of Hell or a command, and owes a toll from then on:
 * so many sinners felled there ({@code [hell] toll}). Once it is paid the Gate key, held, raises the Gate before it, which
 * lets it out where it went in ({@link TravelRecord.Descent}). Dying there is the other way out.
 */
public final class HellTravel {
    /** How long the key is held before the Gate begins to rise. */
    public static final int CALL_TICKS = 30;

    private HellTravel() {
    }

    // ---- In and out ----

    /** Sets this soul down in Hell, at its own x and z or as near as it can stand, its toll owed; whether it was moved. */
    public static boolean enter(ServerPlayer soul) {
        ServerLevel hell = BleachWorlds.level(soul.server, BleachWorlds.HELL);
        if (hell == null || soul.level() == hell || Negacion.held(soul)) {
            return false;
        }
        GlobalPos from = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        if (!move(soul, hell, Hell.landing(soul, hell, soul.getX(), soul.getZ()))) {
            return false;
        }
        int toll = BleachConfig.get(BleachConfig.HELL_TOLL);
        remember(soul, new TravelRecord.Descent(from, toll));
        Component key = Component.keybind("key.bleach.gate");
        soul.sendSystemMessage((toll > 0 ? Component.translatable("message.bleach.hell.arrived", toll, key)
                : Component.translatable("message.bleach.hell.arrived_free", key)).withStyle(ChatFormatting.RED));
        return true;
    }

    /** Lets this soul out of Hell, to where it went in or, if that will not hold it, as a Garganta home; whether it was. */
    public static boolean leave(ServerPlayer soul) {
        if (soul.level().dimension() != BleachWorlds.HELL) {
            return false;
        }
        Optional<GlobalPos> from = soul.getData(SoulAttachments.TRAVEL).descent().map(TravelRecord.Descent::from);
        ServerLevel back = from.map(at -> BleachWorlds.level(soul.server, at.dimension())).orElse(null);
        Vec3 spot = back == null || back == soul.level() ? null
                : SafeLanding.landingSpot(soul, back, Vec3.atBottomCenterOf(from.get().pos()));
        if (spot == null) {
            back = BleachWorlds.level(soul.server, Level.OVERWORLD);
            spot = back == null ? null : TravelEvents.gargantaHomeward(soul, back);
        }
        return back != null && move(soul, back, spot);
    }

    private static boolean move(ServerPlayer soul, ServerLevel to, @Nullable Vec3 spot) {
        if (spot == null || !soul.isAlive()) {
            return false;
        }
        GlobalPos left = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        soul.stopRiding();
        soul.ejectPassengers();
        soul.teleportTo(to, spot.x, spot.y, spot.z, Set.of(), soul.getYRot(), soul.getXRot());
        // Another mod may refuse the change of world.
        if (soul.level() != to) {
            return false;
        }
        soul.resetFallDistance();
        TravelEvents.arrived(soul, left);
        return true;
    }

    // ---- The toll ----

    private static void remember(Player soul, TravelRecord.Descent descent) {
        soul.setData(SoulAttachments.TRAVEL, soul.getData(SoulAttachments.TRAVEL).withDescent(descent));
    }

    /** How many sinners this soul has still to fell before the Gate lets it out; none in creative, or where none come. */
    public static int toll(Player soul) {
        boolean free = soul.isCreative() || soul.level().getDifficulty() == Difficulty.PEACEFUL
                || BleachConfig.get(BleachConfig.TOGABITO_NEAR) == 0;
        return free ? 0 : soul.getData(SoulAttachments.TRAVEL).descent().map(TravelRecord.Descent::toll).orElse(0);
    }

    /** Counts a sinner felled in Hell off what its slayer owes, as so many, and tells it what is left. */
    static void pay(Player soul, int worth) {
        TravelRecord.Descent descent = soul.getData(SoulAttachments.TRAVEL).descent().orElse(null);
        if (soul.level().dimension() == BleachWorlds.HELL && descent != null && descent.toll() > 0) {
            remember(soul, new TravelRecord.Descent(descent.from(), Math.max(0, descent.toll() - worth)));
            tellToll(soul);
        }
    }

    /** Tells it how many it still owes, or that the Gate will hear it. */
    public static void tellToll(Player soul) {
        int toll = toll(soul);
        soul.displayClientMessage((toll > 0 ? Component.translatable("message.bleach.hell.toll", toll)
                : Component.translatable("message.bleach.hell.paid", Component.keybind("key.bleach.gate")))
                .withStyle(toll > 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD), true);
    }

    static void tell(Player soul, String line) {
        soul.displayClientMessage(Component.translatable("message.bleach.hell." + line).withStyle(ChatFormatting.GRAY), true);
    }

    // ---- The key, in Hell ----

    /** The Gate key goes down in Hell: the call begins, or why not is told. Any soul can call. */
    @Nullable
    static TravelLogic.Refusal press(Player player, SoulData data, ServerLevel hell, long now) {
        TravelLogic.Refusal refusal = mayCall(player, hell);
        if (refusal != null) {
            return refusal;
        }
        data.senkaimonOpensAt = now + CALL_TICKS;
        player.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(player, ModSounds.TOGABITO_WINDS.get(), SoundSource.PLAYERS, 0.8F, 0.6F, false);
        tell(player, "calling");
        return null;
    }

    /** The call done: the Gate rises before the one who called, if it still may. */
    @Nullable
    static TravelLogic.Refusal call(Player player, ServerLevel hell) {
        TravelLogic.Refusal refusal = mayCall(player, hell);
        if (refusal == null && HellGate.raise(hell, player) == null) {
            tell(player, "no_ground");
            return TravelLogic.Refusal.UNABLE;
        }
        return refusal;
    }

    @Nullable
    private static TravelLogic.Refusal mayCall(Player player, ServerLevel hell) {
        if (!player.isAlive() || player.isSpectator()) {
            return TravelLogic.Refusal.UNABLE;
        }
        if (Negacion.held(player)) {
            Negacion.refused(player);
            return TravelLogic.Refusal.HELD;
        }
        if (toll(player) > 0) {
            tellToll(player);
            return TravelLogic.Refusal.TOLL;
        }
        if (HellGate.near(hell, player)) {
            tell(player, "stands");
            return TravelLogic.Refusal.CROWDED;
        }
        return null;
    }

    /** Lets a soul whose toll is paid out by the Gate it stepped into: for the Gate alone, as a command earns nothing. */
    public static void through(ServerPlayer soul) {
        if (leave(soul)) {
            Milestones.grant(soul, Milestones.HELL_LEFT);
        }
    }
}
