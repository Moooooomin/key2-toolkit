package io.github.moooooomin.key2.common.search;

import java.util.Locale;

/**
 * Matching for "type to search" on a physical keyboard.
 *
 * <p>Supports plain substring matching (case-insensitive) and Korean initial-consonant
 * (초성) matching, so typing "ㅋㅋㅇ" finds "카카오톡" and "ㄴㅇㅂ" finds "네이버".
 * Pure Java so it can be unit-tested on the JVM.
 */
public final class HangulSearch {

    private static final char SYLLABLE_FIRST = 0xAC00;
    private static final char SYLLABLE_LAST = 0xD7A3;
    private static final int SYLLABLES_PER_INITIAL = 21 * 28;

    /** The 19 initial consonants, in Unicode syllable order (compatibility jamo). */
    private static final char[] INITIALS = {
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
        'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    };

    /** No match. */
    public static final int NO_MATCH = -1;

    private HangulSearch() {
    }

    /** Lower-cases and trims; keeps Hangul as is. */
    public static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    /** Replaces every Hangul syllable with its initial consonant; other characters are lower-cased. */
    public static String initials(String s) {
        String text = normalize(s);
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= SYLLABLE_FIRST && c <= SYLLABLE_LAST) {
                out.append(INITIALS[(c - SYLLABLE_FIRST) / SYLLABLES_PER_INITIAL]);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** True when every character of {@code s} is a compatibility-jamo consonant (ㄱ..ㅎ) or a space. */
    public static boolean isInitialsOnly(String s) {
        String text = normalize(s);
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != ' ' && !(c >= 'ㄱ' && c <= 'ㅎ')) {
                return false;
            }
        }
        return true;
    }

    /**
     * Scores how well {@code label} matches {@code query}; lower is better.
     *
     * <ol start="0">
     *   <li>label starts with the query</li>
     *   <li>a word inside the label starts with the query</li>
     *   <li>label contains the query</li>
     *   <li>initial consonants start with the query (초성)</li>
     *   <li>initial consonants contain the query</li>
     * </ol>
     *
     * @return the score, or {@link #NO_MATCH}
     */
    public static int score(String label, String query) {
        String q = normalize(query);
        if (q.isEmpty()) {
            return 0;
        }
        String l = normalize(label);
        if (l.startsWith(q)) {
            return 0;
        }
        int index = l.indexOf(q);
        if (index > 0) {
            char before = l.charAt(index - 1);
            return (before == ' ' || before == '-' || before == '_' || before == '.') ? 1 : 2;
        }
        if (isInitialsOnly(q)) {
            String compactQuery = lettersOnly(q);
            String compactInitials = lettersOnly(initials(label));
            if (compactInitials.startsWith(compactQuery)) {
                return 3;
            }
            if (compactInitials.contains(compactQuery)) {
                return 4;
            }
        }
        return NO_MATCH;
    }

    /** Drops spaces and separators such as "/", "-", "." so "한/영 표시" compares as "한영표시". */
    private static String lettersOnly(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Convenience: true when {@link #score} finds any match. */
    public static boolean matches(String label, String query) {
        return score(label, query) != NO_MATCH;
    }
}
