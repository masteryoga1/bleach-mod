package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;

/**
 * What a scattered blade sends out: a box about one point, no entity, that flies straight to the creature its wielder looks
 * at, or to where his look meets stone or its reach ends, while he holds the technique key; and then home to his hilt.
 * Stone, and a Dankū that would hold his Getsuga Tenshō, hold it, and undo it on its way home. From one of its windows to
 * the next it goes only at its dragged pace, if it has one, so that who runs leaves it. Nobody within its ring of him is in
 * it. What it does to them, and its look, are its art's ({@link Petals}, {@link Ash}).
 *
 * <p>One that is {@code apart} is two boxes, so far to either side of where he looks. Each flies, is stopped, undone, blown
 * apart and comes home by itself, and one left alone goes where he looks itself. They share the rest: the hold and its cost,
 * the wait, and the window, in which who stands in both is met once.
 */
public record Cloud(double reach, DoubleValue speed, @Nullable DoubleSupplier dragged, DoubleValue cost, double ring,
                    double half, double apart, BiConsumer<ServerLevel, Vec3> look, Window art) {
    /** Ticks it can be held out, between two of its windows, and until the next once it is home. */
    public static final int HELD_TICKS = 200, WINDOW_TICKS = 10, REST_TICKS = 20;
    /** Half the side of a Shikai's box. */
    static final double HALF = 1.25;
    /** Its flight home in a tick; how near the hilt is home, and how near his eyes it is not drawn. */
    private static final double HOMEWARD = 0.6, HOME = 1.0, UNDRAWN = 2.0;
    /** The least harm that blows an art apart, and what its box gains, as a shot a body stops ends on that very box. */
    private static final double BLOWN = 8.0, GRAZE = 0.01;

    interface Window {
        void open(ServerLevel level, Player wielder, SoulData data, Vec3 at, List<LivingEntity> in);

        /** Each tick of it while it is held. */
        default void tick(ServerLevel level) {
        }

        /** The key comes up, the blade still able. If the art puts nothing in its place, it flies home. */
        default void letGo(Player wielder, SoulData data) {
        }
    }

    /** The one a soul has out: where its middle is, or each of two, and when a window may next open, till when it is slow. */
    record Cast(Cloud cloud, List<Vec3> at, long windowAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            cloud.tick(level, wielder, data, now, this);
        }

        @Override
        public void loose(Player wielder, SoulData data, long now) {
            cloud.art().letGo(wielder, data);
        }

        @Override
        public SpiritArt.Cast blown(Player wielder, Predicate<AABB> met) {
            List<Vec3> left = at.stream().filter(each -> !met.test(cloud.box(each))).toList();
            return left.size() == at.size() ? this : left.isEmpty() ? null : new Cast(cloud, left, windowAt);
        }
    }

    /** Where this soul's are, none with none out. */
    public static List<Vec3> placesOf(SoulData data) {
        return data.cast instanceof Cast cast ? cast.at() : List.of();
    }

    /** Where this soul's one is, or null with none out. */
    @Nullable
    public static Vec3 placeOf(SoulData data) {
        return placesOf(data).stream().findFirst().orElse(null);
    }

    private AABB box(Vec3 at) {
        return new AABB(at, at).inflate(half);
    }

    /** Whether the soul can pay another tick and keep a second's cost, on which its release outlasts the way home. */
    boolean affords(SoulData data) {
        return data.reiryoku() - 1.05 * BleachConfig.get(cost) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    void begin(Player wielder, SoulData data, long now) {
        data.cast = new Cast(this, Collections.nCopies(apart > 0.0 ? 2 : 1, hilt(wielder)), now - 1);
    }

    /** Ends what this soul has out, if anything, where it is, and the hold with it; and the crest its sting has left. */
    public static void end(SoulData data, long now, int rest) {
        data.crest = null;
        if (data.cast != null) {
            data.artReadyAt = data.cast.rests() ? now + rest : data.artReadyAt;
            data.cast.ended();
            data.cast = null;
            data.gatherStartedAt = SoulData.NEVER;
        }
    }

    /**
     * What a blast does to the arts out in this level, once it has struck, so that a wall is there for its harm, and from
     * where it began to where it stopped: of {@link #BLOWN} harm or more, by one who may strike the wielder, it scatters
     * each whose box it met, this wide and high to either side of its middle, if that box is one it may touch at all, but
     * none past stone or a Dankū that holds. A wielder left with one of two is not told, and does not wait.
     */
    public static void blownBy(ServerLevel level, @Nullable Entity shooter, Vec3 from, Vec3 to, double wide, double high,
                               float harm, DankuWall.Art blast, Predicate<AABB> touches) {
        if (harm < BLOWN || from.equals(to)) {
            return;
        }
        Enma.blown(level, shooter, from, to);
        for (ServerPlayer wielder : level.players()) {
            SoulData data = SoulLogic.get(wielder);
            SpiritArt.Cast out = data.cast;
            if (out == null || !CeroBeam.mayStrike(shooter, wielder)) {
                continue;
            }
            SpiritArt.Cast left = out.blown(wielder, box -> {
                AABB grown = box.inflate(wide + GRAZE, high + GRAZE, wide + GRAZE);
                Vec3 at = grown.contains(from) ? from : grown.clip(from, to).orElse(null);
                return at != null && touches.test(box) && CeroBeam.inTheOpen(level, at, box)
                        && !DankuWall.shelters(level, at, box.getCenter(), shooter, blast);
            });
            if (left == null) {
                wielder.displayClientMessage(Component.translatable(out.scattered()).withStyle(ChatFormatting.GRAY), true);
                end(data, level.getGameTime(), 20 * BleachConfig.get(BleachConfig.ZANPAKUTO_ARTS_SCATTERED_SECONDS));
            } else {
                data.cast = left;
            }
        }
    }

    private static Vec3 hilt(Player wielder) {
        return wielder.getEyePosition().subtract(0.0, 0.4, 0.0);
    }

    /** Whether it is held out this tick, which is then paid for. Held too long, or past what the soul can pay, it is not. */
    boolean held(SoulData data, long now) {
        boolean held = data.isGathering() && now - data.gatherStartedAt < HELD_TICKS && affords(data);
        if (held) {
            data.setReiryoku(data.reiryoku() - (float) (BleachConfig.get(cost) * data.maxReiryoku() / 20.0));
        } else {
            data.gatherStartedAt = SoulData.NEVER;
        }
        return held;
    }

    /**
     * One tick of it, paid for only while held, after which it turns home. Left twice its reach behind, as by a teleport,
     * or come to where nothing is loaded, it is lost. Its art's wait runs from the last of it.
     */
    private void tick(ServerLevel level, Player wielder, SoulData data, long now, Cast cast) {
        boolean held = held(data, now);
        if (held) {
            art.tick(level);
        }
        double step = !held ? HOMEWARD
                : dragged != null && now <= cast.windowAt() ? dragged.getAsDouble() : BleachConfig.get(speed);
        Vec3 hilt = hilt(wielder), goal = held ? aim(wielder) : hilt;
        // Out to his right for the first of two, and as far to his left for the other.
        Vec3 aside = held && cast.at().size() > 1
                ? Vec3.directionFromRotation(0.0F, wielder.getYRot() + 90.0F).scale(apart) : Vec3.ZERO;
        List<Vec3> places = new ArrayList<>();
        boolean undone = false;
        for (Vec3 from : cast.at()) {
            Vec3 way = goal.add(aside).subtract(from);
            Vec3 to = from.add(way.length() <= step ? way : way.normalize().scale(step));
            aside = aside.reverse();
            double away = from.distanceTo(hilt);
            if (!held && away <= HOME || away > 2.0 * reach || !level.isLoaded(BlockPos.containing(to))) {
                continue;
            }
            SpiritClip.Hit hit = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, wielder));
            boolean stopped = hit.block().getType() != HitResult.Type.MISS
                    || DankuWall.shelters(level, from, to, wielder, DankuWall.Art.GETSUGA);
            if (hit.negated()) {
                SpiritClip.fizzle(level, hit.block().getLocation(), SoundSource.PLAYERS);
                undone = true;
            } else if (!stopped || held) {
                places.add(stopped ? from : to);
            }
        }
        if (places.isEmpty()) {
            end(data, now, undone ? 20 * BleachConfig.get(BleachConfig.ZANPAKUTO_ARTS_SCATTERED_SECONDS) : REST_TICKS);
            return;
        }
        Set<LivingEntity> met = new HashSet<>();
        List<List<LivingEntity>> in = places.stream()
                .map(at -> in(level, wielder, at).stream().filter(met::add).toList()).toList();
        boolean opens = !met.isEmpty() && now >= cast.windowAt();
        data.cast = new Cast(this, places, opens ? now + WINDOW_TICKS : cast.windowAt());
        for (int i = 0; i < places.size(); i++) {
            Vec3 at = places.get(i);
            if (opens && !in.get(i).isEmpty()) {
                art.open(level, wielder, data, at, in.get(i));
            }
            if (now % 2 == 0 && at.distanceTo(wielder.getEyePosition()) >= UNDRAWN) {
                look.accept(level, at);
            }
        }
    }

    /** Where he sends it: a creature's middle, or a little into the stone he looks at, for Sekkiseki undoes what meets it. */
    private Vec3 aim(Player wielder) {
        HitResult seen = GintoSpells.look(wielder, reach);
        return seen instanceof EntityHitResult body ? body.getEntity().getBoundingBox().getCenter()
                : seen.getLocation().add(wielder.getLookAngle().scale(0.3));
    }

    /** Those in it whom his Cero could strike, out of the ring, and whom neither stone nor Dankū keeps from its middle. */
    private List<LivingEntity> in(ServerLevel level, Player wielder, Vec3 at) {
        Vec3 body = wielder.getBoundingBox().getCenter();
        return SpiritProjectiles.creaturesIn(level, box(at), each -> CeroBeam.mayStrike(wielder, each)
                && each.getBoundingBox().distanceToSqr(body) >= ring * ring
                && CeroBeam.inTheOpen(level, at, each.getBoundingBox())
                && !DankuWall.shelters(level, at, each.getBoundingBox().getCenter(), wielder, DankuWall.Art.GETSUGA));
    }
}
