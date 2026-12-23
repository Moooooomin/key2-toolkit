package io.github.moooooomin.key2toolkit.macro;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.keys.AppKeys;
import io.github.moooooomin.key2toolkit.keys.KeyPickers;
import io.github.moooooomin.key2toolkit.onboarding.DemoView;
import io.github.moooooomin.key2toolkit.onboarding.FeatureHelp;
import io.github.moooooomin.key2toolkit.touchpad.MouseBridge;

/** The macros, or with {@link #EXTRA_NAME} one of them: its key and its steps. */
public class MacrosActivity extends AppCompatActivity {

    private static final String EXTRA_NAME = "name";
    private static final int[] WAITS = {500, 1000, 2000, 3000, 5000};
    private String name;
    private SettingsScreen.Group list, key;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        name = savedInstanceState != null ? savedInstanceState.getString(EXTRA_NAME) : getIntent().getStringExtra(EXTRA_NAME);
        SettingsScreen screen = new SettingsScreen(this, name == null ? Tr.t("키 매크로") : name, true);
        if (name == null) {
            FeatureHelp.demo(screen, DemoView.MACRO);
            screen.note(Tr.t("여러 동작을 순서대로 묶어 키 하나로 실행합니다. 글 넣기, 앱 열기, PC 키, Ctrl + 글자, 뒤로 가기 같은 동작을 넣을 수 있습니다. ")
                    + Tr.t("실행 중에 아무 키나 누르면 멈춥니다. 비밀번호 칸에는 글을 넣지 않습니다."));
            list = screen.group(Tr.t("매크로"));
        } else {
            key = screen.group(Tr.t("실행하는 키"));
            list = screen.group(Tr.t("순서대로 할 일"));
            screen.note(Tr.t("단계를 누르면 순서를 바꾸거나 지울 수 있습니다. PC 키와 Ctrl + 글자는 Shizuku가 켜져 있어야 합니다. 적은 글은 폰에 그대로 저장되니 비밀번호는 넣지 마세요."));
            SettingsScreen.Group more = screen.group(null);
            more.actionRow(R.drawable.ic_m3_edit, Tr.t("이름 바꾸기"), null, v -> askName(name, this::rename));
            more.actionRow(R.drawable.ic_m3_delete, Tr.t("이 매크로 지우기"), null, v -> {
                Map<String, List<String>> all = MacroStore.all(this);
                all.remove(name);
                MacroStore.save(this, all);
                AppKeys.replaceAction(this, MacroStore.action(name), null);
                finish();
            });
        }
        setContentView(screen.root);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(EXTRA_NAME, name);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        list.clear();
        Map<String, List<String>> all = MacroStore.all(this);
        if (name == null) {
            for (Map.Entry<String, List<String>> e : all.entrySet()) {
                list.actionRow(R.drawable.ic_m3_bolt, e.getKey(), summary(e.getValue()), v -> open(e.getKey()));
            }
            list.actionRow(R.drawable.ic_m3_edit, Tr.t("매크로 추가"), Tr.t("예: 인사말 넣고 보내기"), v -> askName("", made -> {
                Map<String, List<String>> now = MacroStore.all(this);
                now.put(made, new ArrayList<>());
                MacroStore.save(this, now);
                open(made);
            }));
            return;
        }
        List<String> steps = all.get(name);
        if (steps == null) {
            finish();
            return;
        }
        key.clear();
        key.actionRow(R.drawable.ic_m3_keyboard, Tr.t("레이어 키와 함께 누를 키"), keySummary(), v ->
                KeyPickers.captureKey(this, name, Tr.t("레이어 키와 함께 누를 키를 누르세요"), false, code -> {
                    AppKeys.replaceAction(this, MacroStore.action(name), null);
                    Map<Integer, String> keys = new LinkedHashMap<>(AppKeys.map(this, null, AppKeys.PC));
                    keys.put(code, MacroStore.action(name));
                    AppKeys.setMap(this, null, AppKeys.PC, keys);
                    refresh();
                }));
        for (int i = 0; i < steps.size(); i++) {
            int at = i;
            String step = steps.get(i);
            boolean blocked = MacroStore.needsShizuku(step) && !MouseBridge.permitted();
            list.actionRow(icon(step), (i + 1) + ". " + MacroStore.describe(step, p -> KeyPickers.appLabel(this, p)),
                    blocked ? Tr.t("Shizuku 필요") : null, v -> stepMenu(at));
        }
        list.actionRow(R.drawable.ic_m3_edit, Tr.t("단계 추가"), null, v -> addStep());
    }

    private static int icon(String step) {
        if (step.startsWith(MacroStore.TEXT)) return R.drawable.ic_m3_sms;
        if (step.startsWith(MacroStore.APP)) return R.drawable.ic_m3_apps;
        if (step.startsWith(MacroStore.WAIT)) return R.drawable.ic_m3_alarm;
        return MacroStore.needsShizuku(step) ? R.drawable.ic_m3_keyboard : R.drawable.ic_m3_touch;
    }

    private String keySummary() {
        for (Map.Entry<Integer, String> e : AppKeys.map(this, null, AppKeys.PC).entrySet()) {
            if (MacroStore.action(name).equals(e.getValue())) {
                return AppKeys.keyName(AppKeys.layerKey(this)) + " + " + AppKeys.keyName(e.getKey()) + Tr.t(" · 눌러서 바꾸기");
            }
        }
        return Tr.t("없음 · 눌러서 지정");
    }

    private String summary(List<String> steps) {
        if (steps.isEmpty()) return Tr.t("아직 단계가 없습니다");
        StringBuilder out = new StringBuilder();
        for (String s : steps) out.append(out.length() == 0 ? "" : " → ").append(MacroStore.describe(s, p -> KeyPickers.appLabel(this, p)));
        return out.toString();
    }

    private void open(String macro) {
        startActivity(new Intent(this, MacrosActivity.class).putExtra(EXTRA_NAME, macro));
    }

    private void rename(String to) {
        Map<String, List<String>> renamed = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : MacroStore.all(this).entrySet()) renamed.put(e.getKey().equals(name) ? to : e.getKey(), e.getValue());
        MacroStore.save(this, renamed);
        AppKeys.replaceAction(this, MacroStore.action(name), MacroStore.action(to));
        name = to;
        recreate();
    }

    private void change(Consumer<List<String>> edit) {
        Map<String, List<String>> all = MacroStore.all(this);
        List<String> steps = all.get(name);
        if (steps == null) return;
        edit.accept(steps);
        MacroStore.save(this, all);
        refresh();
    }

    private void add(String step) {
        change(steps -> steps.add(step));
    }

    private void stepMenu(int at) {
        choose(Tr.t("이 단계"), new String[] {Tr.t("위로"), Tr.t("아래로"), Tr.t("지우기")}, which -> change(steps -> {
            if (at >= steps.size()) return;
            if (which == 2) {
                steps.remove(at);
                return;
            }
            int to = at + (which == 0 ? -1 : 1);
            if (to >= 0 && to < steps.size()) java.util.Collections.swap(steps, at, to);
        }));
    }

    private void addStep() {
        choose(Tr.t("단계 추가"), new String[] {Tr.t("글 넣기"), Tr.t("앱 열기"), Tr.t("PC 키 · 뒤로 · 홈 같은 동작"), Tr.t("Ctrl + 글자"), Tr.t("기다리기")}, which -> {
            switch (which) {
                case 0:
                    ask(Tr.t("넣을 글"), "", true, text -> add(MacroStore.TEXT + text));
                    break;
                case 1:
                    KeyPickers.pickApp(this, pkg -> add(MacroStore.APP + pkg));
                    break;
                case 2:
                    KeyPickers.pick(this, Tr.t("동작"), AppKeys.actions(), AppKeys::actionName, null, null, this::add);
                    break;
                case 3:
                    KeyPickers.captureKey(this, "Ctrl + ?", Tr.t("Ctrl과 함께 누를 글자를 누르세요 (예: A 모두 선택, C 복사)"), false, code -> {
                        if (code >= KeyEvent.KEYCODE_A && code <= KeyEvent.KEYCODE_Z) add(MacroStore.ctrl(code));
                    });
                    break;
                default:
                    String[] names = Arrays.stream(WAITS).mapToObj(ms -> MacroStore.describe(MacroStore.WAIT + ms, null)).toArray(String[]::new);
                    choose(Tr.t("기다리기"), names, w -> add(MacroStore.WAIT + WAITS[w]));
                    break;
            }
        });
    }

    private void choose(String title, String[] items, java.util.function.IntConsumer done) {
        new MaterialAlertDialogBuilder(this).setTitle(title).setItems(items, (d, which) -> done.accept(which))
                .setNegativeButton(Tr.t("취소"), null).show();
    }

    private void askName(String now, Consumer<String> done) {
        ask(Tr.t("매크로 이름"), now, false, text -> {
            String made = text.trim();
            if (made.isEmpty() || made.equals(now)) return;
            if (MacroStore.all(this).containsKey(made)) {
                Toast.makeText(this, Tr.t("같은 이름의 매크로가 있습니다"), Toast.LENGTH_SHORT).show();
                return;
            }
            done.accept(made);
        });
    }

    private void ask(String title, String now, boolean lines, Consumer<String> done) {
        EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_TEXT | (lines ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        field.setText(now);
        FrameLayout box = new FrameLayout(this);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 8), pad, 0);
        box.addView(field);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this).setTitle(title).setView(box)
                .setPositiveButton(Tr.t("저장"), (d, w) -> {
                    if (field.getText().length() > 0) done.accept(field.getText().toString());
                })
                .setNegativeButton(Tr.t("취소"), null).show();
        field.requestFocus();
        if (!lines) field.setOnEditorActionListener((v, action, e) -> {   // Enter saves, except where it starts a new line
            if (e == null || e.getAction() == KeyEvent.ACTION_DOWN) dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
            return true;
        });
    }
}
