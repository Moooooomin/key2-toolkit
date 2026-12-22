package io.github.moooooomin.key2toolkit.text;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** The quick check that keeps text expansion from asking the app for its text on every key. */
public class TextExpandTest {

    private static boolean may(CharSequence... text) {
        return TextExpandService.mayExpand(Arrays.asList(text));
    }

    @Test
    public void triggersGoOn() {
        assertTrue(may(":웃음 "));
        assertTrue(may("안녕 :웃음 "));
        assertTrue(may("첫 줄\n;sig 뒤의 글"));
    }

    @Test
    public void plainTypingStops() {
        assertFalse(may("안녕하세요 반갑습니다 "));
        assertFalse(may(":웃음"));          // no space yet
        assertFalse(may("시간 12:30 에"));   // ':' inside a word
        assertFalse(may(":웃음\n"));        // a new line doesn't expand
    }

    @Test
    public void withoutTextTheFieldIsAsked() {
        assertTrue(TextExpandService.mayExpand(Collections.emptyList()));
        assertTrue(may(""));
        assertTrue(may((CharSequence) null));
    }
}
