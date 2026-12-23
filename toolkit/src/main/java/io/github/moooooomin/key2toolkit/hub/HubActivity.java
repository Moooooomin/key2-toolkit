package io.github.moooooomin.key2toolkit.hub;

import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.dots.DotListenerService;
import io.github.moooooomin.key2toolkit.dots.DotsActivity;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;

/**
 * The keyboard Hub (opt-in, see {@link HubStore}): how it works in the launcher and with Peek, its
 * switch (off by default) and the notification access it needs.
 */
public class HubActivity extends AppCompatActivity {

    private TextView summary;
    private SettingsScreen.Group access;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("키보드 허브"), true);
        FeatureHelp.demo(screen, DemoView.HUB_SCENES);
        screen.note(Tr.t("KEY2 런처의 생산성 탭(오른쪽 끝 손잡이) → '알림'에서 J/K로 고르고, Enter로 열고, R로 그 자리에서 답장하고, D로 지웁니다. ")
                + Tr.t("입력 중이 아닐 때 Speed 키만 누르고 있으면(Peek) 같은 알림이 잠깐 뜹니다. ")
                + Tr.t("홈 화면에 위젯 'KEY2 허브'를 놓으면 최근 알림이 거기에도 나옵니다."));
        SettingsScreen.Group g = screen.group(null);
        android.view.View sw = g.switchRow(R.drawable.ic_m3_sms, Tr.t("키보드 허브 사용"), "", HubStore.enabled(this), (b, on) -> {
            HubStore.setEnabled(this, on);
            if (on && !DotsActivity.allowed(this)) DotsActivity.openAccess(this);
            refresh();
        });
        summary = (TextView) ((android.view.View) sw.getParent().getParent()).getTag();
        access = screen.group(null);
        screen.note(Tr.t("켜면 알림 제목·내용을 읽어 런처의 허브와 Peek에 보여 줍니다. 폰 메모리에만 두고 저장하거나 보내지 않습니다(툴킷에는 인터넷 권한이 없습니다)."));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean on = HubStore.enabled(this), allowed = DotsActivity.allowed(this);
        summary.setText(on ? (allowed ? Tr.t("켜짐") : Tr.t("켜짐 · 알림 접근이 필요합니다")) : Tr.t("꺼짐"));
        access.clear();
        if (on) {
            access.actionRow(R.drawable.ic_m3_notifications, Tr.t("알림 접근 허용"),
                    allowed ? "✓ " + Tr.t("켜짐") : Tr.t("꺼짐 · 눌러서 'KEY2 런처 알림 점'의 '알림 액세스 허용'을 켜 주세요"),
                    v -> DotsActivity.openAccess(this));
        }
        ensureBound(this);
    }

    /** Access is granted but the listener isn't running (e.g. after an update): asks Android to bind it again. */
    public static void ensureBound(Context context) {
        if (!HubStore.enabled(context) || !DotsActivity.allowed(context) || HubStore.connected()) return;
        try {
            android.service.notification.NotificationListenerService.requestRebind(new ComponentName(context, DotListenerService.class));
        } catch (RuntimeException ignored) {
            // Android will bind it on its own later.
        }
    }
}
