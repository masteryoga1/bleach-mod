package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The guide speaking up in chat: once, how to open it, once, a while later, the page of fun things, and once for each step
 * that becomes the next one, its title; and now and then why a blow did so little. All else it knows waits on its page.
 */
public final class GuideEvents {
    /** How often a player's goals are looked at, and how long it has been in the game before the first look, in ticks. */
    private static final int LOOK_TICKS = 100, SETTLE_TICKS = 200;

    /** How long one has played in this world before it is told of the page of fun things, in ticks: not all at once. */
    private static final int FUN_TICKS = 6000;

    /** A blow of which this share or less gets through is explained, once in this many ticks to each player. */
    private static final float WEAK_SHARE = 0.6F;
    private static final int WEAK_REST = 12000;
    /** The world's time until which each player is not told again why its blows are weak. Not saved. */
    private static final Map<UUID, Long> TOLD_WEAK = new ConcurrentHashMap<>();

    private GuideEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(GuideEvents::onPlayerTick);
        bus.addListener((ServerStoppedEvent event) -> TOLD_WEAK.clear());
    }

    /** Remembers that this player did this ({@link GuideRecord}'s marks). */
    public static void mark(Player player, String mark) {
        if (player instanceof ServerPlayer) {
            GuideRecord record = player.getData(SoulAttachments.GUIDE);
            if (!record.has(mark)) {
                player.setData(SoulAttachments.GUIDE, record.with(mark));
            }
        }
    }

    /**
     * This player's blow on a creature was cut to this share of itself, only by the gap between the creature's reiatsu and
     * the player's, given as it counted, or, {@code hard}, by a hard skin too. If that is little, the player is told so and
     * what would help, now and then. Returns the line it said, or null (for the tests).
     */
    @Nullable
    public static Component weakBlow(Player attacker, LivingEntity victim, float share, float reiatsu, boolean hard) {
        long now = attacker.level().getGameTime();
        if (share > WEAK_SHARE || victim instanceof Player || !(attacker instanceof ServerPlayer player)
                || player instanceof FakePlayer || !BleachConfig.get(BleachConfig.GUIDE_CHAT)
                || now < TOLD_WEAK.getOrDefault(player.getUUID(), Long.MIN_VALUE)) {
            return null;
        }
        TOLD_WEAK.put(player.getUUID(), now + WEAK_REST);
        int percent = Math.max(1, Math.round(share * 100.0F));
        // The reiryoku whose blows the gap no longer cuts, to the next ten; some souls' counts for less, or more, than it is.
        double counts = reiatsu / Math.max(1.0, SoulLogic.get(player).maxReiryoku());
        int enough = 10 * Mth.ceil(SoulLogic.reiatsu(victim) / BleachConfig.get(BleachConfig.REIATSU_DIFFERENCE_RATIO)
                / Math.max(0.01, counts) / 10.0);
        Component said = (hard ? Component.translatable("guide.bleach.weak_blow.skin", percent, victim.getName())
                : Component.translatable("guide.bleach.weak_blow", percent, victim.getName(), enough))
                .withStyle(ChatFormatting.GRAY);
        player.sendSystemMessage(said);
        return said;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && player.tickCount >= SETTLE_TICKS && player.tickCount % LOOK_TICKS == 0) {
            look(player);
        }
    }

    /**
     * Tells this player what it has not been told yet: nothing while it is dead, watching, or still to say what blood it was
     * born with, nor while it races in a soul that is not its own, nor where the server keeps the guide quiet. Each step is told once ever, so going back and forth between
     * two paths repeats nothing. Public for the tests, as is what it answers: the lines it said.
     */
    public static List<Component> look(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || Duel.isGuest(player)
                || !SoulLogic.hasSoul(player) || QuincyLogic.needsBloodlineChoice(SoulLogic.get(player))) {
            return List.of();
        }
        GuideRecord before = player.getData(SoulAttachments.GUIDE);
        boolean first = !before.has(GuideRecord.WELCOMED) && !before.has(GuideRecord.QUIET);
        if (first && !before.has(GuideRecord.GATE) && (Milestones.has(player, "senkaimon") || Milestones.has(player, Milestones.GARGANTA))) {
            // One that has been between the worlds before the guide first looked at it is from an older build, which noted no gate.
            mark(player, GuideRecord.GATE);
        }
        if (!BleachConfig.get(BleachConfig.GUIDE_CHAT)) {
            if (first) {
                mark(player, GuideRecord.QUIET);
            }
            return List.of();
        }
        List<Component> said = new ArrayList<>();
        GuideView view = GuideView.of(player);
        if (!view.record().has(GuideRecord.WELCOMED)) {
            mark(player, GuideRecord.WELCOMED);
            said.add(Component.translatable("guide.bleach.welcome", GuideBook.key("soul_screen"),
                    Component.translatable("screen.bleach.guide").withStyle(ChatFormatting.YELLOW))
                    .withStyle(ChatFormatting.AQUA));
        }
        for (GuideBook.Goal goal : GuideBook.goals(view)) {
            if (!view.record().has(goal.key())) {
                mark(player, goal.key());
                said.add(Component.translatable("guide.bleach.next",
                        goal.title().copy().withStyle(ChatFormatting.WHITE), GuideBook.key("soul_screen"))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (!view.record().has(GuideRecord.FUN) && player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) >= FUN_TICKS) {
            mark(player, GuideRecord.FUN);
            said.add(Component.translatable("guide.bleach.fun_page", GuideBook.key("soul_screen"),
                    Component.translatable("screen.bleach.fun").withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.AQUA));
        }
        said.forEach(player::sendSystemMessage);
        return said;
    }
}
