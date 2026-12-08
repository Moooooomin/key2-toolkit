package io.github.moooooomin.key2toolkit.onboarding;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import io.github.moooooomin.key2toolkit.R;
import io.github.moooooomin.key2.common.Tr;

/**
 * How the toolkit's features work, as short looping scenes on the project's KEY2 illustration: keys
 * that light up, fingers on the keys, and what happens on the screen. With a caption the phone sits
 * on the left and the text beside it (the touch pad settings); without one the phone fills the view
 * (the tutorial). Tap to go to the next scene. Drawn in code (no video), so it follows the theme.
 */
public final class DemoView extends View {

    public static final int POINTER = 0, SCROLL = 1, SPEED_TOGGLE = 2, TEXT_CURSOR = 3, IME = 4, SHORTCUT = 5,
            COMMAND = 6, EXPAND = 7, DOTS = 8;
    /** Every scene, for an overview. */
    public static final int[] ALL = {IME, SHORTCUT, COMMAND, POINTER, SCROLL, TEXT_CURSOR, EXPAND, DOTS};
    /** The touch pad's scenes, in order. */
    public static final int[] TOUCHPAD = {POINTER, SCROLL, SPEED_TOGGLE, TEXT_CURSOR};

    // Geometry of the illustration (key2-illustration.js, drawn 966 x 2000 with 6 units of margin).
    private static final float IMG_W = 966f, IMG_H = 2000f;
    private static final RectF SCREEN = new RectF(58, 115, 906, 1377);
    private static final float[] ROW_Y = {1502, 1605, 1707, 1810};
    private static final float KEY_X0 = 30, KEY_PITCH = 90.2f, KEY_W = 87, KEY_H = 83;
    private static final RectF SPEED = new RectF(733, 1810, 840, 1893);
    private static final RectF SHIFT = new RectF(121, 1810, 228, 1893);
    private static final RectF SPACE = new RectF(341, 1810, 619, 1893);
    private static final float U = 848f / 411f;   // one dp of the phone screen, in illustration units

    private static final String[][] CAPTIONS = {
            {Tr.t("포인터 옮기고 누르기"), Tr.t("커서 모드에서 키보드를 한 손가락으로 쓸면 포인터가 움직이고, 톡 치면 그 자리가 눌립니다.")},
            {Tr.t("두 손가락으로 스크롤"), Tr.t("두 손가락으로 위아래로 쓸면 화면이 손가락을 따라 움직이고, 떼면 미끄러지듯 이어집니다.")},
            {Tr.t("Speed 키 두 번"), Tr.t("Speed 키를 빠르게 두 번 누르면 기본(스크롤)과 커서 모드가 바뀝니다.")},
            {Tr.t("글자 커서"), Tr.t("입력 중에 Speed 키를 누른 채 좌우로 쓸면 글자 커서가 한 칸씩 움직입니다.")},
            {Tr.t("한/영 표시"), Tr.t("Shift + Space로 입력 언어를 바꾸면 상단바에 KR · EN이 바로 보입니다.")},
            {Tr.t("Speed 키 단축키"), Tr.t("Speed 키를 누른 채 글자를 누르면 그 글자에 지정한 앱이 어디서든 열립니다.")},
            {Tr.t("명령창"), Tr.t("Speed + Space로 명령창을 열고 앱 · 연락처 · 설정 · 계산 · 웹 검색을 칩니다.")},
            {Tr.t("텍스트 확장"), Tr.t("':웃음'처럼 정해 둔 말을 치고 띄어쓰면 지정한 글로 바뀝니다.")},
            {Tr.t("런처 알림 점"), Tr.t("알림이 오면 KEY2 런처의 앱 아이콘에 점과 개수가 뜹니다.")},
    };
    private static final float[] SECONDS = {6f, 5f, 4.5f, 5.5f, 5f, 4.6f, 5.4f, 4.8f, 5f};
    private static final String[] ROWS = {Tr.t("네트워크 및 인터넷"), Tr.t("연결된 기기"), Tr.t("앱"), Tr.t("알림"), Tr.t("배터리"), Tr.t("저장용량"), Tr.t("소리 및 진동"),
            Tr.t("디스플레이"), Tr.t("배경화면 및 스타일"), Tr.t("접근성"), Tr.t("보안 및 개인정보"), Tr.t("위치"), Tr.t("시스템")};
    private static final int[] ROW_COLORS = {0xFF8AB4F8, 0xFF81C995, 0xFFF28B82, 0xFFFDD663, 0xFF78D9EC, 0xFFC58AF9,
            0xFFFCAD70, 0xFF8AB4F8, 0xFFF6AEA9, 0xFF81C995, 0xFFFDD663, 0xFF78D9EC, 0xFFC58AF9};

