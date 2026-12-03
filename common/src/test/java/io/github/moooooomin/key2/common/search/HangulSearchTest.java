package io.github.moooooomin.key2.common.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HangulSearchTest {

    @Test
    public void initialsOfHangulLabel() {
        assertEquals("ㅋㅋㅇㅌ", HangulSearch.initials("카카오톡"));
        assertEquals("ㄴㅇㅂ ㅈㄷ", HangulSearch.initials("네이버 지도"));
        assertEquals("youtube", HangulSearch.initials("YouTube"));
    }

    @Test
    public void prefixScoresBest() {
        assertEquals(0, HangulSearch.score("Chrome", "chr"));
        assertEquals(0, HangulSearch.score("카카오톡", "카카"));
    }

    @Test
    public void wordStartBeatsContains() {
        assertEquals(1, HangulSearch.score("Google Maps", "maps"));
        assertEquals(2, HangulSearch.score("Breezy Weather", "eath"));
    }

    @Test
    public void initialConsonantSearch() {
        assertEquals(3, HangulSearch.score("카카오톡", "ㅋㅋㅇ"));
        assertEquals(3, HangulSearch.score("네이버 지도", "ㄴㅇㅂㅈㄷ"));
        assertEquals(4, HangulSearch.score("네이버 지도", "ㅈㄷ"));
        assertTrue(HangulSearch.matches("한/영 표시", "ㅎㅇ"));
    }

    @Test
    public void noMatch() {
        assertEquals(HangulSearch.NO_MATCH, HangulSearch.score("Chrome", "xyz"));
        assertFalse(HangulSearch.matches("카카오톡", "ㄴㄴ"));
    }

    @Test
    public void emptyQueryMatchesEverything() {
        assertEquals(0, HangulSearch.score("Anything", ""));
        assertEquals(0, HangulSearch.score("Anything", "   "));
    }

    @Test
    public void initialsOnlyDetection() {
        assertTrue(HangulSearch.isInitialsOnly("ㅋㅋㅇ"));
        assertTrue(HangulSearch.isInitialsOnly("ㄴㅇ ㅂ"));
        assertFalse(HangulSearch.isInitialsOnly("카ㅋ"));
        assertFalse(HangulSearch.isInitialsOnly("abc"));
        assertFalse(HangulSearch.isInitialsOnly(""));
    }
}
