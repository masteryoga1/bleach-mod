package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.BakudoEffect;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Giriko Kutsuzawa makes a contract with time: he says a rule, and a moment later it holds for a few seconds. A soul that
 * breaks it burns in the flames of time; one that keeps it sends them back at him. He stands and watches his clock meanwhile,
 * so that nothing but the rule is to be minded. A Bakudō on him ends it with nothing owed.
 */
public final class TimePact extends Goal {
    /** The rules, of what a soul may not do. */
    public enum Rule {
        /** It may not leave its spot. */
        MOVE,
        /** It may not stand still. */
        REST,
        /** It may not strike him. */
        STRIKE;

        String key() {
            return "message.bleach.xcution.giriko.pact." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** The ticks from the word to when it holds, those it holds for, those before the first, and those from one to the next. */
    public static final int NOTICE = 34, HOLDS = 60, FIRST = 110, EVERY = 260;
    /** What the flames do, of a blow of his, and what they take of his own health. */
    private static final double FLAMES = 1.3;
    private static final float TURNED = 0.05F;
    /** How far off its spot a soul has moved; and how far one that may not rest goes, at least, from one look to the next. */
    private static final double OFF = 0.5, STIR = 0.6;
    private static final int LOOK = 12;

    private final XcutionMember giriko;
    @Nullable
    private Rule rule, asked;
    private int age;
    private long next;
    private boolean struck;
    /** Where the soul stood as the rule began to hold, or, by the one that it may not rest, a tick ago; and how far it went since the last look. */
    private Vec3 spot = Vec3.ZERO;
    private double went;

    TimePact(XcutionMember giriko) {
        this.giriko = giriko;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        Player foe = giriko.foe();
        long now = giriko.level().getGameTime();
        next = giriko.fights(foe) ? next == 0L ? now + FIRST : next : 0L;
        return next != 0L && (now >= next || asked != null) && !giriko.beaten() && giriko.getTarget() == foe && !BakudoEffect.bound(giriko)
                && giriko.hasLineOfSight(foe) && giriko.style() instanceof TimeTellsNoLies;
    }

    /** He makes this one next; for the tests. */
    void begin(Rule asked) {
        this.asked = asked;
    }

    @Nullable
    Rule rule() {
        return rule;
    }

    @Override
    public void start() {
        Rule[] rules = Rule.values();
        rule = asked != null ? asked : rules[giriko.getRandom().nextInt(rules.length)];
        asked = null;
        age = 0;
        struck = false;
        ((TimeTellsNoLies) giriko.style()).pact = this;
        giriko.getNavigation().stop();
        giriko.setTelling(true);
        show(Component.translatable(rule.key()).withStyle(ChatFormatting.GOLD), Component.translatable("message.bleach.xcution.giriko.pact.soon"), NOTICE + HOLDS);
        giriko.playSound(SoundEvents.BELL_BLOCK, 1.5F, 0.7F);
    }

    @Override
    public boolean canContinueToUse() {
        return rule != null && giriko.fights(giriko.foe()) && !giriko.beaten() && !BakudoEffect.bound(giriko) && giriko.foe().level() == giriko.level();
    }

    @Override
    public void stop() {
        rule = null;
        if (giriko.style() instanceof TimeTellsNoLies his) {
            his.pact = null;
        }
        giriko.setTelling(false);
        next = giriko.level().getGameTime() + EVERY;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** The soul has struck him. */
    void struck() {
        struck |= age > NOTICE;
    }

    @Override
    public void tick() {
        if (!canContinueToUse() || !(giriko.level() instanceof ServerLevel level)) {
            return;
        }
        Player foe = giriko.foe();
        age++;
        giriko.getLookControl().setLookAt(foe);
        if (age == NOTICE) {
            spot = foe.position();
            went = 0.0;
            show(null, Component.translatable("message.bleach.xcution.giriko.pact.now").withStyle(ChatFormatting.RED), HOLDS);
            giriko.playSound(SoundEvents.BELL_BLOCK, 1.5F, 1.2F);
        } else if (age > NOTICE) {
            if (age % 10 == 0) {
                giriko.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 2.0F, age % 20 == 0 ? 1.0F : 1.4F);
            }
            if (broken(foe)) {
                burn(level, foe);
            } else if (age >= NOTICE + HOLDS) {
                kept(level, foe);
            }
        }
    }

    private boolean broken(Player foe) {
        double moved = foe.position().subtract(spot).horizontalDistance();
        return switch (rule) {
            case MOVE -> moved > OFF;
            case STRIKE -> struck;
            case REST -> {
                spot = foe.position();
                went += moved;
                boolean look = (age - NOTICE) % LOOK == 0, rested = look && went < STIR;
                went = look ? 0.0 : went;
                yield rested;
            }
        };
    }

    private void burn(ServerLevel level, Player foe) {
        rule = null;
        flames(level, foe.position());
        foe.hurt(BoutArts.source(giriko), (float) (giriko.getAttributeValue(Attributes.ATTACK_DAMAGE) * FLAMES));
        say("broken");
    }

    /** The flames are his to bear. They leave him standing: only a blow has him yield. */
    private void kept(ServerLevel level, Player foe) {
        rule = null;
        flames(level, giriko.position());
        giriko.setHealth(Math.max(giriko.floor() + 1.0F, giriko.getHealth() - giriko.getMaxHealth() * TURNED));
        say("kept");
    }

    private void say(String line) {
        if (giriko.style() != null) {
            giriko.style().say(line);
        }
        show(Component.empty(), Component.empty(), 0);
    }

    private static void flames(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 1.0, at.z, 80, 0.4, 0.8, 0.4, 0.08);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 0.8F);
    }

    /** Shows this across the soul's screen for so many ticks; a title that is null stays what it was. */
    private void show(@Nullable Component title, Component under, int ticks) {
        if (giriko.foe() instanceof ServerPlayer foe) {
            foe.connection.send(new ClientboundSetTitlesAnimationPacket(0, ticks, 6));
            foe.connection.send(new ClientboundSetSubtitleTextPacket(under));
            if (title != null) {
                foe.connection.send(new ClientboundSetTitleTextPacket(title));
            }
        }
    }
}
