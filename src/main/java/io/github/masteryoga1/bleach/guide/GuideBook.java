package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.quincy.QuincyStage;
import io.github.masteryoga1.bleach.quincy.Schrift;
import io.github.masteryoga1.bleach.soul.AspectLogic;
import io.github.masteryoga1.bleach.soul.AspectRecord;
import io.github.masteryoga1.bleach.soul.CaptainGame;
import io.github.masteryoga1.bleach.soul.DeathAspect;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringShare;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.HollowGift;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.KidoLessons;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.OwnBows;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import io.github.masteryoga1.bleach.soul.OwnHollows;
import io.github.masteryoga1.bleach.soul.QuincyArts;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SchriftLogic;
import io.github.masteryoga1.bleach.soul.SchriftRecord;
import io.github.masteryoga1.bleach.soul.SegundaEtapa;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.soul.ShareRecord;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.VisoredGame;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import io.github.masteryoga1.bleach.soul.ZanpakutoBond;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.story.StoryRecord;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import io.github.masteryoga1.bleach.world.UraharaShop;
import io.github.masteryoga1.bleach.world.VisoredWarehouse;
import io.github.masteryoga1.bleach.world.XcutionHouse;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The guide: what a player can do next, from its first night to Yhwach, in a chapter for the path its soul is on and one for
 * the wide world. Worked out on the server from the soul and its advancements each time it is asked, so nothing here is
 * saved but {@link GuideRecord}. A chapter's next step is the first not done, whatever is done after it.
 */
public final class GuideBook {
    /** The chapter of places and foes, the same for every soul. */
    private static final String WORLD = "world";
    /** The centre of Las Noches, and of Silbern in the Schatten Bereich. */
    static final Vec3 CENTRE = new Vec3(0.5, 96.0, 0.5);
    private static final int TICKS_PER_DAY = Level.TICKS_PER_DAY;

    private GuideBook() {
    }

    /** Someone who waits at a post, by the id its advancement and the ledger share. */
    private record Foe(String id, Vec3 post) {
    }

    private static final List<Foe> FALLEN = List.of(new Foe("dordoni", EspadaGround.DORDONI.post()),
            new Foe("cirucci", EspadaGround.CIRUCCI.post()), new Foe("gantenbainne", EspadaGround.GANTENBAINNE.post()));
    private static final List<Foe> LOWER = List.of(new Foe("yammy", EspadaGround.YAMMY.post()),
            new Foe("aaroniero", EspadaGround.AARONIERO.post()), new Foe("szayelaporro", EspadaGround.SZAYELAPORRO.post()),
            new Foe("zommari", EspadaGround.ZOMMARI.post()), new Foe("grimmjow", EspadaGround.SEXTA.post()));
    private static final List<Foe> HIGHER = List.of(new Foe("nnoitra", EspadaGround.NNOITRA.post()),
            new Foe("ulquiorra", EspadaGround.ULQUIORRA.post()), new Foe("harribel", EspadaGround.HARRIBEL.post()),
            new Foe("baraggan", EspadaGround.BARAGGAN.post()), new Foe("starrk", EspadaGround.STARRK.post()));
    private static final List<String> KNIGHTS = List.of("bazz_b", "bambietta", "as_nodt", "mask_de_masculine", "candice",
            "askin", "gremmy"), GUARD = List.of("lille_barro", "pernida", "gerard");

    /** A chapter: one path's, or the world's. One that is {@code extra} is never what a player is told to do next. */
    record Chapter(String id, List<GuideStep> steps, boolean extra) {
        /** The first step not done, or null. */
        @Nullable
        GuideStep next(GuideView view) {
            return steps.stream().filter(step -> !step.extra() && !step.done().test(view)).findFirst().orElse(null);
        }

        String key(GuideStep step) {
            return "guide.bleach." + id + "." + step.id();
        }

        Component title(GuideStep step, GuideView view) {
            return Component.translatable(key(step), step.words().apply(view));
        }
    }

    /** What a player should do next, by the key it is told by once, and its title. */
    record Goal(String key, Component title) {
    }

    // ---- What is asked of it ----

    /** The way from this player to where this mission is done ({@link GuideView#mission}), or null. */
    @Nullable
    public static Component wayTo(ServerPlayer player, Mission mission) {
        return GuideView.of(player).mission(mission);
    }

    /** The whole page for this player. */
    public static List<GuideRow> page(ServerPlayer player) {
        GuideView view = GuideView.of(player);
        List<GuideRow> rows = new ArrayList<>();
        for (Chapter chapter : chapters(view)) {
            rows.add(new GuideRow(GuideRow.Mark.HEADING, Component.translatable("guide.bleach." + chapter.id()),
                    Component.empty(), List.of(), 0, 0));
            GuideStep next = chapter.next(view);
            for (GuideStep step : chapter.steps()) {
                rows.add(row(view, chapter, step, step == next));
            }
        }
        return rows;
    }

