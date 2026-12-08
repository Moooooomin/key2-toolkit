package io.github.moooooomin.key2.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The English table (Korean TAB English) is well formed: one pair per line, same placeholders and edge spaces. */
public class EnglishTableTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("%(\\d+\\$)?[sd%]");

    @Test
    public void everyLineIsAGoodPair() throws Exception {
        File table = new File("src/main/assets/i18n/en.tsv");
        assertTrue("table missing: " + table.getAbsolutePath(), table.exists());
        List<String> lines = Files.readAllLines(table.toPath(), StandardCharsets.UTF_8);
        Set<String> keys = new HashSet<>();
        int pairs = 0;
        for (String line : lines) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            int tab = line.indexOf('\t');
            assertTrue("no tab: " + line, tab > 0);
            String ko = line.substring(0, tab), en = line.substring(tab + 1);
            assertTrue("duplicate: " + ko, keys.add(ko));
            assertFalse("Korean left in English: " + line, en.matches(".*[\\uac00-\\ud7a3].*") && !en.contains("ㅋㅋㅇ"));
            assertEquals("placeholders differ: " + line, placeholders(ko), placeholders(en));
            if (!en.isEmpty()) {
                // English keeps the Korean edge spaces (it may add its own where Korean attaches directly).
                assertTrue("leading spaces lost: " + line, leading(en) >= leading(ko));
                assertTrue("trailing space lost: " + line, !ko.endsWith(" ") || en.endsWith(" "));
            }
            pairs++;
        }
        assertTrue("too few pairs: " + pairs, pairs > 800);
    }

    private static String placeholders(String s) {
        StringBuilder b = new StringBuilder();
        Matcher m = PLACEHOLDER.matcher(s);
        while (m.find()) b.append(m.group()).append(' ');
        return b.toString();
    }

    private static int leading(String s) {
        int n = 0;
        while (n < s.length() && s.charAt(n) == ' ') n++;
        return n;
    }
}
