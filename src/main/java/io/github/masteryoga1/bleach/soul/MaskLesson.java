package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.VisoredMember.Person;
import io.github.masteryoga1.bleach.mixin.LivingEntityAccessor;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The trick to its mask that each of the eight Visored has, and that a Visored learns by beating it ({@link VisoredGame}). It
 * is no record of its own: whoever has beaten one knows its trick. Each works in the mask, and in the whole Hollow where
 * that has the same number. {@code [visored.lessons]} in the config says how much each does.
 */
public enum MaskLesson {
    /** His Cero is the strongest of theirs. */
    SHINJI(Person.SHINJI, () -> BleachConfig.get(BleachConfig.LESSON_CERO)),
    /** Her next mask comes the soonest. */
    HIYORI(Person.HIYORI, () -> BleachConfig.get(BleachConfig.LESSON_SOONER)),
    /** He hits the hardest in it. */
    LOVE(Person.LOVE, () -> BleachConfig.get(BleachConfig.LESSON_HARDER)),
    /** His costs the least reiryoku. */
    ROSE(Person.ROSE, () -> BleachConfig.get(BleachConfig.LESSON_CHEAPER)),
    /** She is the fastest in it. */
    LISA(Person.LISA, () -> BleachConfig.get(BleachConfig.LESSON_FASTER)),
    /** His holds the most blows. */
    KENSEI(Person.KENSEI, () -> BleachConfig.get(BleachConfig.LESSON_TOUGHER)),
    /** Hers lasts the longest. */
    MASHIRO(Person.MASHIRO, () -> BleachConfig.get(BleachConfig.LESSON_LONGER)),
    /** A barrier lies over his as he puts it on, and takes the first blow. */
    HACHIGEN(Person.HACHIGEN, () -> BleachConfig.get(BleachConfig.LESSON_BARRIER) ? 1.0 : 0.0);

    private final Person person;
    private final DoubleSupplier share;

    MaskLesson(Person person, DoubleSupplier share) {
        this.person = person;
        this.share = share;
    }

    /** What this one teaches. */
    public static MaskLesson of(Person person) {
        return Arrays.stream(values()).filter(lesson -> lesson.person == person).findFirst().orElseThrow();
    }

    public boolean learned(ShinigamiProgress.Visored record) {
        return (record.beaten() & 1 << person.ordinal()) != 0;
    }

    /** How many of them this soul has learned. */
    public static int learned(SoulData soul) {
        return Integer.bitCount(VisoredLogic.record(soul).beaten() & (1 << values().length) - 1);
    }

    /** How much more, or less, it makes of what it works on: a share, or 0 for a soul that has not learned it. */
    double share(ShinigamiProgress.Visored record) {
        return learned(record) ? share.getAsDouble() : 0.0;
    }

    double share(SoulData soul) {
        return share(VisoredLogic.record(soul));
    }

    /** What it does, in words, with its number. */
    public Component does() {
        return Component.translatable("message.bleach.lesson." + name().toLowerCase(Locale.ROOT), Math.round(share.getAsDouble() * 100.0));
    }

    /**
     * What each of the seven that are numbers works on, for this soul as it stands, in their order: its Cero's harm, the
     * wait after a mask that crumbled, the blows' multiplier, the drain a tick, the speed, the share of health that
     * shatters the mask, and how long one lasts.
     */
    public static List<Double> gauge(SoulData soul) {
        ShinigamiProgress.Visored record = VisoredLogic.record(soul);
        return List.of((double) HollowCero.damage(soul, HollowTier.GILLIAN), (double) VisoredLogic.maskWaitTicks(record, true, 0L), FullHollow.damageMultiplier(soul),
                (double) VisoredLogic.maskDrainPerTick(soul), FullHollow.speedBonus(soul), FullHollow.shatterShare(soul), (double) VisoredLogic.maskDurationTicks(record));
    }

    // ---- Hachigen's ----

    /**
     * The first blow of a creature's on a soul that has just put its mask on does nothing to it, whoever's else it could
     * turn; one that would do nothing anyway, against a shield or right after another as hard, does not use the barrier up.
     */
    static void onBlow(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity from)
                || from == player || event.getAmount() <= 0.0F || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || player.invulnerableTime > 10 && event.getAmount() <= ((LivingEntityAccessor) player).bleach$getLastHurt()
                || player.isDamageSourceBlocked(event.getSource()) || player.isCreative()) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        if (!data.maskWarded || !VisoredLogic.isMasked(data)) {
            return;
        }
        data.maskWarded = false;
        event.setCanceled(true);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.6, 0.8, 0.6, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2F, 1.2F);
        player.displayClientMessage(Component.translatable("message.bleach.lesson.warded").withStyle(ChatFormatting.GOLD), true);
    }
}
