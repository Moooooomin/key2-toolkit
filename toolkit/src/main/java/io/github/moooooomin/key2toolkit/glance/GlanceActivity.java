package io.github.moooooomin.key2toolkit.glance;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.actions.GlobalActions;
import io.github.moooooomin.key2toolkit.dots.DotsActivity;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;

/** The glance screen's settings, and the way to the phone's own notification light colours. */
public class GlanceActivity extends AppCompatActivity {

    private static final int[] SECONDS = {4, 6, 10};
    private SettingsScreen.Group needs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("알림 잠깐 보기"), true);
        FeatureHelp.demo(screen, DemoView.GLANCE);
        SettingsScreen.Group g = screen.group(null);
        g.switchRow(R.drawable.ic_m3_notifications, Tr.t("알림이 오면 화면 잠깐 켜기"),
                Tr.t("화면이 꺼져 있을 때 시계와 알림이 온 앱의 아이콘을 어둡게 보여 줍니다"), Glance.enabled(this), (b, on) -> {
                    ToolkitPrefs.get(this).edit().putBoolean(Glance.ENABLED, on).apply();
                    refresh();
                });
        android.widget.LinearLayout time = new android.widget.LinearLayout(this);
        time.setOrientation(android.widget.LinearLayout.VERTICAL);
        time.addView(M3.textView(this, Tr.t("켜져 있는 시간"), com.google.android.material.R.attr.textAppearanceBodyLarge,
                com.google.android.material.R.attr.colorOnSurface));
        String[] names = new String[SECONDS.length];
        int now = 1;
        for (int i = 0; i < SECONDS.length; i++) {
            names[i] = String.format(java.util.Locale.KOREA, Tr.t("%d초"), SECONDS[i]);
            if (SECONDS[i] == Glance.seconds(this)) now = i;
        }
        time.addView(M3.segmented(this, names, now, i -> ToolkitPrefs.get(this).edit().putInt(Glance.SECONDS, SECONDS[i]).apply()));
        g.custom(time);
        g.switchRow(R.drawable.ic_m3_moon, Tr.t("밤에도 켜기"), Tr.t("끄면 밤 11시부터 아침 7시까지는 켜지 않습니다"), Glance.atNight(this),
                (b, on) -> ToolkitPrefs.get(this).edit().putBoolean(Glance.NIGHT, on).apply());
        g.actionRow(R.drawable.ic_m3_info, Tr.t("미리 보기"), Tr.t("화면을 누르면 닫힙니다"), v -> startActivity(
                new Intent(this, GlanceScreenActivity.class).putExtra(GlanceScreenActivity.EXTRA_PREVIEW, true)
                        .putExtra(GlanceScreenActivity.EXTRA_PACKAGE, getPackageName())));
        needs = screen.group(Tr.t("필요한 것"));
        screen.note(Tr.t("알림 제목과 내용은 보여 주지 않습니다. 주머니 속이나 뒤집어 둔 폰에서는 켜지지 않고, 방해 금지 모드에서 막힌 알림이나 소리가 나지 않는 알림에도 켜지지 않습니다. ")
                + Tr.t("KEY2는 LCD 화면이라 늘 켜 두는 화면(AOD) 대신 잠깐만 켭니다. 폰 설정의 '주변 화면 표시'와 함께 켜면 화면이 두 번 켜질 수 있습니다."));
        SettingsScreen.Group light = screen.group(Tr.t("알림 LED"));
        light.actionRow(R.drawable.ic_m3_palette, Tr.t("앱마다 LED 색 정하기"),
                Tr.t("LineageOS에 들어 있는 기능입니다: 설정 → 알림 → 알림 표시등"),
                v -> {
                    try {
                        startActivity(new Intent("android.settings.NOTIFICATION_SETTINGS"));
                    } catch (android.content.ActivityNotFoundException | SecurityException e) {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                    }
                });
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        needs.clear();
        boolean access = DotsActivity.allowed(this), service = GlobalActions.host() != null;
        needs.actionRow(R.drawable.ic_m3_notifications, Tr.t("알림 접근 허용"), access ? "✓ " + Tr.t("켜짐") : Tr.t("꺼짐 · 눌러서 허용"),
                v -> DotsActivity.openAccess(this));
        needs.actionRow(R.drawable.ic_m3_accessibility, Tr.t("접근성 서비스"),
                service ? "✓ " + Tr.t("켜짐") : Tr.t("툴킷 접근성 서비스 하나가 켜져 있어야 합니다"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    }
}
