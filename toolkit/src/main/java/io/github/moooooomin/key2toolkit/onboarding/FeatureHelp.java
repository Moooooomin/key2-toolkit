package io.github.moooooomin.key2toolkit.onboarding;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.SettingsScreen;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;

/**
 * What every feature screen starts with: the feature's animation on the KEY2 drawing, and while its
 * accessibility service is off, the way to turn it on drawn step by step (Settings → Accessibility →
 * the service → Use → Allow), with Android's "restricted setting" first when it applies.
 */
public final class FeatureHelp {

    private FeatureHelp() {
    }

    /** The feature's animation, with its caption beside the phone, as the first thing on the screen. */
    public static DemoView demo(SettingsScreen screen, int... scenes) {
        DemoView demo = new DemoView(screen.root.getContext(), scenes, true);
        screen.group(null).custom(demo);
        return demo;
    }

    /**
     * Adds to {@code group} how to turn on {@code service} (named {@code label}, as Settings lists
     * it), unless it is on already and {@code always} is false.
     */
    public static void accessibilityGuide(Activity activity, SettingsScreen.Group group,
                                          Class<? extends AccessibilityService> service, String label, boolean always) {
        boolean on = ToolkitPrefs.serviceEnabled(activity, service);
        if (on && !always) return;
        boolean restricted = !on && ToolkitPrefs.restrictedByAndroid(activity);
        if (restricted) {
            group.actionRow(R.drawable.ic_m3_error, Tr.t("먼저 '제한된 설정' 허용"),
                    Tr.t("앱 정보 → 오른쪽 위 ⋮ → '제한된 설정 허용' · 스토어 밖에서 설치한 앱이라 Android가 막아 두었습니다"),
                    v -> openAppInfo(activity));
        }
        DemoView how = new DemoView(activity, restricted ? new int[] {DemoView.RESTRICTED, DemoView.ACCESSIBILITY}
                : new int[] {DemoView.ACCESSIBILITY}, true);
        how.setServiceLabel(label);
        group.custom(how);
    }

    /** Scenes for a tutorial page: the feature's, then (while it is off) how to turn its service on. */
    public static int[] withGuide(Activity activity, int[] scenes, Class<? extends AccessibilityService> service) {
        if (service == null || ToolkitPrefs.serviceEnabled(activity, service)) return scenes;
        boolean restricted = ToolkitPrefs.restrictedByAndroid(activity);
        int[] out = java.util.Arrays.copyOf(scenes, scenes.length + (restricted ? 2 : 1));
        if (restricted) out[scenes.length] = DemoView.RESTRICTED;
        out[out.length - 1] = DemoView.ACCESSIBILITY;
        return out;
    }

    public static void openAppInfo(Activity activity) {
        activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", activity.getPackageName(), null)));
    }
}
