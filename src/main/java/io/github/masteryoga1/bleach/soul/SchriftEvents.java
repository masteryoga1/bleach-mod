package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.item.QuincyCrossItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;

/**
 * A Quincy's letter as it is called on: the advanced art key with one in the soul, what it costs and what it teaches. What
 * each letter does is its own {@link SchriftArt}'s affair, and how one comes by it is {@link EmperorsCup}'s.
 */
public final class SchriftEvents {
    public static final String KEY = "key.bleach.advanced_art";
    /** What a call that did something adds to the mastery of the letter. */
    private static final int LEARNS = 2;

    private SchriftEvents() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Antithesis::onHarmed);
        // Before anything a blow would set off in him, and before his own blow is weighed against its victim's reiatsu.
        bus.addListener(EventPriority.HIGH, TheWind::onIncomingDamage);
        bus.addListener(EventPriority.HIGH, TheWind::onShot);
        bus.addListener(EventPriority.HIGH, ThePower::onIncomingDamage);
        // Last, when nothing keeps it from dying any more.
        bus.addListener(EventPriority.LOWEST, TheZombie::onDeath);
        bus.addListener(EventPriority.HIGH, TheLove::onIncomingDamage);
        bus.addListener(EventPriority.LOWEST, TheLove::onAttack);
        bus.addListener(TheLove::onChangeTarget);
        bus.addListener(TheLove::onHarmed);
        bus.addListener(EmperorsCup::onUse);
        bus.addListener(EmperorsCup::onServerTick);
    }

    /**
     * Whether the advanced art key is a letter's for this soul: a Quincy's, but for one trained in the Shinigami arts too, who
     * must hold the Quincy Cross for it.
     */
    static boolean claimsKey(Player player, SoulData data) {
        return QuincyLogic.isAwakened(data) && (!SchriftLogic.needsCross(data)
                || player.getMainHandItem().getItem() instanceof QuincyCrossItem
                || player.getOffhandItem().getItem() instanceof QuincyCrossItem);
    }

    /** The key goes down. The first check that fails is told, and nothing is paid. */
    static void onKey(ServerPlayer player, SoulData data) {
        long now = player.level().getGameTime();
        if (player.isAlive() && !player.isSpectator() && !player.isSleeping() && !SoulForm.gigaiShuts(player)
                && FlashStep.mayUseArts(player, data, now)) {
            press(player, data, now);
        }
    }

    /**
     * Calls on the letter this soul bears, if its power, its reishi and the letter's rest allow it.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        Schrift letter = SchriftLogic.letter(data).orElse(null);
        SchriftRecord record = SchriftLogic.record(data);
        Component refusal = letter == null ? Component.translatable("message.bleach.schrift.none")
                : !QuincyLogic.canUsePowers(data) ? Component.translatable("message.bleach.schrift.powerless")
                : data.quincy().poison() >= QuincyLogic.POISON_BLOCK ? Component.translatable("message.bleach.schrift.poisoned")
                : BakudoEffect.bound(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : now < record.readyAt() ? Component.translatable("message.bleach.schrift.rests",
                        String.valueOf(letter.letter()), (record.readyAt() - now + 19L) / 20L)
                : QuincyLogic.reishi(data) < SchriftLogic.cost(data, letter) ? Component.translatable("message.bleach.schrift.reishi")
                : SchriftArt.of(letter).press(level, player, data, QuincyArtsLogic.inVollstandig(data), now);
        if (refusal != null) {
            tell(player, refusal);
            return false;
        }
        QuincyLogic.trySpendReishi(data, SchriftLogic.cost(data, letter));
        SchriftLogic.set(data, SchriftLogic.record(data).withReadyAt(now + SchriftLogic.rest(data, letter)));
        shine(level, player, letter);
        if (player instanceof ServerPlayer soul) {
            Milestones.grant(soul, Milestones.SCHRIFT_CALLED);
        }
        learn(player, data, LEARNS);
        sync(player, data);
        return true;
    }

    /** The letter this soul bears is mastered so much more, up to all there is, which is told once. */
    static void learn(Player player, SoulData data, int points) {
        SchriftRecord record = SchriftLogic.record(data);
        Optional<Schrift> letter = record.letter();
        if (letter.isEmpty() || record.mastered() >= SchriftRecord.FULL) {
            return;
        }
        int mastered = Math.min(SchriftRecord.FULL, record.mastered() + points);
        SchriftLogic.set(data, record.withMastered(mastered));
        if (mastered == SchriftRecord.FULL) {
            player.sendSystemMessage(Component.translatable("message.bleach.schrift.mastered",
                    String.valueOf(letter.get().letter()), letter.get().displayName()).withStyle(ChatFormatting.AQUA));
            if (player instanceof ServerPlayer soul) {
                Milestones.grant(soul, Milestones.SCHRIFT_MASTERED);
            }
        }
    }

    /** The letter's light about its bearer. */
    static void shine(ServerLevel level, Player player, Schrift letter) {
        SpiritSenses.particles(level, new DustParticleOptions(Vec3.fromRGB24(letter.colour()).toVector3f(), 1.2F),
                player.getX(), player.getY(0.6), player.getZ(), 24, 0.45, 0.6, 0.45, 0.0);
    }

    /** Puts what was saved back in reach of the world's time, as the soul comes into it. */
    static void onRefresh(SoulData data, long now) {
        SchriftRecord record = SchriftLogic.record(data), normal = SchriftLogic.normalise(record, now);
        if (!normal.equals(record)) {
            SchriftLogic.set(data, normal);
        }
    }

    /** A line over the hand. */
    static void tell(Player player, Component line) {
        player.displayClientMessage(((MutableComponent) line).withStyle(ChatFormatting.GRAY), true);
    }

    static void sync(Player player, SoulData data) {
        if (player instanceof ServerPlayer soul) {
            BleachNetwork.syncSoul(soul, data);
        }
    }
}
