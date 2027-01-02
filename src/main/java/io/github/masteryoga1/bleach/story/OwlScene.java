package io.github.masteryoga1.bleach.story;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The fight with {@link Nemurazu}: he is tired out, hides in his feathers until three dreams have been caught for him, and so again until he sleeps. */
final class OwlScene extends Scene {
    /** How many dreams bring him out of his feathers, how far from his nest they come down, and by what number the first goes: each time others. */
    private static final int DREAMS = 3;
    private static final double FAR = 9.0;
    /** From how near one has caught a dream, without a hand on it. */
    private static final double WALKS_INTO = 0.4;
    /** What is kept of it beside that: that he is tired out now, and hides. */
    private static final int HIDES = 1 << 8;

    private final Spot nest;

    OwlScene(String key, Spot nest) {
        super(key);
        this.nest = nest;
    }

    @Nullable
    @Override
    BlockPos where(StoryRun run, ServerLevel level) {
        return nest(run, level, nest);
    }

    private static BlockPos nest(StoryRun run, ServerLevel level, Spot nest) {
        return run.spot(level, "nest", nest);
    }

    /** Has the nest stand there, and the owl sit on it: awake before the fight, and asleep after it. */
    @Nullable
    static Nemurazu stage(StoryRun run, ServerLevel level, Spot where, List<ServerPlayer> here) {
        BlockPos at = nest(run, level, where);
        if (at == null || !run.stands(level, at, here)) {
            return null;
        }
        at = run.settle(level, "nest", at);
        if (run.stands(StoryThing.Kind.NEST, 0) == null) {
            run.enter(level, StoryThing.of(level, run, StoryThing.Kind.NEST, 0, at));
        }
        Nemurazu owl = run.owl();
        if (owl == null) {
            int fight = IntStream.range(0, run.chapter().scenes().size()).filter(scene -> run.chapter().scenes().get(scene) instanceof OwlScene).findFirst().orElse(0);
            boolean hides = run.at() == fight && (run.bits() & HIDES) != 0;
            owl = Nemurazu.of(level, run, at, run.at() < fight ? 0 : run.at() > fight ? Nemurazu.TIMES : (run.bits() & ~HIDES) / (DREAMS + 1) + (hides ? 1 : 0), hides, here.getFirst());
            run.enter(level, owl);
        }
        return owl;
    }

    /** He is tired out once more. */
    static void tired(StoryRun run, ServerLevel level) {
        run.bits(run.bits() | HIDES);
        Stories.changed(level.getServer());
    }

    /** How often he was brought out of his feathers, and how many dreams are caught for the next time, as one number. */
    private static int caught(StoryRun run) {
        return (run.bits() & ~HIDES) % (DREAMS + 1);
    }

    @Override
    void tick(StoryRun run, ServerLevel level, List<ServerPlayer> here) {
        Nemurazu owl = stage(run, level, nest, here);
        if (owl == null) {
            return;
        }
        run.strong = Math.max(1, here.size());
        if (owl.isAsleep()) {
            run.foes().forEach(BadDream::fade);
            here.forEach(Stories::comforts);
            run.next(level);
            return;
        }
        if (!owl.isHiding()) {
            return;
        }
        for (StoryThing dream : dreams(run).toList()) {
            ServerPlayer finder = here.stream().filter(each -> each.getBoundingBox().inflate(WALKS_INTO).intersects(dream.getBoundingBox())).findFirst().orElse(null);
            if (finder != null) {
                touched(run, finder, dream);
                return;
            }
        }
        if (!owl.waits()) {
            return;
        }
        for (int missing = (int) (DREAMS - caught(run) - dreams(run).count()); missing > 0; missing--) {
            comesDown(run, level, owl, caught(run) + (int) dreams(run).count());
        }
        // Bad dreams come along with the good ones.
        ServerPlayer prey = here.stream().filter(each -> !run.rests(each)).min(Comparator.comparingLong(each -> run.foes().stream().filter(foe -> foe.prey() == each).count())).orElse(null);
        if (prey != null && run.foes().size() < here.size() && level.getGameTime() > run.nextFoe) {
            run.enter(level, BadDream.of(level, run, prey));
            run.nextFoe = level.getGameTime() + 60;
        }
    }

    private static Stream<StoryThing> dreams(StoryRun run) {
        return run.cast().stream().filter(one -> one instanceof StoryThing thing && thing.kind() == StoryThing.Kind.DREAM && !thing.isBurst() && !thing.isRemoved()).map(StoryThing.class::cast);
    }

    /** Asahi throws one out of his sack, to some side of the nest where there is none. */
    private void comesDown(StoryRun run, ServerLevel level, Nemurazu owl, int index) {
        Vec3 middle = where(run, level).getBottomCenter();
        double angle = (index % DREAMS + 0.2 + 0.6 * level.random.nextDouble()) * Mth.TWO_PI / DREAMS + owl.times();
        BlockPos at = BlockPos.containing(middle.add(Math.cos(angle) * FAR, 0.0, Math.sin(angle) * FAR));
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        run.enter(level, StoryThing.of(level, run, StoryThing.Kind.DREAM, index, at.atY(Mth.clamp(ground, at.getY() - 8, at.getY() + 8))));
    }

    @Override
    void touched(StoryRun run, ServerPlayer by, Entity what) {
        Nemurazu owl = run.owl();
        if (!(what instanceof StoryThing dream) || dream.kind() != StoryThing.Kind.DREAM || dream.isBurst() || owl == null || !owl.isHiding()) {
            return;
        }
        dream.burst();
        run.bits(run.bits() + 1);
        boolean all = caught(run) == DREAMS;
        run.each(each -> {
            Stories.sound(each, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F + 0.2F * caught(run));
            Stories.sound(each, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F);
        });
        if (all) {
            // Off to him with them: he has them, and the next time begins anew.
            run.bits((run.bits() & ~HIDES) + 1);
            run.foes().forEach(BadDream::fade);
            owl.nods();
            run.each(each -> each.sendSystemMessage(words(".nods").withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        Stories.changed(by.server);
    }

    @Override
    public MutableComponent tells(StoryRun run) {
        Nemurazu owl = run.owl();
        return owl == null ? words("") : owl.isHiding() ? words(".hides") : owl.doing() == Nemurazu.Doing.NODS ? words(".nods") : words("");
    }

    @Nullable
    @Override
    Entity aim(StoryRun run, ServerPlayer player) {
        Nemurazu owl = run.owl();
        return owl != null && owl.isHiding() ? dreams(run).min(Comparator.comparingDouble(dream -> dream.distanceToSqr(player))).<Entity>map(dream -> dream).orElse(owl) : owl;
    }

    @Override
    boolean fights() {
        return true;
    }

    @Override
    public List<Component> allWords() {
        return List.of(words(""), words(".hides"), words(".nods"));
    }

    @Override
    public int done(StoryRun run) {
        return of(run) == 0 ? 0 : caught(run);
    }

    @Override
    public int of(StoryRun run) {
        return run.owl() != null && run.owl().isHiding() ? DREAMS : 0;
    }
}
