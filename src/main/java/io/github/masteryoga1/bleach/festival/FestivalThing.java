package io.github.masteryoga1.bleach.festival;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * What a festival is made of: its stalls, its drum, its lanterns and its gate. Each is one thing in the world
 * ({@link io.github.masteryoga1.bleach.entity.FestivalProp}), drawn on the client, so that it can come and go without a block being
 * changed. Sent by its place, so append only.
 */
public enum FestivalThing {
    FOOD(true, 2.5, 1.15, 1.55, 3.0),
    FIREWORKS(true, 2.5, 1.15, 1.55, 3.0),
    /** A great drum that anybody may beat. */
    DRUM(true, 0.95, 0.75, 0.75, 2.3),
    /** Two posts and a beam, with the festival's name on it. */
    GATE(false, 2.4, 0.2, 0.2, 4.6),
    /** A pole and eight blocks of lanterns on a string to the next; and a string from one of those over the grass to a pole at its end. */
    LANTERNS(false, 0.1, 0.1, 8.0, 4.0), LANTERNS_OVER(false, 0.1, 0.1, 8.6, 4.0),
    /** Lanterns that float down the river. */
    RIVER(false, 3.0, 32.0, 32.0, 0.6),
    /** The three games ({@link FestivalGame}), and where their tickets are good for something. */
    GOLDFISH(true, 2.5, 1.15, 1.55, 3.0), BOP(true, 2.5, 1.15, 1.55, 3.0), CORKS(true, 2.5, 1.15, 1.55, 3.0), PRIZES(true, 2.5, 1.15, 1.55, 3.0);

    private final boolean solid;
    private final double side, back, front, high;

    FestivalThing(boolean solid, double side, double back, double front, double high) {
        this.solid = solid;
        this.side = side;
        this.back = back;
        this.front = front;
        this.high = high;
    }

    /** Whether one bumps into it, and can lay a hand on it. */
    public boolean solid() {
        return solid;
    }

    /** Whether it is a stall, where something is sold or played. */
    public boolean stall() {
        return solid && this != DRUM;
    }

    /** How long a string of lanterns is. */
    public double length() {
        return front;
    }

    /** The room it takes here, facing this way, which is one of the four. */
    public AABB room(double x, double y, double z, float yaw) {
        double turn = Math.toRadians(yaw), ahead = -Math.sin(turn), on = Math.cos(turn);
        double x0 = ahead * -back + on * side, x1 = ahead * front - on * side, z0 = on * -back - ahead * side, z1 = on * front + ahead * side;
        return new AABB(x + Math.min(x0, x1), y, z + Math.min(z0, z1), x + Math.max(x0, x1), y + high, z + Math.max(z0, z1));
    }

    public static FestivalThing of(int number) {
        return values()[Mth.clamp(number, 0, values().length - 1)];
    }
}
