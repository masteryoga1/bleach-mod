package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.FishboneD;
import io.github.masteryoga1.bleach.entity.HellGate;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowMask;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Fighting Hollows on the server: blows to the mask (a Hollow player's too), a Hollow's bite on a
 * Plus's chain, and what a Hollow's death means, purified or slain. It also settles the first Hollow,
 * Fishbone D, when it dies or its quarry does. A soul devoured by a Hollow player is neither: the
 * devourer was fed already (see {@link DevourEvents}). The rules themselves are in {@link HollowLogic}.
 * What can be done without a connection takes a {@link Player}, so game tests can use mock players.
 */
public final class HollowEvents {
    /** A hit after this many ticks of invulnerability is a fresh one; vanilla only lets it through if it hits harder. */
    private static final int FRESH_HIT_INVULNERABLE_TICKS = 10;
    /** How long, at most, Fishbone D lingers after its quarry dies. */
    private static final int QUARRY_DEATH_LINGER_TICKS = 100;
    private static final int BITE_MESSAGE_INTERVAL_TICKS = 100;

    private HollowEvents() {
    }

    public static void register(IEventBus bus) {
        // Normal priority: after SpiritEvents has cancelled the blows of the unaware and SoulEvents has
        // added Zanjutsu or Hakuda, and before ReiatsuEvents weighs the reiatsu difference.
        bus.addListener(HollowEvents::onIncomingDamage);
        bus.addListener(HollowEvents::onDamageTaken);
        bus.addListener(HollowEvents::onDeath);
        DevourEvents.register(bus);
        Negacion.register(bus);
    }

    /**
     * A blow or arrow that meets the mask before the body hits twice as hard. A fresh one also cracks
     * the mask, stops the Hollow healing and makes it reel, and if the mask was whole, a player's blow
     * may knock a fragment off it (see {@link MaskFragments}). The event fires before the
     * invulnerability check, so a hit inside the invulnerability frames gets the damage but none of
     * the rest. What does no harm, such as a snowball, does nothing to the mask, and neither do the
     * jaws of a Hollow player devouring a soul. A Hollow player's mask is struck in the same way (see
     * {@link #strikePlayerMask}).
     */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (DevourLogic.isDevoured(source) || victim.level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }
        if (victim instanceof Hollow hollow) {
            if (HollowMask.struck(hollow, source)) {
                strikeMask(event, hollow);
            }
        } else if (victim instanceof Player player && HollowPlayerLogic.isHollowPlayer(player)
                && !player.isDamageSourceBlocked(source) && HollowMask.struckPlayer(player, source)) {
            // A blow the Hollow's raised shield takes never reaches the mask behind it.
            strikePlayerMask(event, player);
        }
    }

    /** A blow landed on a Hollow mob's mask. See {@link #onIncomingDamage}. */
    private static void strikeMask(LivingIncomingDamageEvent event, Hollow hollow) {
        event.setAmount(event.getAmount() * (float) BleachConfig.get(BleachConfig.MASK_DAMAGE_MULTIPLIER));
        if (hollow.invulnerableTime <= FRESH_HIT_INVULNERABLE_TICKS) {
            long now = hollow.level().getGameTime();
            boolean fresh = hollow.onMaskStruck(now);
            Entity cause = event.getSource().getEntity();
            if (cause instanceof ServerPlayer player) {
                Milestones.grant(player, Milestones.MASK_STRIKE);
                ZanpakutoEvents.onMaskStrike(player);
            }
            // Machines that swing for a player break no fragments off.
            if (fresh && cause instanceof Player player && !(player instanceof FakePlayer)) {
                MaskFragments.onFreshCrack(player, hollow, now);
            }
        }
    }

    /**
     * A blow landed on a Hollow player's mask: it hits harder, though less so than on a Hollow mob's. A
     * fresh one on a whole mask also cracks it, stops the Hollow regenerating for a while, and is heard,
     * and counts as a strike to the mask for whoever landed it. No fragment breaks off a player's mask.
     */
    private static void strikePlayerMask(LivingIncomingDamageEvent event, Player victim) {
        event.setAmount(event.getAmount() * (float) BleachConfig.get(BleachConfig.HOLLOW_PLAYER_MASK_DAMAGE_MULTIPLIER));
        if (victim.invulnerableTime > FRESH_HIT_INVULNERABLE_TICKS
                || !HollowBody.onMaskStruck(SoulLogic.get(victim), victim.level().getGameTime())) {
            return;
        }
        SpiritSenses.play(victim, ModSounds.MASK_CRACK.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            Milestones.grant(attacker, Milestones.MASK_STRIKE);
        }
    }

    /**
     * Fires only for hits that got past shields and invulnerability frames. Hit XP is given in
     * {@link SoulEvents}. The jaws of a devouring Hollow player bite no chain and count no blow.
     */
    private static void onDamageTaken(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0.0F || event.getEntity().level().isClientSide()
                || DevourLogic.isDevoured(event.getSource())) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Entity cause = event.getSource().getEntity();
        if (cause instanceof Hollow) {
            bite(victim);
        } else if (victim instanceof Hollow hollow && cause instanceof Player player && SoulLogic.hasSoul(player)
                && !HollowPack.bit(event.getSource())) {
            countBodyHit(player, hollow);
            ZanpakutoEvents.onHollowStruck(player, event.getSource());
            ZanpakutoEvents.onHollowCut(player, hollow, event.getSource(), hollow.level().getGameTime());
        }
    }

    /** A Hollow's bite gnaws at the chain of a Plus, spirit or player. */
    private static void bite(LivingEntity victim) {
        if (victim instanceof PlusSpirit plus) {
            HollowLogic.biteChain(plus.soul());
        } else if (victim instanceof Player player && SoulLogic.hasSoul(player)) {
            SoulData data = SoulLogic.get(player);
            if (data.state() != SoulState.PLUS || !HollowLogic.biteChain(data)) {
                return;
            }
            long now = player.level().getGameTime();
            if (now - data.lastBiteMessageAt >= BITE_MESSAGE_INTERVAL_TICKS) {
                data.lastBiteMessageAt = now;
                player.displayClientMessage(Component.translatable("message.bleach.chain_bitten")
                        .withStyle(ChatFormatting.DARK_RED), true);
            }
        }
    }

    /** Five blows in a row that land on a Hollow's body and not its mask, and the soul is told where to aim. Once. */
    private static void countBodyHit(Player player, Hollow hollow) {
        SoulData data = SoulLogic.get(player);
        if (hollow.wasMaskStruckAt(hollow.level().getGameTime())) {
            data.bodyHitsWithoutMask = 0;
            return;
        }
        if (++data.bodyHitsWithoutMask >= HollowLogic.MASK_HINT_HITS && !data.hunt().maskHinted()) {
            data.bodyHitsWithoutMask = 0;
            data.setHunt(data.hunt().withMaskHinted(true));
            player.sendSystemMessage(Component.translatable("message.bleach.mask_hint")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /**
     * After {@link PlusEvents}, which may have saved a Plus. A Hollow killed by a player is purified or
     * slain, unless a Hollow player devoured it; Fishbone D's death settles its quarry's first Hollow; a
     * player's death may end the first Hollow too, and a Hollow player killed by another is worth
     * reiryoku like a Hollow mob.
     */
    private static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        if (victim instanceof Hollow hollow) {
            onHollowDeath(hollow, source);
        } else if (victim instanceof Player player) {
            if (player instanceof ServerPlayer quarry) {
                endFirstHollowFor(quarry);
            }
            onHollowPlayerDeath(player, source);
        }
    }

    private static void onHollowDeath(Hollow hollow, DamageSource source) {
        if (hollow.arenaFoe() != null) {
            // Nor one of the arena's: its wave is worth something, and counts it.
            return;
        }
        if (hollow.isPractice()) {
            // Nothing a slain Hollow gives: no count, growth, experience, soul or bait's tally; its trial counts it.
            FieldTrialEvents.onPracticeDeath(hollow, source);
            return;
        }
        // A devoured Hollow is eaten, not purified or slain: its devourer was fed in DevourEvents.
        if (!DevourLogic.isDevoured(source) && source.getEntity() instanceof Player killer && !hollow.isPurifying()
                && !hollow.isHellbound()) {
            boolean purified = false;
            if (!SoulLogic.hasSoul(killer)) {
                // No soul to grow, but the experience a Hollow is worth is still the killer's.
                killer.giveExperiencePoints(hollow.kind().xp);
            } else if (HollowLogic.purifies(source, SoulLogic.get(killer), hollow.level().getGameTime())) {
                // No blade washes a sinner's sins away: the Gate of Hell takes it instead, with no soul set free. One
                // whose Gate cannot rise is purified as any Hollow.
                boolean gate = hollow.isSinner() && hollow.level() instanceof ServerLevel server
                        && HellGate.open(server, hollow, killer);
                if (!gate) {
                    hollow.startPurification();
                }
                ItemStack weapon = source.getWeaponItem();
                onPurified(killer, hollow, weapon != null ? weapon : ItemStack.EMPTY);
                purified = true;
            } else {
                onSlain(killer, hollow);
                if (HollowLogic.destroysSouls(source)) {
                    QuincyEvents.onSoulDestroyed(killer, hollow);
                }
            }
            if (SoulLogic.hasSoul(killer)) {
                // Last, as it writes over what the Hollow's end put on the action bar.
                Orders.felled(killer, hollow, source);
                Missions.felled(killer, hollow, source);
            }
            for (ServerPlayer helper : TookPart.others(hollow, killer)) {
                TookPart.tell(helper, hollow);
                // Purified by one who could have done it, and slain by any other.
                if (purified && HollowLogic.canPurify(SoulLogic.get(helper), hollow.level().getGameTime())) {
                    creditPurified(helper, hollow);
                } else {
                    onSlain(helper, hollow);
                }
                Orders.helpedFell(helper, hollow);
                Missions.felled(helper, hollow, source);
            }
        } else if (DevourLogic.isDevoured(source) && source.getEntity() instanceof Player devourer && !hollow.isPurifying() && !hollow.isHellbound()) {
            // The meal is the devourer's alone, but whoever had worn it down has slain it as far as it goes.
            for (ServerPlayer helper : TookPart.others(hollow, devourer)) {
                TookPart.tell(helper, hollow);
                onSlain(helper, hollow);
                Missions.felled(helper, hollow, source);
            }
        }
        if (hollow instanceof FishboneD fishbone) {
            settleFirstHollow(fishbone);
        }
        BaitEvents.onHollowDeath(hollow, source);
    }

    /**
     * A soul purified a Hollow: its reiryoku grows by half as much again as for slaying it, and it
     * trains Zanjutsu, and a nameless Asauchi that did it bonds. The purified soul's light eases the
     * Hollow poison of Quincy nearby. Called once the Hollow has started to dissolve; techniques that
     * purify (Getsuga Tenshō) come through here too. A sinner the Gate of Hell took instead counts the
     * same, but sets no light free, and its killer is told of the Gate and earns its advancement.
     */
    public static void onPurified(Player killer, Hollow hollow, ItemStack weapon) {
        creditPurified(killer, hollow);
        SoulLogic.addStatXp(killer, SoulLogic.get(killer), Stat.ZANJUTSU, BleachConfig.get(BleachConfig.PURIFICATION_ZANJUTSU_XP));
        killer.displayClientMessage(hollow.isHellbound()
                ? Component.translatable("message.bleach.hollow.hell_gate").withStyle(ChatFormatting.DARK_RED)
                : Component.translatable("message.bleach.hollow.purified").withStyle(ChatFormatting.AQUA), true);
        ZanpakutoEvents.onPurified(killer, hollow, weapon);
        if (!hollow.isHellbound() && hollow.level() instanceof ServerLevel level) {
            QuincyEvents.onPurifiedNearby(level, hollow.position());
        }
    }

    /** What a soul that purified a Hollow has of it, and all who had a part in it alike: growth, its count, experience and advancements. */
    private static void creditPurified(Player soul, Hollow hollow) {
        SoulData data = SoulLogic.get(soul);
        SoulLogic.grow(data, HollowLogic.killGrowth(hollow.soul().maxReiryoku(), data.maxReiryoku(), true));
        data.setHunt(data.hunt().withPurified(data.hunt().purified() + 1));
        soul.giveExperiencePoints(hollow.kind().xp);
        if (soul instanceof ServerPlayer player) {
            Milestones.grant(player, Milestones.PURIFIED);
            if (hollow.isHellbound()) {
                Milestones.grant(player, Milestones.HELL_GATE);
            }
            if (hollow instanceof FishboneD) {
                Milestones.grant(player, Milestones.FISHBONE_D);
            }
        }
    }

    /**
     * A soul destroyed a Hollow without purifying it: its reiryoku still grows. A Heilig Pfeil
     * destroys the soul itself as well (see {@link QuincyEvents#onSoulDestroyed}).
     */
    static void onSlain(Player killer, Hollow hollow) {
        SoulData data = SoulLogic.get(killer);
        SoulLogic.grow(data, HollowLogic.killGrowth(hollow.soul().maxReiryoku(), data.maxReiryoku(), false));
        data.setHunt(data.hunt().withSlain(data.hunt().slain() + 1));
        killer.giveExperiencePoints(hollow.kind().xp);
    }

    /**
     * A Gillian worn down by a soul's blows has got away into the sky, which is how such a giant is mostly beaten: as good as
     * slain, for that soul and all who had a part in it. One killed on its way up never comes here.
     *
     * @param by who wore it down, or null if it has left the game since
     */
    public static void onDrivenOff(Hollow giant, @Nullable ServerPlayer by) {
        List<ServerPlayer> souls = new ArrayList<>(TookPart.others(giant, by));
        if (by != null && SoulLogic.hasSoul(by)) {
            souls.add(by);
        }
        for (ServerPlayer soul : souls) {
            onSlain(soul, giant);
            Orders.helpedFell(soul, giant);
            Missions.felled(soul, giant, giant.getLastDamageSource());
        }
    }

    /**
     * A Hollow or Arrancar player killed by another player is worth as much as a Hollow of their
     * reiatsu, but grows the killer's reiryoku only once in a while: they come back as they were. A
     * Quincy's arrow counts the soul as destroyed. A Hollow purified by the blow comes back as a soul
     * (see {@link HollowBody#markPurifiedOnDeath}). An Arrancar is never purified: it counts as slain.
     * One devoured counts for nothing here: its devourer was fed already, and it is never purified.
     */
    private static void onHollowPlayerDeath(Player victim, DamageSource source) {
        if (DevourLogic.isDevoured(source) || !(source.getEntity() instanceof Player killer) || killer == victim
                || !SoulLogic.hasSoul(killer) || !SoulLogic.hasSoul(victim)) {
            return;
        }
        SoulData victimData = SoulLogic.get(victim);
        if (victimData.state() != SoulState.HOLLOW && victimData.state() != SoulState.ARRANCAR) {
            return;
        }
        SoulData data = SoulLogic.get(killer);
        long now = killer.level().getGameTime();
        boolean purified = victimData.state() == SoulState.HOLLOW && HollowLogic.purifies(source, data, now);
        if (purified) {
            HollowBody.markPurifiedOnDeath(victimData);
        }
        HuntRecord hunt = data.hunt();
        if (HollowLogic.playerKillGrows(hunt, now)) {
            SoulLogic.grow(data, HollowLogic.killGrowth(victimData.maxReiryoku(), data.maxReiryoku(), purified));
            hunt = hunt.withLastPlayerKillGrowthAt(now);
        }
        data.setHunt(purified ? hunt.withPurified(hunt.purified() + 1) : hunt.withSlain(hunt.slain() + 1));
        if (!purified && HollowLogic.destroysSouls(source)) {
            QuincyEvents.onHollowPlayerDestroyed(killer, victim);
        }
    }

    /**
     * Fishbone D died, whatever killed it: its quarry has met its first Hollow, and if still standing
     * has lived through it. Whoever purified it was told so in {@link #onPurified}.
     */
    private static void settleFirstHollow(FishboneD fishbone) {
        UUID quarryId = fishbone.quarry();
        MinecraftServer server = fishbone.getServer();
        ServerPlayer quarry = quarryId == null || server == null ? null : server.getPlayerList().getPlayer(quarryId);
        if (quarry == null || !SoulLogic.hasSoul(quarry)) {
            return;
        }
        SoulData data = SoulLogic.get(quarry);
        if (fishbone.getUUID().equals(data.firstHollowId)) {
            data.firstHollowId = null;
        }
        // A quarry whose first Hollow was already settled (it died to this one, or it was settled before) is
        // told nothing, as when one retreats.
        boolean settled = data.hunt().firstHollowDone();
        data.setHunt(data.hunt().withFirstHollowDone(true));
        if (!settled && quarry.isAlive()) {
            quarry.sendSystemMessage(Component.translatable("message.bleach.first_hollow.survived")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            Milestones.grant(quarry, Milestones.FIRST_HOLLOW);
        }
    }

    /**
     * The quarry died while Fishbone D hunted it, within its reach: the first Hollow is over all the
     * same (in canon, the way a soul becomes a Plus), and Fishbone D slips away soon after, without a
     * word. One that lost its quarry, or had already gone, settles nothing; it comes back.
     */
    private static void endFirstHollowFor(ServerPlayer quarry) {
        if (!SoulLogic.hasSoul(quarry)) {
            return;
        }
        SoulData data = SoulLogic.get(quarry);
        FishboneD fishbone = GargantaEvents.firstHollowOf(quarry, data);
        double range = FishboneD.QUARRY_RANGE;
        if (fishbone == null || fishbone.distanceToSqr(quarry) > range * range) {
            return;
        }
        fishbone.cutShort(QUARRY_DEATH_LINGER_TICKS);
        data.firstHollowId = null;
        data.setHunt(data.hunt().withFirstHollowDone(true));
    }
}
