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

    public static final int POINTER = 0, SCROLL = 1, SPEED_TOGGLE = 2, TEXT_CURSOR = 3, INDICATOR = 4, SHORTCUT = 5,
            COMMAND = 6, EXPAND = 7, DOTS = 8, APP_KEYS = 9, PC_LAYER = 10, STICKY = 11, SELECT = 12, PEEK = 13,
            SHADE = 14, HUB = 15, REMAP = 16, LANG_KEY = 17, CALC = 18, CONTACT = 19, ACCESSIBILITY = 20, SNIPPET = 21,
            RESTRICTED = 22, SHADE_PAD = 23, MACRO = 24, CLIP = 25, GLANCE = 26, TOKENS = 27, SHADE_AUTO = 28;
    /** Every feature's scene, for an overview. */
    public static final int[] ALL = {INDICATOR, LANG_KEY, SHORTCUT, COMMAND, APP_KEYS, PC_LAYER, POINTER, SCROLL, TEXT_CURSOR,
            SELECT, STICKY, EXPAND, PEEK, HUB, SHADE, DOTS, MACRO, CLIP, GLANCE};
    /** The touch pad's scenes, in order. */
    public static final int[] TOUCHPAD = {POINTER, SCROLL, SPEED_TOGGLE, TEXT_CURSOR, SELECT};
    /** Keys inside apps: single keys and the PC key layer. */
    public static final int[] APP_KEY_SCENES = {APP_KEYS, PC_LAYER};
    /** Key helpers: sticky Shift, selecting, remapping, Peek. */
    public static final int[] TWEAK_SCENES = {STICKY, SELECT, REMAP, PEEK};
    /** Speed key shortcuts and the command palette they open. */
    public static final int[] SPEED_SCENES = {SHORTCUT, COMMAND};
    /** The command palette: apps, arithmetic, contacts. */
    public static final int[] COMMAND_SCENES = {COMMAND, CALC, CONTACT};
    /** Text expansion: an emoji, a longer text, and places filled in (the date, the caret). */
    public static final int[] TEXT_SCENES = {EXPAND, SNIPPET, TOKENS};
    /** The privacy shade: its handle, (when set) the touch pad moving the band, and coming up by itself in chosen apps. */
    public static final int[] SHADE_SCENES = {SHADE, SHADE_PAD, SHADE_AUTO};
    /** One key for several steps, the copied texts, and the screen lighting up for a notification. */
    public static final int[] MORE_SCENES = {MACRO, CLIP, GLANCE};
    /** The keyboard Hub in the launcher and Peek, which shows the same notifications. */
    public static final int[] HUB_SCENES = {HUB, PEEK};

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
            {Tr.t("한/영 표시"), Tr.t("입력창을 눌러 키보드가 열리면 상단바 시계 옆에 KR이 뜨고, 언어를 바꾸면 EN으로 바뀝니다. 키보드를 닫으면 사라집니다.")},
            {Tr.t("Speed 키 단축키"), Tr.t("Speed 키를 누른 채 글자를 누르면 그 글자에 지정한 앱이 어디서든 열립니다.")},
            {Tr.t("명령창"), Tr.t("Speed + Space로 명령창을 열고 앱 · 연락처 · 설정 · 계산 · 웹 검색을 칩니다.")},
            {Tr.t("텍스트 확장"), Tr.t("':웃음'처럼 정해 둔 말을 치고 띄어쓰면 지정한 글로 바뀝니다.")},
            {Tr.t("런처 알림 점"), Tr.t("알림이 오면 KEY2 런처의 앱 아이콘에 점과 개수가 뜹니다.")},
            {Tr.t("앱별 키"), Tr.t("입력 중이 아닐 때 Space를 누르면 한 화면 내려가고, T는 맨 위, B는 맨 아래로 갑니다. 앱마다 켜고 끄거나 키를 바꿀 수 있습니다.")},
            {Tr.t("PC 키 레이어"), Tr.t("Sym을 누른 채 W A S D는 방향키, Q는 Esc, E는 Tab, R/F는 Page Up/Down입니다. 터미널 · 문서 · 원격 앱에서 편합니다.")},
            {Tr.t("한 번 눌러 고정"), Tr.t("Shift를 톡 누르면 다음 글자 하나가 대문자가 되고, 두 번 누르면 고정됩니다. 화면 위에 ⇧ 표시가 뜹니다. Alt도 같습니다.")},
            {Tr.t("Shift + 쓸기로 선택"), Tr.t("글자를 입력하는 중에 Shift를 누른 채 키보드를 쓸면 글자가 선택됩니다.")},
            {Tr.t("Peek"), Tr.t("입력 중이 아닐 때 Speed 키만 누르고 있으면 최근 알림이 잠깐 뜨고, 떼면 사라집니다.")},
            {Tr.t("프라이버시 셰이드"), Tr.t("단축키(처음엔 Speed + Sym)나 빠른 설정 타일로 켜고 끕니다. 화면을 어둡게 가리고 띠 하나만 보이게 하며, 오른쪽 손잡이로 띠를 옮깁니다.")},
            {Tr.t("키보드 허브"), Tr.t("런처 생산성 탭의 '알림'에서 J/K로 고르고 Enter로 열고, R로 그 자리에서 답장합니다.")},
            {Tr.t("키 바꾸기"), Tr.t("잘 안 쓰는 키(예: $)를 오른쪽 Shift나 Esc 같은 다른 키로 바꿉니다.")},
            {Tr.t("한/영 전환 키"), Tr.t("입력 중에 Shift + Space(또는 고른 키)를 누르면 한국어와 영어가 바뀝니다. 폰이 진동해서 알려 줍니다(한국어는 한 번, 영어는 두 번).")},
            {Tr.t("계산"), Tr.t("명령창에 식을 치면 바로 답이 나오고, Enter를 누르면 답이 복사됩니다.")},
            {Tr.t("연락처"), Tr.t("이름이나 초성(ㅁㅈ)으로 찾고 Enter로 전화, Alt + Enter로 문자를 보냅니다.")},
            {Tr.t("켜는 방법"), ""},   // built from the service's name, see layoutCaption
            {Tr.t("긴 글도"), Tr.t("주소 · 메일 · 인사말처럼 자주 쓰는 글을 ';메일' 같은 말에 넣어 두면 띄어쓰기 한 번에 펼쳐집니다.")},
            {Tr.t("'제한된 설정'이라고 나오면"), Tr.t("스토어 밖에서 설치한 앱은 Android가 접근성을 막아 둡니다. 앱 정보 → 오른쪽 위 ⋮ → '제한된 설정 허용'을 누른 뒤 다시 켭니다.")},
            {Tr.t("터치패드로 띠 옮기기"), Tr.t("켜 두면 셰이드가 떠 있는 동안 한 손가락으로 쓸면 띠가 움직이고, 두 손가락으로 쓸면 화면이 스크롤됩니다.")},
            {Tr.t("키 매크로"), Tr.t("키 하나로 정해 둔 일을 순서대로 합니다. 예: 인사말을 넣고, Enter로 보내고, 홈으로 갑니다.")},
            {Tr.t("클립보드 기록"), Tr.t("Sym + V를 누르면 최근에 복사한 글이 나옵니다. J/K로 고르고 Enter를 누르면 붙여넣습니다.")},
            {Tr.t("알림 잠깐 보기"), Tr.t("화면이 꺼져 있을 때 알림이 오면 시계와 앱 아이콘이 몇 초 동안 어둡게 켜졌다가 꺼집니다.")},
            {Tr.t("날짜 · 커서 넣기"), Tr.t("상용구에 {날짜}를 넣으면 오늘 날짜로 바뀌고, {커서}를 넣은 자리에 커서가 갑니다. {시간}과 {클립보드}도 됩니다.")},
            {Tr.t("앱별 자동 켜기"), Tr.t("고른 앱(예: 은행)을 열면 셰이드가 저절로 켜지고, 다른 앱으로 나가면 꺼집니다.")},
    };
    private static final float[] SECONDS = {6f, 5f, 4.5f, 5.5f, 7f, 4.6f, 5.4f, 4.8f, 5f, 6.4f, 6f, 6f, 5f, 5f, 5.4f, 6.4f, 4.6f,
            6.4f, 5.2f, 5.8f, 8.5f, 4.8f, 6f, 6.4f, 6f, 6f, 5.4f, 5.6f, 5.6f};
    /** Section headers in the drawn Settings screens (dark, like the phone's). */
    private static final int SETTINGS_ACCENT = 0xFFD0BCFF;
    /** The conversation the privacy shade's touch pad scene scrolls through. */
    private final String[] padChat = {Tr.t("몇 시에 볼까요?"), Tr.t("3시 어때요"), Tr.t("좋아요, 어디서요?"), Tr.t("역 앞 카페요"),
            Tr.t("창가 자리 잡아 둘게요"), Tr.t("고마워요"), Tr.t("늦으면 연락 주세요"), Tr.t("알겠어요, 이따 봐요"),
            Tr.t("조심히 와요"), Tr.t("곧 출발해요")};
    /** The back key under the screen, on the drawing. */
    private static final RectF BACK = new RectF(204, 1392, 304, 1466);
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
    /** The accessibility service the "how to turn it on" scene walks to, as Settings lists it. */
    private String serviceLabel = "";
    private StaticLayout dialogText;
    /** How far the compose field sits above its usual place (the on-screen keyboard bar is open). */
    private float composeLift;
    private final Path shape = new Path();
    /** The toolkit's services as Settings → Accessibility → Downloaded apps lists them. */
    private final String[] services;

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
        services = new String[] {context.getString(R.string.keys_label), context.getString(R.string.touchpad_label),
                context.getString(R.string.text_label), context.getString(R.string.service_label)};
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

    /** The accessibility service (its name in Settings) that {@link #ACCESSIBILITY} turns on. */
    public void setServiceLabel(String label) {
        serviceLabel = label == null ? "" : label;
        dialogText = null;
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
        String[] s = scene != ACCESSIBILITY ? CAPTIONS[scene] : new String[] {CAPTIONS[scene][0],
                Tr.t("설정 → 접근성 → 다운로드한 앱 → '") + serviceLabel + Tr.t("' → 사용을 켜고 '허용'을 누릅니다.")};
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
        canvas.translate(shake(t), 0);
        dst.set(0, 0, (int) IMG_W, (int) IMG_H);
        canvas.drawBitmap(device, null, dst, bitmapPaint);
        canvas.save();
        canvas.clipRect(SCREEN);
        composeLift = 0f;
        switch (scene) {
            case POINTER: pointerScene(canvas, t); break;
            case SCROLL: scrollScene(canvas, t); break;
            case SPEED_TOGGLE: speedScene(canvas, t); break;
            case TEXT_CURSOR: textScene(canvas, t); break;
            case INDICATOR: indicatorScene(canvas, t); break;
            case LANG_KEY: langKeyScene(canvas, t); break;
            case CALC: calcScene(canvas, t); break;
            case CONTACT: contactScene(canvas, t); break;
            case ACCESSIBILITY: accessibilityScene(canvas, t); break;
            case SNIPPET: snippetScene(canvas, t); break;
            case RESTRICTED: restrictedScene(canvas, t); break;
            case SHADE_PAD: shadePadScene(canvas, t); break;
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
            case MACRO: macroScene(canvas, t); break;
            case CLIP: clipScene(canvas, t); break;
            case GLANCE: glanceScene(canvas, t); break;
            case TOKENS: tokensScene(canvas, t); break;
            case SHADE_AUTO: shadeAutoScene(canvas, t); break;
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

    /**
     * The KR/EN indicator: tapping the message field opens the keyboard and KR shows next to the
     * clock (enlarged in a callout: it is tiny on the drawing); Shift + Space makes it EN; Back
     * closes the keyboard and the letters go away.
     */
    private void indicatorScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        float open = ease(seg(t, 0.16f, 0.24f)) * (1f - ease(seg(t, 0.8f, 0.86f)));
        boolean en = t > 0.46f;
        String typed = t < 0.27f ? "" : !en ? typing("안녕", seg(t, 0.27f, 0.38f)) : "안녕 " + typing("hi", seg(t, 0.53f, 0.63f));
        keyboardBar(c, open);
        composeText(c, typed);
        tap(c, SCREEN.left + u(130), SCREEN.bottom - u(46), bump(t, 0.07f, 0.19f));
        String lang = en ? "EN" : "KR";
        float pop = Math.max(bump(t, 0.18f, 0.3f), bump(t, 0.44f, 0.56f));
        statusLang(c, lang, open);
        magnifier(c, lang, ease(seg(t, 0.17f, 0.23f)) * (1f - ease(seg(t, 0.94f, 0.99f))), open, pop);
        String chip = t > 0.8f && t < 0.97f ? Tr.t("키보드가 닫히면 사라집니다")
                : t > 0.44f && t < 0.66f ? "Shift + Space → EN"
                : t > 0.24f && t < 0.42f ? Tr.t("키보드가 열리면 KR") : null;
        if (chip != null) chip(c, chip, SCREEN.centerX(), SCREEN.bottom - u(150));
    }

    /**
     * The Korean/English key: Shift + Space while typing switches the language, the phone buzzes
     * (twice for English, once for Korean) with a beep, and the status bar follows.
     */
    private void langKeyScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        keyboardBar(c, 1f);
        String typed = typing("네", seg(t, 0.06f, 0.14f));
        if (t > 0.38f) typed += " " + typing("OK", seg(t, 0.4f, 0.52f));
        if (t > 0.78f) typed += " " + typing("좋아요", seg(t, 0.8f, 0.92f));
        composeText(c, typed);
        String lang = t > 0.3f && t < 0.72f ? "EN" : "KR";
        float pop = Math.max(bump(t, 0.28f, 0.42f), bump(t, 0.7f, 0.84f));
        statusLang(c, lang, 1f);
        magnifier(c, lang, 1f, 1f, pop);
        sound(c, SCREEN.right - u(56), SCREEN.top + u(74), Math.max(bump(t, 0.3f, 0.44f), bump(t, 0.72f, 0.86f)));
        if (t > 0.28f && t < 0.52f) chip(c, Tr.t("Shift + Space → EN · 진동 두 번"), SCREEN.centerX(), SCREEN.bottom - u(150));
        if (t > 0.7f && t < 0.94f) chip(c, Tr.t("Shift + Space → KR · 진동 한 번"), SCREEN.centerX(), SCREEN.bottom - u(150));
    }

    /** Arithmetic in the command palette: the answer shows while typing, Enter copies it. */
    private void calcScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        composeText(c, "");
        float open = ease(seg(t, 0.12f, 0.24f)) * (1f - ease(seg(t, 0.7f, 0.78f)));
        if (open > 0f) {
            String q = typing("12*3+4", seg(t, 0.3f, 0.52f));
            String answer = q.equals("12*3") ? "36" : q.equals("12*3+4") ? "40" : null;
            String web = Tr.t("웹에서 '") + q + Tr.t("' 검색");
            if (q.isEmpty()) {
                palette(c, open, q, new String[0][], new int[0], -1);
            } else if (answer != null) {
                palette(c, open, q, new String[][] {{"= " + answer, Tr.t("Enter: 결과 복사")}, {web, null}},
                        new int[] {0xFF8AB4F8, 0xFF5F6368}, t > 0.56f ? 0 : -1);
            } else {
                palette(c, open, q, new String[][] {{web, null}}, new int[] {0xFF5F6368}, -1);
            }
        }
        if (t > 0.7f && t < 0.95f) chip(c, Tr.t("복사했습니다") + " · 40", SCREEN.centerX(), SCREEN.bottom - u(130));
    }

    /** A contact found by her initials in the command palette; Alt + Enter starts a text to her. */
    private void contactScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        composeText(c, "");
        String name = Tr.t("민지");
        float open = ease(seg(t, 0.1f, 0.22f)) * (1f - ease(seg(t, 0.68f, 0.74f)));
        if (open > 0f) {
            String q = typing(Tr.isKorean() ? "ㅁㅈ" : "Min", seg(t, 0.28f, 0.44f));
            if (q.isEmpty()) {
                palette(c, open, q, new String[0][], new int[0], -1);
            } else {
                palette(c, open, q, new String[][] {{name, "010-1234-5678" + Tr.t(" · Enter 전화, Alt+Enter 문자")},
                        {Tr.t("웹에서 '") + q + Tr.t("' 검색"), null}}, new int[] {0xFF1A73E8, 0xFF5F6368}, t > 0.48f ? 0 : -1);
            }
        }
        float reveal = ease(seg(t, 0.68f, 0.8f));
        if (reveal > 0f && t < 0.97f) {
            // the messages app opens a new text to her
            c.save();
            shape.reset();
            shape.addCircle(SCREEN.centerX(), SCREEN.bottom - u(46), reveal * (float) Math.hypot(SCREEN.width(), SCREEN.height()), Path.Direction.CW);
            c.clipPath(shape);
            p.setColor(0xFF1F1F1F);
            c.drawRect(SCREEN, p);
            statusBar(c);
            label(c, "←  " + name, SCREEN.left + u(20), SCREEN.top + u(60), u(20), 0xFFE3E3E3, false);
            label(c, "010-1234-5678", SCREEN.left + u(48), SCREEN.top + u(84), u(13), 0xFF9AA0A6, false);
            composeText(c, "");
            c.restore();
        }
        if (t > 0.5f && t < 0.68f) chip(c, "Alt + Enter → " + Tr.t("문자"), SCREEN.centerX(), SCREEN.bottom - u(130));
    }

    /** ";메일" and a space become the whole address. */
    private void snippetScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        String key = Tr.t(";메일");
        composeText(c, t < 0.6f ? typing(key, seg(t, 0.08f, 0.5f)) : "hello@example.com ");
        if (t > 0.6f && t < 0.94f) chip(c, key + " → hello@example.com", SCREEN.centerX(), SCREEN.bottom - u(130));
    }

    /**
     * Turning on an accessibility service, as Settings shows it: Settings → Accessibility → the
     * service under "Downloaded apps" → its "Use" switch → "Allow" in Android's warning.
     */
    private void accessibilityScene(Canvas c, float t) {
        if (t < 0.2f) {
            float offset = ease(seg(t, 0.02f, 0.1f)) * u(300);
            float press = bump(t, 0.11f, 0.2f);
            settingsList(c, offset, 9, press);   // 접근성
            tap(c, SCREEN.left + u(170), SCREEN.top + u(100 + 9 * 64 + 32) - offset, press);
        } else if (t < 0.46f) {
            float press = bump(t, 0.34f, 0.44f);
            int row = a11yList(c, press);
            if (row >= 0) tap(c, SCREEN.left + u(200), SCREEN.top + u(214 + 64 * row), press);
        } else {
            boolean on = t > 0.8f;
            servicePage(c, on);
            float press = bump(t, 0.52f, 0.6f);
            tap(c, SCREEN.right - u(56), SCREEN.top + u(232), press);
            float dialog = ease(seg(t, 0.6f, 0.64f)) * (1f - ease(seg(t, 0.8f, 0.83f)));
            if (dialog > 0f) {
                float allowY = warningDialog(c, dialog);
                tap(c, SCREEN.centerX(), allowY, bump(t, 0.72f, 0.8f));
            }
            if (on) chip(c, "✓ " + Tr.t("켜졌습니다"), SCREEN.centerX(), SCREEN.bottom - u(60));
        }
    }

    /**
     * Android's "restricted setting" for an app from outside a store: the service can't be turned
     * on until App info → ⋮ → "Allow restricted settings".
     */
    private void restrictedScene(Canvas c, float t) {
        if (t < 0.34f) {
            float press = bump(t, 0.04f, 0.12f);
            int row = a11yList(c, press);
            if (row >= 0) tap(c, SCREEN.left + u(200), SCREEN.top + u(214 + 64 * row), press);
            float d = ease(seg(t, 0.13f, 0.17f)) * (1f - ease(seg(t, 0.3f, 0.34f)));
            if (d > 0f) {
                p.setColor(Color.argb((int) (150 * d), 0, 0, 0));
                c.drawRect(SCREEN, p);
                p.setColor(Color.argb((int) (255 * d), 50, 47, 55));
                r.set(SCREEN.left + u(28), SCREEN.top + u(220), SCREEN.right - u(28), SCREEN.top + u(400));
                c.drawRoundRect(r, u(26), u(26), p);
                int a = (int) (255 * d);
                label(c, Tr.t("제한된 설정"), SCREEN.centerX(), r.top + u(52), u(22), Color.argb(a, 230, 225, 229), true);
                label(c, Tr.t("보안을 위해 지금은 이 설정을"), SCREEN.centerX(), r.top + u(88), u(14), Color.argb(a, 202, 196, 208), true);
                label(c, Tr.t("사용할 수 없습니다."), SCREEN.centerX(), r.top + u(110), u(14), Color.argb(a, 202, 196, 208), true);
                label(c, Tr.t("확인"), r.right - u(48), r.bottom - u(26), u(15), Color.argb(a, 208, 188, 255), true);
                tap(c, r.right - u(48), r.bottom - u(31), bump(t, 0.24f, 0.31f));
            }
        } else {
            // App info: ⋮ at the top right → "Allow restricted settings"
            p.setColor(0xFF201E24);
            c.drawRect(SCREEN, p);
            statusBar(c);
            label(c, "←", SCREEN.left + u(20), SCREEN.top + u(64), u(22), 0xFFE6E1E5, false);
            label(c, "⋮", SCREEN.right - u(28), SCREEN.top + u(64), u(24), 0xFFE6E1E5, true);
            p.setColor(0xFF2F6BFF);
            r.set(SCREEN.centerX() - u(32), SCREEN.top + u(110), SCREEN.centerX() + u(32), SCREEN.top + u(174));
            c.drawRoundRect(r, u(18), u(18), p);
            label(c, Tr.t("KEY2 툴킷"), SCREEN.centerX(), SCREEN.top + u(210), u(22), 0xFFE6E1E5, true);
            String[] rows = {Tr.t("알림"), Tr.t("권한"), Tr.t("저장용량 및 캐시"), Tr.t("배터리")};
            for (int i = 0; i < rows.length; i++) {
                label(c, rows[i], SCREEN.left + u(24), SCREEN.top + u(280 + 60 * i), u(17), 0xFFE6E1E5, false);
            }
            tap(c, SCREEN.right - u(28), SCREEN.top + u(56), bump(t, 0.4f, 0.48f));
            float menu = ease(seg(t, 0.47f, 0.51f)) * (1f - ease(seg(t, 0.66f, 0.7f)));
            if (menu > 0f) {
                p.setColor(Color.argb((int) (255 * menu), 50, 47, 55));
                r.set(SCREEN.right - u(250), SCREEN.top + u(40), SCREEN.right - u(12), SCREEN.top + u(96));
                c.drawRoundRect(r, u(8), u(8), p);
                if (t > 0.58f) {
                    p.setColor(0x22FFFFFF);
                    c.drawRoundRect(r, u(8), u(8), p);
                }
                label(c, Tr.t("제한된 설정 허용"), r.left + u(18), r.centerY() + u(6), u(16), Color.argb((int) (255 * menu), 230, 225, 229), false);
                tap(c, r.centerX(), r.centerY(), bump(t, 0.57f, 0.65f));
            }
            if (t > 0.72f) chip(c, Tr.t("이제 접근성에서 켤 수 있습니다"), SCREEN.centerX(), SCREEN.bottom - u(60));
        }
    }


    /** Settings → Accessibility with the toolkit's services; returns the target's row (or -1). */
    private int a11yList(Canvas c, float press) {
        p.setColor(0xFF201E24);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, "←", SCREEN.left + u(20), SCREEN.top + u(64), u(22), 0xFFE6E1E5, false);
        label(c, Tr.t("접근성"), SCREEN.left + u(20), SCREEN.top + u(130), u(32), 0xFFE6E1E5, false);
        label(c, Tr.t("다운로드한 앱"), SCREEN.left + u(20), SCREEN.top + u(170), u(13), SETTINGS_ACCENT, false);
        String[] names = services;
        int target = -1;
        for (int i = 0; i < names.length; i++) {
            float y = SCREEN.top + u(182 + 64 * i);
            boolean mine = names[i].equals(serviceLabel);
            if (mine) {
                target = i;
                if (press > 0f) {
                    p.setColor(Color.argb((int) (60 * press), 255, 255, 255));
                    r.set(SCREEN.left + u(6), y, SCREEN.right - u(6), y + u(64));
                    c.drawRoundRect(r, u(14), u(14), p);
                }
            }
            p.setColor(Color.WHITE);
            r.set(SCREEN.left + u(18), y + u(12), SCREEN.left + u(58), y + u(52));
            c.drawRoundRect(r, u(12), u(12), p);
            p.setColor(0xFF1F4FB8);
            r.set(SCREEN.left + u(28), y + u(25), SCREEN.left + u(48), y + u(39));
            c.drawRoundRect(r, u(3), u(3), p);
            labelFit(c, names[i], SCREEN.left + u(74), y + u(29), u(16), mine ? 0xFFFFFFFF : 0xFFE6E1E5, SCREEN.width() - u(90));
            label(c, Tr.t("사용 안 함"), SCREEN.left + u(74), y + u(50), u(13), 0xFFCAC4D0, false);
        }
        return target;
    }

    /** The service's own page: its name and the "Use …" switch. */
    private void servicePage(Canvas c, boolean on) {
        p.setColor(0xFF201E24);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, "←", SCREEN.left + u(20), SCREEN.top + u(64), u(22), 0xFFE6E1E5, false);
        labelFit(c, serviceLabel, SCREEN.left + u(20), SCREEN.top + u(150), u(28), 0xFFE6E1E5, SCREEN.width() - u(40));
        r.set(SCREEN.left + u(16), SCREEN.top + u(200), SCREEN.right - u(16), SCREEN.top + u(264));
        p.setColor(on ? 0xFF6E00AE : 0xFF3A3640);
        c.drawRoundRect(r, u(32), u(32), p);
        labelFit(c, Tr.f("%1$s 사용", serviceLabel), r.left + u(24), r.centerY() + u(6), u(16), 0xFFFFFFFF, r.width() - u(110));
        // the switch
        RectF track = box;
        track.set(r.right - u(80), r.centerY() - u(16), r.right - u(28), r.centerY() + u(16));
        p.setColor(on ? 0xFFE8B6FF : 0xFF36343B);
        c.drawRoundRect(track, u(16), u(16), p);
        if (!on) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(u(2));
            p.setColor(0xFF938F99);
            c.drawRoundRect(track, u(16), u(16), p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(on ? 0xFF4A0080 : 0xFF938F99);
        c.drawCircle(on ? track.right - u(16) : track.left + u(16), track.centerY(), u(on ? 12 : 8), p);
        label(c, Tr.t("옵션"), SCREEN.left + u(20), SCREEN.top + u(310), u(13), SETTINGS_ACCENT, false);
        labelFit(c, Tr.f("%1$s 바로가기", serviceLabel), SCREEN.left + u(20), SCREEN.top + u(350), u(16), 0xFFE6E1E5, SCREEN.width() - u(110));
        label(c, Tr.t("앱 정보"), SCREEN.left + u(20), SCREEN.top + u(420), u(16), 0xFFE6E1E5, false);
    }

    /** Android's warning before a service gets turned on; returns where "Allow" is. */
    private float warningDialog(Canvas c, float alpha) {
        int a = (int) (255 * alpha);
        p.setColor(Color.argb((int) (150 * alpha), 0, 0, 0));
        c.drawRect(SCREEN, p);
        float left = SCREEN.left + u(24), right = SCREEN.right - u(24);
        if (dialogText == null) {
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setTextSize(u(19));
            String s = Tr.f("%1$s에서 기기를 완전히 제어하도록 허용하시겠습니까?", serviceLabel);
            dialogText = StaticLayout.Builder.obtain(s, 0, s.length(), tp, Math.round(right - left - u(48)))
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0, 1.1f).build();
        }
        float top = SCREEN.top + u(150);
        float textH = dialogText.getHeight();
        r.set(left, top, right, top + u(64) + textH + u(150));
        p.setColor(Color.argb(a, 50, 47, 55));
        c.drawRoundRect(r, u(28), u(28), p);
        p.setColor(Color.argb(a, 208, 188, 255));
        c.drawCircle(SCREEN.centerX(), top + u(34), u(14), p);
        dialogText.getPaint().setColor(Color.argb(a, 230, 225, 229));
        c.save();
        c.translate(left + u(24), top + u(60));
        dialogText.draw(c);
        c.restore();
        float y = top + u(76) + textH;
        RectF allow = box;
        allow.set(left + u(24), y, right - u(24), y + u(48));
        p.setColor(Color.argb(a, 208, 188, 255));
        c.drawRoundRect(allow, u(24), u(24), p);
        label(c, Tr.t("허용"), allow.centerX(), allow.centerY() + u(6), u(16), Color.argb(a, 56, 30, 114), true);
        label(c, Tr.t("거부"), allow.centerX(), allow.bottom + u(42), u(16), Color.argb(a, 208, 188, 255), true);
        return allow.centerY();
    }

    /** The command palette over the screen, opened by {@code open}: the query and rows of {title, subtitle}. */
    private void palette(Canvas c, float open, String query, String[][] rows, int[] colors, int highlight) {
        p.setColor(Color.argb((int) (140 * open), 0, 0, 0));
        c.drawRect(SCREEN, p);
        float rowH = u(56);
        RectF box = this.box;
        box.set(SCREEN.left + u(16), SCREEN.top + u(80), SCREEN.right - u(16), SCREEN.top + u(80) + u(56) + rowH * Math.max(rows.length, 3));
        p.setColor(Color.argb((int) (255 * open), 43, 45, 48));
        c.drawRoundRect(box, u(24), u(24), p);
        label(c, query.isEmpty() ? Tr.t("앱 · 연락처 · 설정 · 계산 · 웹") : query, box.left + u(24), box.top + u(36), u(17),
                query.isEmpty() ? 0xFF9AA0A6 : 0xFFE3E3E3, false);
        for (int i = 0; i < rows.length; i++) {
            float y = box.top + u(56) + rowH * i;
            if (i == highlight) {
                p.setColor(0x33FFFFFF);
                c.drawRect(box.left, y, box.right, y + rowH, p);
            }
            p.setColor(colors[i]);
            c.drawCircle(box.left + u(36), y + rowH / 2f, u(13), p);
            boolean sub = rows[i].length > 1 && rows[i][1] != null;
            labelFit(c, rows[i][0], box.left + u(64), y + (sub ? u(25) : u(34)), u(16), 0xFFE3E3E3, box.width() - u(80));
            if (sub) labelFit(c, rows[i][1], box.left + u(64), y + u(44), u(12), 0xFF9AA0A6, box.width() - u(80));
        }
    }

    /** A second rectangle for drawing ({@link #r} is often in use). */
    private final RectF box = new RectF();

    /** The language as the status bar shows it: white bold letters right after the clock. */
    private void statusLang(Canvas c, String lang, float alpha) {
        if (alpha <= 0f) return;
        text.setFakeBoldText(true);
        label(c, lang, SCREEN.left + u(58), SCREEN.top + u(17), u(12.5f), Color.argb((int) (255 * alpha), 255, 255, 255), false);
        text.setFakeBoldText(false);
    }

    /** A callout under the status bar with its left end enlarged: the clock and the language. */
    private void magnifier(Canvas c, String lang, float alpha, float langAlpha, float pop) {
        if (alpha <= 0f) return;
        int a = (int) (255 * alpha);
        float tipX = SCREEN.left + u(66), top = SCREEN.top + u(34);
        p.setColor(Color.argb(a, 48, 49, 52));
        shape.reset();
        shape.moveTo(tipX - u(10), top + u(1));
        shape.lineTo(tipX, top - u(11));
        shape.lineTo(tipX + u(10), top + u(1));
        shape.close();
        c.drawPath(shape, p);
        r.set(SCREEN.left + u(14), top, SCREEN.left + u(196), top + u(76));
        c.drawRoundRect(r, u(18), u(18), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u(1.5f));
        p.setColor((accent & 0x00FFFFFF) | ((int) (200 * alpha) << 24));
        c.drawRoundRect(r, u(18), u(18), p);
        p.setStyle(Paint.Style.FILL);
        label(c, "12:30", r.left + u(18), r.centerY() + u(9), u(25), Color.argb(a, 227, 227, 227), false);
        if (langAlpha > 0f) {
            text.setFakeBoldText(true);
            label(c, lang, r.left + u(112), r.centerY() + u(11), u(30) * (1f + 0.18f * pop),
                    Color.argb((int) (a * langAlpha), 255, 255, 255), false);
            text.setFakeBoldText(false);
        }
    }

    /** The keyboard's on-screen bar (word suggestions), slid up by {@code open}; the compose field moves up with it. */
    private void keyboardBar(Canvas c, float open) {
        composeLift = open * u(44);
        if (open <= 0f) return;
        float top = SCREEN.bottom - u(44) * open;
        p.setColor(0xFF2A2A2D);
        c.drawRect(SCREEN.left, top, SCREEN.right, SCREEN.bottom, p);
        float w = SCREEN.width() / 3f;
        for (int i = 0; i < 3; i++) {
            p.setColor(0xFF5F6368);
            r.set(SCREEN.left + w * i + w * 0.3f, top + u(19), SCREEN.left + w * (i + 1) - w * 0.3f, top + u(25));
            c.drawRoundRect(r, u(3), u(3), p);
            if (i > 0) {
                p.setColor(0xFF3C4043);
                c.drawRect(SCREEN.left + w * i, top + u(12), SCREEN.left + w * i + u(1), top + u(32), p);
            }
        }
    }

    /** A speaker with sound waves, by {@code amount} (the switch beep). */
    private void sound(Canvas c, float x, float y, float amount) {
        if (amount <= 0f) return;
        int a = (int) (255 * amount);
        p.setColor(Color.argb(a, 255, 255, 255));
        shape.reset();
        shape.moveTo(x - u(14), y - u(6));
        shape.lineTo(x - u(7), y - u(6));
        shape.lineTo(x + u(2), y - u(14));
        shape.lineTo(x + u(2), y + u(14));
        shape.lineTo(x - u(7), y + u(6));
        shape.lineTo(x - u(14), y + u(6));
        shape.close();
        c.drawPath(shape, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u(2.5f));
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 1; i <= 2; i++) {
            float rad = u(6 + 8 * i) * (0.85f + 0.15f * amount);
            r.set(x + u(2) - rad, y - rad, x + u(2) + rad, y + rad);
            c.drawArc(r, -40, 80, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    /** A fingertip on the screen, by {@code amount} (0..1). */
    private void tap(Canvas c, float x, float y, float amount) {
        if (amount <= 0f) return;
        float rad = u(14 + 6 * amount);
        p.setColor(Color.argb((int) (110 * amount), 255, 255, 255));
        c.drawCircle(x, y, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u(1.8f));
        p.setColor(Color.argb((int) (255 * amount), 138, 180, 255));
        c.drawCircle(x, y, rad, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** Sideways offset of the whole phone while it buzzes (the Korean/English key's feedback). */
    private float shake(float t) {
        if (scene != LANG_KEY) return 0f;
        float k = Math.max(Math.max(bump(t, 0.3f, 0.335f), bump(t, 0.355f, 0.39f)), bump(t, 0.72f, 0.755f));
        return k <= 0f ? 0f : (float) Math.sin(t * SECONDS[scene] * 1000f / 40f * 2f * Math.PI) * 22f * k;
    }

    /** Sym + H: the greeting is typed, sent, and the home screen comes. */
    private void macroScene(Canvas c, float t) {
        String hello = Tr.t("안녕하세요!");
        if (t > 0.72f) {
            homeIcons(c);
        } else {
            messageScreen(c, "", 0f);
            if (t > 0.52f) bubble(c, true, hello, SCREEN.top + u(210));
            composeText(c, t > 0.3f && t <= 0.52f ? hello : "");
        }
        String step = t > 0.72f ? Tr.t("3. 홈 화면") : t > 0.52f ? "2. Enter" : t > 0.3f ? Tr.t("1. 글 넣기") : t > 0.12f ? "Sym + H" : null;
        if (step != null && t < 0.94f) chip(c, step, SCREEN.centerX(), SCREEN.bottom - u(130));
    }

    /** Sym + V: the copied texts; J goes down one and Enter pastes it. */
    private void clipScene(Canvas c, float t) {
        String[] copied = {Tr.t("역 앞 카페요"), Tr.t("서울시 중구 세종대로 110"), "https://example.com"};
        messageScreen(c, "", 0f);
        composeText(c, t > 0.76f ? copied[1] : "");
        float open = ease(seg(t, 0.18f, 0.28f)) * (1f - ease(seg(t, 0.68f, 0.76f)));
        if (open > 0f) {
            palette(c, open, Tr.t("클립보드 기록"), new String[][] {{copied[0], null}, {copied[1], null}, {copied[2], null}},
                    new int[] {0xFF5F6368, 0xFF5F6368, 0xFF5F6368}, t > 0.46f ? 1 : 0);
        }
    }

    /** A dark screen; a notification lights it for a moment. */
    private void glanceScene(Canvas c, float t) {
        p.setColor(Color.BLACK);
        c.drawRect(SCREEN, p);
        float on = ease(seg(t, 0.2f, 0.27f)) * (1f - ease(seg(t, 0.8f, 0.87f)));
        if (on <= 0f) return;
        int a = (int) (225 * on);
        float x = SCREEN.centerX(), y = SCREEN.top + u(230);
        label(c, "10:08", x, y, u(80), Color.argb(a, 232, 234, 237), true);
        p.setColor(Color.argb(a, 26, 115, 232));
        c.drawCircle(x, y + u(90), u(24), p);
        label(c, Tr.t("메시지") + Tr.t(" · 새 알림"), x, y + u(142), u(17), Color.argb(a, 232, 234, 237), true);
    }

    /** The first part of {@code s}, {@code k} (0..1) of the way through typing it. */
    /** ";보고" becomes "12/23 보고: " with the date filled in and the caret where {커서} was. */
    private void tokensScene(Canvas c, float t) {
        messageScreen(c, "", 0f);
        String key = Tr.t(";보고");
        boolean done = t > 0.52f;
        String before = Tr.t("12월 23일 보고: "), after = Tr.t(" 끝.");
        if (!done) {
            composeText(c, typing(key, seg(t, 0.08f, 0.42f)));
        } else {
            composeText(c, before + typing(Tr.t("완료"), seg(t, 0.66f, 0.82f)), after);
        }
        if (t < 0.9f) chip(c, key + " = " + Tr.t("{날짜} 보고: {커서} 끝."), SCREEN.centerX(), SCREEN.bottom - u(130));
    }

    /** Opening a chosen app brings the shade up by itself; back on the home screen it is gone. */
    private void shadeAutoScene(Canvas c, float t) {
        float open = ease(seg(t, 0.16f, 0.24f)) * (1f - ease(seg(t, 0.8f, 0.86f)));
        homeIcons(c);
        float ix = SCREEN.left + SCREEN.width() / 4f * 1.5f, iy = SCREEN.bottom - u(70);
        tap(c, ix, iy, bump(t, 0.06f, 0.18f));
        if (open <= 0f) return;
        c.save();
        c.scale(open, open, ix, iy);
        p.setColor(0xFF14241B);
        c.drawRect(SCREEN, p);
        statusBar(c);
        label(c, Tr.t("은행"), SCREEN.left + u(20), SCREEN.top + u(62), u(20), 0xFFE3E3E3, false);
        String[][] rows = {{Tr.t("월급"), "+ 2,500,000"}, {Tr.t("커피"), "- 4,500"}, {Tr.t("교통"), "- 1,450"}, {Tr.t("책"), "- 18,000"}, {Tr.t("점심"), "- 9,000"}};
        for (int i = 0; i < rows.length; i++) {
            float y = SCREEN.top + u(100 + 62 * i);
            p.setColor(0xFF22382B);
            r.set(SCREEN.left + u(14), y, SCREEN.right - u(14), y + u(52));
            c.drawRoundRect(r, u(14), u(14), p);
            label(c, rows[i][0], r.left + u(18), r.centerY() + u(6), u(16), 0xFFE3E3E3, false);
            label(c, rows[i][1], r.right - u(70), r.centerY() + u(6), u(16), 0xFFB7E4C7, true);
        }
        float on = ease(seg(t, 0.28f, 0.38f));
        if (on > 0f) shadeBand(c, SCREEN.top + u(190), on);
        c.restore();
        if (t > 0.32f && t < 0.76f) chip(c, Tr.t("저절로 켜짐"), SCREEN.centerX(), SCREEN.bottom - u(110));
    }

    private static String typing(String s, float k) {
        return k <= 0f ? "" : s.substring(0, Math.min(s.length(), (int) (k * s.length() + 0.99f)));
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
        String q = typing(Tr.t("지도"), seg(t, 0.34f, 0.5f));
        if (q.isEmpty()) {
            palette(c, open, q, new String[0][], new int[0], -1);
        } else {
            palette(c, open, q, new String[][] {{Tr.t("지도"), Tr.t("앱")}, {Tr.t("지도에서 '지도' 검색"), null},
                    {Tr.t("웹에서 '") + q + Tr.t("' 검색"), null}}, new int[] {0xFF1E8E3E, 0xFF5F6368, 0xFF5F6368}, t > 0.6f ? 0 : -1);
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
        if (on > 0f) {
            float center = SCREEN.top + u(150) + ease(seg(t, 0.46f, 0.7f)) * u(300);
            shadeBand(c, center, on);
            if (t > 0.42f && t < 0.74f) finger(c, SCREEN.right - u(10), center, 0.8f);
        }
        if (t > 0.02f && t < 0.3f || t > 0.74f && t < 0.96f) {
            // The shortcut that turns it on and off (the one set now; none: no chip).
            String keys = io.github.moooooomin.key2toolkit.shade.PrivacyShade.shortcutName(getContext());
            if (!keys.isEmpty()) chip(c, keys, SCREEN.centerX(), SCREEN.bottom - u(110));
        }
    }

    /** The shade moved with the touch pad: one finger slides the band down, then two fingers scroll the messages. */
    private void shadePadScene(Canvas c, float t) {
        p.setColor(0xFF1F1F1F);
        c.drawRect(SCREEN, p);
        float scroll = ease(seg(t, 0.52f, 0.8f)) * u(104);   // two bubbles
        c.save();
        c.clipRect(SCREEN.left, SCREEN.top + u(80), SCREEN.right, SCREEN.bottom - u(80));
        for (int i = 0; i < padChat.length; i++) bubble(c, i % 2 == 1, padChat[i], SCREEN.top + u(110 + 52 * i) - scroll);
        c.restore();
        statusBar(c);
        label(c, Tr.t("메시지"), SCREEN.left + u(56), SCREEN.top + u(24 + 36), u(20), 0xFFE3E3E3, false);
        composeText(c, Tr.t("내일 봐요"));
        float center = SCREEN.top + u(150) + ease(seg(t, 0.1f, 0.38f)) * u(280);
        shadeBand(c, center, 1f);
        if (t > 0.06f && t < 0.44f) chip(c, Tr.t("한 손가락: 띠 옮기기"), SCREEN.centerX(), SCREEN.bottom - u(110));
        else if (t > 0.48f && t < 0.9f) chip(c, Tr.t("두 손가락: 스크롤"), SCREEN.centerX(), SCREEN.bottom - u(110));
    }

    /** The dark shade with a clear band around {@code center} and its handle, faded by {@code on}. */
    private void shadeBand(Canvas c, float center, float on) {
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
        composeText(c, s, "");
    }

    /** The same with more text after the caret. */
    private void composeText(Canvas c, String s, String after) {
        p.setColor(0xFF2D2F31);
        r.set(SCREEN.left + u(12), SCREEN.bottom - u(70) - composeLift, SCREEN.right - u(60), SCREEN.bottom - u(22) - composeLift);
        c.drawRoundRect(r, u(24), u(24), p);
        float tx = r.left + u(18), ty = r.centerY() + u(6);
        label(c, s.isEmpty() ? Tr.t("메시지 입력") : s, tx, ty, u(16), s.isEmpty() ? 0xFF9AA0A6 : 0xFFE3E3E3, false);
        text.setTextSize(u(16));
        float cx = tx + (s.isEmpty() ? 0 : text.measureText(s));
        p.setColor(accent);
        c.drawRect(cx, ty - u(16), cx + u(2), ty + u(4), p);
        c.drawCircle(SCREEN.right - u(34), SCREEN.bottom - u(46) - composeLift, u(20), p);
        if (!after.isEmpty()) label(c, after, cx + u(2), ty, u(16), 0xFFE3E3E3, false);
    }

    /** Like {@link #label} (left aligned), cut with "…" to fit {@code max}. */
    private void labelFit(Canvas c, String s, float x, float y, float size, int color, float max) {
        text.setTextSize(size);
        if (text.measureText(s) > max) {
            float dots = text.measureText("…");
            int n = s.length();
            while (n > 1 && text.measureText(s, 0, n) + dots > max) n--;
            s = s.substring(0, n) + "…";
        }
        label(c, s, x, y, size, color, false);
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
            case INDICATOR: {
                typingKeys(c, t, 0.27f, 0.38f);
                typingKeys(c, t, 0.53f, 0.63f);
                shiftSpace(c, bump(t, 0.42f, 0.52f));
                float back = bump(t, 0.76f, 0.84f);
                glow(c, BACK, back);
                if (back > 0f) finger(c, BACK.centerX(), BACK.centerY(), 0.75f);
                break;
            }
            case LANG_KEY:
                typingKeys(c, t, 0.06f, 0.14f);
                typingKeys(c, t, 0.4f, 0.52f);
                typingKeys(c, t, 0.8f, 0.92f);
                shiftSpace(c, Math.max(bump(t, 0.26f, 0.36f), bump(t, 0.68f, 0.78f)));
                break;
            case CALC:
                speedKey(c, t > 0.06f && t < 0.24f ? 1f : 0f);
                glow(c, SPACE, bump(t, 0.1f, 0.22f));
                typingKeys(c, t, 0.3f, 0.52f);
                key(c, 2, 9, bump(t, 0.58f, 0.68f));   // Enter
                break;
            case CONTACT: {
                speedKey(c, t > 0.04f && t < 0.22f ? 1f : 0f);
                glow(c, SPACE, bump(t, 0.08f, 0.2f));
                typingKeys(c, t, 0.28f, 0.44f);
                float send = bump(t, 0.54f, 0.66f);
                key(c, 2, 0, send);   // Alt
                key(c, 2, 9, send);   // Enter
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
            case SHADE_PAD: {
                if (t > 0.08f && t < 0.42f) finger(c, 480, 1540 + ease(seg(t, 0.1f, 0.38f)) * 260, 1f);
                if (t > 0.48f && t < 0.84f) {
                    float m = ease(seg(t, 0.52f, 0.8f));
                    finger(c, 400, 1830 - m * 300, 1f);
                    finger(c, 560, 1830 - m * 300, 1f);
                }
                break;
            }
            case SHADE: {
                // Speed + Sym (the shortcut) turns it on, and later off.
                int key = io.github.moooooomin.key2toolkit.shade.PrivacyShade.shortcutKey(getContext());
                float press = key == 0 ? 0f : Math.max(bump(t, 0.02f, 0.14f), bump(t, 0.75f, 0.87f));
                boolean sym = key == android.view.KeyEvent.KEYCODE_SYM;
                speedKey(c, press);
                if (sym) glow(c, SYM, press);
                if (press > 0f) {
                    finger(c, SPEED.centerX() + 16, SPEED.centerY(), 0.75f);
                    if (sym) finger(c, SYM.centerX() - 16, SYM.centerY(), 0.75f);
                }
                break;
            }
            case DOTS:
            case ACCESSIBILITY:
            case RESTRICTED:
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
            case MACRO: {
                boolean held = t > 0.1f && t < 0.28f;
                glow(c, SYM, held ? 1f : 0f);
                key(c, 1, 5, bump(t, 0.16f, 0.28f));   // H
                if (held) finger(c, SYM.centerX(), SYM.centerY(), 0.85f);
                break;
            }
            case CLIP: {
                boolean held = t > 0.06f && t < 0.22f;
                glow(c, SYM, held ? 1f : 0f);
                if (held) finger(c, SYM.centerX(), SYM.centerY(), 0.85f);
                key(c, 2, 4, bump(t, 0.12f, 0.22f));   // V
                key(c, 1, 6, bump(t, 0.42f, 0.5f));    // J
                key(c, 2, 9, bump(t, 0.62f, 0.7f));    // Enter
                break;
            }
            case GLANCE:
            case SHADE_AUTO:
                break;
            case TOKENS:
                typingKeys(c, t, 0.08f, 0.42f);
                glow(c, SPACE, bump(t, 0.44f, 0.54f));
                typingKeys(c, t, 0.66f, 0.82f);
                break;
            case SNIPPET:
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

    /** Letter keys lighting up one after another between {@code a} and {@code b}: typing. */
    private void typingKeys(Canvas c, float t, float a, float b) {
        if (t > a && t < b) key(c, (int) (t * 40) % 3, 1 + (int) (t * 37) % 8, 0.8f);
    }

    /** Shift and Space pressed together, with a thumb on each. */
    private void shiftSpace(Canvas c, float press) {
        glow(c, SHIFT, press);
        glow(c, SPACE, press);
        if (press > 0f) {
            finger(c, SHIFT.centerX(), SHIFT.centerY(), 0.8f);
            finger(c, SPACE.centerX() - 60, SPACE.centerY(), 0.8f);
        }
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
