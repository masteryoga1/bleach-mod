package io.github.masteryoga1.bleach.ride;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;

/**
 * A player's beasts to ride ({@link Rides}), one of a kind at most, which of them is out in the world, and where. Saved and
 * kept through death, never sent as it is. Those of a kind this version does not know are kept for one that does.
 *
 * @param rides  by the names of their kinds
 * @param out    the name of the kind that is out, or empty while all are at home
 * @param spot   where that one was left
 * @param riding whether its friend sat on it when last looked at, and is to sit on it again as it comes back into the game
 */
public record RideRecord(Map<String, Ride> rides, String out, Optional<GlobalPos> spot, boolean riding) {
    public static final RideRecord NONE = new RideRecord(Map.of(), "", Optional.empty(), false);
    public static final Codec<RideRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Ride.CODEC).lenientOptionalFieldOf("rides", Map.of()).forGetter(RideRecord::rides),
            Codec.STRING.lenientOptionalFieldOf("out", "").forGetter(RideRecord::out),
            GlobalPos.CODEC.lenientOptionalFieldOf("spot").forGetter(RideRecord::spot),
            Codec.BOOL.lenientOptionalFieldOf("riding", false).forGetter(RideRecord::riding)).apply(instance, RideRecord::new));

    public RideRecord {
        rides = Map.copyOf(rides);
    }

    @Nullable
    public Ride ride(RideKind kind) {
        return rides.get(kind.getSerializedName());
    }

    public boolean has(RideKind kind) {
        return ride(kind) != null;
    }

    /** The kinds it has one of. */
    public List<RideKind> kinds() {
        return Arrays.stream(RideKind.values()).filter(this::has).toList();
    }

    /** The one that is out, or null. */
    @Nullable
    public RideKind company() {
        RideKind kind = RideKind.named(out);
        return kind != null && has(kind) ? kind : null;
    }

    RideRecord with(RideKind kind, Ride ride) {
        Map<String, Ride> all = new TreeMap<>(rides);
        all.put(kind.getSerializedName(), ride);
        return new RideRecord(all, out, spot, riding);
    }

    RideRecord without(RideKind kind) {
        Map<String, Ride> all = new TreeMap<>(rides);
        all.remove(kind.getSerializedName());
        return new RideRecord(all, out, spot, riding);
    }

    /** With this one out, here; or, for null, all at home. */
    RideRecord withOut(@Nullable RideKind kind, @Nullable GlobalPos where) {
        return new RideRecord(rides, kind == null ? "" : kind.getSerializedName(), kind == null ? Optional.empty() : Optional.ofNullable(where), kind != null && riding);
    }

    RideRecord withRiding(boolean sits) {
        return new RideRecord(rides, out, spot, sits);
    }
}
