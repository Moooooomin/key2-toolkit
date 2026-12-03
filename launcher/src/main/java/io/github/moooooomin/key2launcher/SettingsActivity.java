package io.github.moooooomin.key2launcher;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2launcher.weather.WeatherClient;

/** Launcher settings: keyboard, weather, grid, and the list of letter shortcuts. */
public class SettingsActivity extends Activity {

    private static final int REQ_LOCATION = 1;

    private SharedPreferences prefs;
    private LetterShortcuts shortcuts;
    private LinearLayout shortcutList;
    private Switch locationSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = LauncherPrefs.get(this);
        shortcuts = new LetterShortcuts(this);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        list.setPadding(pad, pad, pad, pad);

        header(list, "키보드");
        toggle(list, LauncherPrefs.SHORT_PRESS_SHORTCUTS, false, "짧게 누르기 단축키",
                "켜면 글자를 짧게 눌렀을 때 지정한 앱이 열립니다. 끄면 글자를 치는 즉시 앱 검색이 시작됩니다. 길게 누르기 단축키는 항상 동작합니다.");

        header(list, "날씨");
        toggle(list, LauncherPrefs.WEATHER_ENABLED, true, "날씨 애니메이션", "홈 화면 뒤에 지금 날씨를 움직이는 장면으로 보여 줍니다.");
        toggle(list, LauncherPrefs.WEATHER_SKY, true, "하늘 배경 그리기", "끄면 배경화면 위에 비·눈 같은 효과만 그립니다.");
        locationSwitch = toggle(list, LauncherPrefs.USE_LOCATION, false, "현재 위치 사용",
                "켜면 대략적인 위치(약 1km 단위)로 날씨를 가져옵니다. 끄면 아래 도시를 씁니다.");
        locationSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(LauncherPrefs.USE_LOCATION, on).apply();
            if (on && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            }
        });
        cityRow(list);

        header(list, "홈 화면");
        columnsRow(list);
        button(list, "배경화면 바꾸기", v -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "배경화면")));
        button(list, "기본 홈 앱으로 설정", v -> startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));

        header(list, "글자 단축키");
        note(list, "앱 서랍이나 홈 화면에서 앱을 길게 누르고 '글자 단축키 지정'을 고르면 추가됩니다. 항목을 누르면 지웁니다.");
        shortcutList = new LinearLayout(this);
        shortcutList.setOrientation(LinearLayout.VERTICAL);
        list.addView(shortcutList);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshShortcuts();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION && (grantResults.length == 0 || grantResults[0] != PackageManager.PERMISSION_GRANTED)) {
            locationSwitch.setChecked(false);
            Toast.makeText(this, "위치 권한이 없어 도시 설정을 사용합니다", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshShortcuts() {
        shortcutList.removeAllViews();
        boolean any = false;
        for (char letter = 'a'; letter <= 'z'; letter++) {
            for (LetterShortcuts.Press press : LetterShortcuts.Press.values()) {
                LetterShortcuts.Shortcut s = shortcuts.get(letter, press);
                if (s == null) {
                    continue;
                }
                any = true;
                final char l = letter;
                TextView row = new TextView(this);
                row.setText(Character.toUpperCase(letter) + (press == LetterShortcuts.Press.SHORT ? "  짧게  →  " : "  길게  →  ") + s.label);
                row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                row.setPadding(0, dp(10), 0, dp(10));
                row.setOnClickListener(v -> {
                    shortcuts.remove(l, press);
                    refreshShortcuts();
                });
                shortcutList.addView(row);
            }
        }
        if (!any) {
            note(shortcutList, "아직 지정한 단축키가 없습니다.");
        }
    }

    private void cityRow(LinearLayout parent) {
        TextView label = new TextView(this);
        label.setText("도시: " + LauncherPrefs.cityName(this));
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        label.setPadding(0, dp(12), 0, dp(4));
        parent.addView(label);
        LinearLayout row = new LinearLayout(this);
        EditText input = new EditText(this);
        input.setHint("예: 부산, 강릉, Tokyo (그 밖의 곳은 영문 권장)");
        input.setSingleLine(true);
        row.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button find = new Button(this);
        find.setText("찾기");
        Handler main = new Handler(Looper.getMainLooper());
        find.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("도시 이름을 입력하세요");
                return;
            }
            find.setEnabled(false);
            new Thread(() -> {
                WeatherClient.Place place = null;
                try {
                    place = WeatherClient.geocode(name);
                } catch (Exception ignored) {
                    // Offline or service error.
                }
                WeatherClient.Place result = place;
                main.post(() -> {
                    find.setEnabled(true);
                    if (result == null) {
                        Toast.makeText(this, "'" + name + "'을(를) 찾지 못했습니다", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit()
                            .putString(LauncherPrefs.CITY_NAME, result.name)
                            .putFloat(LauncherPrefs.CITY_LAT, (float) result.lat)
                            .putFloat(LauncherPrefs.CITY_LON, (float) result.lon)
                            .apply();
                    getSharedPreferences("weather_cache", MODE_PRIVATE).edit().putLong("at", 0L).apply();
                    label.setText("도시: " + result.name);
                    Toast.makeText(this, result.name + "(으)로 설정했습니다", Toast.LENGTH_SHORT).show();
                });
            }).start();
        });
        row.addView(find);
        parent.addView(row);
    }

    private void columnsRow(LinearLayout parent) {
        TextView label = new TextView(this);
        label.setText("한 줄에 놓을 앱 개수");
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        label.setPadding(0, dp(12), 0, dp(4));
        parent.addView(label);
        RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.HORIZONTAL);
        int current = LauncherPrefs.gridColumns(this);
        for (int n = 4; n <= 6; n++) {
            RadioButton b = new RadioButton(this);
            b.setText(n + "개");
            b.setId(View.generateViewId());
            final int columns = n;
            b.setOnClickListener(v -> prefs.edit().putInt(LauncherPrefs.GRID_COLUMNS, columns).apply());
            group.addView(b);
            if (n == current) {
                b.setChecked(true);
            }
        }
        parent.addView(group);
    }

    private void header(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        t.setPadding(0, dp(20), 0, dp(6));
        parent.addView(t);
    }

    private void note(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setAlpha(0.75f);
        t.setPadding(0, dp(2), 0, dp(6));
        parent.addView(t);
    }

    private Switch toggle(LinearLayout parent, String key, boolean def, String title, String description) {
        Switch s = new Switch(this);
        s.setText(title);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        s.setChecked(prefs.getBoolean(key, def));
        s.setPadding(0, dp(10), 0, dp(2));
        s.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(key, on).apply());
        parent.addView(s);
        note(parent, description);
        return s;
    }

    private void button(LinearLayout parent, String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(listener);
        parent.addView(b);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
