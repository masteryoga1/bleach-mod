package io.github.masteryoga1.bleach.race;

import io.github.masteryoga1.bleach.soul.RaceStep;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.VarLong;
import net.minecraft.network.codec.StreamCodec;

/**
 * How the race stands for one who is in it, which is all its side is told: the rings, and what the clock says, it knows from that.
 *
 * @param going   whether the race is under way, so that its clock runs
 * @param goesAt  the game time the race begins or began at
 * @param passed  how many rings it has been through
 * @param time    what it took for all of them, in thousandths of a second, or -1 while it is under way
 * @param place   which one it is of them all
 * @param racers  how many they are
 * @param best    its best time there before this race, or -1
 * @param readyAt the game time it can step again at
 * @param step    what it steps with
 */
public record RaceView(RaceTrack track, boolean going, long goesAt, int passed, int time, int place, int racers, int best, long readyAt, RaceStep step) {
    public static final StreamCodec<ByteBuf, RaceView> STREAM_CODEC = StreamCodec.of((buffer, view) -> {
        RaceTrack.STREAM_CODEC.encode(buffer, view.track);
        buffer.writeBoolean(view.going);
        VarLong.write(buffer, view.goesAt);
        VarInt.write(buffer, view.passed);
        buffer.writeInt(view.time);
        VarInt.write(buffer, view.place);
        VarInt.write(buffer, view.racers);
        buffer.writeInt(view.best);
        VarLong.write(buffer, view.readyAt);
        RaceStep.STREAM_CODEC.encode(buffer, view.step);
    }, buffer -> new RaceView(RaceTrack.STREAM_CODEC.decode(buffer), buffer.readBoolean(), VarLong.read(buffer), VarInt.read(buffer), buffer.readInt(), VarInt.read(buffer),
            VarInt.read(buffer), buffer.readInt(), VarLong.read(buffer), RaceStep.STREAM_CODEC.decode(buffer)));

    /** Whether it has been through all the rings. */
    public boolean done() {
        return time >= 0;
    }
}
