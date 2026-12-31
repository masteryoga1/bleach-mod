package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Yammy;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The rules of the Arrancar NPCs, pure: the ranks and souls they are given, whom they hunt and come for, how many
 * come with a Privaron Espada, when a beaten one is recalled, and their Cero and Bala. The numbers come from
 * {@code [arrancar.npc]} and its two kinds, read each time, so a changed config reaches them at once.
 *
 * <p>No NPC is seated but a named Espada, who holds his own, which the server's roster of Arrancar players never
 * deals: the other seats are its, and any other NPC given a seat holds the Privaron number of it instead
 * ({@link #unseated}).
 */
public final class ArrancarNpcLogic {
    private ArrancarNpcLogic() {
    }

    // ---- Rank and soul ----

    /**
     * The numbers of this kind: a Privaron Espada's own section, which an Espada seat shares, though a named Espada
     * reads his row's ({@code NamedEspada.Row#numbers}), else a Número's (which also stands for none).
     */
    public static BleachConfig.ArrancarNpcKind numbers(ArrancarRank.Kind kind) {
        return kind == ArrancarRank.Kind.PRIVARON || kind == ArrancarRank.Kind.ESPADA ? BleachConfig.ARRANCAR_NPC_PRIVARON
                : BleachConfig.ARRANCAR_NPC_NUMERO;
    }

    /** A Número of 11 to 99, at random. */
    public static ArrancarRank rollNumero(RandomSource random) {
        return new ArrancarRank(ArrancarRank.FIRST_NUMERO + random.nextInt(ArrancarRank.LAST_NUMERO
                - ArrancarRank.FIRST_NUMERO + 1), 0);
    }

    /**
     * Releases a named Espada's soul, as an Arrancar player's Resurrección does its own, so the player arts' rules give
     * his Hierro, Sonído and Bala their released numbers. Never saved, as the flag is not, so every body begins sealed.
     */
    public static void release(SoulData soul) {
        soul.resurreccionActive = true;
    }

    /** A Privaron Espada of 100 to 109, at random: the mark of whichever seat it lost. */
    public static ArrancarRank rollPrivaron(RandomSource random) {
        return new ArrancarRank(0, ArrancarRank.PRIVARON_BASE + random.nextInt(ArrancarRank.SEATS));
    }

    /**
     * An Espada seat s becomes the Privaron 100 + s % 10 (seat 4 is 104, seat 10 is 100), keeping any Número;
     * anything else is returned unchanged.
     */
    public static ArrancarRank unseated(ArrancarRank rank) {
        if (rank.kind() != ArrancarRank.Kind.ESPADA) {
            return rank;
        }
        return new ArrancarRank(rank.numero(), ArrancarRank.privaronNumber(rank.seat()));
    }

    /**
     * The form an Arrancar of this kind rose from, for a roll in [0, 1): below its {@code gillian_share} a Gillian,
     * below that and its {@code vasto_lorde_share} together a Vasto Lorde, else an Adjuchas.
     */
    public static HollowTier rollOrigin(ArrancarRank.Kind kind, double roll) {
        BleachConfig.ArrancarNpcKind numbers = numbers(kind);
        double gillian = BleachConfig.get(numbers.gillianShare());
        if (roll < gillian) {
            return HollowTier.GILLIAN;
        }
        if (roll < gillian + BleachConfig.get(numbers.vastoLordeShare())) {
            return HollowTier.VASTO_LORDE;
        }
        return HollowTier.ADJUCHAS;
    }

    /**
     * The maximum reiryoku an Arrancar of this kind is given, for a roll in [0, 1): evenly between its kind's
     * bounds (a highest below the lowest counts as the lowest), never as much as the weakest of the
     * ten Espada has (Yammy's 1,500), and at least 1.
     */
    public static float rollMaxReiryoku(ArrancarRank.Kind kind, double roll) {
        BleachConfig.ArrancarNpcKind numbers = numbers(kind);
        double low = BleachConfig.get(numbers.minMaxReiryoku());
        double high = Math.max(low, BleachConfig.get(numbers.maxMaxReiryoku()));
        double rolled = Mth.lerp(Mth.clamp(roll, 0.0, 1.0), low, high);
        // Below the Diez, so even a strong NPC's reiryoku says it could not have kept a seat.
        double below = Yammy.ROW.maxReiryoku() - 1.0;
        return (float) Math.max(1.0, Math.min(rolled, below));
    }

    // ---- Prey ----

    /**
     * Whether Arrancar hunt a player with this soul: an aware Human (or any, with {@code huntUnaware}), a Shinigami,
     * an Academy student; never a Plus or another Rukongai soul; a Hollow, or an Arrancar below the Espada, only with
     * {@code huntHollowPlayers}. A seated Espada never, nor a soul in a gigai.
     */
    public static boolean huntsSoul(SoulData data, boolean huntHollowPlayers, boolean huntUnaware) {
        return switch (data.state()) {
            case HUMAN -> SoulLogic.isAware(data) || huntUnaware;
            case SHINIGAMI -> !SoulForm.hidden(data);
            // No Arrancar in canon hunts the souls of the dead; they are a Hollow's meal, not an Arrancar's quarry.
            case PLUS -> false;
            case RUKONGAI -> ShinigamiLogic.isStudent(data) && !SoulForm.hidden(data);
            case HOLLOW -> huntHollowPlayers;
            // Lower ranks defer to an Espada, or fear one, whatever the server lets them hunt.
            case ARRANCAR -> huntHollowPlayers && ArrancarRank.of(data).kind() != ArrancarRank.Kind.ESPADA;
        };
    }

    /**
     * Whether Arrancar hunt this creature: only a living player in neither creative nor spectator mode, with a soul
     * they hunt ({@link #huntsSoul}, by {@code [hollows] hunt_hollow_players} and {@code hunt_unaware}).
     */
    public static boolean isPrey(LivingEntity target) {
        if (!(target instanceof Player player) || !player.isAlive() || player.isCreative() || player.isSpectator()
                || !SoulLogic.hasSoul(player)) {
            return false;
        }
        return huntsSoul(SoulLogic.get(player), BleachConfig.get(BleachConfig.HUNT_HOLLOW_PLAYERS),
                BleachConfig.get(BleachConfig.HUNT_UNAWARE));
    }

    /** As {@link #isPrey(LivingEntity)}; a resident of Las Noches hunts no Arrancar player, whatever the server allows. */
    public static boolean isPrey(LivingEntity target, boolean resident) {
        return isPrey(target) && !(resident && SoulLogic.get((Player) target).state() == SoulState.ARRANCAR);
    }

    /** Whether Arrancar may come through a Garganta for this soul: one they hunt, with at least {@code min_reiatsu}. */
    public static boolean mayComeFor(SoulData drawer) {
        return huntsSoul(drawer, BleachConfig.get(BleachConfig.HUNT_HOLLOW_PLAYERS),
                BleachConfig.get(BleachConfig.HUNT_UNAWARE))
                && drawer.maxReiryoku() >= BleachConfig.get(BleachConfig.ARRANCAR_NPC_MIN_REIATSU);
    }

    /**
     * Whether an arrival for a soul this strong is a Privaron Espada and its Fracción, for a roll in [0, 1): it needs
     * {@code group_min_reiatsu}, and the roll below {@code group_share}.
     */
    public static boolean bringsGroup(float drawerMaxReiryoku, double roll) {
        return drawerMaxReiryoku >= BleachConfig.get(BleachConfig.ARRANCAR_NPC_GROUP_MIN_REIATSU)
                && roll < BleachConfig.get(BleachConfig.ARRANCAR_NPC_GROUP_SHARE);
    }

    /** How many Números a Privaron Espada brings: {@code fraccion_min} to {@code fraccion_max}, at random. */
    public static int fraccionCount(RandomSource random) {
        int min = BleachConfig.get(BleachConfig.ARRANCAR_NPC_FRACCION_MIN);
        int max = Math.max(min, BleachConfig.get(BleachConfig.ARRANCAR_NPC_FRACCION_MAX));
        return min + random.nextInt(max - min + 1);
    }

    // ---- The recall ----

    /**
     * Whether a beaten Privaron Espada is recalled now, for its one roll in [0, 1): recalls are on, it has not
     * rolled before, its health is at or below {@code recall_health} of its maximum, and the roll is below
     * {@code recall_chance}.
     */
    public static boolean shouldRecall(float health, float maxHealth, boolean rolled, double roll) {
        return BleachConfig.get(BleachConfig.ARRANCAR_NPC_RECALL) && !rolled
                && health <= BleachConfig.get(BleachConfig.ARRANCAR_NPC_RECALL_HEALTH) * maxHealth
                && roll < BleachConfig.get(BleachConfig.ARRANCAR_NPC_RECALL_CHANCE);
    }

    // ---- Arts ----

    /**
     * An Arrancar NPC's Cero: the Cero of the form its soul rose from ({@link HollowCero#spec}), with its numbers' damage
     * (times {@code damage_multiplier}) and gather, the NPCs' reach and aim lock, and blasting blocks only where
     * {@code mayBreak} (never for a resident of Las Noches), {@code [arrancar.npc] cero_breaks_blocks} and
     * {@code [menos] cero_breaks_blocks} allow. The width, the blast, the blocks, the knockback and the red stay the form's.
     */
    public static CeroBeam.Spec ceroSpec(SoulData soul, BleachConfig.ArrancarNpcKind numbers, boolean mayBreak) {
        CeroBeam.Spec form = HollowCero.spec(soul, ArrancarLogic.origin(soul));
        float damage = (float) (BleachConfig.get(numbers.ceroDamage())
                * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER));
        boolean breaksBlocks = mayBreak && BleachConfig.get(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS)
                && BleachConfig.get(BleachConfig.CERO_BREAKS_BLOCKS);
        return new CeroBeam.Spec(damage, BleachConfig.get(BleachConfig.ARRANCAR_NPC_CERO_RANGE), form.radius(),
                form.blastRadius(), form.blastShare(), form.maxBlocks(), form.knockback(), form.colour(),
                BleachConfig.get(numbers.ceroChargeTicks()), BleachConfig.get(BleachConfig.ARRANCAR_NPC_CERO_AIM_LOCK_TICKS),
                breaksBlocks);
    }

    /**
     * A named Espada's Gran Rey Cero: the beam of {@code [arrancar.gran_rey_cero]}, its reach, width, blast, blocks and
     * knockback, dealing its {@code damage_multiplier} times his numbers' Cero (no more than its {@code max_damage}) times
     * {@code [arrancar.npc] damage_multiplier}, gathered as long as a soul of his origin gathers one
     * ({@link GranReyCero#chargeTicks}), in this colour, its aim locked for {@code [bosses.espada]
     * gran_rey_cero_aim_lock_ticks}, and blasting blocks only where {@code mayBreak}, its own {@code breaks_blocks} and
     * {@code [arrancar.npc] cero_breaks_blocks} allow ({@code [menos] cero_breaks_blocks} is asked as it bursts).
     */
    public static CeroBeam.Spec granReyCeroSpec(SoulData soul, BleachConfig.ArrancarNpcKind numbers, int colour,
                                                boolean mayBreak) {
        double grand = Math.min(BleachConfig.get(BleachConfig.GRAN_REY_CERO_MAX_DAMAGE),
                BleachConfig.get(BleachConfig.GRAN_REY_CERO_DAMAGE_MULTIPLIER) * BleachConfig.get(numbers.ceroDamage()));
        boolean breaksBlocks = mayBreak && BleachConfig.get(BleachConfig.GRAN_REY_CERO_BREAKS_BLOCKS)
                && BleachConfig.get(BleachConfig.ARRANCAR_NPC_CERO_BREAKS_BLOCKS);
        return new CeroBeam.Spec((float) (grand * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER)),
                BleachConfig.get(BleachConfig.GRAN_REY_CERO_RANGE),
                (float) BleachConfig.get(BleachConfig.GRAN_REY_CERO_RADIUS),
                (float) BleachConfig.get(BleachConfig.GRAN_REY_CERO_BLAST_RADIUS),
                (float) BleachConfig.get(BleachConfig.CERO_BLAST_SHARE),
                BleachConfig.get(BleachConfig.GRAN_REY_CERO_MAX_BLOCKS),
                (float) BleachConfig.get(BleachConfig.GRAN_REY_CERO_KNOCKBACK), colour, GranReyCero.chargeTicks(soul),
                BleachConfig.get(BleachConfig.ESPADA_GRAN_REY_CERO_AIM_LOCK_TICKS), breaksBlocks);
    }

    /** An Arrancar NPC's Bala: a player's of the same soul ({@link Bala#spec}), its damage times damage_multiplier. */
    public static CeroBeam.Spec balaSpec(SoulData soul) {
        CeroBeam.Spec bala = Bala.spec(soul);
        float damage = (float) (bala.damage() * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER));
        return new CeroBeam.Spec(damage, bala.range(), bala.radius(), bala.blastRadius(), bala.blastShare(),
                bala.maxBlocks(), bala.knockback(), bala.colour(), bala.chargeTicks(), bala.aimLockTicks(),
                bala.breaksBlocks());
    }
}
