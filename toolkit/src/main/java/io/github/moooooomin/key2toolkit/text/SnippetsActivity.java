package io.github.moooooomin.key2toolkit.text;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;

import java.util.Map;
import io.github.moooooomin.key2.common.Tr;

/** Text expansion snippets: status, the list (tap to edit, bin to delete) and adding new ones. */
public class SnippetsActivity extends AppCompatActivity {

    private SettingsScreen.Group status;
    private SettingsScreen.Group list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        SettingsScreen screen = new SettingsScreen(this, Tr.t("텍스트 확장"), true);
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.demo(screen, io.github.moooooomin.key2toolkit.onboarding.DemoView.TEXT_SCENES);
        status = screen.group(null);
        screen.note(Tr.t("입력창에서 정해 둔 말(예: ':웃음')을 치고 띄어쓰면 그 자리에서 바뀝니다. ")
                + Tr.t("':' 또는 ';'로 시작하는 말만 바꿉니다. 비밀번호 칸은 건너뛰고, 입력 내용은 저장하거나 보내지 않습니다."));
        list = screen.group(Tr.t("상용구"));
        SettingsScreen.Group add = screen.group(null);
        add.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, Tr.t("상용구 추가"), Tr.t("예: ;주소 → 서울시 …"), v -> edit(null, ""));
        setContentView(screen.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        status.clear();
        boolean on = ToolkitPrefs.serviceEnabled(this, TextExpandService.class);
        status.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_accessibility, Tr.t("텍스트 확장 서비스"),
                on ? Tr.t("켜짐") : Tr.t("꺼짐 · 접근성에서 'KEY2 텍스트 확장'을 켜 주세요"),
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        io.github.moooooomin.key2toolkit.onboarding.FeatureHelp.accessibilityGuide(this, status, TextExpandService.class, getString(io.github.moooooomin.key2toolkit.R.string.text_label), false);
        list.clear();
        for (Map.Entry<String, String> e : SnippetStore.all(this).entrySet()) {
            ImageButton delete = new ImageButton(this);
            delete.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_delete);
            delete.setImageTintList(android.content.res.ColorStateList.valueOf(M3.color(this, R.attr.colorOnSurfaceVariant)));
            android.util.TypedValue ripple = new android.util.TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
            delete.setBackgroundResource(ripple.resourceId);
            delete.setLayoutParams(new LinearLayout.LayoutParams(M3.dp(this, 48), M3.dp(this, 48)));
            delete.setOnClickListener(v -> {
                Map<String, String> all = SnippetStore.all(this);
                all.remove(e.getKey());
                SnippetStore.save(this, all);
                refresh();
            });
            list.row(0, e.getKey(), e.getValue(), delete).setOnClickListener(v -> edit(e.getKey(), e.getValue()));
        }
    }

    private void edit(String trigger, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 8), pad, 0);
        EditText t = new EditText(this);
        t.setHint(Tr.t("바꿀 말 (예: ;주소)"));
        t.setSingleLine(true);
        t.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        t.setText(trigger == null ? ";" : trigger);
        box.addView(t);
        EditText v = new EditText(this);
        v.setHint(Tr.t("바뀔 글"));
        v.setText(value);
        box.addView(v);
        new MaterialAlertDialogBuilder(this)
                .setTitle(trigger == null ? Tr.t("상용구 추가") : Tr.t("상용구 고치기"))
                .setView(box)
                .setPositiveButton(Tr.t("저장"), (d, w) -> {
                    String key = t.getText().toString().trim();
                    if (key.length() < 2 || (key.charAt(0) != ':' && key.charAt(0) != ';') || key.contains(" ")) {
                        android.widget.Toast.makeText(this, Tr.t("':' 또는 ';'로 시작하고 띄어쓰기 없는 말이어야 합니다"), android.widget.Toast.LENGTH_LONG).show();
                        return;
                    }
                    Map<String, String> all = SnippetStore.all(this);
                    if (trigger != null) all.remove(trigger);
                    all.put(key, v.getText().toString());
                    SnippetStore.save(this, all);
                    refresh();
                })
                .setNegativeButton(Tr.t("취소"), null)
                .show();
    }
}
