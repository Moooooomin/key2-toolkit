package io.github.moooooomin.key2launcher;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import io.github.moooooomin.key2.common.Tr;

/** The productivity tab's to-dos on the home screen: a tap ticks one off, the heading opens the tab. */
public class TodoWidget extends AppWidgetProvider {

    private static final String TOGGLE = "io.github.moooooomin.key2launcher.TOGGLE_TODO", INDEX = "index", TEXT = "text";
    private static final int HEADER_DP = 44, ROW_DP = 34, MAX_ROWS = 10;

    /** The list changed. */
    static void refreshAll(Context c) {
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        if (manager == null) return;
        for (int id : manager.getAppWidgetIds(new ComponentName(c, TodoWidget.class))) show(c, manager, id);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        for (int id : ids) show(c, manager, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager manager, int id, Bundle options) {
        show(c, manager, id);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!TOGGLE.equals(intent.getAction())) {
            super.onReceive(c, intent);
            return;
        }
        JSONArray todos = todos(c);
        JSONObject item = todos.optJSONObject(intent.getIntExtra(INDEX, -1));
        // The list may have changed since the row was drawn: only the same to-do is ticked.
        if (item != null && item.optString("t").equals(intent.getStringExtra(TEXT))) {
            try {
                item.put("d", !item.optBoolean("d"));
            } catch (JSONException ignored) {
                // never
            }
            prefs(c).edit().putString("todos", todos.toString()).apply();
        }
        refreshAll(c);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("productivity", Context.MODE_PRIVATE);
    }

    private static JSONArray todos(Context c) {
        try {
            return new JSONArray(prefs(c).getString("todos", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private static void show(Context c, AppWidgetManager manager, int id) {
        int height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150);
        manager.updateAppWidget(id, build(c, Math.max(1, Math.min(MAX_ROWS, (height - HEADER_DP) / ROW_DP))));
    }

    static RemoteViews build(Context c, int max) {
        RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.widget_todo);
        JSONArray todos = todos(c);
        int left = 0, shown = 0;
        views.removeAllViews(R.id.rows);
        for (int pass = 0; pass < 2; pass++) {   // what is still to do first
            for (int i = 0; i < todos.length(); i++) {
                JSONObject o = todos.optJSONObject(i);
                if (o == null || o.optBoolean("d") != (pass == 1)) continue;
                if (pass == 0) left++;
                if (shown >= max) continue;
                shown++;
                boolean done = pass == 1;
                RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_todo_row);
                row.setTextViewText(R.id.text, o.optString("t"));
                row.setTextColor(R.id.text, done ? 0x99FFFFFF : 0xFFFFFFFF);
                row.setInt(R.id.text, "setPaintFlags", Paint.ANTI_ALIAS_FLAG | (done ? Paint.STRIKE_THRU_TEXT_FLAG : 0));
                row.setImageViewResource(R.id.check, done ? io.github.moooooomin.key2.common.R.drawable.ic_m3_check_circle : R.drawable.ic_circle);
                if (done) row.setInt(R.id.check, "setImageAlpha", 0x99);   // (a colour filter would fill the ring)
                Intent toggle = new Intent(c, TodoWidget.class).setAction(TOGGLE).putExtra(INDEX, i).putExtra(TEXT, o.optString("t"));
                row.setOnClickPendingIntent(R.id.row, PendingIntent.getBroadcast(c, i, toggle, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
                views.addView(R.id.rows, row);
            }
        }
        views.setTextViewText(R.id.title, left == 0 ? Tr.t("할 일") : Tr.t("할 일") + " " + left);
        PendingIntent open = PendingIntent.getActivity(c, 1, new Intent(c, LauncherActivity.class).putExtra(LauncherActivity.EXTRA_TODOS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        views.setOnClickPendingIntent(R.id.widget, open);   // anywhere but the rows' own space: the empty part below them too
        views.setOnClickPendingIntent(R.id.title, open);
        views.setOnClickPendingIntent(R.id.empty, open);
        views.setTextViewText(R.id.empty, Tr.t("할 일이 없습니다 · 눌러서 추가"));
        views.setViewVisibility(R.id.empty, shown == 0 ? View.VISIBLE : View.GONE);
        return views;
    }
}
