package io.github.moooooomin.key2launcher.onboarding;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.GradientDrawable;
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
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * First-run tutorial: what's special about this launcher, each page with the KEY2 drawing showing
 * it in motion. Swipe, tap "다음", or use the keyboard (Enter / Space / arrows). Can be opened again
 * from settings.
 */
public class OnboardingActivity extends AppCompatActivity {

    /** Set when the launcher opens the tutorial on its first run: the basic setup follows it. */
    public static final String EXTRA_FIRST_RUN = "first_run";

    /** Shows only the pages of {@link #NEW_PAGES}: once after an update, or from the settings. */
    public static final String EXTRA_NEWS = "news";
    /** Goes up by one whenever {@link #NEW_PAGES} changes, so people who update see them once. */
    public static final int NEWS = 1;
    /** The pages with something new, by their place in {@link #PAGES}. */
    private static final int[] NEW_PAGES = {DeviceDemoView.PAGE_FORECAST, DeviceDemoView.PAGE_WIDGETS, DeviceDemoView.PAGE_ANSWERS, DeviceDemoView.PAGE_PANEL};

    /** In the order of DeviceDemoView's PAGE_ numbers. */
    private static final String[][] PAGES = {
        {Tr.t("글자를 치면 바로 검색"),
            Tr.t("홈 화면에서 키보드로 앱 이름을 치면 곧바로 찾아 줍니다. 초성(ㅋㅋㅇ)도 되고, Enter를 누르면 첫 번째 앱이 열립니다.")},
        {Tr.t("검색창에서 계산 · 설정 · 연락처"),
            Tr.t("같은 검색창에 12*3을 치면 답이 나오고 Enter로 복사합니다. '와이파이' 같은 폰 설정과 웹 검색도 됩니다. 연락처는 설정 → 앱 서랍에서 켜면 함께 찾습니다.")},
        {Tr.t("글자 단축키"),
            Tr.t("글자 키를 길게 누르면 지정한 앱이 바로 열립니다. 런처 설정 → 글자 단축키에서 추천(유튜브 → Y 등)을 골라 담으세요.")},
        {Tr.t("쓸어서 열기"),
            Tr.t("위로 쓸면 앱 서랍, 아래로 쓸면 알림창이 열립니다(설정 → 제스처에서 바꿀 수 있음). 앱 아이콘을 위로 쓸면 그 앱의 위젯이 떠오르고, 서랍 오른쪽 ㄱ~ㅎ · A~Z로 바로 갑니다.")},
        {Tr.t("끌어다 놓기"),
            Tr.t("서랍에서 앱을 길게 누른 채 움직여 원하는 칸이나 독에 놓으세요. 위에 뜨는 '편집'에 놓으면 이름과 아이콘을 바꿉니다. 화면 끝으로 끌면 옆 페이지로 갑니다.")},
        {Tr.t("홈 편집 · 앱 바로가기"),
            Tr.t("빈 곳을 길게 누르면 화면이 작아지며 페이지 추가 · 삭제, 기본 페이지, 배경화면 · 테마 · 위젯이 나옵니다. 앱을 길게 누르면 그 앱의 바로가기가 뜹니다.")},
        {Tr.t("생산성 탭"),
            Tr.t("오른쪽 가장자리를 왼쪽으로 밀면 알림 · 달력과 일정 · 할 일 · 즐겨찾는 연락처가 나옵니다(BlackBerry처럼). 알림 탭은 KEY2 툴킷의 '키보드 허브'를 켜면 동작합니다. 설정 → 홈 화면에서 끌 수 있습니다.")},
        {Tr.t("움직이는 실사 날씨"),
            Tr.t("홈 화면 뒤에서 지금 날씨가 움직입니다. 해 질 녘 노을, 미세먼지에 따라 뿌연 하늘, 비 올 때 와이퍼까지. 앱 서랍의 '날씨 보기'로 따로 볼 수도 있습니다.")},
        {Tr.t("시계를 누르면 예보"),
            Tr.t("홈 화면의 시계나 날씨를 누르면 시간별 · 주간 예보가 올라옵니다. 비 올 확률과 최저 · 최고 기온도 나옵니다.")},
        {Tr.t("위젯과 충전 시계"),
            Tr.t("런처의 날씨 · 할 일 위젯을 홈 화면에 놓을 수 있습니다(빈 곳 길게 누르기 → 위젯). 런처 설정의 '충전 시계'를 켜 두면 충전하는 동안 큰 시계와 다 차는 시각이 나옵니다.")},
        {Tr.t("이제 기본 설정"),
            Tr.t("다음 화면에서 날씨 · 홈 화면 · 앱 서랍 · 테마를 고르면 런처가 시작됩니다. 위젯 스택, 폴더, 아이콘 팩 · 모양, 제스처, 숨긴 앱, 백업 같은 추가 기능은 런처 설정에 들어가서 확인해 보세요!")},
    };

