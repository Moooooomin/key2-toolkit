package io.github.moooooomin.key2launcher;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2.common.Tr;

/**
 * Hidden & protected apps, as in LineageOS Trebuchet: hidden apps don't appear in the drawer or in
 * search; protected apps ask for the fingerprint or screen lock before they open. The list itself
 * is behind the screen lock too.
 */
public class HiddenAppsActivity extends AppCompatActivity {

    private static final String[] STATES = {Tr.t("보통"), Tr.t("숨기기 · 서랍과 검색에서 안 보임"), Tr.t("보호 · 열 때 잠금 해제")};

    private AppRepository repository;
    private AppVisibility visibility;
    private SettingsScreen.Group apps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        repository = new AppRepository(this);
        visibility = new AppVisibility(this);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("숨긴 앱 · 보호된 앱"), true);
        screen.note(Tr.t("숨긴 앱은 앱 서랍과 검색에 나오지 않습니다(홈 화면에 둔 아이콘은 그대로). ")
                + Tr.t("보호된 앱은 열 때 지문이나 화면 잠금을 확인합니다."));
        apps = screen.group(Tr.t("앱"));
        apps.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_accessibility, Tr.t("잠금 해제하고 보기"),
                Tr.t("목록을 보려면 지문이나 화면 잠금을 확인합니다"), v -> unlock());
        setContentView(screen.root);
        unlock();
    }

    private void unlock() {
        Unlock.then(this, Tr.t("숨긴 앱 · 보호된 앱"), this::populate);
    }

    private void populate() {
        apps.clear();
        for (AppRepository.App app : repository.all()) {
            String comp = app.component.flattenToString();
            ImageView icon = new ImageView(this);
            int size = M3.dp(this, 40);
            icon.setLayoutParams(new android.widget.LinearLayout.LayoutParams(size, size));
            icon.setImageDrawable(repository.icon(app));
            com.google.android.material.card.MaterialCardView row = apps.row(icon, app.label, STATES[visibility.state(comp)], null);
            TextView summary = (TextView) row.getTag();
            row.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                    .setTitle(app.label)
                    .setSingleChoiceItems(STATES, visibility.state(comp), (d, which) -> {
                        visibility.setState(comp, which);
                        summary.setText(STATES[which]);
                        d.dismiss();
                    })
                    .setNegativeButton(Tr.t("취소"), null)
                    .show());
        }
    }
}
