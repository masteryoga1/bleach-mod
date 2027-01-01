package io.github.masteryoga1.bleach.fish;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/**
 * The fish that spirits are caught as, four to a {@link FishLand}: two that bite at any time, one that is choosy, and a king, which is
 * seldom, large, and fights. They are the mod's own. What they look like is in {@code tools/art/fish.py}, which names the same ones, and
 * the words for each are {@code item.bleach.<name>} and the same with {@code .desc}. Saved by their names.
 */
public enum SpiritFish implements StringRepresentable {
    // ---- Karakura Town's river ----
    /** With a street lamp on its brow. */
    LAMP_MINNOW(FishLand.TOWN, Rank.COMMON, When.ANY, 4, 12),
    /** Round, with fins like a rabbit's ears. */
    BUNNY_PUFFER(FishLand.TOWN, Rank.COMMON, When.ANY, 15, 35),
    /** Brown and sweet: a fish, or a cake. */
    TAIYAKI_FISH(FishLand.TOWN, Rank.CHOOSY, When.DAY, 14, 28),
    KING_CATFISH(FishLand.TOWN, Rank.KING, When.NIGHT, 90, 210),
    // ---- The Human World's other waters ----
    /** With a soul's little flame for a tail. */
    WISP_SARDINE(FishLand.WILD, Rank.COMMON, When.ANY, 10, 24),
    CLOVER_CARP(FishLand.WILD, Rank.COMMON, When.ANY, 25, 70),
    MOON_BREAM(FishLand.WILD, Rank.CHOOSY, When.NIGHT, 30, 60),
    STORM_MARLIN(FishLand.WILD, Rank.KING, When.RAIN, 180, 380),
    // ---- Soul Society ----
    /** Folded, as a crane is. */
    PAPER_FISH(FishLand.SOCIETY, Rank.COMMON, When.ANY, 8, 21),
    SAKURA_TROUT(FishLand.SOCIETY, Rank.COMMON, When.ANY, 22, 55),
    /** Black and purple, as a Hell Butterfly is. */
    BUTTERFLY_FISH(FishLand.SOCIETY, Rank.CHOOSY, When.NIGHT, 12, 30),
    /** As long and thin as a sword, with a hilt for a tail. */
    KATANA_FISH(FishLand.SOCIETY, Rank.KING, When.DAY, 90, 160),
    // ---- Hueco Mundo's sand, under a moon that never sets ----
    SAND_SKIPPER(FishLand.SANDS, Rank.COMMON, When.ANY, 6, 18),
    /** Only its bones. */
    BONE_FISH(FishLand.SANDS, Rank.COMMON, When.ANY, 20, 50),
    /** With half a Hollow's mask. */
    MASK_FLOUNDER(FishLand.SANDS, Rank.CHOOSY, When.ANY, 35, 80),
    CRESCENT_SHARK(FishLand.SANDS, Rank.KING, When.ANY, 110, 240),
    // ---- Lava ----
    EMBER_GUPPY(FishLand.HELL, Rank.COMMON, When.ANY, 3, 9),
    COAL_CARP(FishLand.HELL, Rank.COMMON, When.ANY, 30, 75),
    /** Made of the links of a chain. */
    CHAIN_EEL(FishLand.HELL, Rank.CHOOSY, When.ANY, 60, 150),
    LAVA_DRAGON(FishLand.HELL, Rank.KING, When.ANY, 100, 260);

