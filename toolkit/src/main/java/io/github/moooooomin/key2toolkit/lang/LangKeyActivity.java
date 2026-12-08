package io.github.moooooomin.key2toolkit.lang;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.keys.KeyShortcutService;
import io.github.moooooomin.key2toolkit.touchpad.IVirtualMouse;
import io.github.moooooomin.key2toolkit.touchpad.VirtualMouseService;
import rikka.shizuku.Shizuku;
import io.github.moooooomin.key2.common.Tr;

/** The Korean/English key: which key, the permission it needs, and a test. */
public class LangKeyActivity extends AppCompatActivity {

    private SettingsScreen.Group status;
    private TextView keySummary, soundSummary;
    private final androidx.activity.result.ActivityResultLauncher<Intent> soundPicker =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getData() != null) {
                    android.net.Uri uri = androidx.core.content.IntentCompat.getParcelableExtra(result.getData(),
                            android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI, android.net.Uri.class);
                    LangFeedback.putUri(this, uri);
                    LangFeedback.put(this, LangFeedback.SOUND, LangFeedback.SOUND_PICKED);
                    recreate();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("한/영 전환 키"), true);
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.demo(screen, io.github.moooooomin.key2toolkit.onboarding.DemoView.LANG_KEY);
        status = screen.group(null);

        SettingsScreen.Group keys = screen.group(Tr.t("키"));
        keys.custom(M3.segmented(this, LangSwitch.KEY_NAMES, LangSwitch.mode(this), i -> {
            LangSwitch.setMode(this, i);
            if (i == LangSwitch.KEY_SINGLE && LangSwitch.keyCode(this) == KeyEvent.KEYCODE_UNKNOWN) captureKey();
            onResume();
        }));
        keySummary = keys.actionRow(R.drawable.ic_m3_keyboard, Tr.t("키 하나 지정"), "", v -> captureKey());
        keys.actionRow(R.drawable.ic_m3_language, Tr.t("지금 바꿔 보기"), Tr.t("누를 때마다 키보드 언어가 바뀝니다"), v -> {
            boolean ok = LangSwitch.toggle(this);
            Toast.makeText(this, ok ? Tr.t("바꿨습니다") : Tr.t("권한이 필요합니다"), Toast.LENGTH_SHORT).show();
        });
        SettingsScreen.Group feel = screen.group(Tr.t("바뀔 때 알림"));
        feel.custom(labeled(R.drawable.ic_m3_bolt, Tr.t("진동 세기"), null,
                M3.segmented(this, LangFeedback.STRENGTHS, LangFeedback.strength(this), i -> {
                    LangFeedback.put(this, LangFeedback.STRENGTH, i);
                    LangFeedback.play(this, true);
                })));
        feel.custom(labeled(R.drawable.ic_m3_tune, Tr.t("진동 방식"), Tr.t("언어마다 다르게: 한국어는 한 번, 영어는 두 번"),
                M3.segmented(this, LangFeedback.PATTERNS, LangFeedback.pattern(this), i -> {
                    LangFeedback.put(this, LangFeedback.PATTERN, i);
                    LangFeedback.play(this, false);
                })));
        feel.custom(labeled(R.drawable.ic_m3_notifications, Tr.t("소리"), Tr.t("언어마다 다른 삑: 한국어는 높게, 영어는 낮게"),
                M3.segmented(this, LangFeedback.SOUNDS, LangFeedback.sound(this), i -> {
                    LangFeedback.put(this, LangFeedback.SOUND, i);
                    if (i == LangFeedback.SOUND_PICKED) pickSound(); else LangFeedback.play(this, true);
                })));
        soundSummary = feel.actionRow(R.drawable.ic_m3_notifications, Tr.t("알림음 고르기"), "", v -> pickSound());
        screen.note(Tr.t("입력 중에만 동작합니다('한/영 표시'가 켜져 있으면 키보드가 떠 있을 때만, 꺼져 있으면 항상). ")
                + Tr.t("소리는 폰의 시스템 소리 크기를 따릅니다."));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.clear();
        boolean service = ToolkitPrefs.serviceEnabled(this, KeyShortcutService.class);
        status.actionRow(R.drawable.ic_m3_accessibility, Tr.t("키 단축키 서비스"),
                service ? Tr.t("켜짐") : Tr.t("꺼짐 · 접근성에서 'KEY2 키 단축키'를 켜 주세요 (이 서비스가 키를 받습니다)"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.accessibilityGuide(this, status, KeyShortcutService.class, getString(io.github.moooooomin.key2toolkit.R.string.keys_label), false);
        boolean permitted = LangSwitch.permitted(this);
        boolean shizuku = shizukuPermitted();
        status.actionRow(R.drawable.ic_m3_bolt, Tr.t("언어 바꾸기 권한"),
                permitted ? Tr.t("있음")
                        : shizuku ? Tr.t("없음 · 눌러서 Shizuku로 받기")
                        : Tr.t("없음 · Shizuku를 켜고 허용하거나, PC에서 한 번: adb shell pm grant ") + getPackageName()
                                + " android.permission.WRITE_SECURE_SETTINGS",
                v -> {
                    if (!permitted && shizuku) grantWithShizuku();
                });
        String langs = LangSwitch.describe(this);
        status.row(R.drawable.ic_m3_language, Tr.t("키보드 언어"), langs.isEmpty() ? Tr.t("바꿀 언어가 두 개 이상 켜져 있어야 합니다") : langs, null);
        android.media.Ringtone tone = android.media.RingtoneManager.getRingtone(this, LangFeedback.soundUri(this));
        soundSummary.setText(Tr.t("지금: ") + (tone == null ? Tr.t("없음") : tone.getTitle(this)));
        int code = LangSwitch.keyCode(this);
        keySummary.setText(code == KeyEvent.KEYCODE_UNKNOWN ? Tr.t("아직 없음 · 눌러서 지정") : Tr.t("지금: ") + ToolkitPrefs.keyName(code));
    }

    private static boolean shizukuPermitted() {
        try {
            return Shizuku.pingBinder() && !Shizuku.isPreV11()
                    && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Starts the toolkit's Shizuku helper just to grant the permission, then lets it go. */
    private void grantWithShizuku() {
        Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(new ComponentName(getPackageName(), VirtualMouseService.class.getName()))
                .daemon(false).processNameSuffix("mouse").debuggable(false).version(1);
        ServiceConnection connection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder binder) {
                boolean ok = false;
                try {
                    ok = IVirtualMouse.Stub.asInterface(binder).grantPermission(getPackageName(), LangSwitch.PERMISSION);
                } catch (android.os.RemoteException ignored) {
                    // helper gone
                }
                boolean granted = ok;
                runOnUiThread(() -> {
                    Toast.makeText(LangKeyActivity.this, granted ? Tr.t("권한을 받았습니다") : Tr.t("권한을 받지 못했습니다"), Toast.LENGTH_SHORT).show();
                    onResume();
                });
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };
        try {
            Shizuku.bindUserService(args, connection);
        } catch (Throwable t) {
            Toast.makeText(this, Tr.t("Shizuku에 연결하지 못했습니다"), Toast.LENGTH_SHORT).show();
        }
    }

    private void pickSound() {
        soundPicker.launch(new Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_NOTIFICATION)
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, Tr.t("한/영 전환 소리"))
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, LangFeedback.soundUri(this)));
    }

    private android.view.View labeled(int icon, CharSequence title, CharSequence summary, android.view.View control) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(M3.iconBadge(this, icon, com.google.android.material.R.attr.colorSecondaryContainer,
                com.google.android.material.R.attr.colorOnSecondaryContainer));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(M3.dp(this, 16), 0, 0, 0);
        texts.addView(M3.textView(this, title, com.google.android.material.R.attr.textAppearanceBodyLarge,
                com.google.android.material.R.attr.colorOnSurface));
        if (summary != null) {
            texts.addView(M3.textView(this, summary, com.google.android.material.R.attr.textAppearanceBodyMedium,
                    com.google.android.material.R.attr.colorOnSurfaceVariant));
        }
        head.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(head);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = M3.dp(this, 12);
        box.addView(control, lp);
        return box;
    }

    /** Waits for one key press and uses it as the Korean/English key. */
    private void captureKey() {
        TextView prompt = M3.textView(this, Tr.t("한/영 전환에 쓸 키를 한 번 누르세요\n(예: 오른쪽 아래 빈 키, $ 키)"),
                com.google.android.material.R.attr.textAppearanceBodyLarge, com.google.android.material.R.attr.colorOnSurfaceVariant);
        prompt.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 16), pad, M3.dp(this, 8));
        box.addView(prompt, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("한/영 전환 키"))
                .setView(box)
                .setNegativeButton(Tr.t("취소"), null)
                .create();
        dialog.setOnKeyListener((d, keyCode, e) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK || e.getAction() != KeyEvent.ACTION_UP) return keyCode != KeyEvent.KEYCODE_BACK;
            LangSwitch.setKeyCode(this, keyCode);
            LangSwitch.setMode(this, LangSwitch.KEY_SINGLE);
            Toast.makeText(this, Tr.t("한/영 전환 키: ") + ToolkitPrefs.keyName(keyCode), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            recreate();
            return true;
        });
        dialog.show();
    }
}
