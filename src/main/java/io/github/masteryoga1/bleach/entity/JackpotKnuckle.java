package io.github.masteryoga1.bleach.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

/**
 * Moe Shishigawara's Jackpot Knuckle: his fists are as lucky as he is. Before he throws his punch three reels turn, for a soul
 * to see what it is worth ({@link XcutionArt#JACKPOT}). And every so often he flips a coin: on heads he is in luck, and some
 * blows just miss him; on tails he trips over his own feet.
 */
public final class JackpotKnuckle extends XcutionStyle {
    /** What a reel may stop at: the first is the one he hopes for. */
    private static final String[] REELS = {"7", "♣", "♦", "♥"};
    private static final ChatFormatting[] COLOURS = {ChatFormatting.RED, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE};
    /** What a punch is worth with no two alike, with two, with three, and with three sevens. */
    public static final double[] WORTH = {0.4, 1.1, 1.9, 2.6};
    private static final int FIRST = 90, EVERY = 280, SPINS = 30, LUCK_TICKS = 160, TRIPS_TICKS = 80;
    private static final float HEADS = 0.55F, MISSES = 0.35F;

    private double worth = WORTH[1];
    private long flipAt, luckyUntil;
    private int spinning;

    JackpotKnuckle(XcutionMember moe) {
        super(moe);
    }

    /** The three reels stop here, and his next punch is worth what they show. */
    public void stop(int first, int second, int third) {
        int alike = alike(first, second, third);
        worth = worth(first, second, third);
        show(shown(new int[] {first, second, third}, 3), alike == 3 ? word("jackpot") : Component.empty(), 34);
        member.playSound(alike == 3 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_PLING.value(), 1.5F, alike == 3 ? 1.6F : 0.8F + 0.3F * alike);
    }

    private static int alike(int first, int second, int third) {
        return first == second && second == third ? 3 : first == second || second == third || first == third ? 2 : 1;
    }

    /** What a punch is worth with the reels like this. */
    public static double worth(int first, int second, int third) {
        int alike = alike(first, second, third);
        return WORTH[alike == 3 && first == 0 ? 3 : alike - 1];
    }

    /** Where one reel may stop. */
    public static int reel(RandomSource random) {
        return random.nextInt(REELS.length);
    }

    /** The reels as they are seen, with so many of the three at rest. */
    public static Component shown(int[] reels, int stopped) {
        MutableComponent row = Component.empty();
        for (int i = 0; i < reels.length; i++) {
            row.append(i == 0 ? "" : "  ").append(Component.literal(i < stopped ? REELS[reels[i]] : "?")
                    .withStyle(i < stopped ? COLOURS[reels[i]] : ChatFormatting.DARK_GRAY));
        }
        return row;
    }

    void spin() {
        RandomSource random = member.getRandom();
        stop(reel(random), reel(random), reel(random));
    }

    public double worth() {
        return worth;
    }

    public boolean lucky() {
        return now() < luckyUntil;
    }

    @Override
    boolean still() {
        return spinning > 0 || super.still();
    }

    @Override
    void tick(ServerLevel level, Player foe) {
        flipAt = flipAt == 0L ? now() + FIRST : flipAt;
        if (spinning > 0) {
            double high = 2.0 + 1.6 * Math.sin(Math.PI * spinning / SPINS);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), member.getX(), member.getY() + high,
                    member.getZ(), 2, 0.05, 0.05, 0.05, 0.0);
            if (--spinning == 0) {
                land(level, member.getRandom().nextFloat() < HEADS);
            }
        } else if (now() >= flipAt && !member.telling()) {
            flipAt = now() + EVERY;
            spinning = SPINS;
            show(word("flip").copy().withStyle(ChatFormatting.GOLD), Component.empty(), SPINS);
            level.playSound(null, member.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.4F);
        } else if (lucky() && member.tickCount % 5 == 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, member.getX(), member.getY() + 1.0, member.getZ(), 2, 0.4, 0.6, 0.4, 0.0);
        }
    }

    /** The coin is down; public for the tests. */
    public void land(ServerLevel level, boolean heads) {
        if (heads) {
            luckyUntil = now() + LUCK_TICKS;
        } else {
            open(TRIPS_TICKS, true);
            level.playSound(null, member.blockPosition(), SoundEvents.PLAYER_BIG_FALL, SoundSource.PLAYERS, 1.2F, 1.0F);
        }
        show(word(heads ? "heads" : "tails").copy().withStyle(heads ? ChatFormatting.GREEN : ChatFormatting.AQUA), word(heads ? "heads.under" : "tails.under"), 40);
    }

    /** By sheer luck a blow may miss him. */
    @Override
    float taken(float harm) {
        if (lucky() && member.getRandom().nextFloat() < MISSES) {
            member.playSound(SoundEvents.PLAYER_ATTACK_NODAMAGE, 1.0F, 1.4F);
            return 0.0F;
        }
        return super.taken(harm);
    }

    @Override
    MutableComponent named(Component name) {
        return lucky() ? Component.translatable("bossbar.bleach.xcution.moe", name) : super.named(name);
    }
}
