package io.github.moooooomin.key2.common;

import android.content.Context;
import android.content.res.Resources;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Translation of the apps' Korean texts (gettext style: the Korean text is the key). On a phone set
 * to Korean the text is shown as written; otherwise the English line for it from
 * {@code assets/i18n/en.tsv} (Korean TAB English, one per line, {@code \n} for a line break), or the
 * Korean text when no translation exists yet.
 */
public final class Tr {

    private static final String TABLE = "i18n/en.tsv";
    private static volatile Map<String, String> english;
    private static volatile Boolean korean;

    private Tr() {
    }

    /** Loads the table now (Application.onCreate); otherwise it loads on first use. */
    public static void init(Context context) {
        load(context.getApplicationContext());
    }

    /** The text for the phone's language. */
    public static String t(String ko) {
        if (ko == null || isKorean()) return ko;
        Map<String, String> table = english;
        if (table == null) {
            Context app = currentApplication();
            if (app == null) return ko;
            table = load(app);
        }
        String en = table.get(ko);
        return en != null ? en : ko;
    }

    /** {@link #t} then {@link String#format} with the phone's locale ({@code %s}, {@code %d}, {@code %1$s} …). */
    public static String f(String ko, Object... args) {
        return String.format(Locale.getDefault(), t(ko), args);
    }

    /** True when the phone's first language is Korean (texts are shown as written). */
    public static boolean isKorean() {
        Boolean k = korean;
        if (k == null) {
            String forced = System.getProperty("key2.lang");   // unit tests run in Korean unless they say otherwise
            if (forced != null) return "ko".equals(forced);
            Locale l = Resources.getSystem().getConfiguration().getLocales().get(0);
            k = l != null && "ko".equals(l.getLanguage());
            korean = k;
        }
        return k;
    }

    /** The phone's language changed (called from onConfigurationChanged, or tests). */
    public static void reset() {
        korean = null;
    }

    /** For tests: use this table and language. */
    public static void setForTest(Map<String, String> table, boolean isKorean) {
        english = table;
        korean = isKorean;
    }

    private static synchronized Map<String, String> load(Context context) {
        if (english != null) return english;
        Map<String, String> m = new HashMap<>();
        try (InputStream in = context.getAssets().open(TABLE);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                m.put(unescape(line.substring(0, tab)), unescape(line.substring(tab + 1)));
            }
        } catch (Exception ignored) {
            // no table: Korean everywhere
        }
        english = m;
        return m;
    }

    private static String unescape(String s) {
        return s.indexOf('\\') < 0 ? s : s.replace("\\n", "\n").replace("\\t", "\t");
    }

    /** The application, for code that runs before anything handed us a Context (static texts). */
    private static Context currentApplication() {
        try {
            return (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
