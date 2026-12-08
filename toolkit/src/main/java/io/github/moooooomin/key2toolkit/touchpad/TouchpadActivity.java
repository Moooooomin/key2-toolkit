package io.github.moooooomin.key2toolkit.touchpad;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/** Touch pad settings: service status, mode, speeds, direction and how to use it. */
public class TouchpadActivity extends AppCompatActivity {

    private SettingsScreen.Group status;
    private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener permissionResult = (code, result) -> runOnUiThread(this::onResume);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("터치패드"), true);
        SettingsScreen.Group demo = screen.group(null);
        demo.custom(new io.github.moooooomin.key2toolkit.onboarding.DemoView(this,
                io.github.moooooomin.key2toolkit.onboarding.DemoView.TOUCHPAD, true));
        status = screen.group(null);

        SettingsScreen.Group modes = screen.group(Tr.t("모드"));
        int current = TouchpadPrefs.mode(this) == TouchpadPrefs.MODE_CURSOR ? 1 : 0;
        modes.custom(labeled(R.drawable.ic_m3_touch, Tr.t("키보드를 쓸면"),
                Tr.t("기본: 폰이 원래 하던 대로 스크롤 · 커서: 마우스 포인터"),
                M3.segmented(this, TouchpadPrefs.CHOICES, current, i -> TouchpadPrefs.setMode(this, TouchpadPrefs.CHOICE_MODES[i]))));
        modes.custom(labeled(R.drawable.ic_m3_tune, Tr.t("커서 속도"), Tr.t("빨리 쓸수록 더 멀리 갑니다"),
                M3.segmented(this, new String[] {Tr.t("느리게"), Tr.t("보통"), Tr.t("빠르게")}, TouchpadPrefs.cursorSpeed(this),
                        i -> TouchpadPrefs.put(this, TouchpadPrefs.CURSOR_SPEED, i))));

        SettingsScreen.Group how = screen.group(Tr.t("쓰는 법"));
        how.row(R.drawable.ic_m3_bolt, Tr.t("Speed 키 두 번"), Tr.t("기본 ↔ 커서 전환 (빠른 설정의 '터치패드' 타일로도 바꿀 수 있음)"), null);
        how.row(R.drawable.ic_m3_touch, Tr.t("커서 모드"), Tr.t("한 손가락으로 쓸어 포인터 이동 · 톡 치면 누르기 · ")
                + Tr.t("손가락을 잠깐 대고 있다가 떼면 길게 누르기 · 두 손가락으로 쓸면 스크롤"), null);
        how.row(R.drawable.ic_m3_keyboard, Tr.t("글자 입력 중"), Tr.t("키보드 앱의 쓸기 동작(단어 고르기 등)은 그대로입니다. ")
                + Tr.t("Speed 키를 누른 채 좌우로 쓸면 글자 커서, 위아래는 줄 이동 · Shift도 누르면 선택"), null);
        how.actionRow(R.drawable.ic_m3_layers, Tr.t("프라이버시 셰이드가 켜져 있을 때"),
                Tr.t("셰이드 설정에서 '터치패드로 띠 옮기기'를 켜면 한 손가락으로 띠를 옮기고, 스크롤은 두 손가락으로 합니다"),
                v -> startActivity(new Intent(this, io.github.moooooomin.key2toolkit.shade.PrivacyShadeActivity.class)));
        screen.note(Tr.t("키를 누를 때도 손가락이 키보드에 닿기 때문에, 키를 누른 직후의 터치와 키 입력이 섞인 터치는 무시합니다. ")
                + Tr.t("누르기는 손가락을 뗀 뒤에 보냅니다(키보드를 만지는 동안 보낸 동작은 Android가 취소합니다). ")
                + Tr.t("이 서비스는 키보드 창이 떠 있는지와 입력 칸의 커서만 확인하고, 화면 내용을 저장하거나 보내지 않습니다. ")
                + Tr.t("Android 14 이상에서 동작합니다."));
        setContentView(screen.root);
        rikka.shizuku.Shizuku.addRequestPermissionResultListener(permissionResult);
    }

    @Override
    protected void onDestroy() {
        rikka.shizuku.Shizuku.removeRequestPermissionResultListener(permissionResult);
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.clear();
        boolean on = ToolkitPrefs.serviceEnabled(this, TouchpadService.class);
        status.actionRow(R.drawable.ic_m3_accessibility, Tr.t("터치패드 서비스"),
                Build.VERSION.SDK_INT < 34 ? Tr.t("Android 14 이상이 필요합니다")
                        : on ? Tr.t("켜짐 · 지금 모드: ") + TouchpadPrefs.modeName(this)
                        : Tr.t("꺼짐 · 접근성에서 'KEY2 터치패드'를 켜 주세요"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if (Build.VERSION.SDK_INT >= 34) {
            io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.accessibilityGuide(this, status, TouchpadService.class, getString(io.github.moooooomin.key2toolkit.R.string.touchpad_label), false);
        }
        boolean running = MouseBridge.shizukuRunning(), permitted = MouseBridge.permitted();
        status.actionRow(R.drawable.ic_m3_bolt, Tr.t("Shizuku 가상 마우스"),
                permitted ? Tr.t("사용 중 · 폰의 마우스 포인터, 바로 눌리는 클릭, 두 손가락 스크롤")
                        : running ? Tr.t("Shizuku 허용 필요 · 눌러서 허용하면 두 손가락 스크롤이 됩니다")
                        : Tr.t("Shizuku가 꺼져 있음 · 켜면 두 손가락 스크롤과 폰의 마우스 포인터를 씁니다 (재부팅하면 다시 켜야 함)"),
                v -> {
                    if (running && !permitted) {
                        MouseBridge.requestPermission();
                    } else {
                        Intent shizuku = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                        if (shizuku != null) startActivity(shizuku);
                    }
                });
    }

    private View labeled(int icon, CharSequence title, CharSequence summary, View control) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.addView(M3.iconBadge(this, icon, com.google.android.material.R.attr.colorSecondaryContainer,
                com.google.android.material.R.attr.colorOnSecondaryContainer));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(M3.dp(this, 16), 0, 0, 0);
        texts.addView(M3.textView(this, title, com.google.android.material.R.attr.textAppearanceBodyLarge,
                com.google.android.material.R.attr.colorOnSurface));
        if (summary != null) {
            TextView sub = M3.textView(this, summary, com.google.android.material.R.attr.textAppearanceBodyMedium,
                    com.google.android.material.R.attr.colorOnSurfaceVariant);
            texts.addView(sub);
        }
        head.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(head);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = M3.dp(this, 12);
        box.addView(control, lp);
        return box;
    }
}
