package io.github.masteryoga1.bleach.gametest;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonObject;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.TownFolk;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.festival.FestivalMark;
import io.github.masteryoga1.bleach.fish.Fishing;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TownFavours;
import io.github.masteryoga1.bleach.soul.TownRecord;
import io.github.masteryoga1.bleach.soul.TownStories.Tale;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import io.github.masteryoga1.bleach.world.KarakuraFolk.Post;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The people of Karakura Town: where they stand, what they say and give, and what becomes of its passers-by. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KarakuraFolkTests {
    private static final long DAY = 6000, EVENING = 12500, NIGHT = 16000;
    private static final Vec3 HERE = new Vec3(1.5, 1.0, 1.5);

    private KarakuraFolkTests() {
    }

    /** At every hour each of them has a floor under them and room to stand, and so has whoever comes out of a door or walks there. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyoneHasRoomToStand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = KarakuraTests.land(3);
        KarakuraTests.lay(level, corner);
        Map<String, Vec3> places = new TreeMap<>();
        for (long hour : new long[] {DAY, EVENING, NIGHT}) {
            for (Person person : Person.values()) {
                Post post = KarakuraFolk.post(person, hour);
                if (post != null) {
                    places.put(person + " at " + hour, post.at());
                }
            }
        }
        helper.assertTrue(places.size() == 31, "of them stand there by day, in the evening and at night: " + places.keySet());
        KarakuraFolk.doors().forEach(door -> places.put("a door " + door.toShortString(), Vec3.atBottomCenterOf(door)));
        RandomSource random = RandomSource.create(7);
        for (int each = 0; each < 2000; each++) {
            BlockPos to = KarakuraFolk.somewhere(random, new BlockPos(random.nextInt(144), 0, random.nextInt(144)));
            places.put("a walk to " + to.toShortString(), Vec3.atBottomCenterOf(to));
        }
        List<String> wrong = new ArrayList<>(), poles = new ArrayList<>();
        places.forEach((who, at) -> {
            Vec3 there = Vec3.atLowerCornerOf(corner).add(at);
            BlockPos feet = BlockPos.containing(there);
            boolean floor = level.getBlockState(feet.below()).blocksMotion();
            if (who.startsWith("a walk") && floor && level.getBlockState(feet.above()).blocksMotion()) {
                poles.add(who);
            } else if (!floor || !level.noCollision(new AABB(there.x - 0.3, there.y + 0.5, there.z - 0.3, there.x + 0.3, there.y + 1.9, there.z + 0.3))) {
                wrong.add(who + (floor ? " in " + level.getBlockState(feet).getBlock() + " or " + level.getBlockState(feet.above()).getBlock()
                        : " over " + level.getBlockState(feet.below()).getBlock()));
            }
        });
        // Whoever walks to where a pole or a machine stands stops beside it.
        helper.assertTrue(poles.size() < 8, "walks end in walls: " + poles);
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " of " + places.size() + " cannot stand: " + wrong.stream().limit(14).toList());
        helper.succeed();
    }

    /** Grandpa Nagi lends whoever asks a rod, a Hollow too, one a day, and tells of a fish that one still misses. */
    @GameTest(template = "field")
    public static void nagiHasARodForAll(GameTestHelper helper) {
        ServerPlayer visitor = FriendsTests.soul(helper, 3.5, 7.5);
        for (SoulState state : SoulState.values()) {
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(state, 200.0F));
            visitor.setData(SoulAttachments.TOWN, TownRecord.NONE);
            visitor.getInventory().clearContent();
            helper.assertTrue(Person.NAGI.notices(SoulLogic.get(visitor)) && Person.NAGI.viewFor(SoulLogic.get(visitor)) == DialogueView.TOWN_FISHER, "he has nothing for a " + state);
            TownFavours.ask(visitor, Person.NAGI, NpcAction.TOWN_ROD);
            TownFavours.ask(visitor, Person.NAGI, NpcAction.TOWN_ROD);
            helper.assertTrue(visitor.getInventory().countItem(ModItems.SPIRIT_ROD.get()) == 1, "a " + state + " has " + visitor.getInventory().countItem(ModItems.SPIRIT_ROD.get()) + " rods");
        }
        for (SpiritFish fish : SpiritFish.values()) {
            helper.assertTrue(GateTests.says(TownFavours.hint(visitor), "screen.bleach.dialogue.karakura.nagi.hint", -1), "he says " + TownFavours.hint(visitor));
            Fishing.note(visitor, fish, 20);
        }
        helper.assertTrue(GateTests.says(TownFavours.hint(visitor), "screen.bleach.dialogue.karakura.nagi.all", -1), "he says " + TownFavours.hint(visitor));
        helper.succeed();
    }

    /** Whatever they may say or be called has words, and each look has its skin. */
    @GameTest(template = "empty")
    public static void theyHaveWordsForAll(GameTestHelper helper) {
        List<String> keys = new ArrayList<>();
        for (Person person : Person.values()) {
            person.greetings().forEach(greeting -> keys.add("screen.bleach.dialogue.karakura." + person.key() + "." + greeting));
            for (long hour : new long[] {DAY, EVENING, NIGHT}) {
                Post post = KarakuraFolk.post(person, hour);
                keys.add("place.bleach.karakura." + (post == null ? "away" : post.place()));
            }
            keys.add("place.bleach.karakura.festival");
        }
        for (String line : List.of("isshin.did", "isshin.well", "yuzu.did", "tatsuki.did", "ryuken.did", "ochi.did", "karin.hollow", "karin.plus",
                "karin.quiet", "ikumi.parcel", "trained", "brought", "unseen", "zennosuke.did", "nagi.did",
                "trouble.begins", "trouble.won", "trouble.lost", "trouble.thanks", "trouble.outside", "trouble.peaceful", "trouble.already", "trouble.empty", "trouble.festival", "trouble.snow")) {
            keys.add("message.bleach.karakura." + line);
        }
        for (String kind : List.of("grown", "child", "pupil", "late", "thanks", "rain", "festival", "snow", "pelted")) {
            IntStream.rangeClosed(1, Citizen.lines(kind))
                    .forEach(line -> keys.add("message.bleach.karakura.passer." + kind + "." + line));
        }
        IntStream.rangeClosed(1, TownFavours.GOSSIP).forEach(line -> keys.add("screen.bleach.dialogue.karakura.gossip." + line));
        Stream.of("no_errands", "tomorrow", "parcel", "hero", "guarded", "needed", "all_told").forEach(line -> keys.add("screen.bleach.dialogue.karakura." + line));
        Stream.of(NpcAction.values()).filter(action -> action.name().startsWith("TOWN_"))
                .forEach(action -> keys.add("screen.bleach.dialogue.action." + action.key()));
        for (Tale tale : Tale.values()) {
            keys.add("message.bleach.karakura.karin.story." + tale.key());
            IntStream.range(0, 4).forEach(part -> keys.add("event.bleach.karakura.story." + tale.key() + "." + part));
        }
        Stream.of("way", "girl", "boy", "parakeet", "show", "menos").forEach(line -> keys.add("event.bleach.karakura.story." + line));
        Stream.of("broken", "lost", "konso", "bye", "told", "all", "girl.ghost", "girl.found", "girl.flowers", "girl.hunted", "girl.free", "girl.bye",
                "boy.ghost", "boy.found", "boy.tag.1", "boy.tag.2", "boy.caught", "boy.hunted", "boy.free", "boy.bye", "parakeet.ghost",
                "parakeet.bird", "parakeet.found", "parakeet.mishap", "parakeet.hunted", "parakeet.free", "parakeet.bye", "parakeet.keep",
                "show.ghost", "show.hollow", "show.found", "show.cane", "show.hurts.1", "show.hurts.2", "show.hurts.3", "show.turned", "show.ball",
                "show.after", "show.pupil", "menos.found", "menos.giant", "menos.after")
                .forEach(line -> keys.add("message.bleach.karakura.story." + line));
        for (TownLook look : TownLook.values()) {
            keys.add("entity.bleach." + (TownLook.CONTENDERS.contains(look) ? "cup_fighter." : "karakura.") + look.key());
            helper.assertTrue(KarakuraFolkTests.class.getResource("/assets/bleach/textures/entity/town/" + look.key() + ".png") != null,
                    "no skin for " + look);
        }
        List<String> missing = keys.stream().filter(key -> !Language.getInstance().has(key)).distinct().toList();
        helper.assertTrue(missing.isEmpty(), "no words for " + missing);
        helper.succeed();
    }

    /** Keigo is up on the roof by day and nowhere at night, one of him however often he is looked for. */
    @GameTest(template = "empty")
    public static void theyKeepTheirHours(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = helper.absolutePos(BlockPos.containing(HERE))
                .subtract(BlockPos.containing(KarakuraFolk.post(Person.KEIGO, DAY).at()));
        level.setBlockAndUpdate(helper.absolutePos(BlockPos.containing(HERE)).below(), Blocks.STONE.defaultBlockState());
        TownFolk keigo = KarakuraFolk.keep(level, corner, Person.KEIGO, DAY);
        helper.assertTrue(keigo != null && keigo.getScale() == (float) TownLook.KEIGO.size() && keigo.person() == Person.KEIGO && keigo.look() == TownLook.KEIGO, "at noon there was " + keigo);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(KarakuraFolk.keep(level, corner, Person.KEIGO, DAY) == keigo, "a second Keigo came");
            helper.assertTrue(KarakuraFolk.keep(level, corner, Person.KEIGO, NIGHT) == null && keigo.isRemoved(), "he stays up there all night");
            helper.succeed();
        });
    }

    private static TownFolk stand(GameTestHelper helper, Person person) {
        TownFolk one = helper.spawnWithNoFreeWill((person.spirit() ? ModEntities.KARAKURA_SPIRIT : ModEntities.KARAKURA_FOLK).get(), HERE);
        one.setPerson(person);
        return one;
    }

    private static SoulData quincy() {
        SoulData soul = ShinigamiTests.soul(SoulState.HUMAN, 200.0F);
        soul.setTier(PowerPath.QUINCY, 1);
        return soul;
    }

    /** Who sees no spirits says nothing to one; who does has words and favours by what it is. */
    @GameTest(template = "empty")
    public static void eachGreetsASoulByWhatTheySeeOfIt(GameTestHelper helper) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        SoulData human = ShinigamiTests.soul(SoulState.HUMAN, 100.0F), shinigami = ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F),
                hollow = ShinigamiTests.soul(SoulState.HOLLOW, 300.0F);
        record Meeting(Person person, SoulData soul, String words, DialogueView view) {
        }
        for (Meeting meeting : List.of(new Meeting(Person.YUZU, human, "plain", DialogueView.TOWN_COOK),
                new Meeting(Person.YUZU, shinigami, null, null), new Meeting(Person.TATSUKI, quincy(), "plain", DialogueView.TOWN_COACH),
                new Meeting(Person.ISSHIN, shinigami, "shinigami", DialogueView.TOWN_DOCTOR),
                new Meeting(Person.ISSHIN, hollow, "hollow", DialogueView.TOWN), new Meeting(Person.KARIN, hollow, "hollow", DialogueView.TOWN),
                new Meeting(Person.RYUKEN, human, "plain", DialogueView.TOWN),
                new Meeting(Person.RYUKEN, shinigami, "shinigami", DialogueView.TOWN),
                new Meeting(Person.RYUKEN, quincy(), "quincy", DialogueView.TOWN_COACH),
                new Meeting(Person.ZENNOSUKE, human, "plain", DialogueView.TOWN))) {
            visitor.setData(SoulAttachments.SOUL, meeting.soul());
            TownFolk one = stand(helper, meeting.person());
            int before = TestPlayers.dialogues(visitor).size();
            one.interact(visitor, InteractionHand.MAIN_HAND);
            var shown = TestPlayers.dialogues(visitor);
            helper.assertTrue(shown.size() == before + (meeting.view() == null ? 0 : 1), meeting + " showed " + shown.size());
            if (meeting.view() != null) {
                helper.assertTrue(shown.getLast().view() == meeting.view() && one.speechKey(meeting.view(), meeting.soul())
                        .endsWith(meeting.person().key() + "." + meeting.words()), meeting + " got " + shown.getLast());
            }
            one.discard();
        }
        helper.succeed();
    }

    /** What they do is done once a day, and again the day after. */
    @GameTest(template = "empty")
    public static void aFavourIsHadOnceADay(GameTestHelper helper) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
        visitor.getFoodData().setFoodLevel(3);
        TownFavours.ask(visitor, Person.YUZU, NpcAction.TOWN_MEAL);
        helper.assertTrue(visitor.getFoodData().getFoodLevel() == 20, "her meal left " + visitor.getFoodData().getFoodLevel());
        visitor.getFoodData().setFoodLevel(3);
        TownFavours.ask(visitor, Person.YUZU, NpcAction.TOWN_MEAL);
        helper.assertTrue(visitor.getFoodData().getFoodLevel() == 3 && TownFavours.unready(visitor, Person.YUZU)
                .equals(List.of(NpcAction.TOWN_MEAL)), "she gave a second meal");
        // Nothing for one who has nothing, and that is not its once.
        visitor.setHealth(visitor.getMaxHealth());
        TownFavours.ask(visitor, Person.ISSHIN, NpcAction.TOWN_TREAT);
        helper.assertTrue(TownFavours.unready(visitor, Person.ISSHIN).isEmpty(), "being well was his treatment for the day");
        visitor.setHealth(4.0F);
        visitor.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        visitor.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 600));
        TownFavours.ask(visitor, Person.ISSHIN, NpcAction.TOWN_TREAT);
        helper.assertTrue(visitor.getHealth() == visitor.getMaxHealth() && !visitor.hasEffect(MobEffects.POISON)
                && visitor.hasEffect(MobEffects.DIG_SPEED), "he left it at " + visitor.getHealth() + " with " + visitor.getActiveEffects());
        long today = KidoLogic.lessonDay(visitor.level().getGameTime(), visitor.level().getDayTime());
        visitor.setData(SoulAttachments.TOWN, TownRecord.NONE.withHad("yuzu", today - 1));
        helper.assertTrue(TownFavours.unready(visitor, Person.YUZU).isEmpty(), "yesterday's meal counts for today");
        helper.assertTrue(TownFavours.forget(visitor) && !TownFavours.forget(visitor), "what it had is not forgotten, or twice");
        helper.succeed();
    }

    /** A parcel goes to the one it is for, is paid for there, one at a time and so many a day. */
    @GameTest(template = "empty")
    public static void aParcelIsBrought(GameTestHelper helper) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 2.5));
        visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
        TownFavours.ask(visitor, Person.IKUMI, NpcAction.TOWN_ERRAND);
        String parcel = TownFavours.record(visitor).parcel();
        Person to = Stream.of(Person.values()).filter(person -> person.key().equals(parcel)).findFirst().orElse(null);
        helper.assertTrue(to != null && to != Person.IKUMI, "the parcel is for '" + parcel + "'");
        helper.assertTrue(TownFavours.unready(visitor, Person.IKUMI).contains(NpcAction.TOWN_ERRAND), "she gives a second one at once");
        TownFavours.deliver(visitor, Person.IKUMI);
        helper.assertTrue(TownFavours.record(visitor).parcel().equals(parcel), "she took it back herself");
        TownFavours.deliver(visitor, to);
        int pay = BleachConfig.get(BleachConfig.TOWN_ERRAND_PAY);
        TownRecord brought = TownFavours.record(visitor);
        helper.assertTrue(visitor.getInventory().countItem(Items.EMERALD) == pay && brought.parcel().isEmpty() && brought.errands() == 1,
                visitor.getInventory().countItem(Items.EMERALD) + " emeralds, " + brought);
        TownFavours.deliver(visitor, to);
        helper.assertTrue(visitor.getInventory().countItem(Items.EMERALD) == pay, "it was paid twice");
        long today = KidoLogic.lessonDay(visitor.level().getGameTime(), visitor.level().getDayTime());
        TownRecord busy = brought;
        for (int each = 1; each < BleachConfig.get(BleachConfig.TOWN_ERRANDS); each++) {
            helper.assertTrue(TownFavours.unready(visitor, Person.IKUMI).isEmpty(), "no more after " + each);
            busy = busy.withBrought(today);
            visitor.setData(SoulAttachments.TOWN, busy);
        }
        helper.assertFalse(TownFavours.unready(visitor, Person.IKUMI).isEmpty(), "there is no end to them: " + busy);
        helper.assertTrue(busy.errandsOn(today + 1) == 0, "they count for tomorrow too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatASoulDidThereIsSaved(GameTestHelper helper) {
        TownRecord record = TownRecord.NONE.withHad("yuzu", 12L).withBrought(12L).withParcel("ochi");
        var saved = TownRecord.CODEC.encodeStart(JsonOps.INSTANCE, record).getOrThrow();
        TownRecord read = TownRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(read.equals(record), record + " came back as " + read);
        helper.assertTrue(TownRecord.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow().equals(TownRecord.NONE),
                "a soul from before has been there");
        helper.succeed();
    }

    // ---- Passers-by ----

    private static Citizen citizen(GameTestHelper helper, TownLook look, Vec3 at) {
        Citizen citizen = helper.spawn(ModEntities.KARAKURA_CITIZEN.get(), at);
        citizen.setLook(look);
        return citizen;
    }

    /** One that is struck down leaves its soul, which looks as it did, also when it is loaded again. */
    @GameTest(template = "empty")
    public static void aPasserBysSoulStaysBehind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Citizen citizen = citizen(helper, TownLook.CHILD_PINK, HERE);
        int lost = KarakuraFolk.lost(level);
        citizen.hurt(level.damageSources().generic(), 1000.0F);
        helper.assertTrue(KarakuraFolk.lost(level) == lost + 1, "nobody misses her");
        helper.succeedWhen(() -> {
            List<PlusSpirit> left = level.getEntitiesOfClass(PlusSpirit.class, new AABB(helper.absolutePos(BlockPos.containing(HERE))).inflate(4.0));
            helper.assertTrue(left.size() == 1 && left.getFirst().townLook() == TownLook.CHILD_PINK
                    && left.getFirst().getScale() < 0.7F, "it left " + left);
            var saved = left.getFirst().saveWithoutId(new net.minecraft.nbt.CompoundTag());
            PlusSpirit again = ModEntities.PLUS.get().create(level);
            helper.assertTrue(again.townLook() == null, "every Plus looks like one of them");
            again.load(saved);
            helper.assertTrue(again.townLook() == TownLook.CHILD_PINK, "loaded again it looks like " + again.townLook());
            left.getFirst().discard();
        });
    }

    /** Late, one goes in at its door and is gone; and it answers whoever it sees. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aPasserByGoesHome(GameTestHelper helper) {
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(0.5, 1.0, 2.5));
        Citizen citizen = citizen(helper, TownLook.WOMAN, new Vec3(0.5, 1.0, 0.5));
        visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F));
        int before = TestPlayers.chat(visitor).size();
        citizen.answer(visitor);
        helper.assertTrue(TestPlayers.chat(visitor).size() == before, "she answers what she cannot see");
        visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
        citizen.answer(visitor);
        helper.assertTrue(TestPlayers.chat(visitor).size() == before + 1, "she says nothing");
        citizen.goHome(helper.absolutePos(new BlockPos(2, 1, 2)));
        helper.succeedWhen(() -> helper.assertTrue(citizen.isRemoved(), "she is still at " + citizen.position()));
    }

    /**
     * At a festival a passer-by talks mostly of it, and in time says every one of its lines about it, and none it has
     * no words for. In a batch of its own, as a festival is the whole world's.
     */
    @GameTest(template = "empty", batch = "festival_words")
    public static void aPasserByTalksOfTheFestival(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(0.5, 1.0, 2.5));
        visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
        Citizen citizen = citizen(helper, TownLook.WOMAN, new Vec3(0.5, 1.0, 0.5));
        FestivalMark mark = FestivalMark.get(level);
        int before = TestPlayers.chat(visitor).size();
        mark.begin(level.getGameTime(), true);
        try {
            for (int word = 0; word < 400; word++) {
                citizen.answer(visitor);
            }
        } finally {
            mark.forget();
        }
        String festive = "message.bleach.karakura.passer.festival.";
        Set<Integer> lines = new TreeSet<>();
        List<String> wordless = new ArrayList<>();
        int ofIt = 0;
        List<Component> heard = TestPlayers.chat(visitor).subList(before, TestPlayers.chat(visitor).size());
        for (Component said : heard) {
            if (said.getContents() instanceof TranslatableContents chat && chat.getArgs().length == 2
                    && chat.getArgs()[1] instanceof Component line
                    && line.getContents() instanceof TranslatableContents words) {
                if (!Language.getInstance().has(words.getKey())) {
                    wordless.add(words.getKey());
                }
                if (words.getKey().startsWith(festive)) {
                    ofIt++;
                    lines.add(Integer.parseInt(words.getKey().substring(festive.length())));
                }
            }
        }
        List<Integer> all = IntStream.rangeClosed(1, Citizen.FESTIVAL_LINES).boxed().toList();
        helper.assertTrue(heard.size() == 400 && wordless.isEmpty(),
                heard.size() + " said, with no words for " + wordless);
        helper.assertTrue(new ArrayList<>(lines).equals(all), "of the festival it said only lines " + lines);
        helper.assertTrue(ofIt > 200, "only " + ofIt + " of 400 were of the festival");
        helper.assertTrue(Citizen.lines("festival") == 12 && Citizen.lines("grown") == Citizen.LINES,
                "a festival has " + Citizen.lines("festival") + " lines");
        citizen.discard();
        helper.succeed();
    }

    /**
     * Out in the rain a passer-by talks of it about one time in two, and in time says every one of its lines about it;
     * also on a path, into which its feet sink. In a batch of its own, as the weather is the whole world's.
     */
    @GameTest(template = "empty", batch = "rain_words", skyAccess = true)
    public static void aPasserByTalksOfTheRain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(0.5, 1.0, 2.5));
        visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
        // Beside the structure block, which is under the corner.
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.DIRT_PATH);
        Citizen citizen = citizen(helper, TownLook.WOMAN, new Vec3(1.5, 0.9375, 1.5));
        int before = TestPlayers.chat(visitor).size();
        level.setWeatherParameters(0, 6000, true, false);
        level.setRainLevel(1.0F);
        try {
            helper.assertTrue(!level.isRainingAt(citizen.blockPosition())
                    && level.isRainingAt(BlockPos.containing(citizen.getEyePosition())),
                    "it does not rain on the passer-by, or does on the path under its feet");
            for (int word = 0; word < 400; word++) {
                citizen.answer(visitor);
            }
        } finally {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
        }
        String rainy = "message.bleach.karakura.passer.rain.";
        Set<Integer> lines = new TreeSet<>();
        List<String> wordless = new ArrayList<>();
        int ofIt = 0;
        List<Component> heard = TestPlayers.chat(visitor).subList(before, TestPlayers.chat(visitor).size());
        for (Component said : heard) {
            if (said.getContents() instanceof TranslatableContents chat && chat.getArgs().length == 2
                    && chat.getArgs()[1] instanceof Component line
                    && line.getContents() instanceof TranslatableContents words) {
                if (!Language.getInstance().has(words.getKey())) {
                    wordless.add(words.getKey());
                }
                if (words.getKey().startsWith(rainy)) {
                    ofIt++;
                    lines.add(Integer.parseInt(words.getKey().substring(rainy.length())));
                }
            }
        }
        List<Integer> all = IntStream.rangeClosed(1, Citizen.LINES).boxed().toList();
        helper.assertTrue(heard.size() == 400 && wordless.isEmpty(),
                heard.size() + " said, with no words for " + wordless);
        helper.assertTrue(new ArrayList<>(lines).equals(all), "of the rain it said only lines " + lines);
        helper.assertTrue(ofIt > 120 && ofIt < 280, "of 400, " + ofIt + " were of the rain, not about half");
        citizen.discard();
        helper.succeed();
    }
}
