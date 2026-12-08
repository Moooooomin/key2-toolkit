package io.github.moooooomin.key2toolkit.lang;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * What you feel and hear when the Korean/English key switches the language: a vibration (strength
 * and pattern) and a sound (a click, a beep, or a notification sound you pick). "언어마다 다르게"
 * makes Korean and English easy to tell apart without looking: one buzz or a higher beep for
 * Korean, two buzzes or a lower beep for English.
 */
public final class LangFeedback {

    public static final String[] STRENGTHS = {Tr.t("끔"), Tr.t("약하게"), Tr.t("보통"), Tr.t("강하게")};
    public static final String[] PATTERNS = {Tr.t("짧게"), Tr.t("두 번"), Tr.t("언어마다 다르게")};
    public static final String[] SOUNDS = {Tr.t("끔"), Tr.t("딸깍"), Tr.t("삑"), Tr.t("언어마다 다른 삑"), Tr.t("알림음")};
    public static final int SOUND_OFF = 0, SOUND_CLICK = 1, SOUND_BEEP = 2, SOUND_BEEP_BY_LANG = 3, SOUND_PICKED = 4;

    static final String STRENGTH = "lang_vibe_strength";
    static final String PATTERN = "lang_vibe_pattern";
    static final String SOUND = "lang_sound";
    static final String SOUND_URI = "lang_sound_uri";

    private static ToneGenerator tones;

    private LangFeedback() {
    }

    public static int strength(Context c) {
        return ToolkitPrefs.get(c).getInt(STRENGTH, 1);
    }

    public static int pattern(Context c) {
        return ToolkitPrefs.get(c).getInt(PATTERN, 2);
    }

    public static int sound(Context c) {
        return ToolkitPrefs.get(c).getInt(SOUND, SOUND_OFF);
    }

    public static Uri soundUri(Context c) {
        String s = ToolkitPrefs.get(c).getString(SOUND_URI, null);
        return s == null ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) : Uri.parse(s);
    }

    static void put(Context c, String key, int value) {
        ToolkitPrefs.get(c).edit().putInt(key, value).apply();
    }

    static void putUri(Context c, Uri uri) {
        ToolkitPrefs.get(c).edit().putString(SOUND_URI, uri == null ? null : uri.toString()).apply();
    }

    /** Plays the chosen feedback for switching to Korean ({@code korean}) or to another language. */
    public static void play(Context c, boolean korean) {
        vibrate(c, korean);
        sound(c, korean);
    }

    private static void vibrate(Context c, boolean korean) {
        int strength = strength(c);
        if (strength == 0) return;
        Vibrator v = android.os.Build.VERSION.SDK_INT >= 31
                ? c.getSystemService(VibratorManager.class).getDefaultVibrator()
                : c.getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        int amp = strength == 1 ? 70 : strength == 2 ? 150 : 255;
        long ms = strength == 1 ? 18 : strength == 2 ? 28 : 40;
        boolean twice = pattern(c) == 1 || (pattern(c) == 2 && !korean);
        VibrationEffect effect;
        if (!v.hasAmplitudeControl()) {
            ms = ms * (strength + 1) / 2;   // no strength control: longer is stronger
            effect = twice ? VibrationEffect.createWaveform(new long[] {0, ms, 70, ms}, -1)
                    : VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE);
        } else {
            effect = twice ? VibrationEffect.createWaveform(new long[] {0, ms, 70, ms}, new int[] {0, amp, 0, amp}, -1)
                    : VibrationEffect.createOneShot(ms, amp);
        }
        v.vibrate(effect, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());
    }

    private static void sound(Context c, boolean korean) {
        switch (sound(c)) {
            case SOUND_CLICK:
                AudioManager am = c.getSystemService(AudioManager.class);
                am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 1f);
                break;
            case SOUND_BEEP:
                tone(ToneGenerator.TONE_PROP_BEEP, 80);
                break;
            case SOUND_BEEP_BY_LANG:
                tone(korean ? ToneGenerator.TONE_DTMF_9 : ToneGenerator.TONE_DTMF_1, 90);
                break;
            case SOUND_PICKED:
                Ringtone r = RingtoneManager.getRingtone(c, soundUri(c));
                if (r != null) {
                    r.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                    r.play();
                }
                break;
            default:
                break;
        }
    }

    private static synchronized void tone(int tone, int ms) {
        try {
            if (tones == null) tones = new ToneGenerator(AudioManager.STREAM_SYSTEM, 70);
            tones.startTone(tone, ms);
        } catch (RuntimeException e) {
            tones = null;   // audio busy; try again next time
        }
    }
}
