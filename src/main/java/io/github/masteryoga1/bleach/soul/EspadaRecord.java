package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What an Arrancar has come to on the Espada's road: the seats it has ever held, how long it has fought in
 * Resurrección, and its second release ({@link SegundaEtapa}). Saved in its {@link HollowProgress.Arrancar} record, read
 * leniently key by key, so a save from before it reads as {@link #NONE}. A seat lost stays in it.
 *
 * @param seats          the seats it has held, 1 to 10, lowest first
 * @param foughtTicks    ticks fought in Resurrección, counted until the second release may wake
 * @param segunda        whether the second release has woken
 * @param segundaReadyAt no second release before this game time: the wait after the last one ended
 * @param landing        whether it is owed a soft landing: its second release ended in the air
 * @param aspects        the powers those seats gave it ({@link DeathAspect})
 */
public record EspadaRecord(List<Integer> seats, long foughtTicks, boolean segunda, long segundaReadyAt, boolean landing,
                           AspectRecord aspects) {
    public static final EspadaRecord NONE = new EspadaRecord(List.of(), 0L, false, HollowProgress.NEVER, false,
            AspectRecord.NONE);

    public static final Codec<EspadaRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.listOf().lenientOptionalFieldOf("seats", List.of()).forGetter(EspadaRecord::seats),
            Codec.LONG.lenientOptionalFieldOf("fought_ticks", 0L).forGetter(EspadaRecord::foughtTicks),
            Codec.BOOL.lenientOptionalFieldOf("segunda", false).forGetter(EspadaRecord::segunda),
            Codec.LONG.lenientOptionalFieldOf("segunda_ready_at", HollowProgress.NEVER)
                    .forGetter(EspadaRecord::segundaReadyAt),
            Codec.BOOL.lenientOptionalFieldOf("landing", false).forGetter(EspadaRecord::landing),
            AspectRecord.CODEC.lenientOptionalFieldOf("aspects", AspectRecord.NONE).forGetter(EspadaRecord::aspects)
    ).apply(instance, EspadaRecord::new));

    /** Drops what is no seat, and any twice over. */
    public EspadaRecord {
        seats = clean(seats);
        foughtTicks = Math.max(0L, foughtTicks);
    }

    private static List<Integer> clean(Collection<Integer> seats) {
        Set<Integer> sorted = new TreeSet<>(seats);
        sorted.removeIf(seat -> seat < 1 || seat > ArrancarRank.SEATS);
        return List.copyOf(sorted);
    }

    /** With the seat this rank holds, or lost last, among those it has held. */
    public EspadaRecord holding(ArrancarRank rank) {
        return switch (rank.kind()) {
            case ESPADA, PRIVARON -> withSeat(rank.tattooNumber());
            default -> this;
        };
    }

    /** With this seat won, its aspect of death taken up at once. */
    public EspadaRecord withSeat(int seat) {
        if (seats.contains(seat)) {
            return this;
        }
        Set<Integer> held = new TreeSet<>(seats);
        held.add(seat);
        return new EspadaRecord(List.copyOf(held), foughtTicks, segunda, segundaReadyAt, landing,
                DeathAspect.of(seat).isPresent() ? aspects.withSeat(seat) : aspects);
    }

    public EspadaRecord withFoughtTicks(long value) {
        return new EspadaRecord(seats, value, segunda, segundaReadyAt, landing, aspects);
    }

    public EspadaRecord withSegunda(boolean value) {
        return new EspadaRecord(seats, foughtTicks, value, segundaReadyAt, landing, aspects);
    }

    public EspadaRecord withSegundaReadyAt(long time) {
        return new EspadaRecord(seats, foughtTicks, segunda, time, landing, aspects);
    }

    public EspadaRecord withLanding(boolean value) {
        return new EspadaRecord(seats, foughtTicks, segunda, segundaReadyAt, value, aspects);
    }

    public EspadaRecord withAspects(AspectRecord value) {
        return new EspadaRecord(seats, foughtTicks, segunda, segundaReadyAt, landing, value);
    }
}
