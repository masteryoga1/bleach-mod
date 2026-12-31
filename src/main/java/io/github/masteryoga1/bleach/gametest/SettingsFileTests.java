package io.github.masteryoga1.bleach.gametest;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.config.SettingsFile;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for a settings file of an older build read by this one. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SettingsFileTests {
    private SettingsFileTests() {
    }

    /** As a file is read: written out and parsed again, comments and all. */
    private static CommentedConfig read(CommentedConfig file) {
        TomlFormat toml = TomlFormat.instance();
        return toml.createParser().parse(toml.createWriter().writeToString(file));
    }

    private static CommentedConfig read(String file) {
        return TomlFormat.instance().createParser().parse(file);
    }

    /**
     * A small file written by an older build: what still holds the default its comment names moves to today's, a changed value, one
     * equal to today's default and one with no comment stay, and after that nothing more moves.
     */
    @GameTest(template = "empty")
    public static void untouchedDefaultsMoveAndChangedOnesStay(GameTestHelper helper) {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("fight");
        builder.comment("Untouched.").defineInRange("health", 2.0, 0.1, 10.0);
        builder.comment("Changed.").defineInRange("blow", 0.75, 0.0, 10.0);
        builder.comment("Already so.").defineInRange("rounds", 5, 0, 100);
        builder.comment("No comment left.").defineInRange("rest", 9, 0, 100);
        builder.comment("A list.").defineList("words", List.of("a", "b"), () -> "", word -> word instanceof String);
        builder.pop();
        SettingsFile settings = new SettingsFile(builder.build());
        CommentedConfig file = read("""
                settings_version = 1
                [fight]
                \t#Untouched, in the words of an older build.
                \t# Default: 1.4
                \t# Range: 0.1 ~ 10.0
                \thealth = 1.4
                \t#Changed.
                \t# Default: 1.0
                \t# Range: 0.0 ~ 10.0
                \tblow = 3.5
                \t#Already so.
                \t# Default: 2
                \trounds = 5
                \trest = 4
                \t#A list.
                \t# Default: [a]
                \twords = ["a"]
                """);
        helper.assertTrue(settings.toMove(file).equals(Map.of("fight.health", 2.0, "fight.words", List.of("a", "b"))),
                "it would move " + settings.toMove(file));
        settings.correct(file);
        CommentedConfig after = read(file);
        helper.assertTrue(after.get("fight.health").equals(2.0) && after.get("fight.blow").equals(3.5)
                && after.get("fight.rounds").equals(5) && after.get("fight.rest").equals(4)
                && after.get("fight.words").equals(List.of("a", "b")), "the file reads " + after);
        helper.assertTrue(settings.isCorrect(after) && settings.toMove(after).isEmpty(), "read again it is still to correct");
        // Set back by its owner to what once was the default, now under a comment that names today's: a choice, and kept.
        after.set("fight.health", 1.4);
        helper.assertTrue(settings.isCorrect(read(after)), "an owner's choice of the old default was moved");
        helper.succeed();
    }

    /**
     * The mod's own file, from before settings were moved, as builds since the changes left it: its comments name today's
     * defaults and its values the old ones. They move once, a changed one stays, and with the version written nothing moves again.
     */
    @GameTest(template = "empty")
    public static void theFormerDefaultsMoveOnce(GameTestHelper helper) {
        SettingsFile settings = new SettingsFile(BleachConfig.SPEC);
        CommentedConfig fresh = CommentedConfig.inMemory();
        settings.correct(fresh);
        helper.assertTrue(settings.toMove(fresh).isEmpty() && settings.isCorrect(read(fresh)), "a new file is not correct");
        Map<String, Object> old = Map.of("academy.graduation_kido_level", 2, "hollow_evolution.vasto_destined_share", 0.25,
                "xcution.game_health", 1.4, "xcution.game_blow", 1.0, "visored.spar.health", 2.0, "visored.spar.blow", 1.0);
        helper.assertTrue(old.keySet().stream().sorted().toList().equals(SettingsFile.former()),
                "the former defaults are of " + SettingsFile.former());
        CommentedConfig file = read(fresh);
        file.remove("settings_version");
        old.forEach(file::set);
        file.set("xcution.game_blow", 0.5);
        file.set("reiryoku.starting_reiryoku", 55.0);
        file = read(file);
        helper.assertTrue(!settings.isCorrect(file), "the old file passes for a correct one");
        settings.correct(file);
        for (String path : old.keySet()) {
            Object want = path.equals("xcution.game_blow") ? 0.5 : fresh.get(path);
            helper.assertTrue(want.equals(file.get(path)) && !want.equals(old.get(path)), path + " is " + file.get(path));
        }
        helper.assertTrue(file.get("reiryoku.starting_reiryoku").equals(55.0), "a changed setting was lost");
        file.set("xcution.game_health", 1.4);
        file = read(file);
        helper.assertTrue(settings.isCorrect(file) && settings.toMove(file).isEmpty(),
                "set back by hand, it would move again: " + settings.toMove(file));
        helper.succeed();
    }
}
