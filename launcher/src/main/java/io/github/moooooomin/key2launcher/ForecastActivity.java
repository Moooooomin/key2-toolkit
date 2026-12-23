package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.shape.ShapeAppearanceModel;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.weather.Forecast;
import io.github.moooooomin.key2launcher.weather.WeatherController;
import io.github.moooooomin.key2launcher.weather.WeatherState;
import io.github.moooooomin.key2launcher.weather.WeatherViewerActivity;

/** Behind the clock on the home screen: the weather now, the next day hour by hour and the week, on a sheet. */
public class ForecastActivity extends AppCompatActivity {

    private static final String BREEZY_WEATHER = "org.breezyweather";
    private LinearLayout hours, days;
    private TextView message;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x66000000);
        root.setOnClickListener(v -> finish());
        MaterialCardView sheet = new MaterialCardView(this);
        float radius = M3.dp(this, 28);
        sheet.setShapeAppearanceModel(ShapeAppearanceModel.builder().setTopLeftCornerSize(radius).setTopRightCornerSize(radius).build());
        sheet.setCardBackgroundColor(M3.color(this, R.attr.colorSurfaceContainerHigh));
        sheet.setStrokeWidth(0);
        sheet.setClickable(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = M3.dp(this, 20);
        box.setPadding(0, pad, 0, pad);

        WeatherController weather = new WeatherController(this);
        WeatherState state = weather.cached();
        if (state != null) {
            TextView now = M3.textView(this, state.place + " " + WeatherState.round(state.temperature) + "° "
                    + WeatherState.describe(state.code), R.attr.textAppearanceHeadlineSmall, R.attr.colorOnSurface);
            now.setPadding(pad, 0, pad, 0);
            box.addView(now);
            String air = state.airDetail();
            TextView detail = M3.textView(this, String.format(Locale.KOREA, Tr.t("최고 %d° · 최저 %d°"),
                    WeatherState.round(state.max), WeatherState.round(state.min)) + (air.isEmpty() ? "" : "\n" + air),
                    R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
            detail.setPadding(pad, M3.dp(this, 2), pad, 0);
            box.addView(detail);
        }
        message = M3.textView(this, Tr.t("예보를 불러오는 중…"), R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
        message.setPadding(pad, M3.dp(this, 16), pad, M3.dp(this, 16));
        box.addView(message);
        hours = new LinearLayout(this);
        hours.setPadding(M3.dp(this, 10), M3.dp(this, 14), M3.dp(this, 10), M3.dp(this, 6));
        HorizontalScrollView across = new HorizontalScrollView(this);
        across.setHorizontalScrollBarEnabled(false);
        across.addView(hours);
        box.addView(across);
        days = new LinearLayout(this);
        days.setOrientation(LinearLayout.VERTICAL);
        days.setPadding(pad, M3.dp(this, 8), pad, 0);
        box.addView(days);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(pad, M3.dp(this, 8), M3.dp(this, 12), 0);
        Intent breezy = getPackageManager().getLaunchIntentForPackage(BREEZY_WEATHER);
        if (breezy != null) buttons.addView(button("Breezy Weather", breezy));
        buttons.addView(button(Tr.t("날씨 크게 보기"), new Intent(this, WeatherViewerActivity.class)));
        box.addView(buttons);
        TextView source = M3.textView(this, Tr.t("날씨 정보: Open-Meteo.com (CC BY 4.0)"), R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant);
        source.setPadding(pad, 0, pad, 0);
        box.addView(source);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        sheet.addView(scroll);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        lp.topMargin = M3.dp(this, 48);
        root.addView(sheet, lp);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            box.setPadding(0, pad, 0, pad + insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom);
            return insets;
        });
        setContentView(root);
        weather.loadForecast(f -> {
            if (!isDestroyed()) show(f);
        });
    }

    private MaterialButton button(String text, Intent open) {
        MaterialButton b = new MaterialButton(this, null, R.attr.borderlessButtonStyle);
        b.setText(text);
        b.setOnClickListener(v -> {
            startActivity(open);
            finish();
        });
        return b;
    }

    /** Null: nothing saved and nothing could be loaded. */
    void show(Forecast f) {
        if (f == null || f.hours.isEmpty() && f.days.isEmpty()) {
            message.setText(Tr.t("예보를 불러오지 못했습니다. 인터넷 연결을 확인해 주세요"));
            return;
        }
        message.setVisibility(View.GONE);
        hours.removeAllViews();
        boolean first = true;
        for (Forecast.Hour h : f.hoursFrom(System.currentTimeMillis(), 24)) {
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER_HORIZONTAL);
            column.addView(small(first ? Tr.t("지금") : String.format(Locale.KOREA, Tr.t("%d시"), h.hourOfDay)));
            column.addView(icon(h.code, h.day, 26));
            TextView temp = M3.textView(this, WeatherState.round(h.temp) + "°", R.attr.textAppearanceTitleMedium, R.attr.colorOnSurface);
            temp.setGravity(Gravity.CENTER);
            column.addView(temp);
            TextView chance = small(h.probability >= 10 ? h.probability + "%" : " ");
            chance.setTextColor(M3.color(this, androidx.appcompat.R.attr.colorPrimary));
            column.addView(chance);
            hours.addView(column, new LinearLayout.LayoutParams(M3.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT));
            first = false;
        }
        days.removeAllViews();
        double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
        for (Forecast.Day d : f.days) {
            low = Math.min(low, d.min);
            high = Math.max(high, d.max);
        }
        for (Forecast.Day d : f.days) days.addView(day(d, low, high));
    }

    private View day(Forecast.Day d, double low, double high) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, M3.dp(this, 5), 0, M3.dp(this, 5));
        String name = d.date.equals(LocalDate.now()) ? Tr.t("오늘")
                : d.date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Tr.isKorean() ? Locale.KOREAN : Locale.getDefault()) + " " + d.date.getDayOfMonth();
        row.addView(M3.textView(this, name, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface), new LinearLayout.LayoutParams(M3.dp(this, 58), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(icon(d.code, true, 24));
        TextView chance = small(d.probability >= 10 ? d.probability + "%" : "");
        chance.setTextColor(M3.color(this, androidx.appcompat.R.attr.colorPrimary));
        chance.setGravity(Gravity.CENTER);
        row.addView(chance, new LinearLayout.LayoutParams(M3.dp(this, 44), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(degrees(d.min, R.attr.colorOnSurfaceVariant));
        row.addView(new RangeBar(this, d.min, d.max, low, high), new LinearLayout.LayoutParams(0, M3.dp(this, 6), 1f));
        row.addView(degrees(d.max, R.attr.colorOnSurface));
        return row;
    }

    private TextView degrees(double value, int color) {
        TextView t = M3.textView(this, WeatherState.round(value) + "°", R.attr.textAppearanceBodyLarge, color);
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(M3.dp(this, 46), ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private TextView small(String text) {
        TextView t = M3.textView(this, text, R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private ImageView icon(int code, boolean day, int dp) {
        ImageView v = new ImageView(this);
        v.setImageResource(LauncherActivity.weatherIcon(WeatherState.sceneFor(code), day));
        v.setImageTintList(ColorStateList.valueOf(M3.color(this, R.attr.colorOnSurface)));
        v.setContentDescription(WeatherState.describe(code));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(M3.dp(this, dp), M3.dp(this, dp));
        lp.setMargins(0, M3.dp(this, 4), 0, M3.dp(this, 4));
        v.setLayoutParams(lp);
        return v;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE || keyCode == KeyEvent.KEYCODE_DEL) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** One day's low to high within the week's. */
    private static final class RangeBar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int track;
        private final float from, to;

        RangeBar(Context c, double min, double max, double low, double high) {
            super(c);
            double span = Math.max(1, high - low);
            from = (float) ((min - low) / span);
            to = (float) ((max - low) / span);
            track = M3.color(c, R.attr.colorSurfaceContainerHighest);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), r = h / 2;
            paint.setShader(null);
            paint.setColor(track);
            canvas.drawRoundRect(0, 0, w, h, r, r, paint);
            paint.setShader(new LinearGradient(0, 0, w, 0, 0xFF5B9BE6, 0xFFF2A65A, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(from * (w - h), 0, Math.max(from * (w - h) + h, h + to * (w - h)), h, r, r, paint);
        }
    }
}
