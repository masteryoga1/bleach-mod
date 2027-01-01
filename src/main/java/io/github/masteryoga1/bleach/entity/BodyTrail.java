package io.github.masteryoga1.bleach.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The way the head of a long beast has come, along which the rest of it lies. Each side keeps its own. What was in the air falls down after it. */
final class BodyTrail {
    private static final int STEPS = 240;
    /** How far a part that is in the air falls in a tick. */
    private static final double FALL = 0.3;
    /** How far from straight behind the head its body is tried, and how much of it is to be clear of walls. */
    private static final float[] ASIDE = {0.0F, 35.0F, -35.0F, 70.0F, -70.0F, 110.0F, -110.0F};
    private static final double CLEAR = 4.0;

    private record Step(Vec3 at, boolean aloft) {
    }

    /** Where the head has been, the latest first. */
    private final List<Step> way = new ArrayList<>();

    /** Call once a tick: the way grows by this tick; the body of one put somewhere else lies straight out behind it, this long. */
    void follow(Entity head, double length) {
        Vec3 here = head.position();
        if (!way.isEmpty() && way.getFirst().at().distanceToSqr(here) > 25.0) {
            way.clear();
        }
        if (way.isEmpty()) {
            Vec3 back = back(head);
            for (int i = 0; i <= length + 2.0; i++) {
                way.add(new Step(here.add(back.scale(i)), false));
            }
            return;
        }
        fall(head.level(), length);
        if (way.getFirst().at().distanceToSqr(here) > 0.0025) {
            way.addFirst(new Step(here, !head.onGround() && !head.isInWater()));
            while (way.size() > STEPS) {
                way.removeLast();
            }
        }
    }

    /** Lays a body this long in a ring this wide from the middle, behind a head that looks south. */
    void ring(Vec3 head, double wide, double length) {
        way.clear();
        for (double along = 0.0; along <= length + 1.0; along += 0.25) {
            double turn = along / wide;
            way.add(new Step(head.add(wide - wide * Math.cos(turn), 0.0, -wide * Math.sin(turn)), false));
        }
    }

    /** The way its body lies as it is set down: straight behind it, or the nearest to that with no wall close by. */
    private static Vec3 back(Entity head) {
        for (float turn : ASIDE) {
            Vec3 back = Vec3.directionFromRotation(0.0F, head.getYRot() + 180.0F + turn);
            boolean free = true;
            for (double far = 1.0; free && far <= CLEAR; far += 0.5) {
                BlockPos at = BlockPos.containing(head.position().add(back.scale(far)).add(0.0, 0.5, 0.0));
                free = head.level().getBlockState(at).getCollisionShape(head.level(), at).isEmpty();
            }
            if (free) {
                return back;
            }
        }
        return Vec3.directionFromRotation(0.0F, head.getYRot() + 180.0F);
    }

    /** What of the body was in the air comes down by a tick, onto what is under it. */
    private void fall(Level level, double length) {
        double along = 0.0;
        for (int i = 1; i < way.size() && along < length + 2.0; i++) {
            Step step = way.get(i);
            along += step.at().distanceTo(way.get(i - 1).at());
            if (step.aloft()) {
                Vec3 at = step.at();
                BlockPos under = BlockPos.containing(at.x, at.y - FALL, at.z);
                VoxelShape shape = level.getBlockState(under).getCollisionShape(level, under);
                double floor = shape.isEmpty() ? Double.NEGATIVE_INFINITY : under.getY() + shape.max(Direction.Axis.Y);
                boolean lands = floor >= at.y - FALL;
                way.set(i, new Step(new Vec3(at.x, lands ? Math.min(at.y, floor) : at.y - FALL, at.z), !lands));
            }
        }
    }

    /** The place so far behind the head, along the way it came. */
    Vec3 behind(Entity head, double back, float partialTick) {
        Vec3 from = head.getPosition(partialTick);
        if (way.isEmpty()) {
            return from.subtract(Vec3.directionFromRotation(0.0F, head.getYRot()).scale(back));
        }
        double left = back + from.distanceTo(way.getFirst().at()); // Between two ticks the head is not yet where it last was.
        Vec3 at = way.getFirst().at(), last = Vec3.directionFromRotation(0.0F, head.getYRot()).scale(-1.0);
        for (int i = 1; i < way.size(); i++) {
            Vec3 step = way.get(i).at().subtract(at);
            double length = step.length();
            if (length >= left) {
                return at.add(step.scale(left / length));
            }
            left -= length;
            at = way.get(i).at();
            last = length > 1.0E-4 ? step.scale(1.0 / length) : last;
        }
        return at.add(last.scale(left));
    }
}
