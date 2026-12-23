package io.github.moooooomin.key2toolkit.text;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import io.github.moooooomin.key2.common.Tr;

/** Text expansion snippets: trigger (e.g. ":웃음") -> replacement. ":날짜" and ":시간" are filled in live. */
public final class SnippetStore {

    private static final String PREFS = "snippets";
    private static final String KEY = "map";

    private SnippetStore() {
    }

    public static Map<String, String> defaults() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(Tr.t(":웃음"), "😄");
        m.put(Tr.t(":ㅋ"), "😂");
        m.put(Tr.t(":하트"), "❤️");
        m.put(Tr.t(":엄지"), "👍");
        m.put(Tr.t(":박수"), "👏");
        m.put(Tr.t(":울음"), "😢");
        m.put(Tr.t(":감사"), "🙏");
        m.put(Tr.t(":날짜"), Tr.t("(오늘 날짜)"));
        m.put(Tr.t(":시간"), Tr.t("(지금 시각)"));
        return m;
    }

    public static Map<String, String> all(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!p.contains(KEY)) return defaults();
        Map<String, String> m = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(p.getString(KEY, "{}"));
            for (Iterator<String> it = o.keys(); it.hasNext(); ) {
                String k = it.next();
                m.put(k, o.getString(k));
            }
        } catch (JSONException e) {
            return defaults();
        }
        return m;
    }

    public static void save(Context c, Map<String, String> map) {
        JSONObject o = new JSONObject();
        try {
            for (Map.Entry<String, String> e : map.entrySet()) o.put(e.getKey(), e.getValue());
        } catch (JSONException ignored) {
            // Strings only; can't fail.
        }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, o.toString()).apply();
    }

    /** The replacement for a trigger, or null. */
    public static String expand(Context c, String trigger) {
        if (Tr.t(":날짜").equals(trigger)) return date();
        if (Tr.t(":시간").equals(trigger)) return time();
        return all(c).get(trigger);
    }

    static String date() {
        return new SimpleDateFormat(Tr.t("yyyy년 M월 d일 EEEE"), Locale.getDefault()).format(new Date());
    }

    static String time() {
        return new SimpleDateFormat(Tr.isKorean() ? "a h:mm" : "h:mm a", Locale.getDefault()).format(new Date());
    }
}
