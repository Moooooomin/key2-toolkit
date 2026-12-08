package io.github.moooooomin.key2toolkit.shade;

import android.accessibilityservice.AccessibilityService;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.actions.GlobalActions;
import io.github.moooooomin.key2.common.Tr;

/**
 * Privacy shade (like BlackBerry's): darkens the whole screen except one band, so people beside you
 * can't read it. Touches go through the shade to the app; a small handle on the right edge moves the
 * band (drag) or closes the shade (double tap). Drawn as an accessibility overlay by whichever of
 * the toolkit's accessibility services is on, so it covers the keyboard and the status bar too.
 */
public final class PrivacyShade {

    public static final String OPACITY = "shade_opacity", BAND = "shade_band";
    /** On: while the shade is up, sliding on the keyboard (touch pad) moves the band and the pad does nothing else. */
    public static final String PAD = "shade_pad";
    /** The key pressed with the Speed key to show or hide the shade (0: no shortcut). */
    public static final String KEY = "shade_key";
    private static View shade, handle;
    private static float bandCenter = 0.45f;

    private PrivacyShade() {
    }

    public static boolean shown() {
        return shade != null && shade.isAttachedToWindow();
    }

    /** Shows or hides it; false when no toolkit accessibility service is on to draw it. */
    public static boolean toggle(Context context) {
        if (shown()) {
            hide();
            return true;
        }
        AccessibilityService host = GlobalActions.host();
        if (host == null) {
            Toast.makeText(context, Tr.t("프라이버시 셰이드: 툴킷의 접근성 서비스 하나를 켜 주세요"), Toast.LENGTH_LONG).show();
            return false;
        }
        show(host);
        return true;
    }

    public static void hide() {
        remove(shade);
        remove(handle);
        shade = handle = null;
        ShadeTile.requestUpdate();
        io.github.moooooomin.key2toolkit.touchpad.TouchpadService.shadeChanged();
    }

    /** The key pressed with the Speed key to show or hide the shade: Sym unless changed, 0 for none. */
    public static int shortcutKey(Context c) {
        return ToolkitPrefs.get(c).getInt(KEY, android.view.KeyEvent.KEYCODE_SYM);
    }

    /** "Speed + Sym", or "" when there is no shortcut. */
    public static String shortcutName(Context c) {
        int key = shortcutKey(c);
        if (key == 0) return "";
        String name;
        switch (key) {
            case android.view.KeyEvent.KEYCODE_SYM: name = "Sym"; break;
            case android.view.KeyEvent.KEYCODE_DEL: name = "Del"; break;
            case android.view.KeyEvent.KEYCODE_ENTER: name = "Enter"; break;
            default: name = ToolkitPrefs.keyName(key); break;
        }
        return "Speed + " + name;
    }

    /** Whether the touch pad moves the band while the shade is up (off by default). */
    public static boolean padMoves(Context c) {
        return ToolkitPrefs.get(c).getBoolean(PAD, false);
    }

    /** Moves the clear band by {@code fraction} of the screen height (down is positive). */
    public static void moveBand(float fraction) {
        if (shade == null) return;
        bandCenter = Math.max(0.05f, Math.min(0.95f, bandCenter + fraction));
        shade.invalidate();
        placeHandle();
    }

    /** Opacity of the dark part, 0.5..0.97. */
    public static float opacity(Context c) {
        return ToolkitPrefs.get(c).getFloat(OPACITY, 0.88f);
    }

    /** Height of the clear band, as a fraction of the screen (0.12..0.5). */
    public static float band(Context c) {
        return ToolkitPrefs.get(c).getFloat(BAND, 0.24f);
    }

    /** Settings changed: redraw if shown. */
    public static void refresh() {
        if (shade != null) shade.invalidate();
        if (handle != null) placeHandle();
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void show(AccessibilityService host) {
        WindowManager wm = host.getSystemService(WindowManager.class);
        shade = new ShadeView(host);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        try {
            wm.addView(shade, lp);
        } catch (RuntimeException e) {
            shade = null;
            return;
        }

        handle = new View(host);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xB3FFFFFF);
        pill.setCornerRadius(M3.dp(host, 6));
        handle.setBackground(pill);
        handle.setContentDescription(Tr.t("셰이드 띠 옮기기 · 두 번 눌러 닫기"));
        GestureDetector taps = new GestureDetector(host, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                hide();
                return true;
            }
        });
        float[] grab = new float[2];
        handle.setOnTouchListener((v, e) -> {
            taps.onTouchEvent(e);
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                grab[0] = e.getRawY();
                grab[1] = bandCenter;
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && shade != null) {
                float h = shade.getHeight();
                if (h > 0) {
                    bandCenter = Math.max(0.05f, Math.min(0.95f, grab[1] + (e.getRawY() - grab[0]) / h));
                    shade.invalidate();
                    placeHandle();
                }
            }
            return true;
        });
        WindowManager.LayoutParams hp = new WindowManager.LayoutParams(
                M3.dp(host, 14), M3.dp(host, 64),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        hp.gravity = Gravity.TOP | Gravity.END;
        try {
            wm.addView(handle, hp);
        } catch (RuntimeException e) {
            handle = null;
        }
        shade.post(() -> {
            // Runs once the shade is on the screen: the touch pad may take over moving the band now.
            placeHandle();
            io.github.moooooomin.key2toolkit.touchpad.TouchpadService.shadeChanged();
        });
        ShadeTile.requestUpdate();
    }

    private static void placeHandle() {
        if (handle == null || shade == null || !handle.isAttachedToWindow()) return;
        WindowManager.LayoutParams hp = (WindowManager.LayoutParams) handle.getLayoutParams();
        hp.y = Math.round(bandCenter * shade.getHeight() - hp.height / 2f);
        hp.x = M3.dp(handle.getContext(), 4);
        try {
            handle.getContext().getSystemService(WindowManager.class).updateViewLayout(handle, hp);
        } catch (RuntimeException ignored) {
            // gone
        }
    }

    private static void remove(View v) {
        if (v == null || !v.isAttachedToWindow()) return;
        try {
            v.getContext().getSystemService(WindowManager.class).removeView(v);
        } catch (RuntimeException ignored) {
            // already gone
        }
    }

    /** The dark screen with the clear band and soft edges. */
    private static final class ShadeView extends View {
        private final Paint dark = new Paint();
        private final Paint edge = new Paint();
        private final float soft;

        ShadeView(Context c) {
            super(c);
            soft = M3.dp(c, 28);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            int alpha = Math.round(255 * Math.max(0.5f, Math.min(0.97f, opacity(getContext()))));
            int color = alpha << 24;
            float band = h * Math.max(0.12f, Math.min(0.5f, band(getContext())));
            float top = Math.max(0f, bandCenter * h - band / 2f), bottom = Math.min(h, top + band);
            dark.setColor(color);
            canvas.drawRect(0, 0, w, Math.max(0f, top - soft), dark);
            canvas.drawRect(0, Math.min(h, bottom + soft), w, h, dark);
            edge.setShader(new LinearGradient(0, top - soft, 0, top, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRect(0, top - soft, w, top, edge);
            edge.setShader(new LinearGradient(0, bottom, 0, bottom + soft, color & 0x00FFFFFF, color, Shader.TileMode.CLAMP));
            canvas.drawRect(0, bottom, w, bottom + soft, edge);
        }
    }
}
