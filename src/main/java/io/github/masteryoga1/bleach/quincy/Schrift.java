package io.github.masteryoga1.bleach.quincy;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The letters a Quincy can have carved into its soul by the emperor's blood, each the initial of the one power it gives.
 * One soul bears one. Those the emperor's own knights bear are theirs. Saved by name, but sent by ordinal in the look other
 * players see, so new letters go last.
 */
public enum Schrift implements StringRepresentable {
    /** The Antithesis, Uryū Ishida's: what has passed between two is turned round. */
    ANTITHESIS("antithesis", 'A', 0x9FD8FF, BleachConfig.ANTITHESIS_COST, BleachConfig.ANTITHESIS_REST_SECONDS),
    /** The Wind, Nianzol Weizol's: what is meant for its bearer winds away from him. */
    WIND("wind", 'W', 0xB4F0C4, BleachConfig.WIND_COST, BleachConfig.WIND_REST_SECONDS),
    /** The Power, Meninas McAllon's: strength past any body's. */
    POWER("power", 'P', 0xFF9448, BleachConfig.POWER_COST, BleachConfig.POWER_REST_SECONDS),
    /** The Glutton, Liltotto Lamperd's: a mouth that stretches out and eats whatever it meets. */
    GLUTTON("glutton", 'G', 0xE8D24A, BleachConfig.GLUTTON_COST, BleachConfig.GLUTTON_REST_SECONDS),
    /** The Zombie, Giselle Gewelle's: who dies with its bearer's blood on them serves it. */
    ZOMBIE("zombie", 'Z', 0xC060E0, BleachConfig.ZOMBIE_COST, BleachConfig.ZOMBIE_REST_SECONDS),
    /** The Love, PePe Waccabrada's: whom its light meets loves its bearer. */
    LOVE("love", 'L', 0xFF6FAE, BleachConfig.LOVE_COST, BleachConfig.LOVE_REST_SECONDS);

    public static final Codec<Schrift> CODEC = StringRepresentable.fromEnum(Schrift::values);

    private final String name;
    private final char letter;
    private final int colour;
    private final ModConfigSpec.DoubleValue cost;
    private final ModConfigSpec.IntValue rest;

    Schrift(String name, char letter, int colour, ModConfigSpec.DoubleValue cost, ModConfigSpec.IntValue rest) {
        this.name = name;
        this.letter = letter;
        this.colour = colour;
        this.cost = cost;
        this.rest = rest;
    }

    public char letter() {
        return letter;
    }

    /** The colour of its light. */
    public int colour() {
        return colour;
    }

    /** The share of all the reishi a soul can hold that calling on it takes. */
    public double cost() {
        return BleachConfig.get(cost);
    }

    /** How long it rests after that, in ticks, while it is still new to its bearer. */
    public int rest() {
        return BleachConfig.get(rest) * 20;
    }

    /** What it stands for, such as "The Antithesis". */
    public Component displayName() {
        return Component.translatable("schrift.bleach." + name);
    }

    /** What it does, for one who has it before them in the cup. */
    public Component does() {
        return Component.translatable("schrift.bleach." + name + ".does");
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
