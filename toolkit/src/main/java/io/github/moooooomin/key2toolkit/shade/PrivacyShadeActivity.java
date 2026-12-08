package io.github.moooooomin.key2toolkit.shade;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/** Privacy shade settings: try it, how dark, how tall the clear band is, and how to turn it on quickly. */
public class PrivacyShadeActivity extends AppCompatActivity {

    private SettingsScreen.Group padStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("프라이버시 셰이드"), true);
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.demo(screen, io.github.moooooomin.key2toolkit.onboarding.DemoView.SHADE_SCENES);
        screen.note(Tr.t("화면을 어둡게 가리고 띠 하나만 보이게 해서 옆 사람이 화면을 읽기 어렵게 합니다. ")
                + Tr.t("화면은 그대로 누를 수 있고, 오른쪽 끝의 작은 손잡이를 끌어 띠를 옮기고 두 번 눌러 닫습니다. ")
                + Tr.t("빠른 설정 타일 '프라이버시 셰이드'나 툴킷 아이콘을 길게 눌러서도 켭니다."));
        SettingsScreen.Group g = screen.group(null);
        g.actionRow(R.drawable.ic_m3_layers, Tr.t("켜기 / 끄기"), Tr.t("툴킷 접근성 서비스 하나가 켜져 있어야 합니다"),
                v -> PrivacyShade.toggle(this));
        g.custom(slider(Tr.t("어둡기"), PrivacyShade.OPACITY, PrivacyShade.opacity(this), 0.5f, 0.97f));
        g.custom(slider(Tr.t("보이는 띠 높이"), PrivacyShade.BAND, PrivacyShade.band(this), 0.12f, 0.5f));

        SettingsScreen.Group pad = screen.group(Tr.t("터치패드"));
        pad.switchRow(R.drawable.ic_m3_touch, Tr.t("터치패드로 띠 옮기기"),
                Tr.t("셰이드가 떠 있는 동안 키보드를 위아래로 쓸어 띠를 옮깁니다. 그동안 스크롤 · 커서 · 누르기 같은 다른 터치패드 기능은 쉽니다"),
                PrivacyShade.padMoves(this), (b, on) -> {
                    ToolkitPrefs.get(this).edit().putBoolean(PrivacyShade.PAD, on).apply();
                    refreshPad();
                });
        padStatus = screen.group(null);
        screen.note(Tr.t("글자를 입력하는 중에는 키보드 앱의 쓸기 동작이 그대로이고, Speed 키를 누른 채 쓸면 띠가 움직입니다. 셰이드를 닫으면 터치패드는 원래대로 돌아옵니다."));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPad();
    }

    /** Moving the band with the pad needs the touch pad's service: says so while it is off. */
    private void refreshPad() {
        padStatus.clear();
        if (!PrivacyShade.padMoves(this)
                || ToolkitPrefs.serviceEnabled(this, io.github.moooooomin.key2toolkit.touchpad.TouchpadService.class)) {
            return;
        }
        padStatus.actionRow(R.drawable.ic_m3_accessibility, Tr.t("KEY2 터치패드 서비스가 꺼져 있습니다"),
                Tr.t("띠를 터치패드로 옮기려면 접근성에서 'KEY2 터치패드'를 켜 주세요"),
                v -> startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    }

    private android.view.View slider(String title, String key, float value, float min, float max) {
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = M3.dp(this, 16);
        box.setPadding(pad, M3.dp(this, 12), pad, M3.dp(this, 4));
        box.addView(M3.textView(this, title, com.google.android.material.R.attr.textAppearanceTitleMedium,
                com.google.android.material.R.attr.colorOnSurface));
        com.google.android.material.slider.Slider slider = new com.google.android.material.slider.Slider(this);
        slider.setValueFrom(min);
        slider.setValueTo(max);
        slider.setValue(Math.max(min, Math.min(max, value)));
        slider.addOnChangeListener((s, v, fromUser) -> {
            ToolkitPrefs.get(this).edit().putFloat(key, v).apply();
            PrivacyShade.refresh();
        });
        box.addView(slider);
        return box;
    }
}
