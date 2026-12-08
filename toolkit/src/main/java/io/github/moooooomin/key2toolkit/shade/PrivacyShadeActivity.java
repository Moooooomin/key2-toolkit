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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("프라이버시 셰이드"), true);
        screen.group(null).custom(new io.github.moooooomin.key2toolkit.onboarding.DemoView(this, new int[] {io.github.moooooomin.key2toolkit.onboarding.DemoView.SHADE}, true));
        screen.note(Tr.t("화면을 어둡게 가리고 띠 하나만 보이게 해서 옆 사람이 화면을 읽기 어렵게 합니다. ")
                + Tr.t("화면은 그대로 누를 수 있고, 오른쪽 끝의 작은 손잡이를 끌어 띠를 옮기고 두 번 눌러 닫습니다. ")
                + Tr.t("빠른 설정 타일 '프라이버시 셰이드'나 툴킷 아이콘을 길게 눌러서도 켭니다."));
        SettingsScreen.Group g = screen.group(null);
        g.actionRow(R.drawable.ic_m3_layers, Tr.t("켜기 / 끄기"), Tr.t("툴킷 접근성 서비스 하나가 켜져 있어야 합니다"),
                v -> PrivacyShade.toggle(this));
        g.custom(slider(Tr.t("어둡기"), PrivacyShade.OPACITY, PrivacyShade.opacity(this), 0.5f, 0.97f));
        g.custom(slider(Tr.t("보이는 띠 높이"), PrivacyShade.BAND, PrivacyShade.band(this), 0.12f, 0.5f));
        setContentView(screen.root);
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