    public static final StringRepresentable.EnumCodec<SpiritFish> CODEC = StringRepresentable.fromEnum(SpiritFish::values);
    public static final StreamCodec<ByteBuf, SpiritFish> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], SpiritFish::ordinal);

    /** How hard one is to come by. */
    public enum Rank {
        /** Always there, in the smallest puddle too, and out of the water with one pull. */
        COMMON(10, 0, 0, Rarity.COMMON),
        /** Only bites at its hour, where there is some water, and is pulled once more. */
        CHOOSY(6, 1, 9, Rarity.UNCOMMON),
        /** Likes its hour best, lives only where there is much water, and has to be tired out. */
        KING(3, 3, 16, Rarity.EPIC);

        private final int share, pulls, room;
        private final Rarity rarity;

        Rank(int share, int pulls, int room, Rarity rarity) {
            this.share = share;
            this.pulls = pulls;
            this.room = room;
            this.rarity = rarity;
        }

        /** How often it is pulled after it has bitten before it is out. */
        public int pulls() {
            return pulls;
        }

        /** So many of the 25 blocks about the float must be what it swims in. */
        public int room() {
            return room;
        }

        public Rarity rarity() {
            return rarity;
        }
    }

    /** When one bites. */
    public enum When {
        ANY, DAY, NIGHT, RAIN;

        /** Whether it is so here now. Every world goes by the Human World's clock. */
        public boolean is(Level level, BlockPos pos) {
            long hour = Math.floorMod(level.getDayTime(), (long) Level.TICKS_PER_DAY);
            boolean night = hour >= 13_000 && hour < 23_000;
            return switch (this) {
                case ANY -> true;
                case DAY -> !night;
                case NIGHT -> night;
                case RAIN -> level.isRainingAt(pos.above());
            };
        }

        public MutableComponent title() {
            return Component.translatable("fish.bleach.when." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** How much likelier a king bites at its hour. */
    private static final int AT_ITS_HOUR = 3;

    private final FishLand land;
    private final Rank rank;
    private final When when;
    private final int least, most;

    /** @param least the smallest and the largest there are, in centimetres */
    SpiritFish(FishLand land, Rank rank, When when, int least, int most) {
        this.land = land;
        this.rank = rank;
        this.when = when;
        this.least = least;
        this.most = most;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static SpiritFish named(String name) {
        return CODEC.byName(name);
    }

    public FishLand land() {
        return land;
    }

    public Rank rank() {
        return rank;
    }

    public When when() {
        return when;
    }

    public boolean isKing() {
        return rank == Rank.KING;
    }

    public int least() {
        return least;
    }

    public int most() {
        return most;
    }

    /** When it bites, in words that fit after "it bites": a king's hour is only the one it likes best. */
    public MutableComponent hours() {
        return isKing() && when != When.ANY ? Component.translatable("fish.bleach.when.best", when.title()) : when.title();
    }

    public MutableComponent title() {
        return Component.translatable("item.bleach." + getSerializedName());
    }

    /** How long one is, in centimetres: most are of a middling length. */
    public int length(RandomSource random) {
        return least + Math.round((most - least) * (random.nextFloat() + random.nextFloat()) / 2.0F);
    }

    /**
     * How likely this one bites next to the others of its land.
     *
     * @param now  whether it is its hour
     * @param room how many of the 25 blocks about the float are what it swims in
     * @param luck of the rod, which draws the rarer ones
     * @param had  what the one who fishes has caught: the longer a king keeps away, the likelier it comes
     */
    public float share(boolean now, int room, int luck, FishRecord had) {
        if (room < rank.room || rank == Rank.CHOOSY && !now) {
            return 0.0F;
        }
        float share = rank.share;
        if (rank != Rank.COMMON) {
            share *= 1.0F + 0.25F * luck;
        }
        if (isKing()) {
            share *= now ? 1.0F : 1.0F / AT_ITS_HOUR;
            if (!had.has(this)) {
                share += land.fish().stream().mapToInt(had::count).sum() / 8.0F;
            }
        }
        return share;
    }

    /** One that bites here and now, or null where none lives. */
    @Nullable
    public static SpiritFish any(FishLand land, Level level, BlockPos pos, int room, int luck, FishRecord had, RandomSource random) {
        float[] shares = new float[values().length];
        float all = 0.0F;
        for (SpiritFish fish : land.fish()) {
            all += shares[fish.ordinal()] = fish.share(fish.when.is(level, pos), room, luck, had);
        }
        float left = random.nextFloat() * all;
        for (SpiritFish fish : land.fish()) {
            left -= shares[fish.ordinal()];
            if (left < 0.0F) {
                return fish;
            }
        }
        return Arrays.stream(values()).filter(fish -> fish.land == land).findFirst().orElse(null);
    }
}
