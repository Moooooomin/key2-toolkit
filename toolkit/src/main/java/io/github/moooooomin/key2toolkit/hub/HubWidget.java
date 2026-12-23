package io.github.moooooomin.key2toolkit.hub;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2toolkit.R;

/** The keyboard Hub's newest notifications on the home screen; a tap opens one. Empty while the Hub is off. */
public class HubWidget extends AppWidgetProvider {

    private static final int HEADER_DP = 44, ROW_DP = 44, MAX_ROWS = 8, ICON_PX = 72;

    /** The Hub's items changed. */
    public static void refreshAll(Context c) {
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        if (manager == null) return;
        for (int id : manager.getAppWidgetIds(new ComponentName(c, HubWidget.class))) show(c, manager, id);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        HubActivity.ensureBound(c);
        for (int id : ids) show(c, manager, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager manager, int id, Bundle options) {
        show(c, manager, id);
    }

    private static void show(Context c, AppWidgetManager manager, int id) {
        int height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180);
        manager.updateAppWidget(id, build(c, rows(height)));
    }

    static int rows(int heightDp) {
        return Math.max(1, Math.min(MAX_ROWS, (heightDp - HEADER_DP) / ROW_DP));
    }

    static RemoteViews build(Context c, int max) {
        RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.widget_hub);
        List<HubItem> items = HubStore.items();
        views.setTextViewText(R.id.title, items.isEmpty() ? Tr.t("알림") : Tr.t("알림") + " " + items.size());
        PendingIntent settings = PendingIntent.getActivity(c, 0, new Intent(c, HubActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        views.setOnClickPendingIntent(R.id.title, settings);
        views.removeAllViews(R.id.rows);
        views.setViewVisibility(R.id.empty, items.isEmpty() ? View.VISIBLE : View.GONE);
        if (items.isEmpty()) {
            views.setTextViewText(R.id.empty, HubStore.enabled(c) ? Tr.t("새 알림이 없습니다") : Tr.t("눌러서 '키보드 허브'를 켜면 알림이 여기에 나옵니다"));
            views.setOnClickPendingIntent(R.id.empty, settings);
        }
        for (HubItem item : items.subList(0, Math.min(max, items.size()))) {
            RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_hub_row);
            Bitmap icon = icon(c, item.pkg);
            if (icon != null) row.setImageViewBitmap(R.id.icon, icon);
            row.setTextViewText(R.id.name, item.title.isEmpty() ? item.appLabel : item.title);
            row.setTextViewText(R.id.text, item.text.replace('\n', ' '));
            row.setTextViewText(R.id.time, DateFormat.getTimeFormat(c).format(new java.util.Date(item.when)));
            if (item.contentIntent != null) row.setOnClickPendingIntent(R.id.row, item.contentIntent);
            views.addView(R.id.rows, row);
        }
        return views;
    }

    private static Bitmap icon(Context c, String pkg) {
        try {
            Drawable d = c.getPackageManager().getApplicationIcon(pkg);
            if (d == null) return null;
            Bitmap b = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, ICON_PX, ICON_PX);
            d.draw(new Canvas(b));
            return b;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }
}
