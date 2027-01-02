package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Contender;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a {@link Tournament} is fought for: each harder than the last, and begun by who has won that. Kept and sent by its place, so
 * append only.
 */
public enum Cup {
    BRONZE(0.7, 0.8, 2, 1, Contender.BEST - 1, 0xCD7F32, ChatFormatting.GOLD),
    SILVER(1.0, 1.0, 3, 1, Contender.BEST, 0xC8D0DC, ChatFormatting.WHITE),
    GOLD(1.3, 1.3, 3, 2, Contender.BEST, 0xFFD24A, ChatFormatting.YELLOW);

    public static final StreamCodec<ByteBuf, Cup> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Cup::of, Cup::ordinal);
    /** How much harder its fighters are in each round after the first, and for each rank they are over the lowest. */
    private static final double ROUND = 0.08, RANK = 0.05;

    private final double strength, toughness;
    private final int arts, lowest, highest, colour;
    private final ChatFormatting tone;

    Cup(double strength, double toughness, int arts, int lowest, int highest, int colour, ChatFormatting tone) {
        this.strength = strength;
        this.toughness = toughness;
        this.arts = arts;
        this.lowest = lowest;
        this.highest = highest;
        this.colour = colour;
        this.tone = tone;
    }

    /** What the blows of this one count for in a round, from 0. */
    public double strength(Contender who, int round) {
        return strength * better(who, round);
    }

    /** How many times longer than a player's its bar lasts then. */
    public double toughness(Contender who, int round) {
        return toughness * better(who, round) * BleachConfig.get(BleachConfig.TOURNAMENT_BODY);
    }

    private static double better(Contender who, int round) {
        return 1.0 + ROUND * round + RANK * (who.rank() - 1);
    }

    /** With how many of its arts one fights for it. */
    int arts() {
        return arts;
    }

    /** Who may come for it where no player does. */
    public List<Contender> contenders() {
        return Arrays.stream(Contender.values()).filter(who -> who.rank() >= lowest && who.rank() <= highest).toList();
    }

    /** What it is worth next to the first. */
    public int worth() {
        return ordinal() + 1;
    }

    public int colour() {
        return colour;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("message.bleach.tournament.cup." + key()).withStyle(tone);
    }

    /** The one before it, which one has to have won for this, or null for the first. */
    @Nullable
    public Cup before() {
        return ordinal() == 0 ? null : values()[ordinal() - 1];
    }

    /** What lies in it for who wins it for the first time. */
    public List<ItemStack> treasure() {
        return switch (this) {
            case BRONZE -> List.of(new ItemStack(Items.GOLDEN_APPLE, 3));
            case SILVER -> List.of(new ItemStack(Items.DIAMOND, 5));
            case GOLD -> List.of(new ItemStack(Items.NETHERITE_INGOT, 1), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
        };
    }

    /** The one of this number, or the first for a number that is none's. */
    public static Cup of(int number) {
        return number >= 0 && number < values().length ? values()[number] : BRONZE;
    }
}
