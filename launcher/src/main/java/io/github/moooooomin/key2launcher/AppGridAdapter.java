package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Icon + label cells for the home grid and the app drawer. */
public final class AppGridAdapter extends BaseAdapter {

    private final Context context;
    private final AppRepository repository;
    private final int iconPx;
    private List<AppRepository.App> items = new ArrayList<>();

    public AppGridAdapter(Context context, AppRepository repository) {
        this.context = context;
        this.repository = repository;
        this.iconPx = Math.round(48 * context.getResources().getDisplayMetrics().density);
    }

    public void setItems(List<AppRepository.App> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return items.size(); }
    @Override public AppRepository.App getItem(int position) { return items.get(position); }
    @Override public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        LinearLayout cell = (LinearLayout) convertView;
        if (cell == null) {
            cell = new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            int pad = dp(6);
            cell.setPadding(0, pad, 0, pad);
            ImageView icon = new ImageView(context);
            icon.setLayoutParams(new LinearLayout.LayoutParams(iconPx, iconPx));
            cell.addView(icon);
            TextView label = new TextView(context);
            label.setTextColor(Color.WHITE);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            label.setTypeface(Typeface.DEFAULT);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            label.setShadowLayer(dp(3), 0, dp(1), 0xCC000000);
            label.setPadding(dp(2), dp(4), dp(2), 0);
            cell.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        AppRepository.App app = items.get(position);
        ((ImageView) cell.getChildAt(0)).setImageDrawable(repository.icon(app));
        ((TextView) cell.getChildAt(1)).setText(app.label);
        cell.setContentDescription(app.label);
        return cell;
    }

    private int dp(int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
