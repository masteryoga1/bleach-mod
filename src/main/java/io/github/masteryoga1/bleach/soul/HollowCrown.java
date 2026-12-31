package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.registry.PowerTint;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;

/**
 * The crown of Hueco Mundo, which was Baraggan's before Aizen came: a Vasto Lorde that never gave up its mask takes it once it has
 * devoured many Hollows more as one, one of its own kind among them, and has beaten the old king. It wears it for good, and with it
 * come a harder body, stronger claws and gifts, a quicker and greater regrowth, a bigger pack, for which any common Hollow kneels
 * at once, and none of which hunt it, and the Cero Astado: a black Cero from between the horns, on sneak and the Cero key.
 *
 * <p>The meals are counted by {@link MenosEvolution}, the crown is on the soul's {@link HollowPowers}. A Vasto Lorde that becomes an
 * Arrancar keeps it on its record only. The Cero Astado gathers, fires and fizzles as a Cero ({@link HollowCero}), but is full or
 * nothing.
 */
public final class HollowCrown {
    public static final ResourceKey<DamageType> ASTADO = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("cero_astado"));
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(ASTADO, false, Integer.MAX_VALUE);
    private static final PowerTint TINT = PowerTint.black(CeroBeam.ASTADO_EDGE);
    private static final String MESSAGE = "message.bleach.crown.";
    private static final int LOOKS = 20, DRAWN = 6;
    /** Its beam against the Cero of the same form. */
    private static final float WIDER = 1.5F;

    private HollowCrown() {
    }

    // ---- Who wears it ----

    /** Whether this soul is a Vasto Lorde that wears the crown. */
    public static boolean wears(SoulData data) {
        return data.hollow().powers().crowned() && HollowTier.of(data) == HollowTier.VASTO_LORDE;
    }

    /** Whether it has devoured enough for the crown since it became a Vasto Lorde, some of them Vasto Lordes too. */
    public static boolean fed(SoulData data) {
        HollowProgress.Evolution road = data.hollow().evolution();
        return HollowTier.of(data) == HollowTier.VASTO_LORDE && road.tierHollows() >= BleachConfig.get(BleachConfig.CROWN_HOLLOWS)
                && road.tierMenos() >= BleachConfig.get(BleachConfig.CROWN_VASTO_LORDES);
    }

    /** One tick of a Hollow player: now and then it is asked whether it may be crowned, as the old king may have been beaten long before. */
    public static void tick(Player player, SoulData data) {
        if (player.tickCount % LOOKS == 0 && player instanceof ServerPlayer server && !data.hollow().powers().crowned() && fed(data)
                && (!BleachConfig.get(BleachConfig.CROWN_BARAGGAN) || Milestones.has(server, Milestones.BARAGGAN))) {
            crown(server, data);
        }
    }

    /** It is king. Public for the command and the tests. */
    public static void crown(Player player, SoulData data) {
        data.setHollow(data.hollow().withPowers(data.hollow().powers().withCrown(true).withAstadoReadyAt(HollowProgress.NEVER)));
        HollowBody.reconcile(player, data);
        player.setHealth(player.getMaxHealth());
        PowerLooks.release(player, TINT, PowerLooks.BANKAI);
        PowerLooks.aura(player, TINT, 1.2F, 100);
        SpiritSenses.play(player, ModSounds.HOLLOW_CROWN.get(), SoundSource.PLAYERS, 2.0F, 1.0F, false);
        player.sendSystemMessage(Component.translatable(MESSAGE + "won", Component.keybind("key.sneak"), Component.keybind("key.bleach.cero"))
                .withStyle(ChatFormatting.RED));
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.CROWN);
        }
        AspectEvents.sync(player, data);
    }

    /** The crown is gone, and so are the meals that won it. For the command. */
    public static void uncrown(Player player, SoulData data) {
        data.setHollow(data.hollow().withPowers(data.hollow().powers().withCrown(false))
                .withEvolution(data.hollow().evolution().withTierHollows(0).withTierMenos(0)));
        HollowBody.reconcile(player, data);
        AspectEvents.sync(player, data);
    }

    // ---- What it gives ----

    /** This share or number, times what the crown makes of it for a soul that wears it. */
    static double claws(SoulData data) {
        return wears(data) ? BleachConfig.get(BleachConfig.CROWN_CLAWS) : 1.0;
    }

    static double health(SoulData data) {
        return wears(data) ? BleachConfig.get(BleachConfig.CROWN_HEALTH) : 0.0;
    }

    static double gifts(SoulData data) {
        return wears(data) ? BleachConfig.get(BleachConfig.CROWN_GIFTS) : 1.0;
    }

    /** What is left of the rest after a gift or a regrowth. */
    static double rest(SoulData data) {
        return wears(data) ? BleachConfig.get(BleachConfig.CROWN_REST) : 1.0;
    }

    // ---- The Cero Astado ----

    /** What it does: so many times its bearer's Cero, up to the most a Gran Rey Cero does. */
    public static float damage(SoulData data) {
        return (float) Math.min(BleachConfig.get(BleachConfig.GRAN_REY_CERO_MAX_DAMAGE),
                BleachConfig.get(BleachConfig.ASTADO_DAMAGE) * HollowCero.damage(data, HollowTier.VASTO_LORDE));
    }

    public static float cost(SoulData data) {
        return (float) (BleachConfig.get(BleachConfig.ASTADO_COST) * data.maxReiryoku());
    }

    static CeroBeam.Spec spec(SoulData data) {
        CeroBeam.Spec plain = HollowCero.spec(data, HollowTier.VASTO_LORDE);
        return new CeroBeam.Spec(damage(data), BleachConfig.get(BleachConfig.GRAN_REY_CERO_RANGE), plain.radius() * WIDER, plain.blastRadius() * WIDER,
                plain.blastShare(), (int) (plain.maxBlocks() * WIDER), plain.knockback() * WIDER, CeroBeam.ASTADO_EDGE,
                BleachConfig.get(BleachConfig.ASTADO_GATHER_TICKS), 0, plain.breaksBlocks());
    }

    /** Seconds until its horns may gather another, or 0. */
    public static long secondsLeft(SoulData data, long now) {
        return Math.max(0L, (data.hollow().powers().astadoReadyAt() - now + 19L) / 20L);
    }

    /** It gathers, for so many ticks by now: heard as it begins, and seen drawn in from all about to where it grows. */
    static void gathers(Player player, CeroBeam beam, long age) {
        if (age == 0L) {
            SpiritSenses.play(player, ModSounds.ASTADO_GATHER.get(), SoundSource.PLAYERS, 2.0F, 1.0F, false);
        }
        if (age % DRAWN == 0L && player.level() instanceof ServerLevel level) {
            PowerLooks.gatherAt(level, beam.position(), TINT, 1.2F, DRAWN);
        }
    }

    /** It fired: paid for, and its horns rest. */
    static void fired(Player player, SoulData data, CeroBeam beam, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(data)));
        data.lastCeroAt = now;
        data.setHollow(data.hollow().withPowers(data.hollow().powers().withAstadoReadyAt(now + BleachConfig.get(BleachConfig.ASTADO_REST_SECONDS) * 20L)));
        if (player.level() instanceof ServerLevel level) {
            GranReyCero.shown(level, beam, SoundSource.PLAYERS);
        }
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.CERO_ASTADO);
        }
        AspectEvents.sync(player, data);
    }

    // ---- Telling ----

    /** The soul screen's row for a Vasto Lorde: what it still lacks, or what the crown lets it do. */
    public static Component screenLine(SoulData data, Component sneak, Component cero) {
        HollowProgress.Evolution road = data.hollow().evolution();
        return wears(data) ? Component.translatable("screen.bleach.soul.crown", sneak, cero)
                : fed(data) ? Component.translatable("screen.bleach.soul.crown.last")
                : Component.translatable("screen.bleach.soul.crown.road", road.tierHollows(), BleachConfig.get(BleachConfig.CROWN_HOLLOWS),
                        road.tierMenos(), BleachConfig.get(BleachConfig.CROWN_VASTO_LORDES));
    }
}
