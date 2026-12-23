package io.github.moooooomin.key2launcher.onboarding;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.View;
import android.widget.FrameLayout;

import io.github.moooooomin.key2launcher.R;
import io.github.moooooomin.key2launcher.weather.WeatherSceneView;
import io.github.moooooomin.key2launcher.weather.WeatherState;
import io.github.moooooomin.key2.common.Tr;

/**
 * The project's KEY2 illustration with a short looping demo on its screen and keyboard: keys light
 * up as they are pressed, the screen reacts, a finger shows the gestures. On the weather page the
 * launcher's real weather renderer runs inside the device screen.
 */
final class DeviceDemoView extends FrameLayout {

    static final int PAGE_SEARCH = 0, PAGE_ANSWERS = 1, PAGE_SHORTCUT = 2, PAGE_GESTURES = 3, PAGE_ARRANGE = 4, PAGE_EDIT = 5,
            PAGE_PANEL = 6, PAGE_WEATHER = 7, PAGE_FORECAST = 8, PAGE_WIDGETS = 9, PAGE_START = 10;

    // Geometry of the illustration (key2-illustration.js) at its full size of 966 x 2000.
    private static final float IMG_W = 966f, IMG_H = 2000f;
    private static final RectF SCREEN = new RectF(58, 115, 906, 1377);
    private static final float[] ROW_Y = {1502, 1605, 1707, 1810};
    private static final float KEY_X0 = 30, KEY_PITCH = 90.2f, KEY_W = 87, KEY_H = 83;
    private static final float U = 848f / 411f;   // one dp of the phone screen, in illustration units
    private static final int[] APP_COLORS = {0xFF03C75A, 0xFF1EC800, 0xFFEA4335, 0xFF1E88E5, 0xFFFBBC04,
            0xFFFF0000, 0xFF3A8DDE, 0xFFF9AB00, 0xFF2D6BFF, 0xFF00A3A3};
    private static final String[] APP_GLYPHS = {"N", Tr.t("지"), "M", "3", "✿", "▶", "☀", "K", "w", "L"};

    private final Bitmap device;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sky = new Paint();
    private final RectF r = new RectF();
    private final Rect dst = new Rect();
    private final WeatherSceneView weather;
    private float scale = 1f, offX, offY;
    private int page;
    private long startMs = SystemClock.uptimeMillis();
    private boolean shown;
    private int weatherStep;
    /** The keys lit in this frame: {x, y, amount, ring}. */
    private final java.util.ArrayList<float[]> pressed = new java.util.ArrayList<>();
    private final SparseArray<Drawable> icons = new SparseArray<>();

    DeviceDemoView(Context context) {
        super(context);
        setWillNotDraw(false);
        device = BitmapFactory.decodeResource(getResources(), R.drawable.key2_device);
        sky.setShader(new LinearGradient(0, SCREEN.top, 0, SCREEN.bottom, 0xFF3E7DD8, 0xFFA4CDF2, Shader.TileMode.CLAMP));
        text.setTextAlign(Paint.Align.CENTER);
        weather = new WeatherSceneView(context);
        weather.setMode(WeatherSceneView.MODE_SKY);
        weather.setQuality(0.5f);
        weather.setVisibility(GONE);
        addView(weather);
    }

