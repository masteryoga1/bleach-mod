package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AcademyInstructor;
import io.github.masteryoga1.bleach.guide.GuideBook;
import io.github.masteryoga1.bleach.guide.GuideEvents;
import io.github.masteryoga1.bleach.guide.GuideRecord;
import io.github.masteryoga1.bleach.guide.GuideRow;
import io.github.masteryoga1.bleach.network.GuidePayload;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.HollowProgress;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.UraharaShop;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Tests for the guide: its page has words for every soul, its steps can all be done, and chat says each only once. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GuideTests {
    /** What the page's steps are called after, before their chapter. */
    private static final String STEP = "guide.bleach.";
    /** Steps of growing strong, or of the way out of a path, that no advancement marks as done. */
    private static final String WORLD_STRONG = STEP + "world.strong";
    private static final String BOTH = "a Fullbringer with Quincy blood asleep";

    private GuideTests() {
    }

    /** A soul of every kind the page has a chapter for, by what to call it when it fails. */
    static Map<String, SoulData> souls() {
        Map<String, SoulData> souls = new LinkedHashMap<>();
        souls.put("a Human", ShinigamiTests.soul(SoulState.HUMAN, 40.0F));
        souls.put("a Substitute", ShinigamiTests.substitute(60.0F));
        souls.put("one with Quincy blood asleep", QuincyTests.quincy(Bloodline.ECHT, 0, 40.0F));
        souls.put("a Quincy", QuincyTests.quincy(Bloodline.ECHT, 2, 200.0F));
        souls.put("a Quincy with Shinigami power",
                QuincyTests.withShinigamiPower(QuincyTests.quincy(Bloodline.GEMISCHT, 1, 200.0F)));
        SoulData fullbringer = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        fullbringer.setFullbring(new FullbringProgress(true));
        souls.put("a Fullbringer", fullbringer);
        SoulData both = QuincyTests.quincy(Bloodline.ECHT, 0, 40.0F);
        both.setFullbring(new FullbringProgress(true));
        both.setTier(PowerPath.FULLBRING, 1);
        souls.put(BOTH, both);
        souls.put("a Plus", ShinigamiTests.soul(SoulState.PLUS, 40.0F));
        souls.put("a Rukongai soul", ShinigamiTests.soul(SoulState.RUKONGAI, 40.0F));
        souls.put("a student", ShinigamiTests.student(40.0F));
        SoulData passed = QuincyTests.quincy(Bloodline.ECHT, 1, 40.0F);
        passed.setState(SoulState.RUKONGAI);
        souls.put("a Quincy who has passed on", passed);
        souls.put("a Shinigami", ShinigamiTests.soul(SoulState.SHINIGAMI, 700.0F));
        for (int tier = 1; tier <= 4; tier++) {
            SoulData hollow = ShinigamiTests.soul(SoulState.HOLLOW, 200.0F);
            hollow.setTier(PowerPath.HOLLOW, tier);
            souls.put("a Hollow of tier " + tier, hollow);
        }
        SoulData undestined = ShinigamiTests.soul(SoulState.HOLLOW, 200.0F);
        undestined.setTier(PowerPath.HOLLOW, 3);
        undestined.setHollow(undestined.hollow().withEvolution(
                new HollowProgress.Evolution(3, 3, 40, 3, 0, 0, HollowProgress.Evolution.STALL_UNDESTINED)));
        souls.put("an Adjuchas who will never be a Vasto Lorde", undestined);
        souls.put("an Arrancar", ShinigamiTests.soul(SoulState.ARRANCAR, 700.0F));
        return souls;
    }

    static ServerPlayer joined(GameTestHelper helper) {
        return TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 1.5));
    }

    static String key(Component words) {
        return words.getContents() instanceof TranslatableContents translated ? translated.getKey() : "";
    }

    /** Every key these words and what is put into them are made of. */
    static void keys(Component words, Set<String> into) {
        if (words.getContents() instanceof TranslatableContents translated) {
            into.add(translated.getKey());
            for (Object arg : translated.getArgs()) {
                if (arg instanceof Component inner) {
                    keys(inner, into);
                }
            }
        }
        words.getSiblings().forEach(sibling -> keys(sibling, into));
    }

    /**
     * For a soul of every kind the page opens with its path's chapter and ends with the world's, each with one next step at
     * most and a next one in both of these, every heading, step and note has its words in English with nothing left to fill
     * in, and the whole goes over the wire as it is, within the most rows a page may have.
     */
    @GameTest(template = "empty")
    public static void everySoulHasAPageWithWordsForAllOfIt(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        List<String> chapters = new ArrayList<>();
        souls().forEach((who, soul) -> {
            player.setData(SoulAttachments.SOUL, soul);
            check(helper, player, who, chapters);
        });
        ServerPlayer named = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 700.0F), true);
        check(helper, named, "a Shinigami who knows a name", chapters);
        helper.assertTrue(new HashSet<>(chapters).equals(Set.of(STEP + "human", STEP + "substitute", STEP + "quincy",
                STEP + "fullbring", STEP + "plus", STEP + "student", STEP + "shinigami", STEP + "visored", STEP + "hollow",
                STEP + "arrancar", STEP + "world")), "the pages had the chapters " + new HashSet<>(chapters));
        helper.succeed();
    }

    private static void check(GameTestHelper helper, ServerPlayer player, String who, List<String> chapters) {
        List<GuideRow> rows = GuideBook.page(player);
        helper.assertTrue(rows.size() <= GuidePayload.MAX_ROWS, who + " has " + rows.size() + " rows");
        List<Integer> next = new ArrayList<>();
        for (GuideRow row : rows) {
            if (row.mark() == GuideRow.Mark.HEADING) {
                chapters.add(key(row.title()));
                next.add(0);
            } else if (row.mark() == GuideRow.Mark.NOW) {
                next.set(next.size() - 1, next.getLast() + 1);
            }
            List<Component> words = new ArrayList<>(row.notes());
            words.add(row.title());
            if (row.mark() != GuideRow.Mark.HEADING) {
                words.add(row.how());
            }
            for (Component each : words) {
                Set<String> keys = new HashSet<>();
                keys(each, keys);
                helper.assertTrue(!keys.isEmpty() && keys.stream().allMatch(Language.getInstance()::has),
                        who + " is shown words that are not there, one of " + keys);
                helper.assertTrue(!each.getString().contains("%"), who + " is shown \"" + each.getString() + "\"");
            }
            helper.assertTrue(row.have() >= 0 && row.have() <= row.need(),
                    who + " is " + row.have() + " of " + row.need() + " into " + key(row.title()));
        }
        helper.assertTrue(rows.getFirst().mark() == GuideRow.Mark.HEADING && next.getFirst() == 1 && next.getLast() == 1
                && next.stream().allMatch(count -> count <= 1), who + "'s chapters have " + next + " next steps");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(),
                ConnectionType.NEOFORGE);
        try {
            GuidePayload sent = new GuidePayload(rows);
            GuidePayload.STREAM_CODEC.encode(buffer, sent);
            GuidePayload received = GuidePayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(received.equals(sent) && buffer.readableBytes() == 0, who + "'s page came back changed");
        } finally {
            buffer.release();
        }
    }

    /**
     * Nothing in the world is ticked off for one who has just come, and everything is for one who has every advancement and
     * has been to the shop, so each step asks for one that there is. So too for the steps of the two paths that end in
     * advancements, once their gate is opened.
     */
    @GameTest(template = "empty")
    public static void everyStepOfTheWorldCanBeDone(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.ARRANCAR, 100.0F));
        List<String> done = marked(GuideBook.page(player), GuideRow.Mark.DONE);
        helper.assertTrue(done.isEmpty(), "one who has done nothing has done " + done);
        for (AdvancementHolder each : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            if (each.id().getNamespace().equals(BleachMod.MODID)) {
                each.value().criteria().keySet().forEach(criterion -> player.getAdvancements().award(each, criterion));
            }
        }
        GuideEvents.mark(player, GuideRecord.SHOP);
        GuideEvents.mark(player, GuideRecord.GATE);
        List<String> left = marked(GuideBook.page(player), GuideRow.Mark.NOW, GuideRow.Mark.LATER, GuideRow.Mark.EXTRA);
        helper.assertTrue(left.equals(List.of(WORLD_STRONG)), "an Arrancar who has done it all is still to do " + left);
        player.setData(SoulAttachments.SOUL, ZanpakutoTests.soul(SoulState.SHINIGAMI, 700.0F));
        left = marked(GuideBook.page(player), GuideRow.Mark.NOW, GuideRow.Mark.LATER, GuideRow.Mark.EXTRA);
        helper.assertTrue(left.equals(List.of(STEP + "shinigami.bond", STEP + "shinigami.name")),
                "a Shinigami who has done it all but learn a name is still to do " + left);
        helper.succeed();
    }

    /**
     * Nobody is sent after a foe who never comes for its kind, nor to learn a Bankai its spirit has not got: a Shrieker comes
     * for no Hollow and no Arrancar, Grand Fisher for no Arrancar, Runuganga rises for neither.
     */
    @GameTest(template = "empty")
    public static void nobodyIsToldToDoWhatItNeverCan(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        Map<SoulState, List<Boolean>> comes = Map.of(SoulState.SHINIGAMI, List.of(true, true, true),
                SoulState.HOLLOW, List.of(true, false, false), SoulState.ARRANCAR, List.of(false, false, false));
        comes.forEach((state, expected) -> {
            player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(state, 100.0F));
            Set<String> steps = steps(player);
            List<Boolean> told = List.of(steps.contains(STEP + "world.grand_fisher"), steps.contains(STEP + "world.shrieker"),
                    steps.contains(STEP + "world.runuganga"));
            helper.assertTrue(told.equals(expected), "one who is " + state + " is sent after " + told);
        });
        player.setData(SoulAttachments.SOUL, souls().get(BOTH));
        helper.assertTrue(key(GuideBook.page(player).getFirst().title()).equals(STEP + "fullbring"), "a power that is awake does not come first");
        for (boolean gives : new boolean[] {true, false}) {
            player.setData(SoulAttachments.SOUL, SoulLogic.get(ZanpakutoTests.named(helper,
                    gives ? ZanpakutoSpirits.ZANGETSU : ZanpakutoSpirits.TOBIUME)));
            Set<String> steps = steps(player);
            helper.assertTrue(steps.contains(STEP + "shinigami.shikai") && steps.contains(STEP + "shinigami.bankai") == gives
                    && steps.contains(STEP + "shinigami.master") == gives, "with Bankai " + gives + " the steps are " + steps);
        }
        helper.succeed();
    }

    /**
     * A soul too weak for its next step is told where one of its kind and strength grows fastest, and only there: a small
     * Hollow opens no tear and lays no bait, a Quincy makes its own, a Shinigami has its division's jobs.
     */
    @GameTest(template = "empty")
    public static void itTellsWhereToGrow(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        for (AdvancementHolder each : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            if (each.id().getNamespace().equals(BleachMod.MODID) && !each.id().getPath().equals("yhwach")) {
                each.value().criteria().keySet().forEach(criterion -> player.getAdvancements().award(each, criterion));
            }
        }
        GuideEvents.mark(player, GuideRecord.SHOP);
        SoulData small = ShinigamiTests.soul(SoulState.HOLLOW, 300.0F), gillian = ShinigamiTests.soul(SoulState.HOLLOW, 200.0F);
        small.setTier(PowerPath.HOLLOW, 1);
        gillian.setTier(PowerPath.HOLLOW, 2);
        Map<SoulData, String> tips = new LinkedHashMap<>();
        tips.put(small, "release");
        tips.put(gillian, "sand");
        tips.put(ShinigamiTests.soul(SoulState.ARRANCAR, 100.0F), "sand");
        tips.put(ShinigamiTests.soul(SoulState.ARRANCAR, 300.0F), "menos");
        tips.put(ShinigamiTests.soul(SoulState.SHINIGAMI, 100.0F),
                UraharaShop.whereabouts(helper.getLevel().getServer()) == null ? "jobs" : "jobs.bait");
        tips.put(ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F), "menos.bait");
        tips.put(QuincyTests.quincy(Bloodline.ECHT, 2, 100.0F), "bait.quincy");
        tips.put(ShinigamiTests.soul(SoulState.SHINIGAMI, 1000.0F), "espada");
        tips.forEach((soul, tip) -> {
            player.setData(SoulAttachments.SOUL, soul);
            List<GuideRow> rows = GuideBook.page(player).stream().filter(row -> key(row.title()).startsWith(STEP + "world.")
                    && row.notes().stream().anyMatch(note -> key(note).startsWith(STEP + "grow."))).toList();
            helper.assertTrue(rows.size() == 1 && rows.getFirst().mark() == GuideRow.Mark.NOW
                            && key(rows.getFirst().notes().getLast()).equals(STEP + "grow." + tip),
                    "one who is " + soul.state() + " with " + soul.maxReiryoku() + " is told " + rows);
        });
        helper.succeed();
    }

    private static Set<String> steps(ServerPlayer player) {
        return new HashSet<>(marked(GuideBook.page(player), GuideRow.Mark.values()));
    }

    /** The keys of the steps on this page with one of these marks. */
    private static List<String> marked(List<GuideRow> rows, GuideRow.Mark... marks) {
        return rows.stream().filter(row -> List.of(marks).contains(row.mark())).map(row -> key(row.title())).toList();
    }

    /** The Academy does not take an awakened Quincy, so its page does not send one there. */
    @GameTest(template = "empty")
    public static void noQuincyIsSentToTheAcademy(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        player.setData(SoulAttachments.SOUL, souls().get("a Quincy who has passed on"));
        helper.assertTrue(GuideBook.page(player).stream().noneMatch(row -> key(row.title()).equals(STEP + "student.academy")), "a Quincy is sent to the Academy");
        player.setData(SoulAttachments.SOUL, souls().get("a Rukongai soul"));
        helper.assertTrue(GuideBook.page(player).stream().anyMatch(row -> key(row.title()).equals(STEP + "student.academy")), "a soul of the Rukongai is not sent to the Academy");
        helper.succeed();
    }

    /**
     * Chat says how to open the guide and what is next once each: first to a new Human, then only what has changed, such as
     * the path it is on; the next step in the world only to one with a power of its own. It says nothing while the blood is
     * still to be chosen, nor where the server wants it quiet.
     */
    @GameTest(template = "empty")
    public static void chatSaysEachStepOnce(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        SoulData unasked = new SoulData();
        player.setData(SoulAttachments.SOUL, unasked);
        says(helper, player, "one still to choose its blood");
        SoulData human = ShinigamiTests.soul(SoulState.HUMAN, 40.0F);
        human.setQuincy(human.quincy().withDecided(true));
        player.setData(SoulAttachments.SOUL, human);
        KidoTests.withConfig(BleachConfig.GUIDE_CHAT, false, () -> {
            says(helper, player, "one on a quiet server");
            // Who only sees one open has opened none, though chat never told it anything.
            Milestones.grant(player, Milestones.GARGANTA);
            says(helper, player, "one that has seen a Garganta there");
            helper.assertFalse(player.getData(SoulAttachments.GUIDE).has(GuideRecord.GATE), "one that saw a gate has a mark for opening it");
        });
        KidoTests.withConfig(BleachConfig.GUIDE_CHAT, true, () -> {
            says(helper, player, "a new Human", STEP + "welcome", STEP + "human.first_hollow");
            says(helper, player, "the same Human again");
            SoulData substitute = ShinigamiTests.substitute(60.0F);
            substitute.setQuincy(substitute.quincy().withDecided(true));
            player.setData(SoulAttachments.SOUL, substitute);
            // The test world may have a shop or none, and with one the shop would be next.
            GuideEvents.mark(player, GuideRecord.SHOP);
            Milestones.grant(player, "hueco_mundo");
            says(helper, player, "a new Substitute, too weak for a Menos", STEP + "substitute.cleanse");
            substitute.setMaxReiryoku(300.0F);
            // Grand Fisher and a Shrieker come before it on the page, but only by luck.
            says(helper, player, "a stronger Substitute", STEP + "world.menos");
            player.setData(SoulAttachments.SOUL, human);
            says(helper, player, "one who is Human again");
            helper.assertFalse(player.getData(SoulAttachments.GUIDE).has(GuideRecord.GATE), "one that opened no gate has a mark for it");
            // Of an older build's player nothing says it opened a gate but that it has been between the worlds.
            player.setData(SoulAttachments.GUIDE, GuideRecord.NONE);
            Milestones.grant(player, Milestones.GARGANTA);
            GuideEvents.look(player);
            helper.assertTrue(player.getData(SoulAttachments.GUIDE).has(GuideRecord.GATE),
                    "an older build's traveller is told to open its first gate");
        });
        helper.succeed();
    }

    /** Asks the guide to look at this player and checks the lines it says, each by what it speaks of. */
    private static void says(GameTestHelper helper, ServerPlayer player, String who, String... expected) {
        List<String> said = GuideEvents.look(player).stream().map(line -> key(line).equals(STEP + "next")
                ? key((Component) ((TranslatableContents) line.getContents()).getArgs()[0]) : key(line)).toList();
        helper.assertTrue(said.equals(List.of(expected)), who + " was told " + said);
    }

    /**
     * A player whose blow hardly bites is told how much of it got through and how strong to be, but not again right after;
     * nobody is told when most of it bites, nor of a blow on another player.
     */
    @GameTest(template = "empty")
    public static void weakBlowsAreExplainedNowAndThen(GameTestHelper helper) {
        ServerPlayer player = joined(helper);
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 100.0F));
        AcademyInstructor strong = helper.spawn(ModEntities.ACADEMY_INSTRUCTOR.get(), 1, 1, 1);
        strong.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 500.0F));
        KidoTests.withConfig(BleachConfig.GUIDE_CHAT, true, () -> {
            helper.assertTrue(GuideEvents.weakBlow(player, strong, 0.8F, 100.0F, false) == null
                    && GuideEvents.weakBlow(player, player, 0.2F, 100.0F, false) == null, "it speaks of blows that bite, or of players");
            Component said = GuideEvents.weakBlow(player, strong, 0.37F, 100.0F, false);
            helper.assertTrue(said != null && said.getString().contains("37%") && said.getString().contains("170"),
                    "of a blow on one with 500 reiryoku it said " + said);
            helper.assertTrue(GuideEvents.weakBlow(player, strong, 0.37F, 100.0F, true) == null, "it said so twice in a row");
            // One whose reiatsu counts for half of its reiryoku needs twice as much.
            ServerPlayer sealed = joined(helper);
            sealed.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 100.0F));
            said = GuideEvents.weakBlow(sealed, strong, 0.37F, 50.0F, false);
            helper.assertTrue(said != null && said.getString().contains("340"), "to one who counts for half it said " + said);
        });
        helper.succeed();
    }

    /** What the guide remembers is saved, and starts from nothing. */
    @GameTest(template = "empty")
    public static void whatItRemembersIsSaved(GameTestHelper helper) {
        GuideRecord record = GuideRecord.NONE.with(GuideRecord.GATE).with(STEP + "plus.konso").with(GuideRecord.GATE);
        helper.assertTrue(record.marks().size() == 2 && record.has(GuideRecord.GATE) && !record.has(GuideRecord.SHOP),
                "it remembers " + record);
        GuideRecord read = GuideRecord.CODEC.encodeStart(NbtOps.INSTANCE, record)
                .flatMap(saved -> GuideRecord.CODEC.parse(NbtOps.INSTANCE, saved)).getOrThrow();
        helper.assertTrue(read.equals(record) && GuideRecord.NONE.marks().isEmpty(), "it was read back as " + read);
        helper.succeed();
    }
}
