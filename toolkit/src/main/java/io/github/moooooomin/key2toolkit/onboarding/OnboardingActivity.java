package io.github.moooooomin.key2toolkit.onboarding;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.ime.ImeIndicatorService;
import io.github.moooooomin.key2toolkit.keys.KeyShortcutService;
import io.github.moooooomin.key2toolkit.text.TextExpandService;
import io.github.moooooomin.key2toolkit.touchpad.TouchpadService;
import io.github.moooooomin.key2.common.Tr;

/**
 * First-run tutorial and setup: each feature with the KEY2 drawing showing it in motion, and right
 * under it the switch it needs (its accessibility service, notification access, Shizuku) with its
 * current state. Nothing is turned on by itself; the buttons open the right system screen.
 * Swipe, tap "다음", or use the keyboard (Enter / Space / arrows). Can be opened again from the
 * toolkit's main screen.
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final int SETUP_NONE = 0, SETUP_IME = 1, SETUP_KEYS = 2, SETUP_TOUCHPAD = 3, SETUP_TEXT = 4, SETUP_DOTS = 5,
            SETUP_MORE = 6;

    /** Shows only the pages of {@link #NEW_PAGES}: once after an update, or from the main screen. */
    public static final String EXTRA_NEWS = "news";
    /** Goes up by one whenever {@link #NEW_PAGES} changes, so people who update see them once. */
    public static final int NEWS = 1;

    private static final String[][] PAGES = {
        {Tr.t("KEY2 툴킷"),
            Tr.t("KEY2 키보드를 더 잘 쓰게 해 주는 기능 모음입니다. 기능마다 접근성 서비스를 따로 켜니, 쓰고 싶은 것만 켜면 됩니다.")},
        {Tr.t("한/영 표시 · 전환 키"),
            Tr.t("키보드가 열려 있을 때 상단바에 지금 입력 언어(KR · EN)를 보여 줍니다. '한/영 전환 키'를 켜면 Shift + Space(또는 고른 키)로 언어를 바꾸고, 진동 · 소리로 알려 줍니다.")},
        {Tr.t("Speed 키 단축키 · 명령창"),
            Tr.t("Speed 키를 누른 채 글자를 누르면 그 글자의 앱이 어디서든 열립니다(글자는 KEY2 런처와 함께 씀). Speed + Space는 명령창입니다.")},
        {Tr.t("앱별 키 · PC 키 레이어"),
            Tr.t("입력 중이 아닐 때 Space로 한 화면 내리고 T · B로 맨 위 · 아래로 갑니다. Sym을 누른 채 W A S D는 방향키, Q는 Esc입니다(PC 키는 Shizuku 필요). 앱마다 켜고 끄거나 키를 바꿉니다.")},
        {Tr.t("터치패드"),
            Tr.t("Speed 키를 두 번 누르면 키보드가 마우스가 됩니다. 쓸어서 포인터 이동, 톡 치면 누르기, 두 손가락으로 스크롤. 입력 중엔 Speed 키를 누른 채 쓸어 글자 커서를 옮깁니다.")},
        {Tr.t("키 편의 기능 · Peek"),
            Tr.t("Shift · Alt를 한 번 톡 누르면 다음 글자에만 적용되고(두 번이면 고정), 잘 안 쓰는 키를 다른 키로 바꿉니다. 입력 중이 아닐 때 Speed 키만 누르고 있으면 최근 알림이 잠깐 뜹니다.")},
        {Tr.t("텍스트 확장"),
            Tr.t("':웃음'처럼 정해 둔 말을 치고 띄어쓰면 지정한 글로 바뀝니다. {날짜}, {커서}를 넣어 두면 오늘 날짜와 커서 자리로 채워집니다. 비밀번호 칸은 건너뛰고, 입력한 글은 저장하거나 보내지 않습니다.")},
        {Tr.t("프라이버시 셰이드"),
            Tr.t("화면을 어둡게 가리고 띠 하나만 보이게 해서 옆 사람이 못 보게 합니다. Speed + Sym이나 빠른 설정 타일로 켜고 끄며, 은행 앱처럼 고른 앱에서만 저절로 켜지게 할 수도 있습니다.")},
        {Tr.t("매크로 · 클립보드 · 알림 화면"),
            Tr.t("키 하나로 여러 일을 순서대로 하고(키 매크로), 최근에 복사한 글을 Sym + V로 골라 붙여넣고(Shizuku 필요), 꺼진 화면을 알림이 올 때 잠깐 켭니다. 쓸 것만 켜세요.")},
        {Tr.t("KEY2 런처와 함께"),
            Tr.t("알림 접근을 허용하면 KEY2 런처 아이콘에 새 알림 점이 뜹니다. '키보드 허브'를 켜면 알림을 생산성 탭과 홈 화면 위젯 'KEY2 허브'에서 봅니다(이때만 내용을 읽음). 런처의 화면 끄기 · 최근 앱 · 스크린샷 제스처도 툴킷이 대신 합니다.")},
        {Tr.t("준비됐습니다"),
            Tr.t("켜 둔 기능은 바로 동작합니다. 나중에 툴킷 화면에서 하나씩 켜고 끌 수 있고, 이 안내도 다시 볼 수 있습니다.")},
    };
    private static final int[][] SCENES = {
        {DemoView.INDICATOR, DemoView.SHORTCUT, DemoView.POINTER},
        {DemoView.INDICATOR, DemoView.LANG_KEY},
        {DemoView.SHORTCUT, DemoView.COMMAND, DemoView.CALC},
        DemoView.APP_KEY_SCENES,
        DemoView.TOUCHPAD,
        DemoView.TWEAK_SCENES,
        DemoView.TEXT_SCENES,
        DemoView.SHADE_SCENES,
        DemoView.MORE_SCENES,
        {DemoView.DOTS, DemoView.HUB},
        DemoView.ALL,
    };
    private static final int[] SETUP = {SETUP_NONE, SETUP_IME, SETUP_KEYS, SETUP_KEYS, SETUP_TOUCHPAD, SETUP_KEYS, SETUP_TEXT,
            SETUP_NONE, SETUP_MORE, SETUP_DOTS, SETUP_NONE};
    /** The pages with something new, by their place in {@link #PAGES}. */
    private static final int[] NEW_PAGES = {8, 7, 6};
    /** Their scenes, what is new first. */
    private static final int[][] NEW_SCENES = {DemoView.MORE_SCENES, {DemoView.SHADE_AUTO, DemoView.SHADE}, {DemoView.TOKENS, DemoView.EXPAND}};

    /** The pages shown, by their place in {@link #PAGES}; {@link #page} counts in it. */
    private int[] order;
    private boolean news;

    private DemoView demo;
    private TextView title, body, state;
    private MaterialButton action, extra, third, next, back, skip;
    private LinearLayout dots;
    private GestureDetector swipes;
    private int page;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        news = getIntent().getBooleanExtra(EXTRA_NEWS, false);
        order = new int[news ? NEW_PAGES.length : PAGES.length];
        for (int i = 0; i < order.length; i++) order[i] = news ? NEW_PAGES[i] : i;
        if (news) ToolkitPrefs.get(this).edit().putInt(ToolkitPrefs.NEWS_SEEN, NEWS).apply();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(M3.color(this, R.attr.colorSurface));

        FrameLayout top = new FrameLayout(this);
        skip = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        skip.setText(Tr.t("건너뛰기"));
        skip.setOnClickListener(v -> finishTutorial());
        top.addView(skip, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL));
        if (news) {
            TextView what = M3.textView(this, Tr.t("새로 생긴 기능"), R.attr.textAppearanceTitleMedium, R.attr.colorPrimary);
            what.setPadding(M3.dp(this, 24), 0, 0, 0);
            top.addView(what, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.START | Gravity.CENTER_VERTICAL));
        }
        root.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(this, 52)));

        demo = new DemoView(this, SCENES[order[0]], false);
        root.addView(demo, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        title = M3.textView(this, "", R.attr.textAppearanceHeadlineSmall, R.attr.colorOnSurface);
        title.setGravity(Gravity.CENTER);
        title.setPadding(M3.dp(this, 24), M3.dp(this, 14), M3.dp(this, 24), 0);
        root.addView(title);
        body = M3.textView(this, "", R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
        body.setGravity(Gravity.CENTER);
        body.setMinLines(3);
        body.setPadding(M3.dp(this, 28), M3.dp(this, 6), M3.dp(this, 28), 0);
        root.addView(body);

        // The switch this page's feature needs, and its state.
        state = M3.textView(this, "", R.attr.textAppearanceLabelLarge, R.attr.colorPrimary);
        state.setGravity(Gravity.CENTER);
        state.setPadding(M3.dp(this, 24), M3.dp(this, 10), M3.dp(this, 24), 0);
        root.addView(state);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER);
        action = new MaterialButton(this, null, R.attr.materialButtonOutlinedStyle);
        extra = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        buttons.addView(action);
        buttons.addView(extra);
        third = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        buttons.addView(third);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = M3.dp(this, 4);
        root.addView(buttons, bp);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(M3.dp(this, 12), M3.dp(this, 6), M3.dp(this, 16), M3.dp(this, 12));
        back = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        back.setText(Tr.t("이전"));
        back.setOnClickListener(v -> show(page - 1));
        bottom.addView(back);
        dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < order.length; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(M3.dp(this, 8), M3.dp(this, 8));
            lp.setMargins(M3.dp(this, 3), 0, M3.dp(this, 3), 0);
            dots.addView(dot, lp);
        }
        bottom.addView(dots, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        next = new MaterialButton(this, null, R.attr.materialButtonStyle);
        next.setFocusedByDefault(true);   // the first key press moves the focus here, not to "건너뛰기": Enter goes on
        next.setOnClickListener(v -> {
            if (page == order.length - 1) finishTutorial(); else show(page + 1);
        });
        bottom.addView(next);
        root.addView(bottom, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setContentView(root);

        swipes = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (Math.abs(vx) > Math.abs(vy) * 1.5f && Math.abs(vx) > M3.dp(OnboardingActivity.this, 500)) {
                    show(vx < 0 ? page + 1 : page - 1);
                    return true;
                }
                return false;
            }
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (page > 0) show(page - 1); else finishTutorial();
            }
        });
        show(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        showSetup();   // back from a settings screen: show the new state
    }

    private void show(int index) {
        int was = page;
        page = Math.max(0, Math.min(order.length - 1, index));
        title.setText(PAGES[order[page]][0]);
        body.setText(PAGES[order[page]][1]);
        if (was != page || demo.getTag() == null) {
            demo.setTag(page);
            title.setAlpha(0f);
            body.setAlpha(0f);
            title.animate().alpha(1f).setDuration(220).start();
            body.animate().alpha(1f).setDuration(220).start();
            shownScenes = null;   // showSetup below picks them
        }
        boolean last = page == order.length - 1;
        next.setText(last ? (news ? Tr.t("닫기") : Tr.t("시작")) : Tr.t("다음"));
        back.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        skip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
        for (int i = 0; i < dots.getChildCount(); i++) {
            View dot = dots.getChildAt(i);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(M3.dp(this, 4));
            bg.setColor(i == page ? M3.color(this, R.attr.colorPrimary) : M3.color(this, R.attr.colorOutlineVariant));
            dot.setBackground(bg);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
            lp.width = M3.dp(this, i == page ? 22 : 8);
            dot.setLayoutParams(lp);
        }
        showSetup();
    }

    /** This page's scenes, followed by how to turn its service on while it is off. */
    private void showScenes(int setup) {
        Class<? extends AccessibilityService> service = setup == SETUP_IME ? ImeIndicatorService.class
                : setup == SETUP_KEYS || setup == SETUP_MORE ? KeyShortcutService.class
                : setup == SETUP_TOUCHPAD ? TouchpadService.class
                : setup == SETUP_TEXT ? TextExpandService.class : null;
        int label = setup == SETUP_IME ? io.github.moooooomin.key2toolkit.R.string.service_label
                : setup == SETUP_KEYS || setup == SETUP_MORE ? io.github.moooooomin.key2toolkit.R.string.keys_label
                : setup == SETUP_TOUCHPAD ? io.github.moooooomin.key2toolkit.R.string.touchpad_label
                : io.github.moooooomin.key2toolkit.R.string.text_label;
        int[] scenes = FeatureHelp.withGuide(this, news ? NEW_SCENES[page] : SCENES[order[page]], service);
        if (!java.util.Arrays.equals(scenes, shownScenes)) {
            shownScenes = scenes;
            demo.setServiceLabel(getString(label));
            demo.setScenes(scenes);
        }
    }

    private int[] shownScenes;

    /** The state line and buttons of this page's switch. */
    private void showSetup() {
        int setup = SETUP[order[page]];
        showScenes(setup);
        boolean restricted = ToolkitPrefs.restrictedByAndroid(this);
        extra.setVisibility(View.GONE);
        third.setVisibility(View.GONE);
        action.setEnabled(true);
        action.setVisibility(View.VISIBLE);
        state.setVisibility(View.VISIBLE);
        switch (setup) {
            case SETUP_IME: {
                boolean on = service(ImeIndicatorService.class);
                boolean notify = getSystemService(android.app.NotificationManager.class).areNotificationsEnabled();
                serviceRow(on, restricted, Tr.t("한/영 표시"));
                extra.setVisibility(View.VISIBLE);
                extra.setText(Tr.t("전환 키"));
                extra.setOnClickListener(v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.lang.LangKeyActivity.class)));
                if (on && !notify) {
                    state.setText(Tr.t("알림을 허용해야 상단바에 표시됩니다"));
                    action.setText(Tr.t("알림 허용"));
                    action.setOnClickListener(v -> requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1));
                }
                break;
            }
            case SETUP_KEYS:
                serviceRow(service(KeyShortcutService.class), restricted, Tr.t("KEY2 키 단축키"));
                extra.setVisibility(View.VISIBLE);
                extra.setText(Tr.t("Speed 키 지정"));
                extra.setOnClickListener(v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.keys.SpeedKeyActivity.class)));
                break;
            case SETUP_TOUCHPAD:
                serviceRow(service(TouchpadService.class), restricted, Tr.t("KEY2 터치패드"));
                extra.setVisibility(View.VISIBLE);
                extra.setText(Tr.t("자세히"));
                extra.setOnClickListener(v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.touchpad.TouchpadActivity.class)));
                if (service(TouchpadService.class)) {
                    state.setText(Tr.t("켜짐 · 두 손가락 스크롤과 폰의 마우스 포인터는 Shizuku가 켜져 있을 때 됩니다"));
                }
                break;
            case SETUP_TEXT:
                serviceRow(service(TextExpandService.class), restricted, Tr.t("KEY2 텍스트 확장"));
                extra.setVisibility(View.VISIBLE);
                extra.setText(Tr.t("상용구 편집"));
                extra.setOnClickListener(v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.text.SnippetsActivity.class)));
                break;
            case SETUP_DOTS: {
                boolean on = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(this).contains(getPackageName());
                if (on) {
                    done(Tr.t("켜짐 · 런처 아이콘에 알림 점 표시"));
                } else if (restricted) {
                    restrictedRow();
                } else {
                    state.setText(Tr.t("꺼짐 · 알림 접근을 허용하면 런처에 점이 뜹니다"));
                    action.setEnabled(true);
                    action.setText(Tr.t("알림 접근 허용"));
                    action.setOnClickListener(v -> openDotsAccess());
                }
                break;
            }
            case SETUP_MORE: {
                // Three features, each with its own screen: what is on, and a button to each.
                int macros = io.github.moooooomin.key2toolkit.macro.MacroStore.all(this).size();
                state.setText(Tr.t("매크로 ") + (macros == 0 ? Tr.t("없음") : macros + Tr.t("개"))
                        + Tr.t(" · 클립보드 ") + onOff(io.github.moooooomin.key2toolkit.clip.ClipStore.enabled(this))
                        + Tr.t(" · 알림 화면 ") + onOff(io.github.moooooomin.key2toolkit.glance.Glance.enabled(this)));
                opens(action, Tr.t("매크로"), io.github.moooooomin.key2toolkit.macro.MacrosActivity.class);
                opens(extra, Tr.t("클립보드"), io.github.moooooomin.key2toolkit.clip.ClipHistoryActivity.class);
                opens(third, Tr.t("알림 화면"), io.github.moooooomin.key2toolkit.glance.GlanceActivity.class);
                break;
            }
            default:
                if (order[page] == 0 && restricted) {
                    state.setText(Tr.t("이 폰에서는 먼저 '제한된 설정'을 허용해야 기능을 켤 수 있습니다"));
                    action.setEnabled(true);
                    action.setText(Tr.t("방법 보기"));
                    action.setOnClickListener(v -> openAppInfo());
                } else if (order[page] == PAGES.length - 1) {
                    state.setText(summary());
                    action.setVisibility(View.GONE);
                } else {
                    state.setVisibility(View.GONE);
                    action.setVisibility(View.GONE);
                }
                break;
        }
    }

    private static String onOff(boolean on) {
        return on ? Tr.t("켜짐") : Tr.t("꺼짐");
    }

    private void opens(MaterialButton button, String label, Class<?> screen) {
        button.setVisibility(View.VISIBLE);
        button.setText(label);
        button.setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }

    private void serviceRow(boolean on, boolean restricted, String label) {
        if (on) {
            done(Tr.t("켜짐"));
        } else if (restricted) {
            restrictedRow();
        } else {
            state.setText(Tr.t("꺼짐 · 접근성에서 '") + label + Tr.t("'을 켜 주세요"));
            action.setEnabled(true);
            action.setText(Tr.t("접근성 열기"));
            action.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
    }

    private void restrictedRow() {
        state.setText(Tr.t("앱 정보 → 오른쪽 위 ⋮ → '제한된 설정 허용' 후 켤 수 있습니다"));
        action.setEnabled(true);
        action.setText(Tr.t("앱 정보 열기"));
        action.setOnClickListener(v -> openAppInfo());
    }

    private void done(String text) {
        state.setText("✓ " + text);
        action.setVisibility(View.GONE);
    }

    private String summary() {
        int on = 0;
        if (service(ImeIndicatorService.class)) on++;
        if (service(KeyShortcutService.class)) on++;
        if (service(TouchpadService.class)) on++;
        if (service(TextExpandService.class)) on++;
        return on == 0 ? Tr.t("아직 켠 기능이 없습니다 · 툴킷 화면에서 언제든 켤 수 있습니다") : Tr.t("켠 기능 ") + on + Tr.t("개 · 툴킷 화면에서 바꿀 수 있습니다");
    }

    private boolean service(Class<? extends AccessibilityService> cls) {
        return ToolkitPrefs.serviceEnabled(this, cls);
    }

    private void openAppInfo() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
    }

    private void openDotsAccess() {
        Intent detail = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        new ComponentName(this, io.github.moooooomin.key2toolkit.dots.DotListenerService.class).flattenToString());
        try {
            startActivity(detail);
        } catch (android.content.ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        showSetup();
    }

    private void finishTutorial() {
        ToolkitPrefs.get(this).edit().putBoolean(ToolkitPrefs.ONBOARDING_DONE, true).putInt(ToolkitPrefs.NEWS_SEEN, NEWS).apply();
        finish();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        swipes.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (page == order.length - 1) finishTutorial(); else show(page + 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DEL:
                show(page - 1);
                return true;
            default:
                return super.onKeyUp(keyCode, event);
        }
    }
}
