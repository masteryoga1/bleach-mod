package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.soul.SoulKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Somebody has something to say. It is over once all have read it who were near. */
final class TalkScene extends Scene {
    private static final List<String> SOULS = List.of(".human", ".hollow", ".ghost", ".fighter");

    private final StoryFace who;
    @Nullable
    private final Spot spot;
    private final List<StoryFace> lines;
    /** Which line is another one for each kind of soul, or 0. */
    private int greets;
    /** What stands beside that one, if anything. */
    @Nullable
    private StoryThing.Kind beside;
    @Nullable
    private StoryFace leaves;
    /** Who stands there as well, and where there is a nest with an owl on it. */
    private List<StoryFace> others = List.of();
    @Nullable
    private Spot nest;

    /**
     * @param spot  where that one stands, or null for Mugi who is with them
     * @param lines who says each line
     */
    TalkScene(String key, StoryFace who, @Nullable Spot spot, StoryFace... lines) {
        super(key);
        this.who = who;
        this.spot = spot;
        this.lines = List.of(lines);
    }

    TalkScene greets(int line) {
        greets = line;
        return this;
    }

    /** That one runs off as it begins. */
    TalkScene leaves(StoryFace one) {
        leaves = one;
        return this;
    }

    /** These stand beside that one. */
    TalkScene and(StoryFace... these) {
        others = List.of(these);
        return this;
    }

    /** The owl is there on its nest, as it is at that time. */
    TalkScene nest(Spot at) {
        nest = at;
        return this;
    }

    TalkScene with(StoryThing.Kind thing) {
        beside = thing;
        return this;
    }

    StoryFace who() {
        return who;
    }

    @Override
    boolean along(StoryRun run) {
        return super.along(run) && (who != StoryFace.MUGI || spot == null);
    }

    @Override
    boolean calm() {
        return spot != null;
    }

    @Nullable
    @Override
    BlockPos where(StoryRun run, ServerLevel level) {
        return spot != null ? run.spot(level, key(), spot) : run.mugi() != null ? run.mugi().blockPosition() : null;
    }

    @Override
    void tick(StoryRun run, ServerLevel level, List<ServerPlayer> here) {
        StoryFolk off = leaves == null ? null : run.figure(leaves);
        if (off != null && !off.isFleeing()) {
            // Away from whoever is nearest.
            Vec3 from = here.stream().min(Comparator.comparingDouble(each -> each.distanceToSqr(off))).orElseThrow().position();
            off.flees(off.position().add(off.position().subtract(from).multiply(1.0, 0.0, 1.0).normalize().scale(16.0)));
        }
        if (nest != null) {
            OwlScene.stage(run, level, nest, here);
        }
        BlockPos at = spot == null ? null : where(run, level);
        if (at == null || !run.stands(level, at, here)) {
            return;
        }
        at = run.settle(level, key(), at);
        StoryFolk boy = who == StoryFace.ASAHI || others.contains(StoryFace.ASAHI) ? run.figure(StoryFace.BOY) : null;
        if (boy != null) {
            // He knows his name now.
            boy.plays(run, StoryFace.ASAHI);
        }
        for (int i = 0; i < others.size(); i++) {
            if (run.figure(others.get(i)) == null) {
                // To its left and its right, a step behind.
                Vec3 towards = here.getFirst().position().subtract(at.getBottomCenter()).multiply(1.0, 0.0, 1.0);
                Vec3 by = at.getBottomCenter().add((towards.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : towards.normalize()).yRot((i % 2 == 0 ? 1.0F : -1.0F) * 1.9F).scale(1.7 + i / 2));
                run.enter(level, StoryFolk.of(level, run, others.get(i), run.settle(level, key() + "." + others.get(i).key(), BlockPos.containing(by)), here.getFirst()));
            }
        }
        if (who == StoryFace.MUGI) {
            run.waits(level, at);
        } else if (run.figure(who) == null) {
            StoryFolk folk = StoryFolk.of(level, run, who, at, here.getFirst());
            run.enter(level, folk);
            if (beside != null && run.stands(beside, 0) == null) {
                // To its right, and a little before it.
                StoryThing thing = StoryThing.of(level, run, beside, 0, at);
                Vec3 by = thing.position().add(Vec3.directionFromRotation(0.0F, folk.getYRot() + 62.0F).scale(1.3));
                thing.moveTo(by.x, by.y, by.z, folk.getYRot(), 0.0F);
                run.enter(level, thing);
            }
        }
    }

    @Nullable
    @Override
    Entity aim(StoryRun run, ServerPlayer player) {
        return who == StoryFace.MUGI ? run.mugi() : run.figure(who);
    }

    @Override
    boolean needs(StoryFace one) {
        return one == who || others.contains(one);
    }

    @Override
    void touched(StoryRun run, ServerPlayer by, Entity what) {
        if (what instanceof StoryFigure figure && figure.face() == who) {
            figure.talks();
            run.say(by, all(by), true);
        }
    }

    private List<StoryLine> all(ServerPlayer by) {
        List<StoryLine> said = new ArrayList<>();
        for (int line = 1; line <= lines.size(); line++) {
            said.add(new StoryLine(lines.get(line - 1), words("." + line + (line == greets ? "." + soul(by) : ""), by.getDisplayName())));
        }
        return said;
    }

    @Override
    List<StoryFace> faces() {
        return lines;
    }

    @Override
    public List<Component> allWords() {
        List<Component> all = new ArrayList<>();
        for (int line = 1; line <= lines.size(); line++) {
            for (String more : line == greets ? SOULS : List.of("")) {
                all.add(words("." + line + more));
            }
        }
        return all;
    }

    /** What somebody who has never met one sees in this soul. */
    private static String soul(ServerPlayer by) {
        return switch (SoulKind.of(by)) {
            case HUMAN -> "human";
            case HOLLOW -> "hollow";
            case SOUL, HELL -> "ghost";
            case SHINIGAMI, QUINCY, FULLBRINGER, ARRANCAR -> "fighter";
        };
    }

    @Override
    void said(StoryRun run, ServerLevel level) {
        run.meets(who);
        run.next(level);
    }
}
