package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.KidoLessons;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Tessai Tsukabishi, once Grand Kidō Chief, who keeps shop with Kisuke Urahara and stands behind the counter with him
 * ({@code BystanderKeeper}), in a gigai anyone sees. He greets every soul, and teaches a Shinigami the great Kidō one after
 * another, each for a task, and drills it once a day ({@link KidoLessons}).
 */
public final class Tessai extends Bystander implements DialogueNpc {
    /** How far his employer may be before he goes, in blocks. */
    private static final double STAYS_WITHIN = 8.0;
    /** Kisuke Urahara, whom he works for. Server side. */
    @Nullable
    private KisukeUrahara host;

    public Tessai(EntityType<? extends Tessai> type, Level level) {
        super(type, level);
    }

    /** Has him work for this one, by whom he stands from now on. */
    public void worksFor(KisukeUrahara host) {
        this.host = host;
    }

    /** With no Kisuke Urahara by him any more he goes too: the shop's next look sets him down again. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && host != null && (host.isRemoved() || !host.isAlive() || host.level() != level()
                || distanceTo(host) > STAYS_WITHIN)) {
            discard();
        }
    }

    @Override
    public String dialogueKey() {
        return "tessai";
    }

    @Override
    public void asked(ServerPlayer visitor) {
        SoulData soul = SoulLogic.get(visitor);
        DialogueView view = viewFor(soul, visitor.level());
        getLookControl().setLookAt(visitor, 30.0F, 30.0F);
        List<NpcAction> unready = NpcAction.KIDO_DRILL.allowedIn(view) && KidoLessons.drilled(soul,
                KidoLogic.lessonDay(level().getGameTime(), level().getDayTime())) ? List.of(NpcAction.KIDO_DRILL) : List.of();
        BleachNetwork.openDialogue(visitor, this, view, List.of(), unready, notes(soul, view));
    }

    /** What he has for this soul: nothing but a greeting, a task, a spell it has earned, or only his drill. */
    public static DialogueView viewFor(SoulData soul, Level level) {
        if (!KidoLessons.serves(soul)) {
            return DialogueView.TESSAI;
        }
        return switch (KidoSpell.registry(level).map(spells -> KidoLessons.stage(soul, spells)).orElse(KidoLessons.Stage.MASTERED)) {
            case MASTERED -> DialogueView.TESSAI_MASTERED;
            case TOO_LOW -> DialogueView.TESSAI_WAITS;
            case TO_SET -> DialogueView.TESSAI_TASK;
            case UNDERWAY -> DialogueView.TESSAI_UNDERWAY;
            case DONE -> DialogueView.TESSAI_LEARN;
        };
    }

    /** His words to one he does not teach go by what it is. */
    @Override
    public String speechKey(DialogueView view, SoulData visitor) {
        String key = DialogueNpc.super.speechKey(view, visitor);
        return view != DialogueView.TESSAI ? key : key + switch (visitor.state()) {
            case HOLLOW, ARRANCAR -> ".hollow";
            default -> ShinigamiLogic.isStudent(visitor) ? ".student" : ".other";
        };
    }

    /** The next spell with the level it needs, and its task with how much of it is done. */
    private List<Component> notes(SoulData soul, DialogueView view) {
        List<Component> notes = new ArrayList<>();
        Registry<KidoSpell> spells = KidoSpell.registry(level()).orElse(null);
        Holder.Reference<KidoSpell> next = spells == null || view == DialogueView.TESSAI ? null
                : KidoLessons.next(soul, spells).orElse(null);
        if (next == null) {
            return notes;
        }
        KidoSpell spell = next.value();
        KidoSpell.Lesson lesson = spell.lesson().orElseThrow();
        notes.add(Component.translatable("screen.bleach.dialogue.tessai.next", spell.title(), spell.level()));
        if (view != DialogueView.TESSAI_WAITS) {
            notes.add(Component.translatable("screen.bleach.dialogue.tessai.task", KidoLessons.task(lesson, spells)));
        }
        if (view == DialogueView.TESSAI_UNDERWAY) {
            notes.add(Component.translatable("screen.bleach.dialogue.tessai.done", soul.shinigami().kido().great().done(), lesson.count()));
        }
        return notes;
    }

    /** He looks again at what he has for this soul before he does what it pressed. */
    @Override
    public void perform(Player visitor, NpcAction action) {
        if (!(visitor instanceof ServerPlayer soul) || !talksTo(soul) || !action.allowedIn(viewFor(SoulLogic.get(soul), level()))) {
            return;
        }
        switch (action) {
            case KIDO_TASK -> KidoLessons.begin(soul);
            case KIDO_LEARN -> KidoLessons.learn(soul);
            case KIDO_DRILL -> KidoLessons.drill(soul, level().getGameTime(), level().getDayTime());
            default -> {
            }
        }
    }
}