    private static GuideRow row(GuideView view, Chapter chapter, GuideStep step, boolean next) {
        boolean done = step.done().test(view);
        List<Component> notes = new ArrayList<>();
        if (!done && step.way() != null) {
            Component way = step.way().apply(view);
            if (way != null) {
                notes.add(way);
            }
        }
        if (!done && step.strength() > 0) {
            notes.add(view.reiryoku() >= step.strength()
                    ? Component.translatable("guide.bleach.strength.ready", view.reiryoku()).withStyle(ChatFormatting.GREEN)
                    : Component.translatable(GuideRow.WEAK, view.reiryoku(), step.strength())
                            .withStyle(ChatFormatting.GOLD));
        }
        if (next && (step.strength() > view.reiryoku() || step.growing())) {
            notes.add(view.grow());
        }
        int[] progress = done || step.progress() == null ? new int[2] : step.progress().apply(view);
        GuideRow.Mark mark = done ? GuideRow.Mark.DONE : next ? GuideRow.Mark.NOW
                : step.extra() || chapter.extra() ? GuideRow.Mark.EXTRA : GuideRow.Mark.LATER;
        return new GuideRow(mark, chapter.title(step, view),
                Component.translatable(chapter.key(step) + ".how", step.words().apply(view)), notes,
                Math.clamp(progress[0], 0, progress[1]), progress[1]);
    }

    /**
     * What this player should do next: the next step on its path and, once it has a power of its own and is strong enough,
     * the next one in the world.
     */
    static List<Goal> goals(GuideView view) {
        List<Goal> goals = new ArrayList<>();
        for (Chapter chapter : chapters(view)) {
            GuideStep next = chapter.extra() ? null : chapter.next(view);
            if (next != null && (chapter.id().equals(WORLD) ? powered(view.data()) && view.reiryoku() >= next.strength()
                    : goals.isEmpty())) {
                goals.add(new Goal(chapter.key(next), chapter.title(next, view)));
            }
        }
        return goals;
    }

    /** Whether this soul has a power of its own to go out into the world with. */
    private static boolean powered(SoulData data) {
        return switch (data.state()) {
            case HUMAN -> ShinigamiLogic.isSubstitute(data) || QuincyLogic.isAwakened(data) || FullbringLogic.isAwakened(data);
            case SHINIGAMI, ARRANCAR -> true;
            case HOLLOW -> data.hollow().meals() > 0;
            default -> false;
        };
    }

    /** The chapters for this soul as it is, its own path's first and the world's last. */
    static List<Chapter> chapters(GuideView view) {
        SoulData data = view.data();
        List<Chapter> chapters = new ArrayList<>();
        switch (data.state()) {
            case HUMAN -> {
                if (ShinigamiLogic.isSubstitute(data)) {
                    chapters.add(new Chapter("substitute", shinigami(view, true), false));
                }
                // Blood that only sleeps comes after a power that is awake, or that one's next step would never be told.
                boolean sleeps = !QuincyLogic.isAwakened(data) && FullbringLogic.isAwakened(data);
                Chapter blood = QuincyLogic.isAwakened(data) || QuincyLogic.canAwaken(data) ? new Chapter("quincy", quincy(view), false) : null;
                if (blood != null && !sleeps) {
                    chapters.add(blood);
                }
                if (FullbringLogic.isBorn(data)) {
                    chapters.add(new Chapter("fullbring", fullbring(view), false));
                }
                if (blood != null && sleeps) {
                    chapters.add(blood);
                }
                if (chapters.isEmpty()) {
                    chapters.add(new Chapter("human", human(), false));
                }
            }
            case PLUS -> chapters.add(new Chapter("plus", plus(), false));
            case RUKONGAI -> chapters.add(new Chapter("student", QuincyLogic.blocksShinigamiPower(data) ? List.of(GuideStep.of("quincy", any -> false)) : student(), false));
            case SHINIGAMI -> chapters.add(new Chapter("shinigami", shinigami(view, false), false));
            case HOLLOW -> chapters.add(new Chapter("hollow", hollow(data), false));
            case ARRANCAR -> chapters.add(new Chapter("arrancar", arrancar(view), false));
        }
        if (VisoredLogic.enabled() && ShinigamiLogic.hasShinigamiPower(data) && data.zanpakuto().named()
                && !QuincyLogic.isAwakened(data)) {
            chapters.add(new Chapter("visored", visored(view), true));
        }
        chapters.add(new Chapter(WORLD, world(view), false));
        return chapters;
    }

    // ---- The paths ----

    private static List<GuideStep> human() {
        return List.of(firstHollow(), GuideStep.of("choose", view -> false,
                (int) Math.ceil(BleachConfig.get(BleachConfig.ENCOUNTER_MIN_REIRYOKU))));
    }

    private static GuideStep firstHollow() {
        return GuideStep.of("first_hollow", view -> view.data().hunt().firstHollowDone(),
                config(BleachConfig.FIRST_HOLLOW_DELAY_MINUTES));
    }

    private static List<GuideStep> plus() {
        return List.of(GuideStep.of("konso", view -> false, config(BleachConfig.KONSO_DUTY_AFTER_MINUTES))
                        .way(GuideView::academy),
                GuideStep.of("hollow", view -> false, key("devour")).asExtra());
    }

