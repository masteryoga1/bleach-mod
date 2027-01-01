package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.guide.KeyBook;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the page of keys: it has words for every soul, and says what that soul can do now. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KeyTests {
    private KeyTests() {
    }

    /** Every soul's page has words for all of its lines, no line twice, and what can be done now before what comes later. */
    @GameTest(template = "empty")
    public static void everySoulHasWordsForItsKeys(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        GuideTests.souls().forEach((who, soul) -> {
            List<KeyBook.Line> lines = KeyBook.page(soul, now);
            Set<String> ids = new HashSet<>();
            boolean later = false;
            for (KeyBook.Line line : lines) {
                helper.assertTrue(ids.add(line.id()), who + " has the line " + line.id() + " twice");
                helper.assertTrue(line.key().startsWith("key.") && Language.getInstance().has(line.key()), who + "'s line " + line.id() + " is on no key: " + line.key());
                for (Component words : List.of(line.title(), line.words())) {
                    helper.assertTrue(Language.getInstance().has(GuideTests.key(words)), who + " has no words for " + GuideTests.key(words));
                    helper.assertTrue(!words.getString().contains("%"), who + " is shown \"" + words.getString() + "\"");
                }
                helper.assertTrue(!(later && line.now()), who + " can do " + line.id() + " now, but it stands among what comes later");
                later |= !line.now();
            }
            helper.assertTrue(lines.size() >= 3 && lines.getFirst().now(), who + " has " + lines.size() + " lines");
        });
        helper.succeed();
    }

    /** What is said to be there now is what the soul can do: a Shinigami with no name for its sword, one with it, and a Hollow that grows. */
    @GameTest(template = "empty")
    public static void theKeysWakeAsTheSoulGrows(GameTestHelper helper) {
        says(helper, ShinigamiTests.soul(SoulState.SHINIGAMI, 700.0F), Map.of("shikai", false, "flash_step", false, "senkaimon", true, "kido", true));
        says(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 700.0F), Map.of("senkaimon", true));
        Map<String, SoulData> souls = GuideTests.souls();
        says(helper, souls.get("a Hollow of tier 1"), Map.of("devour", true, "cero", false, "pounce", false, "garganta", false, "tear", false));
        says(helper, souls.get("a Hollow of tier 2"), Map.of("cero", true, "negacion", true, "pounce", false, "garganta", true, "tear", false));
        says(helper, souls.get("a Hollow of tier 3"), Map.of("cero", true, "pack", true, "pounce", true, "regrow", true, "tear", true, "gift", false));
        says(helper, souls.get("an Arrancar"), Map.of("resurreccion", true, "sonido", true, "aspect", false));
        says(helper, souls.get("a Quincy"), Map.of("bow", true, "hirenkyaku", true, "letzt", false));
        says(helper, souls.get("one with Quincy blood asleep"), Map.of("bow", false, "blut", false));
        says(helper, souls.get("a Plus"), Map.of("gnaw", true));
        helper.succeed();
    }

    /** In a gigai every art sleeps, which is not the same as still to come, and the key that lets the soul out is there. */
    @GameTest(template = "empty")
    public static void inAGigaiTheKeysSleep(GameTestHelper helper) {
        SoulData soul = ShinigamiTests.soul(SoulState.SHINIGAMI, 700.0F);
        soul.setBody(BodyRecord.WORN);
        List<KeyBook.Line> lines = KeyBook.page(soul, helper.getLevel().getGameTime());
        helper.assertTrue(lines.stream().filter(KeyBook.Line::now).map(KeyBook.Line::id).toList().equals(List.of("page", "gigai", "emote", "ride")), "in a gigai it can do " + lines);
        for (KeyBook.Line line : lines) {
            helper.assertTrue(line.stand() != KeyBook.Stand.LATER && Language.getInstance().has(GuideTests.key(line.words())), "in a gigai it has yet to get " + line);
        }
        helper.succeed();
    }

    /** One with no power yet is told that more keys come: only what everybody has is on its page, and it is not taken for a power. */
    @GameTest(template = "empty")
    public static void aPlainHumanHasNoKeyOfItsOwn(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        List<KeyBook.Line> plain = KeyBook.page(ShinigamiTests.soul(SoulState.HUMAN, 40.0F), now);
        helper.assertTrue(!KeyBook.hasPower(plain), "a Human with no power has one on its page: " + plain);
        helper.assertTrue(KeyBook.hasPower(KeyBook.page(ShinigamiTests.soul(SoulState.SHINIGAMI, 700.0F), now)), "a Shinigami has no power on its page");
        helper.succeed();
    }

    private static void says(GameTestHelper helper, SoulData soul, Map<String, Boolean> expected) {
        List<KeyBook.Line> lines = KeyBook.page(soul, helper.getLevel().getGameTime());
        expected.forEach((id, now) -> helper.assertTrue(lines.stream().anyMatch(line -> line.id().equals(id) && line.now() == now),
                "a soul of " + soul.state() + " does not read " + id + " as " + (now ? "there now" : "still to come") + ": " + lines));
    }
}
