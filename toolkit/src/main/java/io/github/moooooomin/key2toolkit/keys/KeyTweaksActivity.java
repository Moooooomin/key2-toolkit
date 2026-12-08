package io.github.moooooomin.key2toolkit.keys;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Map;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.touchpad.MouseBridge;
import io.github.moooooomin.key2.common.Tr;

/** Typing helpers ({@link KeyTweaks}): sticky Shift / Alt and remapped keys. */
public class KeyTweaksActivity extends AppCompatActivity {

    private SettingsScreen.Group service;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("키 편의 기능"), true);
        screen.group(null).custom(new io.github.moooooomin.key2toolkit.onboarding.DemoView(this, io.github.moooooomin.key2toolkit.onboarding.DemoView.TWEAK_SCENES, true));
        service = screen.group(null);
        SettingsScreen.Group status = screen.group(null);
        status.actionRow(R.drawable.ic_m3_bolt, "Shizuku",
                MouseBridge.permitted() ? Tr.t("켜짐") : MouseBridge.shizukuRunning() ? Tr.t("허용이 필요합니다 · 눌러서 허용")
                        : Tr.t("꺼짐 · 이 화면의 기능은 Shizuku가 켜져 있어야 동작합니다"),
                v -> {
                    if (MouseBridge.shizukuRunning() && !MouseBridge.permitted()) MouseBridge.requestPermission();
                });

        SettingsScreen.Group sticky = screen.group(Tr.t("한 번 눌러 고정"));
        sticky.switchRow(R.drawable.ic_m3_keyboard, "Shift", Tr.t("톡 누르면 다음 글자 하나가 대문자 · 두 번이면 고정"),
                KeyTweaks.sticky(this, KeyTweaks.STICKY_SHIFT), (b, on) -> KeyTweaks.setSticky(this, KeyTweaks.STICKY_SHIFT, on));
        sticky.switchRow(R.drawable.ic_m3_keyboard, "Alt", Tr.t("톡 누르면 다음 글자 하나가 기호·숫자 · 두 번이면 고정"),
                KeyTweaks.sticky(this, KeyTweaks.STICKY_ALT), (b, on) -> KeyTweaks.setSticky(this, KeyTweaks.STICKY_ALT, on));
        screen.note(Tr.t("글자를 입력하는 중에만 동작합니다. 고정되면 화면 위에 ⇧ 또는 Alt가 표시되고, 한 번 더 누르면 풀립니다. ")
                + Tr.t("Shift를 누른 채 치는 원래 방법도 그대로 됩니다."));

        SettingsScreen.Group peek = screen.group("Peek");
        peek.switchRow(R.drawable.ic_m3_notifications, Tr.t("Speed 키를 누르고 있으면 최근 알림"),
                Tr.t("입력 중이 아닐 때 Speed 키만 0.7초 누르고 있으면 화면 위에 최근 알림이 뜨고, 떼면 사라집니다 (키보드 허브가 켜져 있어야 내용이 보임)"),
                KeyTweaks.peek(this), (b, on) -> KeyTweaks.setSticky(this, KeyTweaks.PEEK, on));

        SettingsScreen.Group remap = screen.group(Tr.t("키 바꾸기"));
        for (Map.Entry<Integer, String> e : KeyTweaks.remaps(this).entrySet()) {
            int from = e.getKey();
            String to = e.getValue();
            remap.actionRow(R.drawable.ic_m3_keyboard, AppKeys.keyName(from) + " → " + KeyTweaks.targetName(to), Tr.t("눌러서 바꾸기 · 지우기"),
                    v -> pickTarget(from, to));
        }
        remap.actionRow(R.drawable.ic_m3_keyboard, Tr.t("+ 키 추가"), Tr.t("잘 안 쓰는 키(예: $)를 다른 키나 오른쪽 Shift로"),
                v -> KeyPickers.captureKey(this, Tr.t("바꿀 키"), Tr.t("바꿀 키를 한 번 누르세요"), false, from -> {
                    if (KeyTweaks.protectedKey(from)) {
                        android.widget.Toast.makeText(this, Tr.t("이 키는 바꿀 수 없습니다"), android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    pickTarget(from, null);
                }));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        service.clear();
        boolean on = ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class);
        service.actionRow(R.drawable.ic_m3_accessibility, Tr.t("키 단축키 서비스"),
                on ? Tr.t("켜짐") : Tr.t("꺼짐 · 접근성에서 'KEY2 키 단축키'를 켜 주세요"),
                v -> startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.accessibilityGuide(this, service, KeyShortcutService.class, getString(io.github.moooooomin.key2toolkit.R.string.keys_label), false);
    }

    private void pickTarget(int from, String current) {
        KeyPickers.pick(this, AppKeys.keyName(from) + Tr.t(" 키를"), KeyTweaks.targets(), KeyTweaks::targetName, current,
                current != null ? Tr.t("바꾸지 않기 (지우기)") : null, to -> {
                    KeyTweaks.setRemap(this, from, to);
                    recreate();
                });
    }
}
