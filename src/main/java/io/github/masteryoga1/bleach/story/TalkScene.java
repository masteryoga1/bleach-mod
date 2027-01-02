package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.soul.SoulKind;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Somebody has something to say. It is over once all have read it who were near. */
final class TalkScene extends Scene {
    private static final List<String> SOULS = List.of(".human", ".hollow", ".ghost", ".fighter");

    private final StoryFace who;
    @Nullable
    private final Spot spot;
    private final List<StoryFace> lines;
    /** Which line is another one for each kind of soul, or 0. */
    private int greets;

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
        BlockPos at = spot == null ? null : where(run, level);
        if (at == null || !run.stands(level, at, here)) {
            return;
        }
        at = run.settle(level, key(), at);
        if (who == StoryFace.MUGI) {
            run.waits(level, at);
        } else if (run.figure(who) == null) {
            run.enter(level, StoryFolk.of(level, run, who, at, here.getFirst()));
        }
    }

    @Nullable
    @Override
    Entity aim(StoryRun run, ServerPlayer player) {
        return who == StoryFace.MUGI ? run.mugi() : run.figure(who);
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
