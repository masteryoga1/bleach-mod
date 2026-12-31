package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.registry.PowerTint;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * The powers a Hollow player has eaten ({@link HollowGift}): how one is won, which is borne, and the advanced art key, which
 * calls on it. They answer an Adjuchas or a Vasto Lorde; in a lesser form, and in an Arrancar, they sleep. What was eaten is
 * counted with the body's parts ({@link HollowProgress.Mutations#fed}), and the one borne is in {@link HollowPowers}.
 */
public final class HollowGifts {
    public static final String KEY = "key.bleach.advanced_art";
    private static final String MESSAGE = "message.bleach.gift.";
    /** How much stronger a gift is once three times as many of its kind were eaten as it takes. */
    private static final float MOST_ADDS = 0.5F;
    private static final int MOST_TIMES = 3;

    private HollowGifts() {
    }

    // ---- What it has ----

    /** How many Hollows of its kind a gift takes: always more than the kind's part. */
    public static int needed() {
        return Math.max(BleachConfig.get(BleachConfig.GIFT_MEALS), HollowMutations.needed() + 1);
    }

    /** Whether there are any: they are counted with the body's parts, and gone with them. */
    public static boolean on() {
        return BleachConfig.get(BleachConfig.MUTATIONS);
    }

    /** Whether this soul has eaten enough of its kind for this gift, asleep or not. */
    public static boolean has(SoulData data, HollowGift gift) {
        return on() && data.hollow().mutations().fed(gift.part.source) >= needed();
    }

    /** The gifts this soul has. */
    public static List<HollowGift> won(SoulData data) {
        return Arrays.stream(HollowGift.values()).filter(gift -> has(data, gift)).toList();
    }

    /** Whether the gifts of this soul answer it: an Adjuchas's or a Vasto Lorde's. */
    public static boolean awake(SoulData data) {
        return Pounce.knows(data);
    }

    /** The one it has taken up, or the first it has, or null. */
    @Nullable
    public static HollowGift borne(SoulData data) {
        List<HollowGift> won = won(data);
        HollowGift taken = data.hollow().powers().gift().orElse(null);
        return won.contains(taken) ? taken : won.isEmpty() ? null : won.getFirst();
    }

    /** How many times as strong it is: from 1 to one and a half, the more of its kind were eaten, and more yet for a king ({@link HollowCrown}). */
    public static float strength(SoulData data, HollowGift gift) {
        int needed = needed(), fed = data.hollow().mutations().fed(gift.part.source);
        return (float) HollowCrown.gifts(data) * (1.0F + MOST_ADDS * Mth.clamp((fed - needed) / (float) (needed * (MOST_TIMES - 1)), 0.0F, 1.0F));
    }

    /** Its share, and more the more of its kind were eaten. */
    static float share(SoulData data, HollowGift gift) {
        return (float) gift.share() * strength(data, gift);
    }

    /** What its art does: so many times its bearer's full Cero, and more the more of its kind were eaten. */
    static float harm(SoulData data, HollowGift gift) {
        return HollowCero.damage(data, HollowTier.of(data)) * share(data, gift);
    }

    public static float cost(SoulData data, HollowGift gift) {
        return (float) (data.maxReiryoku() * gift.cost());
    }

    // ---- Winning ----

