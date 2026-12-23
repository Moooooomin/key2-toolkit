package io.github.moooooomin.key2toolkit;

import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2.common.ui.StatusCard;
import io.github.moooooomin.key2toolkit.ime.ImeIndicatorService;
import io.github.moooooomin.key2.common.Tr;

/** Toolkit home: readiness card, features, permissions, and what's coming next (Material 3). */
public class MainActivity extends AppCompatActivity {

    private StatusCard status;
    private TextView indicatorSummary;
    private TextView accessibilitySummary;
    private TextView notificationSummary;
    private TextView speedSummary;
    private TextView textSummary;
    private TextView dotsSummary;
    private TextView touchpadSummary;
    private TextView langSummary;
    private TextView appKeysSummary;
    private TextView hubSummary;
    private TextView macroSummary;
    private TextView clipSummary;
    private TextView glanceSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("KEY2 툴킷"), false);

        status = new StatusCard(this);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = io.github.moooooomin.key2.common.ui.M3.dp(this, 8);
        screen.content.addView(status.card, lp);

        SettingsScreen.Group features = screen.group(Tr.t("기능"));
        indicatorSummary = features.actionRow(R.drawable.ic_m3_language, Tr.t("한/영 표시"),
                Tr.t("키보드가 열려 있을 때 상단바에 KR/EN 표시"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.ime.IndicatorActivity.class)));
        langSummary = features.actionRow(R.drawable.ic_m3_language, Tr.t("한/영 전환 키"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.lang.LangKeyActivity.class)));
        speedSummary = features.actionRow(R.drawable.ic_m3_bolt, Tr.t("Speed 키 단축키"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.keys.SpeedKeyActivity.class)));
        appKeysSummary = features.actionRow(R.drawable.ic_m3_keyboard, Tr.t("앱별 키"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.keys.AppKeysActivity.class)));
        features.actionRow(R.drawable.ic_m3_keyboard, Tr.t("키 편의 기능"), Tr.t("한 번 눌러 고정하는 Shift·Alt · 키 바꾸기"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.keys.KeyTweaksActivity.class)));
        features.actionRow(R.drawable.ic_m3_layers, Tr.t("프라이버시 셰이드"), Tr.t("화면을 가리고 띠 하나만 보이게"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.shade.PrivacyShadeActivity.class)));
        features.actionRow(R.drawable.ic_m3_search, Tr.t("명령창"), Tr.t("Speed + Space · 앱 · 연락처 · 설정 · 계산 · 웹 검색"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.command.CommandHelpActivity.class)));
        textSummary = features.actionRow(R.drawable.ic_m3_keyboard, Tr.t("텍스트 확장"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.text.SnippetsActivity.class)));
        dotsSummary = features.actionRow(R.drawable.ic_m3_notifications, Tr.t("런처 알림 점"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.dots.DotsActivity.class)));
        hubSummary = features.actionRow(R.drawable.ic_m3_sms, Tr.t("키보드 허브"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.hub.HubActivity.class)));
        touchpadSummary = features.actionRow(R.drawable.ic_m3_touch, Tr.t("터치패드"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.touchpad.TouchpadActivity.class)));

        macroSummary = features.actionRow(R.drawable.ic_m3_bolt, Tr.t("키 매크로"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.macro.MacrosActivity.class)));
        clipSummary = features.actionRow(R.drawable.ic_m3_layers, Tr.t("클립보드 기록"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.clip.ClipHistoryActivity.class)));
        glanceSummary = features.actionRow(R.drawable.ic_m3_notifications, Tr.t("알림 잠깐 보기"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.glance.GlanceActivity.class)));

        SettingsScreen.Group permissions = screen.group(Tr.t("권한"));
        accessibilitySummary = permissions.actionRow(R.drawable.ic_m3_accessibility, Tr.t("접근성 서비스"), "", v -> openAccessibilitySettings());
        notificationSummary = permissions.actionRow(R.drawable.ic_m3_notifications, Tr.t("알림"), "", v -> requestNotifications());
        screen.note(Tr.t("접근성 서비스는 기능마다 따로 켭니다. 한/영 표시는 키보드 창이 떠 있는지만 확인하고, ")
                + Tr.t("키 단축키는 툴킷이 쓰는 키(Speed 키 조합 · 앱별 키 · PC 키 · 고정 Shift/Alt)를 누를 때만 어느 앱이 앞에 있는지와 스크롤할 곳을 확인합니다(저장·전송 없음). 프라이버시 셰이드가 저절로 켜질 앱을 골랐으면 앞에 나온 앱도 확인합니다. 텍스트 확장만 입력창의 글자를 보고 정해 둔 말을 바꿉니다(저장·전송 없음). ")
                + Tr.t("런처 알림 점은 어떤 앱에 알림이 몇 개 있는지만 KEY2 런처에 알려 줍니다. ")
                + Tr.t("알림 제목과 내용은 키보드 허브를 켰을 때만 읽고, 메모리에만 두며 저장하거나 보내지 않습니다. ")
                + Tr.t("터치패드는 키보드 위 터치를 받아 화면에 끌기·누르기를 대신 보내고, 키보드 창과 입력 칸의 커서만 확인합니다. ")
                + Tr.t("런처의 제스처 중 화면 끄기 · 최근 앱 · 스크린샷은 툴킷의 접근성 서비스 중 하나가 켜져 있어야 동작합니다."));


        SettingsScreen.Group help = screen.group(Tr.t("도움말"));
        help.actionRow(R.drawable.ic_m3_error, Tr.t("문제 기록 복사"),
                io.github.moooooomin.key2.common.CrashLog.hasCrashes(this) ? Tr.t("오류 기록과 폰 정보를 복사해 카페 댓글이나 GitHub에 붙여 넣으세요")
                        : Tr.t("기록된 오류는 없습니다 · 폰 정보만 복사됩니다"),
                v -> io.github.moooooomin.key2.common.CrashLog.copy(this, Tr.t("복사했습니다")));
        help.actionRow(R.drawable.ic_m3_info, Tr.t("사용법 다시 보기"), Tr.t("기능마다 움직이는 그림과 켜는 방법"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.class)));
        help.actionRow(R.drawable.ic_m3_bolt, Tr.t("새로 생긴 기능"), Tr.t("최근 업데이트로 늘어난 기능만 모아 보기"), v -> openNews());

        setContentView(screen.root);
        if (savedInstanceState == null && !ToolkitPrefs.get(this).getBoolean(ToolkitPrefs.ONBOARDING_DONE, false)) {
            startActivity(new Intent(this, io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.class));
        } else if (savedInstanceState == null && ToolkitPrefs.get(this).getInt(ToolkitPrefs.NEWS_SEEN, 0)
                < io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.NEWS) {
            openNews();   // updated: what is new, once
        }
    }

    private void openNews() {
        startActivity(new Intent(this, io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.class)
                .putExtra(io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.EXTRA_NEWS, true));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refresh();
    }

    private void refresh() {
        boolean serviceOn = isServiceEnabled();
        boolean notificationsOn = getSystemService(NotificationManager.class).areNotificationsEnabled();
        speedSummary.setText(ToolkitPrefs.serviceEnabled(this, io.github.moooooomin.key2toolkit.keys.KeyShortcutService.class)
                ? Tr.t("켜짐 · Speed 키 + 글자로 앱 실행") : Tr.t("꺼짐 · Speed 키 + 글자로 어디서든 앱 실행"));
        appKeysSummary.setText(ToolkitPrefs.serviceEnabled(this, io.github.moooooomin.key2toolkit.keys.KeyShortcutService.class)
                ? Tr.t("켜짐 · Space로 한 화면 내리기 · Sym + 글자로 Esc·Tab·방향키")
                : Tr.t("꺼짐 · 'KEY2 키 단축키' 서비스를 켜면 동작"));
        textSummary.setText(ToolkitPrefs.serviceEnabled(this, io.github.moooooomin.key2toolkit.text.TextExpandService.class)
                ? Tr.t("켜짐 · ':웃음 ' → 😄") : Tr.t("꺼짐 · ':웃음 ' → 😄 같은 상용구"));
        accessibilitySummary.setText(serviceOn ? Tr.t("켜짐")
                : isRestrictedByAndroid() ? Tr.t("막힘 · 앱 정보 → ⋮ → 제한된 설정 허용 후 켜기") : Tr.t("꺼짐 · 눌러서 켜기"));
        notificationSummary.setText(notificationsOn ? Tr.t("허용됨") : Tr.t("꺼짐 · 눌러서 허용"));
        dotsSummary.setText(dotsAllowed()
                ? Tr.t("켜짐 · KEY2 런처 아이콘에 새 알림 점 표시")
                : isRestrictedByAndroid() ? Tr.t("막힘 · 앱 정보 → ⋮ → 제한된 설정 허용 후 켜기")
                : Tr.t("꺼짐 · 눌러서 알림 접근 허용 (내용은 키보드 허브를 켰을 때만 읽음)"));
        boolean hubOn = io.github.moooooomin.key2toolkit.hub.HubStore.enabled(this);
        hubSummary.setText(!hubOn ? Tr.t("꺼짐 · 알림을 런처의 생산성 탭에서 키로 확인 · 답장 (선택)")
                : dotsAllowed() ? Tr.t("켜짐 · 런처 생산성 탭 → 알림 · Peek")
                : Tr.t("켜짐 · 알림 접근이 필요합니다"));
        io.github.moooooomin.key2toolkit.hub.HubActivity.ensureBound(this);
        int langMode = io.github.moooooomin.key2toolkit.lang.LangSwitch.mode(this);
        int macros = io.github.moooooomin.key2toolkit.macro.MacroStore.all(this).size();
        macroSummary.setText((macros == 0 ? "" : macros + Tr.t("개 · ")) + Tr.t("글 넣기 · 앱 열기 · 키를 묶어 키 하나로"));
        clipSummary.setText((io.github.moooooomin.key2toolkit.clip.ClipStore.enabled(this) ? Tr.t("켜짐 · ") : Tr.t("꺼짐 · "))
                + Tr.t("최근에 복사한 글을 Sym + V로 골라 붙여넣기 (Shizuku)"));
        glanceSummary.setText((io.github.moooooomin.key2toolkit.glance.Glance.enabled(this) ? Tr.t("켜짐 · ") : Tr.t("꺼짐 · "))
                + Tr.t("알림이 오면 꺼진 화면을 몇 초만 켜기 · 알림 LED"));
        langSummary.setText(langMode == io.github.moooooomin.key2toolkit.lang.LangSwitch.KEY_OFF
                ? Tr.t("꺼짐 · Shift + Space 등 원하는 키로 한/영 전환")
                : !io.github.moooooomin.key2toolkit.lang.LangSwitch.permitted(this) ? Tr.t("권한 필요 · 눌러서 받기")
                : Tr.t("켜짐 · ") + (langMode == io.github.moooooomin.key2toolkit.lang.LangSwitch.KEY_SHIFT_SPACE ? "Shift + Space"
                        : ToolkitPrefs.keyName(io.github.moooooomin.key2toolkit.lang.LangSwitch.keyCode(this))));
        touchpadSummary.setText(ToolkitPrefs.serviceEnabled(this, io.github.moooooomin.key2toolkit.touchpad.TouchpadService.class)
                ? Tr.t("켜짐 · ") + io.github.moooooomin.key2toolkit.touchpad.TouchpadPrefs.modeName(this) + Tr.t(" · Speed 키 두 번으로 전환")
                : Tr.t("꺼짐 · 키보드로 마우스 포인터 · 글자 커서"));
        indicatorSummary.setText(serviceOn && notificationsOn
                ? Tr.t("동작 중 · 키보드가 열려 있을 때 상단바에 KR/EN 표시")
                : Tr.t("권한이 필요합니다"));
        if (serviceOn && notificationsOn) {
            status.set(true, R.drawable.ic_m3_check_circle, Tr.t("준비 완료"),
                    Tr.t("입력창을 눌러 키보드를 열면 상단바에 KR 또는 EN이 표시됩니다."), null, null);
        } else if (!serviceOn && isRestrictedByAndroid()) {
            // Android 13+ blocks accessibility for apps installed outside an app store until the user allows it.
            status.set(false, R.drawable.ic_m3_error, Tr.t("제한된 설정을 허용해 주세요"),
                    Tr.t("Android가 스토어 밖에서 설치한 앱의 접근성을 막아 두었습니다.\n")
                            + Tr.t("① 앱 정보 열기 → ② 오른쪽 위 ⋮ → ③ '제한된 설정 허용' → ④ 접근성에서 다시 켜기"),
                    Tr.t("앱 정보 열기"), v -> openAppInfo(), Tr.t("접근성 설정"), v -> openAccessibilitySettings());
        } else if (!serviceOn) {
            boolean mayBeRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
            status.set(false, R.drawable.ic_m3_error, Tr.t("접근성 서비스를 켜 주세요"),
                    mayBeRestricted
                            ? Tr.t("설정 → 접근성 → 한/영 표시를 켜면 바로 동작합니다.\n")
                                    + Tr.t("'제한된 설정'이라며 켜지지 않으면: 앱 정보 → 오른쪽 위 ⋮ → '제한된 설정 허용' 후 다시 켜 주세요.")
                            : Tr.t("설정 → 접근성 → 한/영 표시를 켜면 바로 동작합니다."),
                    Tr.t("켜는 방법 보기"), v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.ime.IndicatorActivity.class)),
                    Tr.t("설정 열기"), v -> openAccessibilitySettings());
        } else {
            status.set(false, R.drawable.ic_m3_error, Tr.t("알림을 허용해 주세요"),
                    Tr.t("상단바 KR/EN 아이콘은 알림으로 표시됩니다."), Tr.t("허용"), v -> requestNotifications());
        }
    }

    private void openAppInfo() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
    }

    /**
     * Best effort: true when Android's "restricted settings" protection is still on for this app
     * (sideloaded APK, Android 13+). Unknown on some builds; the card then shows the hint anyway.
     */
    private boolean isRestrictedByAndroid() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return false;
        }
        try {
            AppOpsManager ops = getSystemService(AppOpsManager.class);
            int mode = ops.unsafeCheckOpNoThrow("android:access_restricted_settings", Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ERRORED || mode == AppOpsManager.MODE_IGNORED;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** True when the user allowed the launcher's notification dots (the toolkit's notification listener). */
    private boolean dotsAllowed() {
        return androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(this).contains(getPackageName());
    }

    private void openAccessibilitySettings() {
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }

    private void requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
        } else {
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) {
            return false;
        }
        ComponentName service = new ComponentName(this, ImeIndicatorService.class);
        return enabled.contains(service.flattenToString()) || enabled.contains(service.flattenToShortString());
    }
}
