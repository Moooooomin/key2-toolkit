package io.github.moooooomin.key2toolkit.command;

import android.Manifest;
import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;

import io.github.moooooomin.key2.common.calc.Calc;
import io.github.moooooomin.key2.common.search.HangulSearch;
import io.github.moooooomin.key2.common.ui.M3;

import java.util.ArrayList;
import java.util.List;
import io.github.moooooomin.key2.common.Tr;

/**
 * Command palette (BlackBerry "type to do" style): type to find apps, contacts and settings, do quick
 * arithmetic, call or text a number, or search the web. Enter runs the highlighted result, Alt+Enter
 * sends a text message to a contact, arrow keys move the highlight. Opened with Speed + Space.
 */
public class CommandActivity extends AppCompatActivity {

    private static final int REQ_CONTACTS = 7;

    private static final class Item {
        final int icon;
        final Drawable drawable;
        final String title, subtitle;
        final Runnable run, alt;

        Item(int icon, Drawable drawable, String title, String subtitle, Runnable run, Runnable alt) {
            this.icon = icon;
            this.drawable = drawable;
            this.title = title;
            this.subtitle = subtitle;
            this.run = run;
            this.alt = alt;
        }
    }

    private static final class Contact {
        final String name, number;

        Contact(String name, String number) {
            this.name = name;
            this.number = number;
        }
    }

    private static final Object[][] SETTINGS = {
        {"Wi-Fi", Settings.ACTION_WIFI_SETTINGS}, {Tr.t("블루투스"), Settings.ACTION_BLUETOOTH_SETTINGS},
        {Tr.t("모바일 데이터 · 인터넷"), Settings.Panel.ACTION_INTERNET_CONNECTIVITY}, {Tr.t("디스플레이 · 밝기"), Settings.ACTION_DISPLAY_SETTINGS},
        {Tr.t("소리 · 진동"), Settings.ACTION_SOUND_SETTINGS}, {Tr.t("배터리"), Intent.ACTION_POWER_USAGE_SUMMARY},
        {Tr.t("앱"), Settings.ACTION_APPLICATION_SETTINGS}, {Tr.t("알림"), Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS},
        {Tr.t("접근성"), Settings.ACTION_ACCESSIBILITY_SETTINGS}, {Tr.t("위치"), Settings.ACTION_LOCATION_SOURCE_SETTINGS},
        {Tr.t("저장공간"), Settings.ACTION_INTERNAL_STORAGE_SETTINGS}, {Tr.t("날짜 · 시간"), Settings.ACTION_DATE_SETTINGS},
        {Tr.t("언어 · 키보드"), Settings.ACTION_INPUT_METHOD_SETTINGS}, {Tr.t("보안 · 화면 잠금"), Settings.ACTION_SECURITY_SETTINGS},
        {Tr.t("개발자 옵션"), Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS}, {Tr.t("휴대전화 정보"), Settings.ACTION_DEVICE_INFO_SETTINGS},
        {Tr.t("설정"), Settings.ACTION_SETTINGS},
    };

