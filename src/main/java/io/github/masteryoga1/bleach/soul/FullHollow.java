package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.MaterialisedSpirit;
import io.github.masteryoga1.bleach.entity.SealEngine;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.Comparator;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import org.joml.Vector3f;

/**
 * A Visored's Hollow whole: horned, long-haired, with a hole in the chest, as Ichigo's came out against Ulquiorra
 * (Ch. 349) once he had fallen. It is the mask gone all the way, so it is always worn over one, and it ends with it.
 *
 * <p>Once masks have been worn long enough ({@link #ripe}), the blow that would leave next to nothing of its host brings
 * it out by itself instead ({@link #wake}): health fills, and for {@code wild_seconds} it holds the body as a takeover
 * does (no blow kills, no Shinigami art answers) and strikes whatever fights its host. The Hollow Mask key tears it off.
 * After that it can be fought for in Jinzen, whole ({@link VisoredEvents#beginDuel}): beaten, it answers its host
 * ({@link #press}, sneak and the Hollow Mask key) for a time that grows as it is worn, at a price, with a wait after.
 *
 * <p>In it the body is stronger, faster, harder to push and heals each second by High-Speed Regeneration; blows that take
 * its whole health in one wearing break a horn, and it with it, as Ulquiorra's end of it went. What is saved is the
 * {@link FullHollowRecord}; the form itself never outlasts the session.
 */
public final class FullHollow {
    public static final ResourceLocation HEALTH_ID = BleachMod.id("full_hollow_health"),
            KNOCKBACK_ID = BleachMod.id("full_hollow_knockback"), STEP_ID = BleachMod.id("full_hollow_step");
    /** How far it strikes by itself, in blocks, and the ticks between two such blows. */
    public static final double STRIKE_REACH = 3.5;
    public static final int STRIKE_TICKS = 12;

