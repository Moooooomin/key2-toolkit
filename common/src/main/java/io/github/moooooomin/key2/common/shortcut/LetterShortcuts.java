package io.github.moooooomin.key2.common.shortcut;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Letter key shortcuts in the style of the BlackBerry Launcher: each of the 26 letter keys
 * can have one action for a short press and one for a long press (52 in total).
 *
 * <p>Stored in this app's SharedPreferences. Sharing the same set between the launcher and
 * the toolkit (Speed key + letter) will be added later through a content provider.
 */
public final class LetterShortcuts {

    /** How the letter key was pressed. */
    public enum Press { SHORT, LONG }

    /** What a shortcut does. */
    public enum Type { APP, URL, DIAL, SMS }

    /** One assigned action. */
    public static final class Shortcut {
        public final Type type;
        /** Flattened component name, URL, or phone number depending on {@link #type}. */
        public final String value;
        /** Label shown in settings, e.g. the app name or contact name. */
        public final String label;

        public Shortcut(Type type, String value, String label) {
            this.type = type;
            this.value = value;
            this.label = label;
        }

        public static Shortcut forApp(ComponentName component, String label) {
            return new Shortcut(Type.APP, component.flattenToString(), label);
        }

        public Intent toIntent() {
            Intent intent;
            switch (type) {
                case APP:
                    ComponentName component = ComponentName.unflattenFromString(value);
                    intent = Intent.makeMainActivity(component);
                    break;
                case URL:
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse(value));
                    break;
                case DIAL:
                    intent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", value, null));
                    break;
                case SMS:
                default:
                    intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", value, null));
                    break;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            return intent;
        }

        String toJson() {
            try {
                return new JSONObject().put("type", type.name()).put("value", value).put("label", label).toString();
            } catch (JSONException e) {
                throw new IllegalStateException(e);
            }
        }

        public static Shortcut fromJson(String json) {
            try {
                JSONObject o = new JSONObject(json);
                return new Shortcut(Type.valueOf(o.getString("type")), o.getString("value"), o.optString("label"));
            } catch (JSONException | IllegalArgumentException e) {
                return null;
            }
        }
    }

    private static final String PREFS = "letter_shortcuts";
    private final SharedPreferences prefs;

    public LetterShortcuts(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Returns the letter a..z for a letter key, or 0 if {@code c} is not an ASCII letter. */
    public static char normalizeLetter(char c) {
        char lower = Character.toLowerCase(c);
        return (lower >= 'a' && lower <= 'z') ? lower : 0;
    }

    private static String key(char letter, Press press) {
        return (press == Press.SHORT ? "S_" : "L_") + String.valueOf(letter).toLowerCase(Locale.ROOT);
    }

    public Shortcut get(char letter, Press press) {
        char l = normalizeLetter(letter);
        if (l == 0) {
            return null;
        }
        String json = prefs.getString(key(l, press), null);
        return json == null ? null : Shortcut.fromJson(json);
    }

    public void set(char letter, Press press, Shortcut shortcut) {
        char l = normalizeLetter(letter);
        if (l == 0) {
            return;
        }
        prefs.edit().putString(key(l, press), shortcut.toJson()).apply();
    }

    public void remove(char letter, Press press) {
        char l = normalizeLetter(letter);
        if (l != 0) {
            prefs.edit().remove(key(l, press)).apply();
        }
    }

    /** Starts the shortcut. Returns false if nothing is assigned or the target is gone. */
    public boolean launch(Context context, char letter, Press press) {
        Shortcut shortcut = get(letter, press);
        if (shortcut == null) {
            return false;
        }
        try {
            context.startActivity(shortcut.toIntent());
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
