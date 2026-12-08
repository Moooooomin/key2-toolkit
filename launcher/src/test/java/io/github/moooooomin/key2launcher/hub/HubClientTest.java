package io.github.moooooomin.key2launcher.hub;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import io.github.moooooomin.key2.common.hub.HubContract;

/** The launcher's side of the keyboard Hub: the toolkit's answers, opening and replying. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class HubClientTest {

    private Application app;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        FakeHubProvider.reset();
    }

    @Test
    public void withoutTheToolkitItSaysSo() {
        HubClient.Snapshot s = HubClient.load(app);
        assertEquals(HubClient.State.NO_TOOLKIT, s.state);
        assertTrue(s.entries.isEmpty());
    }

    @Test
    public void switchOffAndNoAccessAreTold() {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        FakeHubProvider.enabled = false;
        assertEquals(HubClient.State.OFF, HubClient.load(app).state);
        FakeHubProvider.enabled = true;
        FakeHubProvider.access = false;
        assertEquals(HubClient.State.NO_ACCESS, HubClient.load(app).state);
        FakeHubProvider.access = true;
        HubClient.Snapshot empty = HubClient.load(app);
        assertEquals(HubClient.State.READY, empty.state);
        assertTrue(empty.entries.isEmpty());
    }

    @Test
    public void itemsArriveInOrderWithTheirIntents() {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        PendingIntent open = PendingIntent.getActivity(app, 1, new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/1")),
                PendingIntent.FLAG_IMMUTABLE);
        PendingIntent reply = PendingIntent.getBroadcast(app, 2, new Intent("test.REPLY"), PendingIntent.FLAG_MUTABLE);
        FakeHubProvider.add(FakeHubProvider.item("k1", "com.kakao.talk", "카카오톡", "가족", "엄마: 저녁은?", 2000, open, reply,
                "key_text_reply", true, true));
        FakeHubProvider.add(FakeHubProvider.item("k2", "com.google.android.gm", "Gmail", "은행", "명세서", 1000, null, null, null,
                false, false));
        HubClient.Snapshot s = HubClient.load(app);
        assertEquals(HubClient.State.READY, s.state);
        List<HubClient.Entry> e = s.entries;
        assertEquals(2, e.size());
        assertEquals("k1", e.get(0).key);
        assertEquals("가족", e.get(0).title);
        assertEquals("엄마: 저녁은?", e.get(0).text);
        assertEquals("카카오톡", e.get(0).appLabel);
        assertEquals(2000, e.get(0).when);
        assertEquals(open, e.get(0).contentIntent);
        assertTrue(e.get(0).canReply());
        assertTrue(e.get(0).groupConversation);
        assertTrue(e.get(0).autoCancel);
        assertFalse(e.get(1).canReply());
        assertNull(e.get(1).contentIntent);
    }

    @Test
    public void parseIsCareful() {
        assertNull(HubClient.parse(null));
        assertNull(HubClient.parse(new Bundle()));
        PendingIntent reply = PendingIntent.getBroadcast(app, 3, new Intent("test.REPLY"), PendingIntent.FLAG_MUTABLE);
        HubClient.Entry noKey = HubClient.parse(FakeHubProvider.item("k", "p", "앱", "t", "x", 1, null, reply, null, false, false));
        assertNotNull(noKey);
        assertFalse(noKey.canReply());   // a reply intent without its RemoteInput key can't be used
        assertNull(noKey.replyIntent);
    }

    @Test
    public void dismissAsksTheToolkit() {
        Robolectric.setupContentProvider(FakeHubProvider.class, HubContract.AUTHORITY);
        FakeHubProvider.add(FakeHubProvider.item("k1", "p", "앱", "t", "x", 1, null, null, null, false, false));
        assertFalse(HubClient.dismiss(app, "nope"));
        assertTrue(HubClient.dismiss(app, "k1"));
        assertEquals(List.of("k1"), FakeHubProvider.dismissed);
        assertTrue(HubClient.load(app).entries.isEmpty());
    }

    @Test
    public void dismissWithoutTheToolkitIsJustFalse() {
        assertFalse(HubClient.dismiss(app, "k1"));
    }

    @Test
    public void openSendsTheContentIntent() {
        Intent target = new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/chat"));
        PendingIntent open = PendingIntent.getActivity(app, 4, target, PendingIntent.FLAG_IMMUTABLE);
        HubClient.Entry e = HubClient.parse(FakeHubProvider.item("k", "com.example", "앱", "t", "x", 1, open, null, null, false, false));
        assertNotNull(e);
        assertTrue(HubClient.open(app, e));
        Intent started = shadowOf(app).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(target.getData(), started.getData());
    }

    @Test
    public void openWithNothingToOpenIsFalse() {
        HubClient.Entry e = HubClient.parse(FakeHubProvider.item("k", "com.example.none", "앱", "t", "x", 1, null, null, null, false, false));
        assertNotNull(e);
        assertFalse(HubClient.open(app, e));
    }

    @Test
    public void replyFillsTheRemoteInputLikeTheShade() {
        PendingIntent reply = PendingIntent.getBroadcast(app, 5, new Intent("test.REPLY").setPackage(app.getPackageName()),
                PendingIntent.FLAG_MUTABLE);
        HubClient.Entry e = HubClient.parse(FakeHubProvider.item("k", "com.example", "앱", "민수", "어디야?", 1, null, reply,
                "key_text_reply", false, false));
        assertNotNull(e);
        assertTrue(HubClient.reply(app, e, "곧 도착해"));
        List<Intent> sent = shadowOf(app).getBroadcastIntents();
        assertFalse(sent.isEmpty());
        Intent last = sent.get(sent.size() - 1);
        assertEquals("test.REPLY", last.getAction());
        Bundle results = RemoteInput.getResultsFromIntent(last);
        assertNotNull(results);
        assertEquals("곧 도착해", String.valueOf(results.getCharSequence("key_text_reply")));
        assertEquals(RemoteInput.SOURCE_FREE_FORM_INPUT, RemoteInput.getResultsSource(last));
    }

    @Test
    public void foregroundRightsAreLentOnAndroid14AndLater() {
        assertNotNull(HubClient.foregroundStart());   // sdk 35
    }

    private static long at(int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month - 1, day, hour, minute);
        return c.getTimeInMillis();
    }

    @Test
    public void relativeTimes() {
        long now = at(2026, 12, 8, 15, 0);
        assertEquals("방금", HubClient.relativeTime(now - 30_000, now));
        assertEquals("방금", HubClient.relativeTime(now + 60_000, now));
        assertEquals("5분 전", HubClient.relativeTime(now - 5 * 60_000, now));
        assertEquals("3시간 전", HubClient.relativeTime(at(2026, 12, 8, 12, 0), now));
        assertEquals("어제", HubClient.relativeTime(at(2026, 12, 7, 20, 0), now));
        assertEquals("3월 2일", HubClient.relativeTime(at(2026, 3, 2, 9, 0), now));
        assertEquals("2025. 3. 2.", HubClient.relativeTime(at(2025, 3, 2, 9, 0), now));
    }
}