    private static List<GuideStep> student() {
        List<GuideStep> steps = new ArrayList<>();
        steps.add(GuideStep.of("academy", view -> view.data().shinigami().enrolled()).way(GuideView::academy));
        ShinigamiLogic.graduationRequirements().forEach((art, level) -> {
            GuideStep step = GuideStep.of(art.getSerializedName(), view -> view.data().level(art) >= level, key("kido"))
                    .progress(view -> view.data().level(art), level);
            steps.add(art == Stat.HOHO ? step : step.way(GuideView::academy));
        });
        if (BleachConfig.get(BleachConfig.FIELD_TRIAL)) {
            steps.add(GuideStep.of("trial", view -> view.player().getData(SoulAttachments.FIELD_TRIAL).passed())
                    .way(GuideView::academy));
        }
        steps.add(GuideStep.of("exams", view -> false).way(GuideView::academy));
        return steps;
    }

    private static List<GuideStep> shinigami(GuideView soul, boolean substitute) {
        List<GuideStep> steps = new ArrayList<>();
        GuideStep gate = GuideStep.of("gate", view -> view.record().has(GuideRecord.GATE), key("gate"));
        if (!substitute) {
            steps.add(gate);
        }
        steps.add(GuideStep.of("cleanse", view -> view.data().hunt().purified() > 0 || view.has(Milestones.PURIFIED)));
        steps.add(GuideStep.of("send", view -> view.data().hunt().sentOn() > 0 || view.has(Milestones.KONSO)));
        // Its jobs bring Hollows, which a young Shinigami else waits long for.
        if (!substitute && Gotei.enabled()) {
            steps.add(GuideStep.of("division", view -> view.has(Milestones.SEATED)));
        }
        steps.add(GuideStep.of("bond", view -> view.data().zanpakuto().isFull() || view.data().zanpakuto().named())
                .progress(view -> Math.round(100.0F * view.data().zanpakuto().bond() / ZanpakutoBond.FULL), 100));
        steps.add(strong("strong", (int) Math.ceil(BleachConfig.get(BleachConfig.NAME_MIN_REIRYOKU)),
                view -> view.data().zanpakuto().named()));
        steps.add(GuideStep.of("name", view -> view.data().zanpakuto().named()));
        steps.add(GuideStep.of("shikai", view -> view.data().zanpakuto().firstReleaseDone() || view.has(Milestones.SHIKAI),
                key("zanpakuto_release"), key("zanpakuto_technique"), key("zanpakuto_seal")));
        if (BleachConfig.get(BleachConfig.OWN_SWORDS)) {
            steps.add(GuideStep.of("own_sword", view -> view.has(Milestones.OWN_SWORD)).asExtra());
        }
        if (substitute) {
            steps.add(gate);
            int hollows = BleachConfig.get(BleachConfig.SOUL_FORM_BADGE_HOLLOWS);
            steps.add(GuideStep.of("badge", view -> view.has(Milestones.SUBSTITUTE_BADGE), hollows, key("gate"))
                    .progress(view -> view.data().hunt().purified(), hollows));
        } else if (Gotei.enabled()) {
            steps.add(GuideStep.of("captain", view -> view.has(Milestones.CAPTAIN)).asExtra());
        }
        if (Gotei.enabled()) {
            steps.add(GuideStep.of("captains", view -> view.has(Milestones.CAPTAIN_MET)));
            steps.add(GuideStep.of("captain_spar", view -> view.has(Milestones.CAPTAIN_SPAR)));
            steps.add(GuideStep.of("captains_twelve", view -> view.has(Milestones.CAPTAINS_TWELVE))
                    .progress(view -> CaptainGame.ofTheTwelve(view.data()), CaptainGame.TWELVE).asExtra());
            steps.add(GuideStep.of("captain_commander", view -> view.has(Milestones.CAPTAIN_COMMANDER)).asExtra());
        }
        List<Holder.Reference<KidoSpell>> great = KidoSpell.registry(soul.player().level()).map(KidoLessons::all).orElse(List.of());
        if (!great.isEmpty()) {
            steps.add(GuideStep.of("great_kido", view -> view.has(Milestones.GREAT_KIDO), great.getFirst().value().level())
                    .progress(view -> view.data().level(Stat.KIDO), great.getFirst().value().level()).way(GuideView::shop).asExtra());
            steps.add(GuideStep.of("great_kido_all", view -> view.has(Milestones.GREAT_KIDO_ALL), key("soul_screen"))
                    .progress(view -> (int) great.stream().filter(spell -> KidoLessons.taught(view.data(), spell)).count(), great.size())
                    .way(GuideView::shop).asExtra());
        }
        // Some spirits have no Bankai to give: their path ends here.
        if (soul.data().zanpakuto().named()
                && ZanpakutoSpirits.givesNoBankai(soul.player().level(), soul.data().zanpakuto().spirit())) {
            return steps;
        }
        steps.add(GuideStep.of("bankai", view -> view.has(Milestones.BANKAI), config(BleachConfig.BANKAI_TENSHINTAI_PRICE),
                config(BleachConfig.BANKAI_ROAD_HOURS),
                Math.round(BleachConfig.get(BleachConfig.BANKAI_ROAD_MIN_MAX_REIRYOKU))).way(GuideView::shop));
        steps.add(GuideStep.of("master", view -> view.has(Milestones.BANKAI_MASTERED), key("zanpakuto_release")));
        return steps;
    }