    private static final String MESSAGE = "message.bleach.full_hollow.";
    private static final long MINUTE_TICKS = 1_200L;
    private static final int SECOND_TICKS = 20;
    /** Half a block more than a step, so it walks up a block. */
    private static final double STEP_HEIGHT = 0.5;
    private static final int BURST = 60, SHREDS = 50;
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.4F),
            CRIMSON = new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.1F), 1.6F);

    /** What came of calling for it. Every one but {@link #CALLED} and {@link #HELD}, which tells itself, is told in grey. */
    public enum Result {
        CALLED, DISABLED, NO_POWER, ASLEEP, ALREADY, FIGHTING, HELD, UNDONE, COOLDOWN, TOO_WEAK;

        /** {@code message.bleach.full_hollow.<name>}. */
        public String messageKey() {
            return MESSAGE + name().toLowerCase(Locale.ROOT);
        }
    }

    private FullHollow() {
    }

    static void register(IEventBus bus) {
        // Late, so the blow is weighed as it would land.
        bus.addListener(EventPriority.LOWEST, FullHollow::onDamage);
        bus.addListener(FullHollow::onSweep);
    }

    // ---- The rules ----

    public static FullHollowRecord record(SoulData data) {
        return VisoredLogic.record(data).full();
    }

    private static void write(SoulData data, FullHollowRecord record) {
        VisoredLogic.setRecord(data, VisoredLogic.record(data).withFull(record));
    }

    public static boolean enabled() {
        return VisoredLogic.enabled() && BleachConfig.get(BleachConfig.FULL_HOLLOW_ENABLED);
    }

    /** Whether this soul's Hollow is out whole. Only the server knows: a client reads {@link HollowPlayerLogic#LOOK_FULL_HOLLOW}. */
    public static boolean in(SoulData data) {
        return data.fullHollow;
    }

    /** Whether it is out by itself, and does as it likes. */
    public static boolean wild(SoulData data) {
        return data.fullHollow && data.fullHollowWild;
    }

    /** Whether it was beaten whole, so that this Visored may call it. */
    public static boolean won(SoulData data) {
        return VisoredLogic.isVisored(data) && record(data).won();
    }

    /** Ticks masks have to be worn before it can come out. */
    public static long ticksNeeded() {
        return BleachConfig.get(BleachConfig.FULL_HOLLOW_MASKS_WORN_MINUTES) * MINUTE_TICKS;
    }

    /** Whole minutes masks have been worn so far, no more than are asked. */
    public static int minutesWorn(SoulData data) {
        return (int) (Math.min(ticksNeeded(), VisoredLogic.record(data).maskTrainedTicks()) / MINUTE_TICKS);
    }

    /** Whether it only waits for the blow that brings it out: a Visored whose masks have been worn long enough. */
    public static boolean ripe(SoulData data) {
        return enabled() && VisoredLogic.isVisored(data) && !record(data).stirred()
                && VisoredLogic.record(data).maskTrainedTicks() >= ticksNeeded();
    }

    /** Whether it can be fought for in Jinzen now: it has come out once, is not yet beaten, and has had its rest. */
    public static boolean duelReady(SoulData data, long now) {
        FullHollowRecord record = record(data);
        return enabled() && VisoredLogic.isVisored(data) && record.stirred() && !record.won()
                && now >= record.duelReadyAt();
    }

    /** How long one called now lasts, in ticks, after this many ticks of it worn. */
    public static long durationTicks(long wornTicks) {
        double grown = BleachConfig.get(BleachConfig.FULL_HOLLOW_BASE_SECONDS) * 20.0
                + Math.floor(Math.max(0L, wornTicks)
                        * BleachConfig.get(BleachConfig.FULL_HOLLOW_SECONDS_PER_MINUTE_WORN) / 60.0);
        return Math.max(1L, (long) Math.min(BleachConfig.get(BleachConfig.FULL_HOLLOW_MAX_SECONDS) * 20.0, grown));
    }

    /** The wait from the end of one called to the next, in ticks. */
    private static long waitTicks() {
        return BleachConfig.get(BleachConfig.FULL_HOLLOW_COOLDOWN_SECONDS) * 20L;
    }

    /** The mask's numbers, or the whole form's while it is out, with what this soul has learned of the other Visored ({@link MaskLesson}). */
    static double speedBonus(SoulData data) {
        return BleachConfig.get(in(data) ? BleachConfig.FULL_HOLLOW_SPEED_BONUS : BleachConfig.VISORED_MASK_SPEED_BONUS)
                + MaskLesson.LISA.share(data);
    }

    static double damageMultiplier(SoulData data) {
        return BleachConfig.get(in(data) ? BleachConfig.FULL_HOLLOW_DAMAGE_MULTIPLIER
                : BleachConfig.VISORED_MASK_DAMAGE_MULTIPLIER) * (1.0 + MaskLesson.LOVE.share(data));
    }

    static double shatterShare(SoulData data) {
        return BleachConfig.get(in(data) ? BleachConfig.FULL_HOLLOW_SHATTER_HEALTH_SHARE
                : BleachConfig.VISORED_MASK_SHATTER_HEALTH_SHARE) * (1.0 + MaskLesson.KENSEI.share(data));
    }

    // ---- It comes by itself ----

    /**
     * A blow from another that would leave a ripe Visored next to nothing, or nothing, brings its Hollow out whole
     * instead: the blow does no harm. What kills even the undying does. Never in a fight with it, never while it holds the
     * body already, and never for the blow of a zanpakutō's spirit, which kills no wielder.
     */
    private static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !SoulLogic.hasSoul(player)
                || !(event.getSource().getEntity() instanceof LivingEntity from) || from == player || from instanceof MaterialisedSpirit
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        // Nor in a duel, which it would end, and which its soul keeps nothing of.
        if (!ripe(data) || Duel.isGuest(player) || !player.isAlive() || !(event.getNewDamage() > 0.0F)) {
            return;
        }
        float left = player.getHealth() + player.getAbsorptionAmount() - event.getNewDamage();
        if (left <= player.getMaxHealth() * BleachConfig.get(BleachConfig.FULL_HOLLOW_BRINK)
                && !SealEngine.undoes(player) && wake(player, data, player.level().getGameTime())) {
            event.setNewDamage(0.0F);
        }
    }

    /**
     * Brings the Hollow out whole by itself, over the mask on or one that forms for it, for {@code wild_seconds}: it seizes
     * the body as {@link VisoredEvents#startTakeover} does, fills its health, and can be fought for {@code stir_minutes}
     * later. False, changing nothing, where no takeover may be.
     */
    public static boolean wake(Player player, SoulData data, long now) {
        // Asked before the mask is put on, as taking it off again would start its wait.
        if (!enabled() || in(data) || !VisoredLogic.isVisored(data) || !VisoredEvents.mayBeSeized(player, data, now)) {
            return false;
        }
        boolean masked = VisoredLogic.isMasked(data);
        if (!masked && VisoredEvents.putOnMask(player, data, now, true) != VisoredEvents.MaskStart.PUT_ON) {
            return false;
        }
        if (!VisoredEvents.startTakeover(player, data, true, now)) {
            if (!masked) {
                VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.REMOVED, now);
            }
            return false;
        }
        long ticks = BleachConfig.get(BleachConfig.FULL_HOLLOW_WILD_SECONDS) * (long) SECOND_TICKS;
        data.takeoverEndsAt = now + ticks;
        write(data, record(data).withStirred(true)
                .withDuelReadyAt(now + BleachConfig.get(BleachConfig.FULL_HOLLOW_STIR_MINUTES) * MINUTE_TICKS));
        begin(player, data, ticks, true, now);
        player.setHealth(player.getMaxHealth());
        VisoredEvents.speak(player, "full");
        if (player instanceof ServerPlayer serverPlayer) {
            Milestones.grant(serverPlayer, Milestones.FULL_HOLLOW);
        }
        return true;
    }

    // ---- Calling it ----

    /** Sneak and the Hollow Mask key, once it is won: it is called, or the player told why not. */
    public static Result press(Player player, SoulData data, long now) {
        Result result = call(player, data, now);
        if (result != Result.CALLED && result != Result.HELD) {
            Component message = switch (result) {
                case COOLDOWN -> Component.translatable(result.messageKey(),
                        Math.max(1L, VisoredLogic.secondsUntil(record(data).readyAt(), now)));
                case TOO_WEAK -> Component.translatable(result.messageKey(),
                        Math.round(100.0 * BleachConfig.get(BleachConfig.FULL_HOLLOW_MIN_FRACTION)));
                default -> Component.translatable(result.messageKey());
            };
            player.displayClientMessage(message.copy().withStyle(ChatFormatting.GRAY), true);
        }
        return result;
    }

    /** Calls it, over the mask on or one that comes with it, for its cost; the first check that fails wins. */
    private static Result call(Player player, SoulData data, long now) {
        if (!enabled()) {
            return Result.DISABLED;
        }
        if (!VisoredLogic.isVisored(data) || ShinigamiLogic.isPowerLent(data, now)) {
            return Result.NO_POWER;
        }
        if (!won(data)) {
            return Result.ASLEEP;
        }
        if (in(data)) {
            return Result.ALREADY;
        }
        if (VisoredEvents.isDuelling(player)) {
            return Result.FIGHTING;
        }
        if (Negacion.refused(player)) {
            return Result.HELD;
        }
        if (SealEngine.undoes(player)) {
            return Result.UNDONE;
        }
        if (!player.isCreative()) {
            if (now < record(data).readyAt()) {
                return Result.COOLDOWN;
            }
            float max = data.maxReiryoku();
            if (data.reiryoku() < BleachConfig.get(BleachConfig.FULL_HOLLOW_MIN_FRACTION) * max || !SoulLogic.trySpend(player,
                    data, (float) (BleachConfig.get(BleachConfig.FULL_HOLLOW_COST_FRACTION) * max))) {
                return Result.TOO_WEAK;
            }
        }
        return enter(player, data, now) ? Result.CALLED : Result.NO_POWER;
    }

    /** It comes out under its host's hand, for nothing: the end of {@link #press}, and the command's. */
    public static boolean enter(Player player, SoulData data, long now) {
        if (in(data) || VisoredEvents.isDuelling(player)
                || !VisoredLogic.isMasked(data) && VisoredEvents.putOnMask(player, data, now, true) != VisoredEvents.MaskStart.PUT_ON) {
            return false;
        }
        begin(player, data, durationTicks(record(data).wornTicks()), false, now);
        player.displayClientMessage(Component.translatable(Result.CALLED.messageKey()).withStyle(ChatFormatting.RED), true);
        return true;
    }

    /**
     * The body's change, over a mask that is on: what that mask was worn counts, and the whole form's own time starts
     * now, on the same record, so that the mask's gauge shows it. The health it adds comes filled.
     */
    private static void begin(Player player, SoulData data, long ticks, boolean wild, long now) {
        ShinigamiProgress.Visored record = VisoredLogic.record(data);
        long worn = player.isCreative() ? 0L : VisoredLogic.maskWorn(record, now);
        VisoredLogic.setRecord(data, record.withMaskTrainedTicks(record.maskTrainedTicks() + worn).withMaskChangedAt(now)
                .withMaskEndsAt(now + ticks));
        data.maskDamageShare = 0.0F;
        data.fullHollow = true;
        data.fullHollowWild = wild;
        data.fullHollowAt = now;
        data.fullHollowOver = worn;
        if (!wild && !player.isCreative()) {
            // Now and not at its end alone, or one cut off by a crash or by leaving the End would have no wait after it.
            write(data, record(data).withReadyAt(now + ticks + waitTicks()));
        }
        float before = player.getMaxHealth();
        VisoredEvents.applyMaskBody(player, data);
        applyBody(player);
        player.heal(Math.max(0.0F, player.getMaxHealth() - before));
        SpiritSenses.play(player, SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.6F, 0.6F, false);
        SpiritSenses.play(player, ModSounds.HOLLOW_AMBIENT.get(), SoundSource.PLAYERS, 1.2F, 0.6F, false);
        if (player.level() instanceof ServerLevel level) {
            double x = player.getX(), y = player.getY(0.6), z = player.getZ();
            SpiritSenses.particles(level, WHITE, x, y, z, BURST, 0.6, 0.9, 0.6, 0.1);
            SpiritSenses.particles(level, CRIMSON, x, y, z, BURST, 1.0, 1.0, 1.0, 0.1);
            SpiritSenses.particles(level, ParticleTypes.SQUID_INK, x, y, z, SHREDS, 0.7, 0.8, 0.7, 0.12);
            PowerLooks.release(player, PowerTint.BLACK, PowerLooks.BANKAI);
        }
    }

    // ---- While it is out ----

    /** The form's own body, over the mask's: set again each tick, which puts back anything that took it off. */
    static void applyBody(Player player) {
        HollowBody.setModifier(player, Attributes.MAX_HEALTH, HEALTH_ID, BleachConfig.get(BleachConfig.FULL_HOLLOW_HEALTH_BONUS),
                AttributeModifier.Operation.ADD_VALUE);
        HollowBody.setModifier(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID,
                BleachConfig.get(BleachConfig.FULL_HOLLOW_KNOCKBACK_RESISTANCE), AttributeModifier.Operation.ADD_VALUE);
        HollowBody.setModifier(player, Attributes.STEP_HEIGHT, STEP_ID, STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE);
    }

    /** One tick of it, after the mask's own: the body, the healing, and, by itself, a blow at the nearest foe. */
    static void upkeep(Player player, SoulData data, long now) {
        applyBody(player);
        if (!player.level().tickRateManager().runsNormally()) {
            return;
        }
        long elapsed = now - data.fullHollowAt;
        if (elapsed > 0L && elapsed % SECOND_TICKS == 0L) {
            float heal = (float) (player.getMaxHealth() * BleachConfig.get(BleachConfig.FULL_HOLLOW_REGENERATION));
            if (heal > 0.0F && player.getHealth() < player.getMaxHealth()) {
                player.heal(heal);
            }
        }
        if (data.fullHollowWild && elapsed % STRIKE_TICKS == 0L) {
            LivingEntity foe = foe(player);
            if (foe != null) {
                player.swing(InteractionHand.MAIN_HAND, true);
                player.attack(foe);
            }
        }
    }

    /**
     * Whom it strikes by itself: the nearest within reach and in sight that is out for its host (a creature with its host
     * as its target, or whoever last hurt it), and that its host may harm. Nothing else, so no pet and no villager.
     */
    @Nullable
    private static LivingEntity foe(Player player) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(STRIKE_REACH),
                        each -> each != player && each.isAlive() && (each == player.getLastHurtByMob()
                                || each instanceof Mob mob && mob.getTarget() == player)
                                && CeroBeam.mayStrike(player, each) && player.hasLineOfSight(each)).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    /** By itself it cuts at its foe alone: a sweep would take in whoever stands beside that one. */
    private static void onSweep(SweepAttackEvent event) {
        if (!event.getEntity().level().isClientSide() && SoulLogic.hasSoul(event.getEntity())
                && wild(SoulLogic.get(event.getEntity()))) {
            event.setSweeping(false);
        }
    }

    /**
     * It goes, with the mask it was worn over (see {@link VisoredEvents#endMask}, its only way out): the body is put
     * right, and the wait for the next begins. One that came by itself lets go of the body, and its host is told how to
     * make it its own.
     */
    static void end(Player player, SoulData data, VisoredEvents.MaskEnd end, long now) {
        if (!data.fullHollow) {
            return;
        }
        boolean wild = data.fullHollowWild;
        long worn = Math.max(0L, now - data.fullHollowAt);
        data.fullHollow = false;
        data.fullHollowWild = false;
        data.fullHollowAt = SoulData.NEVER;
        if (!player.isCreative()) {
            // The mask it came over was worn too, and its wait is not forgiven.
            long all = Math.min(VisoredLogic.maskMaxTicks(VisoredLogic.record(data)), worn + data.fullHollowOver);
            ShinigamiProgress.Visored mask = VisoredLogic.record(data);
            VisoredLogic.setRecord(data, mask.withMaskReadyAt(Math.max(mask.maskReadyAt(),
                    now + VisoredLogic.maskWaitTicks(VisoredLogic.record(data), end.crumbles(), all))));
        }
        data.fullHollowOver = 0L;
        HollowBody.setModifier(player, Attributes.MAX_HEALTH, HEALTH_ID, 0.0, AttributeModifier.Operation.ADD_VALUE);
        HollowBody.setModifier(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, 0.0, AttributeModifier.Operation.ADD_VALUE);
        HollowBody.setModifier(player, Attributes.STEP_HEIGHT, STEP_ID, 0.0, AttributeModifier.Operation.ADD_VALUE);
        if (wild) {
            VisoredEvents.endTakeover(player, data, VisoredEvents.TakeoverEnd.REMOVED, now);
            if (player.isAlive()) {
                player.sendSystemMessage(Component.translatable(MESSAGE + "stirred",
                        BleachConfig.get(BleachConfig.FULL_HOLLOW_STIR_MINUTES), Component.keybind("key.sneak"),
                        Component.keybind("key.use")).withStyle(ChatFormatting.RED));
            }
        } else if (!player.isCreative()) {
            write(data, record(data).withWornTicks(record(data).wornTicks() + worn)
                    .withReadyAt(now + waitTicks()));
        }
        if (end == VisoredEvents.MaskEnd.SHATTERED) {
            player.displayClientMessage(Component.translatable(MESSAGE + "horn").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ---- The fight for it ----

    /** Its host has beaten it whole: it answers from now on, and its strength is its host's. */
    public static void win(Player player, SoulData data) {
        if (record(data).won()) {
            return;
        }
        write(data, record(data).withWon(true));
        SoulLogic.grow(data, data.maxReiryoku() * BleachConfig.get(BleachConfig.FULL_HOLLOW_GROWTH));
        player.sendSystemMessage(Component.translatable(MESSAGE + "won", Component.keybind("key.sneak"),
                Component.keybind("key.bleach.visored_mask")).withStyle(ChatFormatting.GOLD));
        VisoredEvents.speak(player, "full.won");
        if (player instanceof ServerPlayer serverPlayer) {
            Milestones.grant(serverPlayer, Milestones.FULL_HOLLOW_WON);
        }
    }

    /** It has beaten its host whole: counted, and put off. It never makes its host a Hollow. */
    static void lose(Player player, SoulData data, long now) {
        write(data, record(data).withLosses(record(data).losses() + 1).withDuelReadyAt(now + VisoredLogic.retryTicks()));
        player.sendSystemMessage(Component.translatable(MESSAGE + "lost",
                BleachConfig.get(BleachConfig.INNER_HOLLOW_RETRY_MINUTES)).withStyle(ChatFormatting.GRAY));
        VisoredEvents.speak(player, "full.lost");
    }

    /** Puts the next fight for it off to this game time: a fight begun, until it ends, or one broken off. */
    static void putOff(SoulData data, long readyAt) {
        write(data, record(data).withDuelReadyAt(readyAt));
    }

    /** Ticks before a fight for it is lost. */
    public static long duelTicks() {
        return BleachConfig.get(BleachConfig.FULL_HOLLOW_DUEL_SECONDS) * 20L;
    }

    /** The whole inner Hollow's health and blow, for a host of this maximum reiryoku. */
    public static float hollowHealth(float hostMaxReiryoku) {
        return Math.min(VisoredLogic.MAX_HOLLOW_HEALTH, (float) (VisoredLogic.hollowHealth(hostMaxReiryoku)
                * BleachConfig.get(BleachConfig.FULL_HOLLOW_DUEL_HEALTH)));
    }

    public static float hollowBlow(float hostMaxReiryoku) {
        return Math.min(VisoredLogic.MAX_BLOW, (float) (VisoredLogic.hollowBlow(hostMaxReiryoku)
                * BleachConfig.get(BleachConfig.FULL_HOLLOW_DUEL_BLOW)));
    }

    // ---- By command ----

    /** Forgets it, as if it had never come out, and takes it off. */
    public static void forget(Player player, SoulData data, long now) {
        if (in(data)) {
            VisoredEvents.endMask(player, data, VisoredEvents.MaskEnd.REMOVED, now);
        }
        write(data, FullHollowRecord.NONE);
    }

    // ---- The screen ----

    /** The soul screen's row under a Visored's masks: how far its whole Hollow is; null for others. */
    @Nullable
    public static Component screenLine(SoulData data, long now) {
        if (!enabled() || !VisoredLogic.isVisored(data)) {
            return null;
        }
        String row = "screen.bleach.soul.full_hollow.";
        FullHollowRecord record = record(data);
        if (record.won()) {
            long wait = VisoredLogic.secondsUntil(record.readyAt(), now);
            return wait > 0L ? Component.translatable(row + "settling", wait) : Component.translatable(row + "won",
                    durationTicks(record.wornTicks()) / 20L);
        }
        if (record.stirred()) {
            long wait = VisoredLogic.secondsUntil(record.duelReadyAt(), now);
            return wait > 0L ? Component.translatable(row + "waiting", wait) : Component.translatable(row + "ready");
        }
        return ripe(data) ? Component.translatable(row + "ripe")
                : Component.translatable(row + "road", minutesWorn(data), ticksNeeded() / MINUTE_TICKS);
    }
}
