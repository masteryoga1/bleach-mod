package io.github.masteryoga1.bleach.guide;

import com.mojang.serialization.Codec;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What the guide remembers of a player: things done that nothing else saves, such as having opened a gate, and what chat has
 * told it already. Saved once it holds anything; kept through death; never sent.
 */
public record GuideRecord(Set<String> marks) {
    public static final GuideRecord NONE = new GuideRecord(Set.of());
    public static final Codec<GuideRecord> CODEC = Codec.STRING.listOf()
            .xmap(marks -> new GuideRecord(new LinkedHashSet<>(marks)), record -> List.copyOf(record.marks()));
    /** Told, once, how to open the guide. */
    static final String WELCOMED = "welcomed";
    /** Looked at by the guide where chat is to be quiet, and so not welcomed yet. */
    static final String QUIET = "quiet";
    /** Told, once, of the page of fun things. */
    static final String FUN = "fun";
    /** Opened a Senkaimon or a Garganta of its own. */
    public static final String GATE = "gate";
    /** Talked with Kisuke Urahara. */
    public static final String SHOP = "shop";

    public GuideRecord {
        marks = Set.copyOf(marks);
    }

    public boolean has(String mark) {
        return marks.contains(mark);
    }

    /** This record with that mark on it too. */
    public GuideRecord with(String mark) {
        if (has(mark)) {
            return this;
        }
        Set<String> more = new LinkedHashSet<>(marks);
        more.add(mark);
        return new GuideRecord(more);
    }
}
