package io.github.moooooomin.key2.common.shortcut;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LetterSuggestTest {

    @Test
    public void firstSoundOfKoreanNames() {
        assertEquals('y', (char) LetterSuggest.forLabel("유튜브").get(0));
        assertEquals('n', (char) LetterSuggest.forLabel("네이버").get(0));
        assertEquals('k', (char) LetterSuggest.forLabel("카카오톡").get(0));
        assertEquals('j', (char) LetterSuggest.forLabel("지도").get(0));
        assertEquals('a', (char) LetterSuggest.forLabel("알람").get(0));
        assertEquals('h', (char) LetterSuggest.forLabel("후후").get(0));
    }

    @Test
    public void latinNamesAndOtherWords() {
        assertEquals('c', (char) LetterSuggest.forLabel("Chrome").get(0));
        // "YouTube Music": Y first, then M (start of the second word).
        assertEquals('y', (char) LetterSuggest.forLabel("YouTube Music").get(0));
        assertEquals('m', (char) LetterSuggest.forLabel("YouTube Music").get(1));
    }

    @Test
    public void noDuplicates() {
        assertEquals(3, LetterSuggest.forLabel("aab b c").size());
    }
}