    /** Another Hollow of this kind was devoured, so many by now: on the way to its gift that is told, and so is the gift. Not to an
     * Arrancar, which gave them up. */
    static void afterMeal(Player devourer, SoulData data, HollowKind kind, int fed) {
        HollowGift gift = HollowGift.from(kind);
        int needed = needed();
        if (gift == null || fed > needed || !HollowPlayerLogic.isHollow(data)) {
            return;
        }
        if (fed < needed) {
            // The part comes first, and tells of itself.
            if (fed > HollowMutations.needed()) {
                devourer.sendSystemMessage(Component.translatable(MESSAGE + "stirs", gift.part.sourceTitle(), fed, needed)
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            }
            return;
        }
        MutableComponent line = Component.translatable(MESSAGE + "won", gift.part.sourceTitle(), named(gift), gift.does(),
                Component.keybind(KEY));
        if (!awake(data)) {
            line.append(" ").append(Component.translatable(MESSAGE + "asleep"));
        }
        devourer.sendSystemMessage(line.withStyle(ChatFormatting.DARK_PURPLE));
        PowerLooks.release(devourer, PowerTint.of(gift.colour()), PowerLooks.SHIKAI);
        if (won(data).size() == 1) {
            write(data, data.hollow().powers().withGift(gift));
        }
    }

    // ---- The key ----

    /** Whether the advanced art key is a gift's for this soul: a Hollow's, but for one that knows Shinigami arts and has none. */
    static boolean claimsKey(SoulData data) {
        return HollowPlayerLogic.isHollow(data) && (awake(data) && borne(data) != null || !ShinigamiLogic.spirituallyTrained(data));
    }

    /** The key goes down: sneaking, the next gift is taken up, else the one borne is called on. */
    static void onKey(ServerPlayer player, SoulData data) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return;
        }
        if (AspectEvents.switches(player)) {
            next(player, data);
        } else {
            press(player, data, player.level().getGameTime());
        }
    }

    /**
     * Calls on the gift this Hollow bears, if its form, its reiryoku and the last call allow it. The first check that fails is
     * told, and nothing is paid.
     *
     * @return whether it did something
     */
    public static boolean press(Player player, SoulData data, long now) {
        if (!(player.level() instanceof ServerLevel level) || Negacion.refused(player)) {
            return false;
        }
        HollowGift gift = borne(data);
        long rests = data.hollow().powers().giftReadyAt() - now;
        Component refusal = gift == null ? Component.translatable(MESSAGE + "none", needed())
                : !awake(data) ? Component.translatable(MESSAGE + "low")
                : gift != HollowGift.SKIN && AspectEvents.armsShut(player) ? Component.translatable(ShikaiEvents.Result.BOUND.messageKey())
                : data.going != null ? Component.translatable(MESSAGE + "going")
                : rests > 0L ? Component.translatable(MESSAGE + "rests", (rests + 19L) / 20L)
                : data.reiryoku() - cost(data, gift) < 0.5F ? Component.translatable(MESSAGE + "reiryoku")
                : HollowGiftArts.of(gift).press(level, player, data, now);
        if (refusal != null) {
            AspectEvents.tell(player, refusal, ChatFormatting.GRAY);
            return false;
        }
        SoulLogic.trySpend(player, data, cost(data, gift));
        write(data, data.hollow().powers().called(now, (int) Math.round(gift.rest() * HollowCrown.rest(data))));
        if (gift != HollowGift.SKIN) {
            PowerLooks.release(player, PowerTint.of(gift.colour()), PowerLooks.ART);
        }
        if (player instanceof ServerPlayer server) {
            Milestones.grant(server, Milestones.GIFT);
        }
        AspectEvents.sync(player, data);
        return true;
    }

    /** The next gift it has is taken up, or it is told of the only one, or that there is none. */
    static void next(Player player, SoulData data) {
        List<HollowGift> won = won(data);
        if (won.isEmpty()) {
            AspectEvents.tell(player, Component.translatable(MESSAGE + "none", needed()), ChatFormatting.GRAY);
            return;
        }
        take(player, data, won.get((won.indexOf(borne(data)) + 1) % won.size()));
        AspectEvents.sync(player, data);
    }

    /** This gift is taken up, and its bearer told what it does. */
    public static void take(Player player, SoulData data, HollowGift gift) {
        write(data, data.hollow().powers().withGift(gift));
        player.sendSystemMessage(Component.translatable(MESSAGE + "taken", named(gift), gift.part.sourceTitle(), gift.does()));
    }

    /** As if this soul had eaten so many of its kind, with the gift taken up if that is enough, and at rest no more. For the command. */
    public static void give(Player player, SoulData data, HollowGift gift, int eaten) {
        data.setHollow(data.hollow().withMutations(data.hollow().mutations().withFed(gift.part.source, eaten)));
        write(data, data.hollow().powers().rested());
        if (has(data, gift)) {
            take(player, data, gift);
        }
    }

    // ---- What goes on ----

    /** One tick of a Hollow's art that takes a while ({@link AspectArt.Going}). */
    static void tick(Player player, SoulData data, long now) {
        AspectArt.Going going = data.going;
        if (going != null && (!(player.level() instanceof ServerLevel level) || !awake(data) || !player.isAlive() || going.needsArms() && AspectEvents.armsShut(player)
                || !going.tick(level, player, data, now))) {
            AspectEvents.stop(player, data);
        }
    }

    // ---- Helpers ----

    private static void write(SoulData data, HollowPowers powers) {
        data.setHollow(data.hollow().withPowers(powers));
    }

    private static Component named(HollowGift gift) {
        return gift.displayName().copy().withStyle(style -> style.withColor(gift.colour()));
    }

    /** The soul screen's row, with the name of the key. Null for none. */
    @Nullable
    public static Component screenLine(SoulData data, Component key) {
        HollowGift gift = borne(data);
        return gift == null || !HollowPlayerLogic.isHollow(data) ? null : Component.translatable("screen.bleach.soul.gift", key,
                gift.displayName(), gift.part.sourceTitle());
    }
}
