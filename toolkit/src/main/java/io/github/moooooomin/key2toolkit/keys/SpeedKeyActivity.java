package io.github.moooooomin.key2toolkit.keys;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.command.CommandActivity;
import io.github.moooooomin.key2.common.Tr;

/** Speed key shortcuts: service status, which key is the Speed key, and where the letter shortcuts live. */
public class SpeedKeyActivity extends AppCompatActivity {

    private SettingsScreen.Group status;
    private TextView keySummary, shadeSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("Speed 키 단축키"), true);
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.demo(screen, io.github.moooooomin.key2toolkit.onboarding.DemoView.SPEED_SCENES);
        status = screen.group(null);
        screen.note(Tr.t("Speed 키를 누른 채 글자를 누르면 그 글자에 지정한 앱이 어디서든 열립니다. ")
                + Tr.t("Speed + Space는 명령창입니다. 단축키가 없는 글자는 원래대로(예: Ctrl+C 복사) 동작합니다."));
        SettingsScreen.Group keys = screen.group(Tr.t("키"));
        keySummary = keys.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, Tr.t("Speed 키"),
                "", v -> captureSpeedKey());
        keys.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, Tr.t("글자 단축키 목록"),
                Tr.t("KEY2 런처의 글자 단축키를 함께 씁니다 (추천 · 키로 지정)"), v -> {
                    try {
                        startActivity(SharedShortcuts.settingsIntent());
                    } catch (ActivityNotFoundException | SecurityException e) {
                        Toast.makeText(this, Tr.t("KEY2 런처(같은 서명)가 설치되어 있어야 합니다"), Toast.LENGTH_LONG).show();
                    }
                });
        keys.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_search, Tr.t("명령창 열어 보기"), "Speed + Space",
                v -> startActivity(new Intent(this, CommandActivity.class)));
        shadeSummary = keys.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_layers, Tr.t("프라이버시 셰이드 켜기 / 끄기"), "",
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.shade.PrivacyShadeActivity.class)));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.clear();
        boolean on = ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class);
        status.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_accessibility, Tr.t("키 단축키 서비스"),
                on ? Tr.t("켜짐") : Tr.t("꺼짐 · 접근성에서 'KEY2 키 단축키'를 켜 주세요"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.accessibilityGuide(this, status, KeyShortcutService.class, getString(io.github.moooooomin.key2toolkit.R.string.keys_label), false);
        if (!SharedShortcuts.launcherInstalled(this)) {
            status.row(io.github.moooooomin.key2.common.R.drawable.ic_m3_error, Tr.t("KEY2 런처가 없습니다"),
                    Tr.t("글자 단축키는 KEY2 런처에서 지정합니다"), null);
        }
        keySummary.setText(Tr.t("지금: ") + ToolkitPrefs.keyName(ToolkitPrefs.speedKey(this)) + Tr.t(" · 눌러서 다시 지정"));
        String shade = io.github.moooooomin.key2toolkit.shade.PrivacyShade.shortcutName(this);
        shadeSummary.setText(shade.isEmpty() ? Tr.t("단축키 없음 · 셰이드 설정에서 지정") : shade + Tr.t(" · 셰이드 설정에서 바꿈"));
    }

    /** Waits for one key press and stores it as the Speed key. */
    private void captureSpeedKey() {
        TextView prompt = M3.textView(this, Tr.t("Speed 키를 한 번 누르세요"), R.attr.textAppearanceBodyLarge, R.attr.colorOnSurfaceVariant);
        prompt.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 16), pad, M3.dp(this, 8));
        box.addView(prompt, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("Speed 키 지정"))
                .setView(box)
                .setNegativeButton(Tr.t("취소"), null)
                .create();
        dialog.setOnKeyListener((d, keyCode, e) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK || e.getAction() != KeyEvent.ACTION_UP) return keyCode != KeyEvent.KEYCODE_BACK;
            ToolkitPrefs.get(this).edit().putInt(ToolkitPrefs.SPEED_KEY, keyCode).apply();
            Toast.makeText(this, Tr.t("Speed 키: ") + ToolkitPrefs.keyName(keyCode), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            onResume();
            return true;
        });
        dialog.show();
    }
}
