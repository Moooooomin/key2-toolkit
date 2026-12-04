package io.github.moooooomin.key2launcher;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2.common.shortcut.LetterSuggest;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.ui.SettingsScreen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Letter shortcuts: suggestions (the first sound of the app name on a free letter, most used apps
 * first), the shortcuts already set, and a way to add any app to any letter. Opened from settings,
 * or by dropping an icon on "단축키" while dragging it on the home screen (then that app comes first).
 */
public class ShortcutSettingsActivity extends AppCompatActivity {

    public static final String EXTRA_COMPONENT = "component";

    private LetterShortcuts shortcuts;
    private AppRepository repository;
    private UsageStore usage;
    private HomeStore home;
    private SettingsScreen.Group focusGroup;
    private SettingsScreen.Group suggestGroup;
    private SettingsScreen.Group assignedGroup;
    private AppRepository.App focusApp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        shortcuts = new LetterShortcuts(this);
        repository = new AppRepository(this);
        usage = new UsageStore(this);
        home = new HomeStore(this);
        focusApp = repository.find(getIntent().getStringExtra(EXTRA_COMPONENT));

        SettingsScreen screen = new SettingsScreen(this, "글자 단축키", true);
        screen.note("홈 화면에서 글자 키를 길게 누르면 지정한 앱이 바로 열립니다. "
                + "짧게 누르기 단축키는 런처 설정 → 키보드에서 켤 수 있습니다.");
        if (focusApp != null) {
            focusGroup = screen.group(focusApp.label + "에 글자 지정");
        }
        suggestGroup = screen.group("추천");
        screen.note("자주 쓰는 앱과 홈 화면 앱 중에서, 이름 첫소리 글자가 비어 있는 것을 골랐습니다. (예: 유튜브 → Y, 네이버 → N)");
        assignedGroup = screen.group("지정된 단축키");
        SettingsScreen.Group add = screen.group("직접 지정");
        add.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, "단축키 추가", "앱을 고른 뒤 원하는 글자 키를 누릅니다",
                v -> pickApp());
        setContentView(screen.root);
        refresh();
    }

    private boolean shortEnabled() {
        return LauncherPrefs.shortPressShortcuts(this);
    }

    private void refresh() {
        if (focusGroup != null) {
            focusGroup.clear();
            int shown = 0;
            for (char letter : LetterSuggest.forLabel(focusApp.label)) {
                if (shown++ >= 3) {
                    break;
                }
                LetterShortcuts.Shortcut current = shortcuts.get(letter, LetterShortcuts.Press.LONG);
                String summary = current == null ? "비어 있음 · 길게 누르기" : "지금: " + current.label + " · 바꾸기";
                focusGroup.row(M3.letterBadge(this, LetterSuggest.display(letter)), LetterSuggest.display(letter) + " 길게 누르기",
                        summary, button(current == null ? "지정" : "바꾸기", v -> assign(focusApp, letter, LetterShortcuts.Press.LONG)));
            }
            focusGroup.actionRow(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, "키를 눌러 지정",
                    "창이 뜨면 원하는 글자 키를 누르세요", v -> captureKey(focusApp));
        }

        suggestGroup.clear();
        int count = 0;
        for (String comp : candidates()) {
            AppRepository.App app = repository.find(comp);
            if (app == null || hasShortcut(comp)) {
                continue;
            }
            for (char letter : LetterSuggest.forLabel(app.label)) {
                if (shortcuts.get(letter, LetterShortcuts.Press.LONG) == null) {
                    suggestGroup.row(M3.letterBadge(this, LetterSuggest.display(letter)), app.label,
                            LetterSuggest.display(letter) + " 길게 누르기", button("추가", v -> assign(app, letter, LetterShortcuts.Press.LONG)));
                    count++;
                    break;
                }
            }
            if (count >= 6) {
                break;
            }
        }
        if (count == 0) {
            suggestGroup.row(0, "지금은 추천할 단축키가 없습니다", "앱을 몇 번 쓰고 나면 자주 쓰는 앱부터 추천합니다", null);
        }

        assignedGroup.clear();
        boolean any = false;
        for (char letter = 'a'; letter <= 'z'; letter++) {
            for (LetterShortcuts.Press press : LetterShortcuts.Press.values()) {
                LetterShortcuts.Shortcut s = shortcuts.get(letter, press);
                if (s == null) {
                    continue;
                }
                any = true;
                final char l = letter;
                ImageButton delete = new ImageButton(this);
                delete.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_delete);
                delete.setImageTintList(android.content.res.ColorStateList.valueOf(M3.color(this, R.attr.colorOnSurfaceVariant)));
                android.util.TypedValue ripple = new android.util.TypedValue();
                getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
                delete.setBackgroundResource(ripple.resourceId);
                delete.setContentDescription("단축키 지우기");
                delete.setLayoutParams(new LinearLayout.LayoutParams(M3.dp(this, 48), M3.dp(this, 48)));
                delete.setOnClickListener(v -> {
                    shortcuts.remove(l, press);
                    refresh();
                });
                assignedGroup.row(M3.letterBadge(this, LetterSuggest.display(letter)), s.label,
                        press == LetterShortcuts.Press.SHORT ? "짧게 누르기" : "길게 누르기", delete);
            }
        }
        if (!any) {
            assignedGroup.row(0, "아직 지정한 단축키가 없습니다", "위의 추천에서 '추가'를 누르거나 직접 지정하세요", null);
        }
    }

    /** Most used apps first, then the dock and home screen apps. */
    private Set<String> candidates() {
        Set<String> out = new LinkedHashSet<>(usage.top(20));
        for (String c : home.dock()) {
            if (!c.isEmpty()) out.add(c);
        }
        out.addAll(home.allApps(LauncherPrefs.gridColumns(this)));
        return out;
    }

    private boolean hasShortcut(String component) {
        for (char letter = 'a'; letter <= 'z'; letter++) {
            for (LetterShortcuts.Press press : LetterShortcuts.Press.values()) {
                LetterShortcuts.Shortcut s = shortcuts.get(letter, press);
                if (s != null && s.type == LetterShortcuts.Type.APP && component.equals(s.value)) {
                    return true;
                }
            }
        }
        return false;
    }

    private MaterialButton button(String text, View.OnClickListener listener) {
        MaterialButton b = new MaterialButton(this, null, R.attr.materialButtonOutlinedStyle);
        b.setText(text);
        b.setOnClickListener(listener);
        return b;
    }

    private void assign(AppRepository.App app, char letter, LetterShortcuts.Press press) {
        shortcuts.set(letter, press, LetterShortcuts.Shortcut.forApp(app.component, app.label));
        Toast.makeText(this, LetterSuggest.display(letter) + (press == LetterShortcuts.Press.LONG ? " 길게" : " 짧게") + " → " + app.label,
                Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void pickApp() {
        List<AppRepository.App> apps = new ArrayList<>(repository.all());
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i).label;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("앱 고르기")
                .setItems(labels, (d, which) -> captureKey(apps.get(which)))
                .setNegativeButton("취소", null)
                .show();
    }

    /** Waits for a letter key on the keyboard and assigns it (long press by default). */
    private void captureKey(AppRepository.App app) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        int pad = M3.dp(this, 24);
        box.setPadding(pad, M3.dp(this, 8), pad, 0);
        android.widget.TextView big = M3.textView(this, "?", R.attr.textAppearanceDisplayMedium, R.attr.colorPrimary);
        big.setGravity(android.view.Gravity.CENTER);
        box.addView(big);
        android.widget.TextView prompt = M3.textView(this, "지정할 글자 키(A~Z)를 누르세요", R.attr.textAppearanceBodyLarge, R.attr.colorOnSurfaceVariant);
        prompt.setGravity(android.view.Gravity.CENTER);
        box.addView(prompt);
        LetterShortcuts.Press[] press = {LetterShortcuts.Press.LONG};
        android.view.View toggle = M3.segmented(this, new String[] {"길게 누르기", "짧게 누르기"}, 0,
                i -> press[0] = i == 0 ? LetterShortcuts.Press.LONG : LetterShortcuts.Press.SHORT);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = M3.dp(this, 16);
        box.addView(toggle, tlp);
        if (!shortEnabled()) {
            android.widget.TextView note = M3.textView(this, "짧게 누르기는 런처 설정 → 키보드에서 켜야 동작합니다",
                    R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant);
            note.setPadding(0, M3.dp(this, 6), 0, 0);
            box.addView(note);
        }
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(app.label + " · 키로 지정")
                .setView(box)
                .setNeutralButton("목록에서 고르기", (d, w) -> pickPressThenLetter(app))
                .setNegativeButton("취소", null)
                .create();
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (keyCode < android.view.KeyEvent.KEYCODE_A || keyCode > android.view.KeyEvent.KEYCODE_Z) {
                if (event.getAction() == android.view.KeyEvent.ACTION_DOWN && keyCode != android.view.KeyEvent.KEYCODE_BACK
                        && !android.view.KeyEvent.isModifierKey(keyCode)) {
                    prompt.setText("글자 키(A~Z)만 지정할 수 있습니다");
                }
                return false;
            }
            if (event.getAction() != android.view.KeyEvent.ACTION_UP) {
                return true;
            }
            char letter = (char) ('a' + (keyCode - android.view.KeyEvent.KEYCODE_A));
            big.setText(LetterSuggest.display(letter));
            LetterShortcuts.Shortcut current = shortcuts.get(letter, press[0]);
            if (current != null && !app.component.flattenToString().equals(current.value)) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle(LetterSuggest.display(letter) + "에는 지금 " + current.label + "이(가) 있습니다")
                        .setMessage(app.label + "(으)로 바꿀까요?")
                        .setPositiveButton("바꾸기", (d2, w) -> {
                            assign(app, letter, press[0]);
                            dialog.dismiss();
                        })
                        .setNegativeButton("다른 키", null)
                        .show();
            } else {
                assign(app, letter, press[0]);
                dialog.dismiss();
            }
            return true;
        });
        dialog.show();
    }

    private void pickPressThenLetter(AppRepository.App app) {
        if (!shortEnabled()) {
            pickLetter(app, LetterShortcuts.Press.LONG);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(app.label + " · 누르는 방법")
                .setItems(new String[] {"길게 누르기", "짧게 누르기"},
                        (d, which) -> pickLetter(app, which == 0 ? LetterShortcuts.Press.LONG : LetterShortcuts.Press.SHORT))
                .setNegativeButton("취소", null)
                .show();
    }

    private void pickLetter(AppRepository.App app, LetterShortcuts.Press press) {
        List<Character> suggested = LetterSuggest.forLabel(app.label);
        String[] rows = new String[26];
        for (int i = 0; i < 26; i++) {
            char letter = (char) ('a' + i);
            LetterShortcuts.Shortcut current = shortcuts.get(letter, press);
            String note = current != null ? "    지금: " + current.label : suggested.contains(letter) ? "    추천" : "";
            rows[i] = LetterSuggest.display(letter) + note;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(app.label + " · 글자 고르기")
                .setItems(rows, (d, idx) -> assign(app, (char) ('a' + idx), press))
                .setNegativeButton("취소", null)
                .show();
    }
}
