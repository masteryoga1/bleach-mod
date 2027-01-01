package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A Hollow player's Cero, from Gillian up, and an Arrancar's, which gathers and hits as the form it rose
 * from did ({@link ArrancarLogic#ceroForm}), and harder in Resurrección. Held on the Cero key, it gathers
 * at the mouth, and it fires when the key comes up, or by itself once fully gathered. It runs on the Menos
 * mobs' engine ({@link CeroBeam}) with no aim lock, so the beam goes where the crosshair is at the moment
 * it fires. Let go at least half gathered ({@link BleachConfig#CERO_MIN_CHARGE}), it fires at the share
 * gathered; sooner, it fizzles. The reiryoku is paid only when it fires, as a Getsuga Tenshō's is, never
 * leaving less than the {@link ZanpakutoLogic#RESERVE}, and the cooldown starts then. A fizzle is free.
 *
 * <p>The gather breaks, for free, on a fresh crack in the mask (a blow to a mask that was already cracked
 * does not count, as for the Menos mobs), a devour hold starting, the soul ceasing to be a Menos or an
 * Arrancar, and spectator mode; the engine itself lets it fizzle if the player dies, logs out or changes
 * dimension. Whom it strikes and what it breaks follow every soul's projectile rules
 * ({@link CeroBeam#mayStrike}). It cannot begin while the soul is held in a Negación light, nor while an
 * Arrancar's {@link GranReyCero} gathers, as only one beam gathers at a time.
 *
 * <p>A Visored gathers one too, with its mask on, once its masks have been worn long enough
 * ({@link VisoredLogic#maskedCero}). It gathers, reaches and waits as a Gillian player's does, but it is crimson,
 * wider, weaker and dearer ({@link #spec}, {@link #damage}, {@link #cost}). It reads as a Gillian to this alone; to
 * every other rule it stays a Shinigami. It cannot begin while a Getsuga Tenshō gathers or the soul sits in Jinzen,
 * and it fizzles, for free, when the mask comes off, crumbles, shatters or cracks fresh, or when Jinzen begins. A
 * Visored without the mask or the training is told which it lacks.
 *
 * <p>The beam and the times live in the soul as transients, so nothing about a Cero is saved.
 */
public final class HollowCero {
    /** Why a Cero would not begin. Each is told on the action bar ({@link #messageKey}). */
    public enum Refusal {
        /** A plain Hollow: only a Menos Grande gathers a Cero. */
        NOT_MENOS,
        /** A devour hold is on: the jaws are full. */
        DEVOURING,
        /** The last Cero fired too short a while ago. */
        COOLDOWN,
        /** The last Cero Astado did ({@link HollowCrown}). */
        HORNS_REST,
        /** Paying for it would leave less than the reserve. */
        TOO_WEAK,
        /** Held in a Negación light, which lets the soul touch nothing (see {@link Negacion#held}). */
        HELD,
        /** A puddle, which nothing can harm, and so may harm nothing (see {@link LiquidEffect}). */
        LIQUID,
        /** A Visored whose whole Hollow does as it likes ({@link FullHollow#wild}). */
        WILD,
        /** A Visored whose masks have not yet been worn long enough in all ({@link VisoredLogic#ceroUnlocked}). */
        UNTRAINED,
        /** A Visored whose masks have been worn long enough, with no mask on. */
        UNMASKED;

        /** {@code message.bleach.cero.<name>}. */
        public String messageKey() {
            return "message.bleach.cero." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** The blast where the beam bursts, the most blocks it breaks and its knockback, per block of half-width. */
    public static final double BLAST_PER_RADIUS = 1.8, BLOCKS_PER_RADIUS = 10.0, KNOCKBACK_PER_RADIUS = 0.8;
    /** The message of a Cero let go too soon. */
    public static final String FIZZLED = "message.bleach.cero.fizzled";
    /** A masked Visored's Cero: crimson, as Shinji's and Hiyori's are (Ch. 236, 366), a shade from a Menos's red. */
    public static final int VISORED_CRIMSON = 0xDC143C;

    private HollowCero() {
    }

    /**
     * Starts gathering a Cero at the mouth, the first check that fails winning. A second press while one
     * gathers does nothing, and so does one while a Gran Rey Cero or a Getsuga Tenshō gathers or the soul sits
     * in Jinzen; nothing is told when the world will not have the Cero (a dead player, or no server level).
     *
     * @return the refusal, or null when it began (or was already gathering)
     */
    @Nullable
    public static Refusal start(Player player, SoulData data, long now) {
        return start(player, data, now, false);
    }

    /** {@link #start(Player, SoulData, long)}, or, for a king of Hueco Mundo, its Cero Astado ({@link HollowCrown}). */
    @Nullable
    static Refusal start(Player player, SoulData data, long now, boolean astado) {
        if (charging(data)) {
            // Settles a Cero that has fired or gone since the last tick, so its cost and cooldown come first.
            tick(player, data, now);
            if (charging(data)) {
                return null;
            }
        }
        if (Negacion.held(player)) {
            return Refusal.HELD;
        }
        if (player.hasEffect(ModEffects.LIQUID)) {
            return Refusal.LIQUID;
        }
        if (FullHollow.wild(data)) {
            return Refusal.WILD;
        }
        // One beam at a time: a Gran Rey Cero gathering keeps the mouth busy, and says so itself.
        if (GranReyCero.charging(data)) {
            return null;
        }
        // One art at a time: a Getsuga Tenshō gathering in the blade, or a soul sitting in Jinzen, calls out no Cero.
        if (data.isGathering() || data.jinzen() != null) {
            return null;
        }
        HollowTier tier = ArrancarLogic.ceroForm(data);
        if (!tier.isMenos()) {
            return visoredRefusal(data);
        }
        if (data.devourTargetId >= 0) {
            return Refusal.DEVOURING;
        }
        if (now - data.lastCeroAt < BleachConfig.get(BleachConfig.CERO_COOLDOWN_SECONDS) * 20L) {
            return Refusal.COOLDOWN;
        }
        if (astado && HollowCrown.secondsLeft(data, now) > 0L) {
            return Refusal.HORNS_REST;
        }
        if (data.reiryoku() - (astado ? HollowCrown.cost(data) : cost(data)) < ZanpakutoLogic.RESERVE) {
            return Refusal.TOO_WEAK;
        }
        if (!player.isAlive() || player.isSpectator() || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        CeroBeam beam = astado ? CeroBeam.charge(level, player, HollowCrown.spec(data), HollowCrown.KIND)
                : CeroBeam.charge(level, player, shaped(data, tier));
        if (beam != null) {
            data.ceroBeamId = beam.getId();
            data.ceroStartedAt = now;
            data.ceroAstado = astado;
            if (astado) {
                HollowCrown.gathers(player, beam, 0L);
            }
        }
        return null;
    }

    /**
     * The Cero key came up. Gathered at least {@link BleachConfig#CERO_MIN_CHARGE} of the way, the Cero
     * fires now at that share of its strength, and is paid for; less, it fizzles at no cost, and the
     * player is told. One that already fired by itself is only paid for.
     */
    public static void release(Player player, SoulData data, long now) {
        if (!charging(data)) {
            return;
        }
        CeroBeam beam = beam(player, data);
        if (beam == null || beam.isFired()) {
            // Gone, it is forgotten; fired by itself, it is paid for.
            tick(player, data, now);
            return;
        }
        if (!player.isAlive()) {
            cancel(player, data);
            return;
        }
        float share = (now - data.ceroStartedAt) / (float) Math.max(1, beam.chargeTicks());
        if (share < (data.ceroAstado ? 1.0 : BleachConfig.get(BleachConfig.CERO_MIN_CHARGE))) {
            beam.cancel();
            clear(data);
            if (player instanceof ServerPlayer server) {
                server.displayClientMessage(Component.translatable(FIZZLED).withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }
        beam.fireNow(Math.min(1.0F, share));
        // Paid only if it really fired: one whose caster could no longer fire it fizzled instead.
        if (beam.isFired()) {
            paid(player, data, beam, now);
        }
        clear(data);
    }

    /**
     * Lets a gathering Cero fizzle, for free: a screen opened, a devour hold began, the soul stopped being a
     * Hollow or an Arrancar, or its mask came off. One that already fired is paid for instead.
     */
    public static void cancel(Player player, SoulData data) {
        if (!charging(data)) {
            return;
        }
        CeroBeam beam = beam(player, data);
        if (beam != null && beam.isFired()) {
            paid(player, data, beam, player.level().getGameTime());
        } else if (beam != null) {
            beam.cancel();
        }
        clear(data);
    }

    /**
     * Each body tick of a soul with a Cero gathering: a Cero that fired by itself is paid for and the cooldown
     * starts; one that has gone without firing is forgotten; and one still gathering fizzles if the mask
     * cracked fresh since it began, a devour hold is on, the soul is no longer a Menos (an Arrancar always
     * counts as the form it rose from, and a Visored as a Gillian only while {@link VisoredLogic#maskedCero}
     * holds), it sits in Jinzen, the player watches as a spectator, or it is held in a Negación light.
     */
    public static void tick(Player player, SoulData data, long now) {
        if (!charging(data)) {
            return;
        }
        CeroBeam beam = beam(player, data);
        if (beam == null) {
            clear(data);
            return;
        }
        if (beam.isFired()) {
            paid(player, data, beam, now);
            clear(data);
            return;
        }
        // Stamped only by a fresh crack, and strictly after the start, so a crack in the start's own tick came first.
        if (!ArrancarLogic.ceroForm(data).isMenos() || data.devourTargetId >= 0 || data.jinzen() != null
                || data.hollowFreshCrackAt > data.ceroStartedAt || player.isSpectator() || Negacion.held(player)) {
            beam.cancel();
            clear(data);
        } else if (data.ceroAstado) {
            HollowCrown.gathers(player, beam, now - data.ceroStartedAt);
        }
    }

    /** Whether a Cero is gathering, as far as the soul knows. */
    public static boolean charging(SoulData data) {
        return data.ceroBeamId >= 0;
    }

    /**
     * The Cero this form gathers at full strength: the form's damage, width and gather time, and a blast,
     * blocks and knockback that grow with the width, in a Menos's red. A Visored's is {@code [visored.arts]}
     * {@code cero_radius} wide and {@link #VISORED_CRIMSON}. It never locks its aim early.
     */
    public static CeroBeam.Spec spec(SoulData data, HollowTier tier) {
        // Keyed by the Visored, not the mask, so a Cero that fires or is paid for as the mask ends keeps its numbers.
        boolean visored = VisoredLogic.isVisored(data);
        float radius = (float) (visored ? BleachConfig.get(BleachConfig.VISORED_CERO_RADIUS)
                : BleachConfig.get(form(tier).ceroRadius()));
        return new CeroBeam.Spec(damage(data, tier), BleachConfig.get(BleachConfig.CERO_RANGE), radius,
                (float) (radius * BLAST_PER_RADIUS), (float) BleachConfig.get(BleachConfig.CERO_BLAST_SHARE),
                (int) Math.round(radius * BLOCKS_PER_RADIUS), (float) (radius * KNOCKBACK_PER_RADIUS),
                visored ? VISORED_CRIMSON : CeroBeam.MENOS_RED, gatherTicks(data, tier), 0,
                BleachConfig.get(BleachConfig.CERO_BREAKS_BLOCKS));
    }

    /** {@link #spec}, in the shape and the colour its soul gave it, if it made up a Hollow of its own that has one now. */
    public static CeroBeam.Spec shaped(SoulData data, HollowTier tier) {
        CeroBeam.Spec plain = spec(data, tier);
        HollowDesign own = data.hollow().design().orElse(null);
        if (own == null || !OwnGift.shapes(data)) {
            return plain;
        }
        HollowDesign.Cero shape = own.arts().cero();
        return new CeroBeam.Spec(plain.damage() * shape.harm, plain.range() * shape.reach, plain.radius() * shape.width, plain.blastRadius() * shape.width,
                plain.blastShare(), plain.maxBlocks(), plain.knockback(), own.look().power(), Math.max(1, Math.round(plain.chargeTicks() * shape.gather)),
                plain.aimLockTicks(), plain.breaksBlocks());
    }

    /**
     * A fully gathered Cero's damage: the form's own, and more for each square root of maximum reiryoku,
     * up to {@link BleachConfig#CERO_MAX_DAMAGE}; then, for an Arrancar in Resurrección, the release's
     * multiplier, so a released Cero is the one that can pass the cap. The Hollow mobs' damage multiplier
     * is a mob setting and does not reach it. A Visored's is {@code [visored.arts] cero_damage_share} of a
     * Gillian player's at the same maximum reiryoku, whatever the tier asked for, and more from its whole Hollow's horns
     * ({@link FullHollowArts}), and from one that has learned Shinji's trick ({@link MaskLesson}).
     */
    public static float damage(SoulData data, HollowTier tier) {
        if (VisoredLogic.isVisored(data)) {
            return (float) (baseDamage(data, HollowTier.GILLIAN) * BleachConfig.get(BleachConfig.VISORED_CERO_DAMAGE_SHARE)
                    * (FullHollow.in(data) ? BleachConfig.get(BleachConfig.FULL_HOLLOW_CERO_DAMAGE) : 1.0) * (1.0 + MaskLesson.SHINJI.share(data)));
        }
        return (float) (baseDamage(data, tier) * ArrancarLogic.ceroMultiplier(data));
    }

    /**
     * The capped part of a fully gathered Cero's damage, before any release: the form's own, and more for each
     * square root of maximum reiryoku, up to {@link BleachConfig#CERO_MAX_DAMAGE}. A Gran Rey Cero is a multiple
     * of it (see {@link GranReyCero#damage}).
     */
    public static double baseDamage(SoulData data, HollowTier tier) {
        double perRoot = BleachConfig.get(BleachConfig.CERO_DAMAGE_PER_ROOT_REIRYOKU);
        double damage = BleachConfig.get(form(tier).ceroDamage()) + perRoot * Math.sqrt(Math.max(0.0F, data.maxReiryoku()));
        return Math.min(BleachConfig.get(BleachConfig.CERO_MAX_DAMAGE), damage);
    }

    /**
     * The reiryoku a Cero costs when it fires: a share of the maximum ({@code [visored.arts] cero_cost_share} for a
     * Visored's), but never less than the least cost.
     */
    public static float cost(SoulData data) {
        double share = VisoredLogic.isVisored(data) ? BleachConfig.get(BleachConfig.VISORED_CERO_COST_SHARE)
                : BleachConfig.get(BleachConfig.CERO_COST_FRACTION);
        return (float) Math.max(BleachConfig.get(BleachConfig.CERO_MIN_COST), share * data.maxReiryoku());
    }

    /** The ticks this form's Cero takes to gather fully. */
    public static int chargeTicks(HollowTier tier) {
        return BleachConfig.get(form(tier).ceroChargeTicks());
    }

    /** The same for this soul now: its whole Hollow, while that is out, gathers it sooner. */
    private static int gatherTicks(SoulData data, HollowTier tier) {
        return !FullHollow.in(data) ? chargeTicks(tier)
                : (int) Math.max(1L, Math.round(chargeTicks(tier) * BleachConfig.get(BleachConfig.FULL_HOLLOW_CERO_GATHER)));
    }

    /** Whether it could fire one now that needs no gathering: none gathers, the last has had its rest, and it can be paid for. */
    static boolean ready(Player player, SoulData data, long now) {
        return !charging(data) && ArrancarLogic.ceroForm(data).isMenos() && !Negacion.held(player)
                && !player.hasEffect(ModEffects.LIQUID) && player.isAlive() && !player.isSpectator()
                && now - data.lastCeroAt >= BleachConfig.get(BleachConfig.CERO_COOLDOWN_SECONDS) * 20L
                && data.reiryoku() - cost(data) >= ZanpakutoLogic.RESERVE;
    }

    /** The soul's gathering Cero, or null when it has gone (or is not this player's). */
    @Nullable
    private static CeroBeam beam(Player player, SoulData data) {
        return player.level().getEntity(data.ceroBeamId) instanceof CeroBeam beam && beam.owner() == player ? beam : null;
    }

    /**
     * Why a soul whose form gathers no Cero cannot: a Visored is told what it lacks, any other soul that only a
     * Menos can.
     */
    private static Refusal visoredRefusal(SoulData data) {
        if (!VisoredLogic.isVisored(data) || !VisoredLogic.enabled()) {
            return Refusal.NOT_MENOS;
        }
        return VisoredLogic.ceroUnlocked(data) ? Refusal.UNMASKED : Refusal.UNTRAINED;
    }

    /** A plain Hollow gathers no Cero; should one ever be asked for, it is a Gillian's. */
    private static BleachConfig.MenosForm form(HollowTier tier) {
        BleachConfig.MenosForm form = tier.form();
        return form != null ? form : BleachConfig.GILLIAN_FORM;
    }

    /** A Cero fired: its cost, never below the reserve, and the cooldown from now. */
    static void pay(SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(data)));
        data.lastCeroAt = now;
    }

    private static void paid(Player player, SoulData data, CeroBeam beam, long now) {
        if (data.ceroAstado) {
            HollowCrown.fired(player, data, beam, now);
        } else {
            pay(data, now);
        }
    }

    private static void clear(SoulData data) {
        data.ceroBeamId = -1;
        data.ceroAstado = false;
        data.ceroStartedAt = HollowProgress.NEVER;
    }
}
