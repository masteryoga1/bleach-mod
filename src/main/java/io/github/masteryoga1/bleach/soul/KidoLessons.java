package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.TrainingDummy;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The great Kidō, which no level alone unlocks: Tessai Tsukabishi, once Grand Kidō Chief, teaches them one after another,
 * the lowest first ({@code entity.Tessai}). For each, a soul of its Kidō level is set a task, the {@link KidoSpell.Lesson}
 * in the spell's own file; what it does towards it counts here, wherever it does it, and when it is done he teaches the
 * spell. Once a day he drills whoever may learn from him. That a spell is taught is saved with the soul; it still needs its
 * level to be cast. Which spells are great is for the data to say: any with a lesson.
 */
public final class KidoLessons {
    /** Where a soul stands with him. */
    public enum Stage {
        /** It has learnt them all, or the world has none. */
        MASTERED,
        /** Its Kidō level is below the next one's. */
        TOO_LOW,
        /** The next one's task is his to set. */
        TO_SET,
        /** It is on that task. */
        UNDERWAY,
        /** That task is done: he will teach the spell. */
        DONE
    }

    /** The spell whose blows are landing now, by its id if the world has it, and how it was cast. */
    record Casting(Optional<ResourceLocation> spell, KidoLogic.Form form) {
    }

    private KidoLessons() {
    }

    static void register(IEventBus bus) {
        // Last, so that one something keeps alive is not counted.
        bus.addListener(EventPriority.LOWEST, KidoLessons::onDeath);
    }

    // ---- What there is to learn ----

    /** Whether this soul needs no lesson for this spell, or has had it. */
    public static boolean taught(SoulData data, Holder.Reference<KidoSpell> spell) {
        return spell.value().lesson().isEmpty() || great(data).taught().contains(spell.key().location());
    }

    /** The great spells, in the order he teaches them: by level, then as every spell is listed. */
    public static List<Holder.Reference<KidoSpell>> all(Registry<KidoSpell> spells) {
        return spells.holders().filter(spell -> spell.value().castable() && spell.value().lesson().isPresent())
                .sorted(Comparator.<Holder.Reference<KidoSpell>>comparingInt(spell -> spell.value().level())
                        .thenComparing(KidoSpell.ORDER)).toList();
    }

    /** The one he teaches this soul next, or empty once it has them all. */
    public static Optional<Holder.Reference<KidoSpell>> next(SoulData data, Registry<KidoSpell> spells) {
        return all(spells).stream().filter(spell -> !taught(data, spell)).findFirst();
    }

    /** Where this soul stands with him. A task for a spell that is not the next one, as after a command, is none. */
    public static Stage stage(SoulData data, Registry<KidoSpell> spells) {
        Holder.Reference<KidoSpell> next = next(data, spells).orElse(null);
        if (next == null) {
            return Stage.MASTERED;
        }
        if (great(data).task().filter(next.key().location()::equals).isPresent()) {
            return great(data).done() >= next.value().lesson().orElseThrow().count() ? Stage.DONE : Stage.UNDERWAY;
        }
        return data.level(Stat.KIDO) < next.value().level() ? Stage.TOO_LOW : Stage.TO_SET;
    }

    /** What the task asks, in words: "Beat 10 Hollows with Hadō #33 Sōkatsui". */
    public static MutableComponent task(KidoSpell.Lesson lesson, Registry<KidoSpell> spells) {
        boolean bind = lesson.deed() == KidoSpell.Deed.BIND;
        Component with = lesson.with().flatMap(spells::getOptional).map(KidoSpell::title).orElseGet(() ->
                Component.translatable(bind ? "kido_lesson.bleach.any_bakudo" : "kido_lesson.bleach.any_hado"));
        String key = bind ? "bind" : lesson.held() ? "fell.held" : saysWords(lesson) ? "fell.chanted" : "fell";
        return Component.translatable("kido_lesson.bleach." + key, lesson.count(), with);
    }

    /** Whether the task wants the words said: never where the server lets nobody cast by them, or none could finish it. */
    private static boolean saysWords(KidoSpell.Lesson lesson) {
        return lesson.chanted() && BleachConfig.get(BleachConfig.KIDO_CHAT_CASTING);
    }

    // ---- What he does ----

    /** Whether he teaches this soul: one that may use Kidō and is no student, whose Academy comes first. */
    public static boolean serves(SoulData data) {
        return KidoLogic.trained(data) && !ShinigamiLogic.isStudent(data);
    }

    /** Sets this soul the next spell's task, and tells it. Does nothing if he has none to set. */
    public static boolean begin(Player player) {
        SoulData data = SoulLogic.get(player);
        Registry<KidoSpell> spells = KidoSpell.registry(player.level()).orElse(null);
        if (spells == null || !serves(data) || stage(data, spells) != Stage.TO_SET) {
            return false;
        }
        Holder.Reference<KidoSpell> next = next(data, spells).orElseThrow();
        change(data, great -> great.begin(next.key().location()));
        tell(player, Component.translatable("message.bleach.kido.task_set", next.value().title(),
                task(next.value().lesson().orElseThrow(), spells)));
        return true;
    }

    /** Teaches this soul the spell whose task it has done, with the lesson's xp, its words if it has any, and a sound. */
    public static boolean learn(Player player) {
        SoulData data = SoulLogic.get(player);
        Registry<KidoSpell> spells = KidoSpell.registry(player.level()).orElse(null);
        if (spells == null || !serves(data) || stage(data, spells) != Stage.DONE) {
            return false;
        }
        Holder.Reference<KidoSpell> next = next(data, spells).orElseThrow();
        KidoSpell spell = next.value();
        teach(player, next);
        tell(player, Component.translatable("message.bleach.kido.taught", spell.title()));
        if (spell.chantable() && BleachConfig.get(BleachConfig.KIDO_CHAT_CASTING)) {
            KidoEvents.printIncantations(player, spell);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS,
                0.6F, 1.2F);
        SoulLogic.addStatXp(player, data, Stat.KIDO, spell.lesson().orElseThrow().xp());
        return true;
    }

