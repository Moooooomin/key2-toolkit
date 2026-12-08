package io.github.moooooomin.key2toolkit.dots;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.keys.SharedShortcuts;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;

/** The KEY2 launcher's notification dots: how they look, and the notification access they need. */
public class DotsActivity extends AppCompatActivity {

    private SettingsScreen.Group steps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("런처 알림 점"), true);
        FeatureHelp.demo(screen, DemoView.DOTS);
        screen.note(Tr.t("점 모양(점 · 숫자)은 KEY2 런처 설정의 '알림 배지 모양'에서 바꿉니다."));
        steps = screen.group(Tr.t("켜는 방법"));
        screen.note(Tr.t("툴킷은 어떤 앱에 알림이 몇 개 있는지만 KEY2 런처에 알려 줍니다. ")
                + Tr.t("알림 제목과 내용은 '키보드 허브'를 켰을 때만 읽고, 메모리에만 두며 저장하거나 보내지 않습니다."));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        steps.clear();
        boolean on = allowed(this);
        steps.actionRow(R.drawable.ic_m3_notifications, Tr.t("알림 접근 허용"),
                on ? "✓ " + Tr.t("켜짐")
                        : ToolkitPrefs.restrictedByAndroid(this) ? Tr.t("막힘 · 앱 정보 → ⋮ → 제한된 설정 허용 후 켜기")
                        : Tr.t("꺼짐 · 눌러서 'KEY2 런처 알림 점'의 '알림 액세스 허용'을 켜 주세요"),
                v -> {
                    if (!on && ToolkitPrefs.restrictedByAndroid(this)) FeatureHelp.openAppInfo(this); else openAccess(this);
                });
        boolean launcher = SharedShortcuts.launcherInstalled(this);
        steps.row(launcher ? R.drawable.ic_m3_check_circle : R.drawable.ic_m3_error, Tr.t("KEY2 런처"),
                launcher ? Tr.t("설치됨 · 기본 홈 앱일 때 아이콘에 점이 뜹니다") : Tr.t("설치되어 있지 않습니다 · 점은 KEY2 런처 아이콘에만 뜹니다"), null);
    }

    /** True when the user allowed the toolkit's notification listener (dots, and the keyboard Hub when on). */
    public static boolean allowed(android.content.Context context) {
        return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.getPackageName());
    }

    /** Opens the toolkit's own notification access page (or the list, where that page is missing). */
    public static void openAccess(Activity activity) {
        Intent detail = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        new ComponentName(activity, DotListenerService.class).flattenToString());
        try {
            activity.startActivity(detail);
        } catch (android.content.ActivityNotFoundException e) {
            activity.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        }
    }
}
