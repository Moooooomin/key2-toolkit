package io.github.moooooomin.key2.common.shortcut;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Suggests letter keys for an app, the way people name apps when they type in English:
 * the first sound of the name ("유튜브" -> Y, "네이버" -> N, "카카오톡" -> K, "Chrome" -> C),
 * then the first letters of the other words. Pure Java so it can be unit-tested.
 */
public final class LetterSuggest {

    private static final char SYLLABLE_FIRST = 0xAC00;
    private static final char SYLLABLE_LAST = 0xD7A3;
    /** Romanized first letter of each initial consonant (ㅇ is silent: use the vowel instead). */
    private static final String INITIAL_LETTER = "ggnddrmbbssxjjcktph";
    /** First letter of each medial vowel's romanization: ㅏ ㅐ ㅑ ㅒ ㅓ ㅔ ㅕ ㅖ ㅗ ㅘ ㅙ ㅚ ㅛ ㅜ ㅝ ㅞ ㅟ ㅠ ㅡ ㅢ ㅣ. */
    private static final String VOWEL_LETTER = "aayyeeyyowwoyuwwwyeui";

    private LetterSuggest() {
    }

    /** Letter for one character, or 0 if it has none (digits, symbols). */
    static char letterOf(char c) {
        if (c >= SYLLABLE_FIRST && c <= SYLLABLE_LAST) {
            int index = c - SYLLABLE_FIRST;
            int initial = index / (21 * 28);
            char letter = INITIAL_LETTER.charAt(initial);
            if (letter == 'x') {   // ㅇ
                return VOWEL_LETTER.charAt((index % (21 * 28)) / 28);
            }
            return letter;
        }
        char lower = Character.toLowerCase(c);
        return lower >= 'a' && lower <= 'z' ? lower : 0;
    }

    /** Candidate letters for {@code label}, best first, without duplicates (lower-case a..z). */
    public static List<Character> forLabel(String label) {
        List<Character> out = new ArrayList<>();
        if (label == null) {
            return out;
        }
        String s = label.trim();
        boolean wordStart = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c) || c == '-' || c == '_' || c == '.' || c == '/') {
                wordStart = true;
                continue;
            }
            if (wordStart) {
                char letter = letterOf(c);
                if (letter != 0 && !out.contains(letter)) {
                    out.add(letter);
                }
                wordStart = false;
            }
        }
        // Then the remaining sounds of the name, in order.
        for (int i = 0; i < s.length(); i++) {
            char letter = letterOf(s.charAt(i));
            if (letter != 0 && !out.contains(letter)) {
                out.add(letter);
            }
        }
        return out;
    }

    /** Upper-case letter for display. */
    public static String display(char letter) {
        return String.valueOf(letter).toUpperCase(Locale.ROOT);
    }
}
