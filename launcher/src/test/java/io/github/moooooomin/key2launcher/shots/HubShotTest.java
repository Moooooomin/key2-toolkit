package io.github.moooooomin.key2launcher.shots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;

import io.github.moooooomin.key2.common.hub.HubContract;
import io.github.moooooomin.key2launcher.AppDrawerView;
import io.github.moooooomin.key2launcher.LauncherActivity;
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2launcher.hub.FakeHubProvider;

/**
 * The productivity tab's notification Hub ("알림"), driven like on the phone: keys go through
 * LauncherActivity.dispatchKeyEvent. Renders build/shots/hub_*.png.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class HubShotTest {

    private static final int TAB_HUB = 3;
    private Application app;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        LauncherPrefs.get(app).edit().putBoolean(LauncherPrefs.ONBOARDING_DONE, true).putBoolean(LauncherPrefs.SETUP_DONE, true)
                .putBoolean(LauncherPrefs.WEATHER_ENABLED, false)
                .putInt(LauncherPrefs.NEWS_SEEN, io.github.moooooomin.key2launcher.onboarding.OnboardingActivity.NEWS).apply();
        app.getSharedPreferences("productivity", Context.MODE_PRIVATE).edit().putInt("tab", TAB_HUB).apply();
        FakeHubProvider.reset();
    }

    private static GradientDrawable circle(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        d.setSize(96, 96);
        return d;
    }

    private void fillHub() {
        String[][] apps = {{"com.kakao.talk", "카카오톡"}, {"com.google.android.apps.messaging", "메시지"},
                {"com.google.android.gm", "Gmail"}, {"com.google.android.calendar", "캘린더"}, {"com.coupang.mobile", "쿠팡"}};
        int[] colors = {0xFFFEE500, 0xFF1A73E8, 0xFFEA4335, 0xFF34A853, 0xFF6A1B9A};
        for (int i = 0; i < apps.length; i++) shadowOf(app.getPackageManager()).setApplicationIcon(apps[i][0], circle(colors[i]));
        long now = System.currentTimeMillis();
        PendingIntent reply = PendingIntent.getBroadcast(app, 100, new Intent("test.REPLY").setPackage(app.getPackageName()),
                PendingIntent.FLAG_MUTABLE);
        FakeHubProvider.add(FakeHubProvider.item("k0", apps[0][0], apps[0][1], "가족", "엄마: 저녁 먹고 들어오니? 김치찌개 끓여 놨어",
                now - 2 * 60_000, open(0), reply, "key_text_reply", true, true));
        FakeHubProvider.add(FakeHubProvider.item("k1", apps[1][0], apps[1][1], "민수", "내일 몇 시에 볼까? 나는 7시 이후면 다 괜찮아",
                now - 15 * 60_000, open(1), reply, "key_text_reply", false, true));
        FakeHubProvider.add(FakeHubProvider.item("k2", apps[2][0], apps[2][1], "하나카드",
                "12월 카드 이용대금 명세서가 도착했습니다. 이번 달 결제 예정 금액과 이용 내역을 확인해 보세요. 결제일은 15일입니다.",
                now - 50 * 60_000, open(2), null, null, false, true));
        FakeHubProvider.add(FakeHubProvider.item("k3", apps[3][0], apps[3][1], "팀 회의", "오후 3:00~4:00 · 3층 회의실",
                now - 3 * 3_600_000L, open(3), null, null, false, false));
        FakeHubProvider.add(FakeHubProvider.item("k4", apps[4][0], apps[4][1], "배송 완료", "주문하신 상품이 문 앞에 도착했습니다.",
                now - 26 * 3_600_000L, open(4), null, null, false, true));
    }

    private PendingIntent open(int i) {
        return PendingIntent.getActivity(app, i, new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/" + i)),
                PendingIntent.FLAG_IMMUTABLE);
    }

    private static void call(Object target, String method) throws Exception {
        for (Method m : target.getClass().getDeclaredMethods()) {
            if (m.getName().equals(method) && m.getParameterCount() == 0) {
                m.setAccessible(true);
                m.invoke(target);
                return;
            }
        }
        throw new NoSuchMethodException(method);
    }

    /** The Hub loads on a background thread and posts back to the main thread. */
    private static void waitUntil(String what, BooleanSupplier done) throws InterruptedException {
        long end = System.currentTimeMillis() + 8000;
        while (!done.getAsBoolean()) {
            if (System.currentTimeMillis() > end) throw new AssertionError("timed out waiting for " + what);
            shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(15);
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));   // the panel slides in
    }

    private static boolean hasText(View root, String part) {
        for (TextView t : Shots.find(root, TextView.class)) {
            if (t.getText() != null && t.getText().toString().contains(part) && t.isShown()) return true;
        }
        return false;
    }

    private static View row(View root, String appLabel) {
        List<View> found = Shots.byDescription(root, appLabel + ", ");
        assertFalse("no row for " + appLabel, found.isEmpty());
        return found.get(0);
    }

    private static int rowCount(View root) {
        int n = 0;
        for (String label : new String[] {"카카오톡, ", "메시지, ", "Gmail, ", "캘린더, ", "쿠팡, "}) n += Shots.byDescription(root, label).size();
        return n;
    }

    private static void press(LauncherActivity activity, int keyCode) {
        activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        shadowOf(Looper.getMainLooper()).idle();
    }

    private LauncherActivity openPanel() throws Exception {
        LauncherActivity activity = Robolectric.buildActivity(LauncherActivity.class).setup().get();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(800));
        call(activity, "openProductivity");
        return activity;
    }

    @Test
    public void keyboardHub() throws Exception {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        fillHub();
        LauncherActivity activity = openPanel();
        View decor = activity.getWindow().getDecorView();
        waitUntil("the Hub rows", () -> rowCount(decor) == 5);
        assertTrue(hasText(decor, "J/K 이동"));
        assertTrue(row(decor, "카카오톡").isSelected());
        Shots.save(Shots.overWallpaper(decor), "hub_list.png");

        // J moves down; a letter the Hub doesn't use does nothing (no app search behind the panel).
        press(activity, KeyEvent.KEYCODE_J);
        assertTrue(row(decor, "메시지").isSelected());
        assertFalse(row(decor, "카카오톡").isSelected());
        press(activity, KeyEvent.KEYCODE_X);
        AppDrawerView drawer = Shots.find(decor, AppDrawerView.class).get(0);
        assertFalse(drawer.isOpen());
        press(activity, KeyEvent.KEYCODE_J);
        press(activity, KeyEvent.KEYCODE_K);
        assertTrue(row(decor, "메시지").isSelected());

        // R: a reply field under the row; Esc closes it, R again opens it.
        press(activity, KeyEvent.KEYCODE_R);
        assertEquals(1, Shots.find(decor, TextInputLayout.class).size());
        press(activity, KeyEvent.KEYCODE_ESCAPE);
        assertEquals(0, Shots.find(decor, TextInputLayout.class).size());
        press(activity, KeyEvent.KEYCODE_R);
        List<TextInputLayout> boxes = Shots.find(decor, TextInputLayout.class);
        assertEquals(1, boxes.size());
        EditText input = boxes.get(0).getEditText();
        assertNotNull(input);
        assertTrue(input.hasFocus());
        input.setText("7시 반에 역 앞에서 보자");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));
        Shots.save(Shots.overWallpaper(decor), "hub_reply.png");

        // Enter in the field sends through the notification's reply action.
        press(activity, KeyEvent.KEYCODE_ENTER);
        List<Intent> sent = shadowOf(app).getBroadcastIntents();
        assertFalse("nothing sent", sent.isEmpty());
        Bundle results = RemoteInput.getResultsFromIntent(sent.get(sent.size() - 1));
        assertNotNull(results);
        assertEquals("7시 반에 역 앞에서 보자", String.valueOf(results.getCharSequence("key_text_reply")));
        assertEquals(0, Shots.find(decor, TextInputLayout.class).size());
        assertTrue(row(decor, "메시지").isSelected());   // Enter's key-up didn't open anything
        assertTrue(shadowOf(app).getNextStartedActivity() == null);

        // Enter opens the selected one.
        press(activity, KeyEvent.KEYCODE_ENTER);
        Intent started = shadowOf(app).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(Uri.parse("https://example.com/1"), started.getData());

        // D clears it through the toolkit; the next one takes its place.
        press(activity, KeyEvent.KEYCODE_D);
        waitUntil("the row to go", () -> rowCount(decor) == 4);
        assertEquals(List.of("k1"), FakeHubProvider.dismissed);
        assertTrue(row(decor, "Gmail").isSelected());
        Shots.save(Shots.overWallpaper(decor), "hub_after_dismiss.png");

        // Back closes the panel as before.
        activity.getOnBackPressedDispatcher().onBackPressed();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        assertEquals(0, rowCount(decor));
    }

    @Test
    public void backClosesTheReplyFieldFirst() throws Exception {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        fillHub();
        LauncherActivity activity = openPanel();
        View decor = activity.getWindow().getDecorView();
        waitUntil("the Hub rows", () -> rowCount(decor) == 5);
        press(activity, KeyEvent.KEYCODE_R);
        assertEquals(1, Shots.find(decor, TextInputLayout.class).size());
        activity.getOnBackPressedDispatcher().onBackPressed();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(0, Shots.find(decor, TextInputLayout.class).size());
        assertEquals(5, rowCount(decor));   // the panel is still open
    }

    @Test
    @Config(qualifiers = "+night")
    public void darkTheme() throws Exception {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        fillHub();
        LauncherActivity activity = openPanel();
        View decor = activity.getWindow().getDecorView();
        waitUntil("the Hub rows", () -> rowCount(decor) == 5);
        press(activity, KeyEvent.KEYCODE_J);
        press(activity, KeyEvent.KEYCODE_J);
        Shots.save(Shots.overWallpaper(decor), "hub_list_dark.png");
    }

    @Test
    public void switchedOffInTheToolkit() throws Exception {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        FakeHubProvider.enabled = false;
        LauncherActivity activity = openPanel();
        View decor = activity.getWindow().getDecorView();
        waitUntil("the 'turn it on' note", () -> hasText(decor, "툴킷에서 '키보드 허브'를 켜 주세요"));
        assertTrue(hasText(decor, "툴킷 열기"));
        assertFalse(hasText(decor, "J/K 이동"));
        Shots.save(Shots.overWallpaper(decor), "hub_off.png");

        // Turned on in the toolkit: the provider tells observers, and the list appears by itself.
        fillHub();
        FakeHubProvider.enabled = true;
        app.getContentResolver().notifyChange(HubContract.URI, null);
        waitUntil("the Hub rows", () -> rowCount(decor) == 5);
    }

    @Test
    public void withoutTheToolkit() throws Exception {
        LauncherActivity activity = openPanel();
        View decor = activity.getWindow().getDecorView();
        waitUntil("the 'install' note", () -> hasText(decor, "툴킷을 설치한 뒤"));
        assertTrue(hasText(decor, "툴킷 받기"));
        Shots.save(Shots.overWallpaper(decor), "hub_no_toolkit.png");
        press(activity, KeyEvent.KEYCODE_J);   // nothing to move, no crash
    }
}
