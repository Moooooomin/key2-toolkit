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

/** Text expansion snippets: trigger (e.g. ":웃음") -> replacement. ":날짜" and ":시간" are filled in live. */
public final class SnippetStore {

    private static final String PREFS = "snippets";
    private static final String KEY = "map";

    private SnippetStore() {
    }

    public static Map<String, String> defaults() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(":웃음", "😄");
        m.put(":ㅋ", "😂");
        m.put(":하트", "❤️");
        m.put(":엄지", "👍");
        m.put(":박수", "👏");
        m.put(":울음", "😢");
        m.put(":감사", "🙏");
        m.put(":날짜", "(오늘 날짜)");
        m.put(":시간", "(지금 시각)");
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
        if (":날짜".equals(trigger)) return new SimpleDateFormat("yyyy년 M월 d일 EEEE", Locale.KOREAN).format(new Date());
        if (":시간".equals(trigger)) return new SimpleDateFormat("a h:mm", Locale.KOREAN).format(new Date());
        return all(c).get(trigger);
    }
}
