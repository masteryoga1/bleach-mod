package io.github.masteryoga1.bleach.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableCommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import io.github.masteryoga1.bleach.BleachMod;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server settings as their file is read: a value nobody changed, which still is the default of the build that wrote it,
 * moves to this build's default, and one the owner changed is kept. NeoForge alone keeps every value it finds, so without this
 * a default changed later would never reach a world that has its file already.
 *
 * <p>A value counts as unchanged if it equals the default its own comment in the file names. NeoForge rewrites those comments
 * at each load, so files from before this class, whose comments may name a newer default than their values, are read once
 * against {@link #FORMER} too.
 */
public final class SettingsFile implements IConfigSpec {
    /** The key that says a file was read by a build with this class; it is always written, as any setting is. */
    static final String VERSION = "settings_version";
    /** What the line of a comment that names a value's default starts with, as {@link ModConfigSpec} writes it. */
    private static final String DEFAULT = "Default: ";
    /**
     * The defaults that changed before this class, as they were. Later changes need no entry: the comments tell of them.
     */
    private static final Map<String, Object> FORMER = Map.of(
            "academy.graduation_kido_level", 2,
            "hollow_evolution.vasto_destined_share", 0.25,
            "xcution.game_health", 1.4,
            "xcution.game_blow", 1.0,
            "visored.spar.health", 2.0,
            "visored.spar.blow", 1.0);

    private final ModConfigSpec spec;

    public SettingsFile(ModConfigSpec spec) {
        this.spec = spec;
    }

    /** The values of this file to move, each by its path with the default it moves to. */
    public Map<String, Object> toMove(UnmodifiableCommentedConfig file) {
        Map<String, Object> moves = new TreeMap<>();
        gather(spec.getSpec(), file, "", !file.contains(VERSION), moves);
        return moves;
    }

    private static void gather(UnmodifiableConfig section, UnmodifiableCommentedConfig file, String path, boolean before,
                               Map<String, Object> moves) {
        section.valueMap().forEach((key, known) -> {
            Object value = file.valueMap().get(key);
            if (known instanceof UnmodifiableConfig inner) {
                if (value instanceof UnmodifiableCommentedConfig there) {
                    gather(inner, there, path + key + ".", before, moves);
                }
            } else if (value != null && known instanceof ModConfigSpec.ValueSpec setting) {
                String now = String.valueOf(setting.getDefault()), is = String.valueOf(value);
                if (!is.equals(now) && (is.equals(named(file.getComment(key)))
                        || before && is.equals(String.valueOf(FORMER.get(path + key))))) {
                    moves.put(path + key, setting.getDefault());
                }
            }
        });
    }

    /** The default this comment names, or null. */
    @Nullable
    private static String named(@Nullable String comment) {
        return comment == null ? null : comment.lines().map(String::strip).filter(line -> line.startsWith(DEFAULT))
                .map(line -> line.substring(DEFAULT.length())).reduce((first, last) -> last).orElse(null);
    }

    @Override
    public boolean isCorrect(UnmodifiableCommentedConfig file) {
        return spec.isCorrect(file) && toMove(file).isEmpty();
    }

    @Override
    public void correct(CommentedConfig file) {
        toMove(file).forEach((path, now) -> {
            BleachMod.LOGGER.info("Setting {} was never changed from its old default {}, and is {} now", path,
                    file.<Object>get(path), now);
            file.set(path, now);
        });
        spec.correct(file);
    }

    @Override
    public boolean isEmpty() {
        return spec.isEmpty();
    }

    @Override
    public void validateSpec(ModConfig config) {
        spec.validateSpec(config);
    }

    @Override
    public void acceptConfig(@Nullable ILoadedConfig config) {
        spec.acceptConfig(config);
    }

    /** The former defaults' paths. Public for tests. */
    public static List<String> former() {
        return FORMER.keySet().stream().sorted().toList();
    }
}
