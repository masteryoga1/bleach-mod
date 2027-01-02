package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** The rules of the shares of Xcution's Fullbrings ({@link FullbringShare}), on both sides. */
public final class ShareLogic {
    /** What full mastery adds to a share's strength, and the part of its rest that it takes away: an Arrancar's aspect's. */
    private static final float MASTERY_ADDS = 0.5F, MASTERY_SPARES = 0.25F;

    private ShareLogic() {
    }

    public static ShareRecord record(SoulData data) {
        return data.fullbring().shares();
    }

    /** Every change goes through here, so the soul is marked for syncing. */
    public static void set(SoulData data, ShareRecord record) {
        data.setFullbring(data.fullbring().withShares(record));
    }

    /** The shares this soul has and could use; none before its own Fullbring has awakened. */
    public static List<FullbringShare> won(SoulData data) {
        return FullbringLogic.isAwakened(data) ? Arrays.stream(FullbringShare.values()).filter(record(data)::has).toList() : List.of();
    }

    /** The one it has taken up, or the first it has. */
    public static Optional<FullbringShare> borne(SoulData data) {
        List<FullbringShare> won = won(data);
        return won.stream().filter(share -> share.person().ordinal() == record(data).taken()).findFirst().or(() -> won.stream().findFirst());
    }

    private static float mastered(SoulData data, FullbringShare share) {
        return record(data).mastered(share) / (float) ShareRecord.FULL;
    }

    /** What a share of 1.0 does, for a soul of this much reiryoku. */
    static double strength(SoulData data) {
        return BleachConfig.get(BleachConfig.SHARE_POWER) + BleachConfig.get(BleachConfig.SHARE_POWER_PER_ROOT) * Math.sqrt(Math.max(0.0F, data.maxReiryoku()));
    }

    /** What this share does: more with more reiryoku, with its mastery, and with an object at hand such as its owner's. */
    public static float harm(Player bearer, SoulData data, FullbringShare share, boolean full) {
        return (float) (strength(data) * share.share(full) * (1.0F + MASTERY_ADDS * mastered(data, share))
                * (matches(bearer, data, share) ? BleachConfig.get(BleachConfig.SHARE_MATCH) : 1.0));
    }

    /** Whether the object it has at hand is of the kind this share goes best with. */
    static boolean matches(Player bearer, SoulData data, FullbringShare share) {
        return FullbringKind.of(FullbringLogic.atHand(bearer, data)).filter(share.kind()::equals).isPresent();
    }

    /** The reiryoku that calling on it takes. */
    public static float cost(SoulData data, FullbringShare share) {
        return (float) (data.maxReiryoku() * share.cost());
    }

    /** How long it rests after a call, in ticks, for this soul. */
    public static int rest(SoulData data, FullbringShare share) {
        return Math.round(share.rest() * (1.0F - MASTERY_SPARES * mastered(data, share)));
    }

    /** The soul screen's row, with the name of the key: the share and how far it is mastered. Null for none. */
    @Nullable
    public static Component screenLine(SoulData data, Component key) {
        return borne(data).<Component>map(share -> Component.translatable("screen.bleach.soul.share", share.displayName(),
                record(data).mastered(share), key)).orElse(null);
    }
}
