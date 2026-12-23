package io.github.moooooomin.key2launcher;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2launcher.onboarding.OnboardingActivity;
import io.github.moooooomin.key2launcher.preview.DrawerPreview;
import io.github.moooooomin.key2launcher.preview.HomePreview;
import io.github.moooooomin.key2launcher.preview.KeyboardPreview;
import io.github.moooooomin.key2launcher.preview.ThemePreview;
import io.github.moooooomin.key2launcher.preview.WeatherPreview;
import io.github.moooooomin.key2launcher.weather.WeatherClient;
import io.github.moooooomin.key2.common.Tr;

/**
 * Launcher settings as a Material 3 list. Home screen, drawer and icon options follow LineageOS
 * Trebuchet (labels, lock layout, add new apps, rotation, hidden &amp; protected apps, themed icons,
 * Google app, notification dots); plus the clock block, search bar, theme, keyboard and weather.
 *
 * <p>With {@link #EXTRA_SETUP} it runs as the first-run setup: the essentials in five steps, then
 * the launcher starts.
 */
public class SettingsActivity extends AppCompatActivity {

    public static final String EXTRA_SETUP = "setup";
    /** Opens one section on its own (edit mode's "테마" button). */
    public static final String EXTRA_SECTION = "section";
    public static final String SECTION_THEME = "theme";
    private static final String STATE_STEP = "step";
    private static final String GOOGLE_APP = "com.google.android.googlequicksearchbox";
    private static final String[] STEPS = {Tr.t("날씨"), Tr.t("홈 화면 · 검색창"), Tr.t("앱 서랍"), Tr.t("테마"), Tr.t("시계 · 알림")};

