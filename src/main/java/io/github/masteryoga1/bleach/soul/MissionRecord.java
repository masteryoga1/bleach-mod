package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;

/**
 * A soul's missions ({@link Missions}): those on offer and the day they are of, which of them it is on, and how many it has
 * finished in all. Saved and kept through death but never sent as it is; every field lenient, so a save from before reads as
 * {@link #NONE}.
 *
 * @param offers  the day's, those finished too
 * @param running the name of the one that is under way, or empty
 * @param total   how many it has ever finished
 */
public record MissionRecord(long day, List<Offer> offers, String running, int total) {
    /**
     * One on offer.
     *
     * @param done how many of its deeds are done, kept while another is under way
     * @param told whether the soul has been told why one did not count
     */
    public record Offer(String mission, int done, boolean finished, boolean told) {
        public static final Codec<Offer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.lenientOptionalFieldOf("mission", "").forGetter(Offer::mission),
                Codec.INT.lenientOptionalFieldOf("done", 0).forGetter(Offer::done),
                Codec.BOOL.lenientOptionalFieldOf("finished", false).forGetter(Offer::finished),
                Codec.BOOL.lenientOptionalFieldOf("told", false).forGetter(Offer::told)).apply(instance, Offer::new));

        static Offer of(Mission mission) {
            return new Offer(mission.getSerializedName(), 0, false, false);
        }

        /** The mission it is, or null for one of a later version. */
        @Nullable
        public Mission what() {
            return Mission.named(mission);
        }

        Offer withDone(int count) {
            return new Offer(mission, count, finished, told);
        }

        Offer withFinished() {
            return new Offer(mission, done, true, told);
        }

        Offer withTold() {
            return new Offer(mission, done, finished, true);
        }
    }

    public static final MissionRecord NONE = new MissionRecord(ShinigamiProgress.NEVER, List.of(), "", 0);
    public static final Codec<MissionRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.lenientOptionalFieldOf("day", ShinigamiProgress.NEVER).forGetter(MissionRecord::day),
            Offer.CODEC.listOf().lenientOptionalFieldOf("offers", List.of()).forGetter(MissionRecord::offers),
            Codec.STRING.lenientOptionalFieldOf("running", "").forGetter(MissionRecord::running),
            Codec.INT.lenientOptionalFieldOf("total", 0).forGetter(MissionRecord::total)).apply(instance, MissionRecord::new));

    public MissionRecord {
        offers = List.copyOf(offers);
    }

    /** The one on offer that is this mission, or null. */
    @Nullable
    public Offer offer(@Nullable Mission mission) {
        return mission == null ? null : offers.stream().filter(offer -> offer.mission.equals(mission.getSerializedName())).findFirst().orElse(null);
    }

    /** The mission under way, or null. */
    @Nullable
    public Mission onIt() {
        Mission mission = Mission.named(running);
        Offer offer = offer(mission);
        return offer == null || offer.finished ? null : mission;
    }

    public int finished() {
        return (int) offers.stream().filter(Offer::finished).count();
    }

    /** Whether there were any, and all are done. */
    public boolean allFinished() {
        return !offers.isEmpty() && finished() == offers.size();
    }

    MissionRecord withOffers(long of, List<Offer> fresh) {
        return new MissionRecord(of, fresh, fresh.stream().anyMatch(offer -> offer.mission.equals(running) && !offer.finished) ? running : "", total);
    }

    MissionRecord withRunning(@Nullable Mission mission) {
        return new MissionRecord(day, offers, mission == null ? "" : mission.getSerializedName(), total);
    }

    /** With this one on offer changed so. */
    MissionRecord with(Mission mission, UnaryOperator<Offer> change) {
        List<Offer> changed = new ArrayList<>(offers);
        changed.replaceAll(offer -> offer.mission.equals(mission.getSerializedName()) ? change.apply(offer) : offer);
        return new MissionRecord(day, changed, running, total);
    }

    /** With this one finished, and none under way. */
    MissionRecord withFinished(Mission mission) {
        return new MissionRecord(day, with(mission, Offer::withFinished).offers, "", total + 1);
    }
}
