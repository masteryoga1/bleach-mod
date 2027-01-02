package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.quincy.QuincyStage;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.AspectLogic;
import io.github.masteryoga1.bleach.soul.FullHollow;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.GranReyCero;
import io.github.masteryoga1.bleach.soul.HollowCrown;
import io.github.masteryoga1.bleach.soul.HollowGifts;
import io.github.masteryoga1.bleach.soul.HollowPack;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.Pounce;
import io.github.masteryoga1.bleach.soul.QuincyArtsLogic;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SchriftLogic;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TravelLogic;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;

/**
 * What each key does for a soul as it is now, in plain words, and what more will wake on them as it grows: the page of keys.
 * All of it is read off the soul, which a client knows of its own player, so nothing is asked of the server. A new power on a
 * key needs a line here and its words, {@code guide.bleach.keys.<name>}, the same with {@code .how} and, if it may still
 * sleep, {@code .later}.
 */
public final class KeyBook {
    /** How a key is pressed for it. */
    public enum Press {
        ONCE, SNEAK, HOLD, SNEAK_HOLD, TWICE;

        public boolean sneaks() {
            return this == SNEAK || this == SNEAK_HOLD;
        }

        public boolean holds() {
            return this == HOLD || this == SNEAK_HOLD;
        }
    }

    /** Whether a soul can do it now; has it, but not while it is in a gigai, or its power lent or sealed; or has yet to get it. */
    public enum Stand { NOW, ASLEEP, LATER }

    /**
     * One line of the page.
     *
     * @param id    what its words are called after
     * @param key   the key's name, as the controls have it
     * @param stand whether the soul can do it now, has it but not at this moment, or has yet to get it
     * @param later what its words on how to get there are filled in with
     */
    public record Line(String id, String key, Press press, Stand stand, List<Object> later) {
        public boolean now() {
            return stand == Stand.NOW;
        }

        public Component title() {
            return Component.translatable("guide.bleach.keys." + id);
        }

        /** What it does, or when it wakes. */
        public Component words() {
            return switch (stand) {
                case NOW -> Component.translatable("guide.bleach.keys." + id + ".how");
                case ASLEEP -> Component.translatable("guide.bleach.keys.asleep");
                case LATER -> Component.translatable("guide.bleach.keys." + id + ".later", later.toArray());
            };
        }
    }

    private static final String SOUL = "soul_screen", LET_OUT = "reiatsu_release", SENSE = "sense", STEP = "flash_step", ART = "advanced_art", RELEASE = "zanpakuto_release",
            SEAL = "zanpakuto_seal", TECHNIQUE = "zanpakuto_technique", MASK = "visored_mask", BLUT = "blut", FORM = "quincy_form", DEVOUR = "devour", CERO = "cero",
            KIDO = "kido", GATE = "gate", EMOTE = "emote", RIDE = "ride";

    /** The lines every soul has, with a power or with none. */
    private static final Set<String> EVERYBODYS = Set.of("page", "sense", "let_out", "emote", "ride");

    private final List<Line> lines = new ArrayList<>();
    /** While this is set, what is added is there, but sleeps. */
    private boolean asleep;

    private KeyBook() {
    }

