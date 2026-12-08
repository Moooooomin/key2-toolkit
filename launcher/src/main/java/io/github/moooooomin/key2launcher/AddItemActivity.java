package io.github.moooooomin.key2launcher;

import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/**
 * Other apps' "홈 화면에 추가" (a Chrome site, a contact, a widget…): Android asks the default home
 * app to confirm. Shows what will be added, and puts it in the first free spot.
 */
public class AddItemActivity extends AppCompatActivity {

    private LauncherApps.PinItemRequest request;
    private AppWidgetHost host;
    private int widgetId = -1;
    private AppWidgetProviderInfo widgetInfo;
    private ActivityResultLauncher<Intent> bind;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bind = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) acceptWidget(); else cancelWidget();
        });
        request = getSystemService(LauncherApps.class).getPinItemRequest(getIntent());
        if (request == null || !request.isValid()) {
            finish();
            return;
        }
        if (request.getRequestType() == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) {
            confirmShortcut(request.getShortcutInfo());
        } else if (request.getRequestType() == LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET) {
            confirmWidget(request.getAppWidgetProviderInfo(this));
        } else {
            finish();
        }
    }

    private void confirmShortcut(ShortcutInfo s) {
        if (s == null) {
            finish();
            return;
        }
        DeepShortcuts deep = new DeepShortcuts(this);
        CharSequence label = s.getShortLabel() != null ? s.getShortLabel() : s.getLongLabel();
        LinearLayout box = row(deep.icon(s), label == null ? "" : label.toString(), appName(s.getPackage()));
        new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("홈 화면에 추가"))
                .setView(box)
                .setPositiveButton(Tr.t("추가"), (d, w) -> {
                    if (request.accept()) {
                        place(HomeStore.shortcut(s.getPackage(), s.getId()), 1, 1);
                    }
                    finish();
                })
                .setNegativeButton(Tr.t("취소"), (d, w) -> finish())
                .setOnCancelListener(d -> finish())
                .show();
    }

    private void confirmWidget(AppWidgetProviderInfo info) {
        if (info == null) {
            finish();
            return;
        }
        widgetInfo = info;
        int density = getResources().getDisplayMetrics().densityDpi;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(M3.dp(this, 24), M3.dp(this, 8), M3.dp(this, 24), 0);
        box.addView(WidgetPicker.preview(this, info, density),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(this, 150)));
        TextView name = M3.textView(this, info.loadLabel(getPackageManager()) + " · " + appName(info.provider.getPackageName()),
                R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
        name.setPadding(0, M3.dp(this, 12), 0, 0);
        box.addView(name);
        new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("홈 화면에 위젯 추가"))
                .setView(box)
                .setPositiveButton(Tr.t("추가"), (d, w) -> addWidget())
                .setNegativeButton(Tr.t("취소"), (d, w) -> finish())
                .setOnCancelListener(d -> finish())
                .show();
    }

    private void addWidget() {
        host = new AppWidgetHost(getApplicationContext(), KeyWidgetHost.HOST_ID);
        widgetId = host.allocateAppWidgetId();
        if (AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(widgetId, widgetInfo.getProfile(), widgetInfo.provider, null)) {
            acceptWidget();
        } else {
            bind.launch(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, widgetInfo.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, widgetInfo.getProfile()));
        }
    }

    private void acceptWidget() {
        Bundle extras = new Bundle();
        extras.putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        if (request.accept(extras)) {
            int cols = LauncherPrefs.gridColumns(this);
            int sx, sy;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && widgetInfo.targetCellWidth > 0) {
                sx = widgetInfo.targetCellWidth;
                sy = widgetInfo.targetCellHeight;
            } else {
                float cellDp = getResources().getConfiguration().screenWidthDp / (float) cols;
                float density = getResources().getDisplayMetrics().density;
                sx = (int) Math.ceil(widgetInfo.minWidth / density / cellDp);
                sy = (int) Math.ceil(widgetInfo.minHeight / density / 84f);
            }
            sx = Math.max(1, Math.min(cols, sx));
            sy = Math.max(1, Math.min(4, sy));
            place(HomeStore.widget(widgetId, sx, sy), sx, sy);
        } else {
            cancelWidget();
            return;
        }
        finish();
    }

    private void cancelWidget() {
        if (host != null && widgetId >= 0) host.deleteAppWidgetId(widgetId);
        finish();
    }

    private void place(String item, int spanX, int spanY) {
        HomeStore store = new HomeStore(this);
        int[] at = store.placeAnywhere(item, spanX, spanY, store.lastRows(), LauncherPrefs.gridColumns(this),
                Math.min(LauncherPrefs.defaultPage(this), store.pageCount() - 1));
        Toast.makeText(this, Tr.t("홈 화면 ") + (at[0] + 1) + Tr.t("페이지에 추가했습니다"), Toast.LENGTH_SHORT).show();
    }

    private LinearLayout row(android.graphics.drawable.Drawable icon, String title, String subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(M3.dp(this, 24), M3.dp(this, 8), M3.dp(this, 24), 0);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(icon);
        box.addView(iv, new LinearLayout.LayoutParams(M3.dp(this, 48), M3.dp(this, 48)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(M3.dp(this, 16), 0, 0, 0);
        texts.addView(M3.textView(this, title, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface));
        texts.addView(M3.textView(this, subtitle, R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant));
        box.addView(texts);
        return box;
    }

    private String appName(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }
}
