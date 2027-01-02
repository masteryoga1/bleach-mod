package io.github.masteryoga1.bleach.story;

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

/** Somebody runs away from them, from one place to the next, until it can run no more. */
final class ChaseScene extends Scene {
    /** From how near it takes fright, and how long it looks about first, in ticks. */
    private static final double SCARED = 6.5;
    private static final int LOOKS_TICKS = 15;

    private final StoryFace who;
    private final List<Spot> spots;

    ChaseScene(String key, StoryFace who, Spot... spots) {
        super(key);
        this.who = who;
        this.spots = List.of(spots);
    }

    private BlockPos at(StoryRun run, ServerLevel level, int place) {
        return run.spot(level, key() + "." + place, spots.get(Math.min(place, spots.size() - 1)));
    }

    @Nullable
    @Override
    BlockPos where(StoryRun run, ServerLevel level) {
        return at(run, level, run.bits());
    }

    @Override
    void tick(StoryRun run, ServerLevel level, List<ServerPlayer> here) {
        int place = Math.min(run.bits(), spots.size() - 1);
        BlockPos at = at(run, level, place);
        if (at == null || !run.stands(level, at, here)) {
            return;
        }
        StoryFolk one = run.figure(who);
        if (one == null) {
            run.enter(level, StoryFolk.of(level, run, who, run.settle(level, key() + "." + place, at), here.getFirst()));
            return;
        }
        if (one.isFleeing() || one.tickCount < LOOKS_TICKS || here.stream().noneMatch(each -> each.distanceToSqr(one) < SCARED * SCARED)) {
            return;
        }
        run.bits(place + 1);
        Stories.changed(level.getServer());
        run.each(each -> {
            each.sendSystemMessage(words("." + (place + 1)).withStyle(ChatFormatting.LIGHT_PURPLE));
            Stories.sound(each, SoundEvents.ALLAY_HURT, 1.3F);
        });
        if (place + 1 >= spots.size()) {
            run.next(level);
        } else {
            BlockPos to = at(run, level, place + 1);
            one.flees(to == null ? one.position() : to.getBottomCenter());
        }
    }

    @Nullable
    @Override
    Entity aim(StoryRun run, ServerPlayer player) {
        StoryFolk one = run.figure(who);
        return one == null || one.isFleeing() ? null : one;
    }

    @Override
    public List<Component> allWords() {
        return IntStream.rangeClosed(1, spots.size()).<Component>mapToObj(place -> words("." + place)).toList();
    }

    @Override
    public int done(StoryRun run) {
        return run.bits();
    }

    @Override
    public int of(StoryRun run) {
        return spots.size();
    }
}