    /** Every line for this soul: first what it can do now, then what is still to come. */
    public static List<Line> page(SoulData data, long now) {
        KeyBook book = new KeyBook();
        book.add("page", SOUL, Press.ONCE, true);
        // In a gigai one key lets the soul out, and no other does anything.
        boolean gigai = SoulForm.inGigai(data);
        if (gigai) {
            book.add("gigai", RELEASE, Press.ONCE, true);
            book.asleep = true;
        }
        boolean hollow = HollowPlayerLogic.isHollow(data), arrancar = ArrancarLogic.isArrancar(data), aware = SoulLogic.isAware(data);
        if (hollow) {
            book.hollow(data);
        } else if (arrancar) {
            book.arrancar(data);
        } else {
            if (data.state() == SoulState.PLUS && !QuincyLogic.isAwakened(data)) {
                book.add("gnaw", DEVOUR, Press.HOLD, true);
            }
            if (FullbringLogic.isAwakened(data) || data.fullbring().born() && data.state() == SoulState.HUMAN) {
                book.fullbring(data, now);
            }
            if (QuincyLogic.isAwakened(data) || QuincyLogic.isLatent(data) && data.state() == SoulState.HUMAN) {
                book.asleep = QuincyLogic.isAwakened(data) && !QuincyLogic.canUsePowers(data);
                book.quincy(data, now);
            }
            if (ShinigamiLogic.hasShinigamiPower(data) || ShinigamiLogic.isStudent(data)) {
                book.asleep = SoulForm.artsShut(data) || ShinigamiLogic.isPowerLent(data, now);
                book.shinigami(data, now);
            }
        }
        book.asleep = gigai;
        book.add(arrancar ? "pesquisa" : "sense", SENSE, arrancar ? Press.HOLD : Press.ONCE, aware);
        book.add("let_out", LET_OUT, Press.ONCE, aware);
        // Everybody dances and rides, in a gigai too.
        book.asleep = false;
        book.add("emote", EMOTE, Press.ONCE, true);
        book.add("ride", RIDE, Press.ONCE, true);
        List<Line> page = new ArrayList<>(book.lines.stream().filter(Line::now).toList());
        book.lines.stream().filter(line -> !line.now()).forEach(page::add);
        return page;
    }

    /** Whether any of a page's lines tells of a power, there already or still to come: one with none has only what everybody has. */
    public static boolean hasPower(List<Line> page) {
        return page.stream().anyMatch(line -> !EVERYBODYS.contains(line.id()));
    }

    private void add(String id, String key, Press press, boolean now, Object... later) {
        lines.add(new Line(id, key.contains(".") ? key : "key.bleach." + key, press, asleep ? Stand.ASLEEP : now ? Stand.NOW : Stand.LATER, List.of(later)));
    }

    private void hollow(SoulData data) {
        boolean menos = HollowTier.of(data).isMenos(), adjuchas = Pounce.knows(data), gift = HollowGifts.awake(data) && HollowGifts.borne(data) != null;
        add("devour", DEVOUR, Press.HOLD, true);
        add("sight", DEVOUR, Press.SNEAK, true);
        add("cero", CERO, Press.HOLD, menos);
        if (HollowCrown.wears(data)) {
            add("black_cero", CERO, Press.SNEAK_HOLD, true);
        }
        add("pounce", STEP, Press.ONCE, adjuchas);
        add("regrow", SEAL, Press.ONCE, adjuchas);
        if (HollowTier.of(data) == HollowTier.GILLIAN) {
            add("negacion", TECHNIQUE, Press.ONCE, true);
        } else if (!adjuchas || HollowPack.leads(data)) {
            add("pack", TECHNIQUE, Press.ONCE, adjuchas);
        }
        add("gift", ART, Press.ONCE, gift);
        if (data.hollow().design().isPresent()) {
            add("own_move", ART, Press.ONCE, adjuchas);
        }
        add("garganta", GATE, Press.HOLD, TravelLogic.opensGarganta(data));
        add("tear", RELEASE, Press.TWICE, adjuchas);
    }

    private void arrancar(SoulData data) {
        add("resurreccion", RELEASE, Press.ONCE, true);
        add("reseal", SEAL, Press.ONCE, true);
        add("bala", TECHNIQUE, Press.HOLD, true);
        add("cero", CERO, Press.HOLD, true);
        add("gran_rey", CERO, Press.SNEAK_HOLD, GranReyCero.eligible(data));
        add("sonido", STEP, Press.ONCE, true);
        add("aspect", ART, Press.ONCE, AspectLogic.borne(data).isPresent());
        if (data.hollow().design().isPresent()) {
            add("own_move_released", ART, Press.ONCE, true);
        }
        add("garganta", GATE, Press.HOLD, true);
    }

