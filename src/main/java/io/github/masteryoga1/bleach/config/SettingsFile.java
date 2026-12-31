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
 * <p>A number counts as unchanged if it equals the default its own comment in the file names. NeoForge names none for a switch, a
 * word or a list, and it rewrites the comments at each load, so files from before this class may name a newer default than they
 * hold. Those are read once against {@link #FORMER}.
 */
public final class SettingsFile implements IConfigSpec {
    /** The key that says which of the {@link #FORMER} defaults a file was read against; it is written as any setting is. */
    static final String VERSION = "settings_version";
    /** The last version there is an entry for. */
    static final int NOW = 1;
    /** What the line of a comment that names a value's default starts with, as {@link ModConfigSpec} writes it. */
    private static final String DEFAULT = "Default: ";
    /**
     * Defaults as they were, by the setting's path, each with the version that moved it. A number whose default changes needs no
     * entry, as the comments tell of it; anything else does, with a new version, that then is {@link #NOW}.
     */
    private static final Map<String, Former> FORMER = Map.of(
            "academy.graduation_kido_level", new Former(1, 2),
            "hollow_evolution.vasto_destined_share", new Former(1, 0.25),
            "xcution.game_health", new Former(1, 1.4),
            "xcution.game_blow", new Former(1, 1.0),
            "visored.spar.health", new Former(1, 2.0),
            "visored.spar.blow", new Former(1, 1.0));

    private final ModConfigSpec spec;

    public SettingsFile(ModConfigSpec spec) {
        this.spec = spec;
    }

    /** The values of this file to move, each by its path with the default it moves to. */
    public Map<String, Object> toMove(UnmodifiableCommentedConfig file) {
        Map<String, Object> moves = new TreeMap<>();
        gather(spec.getSpec(), file, "", file.get(VERSION) instanceof Number version ? version.intValue() : 0, moves);
        return moves;
    }

    private static void gather(UnmodifiableConfig section, UnmodifiableCommentedConfig file, String path, int read,
                               Map<String, Object> moves) {
        section.valueMap().forEach((key, known) -> {
            Object value = file.valueMap().get(key);
            if (known instanceof UnmodifiableConfig inner) {
                if (value instanceof UnmodifiableCommentedConfig there) {
                    gather(inner, there, path + key + ".", read, moves);
                }
            } else if (value != null && known instanceof ModConfigSpec.ValueSpec setting) {
                String now = String.valueOf(setting.getDefault()), is = String.valueOf(value);
                Former former = FORMER.get(path + key);
                if (!is.equals(now) && (is.equals(named(file.getComment(key)))
                        || former != null && read < former.version && is.equals(String.valueOf(former.was)))) {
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

    /** What a default was before this version of the settings. */
    private record Former(int version, Object was) {
    }
}
