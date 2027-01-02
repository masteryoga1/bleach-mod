package io.github.masteryoga1.bleach.snow;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.BossEvent;

/** The two sides of a snowball fight, each in its fort and its scarf. Sent by its place. */
public enum SnowSide {
    /** In the south of the pitch. */
    RED(0xFFE0443C, ChatFormatting.RED, BossEvent.BossBarColor.RED),
    /** In the north of it. */
    BLUE(0xFF3A78D8, ChatFormatting.BLUE, BossEvent.BossBarColor.BLUE);

    private final int colour;
    private final ChatFormatting words;
    private final BossEvent.BossBarColor bar;

    SnowSide(int colour, ChatFormatting words, BossEvent.BossBarColor bar) {
        this.colour = colour;
        this.words = words;
        this.bar = bar;
    }

    public int colour() {
        return colour;
    }

    public BossEvent.BossBarColor bar() {
        return bar;
    }

    public SnowSide other() {
        return this == RED ? BLUE : RED;
    }

    public boolean north() {
        return this == BLUE;
    }

    /** Its name in its colour. */
    public MutableComponent title() {
        return Component.translatable("message.bleach.snow_battle." + name().toLowerCase(Locale.ROOT)).withStyle(words);
    }
}
