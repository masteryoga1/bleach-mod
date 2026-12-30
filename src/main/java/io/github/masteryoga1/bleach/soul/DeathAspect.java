package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

import java.util.Arrays;
import java.util.Optional;

/**
 * The aspects of death, the ten ways men die that the ten Espada stand for: an Arrancar that wins a seat has that seat's as a
 * power of its own ({@link AspectArt}), and keeps it when the seat is lost.
 */
public enum DeathAspect implements StringRepresentable {
    /** Starrk's: wolves of light. */
    SOLITUDE("solitude", 1, 0x6FA8FF, BleachConfig.SOLITUDE),
    /** Baraggan's: a breath that ages. */
    OLD_AGE("old_age", 2, 0x9A78D8, BleachConfig.OLD_AGE),
    /** Harribel's: blood for a great wave. */
    SACRIFICE("sacrifice", 3, 0x38C8E8, BleachConfig.SACRIFICE),
    /** Ulquiorra's: a black Cero, and in the second release a lance of light. */
    EMPTINESS("emptiness", 4, 0x57C785, BleachConfig.EMPTINESS),
    /** Nnoitra's: scythes, and a harder hide. */
    DESPAIR("despair", 5, 0xE8C84A, BleachConfig.DESPAIR),
    /** Grimmjow's: claws. */
    DESTRUCTION("destruction", 6, 0x5AB4FF, BleachConfig.DESTRUCTION),
    /** Zommari's: an eye that turns a foe. */
    INTOXICATION("intoxication", 7, 0xE070C0, BleachConfig.INTOXICATION),
    /** Szayelaporro's: a doll of a foe, to break. */
    MADNESS("madness", 8, 0xFF9AC0, BleachConfig.MADNESS),
    /** Aaroniero's: arms that seize and eat. */
    GREED("greed", 9, 0xA878E0, BleachConfig.GREED),
    /** Yammy's: a body that grows with its anger. */
    RAGE("rage", 10, 0xF0603C, BleachConfig.RAGE);

    public static final Codec<DeathAspect> CODEC = StringRepresentable.fromEnum(DeathAspect::values);

    private final String name;
    private final int seat, colour;
    private final BleachConfig.AspectNumbers numbers;

    DeathAspect(String name, int seat, int colour, BleachConfig.AspectNumbers numbers) {
        this.name = name;
        this.seat = seat;
        this.colour = colour;
        this.numbers = numbers;
    }

    /** The aspect this seat gives. */
    public static Optional<DeathAspect> of(int seat) {
        return Arrays.stream(values()).filter(each -> each.seat == seat).findFirst();
    }

    public int seat() {
        return seat;
    }

    /** The colour of its light. */
    public int colour() {
        return colour;
    }

    /** The share of maximum reiryoku a call costs. */
    public double cost() {
        return BleachConfig.get(numbers.cost());
    }

    /** How long it rests after that, in ticks, while it is still new to its bearer. */
    public int rest() {
        return BleachConfig.get(numbers.restSeconds()) * 20;
    }

    /** What its art does, in full Ceros. */
    public double share(boolean full) {
        return BleachConfig.get(full ? numbers.fullShare() : numbers.share());
    }

    /** Such as "Destruction". */
    public Component displayName() {
        return Component.translatable("aspect.bleach." + name);
    }

    /** What it does, for one who is new to it. */
    public Component does() {
        return Component.translatable("aspect.bleach." + name + ".does");
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
