package io.github.moooooomin.key2launcher;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Locale;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2launcher.weather.Forecast;
import io.github.moooooomin.key2launcher.weather.WeatherController;
import io.github.moooooomin.key2launcher.weather.WeatherState;

/** The weather now and the next hours, for any home screen; a tap opens the forecast. */
public class WeatherWidget extends AppWidgetProvider {

    private static final int HOURS = 6;
    /** A broadcast may take 10 s; the internet may take longer. */
    private static final long GIVE_UP_MS = 9000;

    /** New weather was saved (any thread). */
    public static void refreshAll(Context c) {
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        if (manager == null) return;
        for (int id : manager.getAppWidgetIds(new ComponentName(c, WeatherWidget.class))) show(c, manager, id);
    }

    /** Also every half hour (see the widget's XML), so it stays fresh behind other home screens. */
    @Override
    public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        for (int id : ids) show(c, manager, id);
        PendingResult result = goAsync();
        boolean[] over = {false};
        Runnable finish = () -> {
            if (over[0]) return;
            over[0] = true;
            if (result != null) result.finish();
        };
        WeatherController weather = new WeatherController(c);
        weather.refreshIfStale();
        weather.loadForecast(f -> refreshAll(c));   // (both save, and saving draws the widget again)
        new Handler(Looper.getMainLooper()).postDelayed(finish, GIVE_UP_MS);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager manager, int id, Bundle options) {
        show(c, manager, id);
    }

    private static void show(Context c, AppWidgetManager manager, int id) {
        int height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150);
        manager.updateAppWidget(id, build(c, height >= 120));
    }

    static RemoteViews build(Context c, boolean hours) {
        RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.widget_weather);
        WeatherController weather = new WeatherController(c);
        WeatherState state = weather.cached();
        views.setOnClickPendingIntent(R.id.widget, PendingIntent.getActivity(c, 2,
                new Intent(c, ForecastActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE));
        views.removeAllViews(R.id.rows);
        if (state == null) {
            views.setTextViewText(R.id.title, LauncherPrefs.weatherEnabled(c) ? Tr.t("날씨를 불러오는 중…") : Tr.t("런처 설정에서 날씨를 켜 주세요"));
            views.setTextViewText(R.id.text, "");
            views.setViewVisibility(R.id.temp, View.GONE);
            views.setViewVisibility(R.id.icon, View.GONE);
            return views;
        }
        views.setViewVisibility(R.id.temp, View.VISIBLE);
        views.setViewVisibility(R.id.icon, View.VISIBLE);
        views.setImageViewResource(R.id.icon, LauncherActivity.weatherIcon(state.scene(), state.isDay));
        views.setInt(R.id.icon, "setColorFilter", 0xFFFFFFFF);
        views.setTextViewText(R.id.temp, WeatherState.round(state.temperature) + "°");
        views.setTextViewText(R.id.title, state.place + " · " + WeatherState.describe(state.code));
        views.setTextViewText(R.id.text, String.format(Locale.KOREA, Tr.t("최고 %d° · 최저 %d°"), WeatherState.round(state.max), WeatherState.round(state.min)));
        Forecast f = hours ? weather.savedForecast() : null;
        if (f == null) return views;
        java.util.List<Forecast.Hour> next = f.hoursFrom(System.currentTimeMillis() + 3600_000L, HOURS);
        for (Forecast.Hour h : next) {
            RemoteViews column = new RemoteViews(c.getPackageName(), R.layout.widget_weather_hour);
            column.setTextViewText(R.id.time, String.format(Locale.KOREA, Tr.t("%d시"), h.hourOfDay));
            column.setImageViewResource(R.id.icon, LauncherActivity.weatherIcon(WeatherState.sceneFor(h.code), h.day));
            column.setInt(R.id.icon, "setColorFilter", 0xFFFFFFFF);
            column.setTextViewText(R.id.temp, WeatherState.round(h.temp) + "°");
            views.addView(R.id.rows, column);
        }
        return views;
    }
}