    private DeviceDemoView demo;
    private TextView title;
    private TextView body;
    private MaterialButton next;
    private MaterialButton back;
    private MaterialButton skip;
    private MaterialButton setHome;
    private LinearLayout dots;
    private GestureDetector swipes;
    private int page;
    /** The pages shown, by their place in {@link #PAGES}; {@link #page} counts in it. */
    private int[] order;
    private boolean news;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        news = getIntent().getBooleanExtra(EXTRA_NEWS, false);
        order = new int[news ? NEW_PAGES.length : PAGES.length];
        for (int i = 0; i < order.length; i++) order[i] = news ? NEW_PAGES[i] : i;
        if (news) LauncherPrefs.get(this).edit().putInt(LauncherPrefs.NEWS_SEEN, NEWS).apply();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(M3.color(this, R.attr.colorSurface));

        FrameLayout top = new FrameLayout(this);
        skip = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        skip.setText(Tr.t("건너뛰기"));
        skip.setOnClickListener(v -> finishTutorial());
        top.addView(skip, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL));
        if (news) {
            TextView what = M3.textView(this, Tr.t("새로 생긴 기능"), R.attr.textAppearanceTitleMedium, R.attr.colorPrimary);
            what.setPadding(M3.dp(this, 24), 0, 0, 0);
            top.addView(what, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.START | Gravity.CENTER_VERTICAL));
        }
        root.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(this, 52)));

        demo = new DeviceDemoView(this);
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

        setHome = new MaterialButton(this, null, R.attr.materialButtonOutlinedStyle);
        setHome.setText(Tr.t("기본 홈 앱으로 설정"));
        setHome.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));
        LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shp.gravity = Gravity.CENTER_HORIZONTAL;
        shp.topMargin = M3.dp(this, 6);
        root.addView(setHome, shp);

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
        show(page);   // the "set as home" button disappears once this launcher is the default
    }

    private void show(int index) {
        page = Math.max(0, Math.min(order.length - 1, index));
        title.setText(PAGES[order[page]][0]);
        body.setText(PAGES[order[page]][1]);
        title.setAlpha(0f);
        body.setAlpha(0f);
        title.animate().alpha(1f).setDuration(220).start();
        body.animate().alpha(1f).setDuration(220).start();
        demo.setPage(order[page]);
        boolean last = page == order.length - 1;
        next.setText(last ? (getIntent().getBooleanExtra(EXTRA_FIRST_RUN, false) ? Tr.t("기본 설정") : Tr.t("닫기")) : Tr.t("다음"));
        back.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        skip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
        setHome.setVisibility(last && !news && !isDefaultHome() ? View.VISIBLE : View.GONE);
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
    }

    private boolean isDefaultHome() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && info.activityInfo != null && getPackageName().equals(info.activityInfo.packageName);
    }

    private void finishTutorial() {
        LauncherPrefs.get(this).edit().putBoolean(LauncherPrefs.ONBOARDING_DONE, true).putInt(LauncherPrefs.NEWS_SEEN, NEWS).apply();
        if (getIntent().getBooleanExtra(EXTRA_FIRST_RUN, false) && !LauncherPrefs.setupDone(this)) {
            startActivity(new Intent(this, io.github.moooooomin.key2launcher.SettingsActivity.class)
                    .putExtra(io.github.moooooomin.key2launcher.SettingsActivity.EXTRA_SETUP, true));
        }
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
