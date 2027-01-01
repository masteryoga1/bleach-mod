package io.github.masteryoga1.bleach.zanpakuto;

import java.text.Normalizer;
import javax.annotation.Nullable;

/**
 * What a player may call a sword. Everybody near reads it, in chat, on the screen and on the item, so only letters, digits
 * and a few signs of any language are let through: none that colours, hides, turns round or piles up what stands by it.
 */
public final class SwordNames {
    /** The most signs a name has. */
    public static final int LONGEST = 22;
    private static final String SIGNS = " '-.,!?&:~";
    /** Letters and marks that are drawn as nothing at all: a name of them would look empty. */
    private static final String UNSEEN = "\u034F\u115F\u1160\u17B4\u17B5\u180B\u180C\u180D\u180F\u3164\uFFA0";
    /** Marks that stand over or under one letter, as some languages need: no more, or they climb out of their line. */
    private static final int MARKS = 2;

    private SwordNames() {
    }

    /** What is left of this that may be shown, or the other if that is nothing. */
    public static String clean(@Nullable String typed, String otherwise) {
        // No longer than this is ever looked at, whatever was sent.
        String whole = typed == null ? "" : typed.substring(0, Math.min(typed.length(), 8 * LONGEST));
        StringBuilder kept = new StringBuilder();
        boolean said = false;
        int marks = 0;
        for (char sign : Normalizer.normalize(whole, Normalizer.Form.NFC).toCharArray()) {
            if (kept.length() >= LONGEST) {
                break;
            }
            boolean letter = Character.isLetterOrDigit(sign) && UNSEEN.indexOf(sign) < 0;
            if (isMark(sign)) {
                if (marks >= 0 && ++marks <= MARKS) {
                    kept.append(sign);
                }
            } else if (letter || SIGNS.indexOf(sign) >= 0 && (sign != ' ' || !kept.isEmpty() && kept.charAt(kept.length() - 1) != ' ')) {
                kept.append(sign);
                marks = letter ? 0 : -1;
                said |= letter;
            }
        }
        return said ? kept.toString().strip() : otherwise;
    }

    private static boolean isMark(char sign) {
        int type = Character.getType(sign);
        return (type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK) && UNSEEN.indexOf(sign) < 0
                && (sign < '\uFE00' || sign > '\uFE0F');
    }

    /** Whether this sign may be typed at all: what the page's boxes let in. */
    public static boolean may(char sign) {
        return isMark(sign) || SIGNS.indexOf(sign) >= 0 || Character.isLetterOrDigit(sign) && UNSEEN.indexOf(sign) < 0;
    }
}
