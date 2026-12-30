package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Sternritter's medallions, which take a Bankai from the soul that has called it out. A stolen one cannot be released
 * until it is back: when the thief falls, with Shin'eiyaku ({@link #cure}), by command, or by itself after
 * {@code [wandenreich] medallion_days}. Hollow power is poison to a Quincy, so a medallion cannot hold a Bankai with any in
 * it: a constant release's, as Tensa Zangetsu is, one called out behind a Hollow's mask, or one with Shin'eiyaku in it.
 */
public final class Medallion {
    private static final long DAY = 24_000L;
    /** How long a Shin'eiyaku keeps a Bankai from every medallion. */
    public static final long SAFE_TICKS = DAY;

    /** A theft whose thief was felled while the soul it robbed was away. */
    private record Felled(UUID thief, UUID from) {
    }

    /** All such thefts, until the server stops. */
    private static final Set<Felled> FELLED = new HashSet<>();

    private Medallion() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Medallion::onPlayerTick);
        bus.addListener(Medallion::onLoggedIn);
        bus.addListener(ServerStoppedEvent.class, event -> FELLED.clear());
    }

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.MEDALLION);
    }

    /** Whether this soul's Bankai is stolen. Both sides. */
    public static boolean stolen(SoulData data) {
        return data.zanpakuto().bankai().theft().stolen();
    }

    /** Whether this soul has a Bankai out that is its own, for a medallion to go for. */
    public static boolean tempts(ServerPlayer soul) {
        if (!enabled() || !soul.isAlive() || !HollowPlayerLogic.survivalRules(soul)) {
            return false;
        }
        SoulData data = SoulLogic.get(soul);
        return !stolen(data) && BankaiForms.inBankai(soul, data);
    }

    /** Whether there is Hollow power in the Bankai this soul has out, or was until lately: no medallion holds it. */
    public static boolean poisoned(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        return ZanpakutoItem.blade(soul.getMainHandItem()).constant() || VisoredLogic.isMasked(data)
                || data.zanpakuto().bankai().theft().safe(soul.level().getGameTime());
    }

    /** This Sternritter's medallion takes the Bankai this soul has out. False, and nothing is taken, if it cannot. */
    public static boolean take(Sternritter thief, ServerPlayer soul) {
        if (!tempts(soul) || poisoned(soul)) {
            return false;
        }
        SoulData data = SoulLogic.get(soul);
        ShikaiEvents.endBankai(soul, data, null);
        // One at home in Silbern comes again with the id it was felled with.
        FELLED.remove(new Felled(thief.getUUID(), soul.getUUID()));
        long until = soul.level().getGameTime() + BleachConfig.get(BleachConfig.MEDALLION_DAYS) * DAY;
        set(data, new BankaiTheft(Optional.of(thief.getUUID()), until, ZanpakutoBond.NEVER));
        play(soul, ModSounds.MEDALLION_TAKES);
        soul.sendSystemMessage(Component.translatable("message.bleach.medallion.taken", data.zanpakuto().bankai().name(),
                thief.getDisplayName()).withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** The thief has fallen: what it took from this soul is back, now or as soon as this soul is here to have it. */
    public static void fell(Sternritter thief, UUID from) {
        ServerPlayer soul = robbed(thief, from);
        if (soul == null) {
            FELLED.add(new Felled(thief.getUUID(), from));
        } else if (SoulLogic.get(soul).zanpakuto().bankai().theft().by(thief.getUUID())) {
            giveBack(soul, "message.bleach.medallion.back");
        }
    }

    /** One at home in Silbern has fallen: whatever its bodies before this one took from anyone here is back. */
    public static void fellAtHome(Sternritter thief) {
        if (thief.level() instanceof ServerLevel level) {
            for (ServerPlayer soul : level.getServer().getPlayerList().getPlayers()) {
                if (SoulLogic.hasSoul(soul) && SoulLogic.get(soul).zanpakuto().bankai().theft().by(thief.getUUID())) {
                    giveBack(soul, "message.bleach.medallion.back");
                }
            }
        }
    }

    /** The thief has gone, and what it took from this soul with it: the soul is told what is left to do. */
    public static void gone(Sternritter thief, UUID from) {
        ServerPlayer soul = robbed(thief, from);
        if (soul != null && SoulLogic.get(soul).zanpakuto().bankai().theft().by(thief.getUUID())) {
            soul.sendSystemMessage(Component.translatable("message.bleach.medallion.gone", thief.getDisplayName(),
                    BleachConfig.get(BleachConfig.MEDALLION_DAYS)).withStyle(ChatFormatting.AQUA));
        }
    }

    @Nullable
    private static ServerPlayer robbed(Sternritter thief, UUID from) {
        return thief.level() instanceof ServerLevel level ? level.getServer().getPlayerList().getPlayer(from) : null;
    }

    /** This soul's Bankai is its own again, and it is told so. False if it was not stolen. */
    public static boolean giveBack(ServerPlayer soul, String key) {
        SoulData data = SoulLogic.get(soul);
        BankaiTheft theft = data.zanpakuto().bankai().theft();
        if (!theft.stolen()) {
            return false;
        }
        set(data, new BankaiTheft(Optional.empty(), ZanpakutoBond.NEVER, theft.safeUntil()));
        play(soul, ModSounds.MEDALLION_BACK);
        soul.sendSystemMessage(Component.translatable(key, data.zanpakuto().bankai().name()).withStyle(ChatFormatting.AQUA));
        Milestones.grant(soul, Milestones.BANKAI_BACK);
        return true;
    }

    /** Why Shin'eiyaku would do nothing for this soul, or null if it would. */
    @Nullable
    public static String refusal(SoulData data) {
        return data.zanpakuto().bankai().achieved() && BankaiLogic.mayHold(data) ? null : "message.bleach.shineiyaku.no_bankai";
    }

    /**
     * Shin'eiyaku taken: a trace of Hollow power goes into the soul's Bankai, wherever it is. The medallion that has it lets
     * it go, and poisons its bearer; and no other holds it for {@link #SAFE_TICKS}.
     */
    public static void cure(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        BankaiTheft theft = data.zanpakuto().bankai().theft();
        set(data, new BankaiTheft(theft.by(), theft.until(), soul.level().getGameTime() + SAFE_TICKS));
        if (!giveBack(soul, "message.bleach.medallion.cured")) {
            soul.displayClientMessage(Component.translatable("message.bleach.shineiyaku.safe").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        for (ServerLevel level : soul.server.getAllLevels()) {
            if (level.getEntity(theft.by().orElseThrow()) instanceof Sternritter thief && thief.holdsBankaiOf(soul)) {
                thief.losesBankai(true);
            }
        }
    }

    /** A soul comes back into the game with its Bankai stolen: it is told so, for the thief may be gone with the world it was in. */
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer soul) || !SoulLogic.hasSoul(soul)) {
            return;
        }
        BankaiRecord bankai = SoulLogic.get(soul).zanpakuto().bankai();
        if (bankai.theft().stolen() && letsGo(soul, bankai.theft()) == null) {
            long left = Math.ceilDiv(bankai.theft().until() - soul.level().getGameTime(), DAY);
            soul.sendSystemMessage(Component.translatable("message.bleach.medallion.still", bankai.name(), left).withStyle(ChatFormatting.AQUA));
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer soul && soul.tickCount % 20 == 0 && SoulLogic.hasSoul(soul)) {
            BankaiTheft theft = SoulLogic.get(soul).zanpakuto().bankai().theft();
            String key = theft.stolen() ? letsGo(soul, theft) : null;
            if (key != null) {
                giveBack(soul, key);
            }
        }
    }

    /** The line that tells why this theft from this soul is over by now, or null while it is not. */
    @Nullable
    private static String letsGo(ServerPlayer soul, BankaiTheft theft) {
        if (FELLED.contains(new Felled(theft.by().orElseThrow(), soul.getUUID()))) {
            return "message.bleach.medallion.back";
        }
        return !enabled() || soul.level().getDifficulty() == Difficulty.PEACEFUL || soul.level().getGameTime() >= theft.until()
                ? "message.bleach.medallion.slipped" : null;
    }

    private static void set(SoulData data, BankaiTheft theft) {
        ZanpakutoBond bond = data.zanpakuto();
        data.setZanpakuto(bond.withBankai(bond.bankai().withTheft(theft)));
    }

    private static void play(Player soul, Supplier<SoundEvent> sound) {
        soul.level().playSound(null, soul.getX(), soul.getY(), soul.getZ(), sound.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
    }
}