    private static List<GuideStep> visored(GuideView soul) {
        int wounds = VisoredLogic.woundsToRoot(soul.data());
        List<GuideStep> steps = new ArrayList<>(List.of(strong("strong", config(BleachConfig.VISORED_MIN_MAX_REIRYOKU),
                        view -> VisoredLogic.isRooted(view.data()) || VisoredLogic.isVisored(view.data())),
                GuideStep.of("wounds", view -> VisoredLogic.isRooted(view.data()) || VisoredLogic.isVisored(view.data()),
                                hearts(BleachConfig.get(BleachConfig.VISORED_WOUND_HEALTH_SHARE)),
                                config(BleachConfig.VISORED_WOUND_SPACING_SECONDS) / 60)
                        .progress(view -> view.data().shinigami().visored().wounds(), wounds),
                GuideStep.of("beat", view -> VisoredLogic.isVisored(view.data()), config(BleachConfig.VISORED_STIR_MINUTES)),
                GuideStep.of("mask", view -> view.has(Milestones.MASKED), key("visored_mask"))));
        GuideStep hideout = GuideStep.of("hideout", view -> view.has(Milestones.VISORED_MET)).way(GuideView::warehouse);
        GuideStep spar = GuideStep.of("spar", view -> view.has(Milestones.VISORED_SPAR)).way(GuideView::warehouse);
        GuideStep seven = GuideStep.of("seven", view -> view.has(Milestones.VISORED_SEVEN))
                .progress(view -> VisoredGame.ofTheSeven(view.data()), VisoredGame.SEVEN);
        GuideStep shinji = GuideStep.of("shinji", view -> view.has(Milestones.VISORED_SHINJI)).way(GuideView::warehouse);
        boolean housed = VisoredWarehouse.HOUSE.whereabouts(soul.player().server) != null;
        steps.add(housed ? hideout : hideout.asExtra());
        steps.add(housed ? spar : spar.asExtra());
        if (FullHollow.enabled()) {
            int minutes = config(BleachConfig.FULL_HOLLOW_MASKS_WORN_MINUTES);
            steps.add(GuideStep.of("wear", view -> view.data().shinigami().visored().maskTrainedTicks() >= FullHollow.ticksNeeded()
                            || FullHollow.record(view.data()).stirred(), key("visored_mask"))
                    .progress(view -> FullHollow.minutesWorn(view.data()), minutes));
            steps.add(GuideStep.of("whole", view -> FullHollow.record(view.data()).stirred(), key("visored_mask")));
            steps.add(GuideStep.of("beat_whole", view -> FullHollow.record(view.data()).won(),
                    config(BleachConfig.FULL_HOLLOW_STIR_MINUTES), Component.keybind("key.sneak").withStyle(ChatFormatting.YELLOW),
                    key("visored_mask")));
            steps.add(GuideStep.of("roar", view -> view.has(Milestones.FULL_HOLLOW_ROAR),
                    Component.keybind("key.sneak").withStyle(ChatFormatting.YELLOW), key("cero"), key("flash_step")));
        }
        steps.add(housed ? seven : seven.asExtra());
        steps.add(housed ? shinji : shinji.asExtra());
        if (FullHollow.enabled()) {
            steps.add(GuideStep.of("creciente", view -> view.has(Milestones.CERO_CRECIENTE), key("cero")).asExtra());
        }
        ownHollow(steps, soul.data());
        return steps;
    }

