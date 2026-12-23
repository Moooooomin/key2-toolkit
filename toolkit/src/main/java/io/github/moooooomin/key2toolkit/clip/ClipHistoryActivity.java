package io.github.moooooomin.key2toolkit.clip;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.keys.AppKeysActivity;
import io.github.moooooomin.key2toolkit.keys.KeyShortcutService;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;
import io.github.moooooomin.key2toolkit.touchpad.MouseBridge;

/** Clipboard history settings: the switch, what it needs, its key, and forgetting everything. */
public class ClipHistoryActivity extends AppCompatActivity {

    private SettingsScreen.Group needs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("클립보드 기록"), true);
        FeatureHelp.demo(screen, DemoView.CLIP);
        SettingsScreen.Group g = screen.group(null);
        g.switchRow(R.drawable.ic_m3_layers, Tr.t("클립보드 기록 사용"), Tr.t("최근에 복사한 글 30개를 기억합니다"),
                ClipStore.enabled(this), (b, on) -> {
                    ClipStore.setEnabled(this, on);
                    refresh();
                });
        g.actionRow(R.drawable.ic_m3_keyboard, Tr.t("여는 키"), Tr.t("Sym + V · '앱별 키'의 PC 키 레이어에서 바꿀 수 있습니다"),
                v -> startActivity(new Intent(this, AppKeysActivity.class)));
        g.actionRow(R.drawable.ic_m3_sms, Tr.t("기록 보기"), Tr.t("고르면 앞에 있던 앱에 붙여넣습니다"),
                v -> startActivity(new Intent(this, ClipPickerActivity.class)));
        g.actionRow(R.drawable.ic_m3_delete, Tr.t("모두 지우기"), null, v -> {
            ClipStore.clear();
            Toast.makeText(this, Tr.t("지웠습니다"), Toast.LENGTH_SHORT).show();
        });
        needs = screen.group(Tr.t("필요한 것"));
        screen.note(Tr.t("기록은 폰 메모리에만 두고 저장하거나 보내지 않으며, 폰을 껐다 켜면 사라집니다. 비밀번호 관리 앱이 '민감한 내용'으로 표시한 글은 기억하지 않습니다. ")
                + Tr.t("그 표시가 없는 앱에서 복사한 비밀번호나 인증번호는 기록에 남으니, 쓴 뒤에 지워 주세요."));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        needs.clear();
        boolean keys = ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class);
        needs.actionRow(R.drawable.ic_m3_accessibility, Tr.t("키 단축키 서비스"),
                keys ? Tr.t("켜짐") : Tr.t("꺼짐 · 접근성에서 'KEY2 키 단축키'를 켜 주세요"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        needs.actionRow(R.drawable.ic_m3_bolt, "Shizuku", MouseBridge.permitted() ? Tr.t("켜짐")
                        : MouseBridge.shizukuRunning() ? Tr.t("허용이 필요합니다 · 눌러서 허용")
                        : Tr.t("꺼짐 · Android가 다른 앱의 복사를 볼 수 없게 막아, Shizuku가 있어야 합니다"),
                v -> {
                    if (MouseBridge.shizukuRunning() && !MouseBridge.permitted()) MouseBridge.requestPermission();
                });
        needs.actionRow(R.drawable.ic_m3_info, Tr.t("복사할 때 뜨는 안내"),
                Tr.t("'셸에서 클립보드 데이터를 붙여넣음'은 이 기능이 복사한 글을 기록했다는 Android의 표시입니다. 눌러서 '클립보드 액세스 시 알림 표시'를 끄면 다른 앱이 읽을 때도 뜨지 않습니다"),
                v -> openPrivacyControls());
    }

    private void openPrivacyControls() {
        try {
            startActivity(new Intent("android.settings.PRIVACY_CONTROLS"));   // Android 14+
        } catch (android.content.ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_PRIVACY_SETTINGS));
        }
    }
}
