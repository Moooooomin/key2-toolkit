package io.github.moooooomin.key2toolkit.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Filling in {커서}, {클립보드}, {날짜} and {시간}. */
public class TextTokensTest {

    private static TextTokens fill(String snippet) {
        return TextTokens.fill(snippet, "DATE", "TIME");
    }

    @Test
    public void plainTextIsLeftAlone() {
        TextTokens t = fill("값은 {x}와 {} {커서");
        assertEquals("값은 {x}와 {} {커서", t.text);
        assertEquals(t.text.length(), t.caret);
        assertEquals(-1, t.paste);
    }

    @Test
    public void datesAndCaret() {
        TextTokens t = fill("{날짜} {TIME}: {커서} 끝{cursor}");
        assertEquals("DATE TIME:  끝", t.text);
        assertEquals("DATE TIME: ".length(), t.caret);
        assertEquals(t.caret, t.caretAfter(0));
    }

    @Test
    public void caretMovesWithWhatIsPastedBeforeIt() {
        TextTokens after = fill("[{클립보드}] {커서}!");
        assertEquals("[] !", after.text);
        assertEquals(1, after.paste);
        assertEquals(3 + 5, after.caretAfter(5));
        assertEquals(1, fill("[{cursor}] {clipboard}").caretAfter(5));   // before it: stays
        TextTokens end = fill("보기: {클립보드}");
        assertEquals(end.text.length() + 5, end.caretAfter(5));
    }
}