    private static List<GuideStep> quincy(GuideView soul) {
        List<GuideStep> steps = new ArrayList<>();
        steps.add(tier("awaken", 1));
        steps.add(GuideStep.of("arrow", view -> view.has(Milestones.HEILIG_PFEIL)));
        if (BleachConfig.get(BleachConfig.OWN_BOWS) && OwnBows.has(soul.data())) {
            steps.add(GuideStep.of("own_bow", view -> view.has(Milestones.OWN_BOW)).asExtra());
        }
        steps.add(tier("second", 2));
        steps.add(GuideStep.of("step", view -> view.has(Milestones.HIRENKYAKU), key("flash_step"), key("blut"),
                Component.keybind("key.jump").withStyle(ChatFormatting.YELLOW)));
        steps.add(tier("third", 3));
        int days = BleachConfig.get(BleachConfig.SANREI_DAYS_TO_MASTER);
        steps.add(GuideStep.of("glove", view -> arts(view).glove().mastered() || arts(view).stage() != QuincyStage.UNTOUCHED,
                days).progress(view -> arts(view).glove().days(), days));
        steps.add(GuideStep.of("letzt_stil", view -> arts(view).stage() != QuincyStage.UNTOUCHED, key("quincy_form")));
        // The old Quincy comes for it in half the time the rite alone takes.
        steps.add(GuideStep.of(BleachConfig.get(BleachConfig.ELDER_VISITS) ? "restore" : "restore.alone",
                view -> arts(view).stage() == QuincyStage.RESTORED,
                Math.round((double) config(BleachConfig.RESTORE_SEALED_TICKS) / TICKS_PER_DAY),
                hearts(BleachConfig.get(BleachConfig.RESTORE_MAX_HEALTH_FRACTION)),
                config(BleachConfig.RESTORE_MAX_FOOD) / 2,
                Math.ceilDiv(config(BleachConfig.RESTORE_RITE_TICKS), 20),
                Math.ceilDiv(config(BleachConfig.ELDER_RESTORE_AFTER_TICKS), TICKS_PER_DAY)));
        int more = BleachConfig.get(BleachConfig.VOLL_TRAINING_AFTER_RESTORE);
        steps.add(GuideStep.of("vollstandig", view -> view.has(Milestones.VOLLSTANDIG), key("quincy_form"))
                .progress(view -> arts(view).stage() != QuincyStage.RESTORED ? 0
                        : view.data().quincy().training() - arts(view).trainingAtRestore(), more));
        boolean passes = !ShinigamiLogic.hasShinigamiPower(soul.data());
        if (passes) {
            steps.add(GuideStep.of("shadow", view -> view.has("schatten_bereich"), key("gate")));
        }
        steps.add(GuideStep.of(passes ? "letter" : "letter.war", view -> SchriftLogic.letter(view.data()).isPresent())
                .way(view -> view.has("schatten_bereich")
                        ? view.way(BleachWorlds.SCHATTEN_BEREICH, Vec3.atBottomCenterOf(SilbernPlan.CUP)) : null));
        // Not an empty component, which comes over the network as an empty string.
        Object does = SchriftLogic.letter(soul.data()).<Object>map(Schrift::does).orElse("");
        steps.add(GuideStep.of(SchriftLogic.needsCross(soul.data()) ? "call.cross" : "call", view -> view.has(Milestones.SCHRIFT_CALLED), key("advanced_art"), does));
        steps.add(GuideStep.of("master", view -> view.has(Milestones.SCHRIFT_MASTERED), config(BleachConfig.SCHRIFT_CHANGE_DAYS))
                .progress(view -> SchriftLogic.record(view.data()).mastered(), SchriftRecord.FULL));
        return steps;
    }

    private static QuincyArts arts(GuideView view) {
        return view.data().quincy().arts();
    }

    private static GuideStep tier(String id, int tier) {
        return GuideStep.of(id, view -> QuincyLogic.tier(view.data()) >= tier)
                .progress(view -> view.data().quincy().training(), QuincyLogic.trainingForTier(tier));
    }

    private static List<GuideStep> fullbring(GuideView soul) {
        int minutes = BleachConfig.get(BleachConfig.FULLBRING_BOND_MINUTES);
        int mastery = BleachConfig.get(BleachConfig.FULLBRING_COMPLETE_MASTERY);
        boolean housed = XcutionHouse.HOUSE.whereabouts(soul.player().server) != null;
        GuideStep house = GuideStep.of("house", view -> view.has(Milestones.XCUTION)).way(GuideView::xcution);
        GuideStep game = GuideStep.of("game", view -> view.has(Milestones.XCUTION_GAME));
        GuideStep five = GuideStep.of("five", view -> view.has(Milestones.XCUTION_FIVE))
                .progress(view -> view.player().getData(SoulAttachments.XCUTION).ofTheFive(), 5);
        GuideStep friend = GuideStep.of("tsukishima", view -> view.has(Milestones.XCUTION_TSUKISHIMA)).way(GuideView::xcution);
        GuideStep ginjo = GuideStep.of("ginjo", view -> view.has(Milestones.XCUTION_GINJO)).way(GuideView::xcution);
        Component does = ShareLogic.borne(soul.data()).map(FullbringShare::does)
                .orElse(Component.translatable("guide.bleach.fullbring.share.each"));
        GuideStep share = GuideStep.of("share", view -> view.has(Milestones.SHARE), key("zanpakuto_release"), key("advanced_art"), does);
        GuideStep master = GuideStep.of("share_master", view -> view.has(Milestones.SHARE_MASTERED), key("advanced_art"))
                .progress(view -> ShareLogic.borne(view.data()).map(ShareLogic.record(view.data())::mastered).orElse(0), ShareRecord.FULL);
        List<GuideStep> steps = new ArrayList<>(List.of(
                GuideStep.of("bond", view -> FullbringLogic.isAwakened(view.data()), minutes)
                        .progress(GuideBook::bondMinutes, minutes),
                GuideStep.of("use", view -> view.data().fullbring().mastery() > 0
                                || FullbringLogic.isComplete(view.data()), key("zanpakuto_release"),
                        key("zanpakuto_seal"), key("flash_step")),
                housed ? house : house.asExtra(), housed ? game : game.asExtra(),
                housed ? share : share.asExtra(), housed ? five : five.asExtra(),
                GuideStep.of("complete", view -> FullbringLogic.isComplete(view.data()))
                        .progress(view -> view.data().fullbring().mastery(), mastery),
                housed ? friend : friend.asExtra(), housed ? ginjo : ginjo.asExtra(), housed ? master : master.asExtra()));
        if (BleachConfig.get(BleachConfig.OWN_FULLBRINGS) && OwnFullbrings.has(soul.data())) {
            steps.add(GuideStep.of("own_fullbring", view -> view.has(Milestones.OWN_FULLBRING)).asExtra());
        }
        return steps;
    }