    private EditText input;
    private LinearLayout list;
    private final List<Item> items = new ArrayList<>();
    private final List<LauncherActivityInfo> apps = new ArrayList<>();
    private final List<Contact> contacts = new ArrayList<>();
    private int selected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x66000000);
        root.setOnClickListener(v -> finish());

        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(M3.dp(this, 28));
        card.setCardElevation(M3.dp(this, 6));
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(M3.color(this, R.attr.colorSurfaceContainerHigh));
        card.setClickable(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(M3.dp(this, 18), 0, M3.dp(this, 12), 0);
        ImageView searchIcon = new ImageView(this);
        searchIcon.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_search);
        searchIcon.setImageTintList(ColorStateList.valueOf(M3.color(this, R.attr.colorOnSurfaceVariant)));
        bar.addView(searchIcon, new LinearLayout.LayoutParams(M3.dp(this, 24), M3.dp(this, 24)));
        input = new EditText(this);
        input.setBackground(null);
        input.setHint(Tr.t("앱 · 연락처 · 설정 · 계산 · 검색"));
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        M3.text(input, R.attr.textAppearanceBodyLarge);
        input.setTextColor(M3.color(this, R.attr.colorOnSurface));
        input.setHintTextColor(M3.color(this, R.attr.colorOnSurfaceVariant));
        input.setPadding(M3.dp(this, 12), 0, 0, 0);
        bar.addView(input, new LinearLayout.LayoutParams(0, M3.dp(this, 60), 1f));
        box.addView(bar);
        View rule = new View(this);
        rule.setBackgroundColor(M3.color(this, R.attr.colorOutlineVariant));
        box.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(this, 1)));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, M3.dp(this, 6), 0, M3.dp(this, 6));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        box.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView help = M3.textView(this, Tr.t("Enter 실행 · Alt+Enter 문자 보내기 · ↑↓ 이동"), R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant);
        help.setPadding(M3.dp(this, 20), 0, M3.dp(this, 20), M3.dp(this, 12));
        box.addView(help);
        card.addView(box);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        lp.setMargins(M3.dp(this, 12), M3.dp(this, 48), M3.dp(this, 12), M3.dp(this, 24));
        root.addView(card, lp);
        setContentView(root);

        LauncherApps launcherApps = getSystemService(LauncherApps.class);
        for (LauncherActivityInfo info : launcherApps.getActivityList(null, Process.myUserHandle())) {
            if (!info.getComponentName().getPackageName().equals(getPackageName())) apps.add(info);
        }
        loadContacts();
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { refresh(); }
        });
        input.setOnKeyListener((v, keyCode, e) -> onKey(keyCode, e));
        input.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                runSelected(false);
                return true;
            }
            return false;
        });
        input.requestFocus();
        refresh();
    }

    private boolean onKey(int keyCode, KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
        switch (keyCode) {
            case KeyEvent.KEYCODE_ENTER:
                runSelected(e.isAltPressed());
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                select(selected + 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                select(selected - 1);
                return true;
            case KeyEvent.KEYCODE_ESCAPE:
                finish();
                return true;
            default:
                return false;
        }
    }

    private void loadContacts() {
        contacts.clear();
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return;
        String[] cols = {ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER};
        try (Cursor c = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, cols, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")) {
            while (c != null && c.moveToNext() && contacts.size() < 2000) {
                contacts.add(new Contact(c.getString(0), c.getString(1)));
            }
        } catch (RuntimeException ignored) {
            // No contacts provider.
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CONTACTS) {
            loadContacts();
            refresh();
        }
    }

    private void refresh() {
        String q = input.getText().toString().trim();
        items.clear();
        if (!q.isEmpty()) {
            String digits = q.replaceAll("[\\s-]", "");
            boolean phone = digits.matches("\\+?[0-9]{3,}") && (digits.length() >= 7 || q.contains("-"));
            if (!phone && Calc.looksLikeMath(q)) {
                Double v = Calc.evaluate(q);
                if (v != null) {
                    String result = Calc.format(v);
                    items.add(new Item(io.github.moooooomin.key2.common.R.drawable.ic_m3_tune, null, "= " + result, Tr.t("Enter: 결과 복사"),
                            () -> copy(result), null));
                }
            }
            if (phone) {
                items.add(new Item(io.github.moooooomin.key2.common.R.drawable.ic_m3_notifications, null, digits + Tr.t(" 전화 걸기"),
                        Tr.t("Alt+Enter: 문자 보내기"), () -> call(digits), () -> text(digits)));
            }
            addApps(q);
            addContacts(q);
            addSettings(q);
            items.add(new Item(io.github.moooooomin.key2.common.R.drawable.ic_m3_language, null, Tr.t("웹에서 '") + q + Tr.t("' 검색"), null,
                    () -> webSearch(q), null));
        } else if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            items.add(new Item(io.github.moooooomin.key2.common.R.drawable.ic_m3_accessibility, null, Tr.t("연락처도 찾기"),
                    Tr.t("누르면 연락처 권한을 묻습니다 (이 기기 안에서만 검색)"),
                    () -> requestPermissions(new String[] {Manifest.permission.READ_CONTACTS}, REQ_CONTACTS), null));
        }
        selected = 0;
        render();
    }

    private void addApps(String q) {
        List<Object[]> scored = new ArrayList<>();
        for (LauncherActivityInfo info : apps) {
            int s = HangulSearch.score(String.valueOf(info.getLabel()), q);
            if (s != HangulSearch.NO_MATCH) scored.add(new Object[] {s, info});
        }
        scored.sort((a, b) -> Integer.compare((int) a[0], (int) b[0]));
        for (int i = 0; i < Math.min(5, scored.size()); i++) {
            LauncherActivityInfo info = (LauncherActivityInfo) scored.get(i)[1];
            items.add(new Item(0, info.getIcon(0), String.valueOf(info.getLabel()), Tr.t("앱"), () -> {
                getSystemService(LauncherApps.class).startMainActivity(info.getComponentName(), Process.myUserHandle(), null, null);
                finish();
            }, null));
        }
    }

    private void addContacts(String q) {
        int added = 0;
        for (Contact c : contacts) {
            if (added >= 4) break;
            if (c.name != null && HangulSearch.matches(c.name, q)) {
                items.add(new Item(io.github.moooooomin.key2.common.R.drawable.ic_m3_accessibility, null, c.name,
                        c.number + Tr.t(" · Enter 전화, Alt+Enter 문자"), () -> call(c.number), () -> text(c.number)));
                added++;
            }
        }
    }

    private void addSettings(String q) {
        int added = 0;
        for (Object[] s : SETTINGS) {
            if (added >= 3) break;
            if (HangulSearch.matches((String) s[0], q)) {
                String action = (String) s[1];
                items.add(new Item(io.github.moooooomin.key2.common.R.drawable.ic_m3_settings, null, (String) s[0], Tr.t("설정"),
                        () -> open(new Intent(action)), null));
                added++;
            }
        }
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(M3.dp(this, 18), M3.dp(this, 8), M3.dp(this, 18), M3.dp(this, 8));
            ImageView icon = new ImageView(this);
            if (item.drawable != null) {
                icon.setImageDrawable(item.drawable);
            } else {
                icon.setImageResource(item.icon);
                icon.setImageTintList(ColorStateList.valueOf(M3.color(this, R.attr.colorOnSurfaceVariant)));
            }
            row.addView(icon, new LinearLayout.LayoutParams(M3.dp(this, 32), M3.dp(this, 32)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(M3.dp(this, 14), 0, 0, 0);
            texts.addView(M3.textView(this, item.title, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface));
            if (item.subtitle != null) {
                texts.addView(M3.textView(this, item.subtitle, R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant));
            }
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final int index = i;
            row.setOnClickListener(v -> {
                select(index);
                runSelected(false);
            });
            list.addView(row);
        }
        select(selected);
    }

    private void select(int index) {
        if (items.isEmpty()) return;
        selected = Math.max(0, Math.min(items.size() - 1, index));
        for (int i = 0; i < list.getChildCount(); i++) {
            list.getChildAt(i).setBackgroundColor(i == selected ? M3.color(this, R.attr.colorSecondaryContainer) : 0);
        }
    }

    private void runSelected(boolean alt) {
        if (items.isEmpty()) return;
        Item item = items.get(selected);
        Runnable r = alt && item.alt != null ? item.alt : item.run;
        r.run();
    }

    private void open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, Tr.t("열 수 없습니다"), Toast.LENGTH_SHORT).show();
        }
    }

    private void call(String number) {
        boolean direct = checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        open(new Intent(direct ? Intent.ACTION_CALL : Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
    }

    private void text(String number) {
        open(new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)));
    }

    private void webSearch(String q) {
        try {
            startActivity(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        } catch (ActivityNotFoundException e) {
            open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(q))));
        }
    }

    private void copy(String value) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(Tr.t("계산 결과"), value));
        Toast.makeText(this, value + Tr.t(" 복사했습니다"), Toast.LENGTH_SHORT).show();
        finish();
    }
}
