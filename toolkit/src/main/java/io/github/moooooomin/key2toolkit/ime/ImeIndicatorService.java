package io.github.moooooomin.key2toolkit.ime;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityWindowInfo;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;

import io.github.moooooomin.key2toolkit.MainActivity;

import java.util.List;
import java.util.Locale;
import io.github.moooooomin.key2.common.Tr;

/**
 * Shows the current input language (KR / EN) as a status bar notification icon,
 * only while an input method (keyboard) window is on screen.
 *
 * Keyboard visibility: accessibility window list (TYPE_INPUT_METHOD).
 * Language: InputMethodManager current subtype, refreshed when the system
 * setting "selected_input_method_subtype" changes (e.g. Shift+Space switch).
 */
public class ImeIndicatorService extends AccessibilityService {

    static final String CHANNEL_ID = "ime_indicator";
    private static final int NOTIFICATION_ID = 1;
    private static final String SUBTYPE_SETTING = "selected_input_method_subtype";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refreshRunnable = this::refresh;

    private NotificationManager notificationManager;
    private InputMethodManager inputMethodManager;
    private ContentObserver settingsObserver;

    /** Language currently shown in the status bar, or null when hidden. */
    private String shownLanguage;

    @Override
    protected void onServiceConnected() {
        io.github.moooooomin.key2toolkit.actions.GlobalActions.register(this);
        notificationManager = getSystemService(NotificationManager.class);
        inputMethodManager = getSystemService(InputMethodManager.class);
        createChannel();

        settingsObserver = new ContentObserver(handler) {
            @Override
            public void onChange(boolean selfChange) {
                scheduleRefresh(30);
            }
        };
        ContentResolver resolver = getContentResolver();
        resolver.registerContentObserver(Settings.Secure.getUriFor(SUBTYPE_SETTING), false, settingsObserver);
        resolver.registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, settingsObserver);

        scheduleRefresh(0);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        scheduleRefresh(60);
    }

    @Override
    public void onInterrupt() {
        // Nothing to interrupt.
    }

    @Override
    public boolean onUnbind(Intent intent) {
        keyboardShown = null;
        io.github.moooooomin.key2toolkit.actions.GlobalActions.unregister(this);
        hide();
        if (settingsObserver != null) {
            getContentResolver().unregisterContentObserver(settingsObserver);
            settingsObserver = null;
        }
        handler.removeCallbacks(refreshRunnable);
        return super.onUnbind(intent);
    }

    private void createChannel() {
        // DEFAULT importance so the icon is shown in the status bar even when
        // "hide silent notifications in status bar" is on; sound and vibration are off.
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, Tr.t("입력 언어 표시"), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(Tr.t("키보드가 열려 있을 때 상단바에 KR/EN을 표시합니다"));
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.enableLights(false);
        channel.setShowBadge(false);
        notificationManager.createNotificationChannel(channel);
    }

    private void scheduleRefresh(long delayMs) {
        handler.removeCallbacks(refreshRunnable);
        handler.postDelayed(refreshRunnable, delayMs);
    }

    private void refresh() {
        if (!isKeyboardWindowVisible()) {
            hide();
            return;
        }
        String language = currentLanguage();
        if (!language.equals(shownLanguage)) {
            show(language);
        }
    }

    /**
     * Whether a keyboard window is on screen, as this service last saw it; null when the service
     * isn't running. The Korean/English key uses it to act only while typing.
     */
    public static volatile Boolean keyboardShown;

    private boolean isKeyboardWindowVisible() {
        boolean shown = false;
        try {
            List<AccessibilityWindowInfo> windows = getWindows();
            for (AccessibilityWindowInfo window : windows) {
                if (window.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                    shown = true;
                    break;
                }
            }
        } catch (RuntimeException ignored) {
            // Window list unavailable; treat as hidden.
        }
        keyboardShown = shown;
        return shown;
    }

    private String currentLanguage() {
        InputMethodSubtype subtype = null;
        try {
            subtype = inputMethodManager.getCurrentInputMethodSubtype();
        } catch (RuntimeException ignored) {
            // Fall back to the settings value below.
        }
        if (subtype == null) {
            subtype = subtypeFromSettings();
        }
        return labelFor(subtype);
    }

    /** Looks up the selected subtype of the default IME by its hash code. */
    private InputMethodSubtype subtypeFromSettings() {
        try {
            ContentResolver resolver = getContentResolver();
            String hashText = Settings.Secure.getString(resolver, SUBTYPE_SETTING);
            String imeId = Settings.Secure.getString(resolver, Settings.Secure.DEFAULT_INPUT_METHOD);
            if (hashText == null || imeId == null) {
                return null;
            }
            int hash = Integer.parseInt(hashText.trim());
            for (InputMethodInfo info : inputMethodManager.getEnabledInputMethodList()) {
                if (!info.getId().equals(imeId)) {
                    continue;
                }
                for (InputMethodSubtype subtype : inputMethodManager.getEnabledInputMethodSubtypeList(info, true)) {
                    if (subtype.hashCode() == hash) {
                        return subtype;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Setting not readable or not a number.
        }
        return null;
    }

    /** "ko" -> KR; English / alphabet-only ("zz") / unknown -> EN; others -> 2-letter code. */
    static String labelFor(InputMethodSubtype subtype) {
        if (subtype == null) {
            return "EN";
        }
        String tag = subtype.getLanguageTag();
        if (tag == null || tag.isEmpty()) {
            tag = subtype.getLocale();
        }
        if (tag == null) {
            tag = "";
        }
        tag = tag.toLowerCase(Locale.ROOT);
        if (tag.startsWith("ko")) {
            return "KR";
        }
        if (tag.isEmpty() || tag.startsWith("en") || tag.startsWith("zz")) {
            return "EN";
        }
        return tag.substring(0, Math.min(2, tag.length())).toUpperCase(Locale.ROOT);
    }

    private void show(String language) {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent openApp = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, openApp, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String title;
        if ("KR".equals(language)) {
            title = Tr.t("한국어 입력 중");
        } else if ("EN".equals(language)) {
            title = Tr.t("영어 입력 중");
        } else {
            title = language + Tr.t(" 입력 중");
        }

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(textIcon(language))
                .setContentTitle(title)
                .setContentText(Tr.t("키보드가 닫히면 사라집니다"))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setLocalOnly(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(contentIntent)
                .build();
        notificationManager.notify(NOTIFICATION_ID, notification);
        shownLanguage = language;
    }

    private void hide() {
        if (shownLanguage != null && notificationManager != null) {
            notificationManager.cancel(NOTIFICATION_ID);
        }
        shownLanguage = null;
    }

    /** White text on transparent; the status bar uses it as an alpha mask. */
    static Icon textIcon(String text) {
        int size = 96;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);

        paint.setTextSize(size);
        float width = paint.measureText(text);
        float textSize = size * (size * 0.98f) / width;
        textSize = Math.min(textSize, size * 0.80f);
        paint.setTextSize(textSize);

        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = size / 2f - (metrics.ascent + metrics.descent) / 2f;
        canvas.drawText(text, size / 2f, baseline, paint);
        return Icon.createWithBitmap(bitmap);
    }
}