    /** The minutes of the bond it has held longest with anything it holds or wears. */
    private static int bondMinutes(GuideView view) {
        int most = 0;
        for (var stack : view.player().getAllSlots()) {
            most = Math.max(most, FullbringLogic.bond(stack).filter(bond -> bond.owner().equals(view.player().getUUID()))
                    .map(FullbringBond::minutes).orElse(0));
        }
        return most;
    }

    private static List<GuideStep> hollow(SoulData data) {
        HollowProgress.Evolution evolution = data.hollow().evolution();
        HollowTier tier = HollowTier.of(data);
        int souls = BleachConfig.get(BleachConfig.GILLIAN_SOULS);
        int climb = BleachConfig.get(BleachConfig.ADJUCHAS_HOLLOWS) * (BleachConfig.get(BleachConfig.ADJUCHAS_REGRESSION)
                == HollowTier.Regression.SOFT ? 1 + evolution.regressions() : 1);
        List<GuideStep> steps = new ArrayList<>();
        steps.add(GuideStep.of("eat", view -> view.data().hollow().meals() > 0, key("devour")));
        steps.add(GuideStep.of("gillian", view -> tier.ordinal() >= HollowTier.GILLIAN.ordinal(), souls,
                config(BleachConfig.GILLIAN_HOLLOWS), data.hollow().risingHollows(), key("reiatsu_release"))
                .progress(view -> view.data().hollow().souls(), souls));
        steps.add(GuideStep.of("gate", view -> view.record().has(GuideRecord.GATE), key("gate")));
        GuideStep soul = GuideStep.of("soul", view -> false).way(GuideView::shop).asExtra();
        // In canon a will that has drowned among the souls within never rises again.
        if (tier == HollowTier.GILLIAN && evolution.regressions() >= 1
                && BleachConfig.get(BleachConfig.ADJUCHAS_REGRESSION) == HollowTier.Regression.CANON) {
            steps.add(soul);
            return steps;
        }
        steps.add(GuideStep.of("adjuchas", view -> tier.ordinal() >= HollowTier.ADJUCHAS.ordinal(),
                config(BleachConfig.ADJUCHAS_MENOS), tier == HollowTier.GILLIAN ? evolution.tierMenos() : 0, key("cero"))
                .progress(view -> tier == HollowTier.GILLIAN ? evolution.tierHollows() : 0, climb));
        steps.add(GuideStep.of("pounce", view -> view.has(Milestones.POUNCE), key("flash_step")));
        steps.add(GuideStep.of("regrow", view -> view.has(Milestones.REGROWTH), key("zanpakuto_seal")));
        if (HollowGifts.on()) {
            int kind = HollowGifts.needed();
            steps.add(GuideStep.of("gift", view -> view.has(Milestones.GIFT), kind, key("advanced_art"))
                    .progress(view -> Arrays.stream(HollowGift.values()).mapToInt(gift -> view.data().hollow().mutations().fed(gift.part.source))
                            .max().orElse(0), kind));
        }
        steps.add(GuideStep.of("pack", view -> view.has(Milestones.PACK), key("zanpakuto_technique")));
        // One that will never be, or has no room to be, a Vasto Lorde tears off its mask as it is.
        if (evolution.stall() == HollowProgress.Evolution.STALL_NONE || tier == HollowTier.VASTO_LORDE) {
            steps.add(GuideStep.of("vasto_lorde", view -> tier == HollowTier.VASTO_LORDE,
                    config(BleachConfig.VASTO_ADJUCHAS), tier == HollowTier.ADJUCHAS ? evolution.tierMenos() : 0)
                    .progress(view -> tier == HollowTier.ADJUCHAS ? evolution.tierHollows() : 0,
                            config(BleachConfig.VASTO_HOLLOWS)));
        }
        if (tier == HollowTier.VASTO_LORDE) {
            int hollows = config(BleachConfig.CROWN_HOLLOWS), lordes = config(BleachConfig.CROWN_VASTO_LORDES);
            steps.add(GuideStep.of("crown", view -> view.data().hollow().powers().crowned(), lordes, evolution.tierMenos())
                    .progress(view -> evolution.tierHollows(), hollows));
            steps.add(GuideStep.of("astado", view -> view.has(Milestones.CERO_ASTADO), Component.keybind("key.sneak").withStyle(ChatFormatting.YELLOW), key("cero")));
            steps.add(GuideStep.of("or_arrancar", view -> false, key("zanpakuto_release")).asExtra());
        } else {
            steps.add(GuideStep.of("arrancar", view -> false, key("zanpakuto_release"), config(BleachConfig.TEAR_RETRY_MINUTES)));
        }
        ownHollow(steps, data);
        steps.add(soul);
        return steps;
    }

