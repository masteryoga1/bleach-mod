package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.HellGate;
import io.github.masteryoga1.bleach.entity.Tenchuren;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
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

    /** How long a Tenchūren sent for stands open: one an Ōken called, and one the Royal Guard sent. */
    private static final int CALLED_TICKS = 600, SENT_TICKS = 2400;
    /** How far about a soul one comes down, and how near another may stand. */
    private static final double AHEAD = 4.0, CROWDED = 8.0;

    private ReiokyuTravel() {
    }

    // ---- Up ----

    /** Whether the palace lies over this world, so that a Tenchūren may come down in it. */
    public static boolean liesOver(ResourceKey<Level> world) {
        return world == BleachWorlds.SOUL_SOCIETY || world == Level.OVERWORLD;
    }

    /** This soul calls a Tenchūren down with an Ōken; whether one comes, else it is told why not. */
    public static boolean call(ServerPlayer soul) {
        if (!mayRise(soul)) {
            return false;
        }
        if (!liesOver(soul.level().dimension())) {
            tell(soul, Component.translatable("message.bleach.reiokyu.wrong_world"));
            return false;
        }
        if (!soul.level().getEntitiesOfClass(Tenchuren.class, soul.getBoundingBox().inflate(CROWDED, Tenchuren.SKY, CROWDED)).isEmpty()) {
            tell(soul, Component.translatable("message.bleach.reiokyu.stands"));
            return false;
        }
        if (!send(soul, CALLED_TICKS, false)) {
            tell(soul, Component.translatable("message.bleach.reiokyu.no_sky"));
            return false;
        }
        return true;
    }

    /**
     * The Royal Guard, who saw these souls throw an invasion back, send a Tenchūren for each that has no Ōken yet, or, where
     * none can come down, as under a roof, the Ōken itself.
     */
    public static void sendFor(List<ServerPlayer> souls) {
        for (ServerPlayer soul : souls) {
            if (holdsKey(soul)) {
                continue;
            }
            if (liesOver(soul.level().dimension()) && send(soul, SENT_TICKS, true)) {
                soul.sendSystemMessage(Component.translatable("message.bleach.reiokyu.sent").withStyle(ChatFormatting.GOLD));
            } else {
                giveKey(soul, "message.bleach.reiokyu.sent_key");
            }
        }
    }

    /** Has one come down on level ground under the open sky by this soul, before it if it can; whether one comes. Others may not take one meant for it alone. */
    private static boolean send(ServerPlayer soul, int stay, boolean alone) {
        ServerLevel level = soul.serverLevel();
        for (int turn = 0; turn < 8; turn++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, soul.getYRot() + (turn % 2 == 0 ? 45.0F : -45.0F) * ((turn + 1) / 2));
            Vec3 at = HellGate.walkable(level, soul.position().add(way.scale(AHEAD)));
            if (at != null && level.canSeeSky(BlockPos.containing(at)) && Tenchuren.come(level, at, stay, alone ? soul.getUUID() : null) != null) {
                return true;
            }
        }
        return false;
    }

    /** Whether this soul may be carried up now; if not it is told why. */
    public static boolean mayRise(ServerPlayer soul) {
        if (!soul.isAlive() || soul.isSpectator() || SchattenTravel.stuck(soul)) {
            return false;
        }
        if (Negacion.held(soul)) {
            Negacion.refused(soul);
            return false;
        }
        if (!SoulLogic.seesSpirits(soul)) {
            tell(soul, Component.translatable("message.bleach.reiokyu.unaware"));
            return false;
        }
        if (VisoredLogic.takenOver(SoulLogic.get(soul))) {
            tell(soul, Component.translatable("message.bleach.visored.takeover.sealed"));
            return false;
        }
        return true;
    }

    /**
     * This soul has gone up into the sky from this ground, which it is to come back to: it comes to the palace, where it is
     * given an Ōken if it has none.
     */
    public static void risen(ServerPlayer soul, Vec3 ground) {
        Vec3 sky = soul.position();
        // Where it is as it goes is what is remembered of the way back.
        soul.setPos(ground);
        if (!enter(soul)) {
            soul.setPos(sky);
            soul.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_TICKS, 0, true, false, true));
            tell(soul, Component.translatable("message.bleach.reiokyu.shut"));
        } else if (!holdsKey(soul)) {
            giveKey(soul, "message.bleach.reiokyu.key");
        }
    }

    private static void giveKey(ServerPlayer soul, String line) {
        soul.getInventory().placeItemBackInInventory(new ItemStack(ModItems.OKEN.get()));
        soul.sendSystemMessage(Component.translatable(line).withStyle(ChatFormatting.GOLD));
    }

    private static boolean holdsKey(ServerPlayer soul) {
        return soul.getInventory().contains(stack -> stack.is(ModItems.OKEN.get()));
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

    public static void tell(@Nullable ServerPlayer soul, MutableComponent line) {
        if (soul != null) {
            soul.displayClientMessage(line.withStyle(ChatFormatting.GRAY), true);
        }
    }
}
