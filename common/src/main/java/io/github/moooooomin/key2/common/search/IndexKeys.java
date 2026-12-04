package io.github.moooooomin.key2.common.search;

/**
 * Index letter for the app drawer's fast scroller: ㄱ..ㅎ for Korean names (double consonants
 * folded into their single form), A..Z for Latin names, and "#" for everything else.
 * Pure Java so it can be unit-tested.
 */
public final class IndexKeys {

    private static final char SYLLABLE_FIRST = 0xAC00;
    private static final char SYLLABLE_LAST = 0xD7A3;
    private static final int SYLLABLES_PER_INITIAL = 21 * 28;
    /** Initial consonant (in syllable order) -> index letter, with ㄲㄸㅃㅆㅉ folded. */
    private static final String INITIAL_TO_KEY = "ㄱㄱㄴㄷㄷㄹㅁㅂㅂㅅㅅㅇㅈㅈㅊㅋㅌㅍㅎ";
    /** Order of the keys in the scroller. */
    public static final String ORDER = "ㄱㄴㄷㄹㅁㅂㅅㅇㅈㅊㅋㅌㅍㅎABCDEFGHIJKLMNOPQRSTUVWXYZ#";

    private IndexKeys() {
    }

    public static String of(String label) {
        if (label == null) {
            return "#";
        }
        String s = label.trim();
        if (s.isEmpty()) {
            return "#";
        }
        char c = s.charAt(0);
        if (c >= SYLLABLE_FIRST && c <= SYLLABLE_LAST) {
            return String.valueOf(INITIAL_TO_KEY.charAt((c - SYLLABLE_FIRST) / SYLLABLES_PER_INITIAL));
        }
        switch (c) {
            case 'ㄲ': return "ㄱ";
            case 'ㄸ': return "ㄷ";
            case 'ㅃ': return "ㅂ";
            case 'ㅆ': return "ㅅ";
            case 'ㅉ': return "ㅈ";
            default: break;
        }
        if (c >= 'ㄱ' && c <= 'ㅎ' && ORDER.indexOf(c) >= 0) {
            return String.valueOf(c);
        }
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
            return String.valueOf(Character.toUpperCase(c));
        }
        return "#";
    }

    /** Position of a key in {@link #ORDER} (for sorting keys); unknown keys go last. */
    public static int rank(String key) {
        int i = ORDER.indexOf(key);
        return i < 0 ? ORDER.length() : i;
    }
}