    /** What whoever has a Hollow may do with it, if it may here. */
    private static void ownHollow(List<GuideStep> steps, SoulData data) {
        if (BleachConfig.get(BleachConfig.OWN_HOLLOWS) && OwnHollows.has(data)) {
            steps.add(GuideStep.of("own_hollow", view -> view.has(Milestones.OWN_HOLLOW)).asExtra());
        }
    }

    private static List<GuideStep> arrancar(GuideView soul) {
        int seat = (int) Math.ceil(BleachConfig.get(BleachConfig.ESPADA_MIN_MAX_REIRYOKU));
        int minutes = config(BleachConfig.SEGUNDA_FOUGHT_MINUTES);
        Object does = AspectLogic.borne(soul.data()).<Object>map(DeathAspect::does).orElse("");
        GuideStep granReyCero = GuideStep.of("gran_rey_cero", view -> view.has(Milestones.GRAN_REY_CERO), key("cero"));
        List<GuideStep> steps = new ArrayList<>(List.of(
                GuideStep.of("release", view -> view.has(Milestones.RESURRECCION), key("zanpakuto_release"),
                        key("zanpakuto_seal")),
                GuideStep.of("arts", view -> view.has("arrancar_arts"), key("flash_step"), key("zanpakuto_technique"),
                        key("cero"), key("devour")),
                GuideStep.of("gate", view -> view.record().has(GuideRecord.GATE), key("gate")),
                GuideStep.of("seat", view -> view.has(Milestones.ESPADA), seat).progress(GuideView::reiryoku, seat)
                        .way(view -> view.way(BleachWorlds.HUECO_MUNDO, CENTRE)),
                GuideStep.of("aspect", view -> view.has(Milestones.ASPECT), key("zanpakuto_release"), key("advanced_art"), does),
                // A seat goes back to its Espada in a few days, and without one it can wait.
                GranReyCero.eligible(soul.data()) ? granReyCero : granReyCero.asExtra(),
                GuideStep.of("segunda", view -> view.has(Milestones.SEGUNDA_ETAPA), minutes, key("zanpakuto_release"))
                        .progress(view -> SegundaEtapa.minutesFought(view.data()), minutes),
                GuideStep.of("aspect_master", view -> view.has(Milestones.ASPECT_MASTERED), key("advanced_art"))
                        .progress(view -> AspectLogic.borne(view.data())
                                .map(aspect -> AspectLogic.record(view.data()).mastered(aspect.seat())).orElse(0), AspectRecord.FULL),
                GuideStep.of("fraccion", view -> view.has(Milestones.FRACCION)).asExtra()));
        ownHollow(steps, soul.data());
        return steps;
    }

    // ---- The wide world ----

