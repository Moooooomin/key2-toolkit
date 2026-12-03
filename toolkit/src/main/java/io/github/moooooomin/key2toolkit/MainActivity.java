package io.github.moooooomin.key2toolkit;

import android.app.Activity;
import io.github.moooooomin.key2toolkit.ime.ImeIndicatorService;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Simple status/setup screen: shows whether the service and notifications are on. */
public class MainActivity extends Activity {

    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        layout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("KEY2 툴킷");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        layout.addView(title);

        TextView description = new TextView(this);
        description.setText("한/영 표시: 키보드가 열려 있을 때만 상단바에 현재 입력 언어를 KR 또는 EN으로 표시합니다.\n"
                + "화면 내용은 읽지 않고, 키보드 창이 떠 있는지만 확인합니다.");
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        description.setPadding(0, dp(8), 0, dp(8));
        layout.addView(description);

        statusView = new TextView(this);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        statusView.setPadding(0, dp(12), 0, dp(12));
        layout.addView(statusView);

        Button accessibilityButton = new Button(this);
        accessibilityButton.setText("접근성 설정 열기");
        accessibilityButton.setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        layout.addView(accessibilityButton);

        Button notificationButton = new Button(this);
        notificationButton.setText("알림 권한 허용");
        notificationButton.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
            }
        });
        layout.addView(notificationButton);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        updateStatus();
    }

    private void updateStatus() {
        boolean serviceOn = isServiceEnabled();
        boolean notificationsOn = getSystemService(NotificationManager.class).areNotificationsEnabled();
        statusView.setText("접근성 서비스: " + (serviceOn ? "켜짐" : "꺼짐")
                + "\n알림: " + (notificationsOn ? "허용됨" : "꺼짐")
                + (serviceOn && notificationsOn ? "\n\n준비 완료. 입력창을 눌러 키보드를 열어 보세요." : ""));
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) {
            return false;
        }
        ComponentName service = new ComponentName(this, ImeIndicatorService.class);
        return enabled.contains(service.flattenToString()) || enabled.contains(service.flattenToShortString());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