    private void shinigami(SoulData data, long now) {
        boolean named = data.zanpakuto().named();
        int hoho = BleachConfig.get(BleachConfig.SHUNPO_MIN_HOHO_LEVEL);
        add("shikai", RELEASE, Press.ONCE, named);
        add("seal", SEAL, Press.ONCE, named);
        add("technique", TECHNIQUE, Press.ONCE, named);
        add("flash_step", STEP, Press.ONCE, ShinigamiLogic.canFlashStep(data, now), hoho);
        footing(data, now);
        if (KidoLogic.trained(data)) {
            add("kido", KIDO, Press.ONCE, true);
            add("next_kido", KIDO, Press.SNEAK, true);
        }
        if (ShinigamiLogic.hasShinigamiPower(data)) {
            add("senkaimon", GATE, Press.HOLD, true);
        }
        add("senka", ART, Press.ONCE, AdvancedArt.SENKA.knownTo(data), BleachConfig.get(BleachConfig.SENKA_MIN_HOHO_LEVEL), BleachConfig.get(BleachConfig.SENKA_MIN_ZANJUTSU_LEVEL));
        add("shunko", ART, Press.ONCE, AdvancedArt.SHUNKO.knownTo(data), BleachConfig.get(BleachConfig.SHUNKO_MIN_HAKUDA_LEVEL), BleachConfig.get(BleachConfig.SHUNKO_MIN_KIDO_LEVEL));
        boolean visored = VisoredLogic.isVisored(data);
        if (visored || VisoredLogic.isRooted(data)) {
            add("mask", MASK, Press.ONCE, visored);
        }
        if (visored) {
            add("masked_cero", CERO, Press.HOLD, VisoredLogic.ceroUnlocked(data));
            if (data.hollow().design().isPresent()) {
                add("own_move_masked", ART, Press.SNEAK, true);
            }
            if (FullHollow.enabled()) {
                add("whole", MASK, Press.SNEAK, FullHollow.won(data));
            }
        }
    }

    private void footing(SoulData data, long now) {
        if (lines.stream().noneMatch(line -> line.id().equals("footing"))) {
            add("footing", "key.jump", Press.TWICE, ShinigamiLogic.canUseReishiFooting(data, now));
        }
    }

    private void quincy(SoulData data, long now) {
        // One that is a Shinigami too holds its Cross for a Quincy's arts.
        boolean both = ShinigamiLogic.hasShinigamiPower(data) || ShinigamiLogic.isStudent(data);
        add("bow", "key.use", Press.HOLD, QuincyLogic.isAwakened(data));
        if (QuincyLogic.isAwakened(data)) {
            add("own_bow", TECHNIQUE, Press.ONCE, data.quincy().bow().isPresent());
        }
        add(QuincyLogic.blutUnlocked(data, BlutMode.ARTERIE) ? "blut_both" : "blut", BLUT, Press.ONCE, QuincyLogic.blutUnlocked(data, BlutMode.VENE));
        add(both ? "hirenkyaku_cross" : "hirenkyaku", STEP, Press.ONCE, QuincyLogic.knowsHirenkyaku(data));
        if (!both) {
            footing(data, now);
        }
        add("ginto", "key.use", Press.HOLD, QuincyLogic.tier(data) >= QuincyArtsLogic.GINTO_TIER);
        boolean wings = QuincyArtsLogic.vollUnlocked(data);
        if (wings || data.quincy().arts().stage() != QuincyStage.UNTOUCHED) {
            add("vollstandig", FORM, Press.ONCE, wings);
            add("sklaverei", FORM, Press.SNEAK, wings);
        } else {
            add("letzt", FORM, Press.TWICE, QuincyArtsLogic.gloveMastered(data));
        }
        if (wings) {
            add(SchriftLogic.needsCross(data) ? "letter_cross" : "letter", ART, Press.ONCE, SchriftLogic.letter(data).isPresent());
        }
    }

    private void fullbring(SoulData data, long now) {
        boolean awake = FullbringLogic.isAwakened(data);
        add("fullbring", RELEASE, Press.ONCE, awake);
        if (awake) {
            add("fullbring_seal", SEAL, Press.ONCE, true);
            add("own_fullbring", TECHNIQUE, Press.ONCE, data.fullbring().design().isPresent());
            if (!ShinigamiLogic.canFlashStep(data, now) && !QuincyLogic.knowsHirenkyaku(data)) {
                add("bringer_light", STEP, Press.ONCE, true);
            }
            add("share", ART, Press.ONCE, ShareLogic.borne(data).isPresent());
        }
    }
}
