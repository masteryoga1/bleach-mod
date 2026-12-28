package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * How well a soul has mastered the Bankai it has reached: by fighting in it, never by holding it. Each of its ticks in
 * Bankai ({@link BankaiForms#inBankai}) counts within {@link #FIGHT_TICKS} of a blow that did harm, its own to a foe or a
 * creature's to it. The count is the record's {@code mastery_ticks}, held back on the soul and written a second's worth
 * at a time, as {@link SlowRoad}'s hours are, and it ends at the last stage. {@code [bankai.mastery]} says how many
 * minutes each of the {@link #STAGES} asks in all; with each, the Bankai costs less to call and drains less ({@link #ease}).
 * Another spirit, or Bankai taken away, starts it over with the rest of the record.
 */
public final class BankaiMastery {
    public static final int STAGES = 3;
    /** Ticks a fight is held to go on after the last blow of it. */
    public static final int FIGHT_TICKS = 200;
    private static final int WRITE_TICKS = 20;
    private static final long MINUTE_TICKS = 1_200L;
    /** What a mastered Bankai still costs, whatever the config says. */
    private static final double LEAST_SHARE = 0.1;
    private static final List<IntValue> MINUTES = List.of(BleachConfig.BANKAI_MASTERY_FIRST_MINUTES,
            BleachConfig.BANKAI_MASTERY_SECOND_MINUTES, BleachConfig.BANKAI_MASTERY_THIRD_MINUTES);

    private BankaiMastery() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(BankaiMastery::onDamaged);
    }

    /** One of the soul's ticks: counted and held back, the held-back ticks written once a second's worth or as it stops. */
    public static void count(Player player, SoulData data, long now) {
        if (BankaiForms.inBankai(player, data) && now - data.foughtAt < FIGHT_TICKS && stage(data) < STAGES) {
            if (++data.masteryTicks >= WRITE_TICKS) {
                write(player, data);
            }
        } else if (data.masteryTicks > 0) {
            write(player, data);
        }
    }

    private static void write(Player player, SoulData data) {
        int before = stage(data);
        ZanpakutoBond bond = data.zanpakuto();
        data.setZanpakuto(bond.withBankai(bond.bankai().withMastery(ticks(data))));
        data.masteryTicks = 0;
        if (stage(data) > before) {
            player.sendSystemMessage(Component.translatable("message.bleach.bankai.mastery.risen", bond.bankai().name(),
                    stage(data), STAGES));
            tellArt(player, data);
            player.playNotifySound(ModSounds.ZANPAKUTO_RELEASE.get(), SoundSource.PLAYERS, 1.0F, 1.4F);
        }
    }

    /** Tells it how to call the art that this stage opens, if its Bankai has one. */
    private static void tellArt(Player player, SoulData data) {
        boolean last = stage(data) == BankaiArts.LAST_STAGE;
        BankaiArt art = last || stage(data) == BankaiArts.FIRST_STAGE
                ? BankaiForms.held(player, data).map(ability -> BankaiArts.of(ability, last)).orElse(null) : null;
        if (art != null) {
            player.sendSystemMessage(Component.translatable(last ? "message.bleach.bankai.mastery.last_art"
                    : "message.bleach.bankai.mastery.first_art", Component.keybind("key.bleach.zanpakuto_release"), art.title())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** The ticks this soul has fought in its Bankai: those written and those held back. */
    public static long ticks(SoulData data) {
        return data.zanpakuto().bankai().masteryTicks() + data.masteryTicks;
    }

    /** The stage the soul's written count has come to, from 0 to {@link #STAGES}: each asks all before it too. */
    public static int stage(SoulData data) {
        long ticks = data.zanpakuto().bankai().masteryTicks();
        int stage = 0;
        while (stage < STAGES && ticks >= ticksFor(stage + 1)) {
            stage++;
        }
        return stage;
    }

    /** The ticks of fighting in Bankai this stage asks in all, never fewer than one before it; none for stage 0. */
    public static long ticksFor(int stage) {
        return MINUTES.stream().limit(stage).mapToInt(BleachConfig::get).max().orElse(0) * MINUTE_TICKS;
    }

    /** The share of its cost and of its drain the soul's Bankai keeps at its stage. */
    public static double ease(SoulData data) {
        return Math.max(LEAST_SHARE, 1.0 - BleachConfig.get(BleachConfig.BANKAI_MASTERY_EASE) * stage(data));
    }

    /**
     * The soul screen's row under the Bankai's name: the stage, and until the last how long the soul has fought in it and
     * what the next asks, in minutes, rounded down; null for a soul whose Bankai is not named there.
     */
    @Nullable
    public static Component screenLine(SoulData data) {
        if (BankaiLogic.screenLine(data) == null) {
            return null;
        }
        int stage = stage(data);
        return stage == STAGES ? Component.translatable("screen.bleach.soul.bankai.mastered", stage, STAGES)
                : Component.translatable("screen.bleach.soul.bankai.mastery", stage, STAGES,
                ticks(data) / MINUTE_TICKS, ticksFor(stage + 1) / MINUTE_TICKS);
    }

    /** A blow that did harm, or that absorption took: a fight, for whoever gave it to a foe and whoever a creature gave it. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity struck = event.getEntity();
        if (struck.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity from) || from == struck
                || event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION) <= 0.0F) {
            return;
        }
        long now = struck.level().getGameTime();
        if (struck instanceof Player player) {
            SoulLogic.get(player).foughtAt = now;
        }
        if (from instanceof Player player && isFoe(struck, player)) {
            SoulLogic.get(player).foughtAt = now;
        }
    }

    /** Whether to strike this is to fight: a monster, another player, or a creature that is after him. No training dummy. */
    private static boolean isFoe(LivingEntity struck, Player by) {
        return struck instanceof Enemy || struck instanceof Player || struck instanceof Mob mob && mob.getTarget() == by;
    }
}