    private SharedPreferences prefs;
    private MaterialSwitch locationSwitch;
    private TextView citySummary;
    private TextView shortcutSummary;
    private TextView hiddenSummary;
    private TextView dotsSummary;
    private ActivityResultLauncher<String> locationPermission;
    private ActivityResultLauncher<String> calendarPermission, chargeCalendarPermission, contactsPermission;
    private com.google.android.material.materialswitch.MaterialSwitch chargeEventSwitch, contactsSwitch;
    private ActivityResultLauncher<String> saveBackup;
    private ActivityResultLauncher<String[]> openBackup;
    private MaterialSwitch eventSwitch;
    private boolean setup;
    private int step;
    /** "How it looks" pictures on this screen; redrawn after every change. */
    private final java.util.List<View> previews = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        prefs = LauncherPrefs.get(this);
        setup = getIntent().getBooleanExtra(EXTRA_SETUP, false);
        step = savedInstanceState != null ? savedInstanceState.getInt(STATE_STEP, 0) : 0;
        calendarPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (!granted && eventSwitch != null) {
                eventSwitch.setChecked(false);
                Toast.makeText(this, Tr.t("캘린더 권한이 없어 일정을 보여 줄 수 없습니다"), Toast.LENGTH_SHORT).show();
            }
        });
        chargeCalendarPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (!granted && chargeEventSwitch != null) {
                chargeEventSwitch.setChecked(false);
                Toast.makeText(this, Tr.t("캘린더 권한이 없어 일정을 보여 줄 수 없습니다"), Toast.LENGTH_SHORT).show();
            }
        });
        contactsPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (!granted && contactsSwitch != null) {
                contactsSwitch.setChecked(false);
                Toast.makeText(this, Tr.t("연락처 권한이 없어 연락처를 찾을 수 없습니다"), Toast.LENGTH_SHORT).show();
            }
        });
        saveBackup = registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), this::writeBackup);
        openBackup = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::readBackup);
        locationPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (!granted && locationSwitch != null) {
                locationSwitch.setChecked(false);
                Toast.makeText(this, Tr.t("위치 권한이 없어 도시 설정을 사용합니다"), Toast.LENGTH_SHORT).show();
            }
        });
        if (setup) {
            getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
                @Override
                public void handleOnBackPressed() {
                    if (step > 0) showStep(step - 1);
                }
            });
            showStep(step);
        } else if (SECTION_THEME.equals(getIntent().getStringExtra(EXTRA_SECTION))) {
            SettingsScreen screen = new SettingsScreen(this, Tr.t("테마"), true);
            buildTheme(screen);
            setContentView(screen.root);
        } else {
            buildFull();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_STEP, step);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPreviews();   // e.g. after setting a letter shortcut
        if (shortcutSummary != null) {
            int count = 0;
            LetterShortcuts shortcuts = new LetterShortcuts(this);
            for (char letter = 'a'; letter <= 'z'; letter++) {
                for (LetterShortcuts.Press press : LetterShortcuts.Press.values()) {
                    if (shortcuts.get(letter, press) != null) count++;
                }
            }
            shortcutSummary.setText(count == 0 ? Tr.t("추천 보기 · 키를 눌러 지정") : count + Tr.t("개 지정됨 · 추천 보기"));
        }
        if (hiddenSummary != null) {
            AppVisibility visibility = new AppVisibility(this);
            hiddenSummary.setText(Tr.t("숨김 ") + visibility.hiddenCount() + Tr.t("개 · 보호 ") + visibility.protectedCount() + Tr.t("개"));
        }
        if (dotsSummary != null) {
            dotsSummary.setText(dotsSummaryText());
        }
    }

    // ----- full settings -----

    private void buildFull() {
        SettingsScreen screen = new SettingsScreen(this, getString(io.github.moooooomin.key2launcher.R.string.settings), true);
        buildHome(screen, false);
        buildClock(screen);
        buildSearch(screen);
        buildDrawer(screen, false);
        buildTheme(screen);
        buildKeyboard(screen);
        buildWeather(screen);
        buildChargeClock(screen);
        SettingsScreen.Group about = screen.group(Tr.t("정보"));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_info, Tr.t("사용법 다시 보기"), Tr.t("처음 실행할 때 나온 안내를 다시 봅니다"),
                v -> startActivity(new Intent(this, OnboardingActivity.class)));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, Tr.t("새로 생긴 기능"), Tr.t("최근 업데이트로 늘어난 기능만 모아 보기"),
                v -> startActivity(new Intent(this, OnboardingActivity.class).putExtra(OnboardingActivity.EXTRA_NEWS, true)));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, Tr.t("기본 설정 다시 하기"), Tr.t("처음 설정 단계를 다시 진행합니다"),
                v -> startActivity(new Intent(this, SettingsActivity.class).putExtra(EXTRA_SETUP, true)));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_backup, Tr.t("백업 파일로 저장"),
                Tr.t("홈 화면 배치 · 폴더 · 글자 단축키 · 숨긴 앱 · 할 일 · 모든 설정 (위젯은 자리만)"), v -> saveBackup.launch(
                        "key2-launcher-" + new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.KOREA).format(new java.util.Date()) + ".json"));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_backup, Tr.t("백업에서 복원"),
                Tr.t("저장해 둔 백업 파일을 고릅니다"), v -> openBackup.launch(new String[] {"application/json", "application/octet-stream", "text/*"}));
        about.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_backup, Tr.t("업데이트 알림"),
                Tr.t("하루에 한 번 GitHub에서 새 버전을 확인해 시계 아래에 알려 줍니다 (길게 누르면 그 버전은 숨김)"),
                LauncherPrefs.updateCheck(this), (b, on) -> putBoolean(LauncherPrefs.UPDATE_CHECK, on));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_backup, Tr.t("릴리스 페이지 열기"), Tr.t("새 버전 받기 · 바뀐 점 보기"),
                v -> startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(UpdateChecker.RELEASE_PAGE))));
        about.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_error, Tr.t("문제 기록 복사"),
                io.github.moooooomin.key2.common.CrashLog.hasCrashes(this) ? Tr.t("오류 기록과 폰 정보를 복사해 카페 댓글이나 GitHub에 붙여 넣으세요")
                        : Tr.t("기록된 오류는 없습니다 · 폰 정보만 복사됩니다"),
                v -> io.github.moooooomin.key2.common.CrashLog.copy(this, Tr.t("복사했습니다")));
        about.row(io.github.moooooomin.key2.common.R.drawable.ic_m3_info, Tr.t("KEY2 런처"), Tr.t("버전 ") + versionName(), null);
        setContentView(screen.root);
    }

    // ----- first-run setup -----

    private void showStep(int index) {
        step = Math.max(0, Math.min(STEPS.length - 1, index));
        previews.clear();
        locationSwitch = null;
        shortcutSummary = null;
        hiddenSummary = null;
        dotsSummary = null;
        SettingsScreen screen = new SettingsScreen(this, Tr.t("기본 설정 ") + (step + 1) + "/" + STEPS.length + " · " + STEPS[step], false);
        switch (step) {
            case 0:
                screen.note(Tr.t("홈 화면 뒤에 움직이는 날씨를 어떻게 보여 줄지 고릅니다. 나중에 설정에서 언제든 바꿀 수 있습니다."));
                buildWeather(screen);
                break;
            case 1:
                buildHome(screen, true);
                buildSearch(screen);
                break;
            case 2:
                buildDrawer(screen, true);
                break;
            case 3:
                buildTheme(screen);
                break;
            default:
                buildClock(screen);
                SettingsScreen.Group last = screen.group(Tr.t("마무리"));
                dotsRow(last);
                last.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, Tr.t("글자 단축키 추천 보기"),
                        Tr.t("자주 쓸 앱을 글자 키에 담아 둡니다"), v -> startActivity(new Intent(this, ShortcutSettingsActivity.class)));
                last.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_home, Tr.t("기본 홈 앱으로 설정"),
                        Tr.t("홈 버튼을 누르면 KEY2 런처가 열리게 합니다"), v -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));
                screen.note(Tr.t("기본 설정은 여기까지입니다. 제스처, 생산성 탭, 위젯 스택, 아이콘 모양, 숨긴 앱 · 보호 앱, 백업 · 복원 같은 ")
                        + Tr.t("추가 기능은 런처 설정에 들어가서 확인해 보세요! (빈 곳 길게 누르기 → 홈 화면 설정) ")
                        + Tr.t("KEY2 툴킷을 함께 쓰면 알림 숫자, 화면 끄기 · 최근 앱 제스처, Speed 키 단축키도 됩니다."));
                break;
        }
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(screen.root, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(M3.color(this, R.attr.colorSurfaceContainer));
        bar.setPadding(M3.dp(this, 12), M3.dp(this, 8), M3.dp(this, 16), M3.dp(this, 8));
        MaterialButton back = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        back.setText(step == 0 ? Tr.t("건너뛰기") : Tr.t("이전"));
        back.setOnClickListener(v -> {
            if (step == 0) finishSetup(); else showStep(step - 1);
        });
        bar.addView(back);
        TextView progress = M3.textView(this, (step + 1) + " / " + STEPS.length, R.attr.textAppearanceLabelLarge, R.attr.colorOnSurfaceVariant);
        progress.setGravity(Gravity.CENTER);
        bar.addView(progress, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton next = new MaterialButton(this, null, R.attr.materialButtonStyle);
        boolean last = step == STEPS.length - 1;
        next.setText(last ? Tr.t("런처 시작") : Tr.t("다음"));
        next.setOnClickListener(v -> {
            if (last) finishSetup(); else showStep(step + 1);
        });
        bar.addView(next);
        page.addView(bar);
        page.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets nav = insets.getInsets(android.view.WindowInsets.Type.navigationBars());
            bar.setPadding(bar.getPaddingLeft(), bar.getPaddingTop(), bar.getPaddingRight(), M3.dp(this, 8) + nav.bottom);
            return insets;
        });
        setContentView(page);
        onResume();
    }

    private void finishSetup() {
        prefs.edit().putBoolean(LauncherPrefs.SETUP_DONE, true).apply();
        finish();
    }

    // ----- sections -----

    private void buildHome(SettingsScreen screen, boolean basic) {
        SettingsScreen.Group home = screen.group(Tr.t("홈 화면"));
        home.custom(preview(new HomePreview(this, HomePreview.FOCUS_NONE), Tr.t("홈 화면 미리보기")));
        home.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_grid, Tr.t("한 줄에 놓을 앱 개수"), null,
                M3.segmented(this, new String[] {Tr.t("4개"), Tr.t("5개"), Tr.t("6개")}, LauncherPrefs.gridColumns(this) - 4,
                        i -> putInt(LauncherPrefs.GRID_COLUMNS, i + 4))));
        home.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_apps, Tr.t("아이콘 크기"), null,
                M3.segmented(this, new String[] {Tr.t("작게"), Tr.t("보통"), Tr.t("크게")}, LauncherPrefs.iconSize(this),
                        i -> putInt(LauncherPrefs.ICON_SIZE, i))));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_language, Tr.t("홈 화면에 앱 이름 표시"), null,
                LauncherPrefs.labelsHome(this), (b, on) -> putBoolean(LauncherPrefs.LABELS_HOME, on));
        if (basic) {
            return;
        }
        int rows = LauncherPrefs.gridRows(this);
        home.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_grid, Tr.t("줄 수"), Tr.t("자동은 화면에 들어가는 만큼 놓습니다"),
                M3.segmented(this, new String[] {Tr.t("자동"), "4", "5", "6", "7"}, rows == 0 ? 0 : Math.max(1, Math.min(4, rows - 3)),
                        i -> putInt(LauncherPrefs.GRID_ROWS, i == 0 ? 0 : i + 3))));
        int docks = LauncherPrefs.dockCount(this);
        home.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_apps, Tr.t("독 칸 수"), null,
                M3.segmented(this, new String[] {Tr.t("없음"), "3", "4", "5", "6"}, docks == 0 ? 0 : Math.max(1, Math.min(4, docks - 2)),
                        i -> putInt(LauncherPrefs.DOCK_COUNT, i == 0 ? 0 : i + 2))));
        home.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_language, Tr.t("앱 이름 글자 크기"), null,
                M3.segmented(this, new String[] {Tr.t("작게"), Tr.t("보통"), Tr.t("크게")}, LauncherPrefs.labelSize(this),
                        i -> putInt(LauncherPrefs.LABEL_SIZE, i))));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_image, Tr.t("배경화면 함께 움직이기"),
                Tr.t("페이지를 넘기면 배경화면도 조금씩 따라 움직입니다"), LauncherPrefs.wallpaperScroll(this),
                (b, on) -> putBoolean(LauncherPrefs.WALLPAPER_SCROLL, on));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_event, Tr.t("생산성 탭"),
                Tr.t("오른쪽 가장자리의 손잡이를 누르거나 왼쪽으로 밀면 이번 주 일정 · 할 일 · 즐겨찾는 연락처가 나옵니다 (BlackBerry처럼)"),
                LauncherPrefs.productivityTab(this), (b, on) -> putBoolean(LauncherPrefs.PRODUCTIVITY, on));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_home, Tr.t("레이아웃 잠금"),
                Tr.t("켜면 홈 화면의 아이콘과 위젯을 추가·이동·제거할 수 없습니다"),
                LauncherPrefs.lockLayout(this), (b, on) -> putBoolean(LauncherPrefs.LOCK_LAYOUT, on));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_check_circle, Tr.t("새 앱을 홈 화면에 추가"),
                Tr.t("새로 설치한 앱의 아이콘을 빈 칸에 놓습니다"),
                LauncherPrefs.autoAddNew(this), (b, on) -> putBoolean(LauncherPrefs.AUTO_ADD_NEW, on));
        boolean google = getPackageManager().getLaunchIntentForPackage(GOOGLE_APP) != null;
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_search, Tr.t("Google 앱 (오른쪽으로 쓸기)"),
                google ? Tr.t("첫 페이지에서 오른쪽으로 쓸면 Google 앱(피드)을 엽니다")
                        : Tr.t("Google 앱이 설치되어 있지 않아 지금은 동작하지 않습니다"),
                LauncherPrefs.googleFeed(this), (b, on) -> putBoolean(LauncherPrefs.GOOGLE_FEED, on));
        dotsRow(home);
        home.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_notifications, Tr.t("알림 표시 모양"), null,
                M3.segmented(this, new String[] {Tr.t("점"), Tr.t("숫자")}, LauncherPrefs.dotNumbers(this) ? 1 : 0,
                        i -> putInt(LauncherPrefs.DOT_STYLE, i))));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_grid, Tr.t("팝업 위젯"),
                Tr.t("위젯이 있는 앱은 아이콘 밑에 점 세 개가 보이고, 아이콘을 위로 쓸면 그 위젯이 뜹니다 (BlackBerry 런처처럼)"),
                LauncherPrefs.popupWidgets(this), (b, on) -> putBoolean(LauncherPrefs.POPUP_WIDGETS, on));
        home.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_touch, Tr.t("화면 회전 허용"), null,
                LauncherPrefs.allowRotation(this), (b, on) -> putBoolean(LauncherPrefs.ALLOW_ROTATION, on));
        home.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_palette, Tr.t("배경화면"), Tr.t("배경화면 앱을 엽니다"),
                v -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), Tr.t("배경화면"))));
        home.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_home, Tr.t("기본 홈 앱"), Tr.t("KEY2 런처를 기본 홈 앱으로 고릅니다"),
                v -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));
        gestureGroup(screen);
        screen.note(Tr.t("앱을 길게 누르면 앱 바로가기가 나오고(있는 앱만), 그대로 움직이면 아이콘을 옮깁니다. 바로가기를 길게 눌러 홈에 둘 수도 있습니다. ")
                + Tr.t("옮기는 동안 위의 '편집'에 놓으면 앱 이름과 아이콘을 바꿉니다. 같은 크기의 위젯끼리 겹쳐 놓으면 위젯 스택이 됩니다. ")
                + Tr.t("홈 화면 빈 곳을 길게 누르면 편집 화면이 됩니다: 페이지 추가·삭제, 기본 페이지 정하기, 배경화면 · 테마 · 위젯. ")
                + Tr.t("앱을 다른 앱 위에 놓으면 폴더가 생깁니다. 위젯을 길게 눌렀다 그 자리에 놓으면 크기를 바꿀 수 있습니다. ")
                + Tr.t("화면 끝으로 끌면 옆 페이지로 넘어갑니다."));
    }

    /** Double tap, swipe down and swipe up on the home screen. */
    private void gestureGroup(SettingsScreen screen) {
        SettingsScreen.Group g = screen.group(Tr.t("제스처"));
        gestureRow(g, Tr.t("빈 곳 두 번 누르기"), LauncherPrefs.GESTURE_DOUBLE_TAP, LauncherPrefs.gestureDoubleTap(this));
        gestureRow(g, Tr.t("아래로 쓸기"), LauncherPrefs.GESTURE_SWIPE_DOWN, LauncherPrefs.gestureSwipeDown(this));
        gestureRow(g, Tr.t("위로 쓸기 (아이콘 밖)"), LauncherPrefs.GESTURE_SWIPE_UP, LauncherPrefs.gestureSwipeUp(this));
        screen.note(Tr.t("화면 끄기 · 최근 앱 · 스크린샷은 KEY2 툴킷이 대신 합니다 (툴킷의 접근성 서비스 하나가 켜져 있어야 함). ")
                + Tr.t("런처에는 접근성 권한이 없어야 Play 프로텍트에 막히지 않기 때문입니다."));
    }

    private void gestureRow(SettingsScreen.Group group, String title, String key, int current) {
        TextView[] summary = new TextView[1];
        summary[0] = group.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_touch, title, gestureName(current), v -> {
            int now = prefs.getInt(key, current);
            String[] names = new String[HomeActions.NAMES.length];
            for (int i = 0; i < names.length; i++) names[i] = gestureName(i);
            new MaterialAlertDialogBuilder(this)
                    .setTitle(title)
                    .setSingleChoiceItems(names, now, (d, which) -> {
                        putInt(key, which);
                        summary[0].setText(gestureName(which));
                        d.dismiss();
                    })
                    .setNegativeButton(Tr.t("취소"), null)
                    .show();
        });
    }

    private static String gestureName(int action) {
        return HomeActions.NAMES[Math.max(0, Math.min(HomeActions.NAMES.length - 1, action))]
                + (HomeActions.needsToolkit(action) ? Tr.t(" (툴킷 필요)") : "");
    }

    private void dotsRow(SettingsScreen.Group group) {
        MaterialSwitch dots = group.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_notifications, Tr.t("알림 점"), "",
                LauncherPrefs.notificationDots(this), (b, on) -> {
                    putBoolean(LauncherPrefs.NOTIFICATION_DOTS, on);
                    if (on && !NotificationDots.toolkitReady(this)) {
                        explainToolkitNeeded();
                    } else if (on && !NotificationDots.permitted(this)) {
                        openNotificationAccess();
                    }
                });
        dotsSummary = (TextView) ((View) dots.getParent().getParent()).getTag();
    }

    private String dotsSummaryText() {
        if (!NotificationDots.toolkitReady(this)) return Tr.t("KEY2 툴킷(0.2.1 이상)이 있어야 합니다 · 툴킷이 알림을 확인해 알려 줍니다");
        if (!NotificationDots.permitted(this)) return Tr.t("KEY2 툴킷의 알림 접근이 필요합니다 · 켜면 권한 화면으로 갑니다");
        return Tr.t("앱 아이콘에 새 알림이 있으면 점을 찍습니다");
    }

    private void explainToolkitNeeded() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("KEY2 툴킷이 필요합니다"))
                .setMessage(Tr.t("알림 점은 KEY2 툴킷이 알림을 확인해 런처에 알려 주는 방식입니다. ")
                        + Tr.t("알림을 읽는 권한이 런처에 있으면 Play 프로텍트가 런처 설치를 막기 때문에 툴킷으로 옮겼습니다.\n\n")
                        + Tr.t("툴킷을 설치한 뒤 이 스위치를 다시 켜 주세요."))
                .setPositiveButton(Tr.t("확인"), null)
                .show();
    }

    private void openNotificationAccess() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("알림 접근 허용"))
                .setMessage(Tr.t("다음 화면에서 'KEY2 런처 알림 점'(KEY2 툴킷)의 알림 접근을 켜 주세요. 알림 점에는 어떤 앱에 알림이 있는지만 쓰고, 알림 내용은 툴킷에서 '키보드 허브'를 켰을 때만 읽으며 저장하지 않습니다.\n\n")
                        + Tr.t("'제한된 설정'이라며 켜지지 않으면: 설정 → 앱 → KEY2 툴킷 → 오른쪽 위 ⋮ → '제한된 설정 허용' 후 다시 켜 주세요."))
                .setPositiveButton(Tr.t("허용하러 가기"), (d, w) -> {
                    Intent detail = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                                    NotificationDots.LISTENER.flattenToString());
                    try {
                        startActivity(detail);
                    } catch (ActivityNotFoundException e) {
                        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                    }
                })
                .setNegativeButton(Tr.t("나중에"), null)
                .show();
    }

    private void buildClock(SettingsScreen screen) {
        SettingsScreen.Group clock = screen.group(Tr.t("시계 · 날씨 블록"));
        clock.custom(preview(new HomePreview(this, HomePreview.FOCUS_CLOCK), Tr.t("시계 블록 미리보기")));
        clock.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, Tr.t("시계 크기"), null,
                M3.segmented(this, new String[] {Tr.t("작게"), Tr.t("보통"), Tr.t("크게")}, LauncherPrefs.clockSize(this),
                        i -> putInt(LauncherPrefs.CLOCK_SIZE, i))));
        clock.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_info, Tr.t("날짜 표시"), null,
                LauncherPrefs.clockDate(this), (b, on) -> putBoolean(LauncherPrefs.CLOCK_DATE, on));
        clock.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, Tr.t("날씨 한 줄 표시"), null,
                LauncherPrefs.clockWeather(this), (b, on) -> putBoolean(LauncherPrefs.CLOCK_WEATHER, on));
        clock.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_alarm, Tr.t("다음 알람 표시"),
                Tr.t("24시간 안에 울릴 알람이 있으면 시계 아래에 보여 줍니다"), LauncherPrefs.clockAlarm(this),
                (b, on) -> putBoolean(LauncherPrefs.CLOCK_ALARM, on));
        eventSwitch = clock.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_event, Tr.t("다음 일정 표시"),
                Tr.t("24시간 안의 다음 일정을 보여 줍니다 (캘린더 권한 필요)"), LauncherPrefs.clockEvent(this), (b, on) -> {
                    putBoolean(LauncherPrefs.CLOCK_EVENT, on);
                    if (on && checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                        calendarPermission.launch(Manifest.permission.READ_CALENDAR);
                    }
                });
        screen.note(Tr.t("시계 블록은 홈 화면에서 길게 눌러 다른 칸이나 페이지로 옮기거나, 위로 끌어 '제거'할 수 있습니다. ")
                + Tr.t("다시 놓으려면 빈 곳 길게 누르기 → 아래 '위젯' → 시계 · 날씨."));
    }

    private void buildSearch(SettingsScreen screen) {
        SettingsScreen.Group search = screen.group(Tr.t("검색창"));
        search.custom(preview(new HomePreview(this, HomePreview.FOCUS_SEARCH), Tr.t("홈 화면 검색창 미리보기")));
        search.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_search, Tr.t("위치"), null,
                M3.segmented(this, new String[] {Tr.t("아래"), Tr.t("맨 위"), Tr.t("숨김")}, LauncherPrefs.searchPosition(this),
                        i -> putInt(LauncherPrefs.SEARCH_POSITION, i))));
        search.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, Tr.t("크기"), null,
                M3.segmented(this, new String[] {Tr.t("작게"), Tr.t("보통"), Tr.t("크게")}, LauncherPrefs.searchSize(this),
                        i -> putInt(LauncherPrefs.SEARCH_SIZE, i))));
        search.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_image, Tr.t("배경"), null,
                M3.segmented(this, new String[] {Tr.t("불투명"), Tr.t("반투명"), Tr.t("투명")}, LauncherPrefs.searchStyle(this),
                        i -> putInt(LauncherPrefs.SEARCH_STYLE, i))));
        screen.note(Tr.t("미리보기는 예시 배경입니다. 검색창을 숨겨도 키보드로 글자를 치거나 위로 쓸면 바로 검색할 수 있습니다."));
    }

    private void buildDrawer(SettingsScreen screen, boolean basic) {
        SettingsScreen.Group drawer = screen.group(Tr.t("앱 서랍"));
        drawer.custom(preview(new DrawerPreview(this), Tr.t("앱 서랍 미리보기")));
        drawer.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, Tr.t("자주 쓰는 앱 맨 위에 표시"),
                Tr.t("많이 연 앱이 한 줄로 먼저 나옵니다 (처음엔 독·홈 화면 앱)"),
                LauncherPrefs.drawerFrequent(this), (b, on) -> putBoolean(LauncherPrefs.DRAWER_FREQUENT, on));
        drawer.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_grid, Tr.t("글자별로 나눠 보기"),
                Tr.t("ㄱ, ㄴ … A, B … 머리글 아래에 그 글자로 시작하는 앱을 모읍니다"),
                LauncherPrefs.drawerSections(this), (b, on) -> putBoolean(LauncherPrefs.DRAWER_SECTIONS, on));
        drawer.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_language, Tr.t("서랍에 앱 이름 표시"), null,
                LauncherPrefs.labelsDrawer(this), (b, on) -> putBoolean(LauncherPrefs.LABELS_DRAWER, on));
        drawer.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, Tr.t("열면 바로 검색"),
                Tr.t("앱 서랍이 열릴 때 검색창에 커서를 둡니다"),
                LauncherPrefs.drawerSearchFocus(this), (b, on) -> putBoolean(LauncherPrefs.DRAWER_SEARCH_FOCUS, on));
        if (!basic) {
            contactsSwitch = drawer.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_call, Tr.t("검색에서 연락처도 찾기"),
                    Tr.t("앱 아래에 연락처가 나오고, 누르면 전화 화면이 열립니다. 계산 · 설정 · 웹 검색은 늘 나옵니다"),
                    LauncherPrefs.searchContacts(this), (b, on) -> {
                        putBoolean(LauncherPrefs.SEARCH_CONTACTS, on);
                        if (on && checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                            contactsPermission.launch(Manifest.permission.READ_CONTACTS);
                        }
                    });
            hiddenSummary = drawer.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_accessibility, Tr.t("숨긴 앱 · 보호된 앱"), "",
                    v -> startActivity(new Intent(this, HiddenAppsActivity.class)));
        }
    }

    private void buildTheme(SettingsScreen screen) {
        SettingsScreen.Group theme = screen.group(Tr.t("테마"));
        theme.custom(preview(new ThemePreview(this), Tr.t("테마 미리보기: 앱 서랍과 설정 화면")));
        theme.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_palette, Tr.t("색"),
                Tr.t("배경화면에서 색을 뽑거나(Material You) 원하는 색을 고릅니다"), swatches()));
        theme.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, Tr.t("밝기"),
                Tr.t("앱 서랍 · 메뉴 · 설정 화면"),
                M3.segmented(this, new String[] {Tr.t("시스템"), Tr.t("밝게"), Tr.t("어둡게")}, LauncherPrefs.themeNight(this), i -> {
                    putInt(LauncherPrefs.THEME_NIGHT, i);
                    LauncherApp.applyNightMode(this);
                })));
        theme.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_apps, Tr.t("아이콘 모양"),
                Tr.t("앱이 만든 모양 그대로(기본) 또는 모두 같은 모양으로 (아이콘 팩·직접 고른 아이콘은 그대로)"), shapeSwatches()));
        theme.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_apps, Tr.t("테마 아이콘"),
                Tr.t("지원하는 앱은 테마 색 한 가지로 그린 아이콘을 씁니다 (Android 13+, 아이콘 팩이 우선)"),
                LauncherPrefs.themedIcons(this), (b, on) -> putBoolean(LauncherPrefs.THEMED_ICONS, on));
        java.util.Map<String, String> packs = IconPack.installed(this);
        String current = LauncherPrefs.iconPack(this);
        TextView packSummary = theme.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_image, Tr.t("아이콘 팩"),
                current.isEmpty() || !packs.containsKey(current) ? (packs.isEmpty() ? Tr.t("설치된 아이콘 팩이 없습니다 · 기본 아이콘") : Tr.t("기본 아이콘")) : packs.get(current),
                v -> {
                    java.util.List<String> keys = new java.util.ArrayList<>(packs.keySet());
                    String[] names = new String[keys.size() + 1];
                    names[0] = Tr.t("기본 아이콘");
                    for (int i = 0; i < keys.size(); i++) names[i + 1] = packs.get(keys.get(i));
                    int checked = Math.max(0, keys.indexOf(LauncherPrefs.iconPack(this)) + 1);
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(packs.isEmpty() ? Tr.t("아이콘 팩 (설치된 팩 없음)") : Tr.t("아이콘 팩"))
                            .setSingleChoiceItems(names, checked, (d, which) -> {
                                prefs.edit().putString(LauncherPrefs.ICON_PACK, which == 0 ? "" : keys.get(which - 1)).apply();
                                d.dismiss();
                                recreate();
                            })
                            .setNegativeButton(Tr.t("취소"), null)
                            .show();
                });
    }

    private void buildKeyboard(SettingsScreen screen) {
        SettingsScreen.Group keyboard = screen.group(Tr.t("키보드"));
        keyboard.custom(preview(new KeyboardPreview(this), Tr.t("글자 키 단축키 미리보기")));
        shortcutSummary = keyboard.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, Tr.t("글자 단축키"), "",
                v -> startActivity(new Intent(this, ShortcutSettingsActivity.class)));
        keyboard.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, Tr.t("짧게 누르기 단축키"),
                Tr.t("켜면 글자를 짧게 눌렀을 때도 지정한 앱이 열립니다. 끄면 글자를 치는 즉시 앱 검색이 시작됩니다."),
                LauncherPrefs.shortPressShortcuts(this), (b, on) -> putBoolean(LauncherPrefs.SHORT_PRESS_SHORTCUTS, on));
    }

    private void buildWeather(SettingsScreen screen) {
        SettingsScreen.Group weather = screen.group(Tr.t("날씨"));
        weather.custom(preview(new WeatherPreview(this), Tr.t("날씨 표시 미리보기")));
        weather.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, Tr.t("날씨 크게 보기"),
                Tr.t("홈에 올 때 나오는 날씨 효과만 전체 화면으로 봅니다 (앱 서랍의 '날씨 보기' 아이콘과 같음)"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2launcher.weather.WeatherViewerActivity.class)));
        weather.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, Tr.t("날씨 애니메이션"),
                Tr.t("홈 화면 뒤에 지금 날씨를 실사 느낌의 움직이는 하늘로 보여 줍니다"),
                LauncherPrefs.weatherEnabled(this), (b, on) -> putBoolean(LauncherPrefs.WEATHER_ENABLED, on));
        weather.custom(displayModeChips());
        if (!setup) {
            weather.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_image, Tr.t("날씨 배경화면으로 설정"),
                    Tr.t("잠금 화면에도 지금 날씨가 움직입니다. 화면이 보일 때만 그리고, 홈 화면에서는 두 번 그리지 않습니다"),
                    v -> {
                        try {
                            startActivity(io.github.moooooomin.key2launcher.weather.WeatherWallpaperService.chooser(this));
                        } catch (android.content.ActivityNotFoundException e) {
                            Toast.makeText(this, Tr.t("이 폰에는 라이브 배경화면 설정 화면이 없습니다"), Toast.LENGTH_LONG).show();
                        }
                    });
        }
        io.github.moooooomin.key2launcher.weather.WeatherState cached =
                new io.github.moooooomin.key2launcher.weather.WeatherController(this).cached();
        String airNow = cached == null || cached.airDetail().isEmpty() ? "" : Tr.t(" · 지금 ") + cached.place + ": " + cached.airDetail();
        weather.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud, Tr.t("대기질 반영"),
                Tr.t("미세먼지·황사가 나쁘면 하늘을 뿌옇게(황사는 누렇게) 그리고, 시계 아래에 '미세먼지 나쁨'을 표시합니다") + airNow,
                LauncherPrefs.weatherAir(this), (b, on) -> putBoolean(LauncherPrefs.WEATHER_AIR, on));
        weather.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_rain, Tr.t("비 올 때 와이퍼"),
                Tr.t("홈 화면에 올 때 와이퍼가 지나가며 유리에 맺힌 빗방울을 닦습니다. 배경화면 위에 비가 계속 내리면 가끔 다시 닦습니다"),
                LauncherPrefs.weatherWiper(this), (b, on) -> putBoolean(LauncherPrefs.WEATHER_WIPER, on));
        weather.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_snow, Tr.t("눈 올 때 입김 그림"),
                Tr.t("누군가 차가운 유리에 입김을 불고 손가락으로 ^_^ 같은 그림을 그립니다. 김이 마르면 그림도 사라집니다"),
                LauncherPrefs.weatherBreath(this), (b, on) -> putBoolean(LauncherPrefs.WEATHER_BREATH, on));
        weather.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_florist, Tr.t("봄 꽃잎"),
                Tr.t("벚꽃 철(3월 말~4월 중순)에 비나 눈이 오지 않는 날, 분홍 꽃잎 몇 장이 바람에 날립니다"),
                LauncherPrefs.weatherPetals(this), (b, on) -> putBoolean(LauncherPrefs.WEATHER_PETALS, on));
        weather.custom(labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, Tr.t("화질"),
                Tr.t("높을수록 선명하지만 배터리를 조금 더 씁니다"),
                M3.segmented(this, new String[] {Tr.t("낮음"), Tr.t("보통"), Tr.t("높음")}, LauncherPrefs.weatherQuality(this),
                        i -> putInt(LauncherPrefs.WEATHER_QUALITY, i))));
        locationSwitch = weather.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_location, Tr.t("현재 위치 사용"),
                Tr.t("대략적인 위치(약 1km 단위)로 날씨를 가져옵니다"),
                LauncherPrefs.useLocation(this), (b, on) -> {
                    putBoolean(LauncherPrefs.USE_LOCATION, on);
                    if (on && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
                    }
                });
        citySummary = weather.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_language, Tr.t("도시"),
                LauncherPrefs.cityName(this) + Tr.t(" · 위치를 쓰지 않을 때 사용"), v -> showCityDialog());
        screen.note(Tr.t("날씨 · 대기질 정보: Open-Meteo (API 키 없음). 좌표는 약 1km 단위로 반올림해 보냅니다. ")
                + Tr.t("해 뜨고 지는 시각에 맞춰 노을과 해 진 뒤의 푸른 하늘도 보여 줍니다."));
    }

    private void buildChargeClock(SettingsScreen screen) {
        SettingsScreen.Group clock = screen.group(Tr.t("충전 시계"));
        clock.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, Tr.t("충전할 때 저절로 켜기"),
                Tr.t("Android의 '화면 보호기'에서 'KEY2 충전 시계'를 고르고, 켜질 때를 '충전 중'으로 정합니다"), v -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS));
                    } catch (android.content.ActivityNotFoundException e) {
                        startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS));
                    }
                });
        clock.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_info, Tr.t("미리 보기"), Tr.t("화면을 누르거나 아무 키나 누르면 닫힙니다"),
                v -> startActivity(new Intent(this, ChargeClockActivity.class)));
        clock.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, Tr.t("밤에는 어둡게"), Tr.t("밤 10시부터 아침 7시까지 화면을 어둡게 합니다"),
                LauncherPrefs.chargeDim(this), (b, on) -> putBoolean(LauncherPrefs.CHARGE_DIM, on));
        chargeEventSwitch = clock.switchRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_event, Tr.t("다음 일정 표시"),
                Tr.t("잠긴 화면에서도 일정 제목이 보입니다"), LauncherPrefs.chargeEvent(this), (b, on) -> {
                    putBoolean(LauncherPrefs.CHARGE_EVENT, on);
                    if (on && checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                        chargeCalendarPermission.launch(Manifest.permission.READ_CALENDAR);
                    }
                });
        screen.note(Tr.t("큰 시계와 날씨, 배터리가 다 차는 시각, 다음 알람, 알림 개수를 보여 줍니다. 알림 내용은 보여 주지 않고, 화면에 자국이 남지 않게 조금씩 움직입니다."));
    }

    /**
     * Display mode as chips that combine: "날씨 하늘" alone, or "배경 + 효과" and "잠깐 보기" (one or
     * both: the sky for a moment, then the wallpaper with or without rain / snow on it).
     */
    private View displayModeChips() {
        int mode = LauncherPrefs.weatherMode(this);
        boolean keep = LauncherPrefs.briefKeepEffects(this);
        ChipGroup group = new ChipGroup(this);
        Chip sky = modeChip(Tr.t("날씨 하늘"), mode == 1);
        Chip effects = modeChip(Tr.t("배경 + 효과"), mode == 0 || (mode == 2 && keep));
        Chip brief = modeChip(Tr.t("잠깐 보기"), mode == 2);
        group.addView(effects);
        group.addView(sky);
        group.addView(brief);
        View row = labeled(io.github.moooooomin.key2.common.R.drawable.ic_m3_image, Tr.t("표시 방식"), modeHelp(mode, keep), group);
        TextView summary = (TextView) row.getTag();
        boolean[] busy = {false};
        android.widget.CompoundButton.OnCheckedChangeListener changed = (button, on) -> {
            if (busy[0]) return;
            busy[0] = true;
            if (button == sky && on) {
                effects.setChecked(false);
                brief.setChecked(false);
            } else if (on) {
                sky.setChecked(false);
            }
            if (!sky.isChecked() && !effects.isChecked() && !brief.isChecked()) {
                button.setChecked(true);   // one way of showing the weather always stays on
            }
            busy[0] = false;
            int newMode = sky.isChecked() ? 1 : brief.isChecked() ? 2 : 0;
            boolean newKeep = brief.isChecked() && effects.isChecked();
            prefs.edit().putInt(LauncherPrefs.WEATHER_MODE, newMode).putBoolean(LauncherPrefs.BRIEF_KEEP_EFFECTS, newKeep).apply();
            summary.setText(modeHelp(newMode, newKeep));
            refreshPreviews();
        };
        sky.setOnCheckedChangeListener(changed);
        effects.setOnCheckedChangeListener(changed);
        brief.setOnCheckedChangeListener(changed);
        return row;
    }

    private Chip modeChip(String text, boolean checked) {
        Chip c = new Chip(this);
        c.setChipDrawable(com.google.android.material.chip.ChipDrawable.createFromAttributes(this, null, 0,
                R.style.Widget_Material3_Chip_Filter));
        c.setText(text);
        c.setCheckable(true);
        c.setChecked(checked);
        return c;
    }

    private static String modeHelp(int mode, boolean keep) {
        if (mode == 1) return Tr.t("배경화면 대신 지금 날씨의 하늘을 보여 줍니다");
        if (mode == 0) return Tr.t("배경화면은 그대로 두고 그 위에 비·눈·안개·번개만 그립니다 · '잠깐 보기'와 함께 고를 수 있습니다");
        return keep ? Tr.t("홈에 올 때 몇 초 날씨 하늘을 보여 준 뒤, 배경화면 위에 비·눈 같은 효과를 계속 그립니다")
                : Tr.t("홈에 올 때 몇 초 날씨 하늘을 보여 준 뒤 배경화면으로 돌아갑니다 · '배경 + 효과'와 함께 고를 수 있습니다");
    }

    private void putBoolean(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
        refreshPreviews();
    }

    private void putInt(String key, int value) {
        prefs.edit().putInt(key, value).apply();
        refreshPreviews();
    }

    private View preview(View view, String description) {
        view.setContentDescription(description);
        previews.add(view);
        return view;
    }

    private void refreshPreviews() {
        for (View v : previews) {
            if (v instanceof WeatherPreview) ((WeatherPreview) v).refresh(); else v.invalidate();
        }
    }

    /** Color theme picker: wallpaper colors first, then the fixed seed colors. */
    private View swatches() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int selected = LauncherPrefs.themeColor(this);
        int size = M3.dp(this, 36);
        for (int i = 0; i <= LauncherPrefs.SEED_COLORS.length; i++) {
            final int index = i;
            FrameLayout cell = new FrameLayout(this);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            if (i == 0) {
                dot.setColors(new int[] {0xFF5B8DEF, 0xFFB46BD6, 0xFFF0A35E});
                dot.setGradientType(GradientDrawable.SWEEP_GRADIENT);
            } else {
                dot.setColor(LauncherPrefs.SEED_COLORS[i - 1]);
            }
            if (i == selected) {
                dot.setStroke(M3.dp(this, 3), M3.color(this, R.attr.colorOnSurface));
            }
            View v = new View(this);
            v.setBackground(dot);
            cell.addView(v, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
            if (i == 0) {
                ImageView icon = new ImageView(this);
                icon.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_image);
                icon.setImageTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
                cell.addView(icon, new FrameLayout.LayoutParams(M3.dp(this, 18), M3.dp(this, 18), Gravity.CENTER));
            }
            cell.setContentDescription(i == 0 ? Tr.t("배경화면 색") : LauncherPrefs.SEED_NAMES[i - 1]);
            cell.setOnClickListener(x -> {
                putInt(LauncherPrefs.THEME_COLOR, index);
                recreate();
            });
            row.addView(cell, new LinearLayout.LayoutParams(0, M3.dp(this, 48), 1f));
        }
        return row;
    }

    /** The icon shapes, each drawn as a sample icon; tap one to use it. */
    private View shapeSwatches() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int selected = LauncherPrefs.iconShape(this);
        for (int i = 0; i < IconShapes.NAMES.length; i++) {
            final int index = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView sample = new ImageView(this);
            sample.setImageDrawable(IconShapes.apply(sampleIcon(), i));
            int size = M3.dp(this, 40);
            cell.addView(sample, new LinearLayout.LayoutParams(size, size));
            TextView name = M3.textView(this, IconShapes.NAMES[i], R.attr.textAppearanceLabelSmall,
                    i == selected ? R.attr.colorPrimary : R.attr.colorOnSurfaceVariant);
            name.setPadding(0, M3.dp(this, 4), 0, 0);
            name.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.addView(name);
            if (i == selected) {
                GradientDrawable ring = new GradientDrawable();
                ring.setCornerRadius(M3.dp(this, 12));
                ring.setStroke(M3.dp(this, 2), M3.color(this, R.attr.colorPrimary));
                cell.setBackground(ring);
            }
            cell.setPadding(M3.dp(this, 2), M3.dp(this, 6), M3.dp(this, 2), M3.dp(this, 6));
            cell.setContentDescription(Tr.t("아이콘 모양 ") + IconShapes.NAMES[i]);
            cell.setOnClickListener(v -> {
                putInt(LauncherPrefs.ICON_SHAPE, index);
                recreate();
            });
            row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return row;
    }

    /** An adaptive icon in the theme colours, to show the shapes on. */
    private android.graphics.drawable.Drawable sampleIcon() {
        android.graphics.drawable.Drawable glyph = getDrawable(io.github.moooooomin.key2.common.R.drawable.ic_m3_apps);
        if (glyph != null) {
            glyph = glyph.mutate();
            glyph.setTint(M3.color(this, R.attr.colorOnPrimary));
        }
        return new android.graphics.drawable.AdaptiveIconDrawable(
                new android.graphics.drawable.ColorDrawable(M3.color(this, R.attr.colorPrimary)),
                new android.graphics.drawable.InsetDrawable(glyph, 0.32f));
    }

    // ----- backup -----

    private void writeBackup(android.net.Uri uri) {
        if (uri == null) return;
        try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new java.io.IOException("no stream");
            out.write(Backup.export(this).toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            Toast.makeText(this, Tr.t("백업했습니다"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, Tr.t("백업하지 못했습니다: ") + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void readBackup(android.net.Uri uri) {
        if (uri == null) return;
        org.json.JSONObject root;
        try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new java.io.IOException("no stream");
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) buffer.write(chunk, 0, n);
            root = new org.json.JSONObject(buffer.toString(java.nio.charset.StandardCharsets.UTF_8.name()));
        } catch (Exception e) {
            Toast.makeText(this, Tr.t("파일을 읽지 못했습니다"), Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("백업에서 복원할까요?"))
                .setMessage(Tr.t("지금의 홈 화면 배치와 설정이 백업의 것으로 바뀝니다. 위젯은 자리와 크기만 남고, 그 자리를 누르면 다시 놓입니다."))
                .setPositiveButton(Tr.t("복원"), (d, w) -> {
                    try {
                        int dropped = Backup.restore(this, root);
                        Toast.makeText(this, dropped > 0 ? Tr.t("복원했습니다 · 위젯 ") + dropped + Tr.t("개는 그 자리를 눌러 다시 놓아 주세요") : Tr.t("복원했습니다"),
                                Toast.LENGTH_LONG).show();
                        startActivity(new Intent(this, LauncherActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                        finish();
                    } catch (org.json.JSONException e) {
                        Toast.makeText(this, Tr.t("복원하지 못했습니다: ") + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(Tr.t("취소"), null)
                .show();
    }

    /** Title, optional summary and a control under them, for rows whose control is too wide to sit at the end. */
    private View labeled(int icon, String title, String summary, View control) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(M3.iconBadge(this, icon, R.attr.colorSecondaryContainer, R.attr.colorOnSecondaryContainer));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(M3.dp(this, 16), 0, 0, 0);
        texts.addView(M3.textView(this, title, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface));
        if (summary != null) {
            TextView sub = M3.textView(this, summary, R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
            texts.addView(sub);
            box.setTag(sub);   // lets callers update the summary
        }
        head.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(head);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = M3.dp(this, 12);
        box.addView(control, lp);
        return box;
    }

    /** Material 3 dialog with an outlined text field; stays open while the search runs. */
    private void showCityDialog() {
        TextInputLayout layout = new TextInputLayout(this, null, R.attr.textInputOutlinedStyle);
        layout.setHint(Tr.t("도시 이름"));
        layout.setHelperText(Tr.t("예: 부산, 강릉, Tokyo (해외는 영문 권장)"));
        layout.setStartIconDrawable(io.github.moooooomin.key2.common.R.drawable.ic_m3_search);
        TextInputEditText input = new TextInputEditText(layout.getContext());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        layout.addView(input);
        LinearLayout box = new LinearLayout(this);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 8), pad, 0);
        box.addView(layout, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("도시 찾기"))
                .setView(box)
                .setPositiveButton(Tr.t("찾기"), null)
                .setNegativeButton(Tr.t("취소"), null)
                .create();
        dialog.setOnShowListener(d -> {
            View find = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            Runnable go = () -> searchCity(dialog, layout, find, String.valueOf(input.getText()).trim());
            find.setOnClickListener(v -> go.run());
            input.setOnEditorActionListener((v, actionId, e) -> {
                go.run();
                return true;
            });
            input.requestFocus();
        });
        dialog.show();
    }

    private void searchCity(AlertDialog dialog, TextInputLayout layout, View find, String name) {
        if (name.isEmpty()) {
            layout.setError(Tr.t("도시 이름을 입력하세요"));
            return;
        }
        layout.setError(null);
        find.setEnabled(false);
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            WeatherClient.Place place = null;
            try {
                place = WeatherClient.geocode(name);
            } catch (Exception ignored) {
                // Offline or service error.
            }
            WeatherClient.Place result = place;
            main.post(() -> {
                find.setEnabled(true);
                if (result == null) {
                    layout.setError("'" + name + Tr.t("'을(를) 찾지 못했습니다"));
                    return;
                }
                prefs.edit()
                        .putString(LauncherPrefs.CITY_NAME, result.name)
                        .putFloat(LauncherPrefs.CITY_LAT, (float) result.lat)
                        .putFloat(LauncherPrefs.CITY_LON, (float) result.lon)
                        .apply();
                getSharedPreferences("weather_cache", MODE_PRIVATE).edit().putLong("at", 0L).apply();
                if (citySummary != null) citySummary.setText(result.name + Tr.t(" · 위치를 쓰지 않을 때 사용"));
                dialog.dismiss();
                Toast.makeText(this, result.name + Tr.t("(으)로 설정했습니다"), Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }
}