    /** The adventure's steps; what there is to do beside it has its own page ({@link FunBook}). */
    private static List<GuideStep> world(GuideView soul) {
        SoulState state = soul.data().state();
        boolean hollow = state == SoulState.HOLLOW, arrancar = state == SoulState.ARRANCAR;
        boolean noShop = UraharaShop.whereabouts(soul.player().server) == null;
        int invasion = BleachConfig.get(BleachConfig.WANDENREICH_LEAST_REIRYOKU);
        GuideStep shop = GuideStep.of("shop", view -> view.record().has(GuideRecord.SHOP)).way(GuideView::shop);
        GuideStep town = GuideStep.of("karakura", view -> view.has(Milestones.KARAKURA)).way(GuideView::karakura);
        GuideStep story = unless(!Stories.enabled(), GuideStep.of("story", view -> view.has(Milestones.story(StoryRecord.LAST))).way(GuideView::karakura).progress(view -> Stories.record(view.player()).count(), StoryRecord.ALL));
        GuideStep guard = GuideStep.of("karakura_guard", view -> view.has(Milestones.KARAKURA_GUARD)).strength(100).way(GuideView::karakura);
        GuideStep stories = GuideStep.of("karakura_stories", view -> view.has(Milestones.KARAKURA_STORIES)).strength(120).way(GuideView::karakura);
        GuideStep hueco = hollow || arrancar
                ? GuideStep.of("hueco_mundo.tear", view -> view.has("hueco_mundo"), key("gate"))
                : GuideStep.of("hueco_mundo", view -> view.has("hueco_mundo")).way(GuideView::shop).strength(250);
        return Stream.of(
                noShop ? shop.asExtra() : shop,
                KarakuraTown.middle(soul.player().server) == null ? town.asExtra() : town,
                story != null && KarakuraTown.middle(soul.player().server) == null ? story.asExtra() : story,
                unless(hollow || arrancar, KarakuraTown.middle(soul.player().server) == null ? guard.asExtra() : guard),
                unless(hollow || arrancar, KarakuraTown.middle(soul.player().server) == null ? stories.asExtra() : stories),
                // Those who never come for a Hollow or an Arrancar are no step on its way. They come only by luck, a Shrieker
                // in some two hours, so nobody is told to wait for them.
                unless(arrancar, GuideStep.of("grand_fisher", view -> view.has(Milestones.GRAND_FISHER)).strength(120).asExtra()),
                unless(hollow || arrancar, GuideStep.of("shrieker", view -> view.has(Milestones.SHRIEKER)).strength(200).asExtra()),
                noShop && !hollow && !arrancar ? hueco.asExtra() : hueco,
                GuideStep.of("menos", view -> view.has(Milestones.MENOS_GRANDE)).strength(250),
                foes("fallen", FALLEN, 400),
                unless(hollow || arrancar, GuideStep.of("runuganga", view -> view.has(Milestones.RUNUGANGA)).strength(450)
                        .way(GuideView::sand)),
                strong("strong", 600, view -> false),
                foes("lower_espada", LOWER, 600),
                foes("higher_espada", HIGHER, 800),
                GuideStep.of("vasto_lorde", view -> view.has(Milestones.VASTO_LORDE_FALLEN),
                        config(BleachConfig.VASTO_LORDE_MIN_RADIUS)).strength(900),
                // Only a Shinigami's blade opens it: no Hollow, Arrancar or Quincy will ever hold one of its own.
                unless(hollow || arrancar || QuincyLogic.blocksShinigamiPower(soul.data()),
                        GuideStep.of("hell", view -> view.has("hell")).strength(900).asExtra()),
                GuideStep.of("invasion", view -> view.has(Milestones.INVASION), invasion).strength(1000)
                        .way(view -> WandenreichQuincy.passes(view.player()) ? Component.translatable("guide.bleach.world.invasion.uniform") : null),
                GuideStep.of("palace", view -> view.has("reiokyu")),
                GuideStep.of("royal_guard", view -> view.has(Milestones.ROYAL_BOUTS)).strength(1100),
                GuideStep.of("hidden_city", view -> view.has("schatten_bereich")).strength(1200),
                knights("knights", KNIGHTS, 1300),
                knights("guard", GUARD, 1700),
                GuideStep.of("wahrwelt", view -> view.has("wahrwelt")),
                knights("haschwalth", List.of("haschwalth"), 2000),
                knights("yhwach", List.of("yhwach"), 2500)).filter(Objects::nonNull).toList();
    }

    /** This step, or none where that is so. */
    @Nullable
    private static GuideStep unless(boolean so, GuideStep step) {
        return so ? null : step;
    }

    /** Beating all of these who wait at posts in Las Noches, with the way to the next. */
    private static GuideStep foes(String id, List<Foe> foes, int strength) {
        List<String> names = foes.stream().map(Foe::id).toList();
        return GuideStep.of(id, view -> view.count(names) == names.size()).strength(strength)
                .progress(view -> view.count(names), names.size())
                .way(view -> foes.stream().filter(foe -> !view.has(foe.id())).findFirst()
                        .map(foe -> view.boss(foe.id(), BleachWorlds.HUECO_MUNDO, foe.post())).orElse(null));
    }

    /** The same for those of the Sternritter with a room in Silbern or Wahrwelt; one alone is not counted. */
    private static GuideStep knights(String id, List<String> names, int strength) {
        ResourceKey<Level> world = id.equals("haschwalth") || id.equals("yhwach") ? BleachWorlds.WAHRWELT
                : BleachWorlds.SCHATTEN_BEREICH;
        GuideStep step = GuideStep.of(id, view -> view.count(names) == names.size()).strength(strength)
                .way(view -> SternritterKeeper.all().stream()
                        .filter(keeper -> names.contains(keeper.id()) && !view.has(keeper.id())).findFirst()
                        .map(keeper -> view.boss(keeper.id(), world, keeper.post())).orElse(null));
        return names.size() == 1 ? step : step.progress(view -> view.count(names), names.size());
    }

    // ---- Words ----

    /** Growing to this much maximum reiryoku, done too once what it was for is. */
    private static GuideStep strong(String id, int reiryoku, Predicate<GuideView> past) {
        return GuideStep.of(id, view -> view.reiryoku() >= reiryoku || past.test(view), reiryoku)
                .progress(GuideView::reiryoku, reiryoku).ofGrowing();
    }

    /** The key a player has bound to this of the mod's actions, as their own client names it. */
    static Component key(String action) {
        return Component.keybind("key.bleach." + action).withStyle(ChatFormatting.YELLOW);
    }

    /** This share of ten hearts, to the half. */
    private static String hearts(double share) {
        long halves = Math.round(share * 20.0);
        return halves % 2 == 0 ? Long.toString(halves / 2) : halves / 2 + ".5";
    }

    private static int config(ModConfigSpec.IntValue value) {
        return BleachConfig.get(value);
    }
}
