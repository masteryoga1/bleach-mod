package io.github.masteryoga1.bleach.story;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;

/** Things that lie about, in whatever order they are found. */
final class FindScene extends Scene {
    private static final double WALKS_INTO = 0.3;

    private final StoryThing.Kind kind;
    private final List<Spot> spots;
    /** Whether the next one is there only when the one before it is found: a trail. */
    private boolean trail;

    FindScene(String key, StoryThing.Kind kind, Spot... spots) {
        super(key);
        this.kind = kind;
        this.spots = List.of(spots);
    }

    FindScene trail() {
        trail = true;
        return this;
    }

    /** Whether it is time for this one. */
    private boolean turn(StoryRun run, int thing) {
        return !trail || Integer.bitCount(run.bits()) == thing;
    }

    private boolean found(StoryRun run, int thing) {
        return (run.bits() & 1 << thing) != 0;
    }

    private BlockPos at(StoryRun run, ServerLevel level, int thing) {
        return run.spot(level, key() + "." + thing, spots.get(thing));
    }

    /** The nearest to one of them that nobody has found. */
    @Nullable
    @Override
    BlockPos where(StoryRun run, ServerLevel level) {
        List<ServerPlayer> here = run.here(level);
        return IntStream.range(0, spots.size()).filter(thing -> !found(run, thing) && turn(run, thing)).mapToObj(thing -> at(run, level, thing)).filter(at -> at != null)
                .min(Comparator.comparingDouble(at -> here.stream().mapToDouble(each -> each.blockPosition().distSqr(at)).min().orElse(0.0))).orElse(null);
    }

    @Override
    void tick(StoryRun run, ServerLevel level, List<ServerPlayer> here) {
        for (int thing = 0; thing < spots.size(); thing++) {
            BlockPos at = found(run, thing) ? null : at(run, level, thing);
            StoryThing there = run.thing(kind, thing);
            if (kind == StoryThing.Kind.LAMP && found(run, thing) && run.stands(kind, thing) == null) {
                // One that is lit goes on shining, also for who comes back to it.
                BlockPos lit = at(run, level, thing);
                if (lit != null && run.stands(level, lit, here)) {
                    StoryThing lamp = StoryThing.of(level, run, kind, thing, run.settle(level, key() + "." + thing, lit));
                    lamp.burst();
                    run.enter(level, lamp);
                }
                continue;
            }
            if (there != null) {
                // Whoever walks into it has found it as well.
                if (!there.isTired()) {
                    continue;
                }
                ServerPlayer finder = here.stream().filter(each -> each.getBoundingBox().inflate(WALKS_INTO).intersects(there.getBoundingBox())).findFirst().orElse(null);
                if (finder != null) {
                    touched(run, finder, there);
                    return;
                }
            } else if (at != null && turn(run, thing) && run.stands(level, at, here)) {
                run.enter(level, StoryThing.of(level, run, kind, thing, run.settle(level, key() + "." + thing, at)));
            }
        }
    }

    @Nullable
    @Override
    Entity aim(StoryRun run, ServerPlayer player) {
        // What hops about may be far from where it lay.
        return IntStream.range(0, spots.size()).mapToObj(index -> run.thing(kind, index)).filter(thing -> thing != null).min(Comparator.comparingDouble(thing -> thing.distanceToSqr(player))).orElse(null);
    }

    /** Each is led to the one nearest to it. */
    @Nullable
    @Override
    BlockPos where(StoryRun run, ServerPlayer player) {
        return IntStream.range(0, spots.size()).filter(thing -> !found(run, thing) && turn(run, thing)).mapToObj(thing -> at(run, player.serverLevel(), thing)).filter(at -> at != null)
                .min(Comparator.comparingDouble(at -> player.blockPosition().distSqr(at))).orElse(null);
    }

    @Override
    public List<Component> allWords() {
        return IntStream.rangeClosed(1, spots.size()).<Component>mapToObj(thing -> words("." + thing)).toList();
    }

    @Override
    void touched(StoryRun run, ServerPlayer by, Entity what) {
        if (!(what instanceof StoryThing thing) || thing.kind() != kind || found(run, thing.index())) {
            return;
        }
        if (!thing.isTired()) {
            thing.hop(by);
            return;
        }
        thing.burst();
        run.bits(run.bits() | 1 << thing.index());
        Stories.changed(by.server);
        run.each(each -> {
            each.sendSystemMessage(words("." + (thing.index() + 1)).withStyle(ChatFormatting.LIGHT_PURPLE));
            Stories.sound(each, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F + 0.15F * done(run));
            Stories.sound(each, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F);
        });
        if (done(run) >= spots.size()) {
            run.next(by.serverLevel());
        }
    }

    @Override
    public int done(StoryRun run) {
        return Integer.bitCount(run.bits());
    }

    @Override
    public int of(StoryRun run) {
        return spots.size();
    }
}