    private final Bitmap device;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint captionTitle = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint captionBody = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Rect dst = new Rect();
    private final Path arrow = new Path();
    private final float density;
    private final int onSurface, onSurfaceVariant, accent;
    private final boolean caption;
    private int[] scenes;
    private int index, scene;
    private long startMs = SystemClock.uptimeMillis();
    private float scale = 1f, offX, offY, captionX;
    private StaticLayout title, body;
    private boolean shown;

    public DemoView(Context context, int[] scenes, boolean caption) {
        super(context);
        this.onSurface = io.github.moooooomin.key2.common.ui.M3.color(context, com.google.android.material.R.attr.colorOnSurface);
        this.onSurfaceVariant = io.github.moooooomin.key2.common.ui.M3.color(context, com.google.android.material.R.attr.colorOnSurfaceVariant);
        this.accent = io.github.moooooomin.key2.common.ui.M3.color(context, com.google.android.material.R.attr.colorPrimary);
        this.caption = caption;
        this.scenes = scenes;
        this.scene = scenes[0];
        density = getResources().getDisplayMetrics().density;
        device = BitmapFactory.decodeResource(getResources(), R.drawable.key2_device);
        captionTitle.setTextSize(17 * density);
        captionTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        captionTitle.setColor(onSurface);
        captionBody.setTextSize(14 * density);
        captionBody.setColor(onSurfaceVariant);
        // An arrow pointer with its tip at (0, 0), in screen dp.
        arrow.moveTo(0, 0);
        arrow.lineTo(0, 17.5f);
        arrow.lineTo(4.5f, 13.3f);
        arrow.lineTo(7.7f, 20.5f);
        arrow.lineTo(10.9f, 19.1f);
        arrow.lineTo(7.8f, 12.1f);
        arrow.lineTo(13.5f, 12.1f);
        arrow.close();
        setOnClickListener(v -> next());
        setContentDescription(Tr.t("사용법 그림. 누르면 다음 장면"));
    }

    /** Shows these scenes from the first. */
    public void setScenes(int[] scenes) {
        this.scenes = scenes;
        index = 0;
        scene = scenes[0];
        startMs = SystemClock.uptimeMillis();
        layoutCaption(getWidth());
        invalidate();
    }

