package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ShadowPool;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SchattenPlan;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import io.github.masteryoga1.bleach.world.WahrweltPlan;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The ways into Wahrwelt, where the emperor went from Silbern, and out of it. A soul that has beaten his three guards kneels
 * before his empty throne, and the shadow that opens there leads after him; the Gate of the Sun lets it out again, and one
 * that falls off comes down over Seireitei.
 */
public final class WahrweltTravel {
    /** The advancement of one who has beaten all of the Schutzstaffel. */
    public static final ResourceLocation GUARDS_BEATEN = BleachMod.id("schutzstaffel");
    /** Where the shadow opens, on the top of the dais before the throne, how near one kneels, and how long it lies open. */
    public static final Vec3 BEFORE_THRONE = new Vec3(0.0, SchattenPlan.GROUND_Y + SilbernPlan.DAIS_STEPS,
            -SilbernPlan.DAIS - SilbernPlan.DAIS_STEP * SilbernPlan.DAIS_STEPS + 0.5);
    private static final double NEAR = 1.6;
    private static final int OPEN_TICKS = 160;
    /** How many places on the avenue a soul may be set down on, one so far before the last. */
    private static final int LANDINGS = 8, LANDING_STEP = 4;

    private WahrweltTravel() {
    }

    // ---- The throne ----

    /** Whether this soul may go after the emperor: it has beaten his three guards. */
    public static boolean mayFollow(ServerPlayer soul) {
        AdvancementHolder beaten = soul.server.getAdvancements().get(GUARDS_BEATEN);
        return beaten != null && soul.getAdvancements().getOrStartProgress(beaten).isDone();
    }

    /** Each tick of a soul in Silbern's city: before the throne it is told of the way, and the shadow opens as it kneels. */
    static void atThrone(ServerPlayer soul) {
        if (!soul.isAlive() || soul.isSpectator() || soul.position().distanceTo(BEFORE_THRONE) > NEAR
                || !SoulLogic.seesSpirits(soul) || ShadowPool.near(soul.serverLevel(), BEFORE_THRONE)) {
            return;
        }
        if (soul.isShiftKeyDown() && mayFollow(soul)) {
            ShadowPool.openOnward(soul.serverLevel(), BEFORE_THRONE, OPEN_TICKS);
        } else if (soul.tickCount % 40 == 0) {
            tell(soul, mayFollow(soul) ? "kneel" : "guarded");
        }
    }

    // ---- In and out ----

    /** Sets this soul down on Wahrwelt's south point, looking at the castle; whether it was moved. */
    public static boolean enter(ServerPlayer soul) {
        ServerLevel wahrwelt = BleachWorlds.level(soul.server, BleachWorlds.WAHRWELT);
        if (wahrwelt == null || soul.level() == wahrwelt || Negacion.held(soul)) {
            return false;
        }
        Vec3 spot = null;
        for (int i = 0; i < LANDINGS && spot == null; i++) {
            spot = SafeLanding.landingSpot(soul, wahrwelt, WahrweltPlan.LANDING.add(0.0, 0.0, -i * LANDING_STEP));
        }
        GlobalPos from = GlobalPos.of(soul.level().dimension(), soul.blockPosition());
        if (!TravelEvents.carry(soul, wahrwelt, spot, 180.0F)) {
            return false;
        }
        soul.setData(SoulAttachments.TRAVEL, soul.getData(SoulAttachments.TRAVEL).withWahrwelt(from));
        soul.sendSystemMessage(Component.translatable("message.bleach.wahrwelt.arrived").withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Lets this soul out of Wahrwelt, to where it came in or, if that will not hold it, as a Garganta home. */
    public static boolean leave(ServerPlayer soul) {
        return soul.level().dimension() == BleachWorlds.WAHRWELT
                && TravelEvents.letBack(soul, soul.getData(SoulAttachments.TRAVEL).wahrwelt());
    }

    /** Each tick of a soul in Wahrwelt: one that fell off it comes down over Seireitei. */
    static void tick(ServerPlayer soul) {
        if (soul.isAlive() && !soul.isSpectator() && soul.getY() < WahrweltPlan.FALL_Y && !soul.getAbilities().flying && !soul.isPassenger()) {
            ReiokyuTravel.fall(soul, "wahrwelt.fell");
        }
    }

    static void tell(ServerPlayer soul, String line) {
        soul.displayClientMessage(Component.translatable("message.bleach.wahrwelt." + line).withStyle(ChatFormatting.GRAY), true);
    }
}
