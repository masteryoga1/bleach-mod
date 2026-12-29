package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Tenchuren;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The ways about the Soul King Palace, and out of it: the daises that throw a soul from island to island in a Tenchūren,
 * the one that lets it down to where it came up from, and the long fall off the edge, which ends in Seireitei.
 */
public final class ReiokyuTravel {
    /** How high over the line between two daises a soul is thrown. */
    public static final double LIFT = 30.0;
    /** How far out over the edge, and how far down, the pillar goes that lets a soul down. */
    private static final int DOWN_OUT = 34, DOWN_UNDER = 44;
    /** How high over Seireitei a soul that fell off the palace comes out of the clouds, and how long it falls softly. */
    private static final double FALL_FROM = 110.0;
    private static final int SOFT_TICKS = 700;

    private ReiokyuTravel() {
    }

    // ---- In and out ----

    /** Sets this soul down on the front approach of the palace, looking at the great stair; whether it was moved. */
    public static boolean enter(ServerPlayer soul) {
        ServerLevel palace = BleachWorlds.level(soul.server, BleachWorlds.REIOKYU);
        if (palace == null || soul.level() == palace || Negacion.held(soul)) {
            return false;
        }
        GlobalPos from = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        if (!TravelEvents.carry(soul, palace, SafeLanding.landingSpot(soul, palace, ReiokyuPlan.LANDING), 180.0F)) {
            return false;
        }
        soul.setData(SoulAttachments.TRAVEL, soul.getData(SoulAttachments.TRAVEL).withPalace(from));
        soul.sendSystemMessage(Component.translatable("message.bleach.reiokyu.arrived").withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** Lets this soul down out of the palace, to where it came up from or, if that will not hold it, as a Garganta home. */
    public static boolean leave(ServerPlayer soul) {
        if (soul.level().dimension() != BleachWorlds.REIOKYU) {
            return false;
        }
        Optional<GlobalPos> from = soul.getData(SoulAttachments.TRAVEL).palace();
        ServerLevel back = from.map(at -> BleachWorlds.level(soul.server, at.dimension())).orElse(null);
        Vec3 spot = back == null || back == soul.level() ? null
                : SafeLanding.landingSpot(soul, back, Vec3.atBottomCenterOf(from.get().pos()));
        if (spot == null) {
            back = BleachWorlds.level(soul.server, Level.OVERWORLD);
            spot = back == null ? null : TravelEvents.gargantaHomeward(soul, back);
        }
        return back != null && TravelEvents.carry(soul, back, spot, soul.getYRot());
    }

    /** This soul fell off the palace: it comes out of the clouds high over Seireitei, and falls softly from there. */
    public static boolean fall(ServerPlayer soul) {
        ServerLevel below = BleachWorlds.level(soul.server, BleachWorlds.SOUL_SOCIETY);
        if (below == null) {
            return leave(soul);
        }
        Vec3 at = TravelLogic.COURT.add(0.0, FALL_FROM, 0.0);
        below.getChunk(BlockPos.containing(at));
        if (!TravelEvents.carry(soul, below, at, soul.getYRot())) {
            return false;
        }
        soul.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_TICKS, 0, true, false, true));
        tell(soul, Component.translatable("message.bleach.reiokyu.fell"));
        return true;
    }

    // ---- The daises ----

    /** Each tick of a soul in the palace: whether it fell, and what the dais under it, if any, does. */
    static void tick(ServerPlayer soul) {
        if (!soul.isAlive() || soul.isSpectator()) {
            return;
        }
        if (soul.getY() < ReiokyuPlan.FALL_Y && !soul.getAbilities().flying && !soul.isPassenger()) {
            fall(soul);
            return;
        }
        ReiokyuPlan.Dais dais = soul.onGround() && !soul.isPassenger() ? ReiokyuPlan.dais(soul.blockPosition().below()) : null;
        if (dais == null) {
            return;
        }
        if (soul.isShiftKeyDown()) {
            // One that sneaks as it is set down has to let go first.
            if (soul.isOnPortalCooldown()) {
                soul.setPortalCooldown(5);
            } else {
                launch(soul, dais.block());
            }
        } else if (soul.tickCount % 20 == 0) {
            tell(soul, dais.to() == null ? Component.translatable("message.bleach.reiokyu.sneak_down")
                    : Component.translatable("message.bleach.reiokyu.sneak", dais.to().title()));
        }
    }

    /** Throws this soul from the dais whose block this is; whether it is on its way. */
    public static boolean launch(ServerPlayer soul, BlockPos block) {
        ReiokyuPlan.Dais dais = soul.level().dimension() == BleachWorlds.REIOKYU ? ReiokyuPlan.dais(block) : null;
        if (dais == null) {
            tell(soul, Component.translatable("message.bleach.reiokyu.nowhere"));
            return false;
        }
        if (!soul.isAlive() || soul.isSpectator() || soul.isPassenger() || Negacion.held(soul)) {
            return false;
        }
        if (BakudoEffect.bound(soul) || BakudoEffect.held(soul)) {
            tell(soul, Component.translatable("message.bleach.bakudo.bound"));
            return false;
        }
        return Tenchuren.launch(soul, dais.stand(), goal(dais), LIFT,
                dais.to() == null ? ReiokyuTravel::down : there -> arrived(there, dais.to())) != null;
    }

    /** Where a soul thrown from this dais is set down: on the other, or, on the way down, out in the sky, to be taken on from there. */
    public static Vec3 goal(ReiokyuPlan.Dais dais) {
        return dais.to() == null ? dais.stand().add(0.0, -DOWN_UNDER, DOWN_OUT) : dais.other().stand();
    }

    private static void arrived(ServerPlayer soul, ReiokyuPlan.Island island) {
        soul.displayClientMessage(island.title().withStyle(ChatFormatting.GOLD), true);
    }

    private static void down(ServerPlayer soul) {
        if (!leave(soul)) {
            fall(soul);
        }
    }

    static void tell(@Nullable ServerPlayer soul, MutableComponent line) {
        if (soul != null) {
            soul.displayClientMessage(line.withStyle(ChatFormatting.GRAY), true);
        }
    }
}