    void setPage(int page) {
        this.page = page;
        startMs = SystemClock.uptimeMillis();
        weatherStep = -1;
        weather.setVisibility(page == PAGE_WEATHER ? VISIBLE : GONE);
        invalidate();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        shown = isVisible;
        if (isVisible) invalidate();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int w = right - left, h = bottom - top;
        scale = Math.min(w / IMG_W, h / IMG_H);
        offX = (w - IMG_W * scale) / 2f;
        offY = (h - IMG_H * scale) / 2f;
        weather.layout(Math.round(offX + SCREEN.left * scale), Math.round(offY + SCREEN.top * scale),
                Math.round(offX + SCREEN.right * scale), Math.round(offY + SCREEN.bottom * scale));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        weather.measure(MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(SCREEN.width() * scale)), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(SCREEN.height() * scale)), MeasureSpec.EXACTLY));
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        float t = (SystemClock.uptimeMillis() - startMs) / 1000f;
        canvas.save();
        canvas.translate(offX, offY);
        canvas.scale(scale, scale);
        dst.set(0, 0, (int) IMG_W, (int) IMG_H);
        canvas.drawBitmap(device, null, dst, bitmapPaint);
        canvas.save();
        canvas.clipRect(SCREEN);
        switch (page) {
            case PAGE_SEARCH: searchDemo(canvas, (t % 5.2f) / 5.2f); break;
            case PAGE_ANSWERS: answersDemo(canvas, (t % 8f) / 8f); break;
            case PAGE_SHORTCUT: shortcutDemo(canvas, (t % 4.6f) / 4.6f); break;
            case PAGE_GESTURES: gestureDemo(canvas, (t % 5.6f) / 5.6f); break;
            case PAGE_ARRANGE: arrangeDemo(canvas, (t % 5.4f) / 5.4f); break;
            case PAGE_EDIT: editDemo(canvas, (t % 7.5f) / 7.5f); break;
            case PAGE_PANEL: panelDemo(canvas, (t % 9f) / 9f); break;
            case PAGE_FORECAST: forecastDemo(canvas, (t % 6f) / 6f); break;
            case PAGE_WIDGETS: widgetsDemo(canvas, (t % 9f) / 9f); break;
            case PAGE_WEATHER: break;
            default: home(canvas, t, true, -1, 1f); break;
        }
        canvas.restore();
        for (float[] k : pressed) drawKey(canvas, k[0], k[1], k[2], k[3]);   // the keyboard is outside the screen's clip
        pressed.clear();
        canvas.restore();
        super.dispatchDraw(canvas);
        if (page == PAGE_WEATHER) {
            cycleWeather(t);
            canvas.save();
            canvas.translate(offX, offY);
            canvas.scale(scale, scale);
            canvas.clipRect(SCREEN);
            home(canvas, t, false, -1, 1f);
            canvas.restore();
        }
        if (shown) {
            postInvalidateOnAnimation();
        }
    }

    // ----- demos (t runs 0..1 and loops) -----

    /** Type Y-O-U on the keyboard: the drawer opens with the results, Enter opens YouTube. */
    private void searchDemo(Canvas c, float t) {
        home(c, t * 5.2f, true, -1, 1f);
        float open = ease(seg(t, 0.17f, 0.26f)) * (1f - ease(seg(t, 0.92f, 1f)));
        String q = t > 0.54f ? "you" : t > 0.37f ? "yo" : t > 0.2f ? "y" : "";
        if (open > 0f) {
            drawer(c, 1f - open, q, q.isEmpty() ? null : new String[] {"YouTube", "YouTube Music"});
        }
        launchOverlay(c, seg(t, 0.78f, 0.86f) * (1f - seg(t, 0.9f, 0.95f)), SCREEN.left + u(60), SCREEN.top + u(150), 0xFFFF0000, "▶");
        key(0, 5, bump(t, 0.15f, 0.25f), -1);
        key(0, 8, bump(t, 0.32f, 0.42f), -1);
        key(0, 6, bump(t, 0.49f, 0.59f), -1);
        key(2, 9, bump(t, 0.68f, 0.78f), -1);   // Enter
    }

    /** The drawer's search as a calculator (12*3, Enter copies it), then finding a settings page. */
    private void answersDemo(Canvas c, float t) {
        home(c, t * 8f, true, -1, 1f);
        float open = ease(seg(t, 0.05f, 0.11f)) * (1f - ease(seg(t, 0.94f, 1f)));
        boolean sum = t < 0.5f;
        String q = sum ? typed("12*3", seg(t, 0.1f, 0.26f)) : typed(Tr.t("와이파이"), seg(t, 0.56f, 0.72f));
        if (open > 0f) {
            drawer(c, 1f - open, q, new String[0]);
            float y = SCREEN.top + u(30) + (1f - open) * (SCREEN.height() - u(30)) + u(86);
            String web = Tr.t("웹에서 '") + q + Tr.t("' 검색");
            if (sum && t > 0.26f) {
                answer(c, y, io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, "= 36", Tr.t("Enter: 결과 복사"), true);
                answer(c, y + u(64), io.github.moooooomin.key2.common.R.drawable.ic_m3_language, web, null, false);
            } else if (!sum && t > 0.72f) {
                answer(c, y, io.github.moooooomin.key2.common.R.drawable.ic_m3_settings, "Wi-Fi", Tr.t("설정"), true);
                answer(c, y + u(64), io.github.moooooomin.key2.common.R.drawable.ic_m3_language, web, null, false);
            }
            if (t > 0.38f && t < 0.5f) chip(c, Tr.t("복사했습니다"), SCREEN.centerX(), SCREEN.bottom - u(60));
        }
        // 1, 2, * and 3 are Alt + W, E, A, R.
        key(2, 0, t > 0.09f && t < 0.27f ? 0.8f : 0f, -1);
        key(0, 1, bump(t, 0.1f, 0.14f), -1);
        key(0, 2, bump(t, 0.14f, 0.18f), -1);
        key(1, 0, bump(t, 0.18f, 0.22f), -1);
        key(0, 3, bump(t, 0.22f, 0.26f), -1);
        key(2, 9, bump(t, 0.34f, 0.42f), -1);   // Enter
        if (t > 0.56f && t < 0.72f) key((int) (t * 90) % 3, 1 + (int) (t * 83) % 8, 0.8f, -1);
    }

    private static String typed(String s, float k) {
        return s.substring(0, Math.min(s.length(), (int) (k * (s.length() + 0.99f))));
    }

    /** A row of the drawer's search that is not an app. */
    private void answer(Canvas c, float y, int icon, String title, String detail, boolean first) {
        p.setColor(first ? 0xFF3B4858 : 0xFF2A2D33);
        r.set(SCREEN.left + u(12), y, SCREEN.right - u(12), y + u(56));
        c.drawRoundRect(r, u(16), u(16), p);
        icon(c, icon, r.left + u(28), r.centerY(), u(22), 0xFFA0CAFD);
        label(c, title, r.left + u(54), r.centerY() + (detail == null ? u(5) : -u(3)), u(16), 0xFFE1E2E8, false);
        if (detail != null) label(c, detail, r.left + u(54), r.centerY() + u(16), u(12), 0xFFC3C6CF, false);
    }

    /** Tap the clock: the next hours and days slide up. */
    private void forecastDemo(Canvas c, float t) {
        home(c, t * 6f, true, -1, 1f);
        if (t > 0.08f && t < 0.24f) finger(c, SCREEN.centerX(), SCREEN.top + u(96));
        float open = ease(seg(t, 0.2f, 0.32f)) * (1f - ease(seg(t, 0.92f, 1f)));
        if (open <= 0f) return;
        p.setColor(Color.argb((int) (90 * open), 0, 0, 0));
        c.drawRect(SCREEN, p);
        float h = u(420), top = SCREEN.bottom - h * open;
        p.setColor(0xFF1D2024);
        r.set(SCREEN.left, top, SCREEN.right, SCREEN.bottom + u(30));
        c.drawRoundRect(r, u(28), u(28), p);
        label(c, Tr.t("서울") + " · " + Tr.t("맑음"), SCREEN.left + u(22), top + u(38), u(19), 0xFFE1E2E8, false);
        int[] sky = {io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud,
                io.github.moooooomin.key2.common.R.drawable.ic_m3_rain, io.github.moooooomin.key2.common.R.drawable.ic_m3_rain, io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, io.github.moooooomin.key2.common.R.drawable.ic_m3_moon};
        int[] temps = {8, 9, 10, 11, 9, 8, 7, 6};
        String[] rain = {"", "", "", "20%", "60%", "70%", "30%", ""};
        float slide = ease(seg(t, 0.44f, 0.62f)) * u(56) * 1.4f, step = u(56);
        c.save();
        c.clipRect(SCREEN.left + u(10), top, SCREEN.right - u(10), SCREEN.bottom);
        for (int i = 0; i < sky.length; i++) {
            float x = SCREEN.left + u(40) + step * i - slide;
            label(c, i == 0 ? Tr.t("지금") : Tr.f("%d시", 10 + i), x, top + u(72), u(12), 0xFFC3C6CF, true);
            icon(c, sky[i], x, top + u(94), u(24), 0xFFE1E2E8);
            label(c, temps[i] + "°", x, top + u(126), u(16), 0xFFE1E2E8, true);
            label(c, rain[i], x, top + u(145), u(11), 0xFFA0CAFD, true);
        }
        c.restore();
        String[] days = {Tr.t("오늘"), Tr.t("금"), Tr.t("토"), Tr.t("일"), Tr.t("월")};
        int[] daySky = {io.github.moooooomin.key2.common.R.drawable.ic_m3_rain, io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, io.github.moooooomin.key2.common.R.drawable.ic_m3_snow, io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny};
        int[][] range = {{2, 11}, {1, 12}, {-1, 8}, {-4, 3}, {-3, 6}};
        for (int i = 0; i < days.length; i++) {
            float y = top + u(186) + u(44) * i;
            label(c, days[i], SCREEN.left + u(22), y + u(6), u(15), 0xFFE1E2E8, false);
            icon(c, daySky[i], SCREEN.left + u(100), y, u(22), 0xFFE1E2E8);
            label(c, range[i][0] + "°", SCREEN.left + u(150), y + u(6), u(15), 0xFFC3C6CF, true);
            float l = SCREEN.left + u(178), w = SCREEN.right - u(66) - l;
            p.setColor(0xFF3A3D43);
            r.set(l, y - u(3), l + w, y + u(3));
            c.drawRoundRect(r, u(3), u(3), p);
            p.setColor(0xFFA0CAFD);
            r.set(l + w * (range[i][0] + 4) / 16f, y - u(3), l + w * (range[i][1] + 4) / 16f, y + u(3));
            c.drawRoundRect(r, u(3), u(3), p);
            label(c, range[i][1] + "°", SCREEN.right - u(38), y + u(6), u(15), 0xFFE1E2E8, true);
        }
        if (t > 0.44f && t < 0.62f) finger(c, SCREEN.centerX() + u(60) - slide, top + u(100));
    }

    /** The launcher's own widgets drop onto the home screen; then the phone charges and the clock takes the screen. */
    private void widgetsDemo(Canvas c, float t) {
        home(c, t * 9f, true, -1, 1f);
        float gap = u(10), w = (SCREEN.width() - u(16) * 2 - gap) / 2f, h = u(112), y = SCREEN.top + u(182);
        float first = seg(t, 0.05f, 0.12f), second = seg(t, 0.13f, 0.2f);
        if (first > 0f) {
            float x = SCREEN.left + u(16);
            c.save();
            c.scale(overshoot(first), overshoot(first), x + w / 2f, y + h / 2f);
            widgetCard(c, x, y, w, h);
            icon(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, x + u(30), y + u(32), u(30), 0xFFFFD27A);
            label(c, "8° " + Tr.t("맑음"), x + u(54), y + u(38), u(18), 0xFFE1E2E8, false);
            label(c, Tr.f("최고 %d° · 최저 %d°", 11, 2), x + u(16), y + u(66), u(12), 0xFFC3C6CF, false);
            int[] hours = {io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, io.github.moooooomin.key2.common.R.drawable.ic_m3_rain, io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud};
            for (int i = 0; i < 4; i++) icon(c, hours[i], x + u(28) + i * (w - u(56)) / 3f, y + u(90), u(18), 0xFFC3C6CF);
            c.restore();
        }
        boolean done = t > 0.32f;
        if (second > 0f) {
            float x = SCREEN.left + u(16) + w + gap;
            c.save();
            c.scale(overshoot(second), overshoot(second), x + w / 2f, y + h / 2f);
            widgetCard(c, x, y, w, h);
            label(c, Tr.t("할 일") + (done ? " 1" : " 2"), x + u(16), y + u(28), u(15), 0xFFA0CAFD, false);
            String[] items = {Tr.t("보고서 보내기"), Tr.t("택배 찾기")};
            for (int i = 0; i < 2; i++) todo(c, x + u(16), y + u(60 + 32 * i), items[i], i == 0 && done, u(13));
            c.restore();
            if (t > 0.25f && t < 0.35f) finger(c, x + u(26), y + u(53));
        }
        // Plugged in: the charging clock.
        float charge = ease(seg(t, 0.46f, 0.53f)) * (1f - ease(seg(t, 0.95f, 1f)));
        if (charge <= 0f) return;
        int a = (int) (255 * charge);
        p.setColor(Color.argb(a, 10, 16, 32));
        c.drawRect(SCREEN, p);
        float cx = SCREEN.centerX(), cy = SCREEN.top + u(250) + (float) Math.sin(t * 12f) * u(3);
        text.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        label(c, "10:00", cx, cy, u(104), Color.argb(a, 240, 242, 246), true);
        text.setTypeface(Typeface.DEFAULT);
        label(c, Tr.t("12월 3일 목요일"), cx, cy + u(36), u(18), Color.argb(a, 225, 228, 235), true);
        label(c, Tr.t("☀ 서울 8° 맑음 · 11° / 2°"), cx, cy + u(66), u(15), Color.argb(a, 200, 205, 215), true);
        iconLine(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, "78% · " + Tr.t("충전 중") + " · " + Tr.f("%s쯤 완료", "11:20"), cx, cy + u(112), a);
        iconLine(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_alarm, "07:00", cx, cy + u(142), a);
        iconLine(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_notifications, Tr.f("알림 %d개", 3), cx, cy + u(172), a);
        if (t < 0.74f) chip(c, Tr.t("충전기를 꽂으면"), cx, SCREEN.top + u(60));
    }

    private void widgetCard(Canvas c, float x, float y, float w, float h) {
        p.setColor(0xFF1D2024);
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, u(22), u(22), p);
    }

    /** An icon and a line of text, centered together on {@code cx}. */
    private void iconLine(Canvas c, int icon, String s, float cx, float y, int alpha) {
        text.setTextSize(u(15));
        float w = text.measureText(s) + u(24), x = cx - w / 2f;
        int color = Color.argb(alpha, 225, 228, 235);
        icon(c, icon, x + u(8), y - u(5), u(17), color);
        label(c, s, x + u(24), y, u(15), color, false);
    }

    /** One of the app's own icons, drawn in {@code color}. */
    private void icon(Canvas c, int res, float cx, float cy, float size, int color) {
        Drawable d = icons.get(res);
        if (d == null) {
            d = getContext().getDrawable(res).mutate();
            icons.put(res, d);
        }
        d.setTint(color);
        d.setBounds(Math.round(cx - size / 2f), Math.round(cy - size / 2f), Math.round(cx + size / 2f), Math.round(cy + size / 2f));
        d.draw(c);
    }

    /** A to-do with its box; {@code y} is the text's baseline. */
    private void todo(Canvas c, float x, float y, String s, boolean done, float size) {
        p.setStyle(done ? Paint.Style.FILL : Paint.Style.STROKE);
        p.setStrokeWidth(u(2));
        p.setColor(done ? 0xFFA0CAFD : 0xFFC3C6CF);
        r.set(x, y - size * 1.15f, x + size * 1.3f, y + size * 0.15f);
        c.drawRoundRect(r, u(4), u(4), p);
        p.setStyle(Paint.Style.FILL);
        float tx = x + size * 2.2f;
        label(c, s, tx, y, size, done ? 0xFF8E9099 : 0xFFE1E2E8, false);
        if (done) {
            p.setColor(0xFF8E9099);
            c.drawRect(tx, y - size * 0.4f, tx + text.measureText(s), y - size * 0.28f, p);
        }
    }

    /** Hold B: a ring fills on the key, then Chrome opens. */
    private void shortcutDemo(Canvas c, float t) {
        home(c, t * 4.6f, true, -1, 1f);
        float hold = seg(t, 0.12f, 0.5f);
        key(2, 5, t > 0.12f && t < 0.56f ? 1f : bump(t, 0.5f, 0.6f), t > 0.12f && t < 0.56f ? hold : -1);
        float open = seg(t, 0.52f, 0.62f) * (1f - seg(t, 0.88f, 0.98f));
        if (open > 0f) {
            launchOverlay(c, open, SCREEN.centerX(), SCREEN.centerY(), 0xFF4285F4, "C");
            if (open >= 1f) {
                p.setColor(0xFFFFFFFF);
                c.drawRect(SCREEN, p);
                p.setColor(0xFFF1F3F4);
                r.set(SCREEN.left + u(16), SCREEN.top + u(36), SCREEN.right - u(16), SCREEN.top + u(76));
                c.drawRoundRect(r, u(20), u(20), p);
                label(c, "google.com", SCREEN.left + u(40), SCREEN.top + u(61), u(14), 0xFF5F6368, false);
                label(c, "Chrome", SCREEN.centerX(), SCREEN.top + u(200), u(30), 0xFF4285F4, true);
            }
        }
        if (t > 0.18f && t < 0.6f) {
            chip(c, Tr.t("B 길게 → Chrome"), SCREEN.centerX(), SCREEN.top + u(40));
        }
    }

    /** Swipe up = drawer (with the ㄱ..ㅎ / A..Z index), swipe down = notifications. */
    private void gestureDemo(Canvas c, float t) {
        home(c, t * 5.6f, true, -1, 1f);
        float up = ease(seg(t, 0.06f, 0.28f));
        float down = ease(seg(t, 0.5f, 0.6f));
        float open = up * (1f - down);
        if (open > 0f) {
            drawer(c, 1f - open, "", null);
        }
        if (t > 0.04f && t < 0.3f) {
            finger(c, SCREEN.centerX(), SCREEN.bottom - u(80) - up * u(300));
        }
        float shade = ease(seg(t, 0.66f, 0.82f)) * (1f - ease(seg(t, 0.92f, 1f)));
        if (shade > 0f) {
            notificationShade(c, shade);
        }
        if (t > 0.64f && t < 0.84f) {
            finger(c, SCREEN.centerX(), SCREEN.top + u(40) + seg(t, 0.66f, 0.82f) * u(240));
        }
    }

    /** Long-press in the drawer, drag to the home screen (targets appear at the top), drop. */
    private void arrangeDemo(Canvas c, float t) {
        boolean placed = t > 0.7f;
        home(c, t * 5.4f, true, placed ? 3 : -1, placed ? overshoot(seg(t, 0.7f, 0.8f)) : 1f);
        float drawerOpen = 1f - ease(seg(t, 0.3f, 0.36f));
        if (drawerOpen > 0f) {
            drawer(c, 1f - drawerOpen, "", null);
        }
        float sx = SCREEN.left + u(30 + 75 * 1.5f), sy = SCREEN.top + u(185);
        float ex = SCREEN.left + u(8) + u(79) * 3.5f, ey = gridRowCenter(1);
        if (t > 0.08f && t < 0.3f) {
            finger(c, sx, sy);
            float ring = seg(t, 0.1f, 0.28f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u(3));
            p.setColor(0xFF8AB4F8);
            r.set(sx - u(30), sy - u(30), sx + u(30), sy + u(30));
            c.drawArc(r, -90, 360 * ring, false, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (t > 0.3f && t < 0.7f) {
            float k = ease(seg(t, 0.36f, 0.66f));
            float x = sx + (ex - sx) * k, y = sy + (ey - sy) * k;
            dropTargets(c);
            appIcon(c, x, y, u(50), 0xFF5E35B1, "O", 0.9f);
            finger(c, x + u(10), y + u(14));
        }
    }

    /** Long-press an empty spot: the page shrinks (add page, default page, wallpaper · theme · widgets); then an app's shortcuts. */
    private void editDemo(Canvas c, float t) {
        float px = SCREEN.left + u(80), py = SCREEN.top + u(230);
        if (t < 0.55f) {
            float shrink = ease(seg(t, 0.16f, 0.26f)) * (1f - ease(seg(t, 0.47f, 0.55f)));
            float s = 1f - 0.2f * shrink;
            float pivotY = SCREEN.top + u(310);
            if (shrink > 0f) {
                c.drawRect(SCREEN, sky);
            }
            c.save();
            c.scale(s, s, SCREEN.centerX(), pivotY);
            home(c, t * 7.5f, true, -1, 1f, shrink <= 0f);
            if (shrink > 0f) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(u(3) / s);
                p.setColor(Color.argb((int) (150 * shrink), 255, 255, 255));
                r.set(SCREEN.left, SCREEN.top, SCREEN.right, SCREEN.bottom);
                c.drawRoundRect(r, u(28), u(28), p);
                p.setStyle(Paint.Style.FILL);
            }
            c.restore();
            if (shrink > 0f) {
                int a = (int) (255 * shrink);
                // the add-page card peeking in on the right
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(u(3));
                p.setColor(Color.argb(a * 3 / 4, 255, 255, 255));
                float peekL = SCREEN.right - u(14);
                r.set(peekL, SCREEN.top + u(70), peekL + u(300), SCREEN.bottom - u(150));
                c.drawRoundRect(r, u(28), u(28), p);
                p.setStyle(Paint.Style.FILL);
                // "기본 페이지" chip above the page
                text.setTextSize(u(14));
                float w = text.measureText(Tr.t("기본 페이지")) + u(48);
                p.setColor(Color.argb(a, 255, 255, 255));
                r.set(SCREEN.centerX() - w / 2f, SCREEN.top + u(14), SCREEN.centerX() + w / 2f, SCREEN.top + u(50));
                c.drawRoundRect(r, u(18), u(18), p);
                label(c, Tr.t("⌂ 기본 페이지"), SCREEN.centerX(), SCREEN.top + u(37), u(14), Color.argb(a, 27, 28, 30), true);
                // wallpaper · theme · widgets · settings along the bottom
                String[] names = {Tr.t("배경화면"), Tr.t("테마"), Tr.t("위젯"), Tr.t("홈 화면 설정")};
                String[] glyphs = {"▣", "◐", "▦", "⚙"};
                float bw = SCREEN.width() / 4f, by = SCREEN.bottom - u(70);
                for (int i = 0; i < 4; i++) {
                    float cx = SCREEN.left + bw * (i + 0.5f);
                    p.setColor(Color.argb(a / 3, 0, 0, 0));
                    c.drawCircle(cx, by, u(22), p);
                    label(c, glyphs[i], cx, by + u(7), u(18), Color.argb(a, 255, 255, 255), true);
                    label(c, names[i], cx, by + u(42), u(11), Color.argb(a, 255, 255, 255), true);
                }
            }
            if (t > 0.04f && t < 0.2f) {
                finger(c, px, py);
                ring(c, px, py, seg(t, 0.05f, 0.16f));
            }
            return;
        }
        // Long-press an app: its shortcuts pop up next to it.
        home(c, t * 7.5f, true, -1, 1f);
        float cw = (SCREEN.width() - u(16)) / 5f;
        float ix = SCREEN.left + u(8) + cw * 2.5f, iy = gridRowCenter(0);
        if (t > 0.6f && t < 0.74f) {
            finger(c, ix, iy);
            ring(c, ix, iy, seg(t, 0.61f, 0.72f));
        }
        float pop = ease(seg(t, 0.72f, 0.77f)) * (1f - ease(seg(t, 0.95f, 1f)));
        if (pop > 0f) {
            float w = u(230), h = u(3 * 52 + 12), x = ix - w / 2f, y = iy - u(30) - h;
            c.save();
            c.scale(0.9f + 0.1f * pop, 0.9f + 0.1f * pop, ix, iy - u(30));
            p.setColor(Color.argb((int) (245 * pop), 45, 48, 54));
            r.set(x, y, x + w, y + h);
            c.drawRoundRect(r, u(20), u(20), p);
            String[] items = {Tr.t("새 탭"), Tr.t("새 시크릿 탭"), Tr.t("검색")};
            for (int i = 0; i < 3; i++) {
                float ry = y + u(6) + u(52) * (i + 0.5f);
                appIcon(c, x + u(30), ry, u(26), 0xFF4285F4, "C", pop);
                label(c, items[i], x + u(56), ry + u(5), u(15), Color.argb((int) (255 * pop), 225, 226, 232), false);
            }
            c.restore();
        }
    }

    /** Swipe left from the right edge: the productivity tab (notifications picked with J, this week's events, the to-dos). */
    private void panelDemo(Canvas c, float t) {
        home(c, t * 9f, true, -1, 1f);
        float open = ease(seg(t, 0.06f, 0.14f)) * (1f - ease(seg(t, 0.93f, 1f)));
        if (t > 0.02f && t < 0.14f) {
            finger(c, SCREEN.right - u(14) - seg(t, 0.06f, 0.14f) * u(160), SCREEN.centerY() - u(40));
        }
        if (open <= 0f) return;
        float w = SCREEN.width() * 0.86f;
        float x = SCREEN.right - w * open;
        p.setColor(Color.argb((int) (100 * open), 0, 0, 0));
        c.drawRect(SCREEN, p);
        p.setColor(0xFF1D2024);
        r.set(x, SCREEN.top, SCREEN.right + u(30), SCREEN.bottom);
        c.drawRoundRect(r, u(28), u(28), p);
        float lx = x + u(18), y = SCREEN.top + u(56);
        label(c, Tr.t("생산성 탭"), lx, y, u(22), 0xFFE1E2E8, false);
        int tab = t < 0.42f ? 0 : t < 0.66f ? 1 : 2;
        String[] tabs = {Tr.t("알림"), Tr.t("일정"), Tr.t("할 일"), Tr.t("연락처")};
        float tw = (w - u(36)) / 4f, ty = y + u(22);
        for (int i = 0; i < 4; i++) {
            boolean on = i == tab;
            p.setColor(on ? 0xFF3B4858 : 0xFF2A2D33);
            r.set(lx + tw * i, ty, lx + tw * (i + 1) - u(4), ty + u(36));
            c.drawRoundRect(r, u(18), u(18), p);
            label(c, tabs[i], r.centerX(), r.centerY() + u(5), u(13), on ? 0xFFD7E3F8 : 0xFFC3C6CF, true);
        }
        float ry = ty + u(70);
        key(1, 6, bump(t, 0.2f, 0.27f), -1);   // J
        if (tab == 0) {
            int chosen = t < 0.24f ? 0 : 1;
            String[][] rows = {{Tr.t("메일"), Tr.t("팀 회의")}, {Tr.t("민지"), Tr.t("오늘 저녁 어때요?")}, {Tr.t("메시지"), Tr.t("택배 찾기")}};
            int[] colors = {0xFFEA4335, 0xFF1A73E8, 0xFF34A853};
            for (int i = 0; i < rows.length; i++) {
                float top = ty + u(52) + u(64) * i;
                if (i == chosen) {
                    p.setColor(0x334A90E2);
                    r.set(lx - u(8), top, SCREEN.right - u(10), top + u(58));
                    c.drawRoundRect(r, u(14), u(14), p);
                }
                p.setColor(colors[i]);
                c.drawCircle(lx + u(14), top + u(29), u(14), p);
                label(c, rows[i][0], lx + u(40), top + u(25), u(14), 0xFFE1E2E8, false);
                label(c, rows[i][1], lx + u(40), top + u(45), u(13), 0xFFC3C6CF, false);
            }
            chip(c, Tr.t("J/K 고르기 · Enter 열기 · R 답장"), lx + (w - u(36)) / 2f, SCREEN.bottom - u(50));
        } else if (tab == 1) {
            String[][] rows = {{Tr.t("오늘"), null}, {"10:00", Tr.t("팀 회의")}, {"14:30", Tr.t("치과")}, {Tr.t("내일"), null}, {"09:00", Tr.t("출근 · 보고서")}};
            for (String[] row : rows) {
                if (row[1] == null) {
                    label(c, row[0], lx, ry, u(13), 0xFFA0CAFD, false);
                    ry += u(30);
                    continue;
                }
                p.setColor(0xFF7FCFFF);
                r.set(lx, ry - u(22), lx + u(4), ry + u(10));
                c.drawRoundRect(r, u(2), u(2), p);
                label(c, row[0], lx + u(14), ry, u(13), 0xFFC3C6CF, false);
                label(c, row[1], lx + u(80), ry, u(15), 0xFFE1E2E8, false);
                ry += u(48);
            }
        } else {
            String[] items = {Tr.t("우유 사기"), Tr.t("보고서 보내기"), Tr.t("택배 찾기")};
            for (int i = 0; i < items.length; i++) {
                boolean done = i == 0 || (i == 1 && t > 0.8f);
                todo(c, lx, ry, items[i], done, u(15));
                ry += u(48);
            }
            if (t > 0.75f && t < 0.83f) finger(c, lx + u(10), ty + u(70) + u(48) - u(8));
        }
    }

    private void ring(Canvas c, float x, float y, float amount) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u(3));
        p.setColor(0xFF8AB4F8);
        r.set(x - u(30), y - u(30), x + u(30), y + u(30));
        c.drawArc(r, -90, 360 * amount, false, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void cycleWeather(float t) {
        int step = (int) (t / 4.5f) % 4;
        if (step != weatherStep) {
            weatherStep = step;
            WeatherState.Scene[] scenes = {WeatherState.Scene.PARTLY, WeatherState.Scene.RAIN, WeatherState.Scene.SNOW, WeatherState.Scene.THUNDER};
            weather.setWeather(scenes[step], step == 1);
            weather.playIntro();
        }
    }

    // ----- screen pieces -----

    private float gridRowCenter(int rowFromBottom) {
        float gridBottom = SCREEN.bottom - u(56 + 14) - u(76) - u(4);
        return gridBottom - u(80) * (rowFromBottom + 0.5f);
    }

    private void home(Canvas c, float time, boolean withSky, int extraCol, float extraScale) {
        home(c, time, withSky, extraCol, extraScale, true);
    }

    private void home(Canvas c, float time, boolean withSky, int extraCol, float extraScale, boolean withBars) {
        if (withSky) {
            c.drawRect(SCREEN, sky);
            p.setColor(0xD9FFFFFF);
            float drift = (time * 6f) % 500f;
            cloud(c, SCREEN.left + u(70) + drift * U * 0.4f, SCREEN.top + u(250), u(30));
            cloud(c, SCREEN.left + u(300) - drift * U * 0.2f, SCREEN.top + u(330), u(22));
        }
        text.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        label(c, "10:00", SCREEN.centerX(), SCREEN.top + u(24 + 24 + 60), u(66), Color.WHITE, true);
        text.setTypeface(Typeface.DEFAULT);
        label(c, Tr.t("12월 3일 목요일"), SCREEN.centerX(), SCREEN.top + u(24 + 24 + 90), u(15), Color.WHITE, true);
        label(c, Tr.t("☀ 서울 8° 맑음 · 11° / 2°"), SCREEN.centerX(), SCREEN.top + u(24 + 24 + 116), u(14), Color.WHITE, true);
        float cw = (SCREEN.width() - u(16)) / 5f;
        for (int i = 0; i < 10; i++) {
            int row = 1 - i / 5, col = i % 5;
            if (row == 1 && col == 3) {
                continue;   // left free for the arrange demo
            }
            appIcon(c, SCREEN.left + u(8) + cw * (col + 0.5f), gridRowCenter(row), u(46), APP_COLORS[i], APP_GLYPHS[i], 1f);
        }
        if (extraCol >= 0) {
            appIcon(c, SCREEN.left + u(8) + cw * 3.5f, gridRowCenter(1), u(46) * extraScale, 0xFF5E35B1, "O", 1f);
        }
        if (!withBars) {
            return;   // edit mode: the dock and search bar are hidden under the edit buttons
        }
        // the productivity tab's handle on the right edge
        p.setColor(0x99FFFFFF);
        r.set(SCREEN.right - u(8), SCREEN.centerY() - u(32), SCREEN.right - u(3), SCREEN.centerY() + u(32));
        c.drawRoundRect(r, u(3), u(3), p);
        float dw = (SCREEN.width() - u(32)) / 4f, dy = SCREEN.bottom - u(56 + 14) - u(42);
        int[] dock = {0xFF1A73E8, 0xFF1A73E8, 0xFF4285F4, 0xFF455A64};
        String[] dockGlyph = {"☎", "✉", "C", "◉"};
        for (int i = 0; i < 4; i++) {
            appIcon(c, SCREEN.left + u(16) + dw * (i + 0.5f), dy, u(50), dock[i], dockGlyph[i], 1f);
        }
        p.setColor(0xF02A2D33);
        r.set(SCREEN.left + u(16), SCREEN.bottom - u(14 + 52), SCREEN.right - u(16), SCREEN.bottom - u(14));
        c.drawRoundRect(r, u(26), u(26), p);
        magnifier(c, r.left + u(28), r.centerY(), 0xFFC3C6CF);
        label(c, Tr.t("앱 검색 · 바로 타이핑해도 돼요"), r.left + u(46), r.centerY() + u(5), u(14), 0xFFC3C6CF, false);
    }

    private void drawer(Canvas c, float offset, String query, String[] results) {
        float top = SCREEN.top + u(30) + offset * (SCREEN.height() - u(30));
        p.setColor(0x66000000);
        c.drawRect(SCREEN.left, SCREEN.top, SCREEN.right, SCREEN.bottom, p);
        p.setColor(0xF51D2024);
        r.set(SCREEN.left, top, SCREEN.right, SCREEN.bottom + u(30));
        c.drawRoundRect(r, u(24), u(24), p);
        p.setColor(0xFF32353A);
        r.set(SCREEN.left + u(12), top + u(24), SCREEN.right - u(12), top + u(70));
        c.drawRoundRect(r, u(23), u(23), p);
        magnifier(c, r.left + u(24), r.centerY(), 0xFFC3C6CF);
        boolean typed = query != null && !query.isEmpty();
        label(c, typed ? query : Tr.t("앱 검색 · 초성도 돼요"), r.left + u(44), r.centerY() + u(5), u(15), typed ? 0xFFE1E2E8 : 0xFFC3C6CF, false);
        float x = r.left + u(44);
        if (typed) {
            text.setTextSize(u(15));
            p.setColor(0xFFA0CAFD);
            float caretX = x + text.measureText(query) + u(2);
            c.drawRect(caretX, r.centerY() - u(10), caretX + u(2), r.centerY() + u(10), p);
        }
        float y = top + u(98);
        float cw = (SCREEN.width() - u(46)) / 5f;
        if (results != null) {
            if (results.length == 0) return;   // the caller draws what it found
            label(c, Tr.t("검색 결과 ") + results.length + Tr.t("개 · Enter로 첫 번째 앱 실행"), SCREEN.left + u(20), y, u(12), 0xFFC3C6CF, false);
            for (int i = 0; i < results.length; i++) {
                float cx = SCREEN.left + u(12) + cw * (i + 0.5f);
                appIcon(c, cx, y + u(44), u(46), i == 0 ? 0xFFFF0000 : 0xFFFF0033, i == 0 ? "▶" : "♪", 1f);
                label(c, results[i].length() > 8 ? results[i].substring(0, 7) + "…" : results[i], cx, y + u(86), u(11), 0xFFE1E2E8, true);
            }
            return;
        }
        label(c, Tr.t("자주 쓰는 앱"), SCREEN.left + u(20), y, u(12), 0xFFC3C6CF, false);
        for (int i = 0; i < 5; i++) {
            appIcon(c, SCREEN.left + u(12) + cw * (i + 0.5f), y + u(42), u(44), APP_COLORS[(i * 3) % 10], APP_GLYPHS[(i * 3) % 10], 1f);
        }
        label(c, Tr.t("모든 앱"), SCREEN.left + u(20), y + u(92), u(12), 0xFFC3C6CF, false);
        for (int i = 0; i < 15; i++) {
            float cx = SCREEN.left + u(12) + cw * (i % 5 + 0.5f), cy = y + u(134) + u(76) * (i / 5);
            if (cy > SCREEN.bottom) break;
            appIcon(c, cx, cy, u(44), i == 1 ? 0xFF5E35B1 : APP_COLORS[(i + 4) % 10], i == 1 ? "O" : APP_GLYPHS[(i + 4) % 10], 1f);
        }
        // ㄱ..ㅎ / A..Z index on the right
        String keys = Tr.t("ㄱㄴㄷㅁㅂㅅㅇㅈㅋㅎABCGKMNOSY");
        float iy = y - u(6), step = (SCREEN.bottom - u(20) - iy) / keys.length();
        for (int i = 0; i < keys.length(); i++) {
            label(c, String.valueOf(keys.charAt(i)), SCREEN.right - u(12), iy + step * (i + 0.7f), u(9), 0xFFC3C6CF, true);
        }
    }

    private void dropTargets(Canvas c) {
        String[] names = {Tr.t("제거"), Tr.t("앱 정보"), Tr.t("단축키"), Tr.t("편집")};
        float gap = u(6), w = (SCREEN.width() - u(16) - gap * 3) / 4f, total = w * 4 + gap * 3, x = SCREEN.centerX() - total / 2f, y = SCREEN.top + u(34);
        for (int i = 0; i < 4; i++) {
            p.setColor(0xFF3B4858);
            r.set(x + i * (w + gap), y, x + i * (w + gap) + w, y + u(40));
            c.drawRoundRect(r, u(20), u(20), p);
            label(c, names[i], r.centerX(), r.centerY() + u(5), u(13), 0xFFD7E3F8, true);
        }
    }

    private void notificationShade(Canvas c, float k) {
        float h = SCREEN.height() * 0.55f * k;
        p.setColor(0xF5202124);
        r.set(SCREEN.left, SCREEN.top - u(20), SCREEN.right, SCREEN.top + h);
        c.drawRoundRect(r, u(24), u(24), p);
        for (int i = 0; i < 4; i++) {
            p.setColor(i == 0 ? 0xFFA0CAFD : 0xFF3C4043);
            c.drawCircle(SCREEN.left + u(60) + i * u(96), SCREEN.top + h - SCREEN.height() * 0.55f + u(70), u(24), p);
        }
        for (int i = 0; i < 2; i++) {
            p.setColor(0xFF2D2F33);
            r.set(SCREEN.left + u(14), SCREEN.top + h - SCREEN.height() * 0.55f + u(120) + i * u(74),
                    SCREEN.right - u(14), SCREEN.top + h - SCREEN.height() * 0.55f + u(184) + i * u(74));
            c.drawRoundRect(r, u(18), u(18), p);
        }
    }

    private void launchOverlay(Canvas c, float k, float x, float y, int color, String glyph) {
        if (k <= 0f) return;
        float radius = ease(k) * SCREEN.height() * 1.2f;
        p.setColor(color);
        c.drawCircle(x, y, radius, p);
        if (k > 0.4f) {
            label(c, glyph, SCREEN.centerX(), SCREEN.centerY() + u(16), u(48), Color.WHITE, true);
        }
    }

    private void chip(Canvas c, String s, float cx, float cy) {
        text.setTextSize(u(13));
        float w = text.measureText(s) + u(28);
        p.setColor(0xF0E8EAED);
        r.set(cx - w / 2f, cy - u(16), cx + w / 2f, cy + u(16));
        c.drawRoundRect(r, u(16), u(16), p);
        label(c, s, cx, cy + u(5), u(13), 0xFF202124, true);
    }

    /** Lights a key up (0..1), with a ring filling around it unless {@code ring} is negative. */
    private void key(int row, int col, float amount, float ring) {
        if (amount <= 0f && ring < 0f) return;
        pressed.add(new float[] {KEY_X0 + col * KEY_PITCH, ROW_Y[row], amount, ring});
    }

    private void drawKey(Canvas c, float x, float y, float amount, float ring) {
        r.set(x + 2, y + 12, x + KEY_W - 10, y + KEY_H - 4);
        p.setColor(Color.argb((int) (190 * Math.max(amount, 0f)), 138, 180, 255));
        c.drawRoundRect(r, 8, 8, p);
        p.setColor(Color.argb((int) (110 * Math.max(amount, 0f)), 138, 180, 255));
        r.inset(-10, -10);
        c.drawRoundRect(r, 16, 16, p);
        if (ring >= 0f) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6);
            p.setColor(0xFFFFFFFF);
            r.set(x - 14, y - 6, x + KEY_W + 6, y + KEY_H + 14);
            c.drawArc(r, -90, 360 * ring, false, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    private void finger(Canvas c, float x, float y) {
        p.setColor(0x59FFFFFF);
        c.drawCircle(x, y, u(20), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u(2));
        p.setColor(0xCCFFFFFF);
        c.drawCircle(x, y, u(20), p);
        p.setStyle(Paint.Style.FILL);
    }

    private void appIcon(Canvas c, float cx, float cy, float size, int color, String glyph, float alpha) {
        p.setColor(color);
        p.setAlpha((int) (255 * alpha));
        c.drawCircle(cx, cy, size / 2f, p);
        p.setAlpha(255);
        label(c, glyph, cx, cy + size * 0.15f, size * 0.42f, Color.WHITE, true);
    }

    private void cloud(Canvas c, float x, float y, float s) {
        c.drawCircle(x, y, s, p);
        c.drawCircle(x - s * 1.1f, y + s * 0.35f, s * 0.75f, p);
        c.drawCircle(x + s * 1.15f, y + s * 0.4f, s * 0.7f, p);
        r.set(x - s * 1.8f, y + s * 0.1f, x + s * 1.85f, y + s * 1.05f);
        c.drawRoundRect(r, s * 0.5f, s * 0.5f, p);
    }

    private void magnifier(Canvas c, float x, float y, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u(2));
        p.setColor(color);
        c.drawCircle(x - u(2), y - u(2), u(7), p);
        c.drawLine(x + u(3), y + u(3), x + u(8), y + u(8), p);
        p.setStyle(Paint.Style.FILL);
    }

    private void label(Canvas c, String s, float x, float y, float size, int color, boolean center) {
        text.setTextSize(size);
        text.setColor(color);
        text.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
        if (color == Color.WHITE) {
            text.setShadowLayer(u(4), 0, u(1), 0x99000000);
        } else {
            text.clearShadowLayer();
        }
        c.drawText(s, x, y, text);
    }

    private static float u(float dp) {
        return dp * U;
    }

    private static float seg(float t, float a, float b) {
        return Math.max(0f, Math.min(1f, (t - a) / (b - a)));
    }

    private static float ease(float x) {
        return x * x * (3f - 2f * x);
    }

    private static float bump(float t, float a, float b) {
        float m = seg(t, a, b);
        return m <= 0f || m >= 1f ? 0f : (float) Math.sin(m * Math.PI);
    }

    private static float overshoot(float x) {
        return x >= 1f ? 1f : (float) (1 + 2.2 * Math.pow(x - 1, 3) + 1.2 * Math.pow(x - 1, 2));
    }
}