    /** This spell taught, with no word of it: what a command does as well. */
    public static void teach(Player player, Holder.Reference<KidoSpell> spell) {
        SoulData data = SoulLogic.get(player);
        change(data, great -> great.learn(spell.key().location()));
        if (player instanceof ServerPlayer learner) {
            BleachTriggers.SOUL_MILESTONE.get().trigger(learner, Milestones.GREAT_KIDO);
            if (KidoSpell.registry(player.level()).filter(spells -> next(data, spells).isEmpty()).isPresent()) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(learner, Milestones.GREAT_KIDO_ALL);
            }
        }
    }

    /** All he taught this soul forgotten, and its task with it. */
    public static void forget(SoulData data) {
        change(data, great -> ShinigamiProgress.GreatLessons.NONE.withDrillDay(great.drillDay()));
    }

    /** The task it is on counts as done: what a command does. False for a soul on none. */
    public static boolean finish(SoulData data, Level level) {
        Registry<KidoSpell> spells = KidoSpell.registry(level).orElse(null);
        if (spells == null || stage(data, spells) != Stage.UNDERWAY) {
            return false;
        }
        int count = next(data, spells).orElseThrow().value().lesson().orElseThrow().count();
        change(data, great -> great.withDone(count));
        return true;
    }

    /** Whether he has drilled this soul on this day. */
    public static boolean drilled(SoulData data, long day) {
        return great(data).drillDay() == day;
    }

    /** His drill: once a day, Kidō xp. */
    public static boolean drill(Player player, long now, long dayTime) {
        SoulData data = SoulLogic.get(player);
        long day = KidoLogic.lessonDay(now, dayTime);
        if (!serves(data) || drilled(data, day)) {
            return false;
        }
        change(data, great -> great.withDrillDay(day));
        int xp = BleachConfig.get(BleachConfig.TESSAI_DRILL_XP);
        tell(player, Component.translatable("message.bleach.kido.drill", xp));
        SoulLogic.addStatXp(player, data, Stat.KIDO, xp);
        return true;
    }

    // ---- What counts ----

    /** This spell's blows are about to land, cast so. */
    static void casts(ServerLevel level, SoulData data, KidoSpell spell, KidoLogic.Form form) {
        data.kidoCasting = new Casting(KidoSpell.registry(level).map(spells -> spells.getKey(spell)), form);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player player && !player.level().isClientSide()) {
            felled(player, event.getEntity(), event.getSource());
        }
    }

    /**
     * A creature fell to this blow of the soul's: counted, if the soul is on a task to fell Hollows or Arrancar with the Hadō
     * being cast. Public for tests.
     */
    public static void felled(Player player, LivingEntity fallen, DamageSource blow) {
        if (!blow.is(KidoEvents.HADO) || !(fallen instanceof Hollow || fallen instanceof ArrancarNpc) || !SoulLogic.hasSoul(player)) {
            return;
        }
        SoulData data = SoulLogic.get(player);
        boolean held = fallen.hasEffect(ModEffects.BAKUDO_BOUND) || fallen.hasEffect(ModEffects.BAKUDO_HELD);
        counts(player, data, KidoSpell.Deed.FELL, held);
    }

    /** This caster's bind landed on a creature: counted, if the soul is on a task to bind with it. No dummy counts. */
    static void bound(Player caster, LivingEntity target) {
        if (!(target instanceof TrainingDummy) && SoulLogic.hasSoul(caster)) {
            counts(caster, SoulLogic.get(caster), KidoSpell.Deed.BIND, true);
        }
    }

    private static void counts(Player player, SoulData data, KidoSpell.Deed deed, boolean held) {
        Casting casting = data.kidoCasting;
        Registry<KidoSpell> spells = KidoSpell.registry(player.level()).orElse(null);
        if (casting == null || spells == null || stage(data, spells) != Stage.UNDERWAY) {
            return;
        }
        KidoSpell next = next(data, spells).orElseThrow().value();
        KidoSpell.Lesson lesson = next.lesson().orElseThrow();
        if (lesson.deed() != deed || lesson.held() && !held || saysWords(lesson) && casting.form() != KidoLogic.Form.CHANT
                || lesson.with().isPresent() && !lesson.with().equals(casting.spell())) {
            return;
        }
        int done = great(data).done() + 1;
        change(data, great -> great.withDone(done));
        if (done >= lesson.count()) {
            tell(player, Component.translatable("message.bleach.kido.task_done", next.title()));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
        } else {
            tell(player, Component.translatable("message.bleach.kido.task_counts", done, lesson.count()));
        }
    }

    // ---- Helpers ----

    static ShinigamiProgress.GreatLessons great(SoulData data) {
        return data.shinigami().kido().great();
    }

    private static void change(SoulData data, UnaryOperator<ShinigamiProgress.GreatLessons> change) {
        ShinigamiProgress progress = data.shinigami();
        data.setShinigami(progress.withKido(progress.kido().withGreat(change.apply(progress.kido().great()))));
    }

    /** In chat, as a task is read again later and the action bar is the spells' own. */
    private static void tell(Player player, MutableComponent line) {
        player.sendSystemMessage(line.withStyle(ChatFormatting.GRAY));
    }
}
