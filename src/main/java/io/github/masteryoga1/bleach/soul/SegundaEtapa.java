package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.SealEngine;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * Segunda Etapa, an Arrancar's second release. In canon Ulquiorra alone had one, and showed it to no one; here it is
 * what waits at the end of an Arrancar's road. It never comes to one who calls for it first: an Arrancar that has held
 * an Espada's seat and fought long enough in Resurrección ({@link #ripe}) wakes it at the brink, as a blow would leave
 * it next to nothing ({@link #awaken}). From then on it is called out of a Resurrección with the same key
 * ({@link #press}), for reiryoku and with a wait of its own.
 *
 * <p>In it the body has black wings, horns and a tail, and flies; its health, pace, blows and Cero are more than the
 * Resurrección's, and so is its drain ({@link ArrancarLogic} has the numbers). It ends with the Resurrección it came
 * from, however that ends ({@link ResurreccionEvents#end}): it cannot be sealed alone. One that ends in the air owes
 * a soft landing, which is saved. The flag is a transient; whether it has woken, and its wait, are in the soul's
 * {@link EspadaRecord}.
 */
public final class SegundaEtapa {
    public static final ResourceLocation FLIGHT_ID = BleachMod.id("segunda_flight");

    private static final String MESSAGE = "message.bleach.segunda.";
    private static final int WRITE_TICKS = 20;
    private static final long MINUTE_TICKS = 1_200L;
    private static final int FEATHERS = 70, FLASHES = 24;

    /** What came of calling for it. Every one but {@link #CALLED} is told in grey. */
    public enum Result {
        CALLED, ASLEEP, ALREADY, UNDONE, COOLDOWN, TOO_WEAK;

        /** {@code message.bleach.segunda.<name>}. */
        public String messageKey() {
            return MESSAGE + name().toLowerCase(Locale.ROOT);
        }
    }

    private SegundaEtapa() {
    }

    static void register(IEventBus bus) {
        // Late, so the blow is weighed as it would land.
        bus.addListener(EventPriority.LOWEST, SegundaEtapa::onDamage);
        bus.addListener(SegundaEtapa::onFall);
    }

    // ---- The rules ----

    /** Whether this soul is an Arrancar in its second release. Only the server knows: a client's copy reads false. */
    public static boolean in(SoulData data) {
        return ArrancarLogic.released(data) && data.isSegundaActive();
    }

    /** Whether this Arrancar's second release has woken, so it may call for it. */
    public static boolean awake(SoulData data) {
        return ArrancarLogic.isArrancar(data) && record(data).segunda();
    }

    /** Whether its second release only waits for the blow that wakes it: a seat once held, and enough fought released. */
    public static boolean ripe(SoulData data) {
        return ArrancarLogic.isArrancar(data) && !record(data).segunda() && !record(data).seats().isEmpty()
                && record(data).foughtTicks() >= ticksNeeded();
    }

    public static EspadaRecord record(SoulData data) {
        return data.hollow().arrancar().espada();
    }

    /** Ticks of fighting in Resurrección the second release asks. */
    public static long ticksNeeded() {
        return BleachConfig.get(BleachConfig.SEGUNDA_FOUGHT_MINUTES) * MINUTE_TICKS;
    }

    /** Whole minutes fought in Resurrección so far, no more than are asked. */
    public static int minutesFought(SoulData data) {
        return (int) (Math.min(ticksNeeded(), record(data).foughtTicks()) / MINUTE_TICKS);
    }

    /** The share of a Resurrección's drain this soul's keeps: less by all it has fought in it, and more in its second. */
    public static double drainShare(SoulData data) {
        long needed = ticksNeeded();
        double fought = record(data).segunda() || needed <= 0L ? 1.0
                : Math.min(1.0, (double) record(data).foughtTicks() / needed);
        // An Arrancar with no seat has eased its first release all the same.
        double share = 1.0 - BleachConfig.get(BleachConfig.SEGUNDA_EASE) * fought;
        return in(data) ? share * BleachConfig.get(BleachConfig.SEGUNDA_DRAIN_MULTIPLIER) : share;
    }

    // ---- The road to it ----

    /** One tick in Resurrección: counted within a fight ({@link BankaiMastery#FIGHT_TICKS}), and written a second's worth at a time. */
    static void count(Player player, SoulData data, long now) {
        EspadaRecord record = record(data);
        if (record.segunda() || record.foughtTicks() >= ticksNeeded() || now - data.foughtAt >= BankaiMastery.FIGHT_TICKS) {
            return;
        }
        if (++data.segundaTicks >= WRITE_TICKS) {
            long fought = record.foughtTicks() + data.segundaTicks;
            data.segundaTicks = 0;
            write(player, data, record.withFoughtTicks(fought));
        }
    }

    /** Puts this record on the soul, if it is another, and tells it once that it has come to all its second release asks. */
    static void write(Player player, SoulData data, EspadaRecord record) {
        HollowProgress.Arrancar arrancar = data.hollow().arrancar();
        if (record.equals(arrancar.espada())) {
            return;
        }
        boolean before = ripe(data);
        List<Integer> won = record.seats().stream().filter(seat -> !arrancar.espada().seats().contains(seat)).toList();
        data.setHollow(data.hollow().withArrancar(arrancar.withEspada(record)));
        AspectEvents.won(player, won);
        if (!before && ripe(data)) {
            player.sendSystemMessage(Component.translatable(MESSAGE + "ripe").withStyle(ChatFormatting.GREEN));
            player.playNotifySound(ModSounds.MASK_CRACK.get(), SoundSource.PLAYERS, 1.0F, 0.5F);
        }
    }

    /**
     * A blow from another that would leave a ripe Arrancar in Resurrección next to nothing, or nothing, wakes its second
     * release instead: the blow does no harm. What kills even the undying does.
     */
    private static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !SoulLogic.hasSoul(player)
                || !(event.getSource().getEntity() instanceof LivingEntity from) || from == player
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        // Not in a duel, which its soul keeps nothing of.
        if (!ArrancarLogic.released(data) || !ripe(data) || Duel.isGuest(player) || !player.isAlive() || SealEngine.undoes(player)) {
            return;
        }
        float left = player.getHealth() + player.getAbsorptionAmount() - event.getNewDamage();
        if (event.getNewDamage() > 0.0F && left <= player.getMaxHealth() * BleachConfig.get(BleachConfig.SEGUNDA_BRINK)) {
            event.setNewDamage(0.0F);
            awaken(player, data);
        }
    }

    /** Wakes the second release and enters it at once, for nothing: it adds to the soul, and fills its health and reiryoku. */
    public static void awaken(Player player, SoulData data) {
        write(player, data, record(data).withFoughtTicks(Math.max(record(data).foughtTicks(), ticksNeeded())).withSegunda(true));
        SoulLogic.grow(data, data.maxReiryoku() * BleachConfig.get(BleachConfig.SEGUNDA_GROWTH));
        data.setReiryoku(data.maxReiryoku());
        begin(player, data);
        player.setHealth(player.getMaxHealth());
        player.sendSystemMessage(Component.translatable(MESSAGE + "awakened",
                Component.keybind("key.bleach.zanpakuto_release")).withStyle(ChatFormatting.GREEN));
        if (player instanceof ServerPlayer serverPlayer) {
            Milestones.grant(serverPlayer, Milestones.SEGUNDA_ETAPA);
        }
    }

    // ---- Calling it ----

    /** The Release key in Resurrección: the second release is called, or the player told why not. */
    public static Result press(Player player, SoulData data, long now) {
        Result result = call(player, data, now);
        if (result != Result.CALLED) {
            Component message = switch (result) {
                case COOLDOWN -> Component.translatable(result.messageKey(),
                        Math.max(1L, (record(data).segundaReadyAt() - now + 19L) / 20L));
                case TOO_WEAK -> Component.translatable(result.messageKey(),
                        Math.round(100.0 * BleachConfig.get(BleachConfig.SEGUNDA_MIN_FRACTION)));
                default -> Component.translatable(result.messageKey());
            };
            player.displayClientMessage(message.copy().withStyle(ChatFormatting.GRAY), true);
        }
        return result;
    }

    /** Calls the second release out of a Resurrección, for its cost; the first check that fails wins. */
    private static Result call(Player player, SoulData data, long now) {
        if (!awake(data)) {
            return Result.ASLEEP;
        }
        if (data.segundaActive) {
            return Result.ALREADY;
        }
        if (SealEngine.undoes(player)) {
            return Result.UNDONE;
        }
        if (now < record(data).segundaReadyAt()) {
            return Result.COOLDOWN;
        }
        float max = data.maxReiryoku();
        if (data.reiryoku() < BleachConfig.get(BleachConfig.SEGUNDA_MIN_FRACTION) * max
                || !SoulLogic.trySpend(player, data, (float) (BleachConfig.get(BleachConfig.SEGUNDA_COST_FRACTION) * max))) {
            return Result.TOO_WEAK;
        }
        begin(player, data);
        return Result.CALLED;
    }

    /** The body's change: the health it adds comes filled. */
    private static void begin(Player player, SoulData data) {
        float before = player.getMaxHealth();
        data.segundaActive = true;
        HollowBody.reconcile(player, data);
        player.heal(player.getMaxHealth() - before);
        ShikaiEvents.speak(player, Component.translatable("speech.bleach.segunda"));
        player.displayClientMessage(Component.translatable(Result.CALLED.messageKey()).withStyle(ChatFormatting.GREEN), true);
        int colour = ArrancarLogic.blade(player.getUUID()).colour();
        ResurreccionEvents.burst(player, colour, SoundSource.PLAYERS);
        SpiritSenses.play(player, ModSounds.ULQUIORRA_WINGS.get(), SoundSource.PLAYERS, 1.2F, 0.7F, false);
        if (player.level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, player.getX(), player.getY(0.6), player.getZ(), FEATHERS,
                    0.9, 0.7, 0.9, 0.12);
            SpiritSenses.particles(level, ResurreccionEvents.dust(colour), player.getX(), player.getY(0.6), player.getZ(),
                    FLASHES, 1.4, 1.0, 1.4, 0.05);
        }
    }

    /**
     * Ends the second release, with the Resurrección it came from (see {@link ResurreccionEvents#end}, which puts the
     * body right): its wait begins, and one in the air is owed a soft landing.
     */
    static void end(Player player, SoulData data, long now) {
        if (!data.segundaActive) {
            return;
        }
        data.segundaActive = false;
        reconcileFlight(player, data);
        boolean aloft = player.isAlive() && !player.onGround() && !player.isInWater() && !player.mayFly();
        write(player, data, record(data).withSegundaReadyAt(now + BleachConfig.get(BleachConfig.SEGUNDA_COOLDOWN_SECONDS) * 20L)
                .withLanding(aloft));
    }

    // ---- By command ----

    /** Counts this seat as once held. */
    public static void hold(Player player, SoulData data, int seat) {
        write(player, data, record(data).withSeat(seat));
    }

    /** Counts so many minutes fought in Resurrección. */
    public static void fight(Player player, SoulData data, int minutes) {
        write(player, data, record(data).withFoughtTicks(minutes * MINUTE_TICKS));
    }

    /** Wakes the second release, if it sleeps, and enters it now, out of a sealed blade too; it needs no blade in hand. */
    public static void enter(Player player, SoulData data) {
        if (in(data)) {
            return;
        }
        if (!data.resurreccionActive) {
            data.resurreccionActive = true;
            data.resurreccionStartedAt = player.level().getGameTime();
        }
        if (awake(data)) {
            begin(player, data);
        } else {
            awaken(player, data);
        }
    }

    /** Takes the second release away, as if it had never woken, with all that was fought towards it. */
    public static void forget(Player player, SoulData data) {
        ResurreccionEvents.end(player, data, player.level().getGameTime(), null);
        write(player, data, record(data).withSegunda(false).withFoughtTicks(0L).withSegundaReadyAt(HollowProgress.NEVER));
    }

    // ---- Flight ----

    /** Gives or takes the flight of its wings, and brings one that flew by them alone out of it at once. */
    static void reconcileFlight(Player player, SoulData data) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        boolean had = flight != null && flight.hasModifier(FLIGHT_ID);
        HollowBody.setModifier(player, NeoForgeMod.CREATIVE_FLIGHT, FLIGHT_ID, in(data) ? 1.0 : 0.0,
                AttributeModifier.Operation.ADD_VALUE);
        if (had && !in(data) && player.getAbilities().flying && !player.mayFly()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    /** Every tick of an Arrancar: a landing owed is given up once it stands, swims or flies again. */
    static void keepLanding(Player player, SoulData data) {
        if (record(data).landing() && (player.onGround() && player.fallDistance <= 0.0F || player.isInWater()
                || player.getAbilities().flying)) {
            write(player, data, record(data).withLanding(false));
        }
    }

    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide() && SoulLogic.hasSoul(player)) {
            SoulData data = SoulLogic.get(player);
            if (record(data).landing()) {
                event.setDamageMultiplier(0.0F);
                write(player, data, record(data).withLanding(false));
            }
        }
    }

    // ---- The screen ----

    /** The soul screen's row under an Arrancar's rank: how far its second release is, or that it is its own; null for others. */
    @Nullable
    public static Component screenLine(SoulData data, long now) {
        if (!ArrancarLogic.isArrancar(data)) {
            return null;
        }
        EspadaRecord record = record(data);
        if (record.segunda()) {
            long wait = record.segundaReadyAt() - now;
            return wait > 0L ? Component.translatable("screen.bleach.soul.segunda.settling", (wait + 19L) / 20L)
                    : Component.translatable("screen.bleach.soul.segunda.awake");
        }
        if (ripe(data)) {
            return Component.translatable("screen.bleach.soul.segunda.ripe");
        }
        return Component.translatable("screen.bleach.soul.segunda." + (record.seats().isEmpty() ? "seatless" : "road"),
                minutesFought(data), ticksNeeded() / MINUTE_TICKS);
    }
}
