package io.github.masteryoga1.bleach.story;

import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Bad dreams to beat, a few at a time. They wait till somebody comes, and for whoever is still reading. */
final class FightScene extends Scene {
    /** From how near they are about it, and how far off all are before they let it be. */
    private static final double STARTS = 18.0, LETS_BE = 44.0;
    /** How many more there are for each friend, and how soon after another one the next comes, in ticks. */
    private static final int MORE = 3, PAUSE = 15;

    private final Spot spot;
    private final int many;

    FightScene(String key, Spot spot, int many) {
        super(key);
        this.spot = spot;
        this.many = many;
    }

    @Nullable
    @Override
    BlockPos where(StoryRun run, ServerLevel level) {
        return run.spot(level, key(), spot);
    }

    @Override
    void tick(StoryRun run, ServerLevel level, List<ServerPlayer> here) {
        BlockPos at = where(run, level);
        if (at == null) {
            return;
        }
        // Only those who have come fight, so only for them there is more to do.
        int strong = (int) here.stream().filter(each -> each.blockPosition().distSqr(at) < GONE * GONE).count();
        run.strong = Math.max(1, strong);
        if (strong > 0 && run.bits() > 0 && run.bits() >= of(run)) {
            won(run, level);
            return;
        }
        List<BadDream> foes = run.foes();
        double nearest = here.stream().mapToDouble(each -> each.blockPosition().distSqr(at)).min().orElse(Double.MAX_VALUE);
        if (nearest > LETS_BE * LETS_BE && foes.stream().noneMatch(foe -> here.stream().anyMatch(each -> each.distanceToSqr(foe) < STARTS * STARTS))) {
            foes.forEach(BadDream::fade);
            return;
        }
        List<ServerPlayer> ready = here.stream().filter(each -> each.blockPosition().distSqr(at) < LETS_BE * LETS_BE && !run.rests(each)).toList();
        if (ready.isEmpty() || foes.isEmpty() && nearest > STARTS * STARTS || foes.size() >= Math.min(of(run) - run.bits(), 2 + here.size())
                || !level.isPositionEntityTicking(at) || level.getGameTime() < run.nextFoe) {
            return;
        }
        if (foes.isEmpty() && run.bits() == 0) {
            run.each(each -> Stories.sound(each, SoundEvents.PHANTOM_AMBIENT, 0.7F));
        }
        ServerPlayer prey = ready.stream().min(Comparator.comparingLong(each -> foes.stream().filter(foe -> foe.prey() == each).count())).orElseThrow();
        run.enter(level, BadDream.of(level, run, prey));
        run.nextFoe = level.getGameTime() + PAUSE;
    }

    @Nullable
    @Override
    Entity aim(StoryRun run, ServerPlayer player) {
        return run.foes().stream().min(Comparator.comparingDouble(foe -> foe.distanceToSqr(player))).orElse(null);
    }

    @Override
    void beaten(StoryRun run, LivingEntity foe) {
        run.bits(run.bits() + 1);
        Stories.changed(foe.getServer());
        won(run, (ServerLevel) foe.level());
    }

    private void won(StoryRun run, ServerLevel level) {
        if (run.bits() >= of(run)) {
            run.foes().forEach(BadDream::fade);
            // Mugi has eaten well, and lets them feel it.
            run.here(level).stream().filter(each -> each.blockPosition().distSqr(where(run, level)) < GONE * GONE).forEach(Stories::comforts);
            run.next(level);
        }
    }

    @Override
    boolean fights() {
        return true;
    }

    @Override
    public int done(StoryRun run) {
        return run.bits();
    }

    @Override
    public int of(StoryRun run) {
        return many + MORE * (run.strong - 1);
    }
}