    private void next() {
        index = (index + 1) % scenes.length;
        scene = scenes[index];
        startMs = SystemClock.uptimeMillis();
        layoutCaption(getWidth());
        invalidate();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        shown = isVisible;
        if (isVisible) invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        if (caption) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), Math.round(300 * density));
        } else {
            super.onMeasure(widthSpec, heightSpec);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        scale = caption ? h / IMG_H : Math.min(w / IMG_W, h / IMG_H);
        offX = caption ? 0 : (w - IMG_W * scale) / 2f;
        offY = caption ? 0 : (h - IMG_H * scale) / 2f;
        captionX = IMG_W * scale + 20 * density;
        layoutCaption(w);
    }

    private void layoutCaption(int w) {
        if (!caption) {
            return;
        }
        int width = Math.max(1, Math.round(w - captionX));
        String[] s = CAPTIONS[scene];
        title = StaticLayout.Builder.obtain(s[0], 0, s[0].length(), captionTitle, width).build();
        body = StaticLayout.Builder.obtain(s[1], 0, s[1].length(), captionBody, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0, 1.15f).build();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long elapsed = SystemClock.uptimeMillis() - startMs;
        float total = SECONDS[scene] * 1000f;
        if (elapsed > total * 2 && scenes.length > 1) {
            next();   // each scene plays twice, then the next
            elapsed = 0;
        }
        float t = (elapsed % total) / total;

        canvas.save();
        canvas.translate(offX, offY);
        canvas.scale(scale, scale);
        dst.set(0, 0, (int) IMG_W, (int) IMG_H);
        canvas.drawBitmap(device, null, dst, bitmapPaint);
        canvas.save();
        canvas.clipRect(SCREEN);
        switch (scene) {
            case POINTER: pointerScene(canvas, t); break;
            case SCROLL: scrollScene(canvas, t); break;
            case SPEED_TOGGLE: speedScene(canvas, t); break;
            case TEXT_CURSOR: textScene(canvas, t); break;
            case IME: imeScene(canvas, t); break;
            case SHORTCUT: shortcutScene(canvas, t); break;
            case COMMAND: commandScene(canvas, t); break;
            case DOTS: dotsScene(canvas, t); break;
            default: expandScene(canvas, t); break;
        }
        canvas.restore();
        keyboardLayer(canvas, t);
        canvas.restore();

        // Caption and scene dots beside the phone.
        if (caption && title != null) {
            canvas.save();
            canvas.translate(captionX, getHeight() * 0.28f);
            title.draw(canvas);
            canvas.translate(0, title.getHeight() + 8 * density);
            body.draw(canvas);
            canvas.translate(0, body.getHeight() + 18 * density);
            for (int i = 0; i < scenes.length; i++) {
                p.setColor(i == index ? accent : (onSurfaceVariant & 0x00FFFFFF) | 0x55000000);
                float w = i == index ? 18 * density : 7 * density;
                float x = i * 13 * density + (i > index ? 11 * density : 0);
                r.set(x, 0, x + w, 7 * density);
                canvas.drawRoundRect(r, 3.5f * density, 3.5f * density, p);
            }
            canvas.restore();
        }
        if (shown) postInvalidateOnAnimation();
    }

    // ----- scenes (t runs 0..1 and loops) -----

    private float listOffset;

    /** A finger slides on the keys, the pointer follows; a tap presses the row under it. */
    private void pointerScene(Canvas c, float t) {
        listOffset = 0;
        settingsList(c, 0f, t > 0.66f && t < 0.86f ? 3 : -1, bump(t, 0.66f, 0.86f));
        float m = ease(seg(t, 0.08f, 0.55f));
        float px = SCREEN.left + u(120) + m * u(110), py = SCREEN.top + u(330) - m * u(70);
        pointer(c, px, py, t > 0.66f && t < 0.72f ? 0.85f : 1f);
    }

    /** Two fingers slide up: the list follows them and glides on after they lift. */
    private void scrollScene(Canvas c, float t) {
        float drag = ease(seg(t, 0.12f, 0.5f)) * u(260);
        float glide = (1f - (float) Math.pow(1f - seg(t, 0.5f, 0.85f), 3)) * u(170);
        settingsList(c, drag + glide, -1, 0f);
        pointer(c, SCREEN.left + u(260), SCREEN.top + u(420), 1f);
    }

    /** Speed key twice: a toast says the cursor mode is on and the pointer appears. */
    private void speedScene(Canvas c, float t) {
        settingsList(c, 0f, -1, 0f);
        float on = seg(t, 0.4f, 0.5f);
        if (on > 0f) {
            pointer(c, SCREEN.left + u(200), SCREEN.top + u(300), 1f, on);
            float toast = on * (1f - seg(t, 0.85f, 0.95f));
            p.setColor(Color.argb((int) (235 * toast), 60, 64, 67));
            r.set(SCREEN.centerX() - u(90), SCREEN.bottom - u(110), SCREEN.centerX() + u(90), SCREEN.bottom - u(76));
            c.drawRoundRect(r, u(17), u(17), p);
            label(c, Tr.t("터치패드: 커서"), SCREEN.centerX(), r.centerY() + u(5), u(14), Color.argb((int) (255 * toast), 255, 255, 255), true);
        }
    }

    /** Typing a message: Speed held, the finger slides and the text cursor steps through the word. */
    private void textScene(Canvas c, float t) {
        p.setColor(0xFF1F1F1F);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, Tr.t("메시지"), SCREEN.left + u(56), SCREEN.top + u(24 + 36), u(20), 0xFFE3E3E3, false);
        // a received and a sent bubble
        bubble(c, false, Tr.t("몇 시에 볼까요?"), SCREEN.top + u(110));
        bubble(c, true, Tr.t("3시 어때요"), SCREEN.top + u(160));
        // the compose field
        p.setColor(0xFF2D2F31);
        r.set(SCREEN.left + u(12), SCREEN.bottom - u(70), SCREEN.right - u(60), SCREEN.bottom - u(22));
        c.drawRoundRect(r, u(24), u(24), p);
        String msg = Tr.t("내일 3시에 만나요");
        float tx = r.left + u(18), ty = r.centerY() + u(6);
        label(c, msg, tx, ty, u(16), 0xFFE3E3E3, false);
        // the caret: from the end, back four characters, then forward two
        int back = Math.round(4 * ease(seg(t, 0.2f, 0.5f)));
        int fwd = Math.round(2 * ease(seg(t, 0.6f, 0.78f)));
        int pos = msg.length() - back + fwd;
        text.setTextSize(u(16));
        float cx = tx + text.measureText(msg, 0, pos);
        boolean blink = (int) (t * 9) % 2 == 0 || (t > 0.18f && t < 0.8f);
        if (blink) {
            p.setColor(accent);
            r.set(cx, ty - u(16), cx + u(2), ty + u(4));
            c.drawRect(r, p);
        }
        p.setColor(accent);
        c.drawCircle(SCREEN.right - u(34), SCREEN.bottom - u(46), u(20), p);
    }

    /** Typing in a message: Shift + Space switches the language, and the status bar shows KR or EN. */
    private void imeScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        boolean en = (t > 0.32f && t < 0.72f);
        String lang = en ? "EN" : "KR";
        float pop = Math.max(bump(t, 0.3f, 0.45f), bump(t, 0.7f, 0.85f));
        p.setColor(accent);
        r.set(SCREEN.left + u(56), SCREEN.top + u(4), SCREEN.left + u(56) + u(26 + 6 * pop), SCREEN.top + u(20 + 2 * pop));
        c.drawRoundRect(r, u(4), u(4), p);
        label(c, lang, r.centerX(), r.bottom - u(4.5f), u(11 + 2 * pop), 0xFF1F1F1F, true);
        String typed = en ? "see you" : Tr.t("내일 봐요");
        composeText(c, typed.substring(0, Math.min(typed.length(), (int) (seg(t, en ? 0.45f : 0.05f, en ? 0.62f : 0.22f) * typed.length() + 0.99f))));
    }

    /** Speed + M from anywhere: the map app opens. */
    private void shortcutScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        composeText(c, "");
        float open = ease(seg(t, 0.4f, 0.62f)) * (1f - seg(t, 0.9f, 1f));
        if (open > 0f) {
            float cx = SCREEN.centerX(), cy = SCREEN.centerY();
            float rad = open * (float) Math.hypot(SCREEN.width(), SCREEN.height()) / 2f;
            p.setColor(0xFF1E8E3E);
            c.save();
            c.clipRect(SCREEN);
            c.drawCircle(cx, cy, rad, p);
            c.restore();
            label(c, Tr.t("지도"), cx, cy + u(10), u(30) * Math.min(1f, open * 1.4f), Color.argb((int) (255 * open), 255, 255, 255), true);
        }
        if (t > 0.18f && t < 0.42f) {
            chip(c, "Speed + M", SCREEN.centerX(), SCREEN.bottom - u(130));
        }
    }

    /** Speed + Space opens the command palette; typing finds the app. */
    private void commandScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        composeText(c, "");
        float open = ease(seg(t, 0.14f, 0.26f)) * (1f - seg(t, 0.9f, 0.98f));
        if (open <= 0f) return;
        p.setColor(Color.argb((int) (140 * open), 0, 0, 0));
        c.drawRect(SCREEN, p);
        p.setColor(Color.argb((int) (255 * open), 43, 45, 48));
        r.set(SCREEN.left + u(16), SCREEN.top + u(80), SCREEN.right - u(16), SCREEN.top + u(80) + u(56 + 52 * 3));
        c.drawRoundRect(r, u(24), u(24), p);
        String q = Tr.t("지도").substring(0, Math.min(2, (int) (seg(t, 0.34f, 0.5f) * 2.99f)));
        label(c, q.isEmpty() ? Tr.t("앱 · 연락처 · 설정 · 계산 · 웹") : q, r.left + u(24), r.top + u(36), u(17),
                q.isEmpty() ? 0xFF9AA0A6 : 0xFFE3E3E3, false);
        if (!q.isEmpty()) {
            String[] rows = {Tr.t("지도"), Tr.t("지도에서 '지도' 검색"), Tr.t("웹에서 '지도' 검색")};
            for (int i = 0; i < 3; i++) {
                float y = r.top + u(56 + 52 * i);
                if (i == 0 && t > 0.6f) {
                    p.setColor(0x33FFFFFF);
                    c.drawRect(r.left, y, r.right, y + u(52), p);
                }
                p.setColor(i == 0 ? 0xFF1E8E3E : 0xFF5F6368);
                c.drawCircle(r.left + u(36), y + u(26), u(13), p);
                label(c, rows[i], r.left + u(64), y + u(32), u(16), 0xFFE3E3E3, false);
            }
        }
    }

    /** ":웃음" and a space turn into the emoji. */
    private void expandScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        String full = Tr.t(":웃음");
        String shown = t < 0.6f ? full.substring(0, Math.min(full.length(), (int) (seg(t, 0.08f, 0.55f) * full.length() + 0.99f))) : "😄 ";
        composeText(c, seg(t, 0.08f, 0.55f) > 0f || t >= 0.6f ? shown : "");
    }

    /** A notification comes in: a banner drops down, and the app's icon on the home screen gets a count. */
    private void dotsScene(Canvas c, float t) {
        p.setColor(0xFF2B3A55);
        c.drawRect(SCREEN, p);
        statusBar(c);
        String[] names = {Tr.t("메시지"), Tr.t("전화"), Tr.t("카메라"), Tr.t("사진"), Tr.t("메일"), Tr.t("지도"), Tr.t("캘린더"), Tr.t("설정")};
        int[] colors = {0xFF1A73E8, 0xFF34A853, 0xFF5F6368, 0xFFFBBC04, 0xFFEA4335, 0xFF1E8E3E, 0xFF4285F4, 0xFF757575};
        float cw = SCREEN.width() / 4f;
        for (int i = 0; i < names.length; i++) {
            float cx = SCREEN.left + cw * (i % 4 + 0.5f), cy = SCREEN.top + u(260) + (i / 4) * u(96);
            p.setColor(colors[i]);
            c.drawCircle(cx, cy, u(24), p);
            label(c, names[i], cx, cy + u(44), u(12), Color.WHITE, true);
            int count = i == 0 ? (t > 0.42f ? (t > 0.72f ? 2 : 1) : 0) : i == 4 ? (t > 0.5f ? 3 : 0) : 0;
            if (count > 0) {
                float pop = i == 0 ? Math.max(bump(t, 0.42f, 0.52f), bump(t, 0.72f, 0.82f)) : bump(t, 0.5f, 0.6f);
                float br = u(10 + 3 * pop);
                p.setColor(accent);
                c.drawCircle(cx + u(18), cy - u(18), br, p);
                label(c, String.valueOf(count), cx + u(18), cy - u(18) + u(4.5f), u(12), 0xFF1F1F1F, true);
            }
        }
        float banner = ease(seg(t, 0.12f, 0.24f)) * (1f - ease(seg(t, 0.36f, 0.46f)));
        if (banner > 0f) {
            float y = SCREEN.top + u(30) - u(80) * (1f - banner);
            p.setColor(0xF0303134);
            r.set(SCREEN.left + u(10), y, SCREEN.right - u(10), y + u(64));
            c.drawRoundRect(r, u(20), u(20), p);
            p.setColor(0xFF1A73E8);
            c.drawCircle(r.left + u(30), r.centerY(), u(14), p);
            label(c, Tr.t("민지"), r.left + u(54), r.top + u(26), u(14), 0xFFE3E3E3, false);
            label(c, Tr.t("오늘 저녁 어때요?"), r.left + u(54), r.top + u(47), u(13), 0xFFBDC1C6, false);
        }
    }

    private void messageScreen(Canvas c, String unused, float unusedK) {
        p.setColor(0xFF1F1F1F);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, Tr.t("메시지"), SCREEN.left + u(56), SCREEN.top + u(24 + 36), u(20), 0xFFE3E3E3, false);
        bubble(c, false, Tr.t("몇 시에 볼까요?"), SCREEN.top + u(110));
        bubble(c, true, Tr.t("3시 어때요"), SCREEN.top + u(160));
    }

    /** The compose field with this text and a caret after it. */
    private void composeText(Canvas c, String s) {
        p.setColor(0xFF2D2F31);
        r.set(SCREEN.left + u(12), SCREEN.bottom - u(70), SCREEN.right - u(60), SCREEN.bottom - u(22));
        c.drawRoundRect(r, u(24), u(24), p);
        float tx = r.left + u(18), ty = r.centerY() + u(6);
        label(c, s.isEmpty() ? Tr.t("메시지 입력") : s, tx, ty, u(16), s.isEmpty() ? 0xFF9AA0A6 : 0xFFE3E3E3, false);
        text.setTextSize(u(16));
        float cx = tx + (s.isEmpty() ? 0 : text.measureText(s));
        p.setColor(accent);
        c.drawRect(cx, ty - u(16), cx + u(2), ty + u(4), p);
        c.drawCircle(SCREEN.right - u(34), SCREEN.bottom - u(46), u(20), p);
    }

    private void chip(Canvas c, String s, float cx, float cy) {
        text.setTextSize(u(14));
        float w = text.measureText(s) + u(28);
        p.setColor(0xF0E8EAED);
        r.set(cx - w / 2f, cy - u(16), cx + w / 2f, cy + u(16));
        c.drawRoundRect(r, u(16), u(16), p);
        label(c, s, cx, cy + u(5), u(14), 0xFF202124, true);
    }

    /** Fingers, key highlights and the Speed key, drawn over the keyboard. */
    private void keyboardLayer(Canvas c, float t) {
        switch (scene) {
            case POINTER: {
                if (t > 0.04f && t < 0.6f) {
                    float m = ease(seg(t, 0.08f, 0.55f));
                    finger(c, 330 + m * 230, 1760 - m * 150, 1f);
                }
                if (t > 0.62f && t < 0.76f) {
                    finger(c, 560, 1610, t < 0.69f ? 0.82f : 1f);   // tap
                }
                break;
            }
            case SCROLL: {
                if (t > 0.08f && t < 0.52f) {
                    float m = ease(seg(t, 0.12f, 0.5f));
                    finger(c, 400, 1830 - m * 300, 1f);
                    finger(c, 560, 1830 - m * 300, 1f);
                }
                break;
            }
            case SPEED_TOGGLE:
                speedKey(c, Math.max(bump(t, 0.1f, 0.2f), bump(t, 0.26f, 0.36f)));
                break;
            case IME: {
                float press = Math.max(bump(t, 0.25f, 0.4f), bump(t, 0.65f, 0.8f));
                glow(c, SHIFT, press);
                glow(c, SPACE, press);
                break;
            }
            case SHORTCUT: {
                boolean held = t > 0.12f && t < 0.5f;
                speedKey(c, held ? 1f : 0f);
                key(c, 2, 7, bump(t, 0.25f, 0.45f));   // M
                break;
            }
            case COMMAND: {
                speedKey(c, bump(t, 0.06f, 0.24f) > 0f ? 1f : 0f);
                glow(c, SPACE, bump(t, 0.1f, 0.22f));
                // then "지도" typed
                key(c, 2, 7, bump(t, 0.38f, 0.46f));
                break;
            }
            case DOTS:
                break;   // nothing on the keyboard
            case EXPAND: {
                float k = seg(t, 0.08f, 0.55f);
                int typed = (int) (k * 4.99f);
                if (k > 0f && k < 1f) key(c, typed == 0 ? 1 : 0, typed == 0 ? 6 : 5 + typed % 3, 0.8f);
                glow(c, SPACE, bump(t, 0.58f, 0.68f));
                break;
            }
            default: {
                boolean held = t > 0.12f && t < 0.84f;
                speedKey(c, held ? 1f : 0f);
                if (held) {
                    finger(c, 820, 1850, 1f);   // the other thumb holds Speed
                    float x = 560 - ease(seg(t, 0.2f, 0.5f)) * 220 + ease(seg(t, 0.6f, 0.78f)) * 110;
                    finger(c, x, 1620, 1f);
                }
                break;
            }
        }
    }

    // ----- screen content -----

    private void statusBar(Canvas c) {
        label(c, "12:30", SCREEN.left + u(16), SCREEN.top + u(17), u(13), 0xFFE3E3E3, false);
        p.setColor(0xFFE3E3E3);
        r.set(SCREEN.right - u(34), SCREEN.top + u(7), SCREEN.right - u(14), SCREEN.top + u(17));
        c.drawRoundRect(r, u(2), u(2), p);   // battery
        c.drawCircle(SCREEN.right - u(48), SCREEN.top + u(12), u(4.5f), p);   // signal dot
    }

    /** A settings-style list, scrolled by {@code offset}; row {@code pressed} shows a ripple of {@code press}. */
    private void settingsList(Canvas c, float offset, int pressed, float press) {
        p.setColor(0xFF1F1F1F);
        c.drawRect(SCREEN, p);
        float rowH = u(64), top = SCREEN.top + u(100) - offset;
        for (int i = 0; i < ROWS.length; i++) {
            float y = top + i * rowH;
            if (y + rowH < SCREEN.top || y > SCREEN.bottom) continue;
            if (i == pressed && press > 0f) {
                p.setColor(Color.argb((int) (70 * press), 255, 255, 255));
                r.set(SCREEN.left + u(8), y + u(4), SCREEN.right - u(8), y + rowH - u(4));
                c.drawRoundRect(r, u(16), u(16), p);
            }
            p.setColor(ROW_COLORS[i]);
            c.drawCircle(SCREEN.left + u(36), y + rowH / 2f, u(12), p);
            label(c, ROWS[i], SCREEN.left + u(68), y + rowH / 2f + u(6), u(17), 0xFFE3E3E3, false);
        }
        // the large title and the status bar stay on top
        p.setColor(0xFF1F1F1F);
        r.set(SCREEN.left, SCREEN.top, SCREEN.right, SCREEN.top + u(92));
        c.drawRect(r, p);
        statusBar(c);
        label(c, Tr.t("설정"), SCREEN.left + u(20), SCREEN.top + u(74), u(30), 0xFFE3E3E3, false);
    }

    private void bubble(Canvas c, boolean mine, String s, float y) {
        text.setTextSize(u(15));
        float w = text.measureText(s) + u(28);
        float x = mine ? SCREEN.right - u(14) - w : SCREEN.left + u(14);
        p.setColor(mine ? 0xFF0B57D0 : 0xFF303134);
        r.set(x, y, x + w, y + u(38));
        c.drawRoundRect(r, u(19), u(19), p);
        label(c, s, x + u(14), y + u(25), u(15), Color.WHITE, false);
    }

    private void pointer(Canvas c, float x, float y, float size) {
        pointer(c, x, y, size, 1f);
    }

    private void pointer(Canvas c, float x, float y, float size, float alpha) {
        c.save();
        c.translate(x, y);
        c.scale(U * size, U * size);
        p.setColor(Color.argb((int) (255 * alpha), 255, 255, 255));
        c.drawPath(arrow, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(Color.argb((int) (230 * alpha), 0, 0, 0));
        c.drawPath(arrow, p);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    // ----- keyboard -----

    private void finger(Canvas c, float x, float y, float size) {
        p.setColor(0x66FFFFFF);
        c.drawCircle(x, y, 54 * size, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5);
        p.setColor(0xFF8AB4FF);
        c.drawCircle(x, y, 54 * size, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void speedKey(Canvas c, float amount) {
        glow(c, SPEED, amount);
    }

    /** A key face lit up by {@code amount} (0..1). */
    private void glow(Canvas c, RectF k, float amount) {
        if (amount <= 0f) return;
        r.set(k.left + 4, k.top + 12, k.right - 8, k.bottom - 4);
        p.setColor(Color.argb((int) (200 * amount), 138, 180, 255));
        c.drawRoundRect(r, 8, 8, p);
        r.inset(-10, -10);
        p.setColor(Color.argb((int) (110 * amount), 138, 180, 255));
        c.drawRoundRect(r, 16, 16, p);
    }

    private final RectF keyRect = new RectF();

    /** Letter key at row 0..2, column 0..9. */
    private void key(Canvas c, int row, int col, float amount) {
        float x = KEY_X0 + col * KEY_PITCH, y = ROW_Y[row];
        keyRect.set(x, y, x + KEY_W, y + KEY_H);
        glow(c, keyRect, amount);
    }

    private void label(Canvas c, String s, float x, float y, float size, int color, boolean center) {
        text.setTextSize(size);
        text.setColor(color);
        text.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
        c.drawText(s, x, y, text);
        text.setTextAlign(Paint.Align.LEFT);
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
}
