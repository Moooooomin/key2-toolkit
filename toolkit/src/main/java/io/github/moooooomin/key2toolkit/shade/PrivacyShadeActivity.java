package io.github.moooooomin.key2toolkit.shade;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.keys.KeyPickers;
import io.github.moooooomin.key2toolkit.keys.KeyShortcutService;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;
import io.github.moooooomin.key2toolkit.touchpad.MouseBridge;
import io.github.moooooomin.key2toolkit.touchpad.TouchpadActivity;
import io.github.moooooomin.key2toolkit.touchpad.TouchpadService;

/** Privacy shade settings: try it, its shortcut, how dark, how tall the clear band is, and the touch pad. */
public class PrivacyShadeActivity extends AppCompatActivity {

    private SettingsScreen.Group padStatus;
    private TextView shortcutSummary;
    private SettingsScreen.Group autoApps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("프라이버시 셰이드"), true);
        FeatureHelp.demo(screen, DemoView.SHADE_SCENES);
        screen.note(Tr.t("화면을 어둡게 가리고 띠 하나만 보이게 해서 옆 사람이 화면을 읽기 어렵게 합니다. ")
                + Tr.t("화면은 그대로 누를 수 있고, 오른쪽 끝의 작은 손잡이를 끌어 띠를 옮기고 두 번 눌러 닫습니다. ")
                + Tr.t("빠른 설정 타일 '프라이버시 셰이드'나 툴킷 아이콘을 길게 눌러서도 켭니다."));
        SettingsScreen.Group g = screen.group(null);
        g.actionRow(R.drawable.ic_m3_layers, Tr.t("켜기 / 끄기"), Tr.t("툴킷 접근성 서비스 하나가 켜져 있어야 합니다"),
                v -> PrivacyShade.toggle(this));
        shortcutSummary = g.actionRow(R.drawable.ic_m3_keyboard, Tr.t("단축키"), "", v -> pickShortcut());
        g.custom(slider(Tr.t("어둡기"), PrivacyShade.OPACITY, PrivacyShade.opacity(this), 0.5f, 0.97f));
        g.custom(slider(Tr.t("보이는 띠 높이"), PrivacyShade.BAND, PrivacyShade.band(this), 0.12f, 0.5f));

        autoApps = screen.group(Tr.t("앱별 자동 켜기"));
        screen.note(Tr.t("고른 앱을 열면 셰이드가 저절로 켜지고, 다른 앱으로 나가면 꺼집니다. 손으로 닫으면 그 앱을 다시 열 때까지 켜지지 않습니다."));

        SettingsScreen.Group pad = screen.group(Tr.t("터치패드"));
        pad.switchRow(R.drawable.ic_m3_touch, Tr.t("터치패드로 띠 옮기기"),
                Tr.t("셰이드가 떠 있는 동안 한 손가락으로 위아래로 쓸어 띠를 옮기고, 두 손가락으로 쓸면 스크롤합니다. 커서 · 누르기 같은 다른 터치패드 기능은 쉽니다"),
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
        refreshShortcut();
        refreshAutoApps();
        refreshPad();
    }

    /** The apps the shade comes up in (tap one to take it off the list), and what that needs. */
    private void refreshAutoApps() {
        autoApps.clear();
        java.util.Set<String> apps = AutoShade.apps(this);
        if (!apps.isEmpty() && !ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class)) {
            autoApps.actionRow(R.drawable.ic_m3_accessibility, Tr.t("KEY2 키 단축키 서비스가 꺼져 있습니다"),
                    Tr.t("앱을 알아보고 셰이드를 켜려면 접근성에서 'KEY2 키 단축키'를 켜 주세요"),
                    v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        java.util.List<String> sorted = new java.util.ArrayList<>(apps);
        sorted.sort(java.util.Comparator.comparing(pkg -> KeyPickers.appLabel(this, pkg)));
        for (String pkg : sorted) {
            autoApps.actionRow(R.drawable.ic_m3_layers, KeyPickers.appLabel(this, pkg), Tr.t("열면 셰이드 켜기 · 눌러서 빼기"), v -> {
                java.util.Set<String> left = AutoShade.apps(this);
                left.remove(pkg);
                AutoShade.setApps(this, left);
                refreshAutoApps();
            });
        }
        autoApps.actionRow(R.drawable.ic_m3_grid, Tr.t("앱 추가"), Tr.t("예: 은행 · 메신저"), v -> KeyPickers.pickApp(this, pkg -> {
            java.util.Set<String> more = AutoShade.apps(this);
            more.add(pkg);
            AutoShade.setApps(this, more);
            refreshAutoApps();
        }));
    }

    /** The shortcut now, and whether the key service that runs it is on. */
    private void refreshShortcut() {
        String keys = PrivacyShade.shortcutName(this);
        if (keys.isEmpty()) {
            shortcutSummary.setText(Tr.t("없음 · 눌러서 지정"));
        } else if (!ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class)) {
            shortcutSummary.setText(keys + Tr.t(" · 접근성에서 'KEY2 키 단축키'를 켜야 동작합니다"));
        } else {
            shortcutSummary.setText(keys + Tr.t(" · 어디서든 켜고 끕니다 · 눌러서 바꾸기"));
        }
    }

    /** Waits for the key to press with the Speed key (not Space, the command palette, nor Shift / Alt). */
    private void pickShortcut() {
        TextView prompt = M3.textView(this, Tr.t("Speed 키와 함께 누를 키 하나만 눌러 주세요"),
                com.google.android.material.R.attr.textAppearanceBodyLarge, com.google.android.material.R.attr.colorOnSurfaceVariant);
        prompt.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 16), pad, M3.dp(this, 8));
        box.addView(prompt, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("셰이드 단축키"))
                .setView(box)
                .setNeutralButton(Tr.t("단축키 없음"), (d, w) -> setShortcut(0))
                .setNegativeButton(Tr.t("취소"), null)
                .create();
        dialog.setOnKeyListener((d, keyCode, e) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() > 0) return true;
            switch (keyCode) {
                case KeyEvent.KEYCODE_SHIFT_LEFT: case KeyEvent.KEYCODE_SHIFT_RIGHT:
                case KeyEvent.KEYCODE_ALT_LEFT: case KeyEvent.KEYCODE_ALT_RIGHT:
                case KeyEvent.KEYCODE_CTRL_LEFT: case KeyEvent.KEYCODE_CTRL_RIGHT:
                case KeyEvent.KEYCODE_META_LEFT: case KeyEvent.KEYCODE_META_RIGHT:
                case KeyEvent.KEYCODE_FUNCTION:
                    return true;   // (Sym is fine: it is the default)
                case KeyEvent.KEYCODE_SPACE:
                    prompt.setText(Tr.t("Speed + Space는 명령창입니다. 다른 키를 눌러 주세요"));
                    return true;
                default:
                    break;
            }
            if (keyCode == ToolkitPrefs.speedKey(this)) return true;
            dialog.dismiss();
            setShortcut(keyCode);
            return true;
        });
        dialog.show();
    }

    private void setShortcut(int keyCode) {
        ToolkitPrefs.get(this).edit().putInt(PrivacyShade.KEY, keyCode).apply();
        refreshShortcut();
    }

    /** Moving the band with the pad needs the touch pad's service, and two-finger scrolling Shizuku: says so. */
    private void refreshPad() {
        padStatus.clear();
        if (!PrivacyShade.padMoves(this)) return;
        if (!ToolkitPrefs.serviceEnabled(this, TouchpadService.class)) {
            padStatus.actionRow(R.drawable.ic_m3_accessibility, Tr.t("KEY2 터치패드 서비스가 꺼져 있습니다"),
                    Tr.t("띠를 터치패드로 옮기려면 접근성에서 'KEY2 터치패드'를 켜 주세요"),
                    v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        } else if (!MouseBridge.permitted()) {
            padStatus.actionRow(R.drawable.ic_m3_error, Tr.t("두 손가락 스크롤은 Shizuku가 있어야 합니다"),
                    Tr.t("Shizuku가 없으면 띠만 옮기고, 셰이드가 떠 있는 동안 스크롤은 되지 않습니다 · 눌러서 터치패드 설정"),
                    v -> startActivity(new Intent(this, TouchpadActivity.class)));
        }
    }

    private android.view.View slider(String title, String key, float value, float min, float max) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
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
