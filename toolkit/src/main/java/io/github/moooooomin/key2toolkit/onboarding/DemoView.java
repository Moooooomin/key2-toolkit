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
            COMMAND = 6, EXPAND = 7, DOTS = 8, APP_KEYS = 9, PC_LAYER = 10, STICKY = 11, SELECT = 12, PEEK = 13,
            SHADE = 14, HUB = 15, REMAP = 16;
    /** Every scene, for an overview. */
    public static final int[] ALL = {IME, SHORTCUT, COMMAND, APP_KEYS, PC_LAYER, POINTER, SCROLL, TEXT_CURSOR, SELECT,
            STICKY, EXPAND, PEEK, HUB, SHADE, DOTS};
    /** The touch pad's scenes, in order. */
    public static final int[] TOUCHPAD = {POINTER, SCROLL, SPEED_TOGGLE, TEXT_CURSOR, SELECT};
    /** Keys inside apps: single keys and the PC key layer. */
    public static final int[] APP_KEY_SCENES = {APP_KEYS, PC_LAYER};
    /** Key helpers: sticky Shift, selecting, remapping, Peek. */
    public static final int[] TWEAK_SCENES = {STICKY, SELECT, REMAP, PEEK};

    // Geometry of the illustration (key2-illustration.js, drawn 966 x 2000 with 6 units of margin).
    private static final float IMG_W = 966f, IMG_H = 2000f;
    private static final RectF SCREEN = new RectF(58, 115, 906, 1377);
    private static final float[] ROW_Y = {1502, 1605, 1707, 1810};
    private static final float KEY_X0 = 30, KEY_PITCH = 90.2f, KEY_W = 87, KEY_H = 83;
    private static final RectF SPEED = new RectF(733, 1810, 840, 1893);
    private static final RectF SHIFT = new RectF(121, 1810, 228, 1893);
    private static final RectF SPACE = new RectF(341, 1810, 619, 1893);
    private static final RectF SYM = new RectF(623, 1810, 730, 1893);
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
            {Tr.t("앱별 키"), Tr.t("입력 중이 아닐 때 Space를 누르면 한 화면 내려가고, T는 맨 위, B는 맨 아래로 갑니다. 앱마다 켜고 끄거나 키를 바꿀 수 있습니다.")},
            {Tr.t("PC 키 레이어"), Tr.t("Sym을 누른 채 W A S D는 방향키, Q는 Esc, E는 Tab, R/F는 Page Up/Down입니다. 터미널 · 문서 · 원격 앱에서 편합니다.")},
            {Tr.t("한 번 눌러 고정"), Tr.t("Shift를 톡 누르면 다음 글자 하나가 대문자가 되고, 두 번 누르면 고정됩니다. 화면 위에 ⇧ 표시가 뜹니다. Alt도 같습니다.")},
            {Tr.t("Shift + 쓸기로 선택"), Tr.t("글자를 입력하는 중에 Shift를 누른 채 키보드를 쓸면 글자가 선택됩니다.")},
            {Tr.t("Peek"), Tr.t("입력 중이 아닐 때 Speed 키만 누르고 있으면 최근 알림이 잠깐 뜨고, 떼면 사라집니다.")},
            {Tr.t("프라이버시 셰이드"), Tr.t("화면을 어둡게 가리고 띠 하나만 보이게 해서 옆 사람이 못 보게 합니다. 오른쪽 손잡이로 띠를 옮깁니다.")},
            {Tr.t("키보드 허브"), Tr.t("런처 생산성 탭의 '알림'에서 J/K로 고르고 Enter로 열고, R로 그 자리에서 답장합니다.")},
            {Tr.t("키 바꾸기"), Tr.t("잘 안 쓰는 키(예: $)를 오른쪽 Shift나 Esc 같은 다른 키로 바꿉니다.")},
    };
    private static final float[] SECONDS = {6f, 5f, 4.5f, 5.5f, 5f, 4.6f, 5.4f, 4.8f, 5f, 6.4f, 6f, 6f, 5f, 5f, 5.4f, 6.4f, 4.6f};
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
            case APP_KEYS: appKeysScene(canvas, t); break;
            case PC_LAYER: pcLayerScene(canvas, t); break;
            case STICKY: stickyScene(canvas, t); break;
            case SELECT: selectScene(canvas, t); break;
            case PEEK: peekScene(canvas, t); break;
            case SHADE: shadeScene(canvas, t); break;
            case HUB: hubScene(canvas, t); break;
            case REMAP: remapScene(canvas, t); break;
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

    // ----- the newer features -----

    /** A long web page: Space goes one screen down (twice), then T jumps back to the top. */
    private void appKeysScene(Canvas c, float t) {
        float page = SCREEN.height() - u(120);
        float down = ease(seg(t, 0.14f, 0.26f)) * page + ease(seg(t, 0.4f, 0.52f)) * page;
        float offset = down * (1f - ease(seg(t, 0.66f, 0.74f)));
        article(c, offset);
        if (t > 0.12f && t < 0.56f) chip(c, Tr.t("Space → 한 화면 아래"), SCREEN.centerX(), SCREEN.bottom - u(40));
        if (t > 0.62f && t < 0.92f) chip(c, Tr.t("T → 맨 위"), SCREEN.centerX(), SCREEN.bottom - u(40));
    }

    /** Sym held: S, S moves the selection down, W up, Q (Esc) closes the menu. */
    private void pcLayerScene(Canvas c, float t) {
        settingsList(c, 0f, -1, 0f);
        int row = 2 + (t > 0.27f ? 1 : 0) + (t > 0.43f ? 1 : 0) - (t > 0.61f ? 1 : 0);
        float closing = ease(seg(t, 0.77f, 0.86f));
        if (closing < 1f) {
            float rowH = u(64), y = SCREEN.top + u(100) + row * rowH;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u(2.5f));
            p.setColor(Color.argb((int) (255 * (1f - closing)), Color.red(accent), Color.green(accent), Color.blue(accent)));
            r.set(SCREEN.left + u(8), y + u(4), SCREEN.right - u(8), y + rowH - u(4));
            c.drawRoundRect(r, u(16), u(16), p);
            p.setStyle(Paint.Style.FILL);
        }
        String label = t > 0.72f ? "Sym + Q → Esc" : t > 0.56f ? "Sym + W → ↑" : t > 0.22f ? "Sym + S → ↓" : null;
        if (label != null && t < 0.92f) chip(c, label, SCREEN.centerX(), SCREEN.bottom - u(40));
    }

    /** Shift tapped once: the next letter is a capital; tapped twice: locked. A badge shows it. */
    private void stickyScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        String typed = t > 0.88f ? "Hi OK" : t > 0.78f ? "Hi O" : t > 0.48f ? "Hi " : t > 0.4f ? "Hi" : t > 0.3f ? "H" : "";
        composeText(c, typed);
        String badge = t > 0.66f ? Tr.t("⇧ 고정") : t > 0.16f && t < 0.3f ? "⇧" : null;
        if (badge != null) {
            text.setTextSize(u(13));
            float w = text.measureText(badge) + u(22);
            p.setColor(0xCC1F2937);
            r.set(SCREEN.centerX() - w / 2f, SCREEN.top + u(30), SCREEN.centerX() + w / 2f, SCREEN.top + u(54));
            c.drawRoundRect(r, u(12), u(12), p);
            label(c, badge, SCREEN.centerX(), r.bottom - u(7), u(13), Color.WHITE, true);
        }
    }

    /** Shift held while typing, a finger slides left: the text gets selected. */
    private void selectScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        p.setColor(0xFF2D2F31);
        r.set(SCREEN.left + u(12), SCREEN.bottom - u(70), SCREEN.right - u(60), SCREEN.bottom - u(22));
        c.drawRoundRect(r, u(24), u(24), p);
        String msg = Tr.t("내일 3시에 만나요");
        float tx = r.left + u(18), ty = r.centerY() + u(6);
        text.setTextSize(u(16));
        int sel = Math.round(5 * ease(seg(t, 0.22f, 0.7f)));
        int from = Math.max(0, msg.length() - sel);
        if (sel > 0) {
            p.setColor((accent & 0x00FFFFFF) | 0xAA000000);
            c.drawRect(tx + text.measureText(msg, 0, from), ty - u(17), tx + text.measureText(msg), ty + u(5), p);
        }
        label(c, msg, tx, ty, u(16), 0xFFE3E3E3, false);
        p.setColor(accent);
        c.drawCircle(SCREEN.right - u(34), SCREEN.bottom - u(46), u(20), p);
        if (t > 0.2f && t < 0.9f) chip(c, Tr.t("Shift + 쓸기 → 선택"), SCREEN.centerX(), SCREEN.bottom - u(110));
    }

    /** The Speed key held alone: the newest notifications drop in; let go and they leave. */
    private void peekScene(Canvas c, float t) {
        homeIcons(c);
        float show = ease(seg(t, 0.24f, 0.32f)) * (1f - ease(seg(t, 0.76f, 0.84f)));
        if (show <= 0f) return;
        float y = SCREEN.top + u(32) - u(30) * (1f - show);
        p.setColor(Color.argb((int) (255 * show), 32, 35, 39));
        r.set(SCREEN.left + u(12), y, SCREEN.right - u(12), y + u(150));
        c.drawRoundRect(r, u(18), u(18), p);
        int a = (int) (255 * show);
        label(c, Tr.t("최근 알림"), r.left + u(16), r.top + u(22), u(11), Color.argb(a, 154, 164, 178), false);
        notificationRow(c, r.left + u(16), r.top + u(40), 0xFF1A73E8, Tr.t("민지"), Tr.t("오늘 저녁 어때요?"), a);
        notificationRow(c, r.left + u(16), r.top + u(90), 0xFFEA4335, Tr.t("메일"), Tr.t("팀 회의"), a);
    }

    /** The privacy shade comes down, one band stays clear, the handle moves it, then it goes away. */
    private void shadeScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        composeText(c, Tr.t("내일 봐요"));
        float on = ease(seg(t, 0.1f, 0.22f)) * (1f - ease(seg(t, 0.84f, 0.94f)));
        if (on <= 0f) return;
        float center = SCREEN.top + u(150) + ease(seg(t, 0.46f, 0.7f)) * u(300);
        float half = u(70), soft = u(18);
        int dark = Color.argb((int) (225 * on), 0, 0, 0);
        p.setColor(dark);
        c.drawRect(SCREEN.left, SCREEN.top, SCREEN.right, center - half - soft, p);
        c.drawRect(SCREEN.left, center + half + soft, SCREEN.right, SCREEN.bottom, p);
        p.setShader(new android.graphics.LinearGradient(0, center - half - soft, 0, center - half, dark, dark & 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(SCREEN.left, center - half - soft, SCREEN.right, center - half, p);
        p.setShader(new android.graphics.LinearGradient(0, center + half, 0, center + half + soft, dark & 0x00FFFFFF, dark, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(SCREEN.left, center + half, SCREEN.right, center + half + soft, p);
        p.setShader(null);
        p.setColor(Color.argb((int) (190 * on), 255, 255, 255));
        r.set(SCREEN.right - u(14), center - u(32), SCREEN.right - u(6), center + u(32));
        c.drawRoundRect(r, u(4), u(4), p);
        if (t > 0.42f && t < 0.74f) finger(c, SCREEN.right - u(10), center, 0.8f);
    }

    /** The launcher's notification tab: J, J moves down, R opens a reply, Enter sends it. */
    private void hubScene(Canvas c, float t) {
        p.setColor(0xFF211F26);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, Tr.t("생산성 탭"), SCREEN.left + u(20), SCREEN.top + u(62), u(20), 0xFFE6E1E5, false);
        String[] tabs = {Tr.t("알림"), Tr.t("일정"), Tr.t("할 일"), Tr.t("연락처")};
        float tw = (SCREEN.width() - u(32)) / 4f;
        for (int i = 0; i < 4; i++) {
            r.set(SCREEN.left + u(16) + i * tw, SCREEN.top + u(80), SCREEN.left + u(16) + (i + 1) * tw, SCREEN.top + u(112));
            p.setColor(i == 0 ? 0xFF4A4458 : 0xFF2B2930);
            c.drawRoundRect(r, u(16), u(16), p);
            label(c, tabs[i], r.centerX(), r.centerY() + u(5), u(13), 0xFFE6E1E5, true);
        }
        int sel = (t > 0.18f ? 1 : 0) + (t > 0.32f ? 1 : 0);
        String[][] items = {{Tr.t("메일"), Tr.t("팀 회의")}, {Tr.t("메시지"), Tr.t("택배 찾기")}, {Tr.t("민지"), Tr.t("오늘 저녁 어때요?")}};
        int[] colors = {0xFFEA4335, 0xFF34A853, 0xFF1A73E8};
        boolean reply = t > 0.46f && t < 0.84f;
        float y = SCREEN.top + u(130);
        for (int i = 0; i < 3; i++) {
            if (i == sel) {
                p.setColor(0x334A90E2);
                r.set(SCREEN.left + u(10), y - u(6), SCREEN.right - u(10), y + u(52) + (reply && i == sel ? u(48) : 0));
                c.drawRoundRect(r, u(14), u(14), p);
            }
            notificationRow(c, SCREEN.left + u(20), y, colors[i], items[i][0], items[i][1], 255);
            y += u(60);
            if (reply && i == sel) {
                p.setColor(0xFF2D2F31);
                r.set(SCREEN.left + u(56), y - u(6), SCREEN.right - u(20), y + u(34));
                c.drawRoundRect(r, u(18), u(18), p);
                String typed = Tr.t("좋아요").substring(0, Math.min(Tr.t("좋아요").length(), (int) (seg(t, 0.54f, 0.72f) * Tr.t("좋아요").length() + 0.99f)));
                label(c, typed.isEmpty() ? Tr.t("답장") : typed, r.left + u(14), r.centerY() + u(5), u(14),
                        typed.isEmpty() ? 0xFF9AA0A6 : 0xFFE3E3E3, false);
                y += u(48);
            }
        }
        if (t > 0.84f) chip(c, Tr.t("답장을 보냈습니다"), SCREEN.centerX(), SCREEN.bottom - u(40));
        else if (t < 0.46f) chip(c, "J/K · Enter · R", SCREEN.centerX(), SCREEN.bottom - u(40));
    }

    /** The $ key set to act as Shift: tapping it makes the next letter a capital. */
    private void remapScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        composeText(c, t > 0.46f ? "A" : "");
        if (t > 0.2f && t < 0.46f) {
            p.setColor(0xCC1F2937);
            r.set(SCREEN.centerX() - u(18), SCREEN.top + u(30), SCREEN.centerX() + u(18), SCREEN.top + u(54));
            c.drawRoundRect(r, u(12), u(12), p);
            label(c, "⇧", SCREEN.centerX(), r.bottom - u(7), u(13), Color.WHITE, true);
        }
        if (t > 0.1f && t < 0.9f) chip(c, Tr.t("$ 키 → Shift"), SCREEN.centerX(), SCREEN.bottom - u(110));
    }

    /** Lines of a web article scrolled by {@code offset}, with a scroll bar. */
    private void article(Canvas c, float offset) {
        p.setColor(0xFF202124);
        c.drawRect(SCREEN, p);
        float top = SCREEN.top + u(70) - offset;
        for (int i = 0; i < 70; i++) {
            float y = top + i * u(24);
            if (y < SCREEN.top + u(50) || y > SCREEN.bottom) continue;
            boolean heading = i % 11 == 0;
            float w = heading ? u(200) : u(300 + (i * 37 % 60));
            p.setColor(heading ? 0xFFE8EAED : 0xFF5F6368);
            r.set(SCREEN.left + u(20), y, SCREEN.left + u(20) + w, y + u(heading ? 14 : 9));
            c.drawRoundRect(r, u(4), u(4), p);
        }
        // the address bar and the status bar stay on top
        p.setColor(0xFF35363A);
        r.set(SCREEN.left, SCREEN.top, SCREEN.right, SCREEN.top + u(56));
        c.drawRect(r, p);
        statusBar(c);
        p.setColor(0xFF202124);
        r.set(SCREEN.left + u(14), SCREEN.top + u(26), SCREEN.right - u(14), SCREEN.top + u(50));
        c.drawRoundRect(r, u(12), u(12), p);
        label(c, "en.wikipedia.org", SCREEN.left + u(28), SCREEN.top + u(43), u(12), 0xFFBDC1C6, false);
        float total = 70 * u(24), view = SCREEN.height();
        float barH = view * view / total, barY = SCREEN.top + u(56) + (view - u(56) - barH) * Math.min(1f, offset / (total - view));
        p.setColor(0x88FFFFFF);
        r.set(SCREEN.right - u(5), barY, SCREEN.right - u(2), barY + barH);
        c.drawRoundRect(r, u(2), u(2), p);
    }

    /** A home screen with a few app icons. */
    private void homeIcons(Canvas c) {
        p.setColor(0xFF2B3A55);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, "12:30", SCREEN.centerX(), SCREEN.top + u(290), u(54), 0xFFFFFFFF, true);
        int[] colors = {0xFF1A73E8, 0xFF34A853, 0xFF5F6368, 0xFFEA4335};
        float cw = SCREEN.width() / 4f;
        for (int i = 0; i < 4; i++) {
            p.setColor(colors[i]);
            c.drawCircle(SCREEN.left + cw * (i + 0.5f), SCREEN.bottom - u(70), u(24), p);
        }
    }

    /** One notification: the app's colour, its name (bold) and a line of text. */
    private void notificationRow(Canvas c, float x, float y, int color, String who, String what, int alpha) {
        p.setColor((color & 0x00FFFFFF) | (alpha << 24));
        c.drawCircle(x + u(14), y + u(20), u(14), p);
        text.setFakeBoldText(true);
        label(c, who, x + u(38), y + u(16), u(14), Color.argb(alpha, 255, 255, 255), false);
        text.setFakeBoldText(false);
        label(c, what, x + u(38), y + u(36), u(13), Color.argb(alpha, 213, 217, 222), false);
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
            case SHADE:
                break;   // nothing on the keyboard
            case APP_KEYS:
                glow(c, SPACE, Math.max(bump(t, 0.12f, 0.24f), bump(t, 0.38f, 0.5f)));
                if (t > 0.12f && t < 0.24f || t > 0.38f && t < 0.5f) finger(c, SPACE.centerX(), SPACE.centerY(), 0.85f);
                key(c, 0, 4, bump(t, 0.64f, 0.76f));   // T
                if (t > 0.64f && t < 0.76f) finger(c, KEY_X0 + 4 * KEY_PITCH + KEY_W / 2, ROW_Y[0] + KEY_H / 2, 0.85f);
                break;
            case PC_LAYER: {
                boolean held = t > 0.1f && t < 0.86f;
                glow(c, SYM, held ? 1f : 0f);
                if (held) finger(c, SYM.centerX(), SYM.centerY(), 0.85f);   // one thumb holds Sym
                float s1 = bump(t, 0.22f, 0.32f), s2 = bump(t, 0.38f, 0.48f), w = bump(t, 0.56f, 0.66f), q = bump(t, 0.72f, 0.82f);
                key(c, 1, 1, Math.max(s1, s2));   // S
                key(c, 0, 1, w);                  // W
                key(c, 0, 0, q);                  // Q
                if (s1 > 0f || s2 > 0f) finger(c, KEY_X0 + KEY_PITCH + KEY_W / 2, ROW_Y[1] + KEY_H / 2, 0.85f);
                if (w > 0f) finger(c, KEY_X0 + KEY_PITCH + KEY_W / 2, ROW_Y[0] + KEY_H / 2, 0.85f);
                if (q > 0f) finger(c, KEY_X0 + KEY_W / 2, ROW_Y[0] + KEY_H / 2, 0.85f);
                break;
            }
            case STICKY: {
                glow(c, SHIFT, Math.max(bump(t, 0.1f, 0.18f), Math.max(bump(t, 0.52f, 0.58f), bump(t, 0.6f, 0.66f))));
                key(c, 1, 5, bump(t, 0.24f, 0.32f));   // H
                key(c, 0, 7, bump(t, 0.34f, 0.42f));   // I
                glow(c, SPACE, bump(t, 0.44f, 0.5f));
                key(c, 0, 8, bump(t, 0.72f, 0.8f));    // O
                key(c, 1, 7, bump(t, 0.82f, 0.9f));    // K
                break;
            }
            case SELECT: {
                boolean held = t > 0.1f && t < 0.82f;
                glow(c, SHIFT, held ? 1f : 0f);
                if (held) {
                    finger(c, SHIFT.centerX(), SHIFT.centerY(), 0.85f);
                    float x = 600 - ease(seg(t, 0.22f, 0.7f)) * 300;
                    finger(c, x, 1640, 1f);
                }
                break;
            }
            case PEEK: {
                boolean held = t > 0.14f && t < 0.76f;
                glow(c, SPEED, held ? 1f : 0f);
                if (held) finger(c, SPEED.centerX(), SPEED.centerY(), 0.85f);
                break;
            }
            case HUB: {
                key(c, 1, 6, Math.max(bump(t, 0.14f, 0.22f), bump(t, 0.28f, 0.36f)));   // J
                key(c, 0, 3, bump(t, 0.42f, 0.5f));   // R
                if (t > 0.54f && t < 0.72f) key(c, (int) (t * 40) % 2, 2 + (int) (t * 30) % 6, 0.8f);   // typing
                key(c, 2, 9, bump(t, 0.76f, 0.84f));   // Enter
                break;
            }
            case REMAP: {
                key(c, 2, 8, bump(t, 0.16f, 0.26f));   // $
                if (t > 0.16f && t < 0.26f) finger(c, KEY_X0 + 8 * KEY_PITCH + KEY_W / 2, ROW_Y[2] + KEY_H / 2, 0.85f);
                key(c, 1, 0, bump(t, 0.4f, 0.48f));    // A
                break;
            }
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
