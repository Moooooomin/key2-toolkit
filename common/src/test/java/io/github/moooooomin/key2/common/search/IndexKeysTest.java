package io.github.moooooomin.key2.common.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class IndexKeysTest {

    @Test
    public void koreanUsesInitialConsonantWithDoublesFolded() {
        assertEquals("ㄴ", IndexKeys.of("네이버"));
        assertEquals("ㅋ", IndexKeys.of("카카오톡"));
        assertEquals("ㄱ", IndexKeys.of("꿀벌"));
        assertEquals("ㅅ", IndexKeys.of("쓱"));
        assertEquals("ㅎ", IndexKeys.of("한/영 표시"));
    }

    @Test
    public void latinAndOthers() {
        assertEquals("Y", IndexKeys.of("YouTube"));
        assertEquals("G", IndexKeys.of("gmail"));
        assertEquals("#", IndexKeys.of("1Password"));
        assertEquals("#", IndexKeys.of(""));
    }

    @Test
    public void koreanBeforeLatinBeforeOthers() {
        assertTrue(IndexKeys.rank("ㅎ") < IndexKeys.rank("A"));
        assertTrue(IndexKeys.rank("Z") < IndexKeys.rank("#"));
    }
}
