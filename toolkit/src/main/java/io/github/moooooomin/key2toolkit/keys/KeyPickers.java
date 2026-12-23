package io.github.moooooomin.key2toolkit.keys;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2toolkit.touchpad.MouseBridge;
import io.github.moooooomin.key2.common.Tr;

/** Dialogs shared by the key screens: press a key, pick an action, pick an app. */
public final class KeyPickers {

    private KeyPickers() {
    }

    /**
     * Waits for one key press (not a modifier) and reports its key code, plus {@link AppKeys#SHIFT}
     * when Shift was held and {@code withShift} is true.
     */
    public static void captureKey(Activity activity, String title, String hint, boolean withShift, IntConsumer done) {
        TextView prompt = M3.textView(activity, hint, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurfaceVariant);
        prompt.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(activity);
        int pad = M3.dp(activity, 24);
        box.setPadding(pad, M3.dp(activity, 16), pad, M3.dp(activity, 8));
        box.addView(prompt, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setView(box)
                .setNegativeButton(Tr.t("취소"), null)
                .create();
        dialog.setOnKeyListener((d, keyCode, e) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK) return false;
            if (KeyEvent.isModifierKey(keyCode) || e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() > 0) return true;
            dialog.dismiss();
            done.accept(keyCode | (withShift && e.isShiftPressed() ? AppKeys.SHIFT : 0));
            return true;
        });
        dialog.show();
    }

    /** Picks one of {@code choices} (shown with {@code names}); {@code extra} adds a last item (e.g. "지우기") reported as null. */
    public static void pick(Activity activity, String title, List<String> choices, java.util.function.Function<String, String> names,
                     String current, String extra, Consumer<String> done) {
        List<String> labels = new ArrayList<>();
        int checked = -1;
        for (int i = 0; i < choices.size(); i++) {
            String c = choices.get(i);
            String label = names.apply(c);
            if (AppKeys.needsShizuku(c) && !MouseBridge.permitted()) label += Tr.t("  (Shizuku 필요)");
            labels.add(label);
            if (c.equals(current)) checked = i;
        }
        if (extra != null) labels.add(extra);
        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(activity).setTitle(title)
                .setSingleChoiceItems(labels.toArray(new CharSequence[0]), checked, (d, which) -> {
                    d.dismiss();
                    done.accept(which < choices.size() ? choices.get(which) : null);
                })
                .setNegativeButton(Tr.t("취소"), null);
        b.show();
    }

    /** Picks an installed app with a launcher icon; type to filter. */
    public static void pickApp(Activity activity, Consumer<String> done) {
        PackageManager pm = activity.getPackageManager();
        List<ResolveInfo> found = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        List<AppChoice> apps = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ResolveInfo r : found) {
            String pkg = r.activityInfo.packageName;
            if (!seen.add(pkg) || pkg.equals(activity.getPackageName())) continue;
            apps.add(new AppChoice(pkg, r.loadLabel(pm).toString()));
        }
        Collator collator = Collator.getInstance();
        apps.sort((a, b) -> collator.compare(a.label, b.label));
        ListView list = new ListView(activity);
        ArrayAdapter<AppChoice> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1, apps);
        list.setAdapter(adapter);
        list.setTextFilterEnabled(true);   // typing on the keyboard filters the list
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(Tr.t("앱 고르기 (글자를 쳐서 찾기)"))
                .setView(list)
                .setNegativeButton(Tr.t("취소"), null)
                .create();
        list.setOnItemClickListener((parent, view, position, id) -> {
            dialog.dismiss();
            done.accept(((AppChoice) parent.getItemAtPosition(position)).pkg);
        });
        dialog.show();
    }

    /** The app's name, or the package name when it is gone. */
    public static String appLabel(Activity activity, String pkg) {
        try {
            PackageManager pm = activity.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static final class AppChoice {
        final String pkg, label;

        AppChoice(String pkg, String label) {
            this.pkg = pkg;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
