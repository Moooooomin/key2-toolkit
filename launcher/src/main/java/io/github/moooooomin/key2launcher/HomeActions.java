package io.github.moooooomin.key2launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import io.github.moooooomin.key2.common.Tr;

/**
 * What a home screen gesture does (double tap, swipe down, swipe up). Screen off, recent apps and
 * the screenshot need an accessibility service, which the launcher deliberately does not have:
 * the KEY2 toolkit does them for it (same signing key).
 */
final class HomeActions {

    static final int NONE = 0, SCREEN_OFF = 1, NOTIFICATIONS = 2, QUICK_SETTINGS = 3, RECENTS = 4, SCREENSHOT = 5,
            DRAWER = 6, SEARCH = 7, WEATHER = 8, EDIT = 9;
    static final String[] NAMES = {Tr.t("없음"), Tr.t("화면 끄기"), Tr.t("알림 창"), Tr.t("빠른 설정"), Tr.t("최근 앱"), Tr.t("스크린샷"), Tr.t("앱 서랍"), Tr.t("앱 검색"),
            Tr.t("날씨 보기"), Tr.t("홈 편집")};
    /** Actions done by the toolkit (shown with a note in settings). */
    static boolean needsToolkit(int action) {
        return action == SCREEN_OFF || action == RECENTS || action == SCREENSHOT;
    }

    private static final String TOOLKIT = "io.github.moooooomin.key2toolkit";
    private static final String ACTION = "io.github.moooooomin.key2.action.GLOBAL";
    // AccessibilityService.GLOBAL_ACTION_* values.
    private static final int GLOBAL_RECENTS = 3, GLOBAL_LOCK_SCREEN = 8, GLOBAL_TAKE_SCREENSHOT = 9;

    private HomeActions() {
    }

    /** Asks the toolkit to run a global action; tells the user what to turn on when it can't. */
    static void viaToolkit(Activity activity, int action) {
        int global = action == SCREEN_OFF ? GLOBAL_LOCK_SCREEN : action == RECENTS ? GLOBAL_RECENTS : GLOBAL_TAKE_SCREENSHOT;
        Intent intent = new Intent(ACTION).setPackage(TOOLKIT).putExtra("global_action", global);
        activity.sendOrderedBroadcast(intent, null, new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent result) {
                if (getResultCode() != 1) {
                    boolean installed = context.getPackageManager().getLaunchIntentForPackage(TOOLKIT) != null;
                    Toast.makeText(context, installed
                            ? Tr.t("툴킷의 접근성 서비스(한/영 표시 · 키 단축키 · 텍스트 확장 중 하나)를 켜야 합니다")
                            : Tr.t("KEY2 툴킷이 있어야 하는 동작입니다"), Toast.LENGTH_LONG).show();
                }
            }
        }, null, 0, null, null);
    }
}
