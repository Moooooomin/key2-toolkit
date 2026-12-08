package io.github.moooooomin.key2launcher;

import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Process;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.card.MaterialCardView;

import io.github.moooooomin.key2.common.ui.M3;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import io.github.moooooomin.key2.common.Tr;

/** Bottom sheet listing widgets by app, with the launcher's own clock &amp; weather block first. */
final class WidgetPicker {

    interface Listener {
        void onPickClock();
        void onPickWidget(AppWidgetProviderInfo info);
    }

    interface SpanSource {
        int[] spanFor(AppWidgetProviderInfo info);
    }

    private WidgetPicker() {
    }

    static void show(Context context, boolean clockAvailable, int columns, SpanSource spans, Listener listener) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        PackageManager pm = context.getPackageManager();
        List<Object> rows = new ArrayList<>();   // String = header, AppWidgetProviderInfo = widget, Boolean = clock
        if (clockAvailable) {
            rows.add(Tr.t("KEY2 런처"));
            rows.add(Boolean.TRUE);
        }
        List<AppWidgetProviderInfo> all = new ArrayList<>(AppWidgetManager.getInstance(context)
                .getInstalledProvidersForProfile(Process.myUserHandle()));
        Collator collator = Collator.getInstance(Locale.KOREAN);
        all.sort((a, b) -> {
            int c = collator.compare(appLabel(pm, a), appLabel(pm, b));
            return c != 0 ? c : collator.compare(a.loadLabel(pm), b.loadLabel(pm));
        });
        String lastApp = null;
        for (AppWidgetProviderInfo info : all) {
            String app = appLabel(pm, info);
            if (!app.equals(lastApp)) {
                rows.add(app);
                lastApp = app;
            }
            rows.add(info);
        }

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView title = M3.textView(context, Tr.t("위젯"), R.attr.textAppearanceTitleLarge, R.attr.colorOnSurface);
        title.setPadding(M3.dp(context, 24), M3.dp(context, 8), 0, M3.dp(context, 4));
        box.addView(title);
        TextView hint = M3.textView(context, Tr.t("누르면 지금 페이지의 빈 곳에 놓입니다. 놓은 뒤 길게 눌러 옮길 수 있습니다."),
                R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
        hint.setPadding(M3.dp(context, 24), 0, M3.dp(context, 24), M3.dp(context, 8));
        box.addView(hint);
        RecyclerView list = new RecyclerView(context);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setPadding(M3.dp(context, 12), 0, M3.dp(context, 12), M3.dp(context, 24));
        list.setClipToPadding(false);
        int density = context.getResources().getDisplayMetrics().densityDpi;
        list.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override public int getItemCount() { return rows.size(); }
            @Override public int getItemViewType(int position) { return rows.get(position) instanceof String ? 0 : 1; }

            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                if (type == 0) {
                    TextView h = M3.textView(context, "", R.attr.textAppearanceLabelLarge, R.attr.colorPrimary);
                    h.setPadding(M3.dp(context, 12), M3.dp(context, 16), 0, M3.dp(context, 6));
                    h.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    return new RecyclerView.ViewHolder(h) { };
                }
                MaterialCardView card = new MaterialCardView(context);
                card.setCardElevation(0);
                card.setStrokeWidth(0);
                card.setRadius(M3.dp(context, 16));
                card.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainerHigh));
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = M3.dp(context, 6);
                card.setLayoutParams(lp);
                LinearLayout row = new LinearLayout(context);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(M3.dp(context, 12), M3.dp(context, 10), M3.dp(context, 16), M3.dp(context, 10));
                ImageView preview = new ImageView(context);
                preview.setAdjustViewBounds(true);
                preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
                row.addView(preview, new LinearLayout.LayoutParams(M3.dp(context, 96), M3.dp(context, 64)));
                LinearLayout texts = new LinearLayout(context);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(M3.dp(context, 14), 0, 0, 0);
                texts.addView(M3.textView(context, "", R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface));
                texts.addView(M3.textView(context, "", R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant));
                row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(row);
                return new RecyclerView.ViewHolder(card) { };
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                Object row = rows.get(position);
                if (row instanceof String) {
                    ((TextView) holder.itemView).setText((String) row);
                    return;
                }
                LinearLayout line = (LinearLayout) ((MaterialCardView) holder.itemView).getChildAt(0);
                ImageView preview = (ImageView) line.getChildAt(0);
                LinearLayout texts = (LinearLayout) line.getChildAt(1);
                TextView name = (TextView) texts.getChildAt(0), size = (TextView) texts.getChildAt(1);
                if (row instanceof Boolean) {
                    preview.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny);
                    name.setText(Tr.t("시계 · 날씨"));
                    size.setText(columns + Tr.t(" × 2 · 홈 화면 위쪽의 그 시계"));
                    holder.itemView.setOnClickListener(v -> {
                        sheet.dismiss();
                        listener.onPickClock();
                    });
                    return;
                }
                AppWidgetProviderInfo info = (AppWidgetProviderInfo) row;
                Drawable img = info.loadPreviewImage(context, density);
                preview.setImageDrawable(img != null ? img : info.loadIcon(context, density));
                name.setText(info.loadLabel(pm));
                int[] span = spans.spanFor(info);
                size.setText(span[0] + " × " + span[1]);
                holder.itemView.setOnClickListener(v -> {
                    sheet.dismiss();
                    listener.onPickWidget(info);
                });
            }
        });
        box.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sheet.setContentView(box);
        sheet.getBehavior().setPeekHeight(context.getResources().getDisplayMetrics().heightPixels * 2 / 3);
        sheet.show();
    }

    /**
     * One app's widgets, each shown as it looks (its own preview layout on Android 12+, else its
     * preview image), for choosing the popup widget. Shown bigger than in the main picker.
     */
    static void chooseFor(Context context, String app, List<AppWidgetProviderInfo> widgets, int columns, SpanSource spans,
                          Consumer<AppWidgetProviderInfo> pick) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        PackageManager pm = context.getPackageManager();
        int density = context.getResources().getDisplayMetrics().densityDpi;
        int sheetWidth = context.getResources().getDisplayMetrics().widthPixels - M3.dp(context, 24 + 24);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(M3.dp(context, 12), 0, M3.dp(context, 12), M3.dp(context, 24));
        TextView title = M3.textView(context, app + Tr.t(" · 위로 쓸면 띄울 위젯"), R.attr.textAppearanceTitleLarge, R.attr.colorOnSurface);
        title.setPadding(M3.dp(context, 12), M3.dp(context, 8), 0, M3.dp(context, 4));
        box.addView(title);
        TextView hint = M3.textView(context, Tr.t("고르면 다음부터 바로 뜹니다. 팝업의 '다른 위젯'으로 언제든 바꿀 수 있습니다."),
                R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
        hint.setPadding(M3.dp(context, 12), 0, M3.dp(context, 12), M3.dp(context, 8));
        box.addView(hint);
        for (AppWidgetProviderInfo info : widgets) {
            int[] span = spans.spanFor(info);
            MaterialCardView card = new MaterialCardView(context);
            card.setCardElevation(0);
            card.setStrokeWidth(0);
            card.setRadius(M3.dp(context, 20));
            card.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainerHigh));
            LinearLayout inner = new LinearLayout(context);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(M3.dp(context, 12), M3.dp(context, 12), M3.dp(context, 12), M3.dp(context, 12));
            // The preview at about its real size: span columns wide, span rows high.
            int w = Math.min(sheetWidth, Math.round(sheetWidth * Math.min(span[0], columns) / (float) columns));
            int h = Math.max(M3.dp(context, 90), Math.min(M3.dp(context, 240), span[1] * M3.dp(context, 84)));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(w, h);
            plp.gravity = Gravity.CENTER_HORIZONTAL;
            inner.addView(preview(context, info, density), plp);
            TextView name = M3.textView(context, info.loadLabel(pm), R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
            name.setPadding(M3.dp(context, 4), M3.dp(context, 10), 0, 0);
            inner.addView(name);
            inner.addView(M3.textView(context, span[0] + " × " + span[1], R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant));
            card.addView(inner);
            card.setOnClickListener(v -> {
                sheet.dismiss();
                pick.accept(info);
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = M3.dp(context, 8);
            box.addView(card, clp);
        }
        ScrollView scroll = new ScrollView(context);
        scroll.addView(box);
        sheet.setContentView(scroll);
        sheet.getBehavior().setPeekHeight(context.getResources().getDisplayMetrics().heightPixels * 3 / 4);
        sheet.show();
    }

    /** What a widget looks like, without adding it: its preview layout (Android 12+) or preview image. Takes no touches. */
    static View preview(Context context, AppWidgetProviderInfo info, int density) {
        FrameLayout frame = new FrameLayout(context) {
            @Override
            public boolean onInterceptTouchEvent(MotionEvent ev) {
                return true;   // a preview, not a working widget: the card takes the tap
            }
        };
        View content = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.previewLayout != 0) {
            try {
                AppWidgetHostView host = new AppWidgetHostView(context);
                host.setAppWidget(View.NO_ID, info);
                host.updateAppWidget(new RemoteViews(info.provider.getPackageName(), info.previewLayout));
                content = host;
            } catch (RuntimeException e) {
                content = null;   // fall back to the image
            }
        }
        if (content == null) {
            ImageView image = new ImageView(context);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Drawable img = info.loadPreviewImage(context, density);
            image.setImageDrawable(img != null ? img : info.loadIcon(context, density));
            content = image;
        }
        frame.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return frame;
    }

    private static String appLabel(PackageManager pm, AppWidgetProviderInfo info) {
        try {
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(info.provider.getPackageName(), 0)));
        } catch (PackageManager.NameNotFoundException e) {
            return info.provider.getPackageName();
        }
    }
}
