package io.github.moooooomin.key2toolkit.lang;

import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;

import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * The Korean/English key: switches the keyboard app's language (its next enabled keyboard subtype,
 * e.g. BlackBerry keyboard 한국어 ↔ 알파벳). Android switches the subtype when the
 * secure setting "selected_input_method_subtype" changes, which needs WRITE_SECURE_SETTINGS
 * (granted once through Shizuku or adb).
 */
public final class LangSwitch {

    public static final int KEY_OFF = 0, KEY_SHIFT_SPACE = 1, KEY_SINGLE = 2;
    public static final String[] KEY_NAMES = {Tr.t("끔"), "Shift + Space", Tr.t("키 하나")};
    public static final String PERMISSION = "android.permission.WRITE_SECURE_SETTINGS";

    static final String KEY_MODE = "lang_key_mode";
    static final String KEY_CODE = "lang_key_code";
    private static final String SUBTYPE_SETTING = "selected_input_method_subtype";

    private LangSwitch() {
    }

    public static int mode(Context c) {
        return ToolkitPrefs.get(c).getInt(KEY_MODE, KEY_OFF);
    }

    public static void setMode(Context c, int mode) {
        ToolkitPrefs.get(c).edit().putInt(KEY_MODE, mode).apply();
    }

    /** The key used in {@link #KEY_SINGLE} mode (none until chosen). */
    public static int keyCode(Context c) {
        return ToolkitPrefs.get(c).getInt(KEY_CODE, KeyEvent.KEYCODE_UNKNOWN);
    }

    public static void setKeyCode(Context c, int code) {
        ToolkitPrefs.get(c).edit().putInt(KEY_CODE, code).apply();
    }

    public static boolean permitted(Context c) {
        return c.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED;
    }

    /** The keyboard app's language subtypes in the order Android lists them (at least two to switch). */
    public static List<InputMethodSubtype> languages(Context c) {
        List<InputMethodSubtype> out = new ArrayList<>();
        InputMethodManager imm = c.getSystemService(InputMethodManager.class);
        InputMethodInfo ime = currentIme(c, imm);
        if (ime == null) return out;
        for (InputMethodSubtype s : imm.getEnabledInputMethodSubtypeList(ime, true)) {
            if (!s.isAuxiliary() && "keyboard".equalsIgnoreCase(s.getMode())) out.add(s);
        }
        return out;
    }

    /** Switches to the next language and plays the chosen feedback; false if it can't (no permission, or only one language). */
    public static boolean toggle(Context c) {
        if (!permitted(c)) return false;
        List<InputMethodSubtype> langs = languages(c);
        if (langs.size() < 2) return false;
        InputMethodSubtype current = c.getSystemService(InputMethodManager.class).getCurrentInputMethodSubtype();
        int at = -1;
        for (int i = 0; i < langs.size(); i++) {
            if (current != null && langs.get(i).hashCode() == current.hashCode()) at = i;
        }
        InputMethodSubtype next = langs.get((at + 1) % langs.size());
        boolean ok;
        try {
            ok = Settings.Secure.putString(c.getContentResolver(), SUBTYPE_SETTING, String.valueOf(next.hashCode()));
        } catch (SecurityException e) {
            ok = false;
        }
        if (ok) {
            LangFeedback.play(c, isKorean(next));
        }
        return ok;
    }

    static boolean isKorean(InputMethodSubtype s) {
        String tag = s.getLanguageTag();
        String loc = s.getLocale();
        return (tag != null && tag.startsWith("ko")) || (loc != null && loc.startsWith("ko"));
    }

    /** "한국어 · 알파벳(QWERTY)" style list of the keyboard's languages. */
    public static String describe(Context c) {
        InputMethodManager imm = c.getSystemService(InputMethodManager.class);
        InputMethodInfo ime = currentIme(c, imm);
        StringBuilder b = new StringBuilder();
        for (InputMethodSubtype s : languages(c)) {
            if (b.length() > 0) b.append(" ↔ ");
            CharSequence name = ime == null ? s.getLocale() : s.getDisplayName(c, ime.getPackageName(), ime.getServiceInfo().applicationInfo);
            b.append(name);
        }
        return b.toString();
    }

    private static InputMethodInfo currentIme(Context c, InputMethodManager imm) {
        String id = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (id == null) return null;
        for (InputMethodInfo info : imm.getEnabledInputMethodList()) {
            if (id.equals(info.getId())) return info;
        }
        return null;
    }
}
