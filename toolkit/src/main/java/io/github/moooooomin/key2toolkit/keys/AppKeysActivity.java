package io.github.moooooomin.key2toolkit.keys;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.touchpad.MouseBridge;

import io.github.moooooomin.key2.common.Tr;

/**
 * Keys inside apps ({@link AppKeys}): single keys while not typing and the PC key layer, for all
 * apps or (with the extra {@link #EXTRA_PACKAGE}) for one app: on/off and which key does what.
 */
public class AppKeysActivity extends AppCompatActivity {

    public static final String EXTRA_PACKAGE = "package";
    private String pkg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        pkg = getIntent().getStringExtra(EXTRA_PACKAGE);
        SettingsScreen screen = new SettingsScreen(this, pkg == null ? Tr.t("앱별 키") : KeyPickers.appLabel(this, pkg), true);
        if (pkg == null) {
            screen.group(null).custom(new io.github.moooooomin.key2toolkit.onboarding.DemoView(this, io.github.moooooomin.key2toolkit.onboarding.DemoView.APP_KEY_SCENES, true));
        }
        status(screen.group(null));
        if (pkg == null) {
            screen.note(Tr.t("입력 중이 아닐 때 키 하나로 화면을 내리고(Space), 맨 위·아래로 가고(T·B), ")
                    + Tr.t("Sym을 누른 채 글자를 눌러 PC 키(Esc·Tab·방향키 …)를 보냅니다. 앱마다 켜고 끄거나 키를 따로 정할 수 있습니다. ")
                    + Tr.t("Sym을 혼자 톡 누르면 원래처럼 기호 창이 열립니다."));
            layerGroup(screen, AppKeys.SINGLE);
            layerGroup(screen, AppKeys.PC);
            appsGroup(screen);
        } else {
            appGroup(screen);
        }
        setContentView(screen.root);
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        recreate();   // back from an app's screen or the system settings: show what changed
    }

    private void status(SettingsScreen.Group status) {
        boolean on = ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class);
        status.actionRow(R.drawable.ic_m3_accessibility, Tr.t("키 단축키 서비스"),
                on ? Tr.t("켜짐") : Tr.t("꺼짐 · 접근성에서 'KEY2 키 단축키'를 켜 주세요"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.accessibilityGuide(this, status, KeyShortcutService.class, getString(io.github.moooooomin.key2toolkit.R.string.keys_label), false);
        String shizuku = MouseBridge.permitted() ? Tr.t("켜짐 · PC 키를 보낼 수 있습니다")
                : MouseBridge.shizukuRunning() ? Tr.t("허용이 필요합니다 · 눌러서 허용")
                : Tr.t("꺼짐 · PC 키를 쓰려면 Shizuku를 켜 주세요 (단독 키 스크롤은 없어도 됩니다)");
        status.actionRow(R.drawable.ic_m3_bolt, "Shizuku", shizuku, v -> {
            if (MouseBridge.shizukuRunning() && !MouseBridge.permitted()) MouseBridge.requestPermission();
        });
    }

    // ----- all apps -----

    private void layerGroup(SettingsScreen screen, int layer) {
        SettingsScreen.Group g = screen.group(layer == AppKeys.SINGLE ? Tr.t("단독 키 (입력 중이 아닐 때)") : Tr.t("PC 키 레이어 (레이어 키를 누른 채)"));
        g.switchRow(R.drawable.ic_m3_keyboard, Tr.t("모든 앱에서 사용"),
                layer == AppKeys.SINGLE ? Tr.t("홈 화면과 터미널 앱은 기본으로 빠집니다") : Tr.t("Shizuku가 켜져 있을 때 동작합니다"),
                AppKeys.enabled(this, layer), (b, checked) -> AppKeys.setEnabled(this, layer, checked));
        if (layer == AppKeys.PC) {
            g.actionRow(R.drawable.ic_m3_keyboard, Tr.t("레이어 키"), AppKeys.keyName(AppKeys.layerKey(this)) + Tr.t(" · 눌러서 바꾸기"),
                    v -> KeyPickers.captureKey(this, Tr.t("레이어 키"), Tr.t("누른 채로 쓸 키를 한 번 누르세요\n(혼자 톡 누르면 원래 기능)"), false, code -> {
                        AppKeys.setLayerKey(this, code);
                        recreate();
                    }));
        }
        keyRows(g, null, layer);
    }

    private void appsGroup(SettingsScreen screen) {
        SettingsScreen.Group g = screen.group(Tr.t("앱별 설정"));
        for (String app : AppKeys.appsWithSettings(this)) {
            g.actionRow(R.drawable.ic_m3_apps, KeyPickers.appLabel(this, app), appSummary(app),
                    v -> startActivity(new Intent(this, AppKeysActivity.class).putExtra(EXTRA_PACKAGE, app)));
        }
        g.actionRow(R.drawable.ic_m3_apps, Tr.t("+ 앱 추가"), Tr.t("이 앱에서만 켜고 끄거나 키를 따로 정합니다"), v -> KeyPickers.pickApp(this, app -> {
            AppKeys.addApp(this, app);
            startActivity(new Intent(this, AppKeysActivity.class).putExtra(EXTRA_PACKAGE, app));
        }));
    }

    private String appSummary(String app) {
        boolean own = AppKeys.map(this, app, AppKeys.SINGLE) != null || AppKeys.map(this, app, AppKeys.PC) != null;
        return Tr.t("단독 키 ") + (AppKeys.activeIn(this, app, AppKeys.SINGLE) ? Tr.t("켬") : Tr.t("끔"))
                + Tr.t(" · PC 키 ") + (AppKeys.activeIn(this, app, AppKeys.PC) ? Tr.t("켬") : Tr.t("끔"))
                + (own ? Tr.t(" · 이 앱만의 키") : "");
    }

    // ----- one app -----

    private void appGroup(SettingsScreen screen) {
        SettingsScreen.Group g = screen.group(Tr.t("이 앱에서"));
        g.switchRow(R.drawable.ic_m3_keyboard, Tr.t("단독 키"), Tr.t("입력 중이 아닐 때 Space로 내리기 등"),
                AppKeys.activeIn(this, pkg, AppKeys.SINGLE), (b, on) -> AppKeys.setActiveIn(this, pkg, AppKeys.SINGLE, on));
        g.switchRow(R.drawable.ic_m3_keyboard, Tr.t("PC 키 레이어"), AppKeys.keyName(AppKeys.layerKey(this)) + Tr.t("를 누른 채 Esc·Tab·방향키 …"),
                AppKeys.activeIn(this, pkg, AppKeys.PC), (b, on) -> AppKeys.setActiveIn(this, pkg, AppKeys.PC, on));
        boolean own = AppKeys.map(this, pkg, AppKeys.SINGLE) != null || AppKeys.map(this, pkg, AppKeys.PC) != null;
        g.switchRow(R.drawable.ic_m3_tune, Tr.t("이 앱만의 키 할당"), own ? Tr.t("아래에서 이 앱의 키를 정합니다") : Tr.t("끄면 모든 앱 공통 키를 씁니다"),
                own, (b, on) -> {
                    for (int layer : new int[] {AppKeys.SINGLE, AppKeys.PC}) {
                        AppKeys.setMap(this, pkg, layer, on ? new LinkedHashMap<>(AppKeys.map(this, null, layer)) : null);
                    }
                    recreate();
                });
        g.actionRow(R.drawable.ic_m3_delete, Tr.t("이 앱 설정 지우기"), Tr.t("모든 앱 공통 설정으로 돌아갑니다"), v -> {
            AppKeys.removeApp(this, pkg);
            finish();
        });
        if (own) {
            keyRows(screen.group(Tr.t("단독 키 (이 앱)")), pkg, AppKeys.SINGLE);
            keyRows(screen.group(Tr.t("PC 키 레이어 (이 앱)")), pkg, AppKeys.PC);
        }
    }

    // ----- key lists -----

    private void keyRows(SettingsScreen.Group g, String app, int layer) {
        Map<Integer, String> keys = AppKeys.map(this, app, layer);
        if (keys == null) return;
        for (Map.Entry<Integer, String> e : keys.entrySet()) {
            int key = e.getKey();
            String action = e.getValue();
            String summary = AppKeys.actionName(action)
                    + (AppKeys.needsShizuku(action) && !MouseBridge.permitted() ? Tr.t(" · Shizuku 필요") : "");
            g.actionRow(R.drawable.ic_m3_keyboard, AppKeys.keyName(key), summary, v -> pickAction(app, layer, key, action));
        }
        g.actionRow(R.drawable.ic_m3_keyboard, Tr.t("+ 키 추가"), layer == AppKeys.SINGLE ? Tr.t("Shift와 함께 누른 키도 따로 정할 수 있습니다") : Tr.t("레이어 키를 누른 채 누를 키"),
                v -> KeyPickers.captureKey(this, Tr.t("키 추가"), layer == AppKeys.SINGLE ? Tr.t("정할 키를 누르세요 (Shift와 함께도 됩니다)") : Tr.t("레이어 키와 함께 누를 키를 누르세요"),
                        layer == AppKeys.SINGLE, key -> pickAction(app, layer, key, null)));
        g.actionRow(R.drawable.ic_m3_backup, Tr.t("기본값으로 되돌리기"), defaultsSummary(layer), v -> {
            AppKeys.setMap(this, app, layer, AppKeys.defaults(layer));
            recreate();
        });
    }

    private static String defaultsSummary(int layer) {
        return layer == AppKeys.SINGLE ? Tr.t("Space 한 화면 아래 · Shift+Space 위 · T 맨 위 · B 맨 아래")
                : Tr.t("Q Esc · E Tab · W A S D 방향키 · R/F Page Up/Down · T/G Home/End · X Delete · V 클립보드");
    }

    private void pickAction(String app, int layer, int key, String current) {
        List<String> actions = AppKeys.actions();
        for (String macro : io.github.moooooomin.key2toolkit.macro.MacroStore.all(this).keySet()) {
            actions.add(io.github.moooooomin.key2toolkit.macro.MacroStore.action(macro));
        }
        KeyPickers.pick(this, AppKeys.keyName(key) + Tr.t(" 키"), actions, AppKeys::actionName, current,
                current != null ? Tr.t("이 키 지우기") : null, action -> {
                    Map<Integer, String> keys = new LinkedHashMap<>(AppKeys.map(this, app, layer));
                    if (action == null) keys.remove(key); else keys.put(key, action);
                    AppKeys.setMap(this, app, layer, keys);
                    recreate();
                });
    }
}
