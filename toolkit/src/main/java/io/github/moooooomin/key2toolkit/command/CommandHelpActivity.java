package io.github.moooooomin.key2toolkit.command;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.keys.KeyShortcutService;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;

/** The command palette explained: what it finds, its keys, the service that opens it, and a button to try it. */
public class CommandHelpActivity extends AppCompatActivity {

    private SettingsScreen.Group status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("명령창"), true);
        FeatureHelp.demo(screen, DemoView.COMMAND_SCENES);
        status = screen.group(null);
        SettingsScreen.Group open = screen.group(null);
        open.actionRow(R.drawable.ic_m3_search, Tr.t("명령창 열어 보기"), "Speed + Space", v -> startActivity(new Intent(this, CommandActivity.class)));

        SettingsScreen.Group finds = screen.group(Tr.t("칠 수 있는 것"));
        finds.row(R.drawable.ic_m3_apps, Tr.t("앱"), Tr.t("이름이나 초성으로 (예: ㅈㄷ → 지도) · Enter로 열기"), null);
        finds.row(R.drawable.ic_m3_accessibility, Tr.t("연락처"), Tr.t("Enter로 전화, Alt + Enter로 문자 · 처음 한 번 연락처 권한을 묻습니다"), null);
        finds.row(R.drawable.ic_m3_settings, Tr.t("설정"), Tr.t("'블루투스', '배터리'처럼 설정 이름 · Enter로 그 화면 열기"), null);
        finds.row(R.drawable.ic_m3_tune, Tr.t("계산"), Tr.t("12*3+4처럼 식을 치면 답이 나오고 Enter로 복사"), null);
        finds.row(R.drawable.ic_m3_notifications, Tr.t("전화번호"), Tr.t("번호를 치고 Enter로 전화, Alt + Enter로 문자"), null);
        finds.row(R.drawable.ic_m3_language, Tr.t("웹 검색"), Tr.t("맨 아래 줄 · 친 말을 웹에서 검색"), null);
        screen.note(Tr.t("↑ ↓(Sym + W/S)로 고르고 Enter로 실행, Esc나 뒤로 가기로 닫습니다. 연락처는 이 폰 안에서만 찾습니다."));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.clear();
        boolean on = ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class);
        status.actionRow(R.drawable.ic_m3_accessibility, Tr.t("키 단축키 서비스"),
                on ? Tr.t("켜짐 · 어디서든 Speed + Space로 열립니다") : Tr.t("꺼짐 · 접근성에서 'KEY2 키 단축키'를 켜 주세요"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        FeatureHelp.accessibilityGuide(this, status, KeyShortcutService.class, getString(io.github.moooooomin.key2toolkit.R.string.keys_label), false);
    }
}
