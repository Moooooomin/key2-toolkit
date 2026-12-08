package io.github.moooooomin.key2toolkit.ime;

import android.app.NotificationManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.lang.LangKeyActivity;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;

/**
 * The KR/EN indicator: first how it looks (the status bar while typing), then how to turn it on:
 * notifications (the letters are a notification icon) and the accessibility service, drawn step by step.
 */
public class IndicatorActivity extends AppCompatActivity {

    private SettingsScreen.Group steps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("한/영 표시"), true);
        FeatureHelp.demo(screen, DemoView.INDICATOR);
        screen.note(Tr.t("키보드가 열려 있을 때만 상단바 시계 옆에 지금 입력 언어(KR · EN)를 보여 줍니다. ")
                + Tr.t("키보드를 닫으면 사라지고, 상단바를 내리면 '한국어 입력 중'처럼 글로도 보입니다."));
        steps = screen.group(Tr.t("켜는 방법"));
        SettingsScreen.Group more = screen.group(Tr.t("함께 쓰면 좋은 기능"));
        more.actionRow(R.drawable.ic_m3_language, Tr.t("한/영 전환 키"), Tr.t("Shift + Space 등 원하는 키로 언어 바꾸기 · 진동으로 알림"),
                v -> startActivity(new Intent(this, LangKeyActivity.class)));
        screen.note(Tr.t("이 서비스는 화면 내용을 읽지 않고, 키보드 창이 떠 있는지와 지금 키보드 언어만 확인합니다."));
        setContentView(screen.root);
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
        steps.clear();
        boolean notify = getSystemService(NotificationManager.class).areNotificationsEnabled();
        boolean on = ToolkitPrefs.serviceEnabled(this, ImeIndicatorService.class);
        steps.actionRow(R.drawable.ic_m3_notifications, Tr.t("① 알림 허용"),
                notify ? "✓ " + Tr.t("허용됨") : Tr.t("꺼짐 · 눌러서 허용 (KR · EN은 알림 아이콘으로 표시됩니다)"),
                v -> requestNotifications());
        steps.actionRow(R.drawable.ic_m3_accessibility, Tr.t("② 접근성에서 '한/영 표시' 켜기"),
                on ? "✓ " + Tr.t("켜짐") : Tr.t("꺼짐 · 눌러서 접근성 열기 → 아래 그림처럼"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        FeatureHelp.accessibilityGuide(this, steps, ImeIndicatorService.class, getString(io.github.moooooomin.key2toolkit.R.string.service_label), true);
    }

    private boolean asked;

    private void requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !asked
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            asked = true;   // a second tap (Android stops asking after two refusals) opens the app's notification settings
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
        } else {
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }
    }
}
