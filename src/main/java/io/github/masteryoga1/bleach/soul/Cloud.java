package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import java.util.List;
import java.util.function.BiConsumer;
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
 * the next it keeps only its drag's share of its speed, if it has a drag, so that who runs leaves it. Nobody within its ring
 * of him is in it. What it does to them, and its look, are its art's ({@link Petals}, {@link Ash}).
 */
public record Cloud(double reach, DoubleValue speed, @Nullable DoubleValue drag, DoubleValue cost, double ring,
                    BiConsumer<ServerLevel, Vec3> look, Window art) {
    /** Ticks it can be held out, between two of its windows, and until the next once it is home. */
    public static final int HELD_TICKS = 200, WINDOW_TICKS = 10, REST_TICKS = 20;
    /** Half its box's side; its flight home in a tick; how near the hilt is home, and how near his eyes it is not drawn. */
    private static final double HALF = 1.25, HOMEWARD = 0.6, HOME = 1.0, UNDRAWN = 2.0;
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

    /** The one a soul has out: where its middle is, and when its next window may open, till when it is slow. */
    record Cast(Cloud cloud, Vec3 at, long windowAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            cloud.tick(level, wielder, data, now, this);
        }

        @Override
        public void loose(Player wielder, SoulData data, long now) {
            cloud.art().letGo(wielder, data);
        }

        @Override
        public AABB box(Player wielder) {
            return new AABB(at, at).inflate(HALF);
        }
    }

    /** Where this soul's is, or null with none out. */
    @Nullable
    public static Vec3 placeOf(SoulData data) {
        return data.cast instanceof Cast cast ? cast.at() : null;
    }

    /** Whether the soul can pay another tick and keep a second's cost, on which its release outlasts the way home. */
    boolean affords(SoulData data) {
        return data.reiryoku() - 1.05 * BleachConfig.get(cost) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    void begin(Player wielder, SoulData data, long now) {
        data.cast = new Cast(this, hilt(wielder), now - 1);
    }

    /** Ends what this soul has out, if anything, where it is, and the hold with it; and the crest its sting has left. */
    static void end(SoulData data, long now, int rest) {
        data.crest = null;
        if (data.cast != null) {
            data.artReadyAt = data.cast.rests() ? now + rest : data.artReadyAt;
            data.cast = null;
            data.gatherStartedAt = SoulData.NEVER;
        }
    }

    /**
     * What a blast does to the arts out in this level, once it has struck, so that a wall is there for its harm, and from
     * where it began to where it stopped: of {@link #BLOWN} harm or more, by one who may strike the wielder, it scatters
     * each whose box it met, this wide and high to either side of its middle, if that box is one it may touch at all, but
     * none past stone or a Dankū that holds.
     */
    public static void blownBy(ServerLevel level, @Nullable Entity shooter, Vec3 from, Vec3 to, double wide, double high,
                               float harm, DankuWall.Art blast, Predicate<AABB> touches) {
        if (harm < BLOWN || from.equals(to)) {
            return;
        }
        for (ServerPlayer wielder : level.players()) {
            SoulData data = SoulLogic.get(wielder);
            AABB box = data.cast == null ? null : data.cast.box(wielder);
            if (box == null || !CeroBeam.mayStrike(shooter, wielder)) {
                continue;
            }
            AABB grown = box.inflate(wide + GRAZE, high + GRAZE, wide + GRAZE);
            Vec3 at = grown.contains(from) ? from : grown.clip(from, to).orElse(null);
            if (at != null && touches.test(box) && CeroBeam.inTheOpen(level, at, box)
                    && !DankuWall.shelters(level, at, box.getCenter(), shooter, blast)) {
                wielder.displayClientMessage(Component.translatable(data.cast.scattered())
                        .withStyle(ChatFormatting.GRAY), true);
                end(data, level.getGameTime(), 20 * BleachConfig.get(BleachConfig.ZANPAKUTO_ARTS_SCATTERED_SECONDS));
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
     * or come to where nothing is loaded, it is lost.
     */
    private void tick(ServerLevel level, Player wielder, SoulData data, long now, Cast cast) {
        boolean held = held(data, now);
        if (held) {
            art.tick(level);
        }
        double slowed = drag != null && now <= cast.windowAt() ? BleachConfig.get(drag) : 1.0;
        double step = held ? BleachConfig.get(speed) * slowed : HOMEWARD;
        Vec3 way = (held ? aim(wielder) : hilt(wielder)).subtract(cast.at());
        Vec3 to = cast.at().add(way.length() <= step ? way : way.normalize().scale(step));
        double away = cast.at().distanceTo(hilt(wielder));
        if (!held && away <= HOME || away > 2.0 * reach || !level.isLoaded(BlockPos.containing(to))) {
            end(data, now, REST_TICKS);
            return;
        }
        SpiritClip.Hit hit = SpiritClip.clip(level, new ClipContext(cast.at(), to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wielder));
        boolean stopped = hit.block().getType() != HitResult.Type.MISS
                || DankuWall.shelters(level, cast.at(), to, wielder, DankuWall.Art.GETSUGA);
        if (hit.negated()) {
            SpiritClip.fizzle(level, hit.block().getLocation(), SoundSource.PLAYERS);
        }
        if (hit.negated() || stopped && !held) {
            end(data, now, hit.negated() ? 20 * BleachConfig.get(BleachConfig.ZANPAKUTO_ARTS_SCATTERED_SECONDS) : REST_TICKS);
            return;
        }
        Vec3 at = stopped ? cast.at() : to;
        List<LivingEntity> in = in(level, wielder, at);
        boolean opens = !in.isEmpty() && now >= cast.windowAt();
        data.cast = new Cast(this, at, opens ? now + WINDOW_TICKS : cast.windowAt());
        if (opens) {
            art.open(level, wielder, data, at, in);
        }
        if (now % 2 == 0 && at.distanceTo(wielder.getEyePosition()) >= UNDRAWN) {
            look.accept(level, at);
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
        return SpiritProjectiles.creaturesIn(level, new AABB(at, at).inflate(HALF), each -> CeroBeam.mayStrike(wielder, each)
                && each.getBoundingBox().distanceToSqr(body) >= ring * ring
                && CeroBeam.inTheOpen(level, at, each.getBoundingBox())
                && !DankuWall.shelters(level, at, each.getBoundingBox().getCenter(), wielder, DankuWall.Art.GETSUGA));
    }
}
