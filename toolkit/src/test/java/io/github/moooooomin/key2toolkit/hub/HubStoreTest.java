package io.github.moooooomin.key2toolkit.hub;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Person;
import android.app.RemoteInput;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Looper;
import android.os.Parcel;
import android.os.Process;
import android.service.notification.StatusBarNotification;

import androidx.core.os.BundleCompat;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2.common.hub.HubContract;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;

/** What the keyboard Hub reads from notifications, and what the launcher gets through the provider. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class HubStoreTest {

    private Application app;
    private final List<String> cancelled = new ArrayList<>();
    private int requeries;
    private final HubStore.Source source = new HubStore.Source() {
        @Override
        public void requery() {
            requeries++;
        }

        @Override
        public void cancel(String key) {
            cancelled.add(key);
        }
    };

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        HubStore.reset();
    }

    @After
    public void tearDown() {
        HubStore.reset();
    }

    private Notification.Builder builder() {
        return new Notification.Builder(app, "test").setSmallIcon(android.R.drawable.stat_notify_chat);
    }

    @SuppressWarnings("deprecation") // the public constructor (the newer one is hidden)
    private static StatusBarNotification sbn(String pkg, int id, Notification n, long postTime) {
        return new StatusBarNotification(pkg, pkg, id, null, 10_123, 0, 0, n, Process.myUserHandle(), postTime);
    }

    private HubItem only(Notification n) {
        HubItem item = HubStore.extract(app, sbn("com.example.chat", 1, n, 100_000));
        assertNotNull(item);
        return item;
    }

    private static Person person(String name) {
        return new Person.Builder().setName(name).build();
    }

    // ----- extraction -----

    @Test
    public void groupChatShowsConversationTitleAndLastMessageWithSender() {
        Notification.MessagingStyle style = new Notification.MessagingStyle(person("Me"))
                .setConversationTitle("가족")
                .setGroupConversation(true)
                .addMessage("저녁 먹었어?", 10_000, person("엄마"))
                .addMessage("곧 갈게", 20_000, person("민수"));
        HubItem item = only(builder().setContentTitle("민수").setContentText("곧 갈게").setStyle(style).build());
        assertEquals("가족", item.title);
        assertEquals("민수: 곧 갈게", item.text);
        assertTrue(item.groupConversation);
        assertEquals(20_000, item.when);
        assertEquals("com.example.chat", item.pkg);
    }

    @Test
    public void oneToOneChatNamesOnlyTheUserAsSender() {
        Notification.MessagingStyle theirs = new Notification.MessagingStyle(person("Me"))
                .addMessage("내일 봐", 10_000, person("민수"));
        HubItem item = only(builder().setContentTitle("민수").setStyle(theirs).build());
        assertEquals("민수", item.title);
        assertEquals("내일 봐", item.text);
        assertFalse(item.groupConversation);

        Notification.MessagingStyle mine = new Notification.MessagingStyle(person("Me"))
                .addMessage("내일 봐", 10_000, person("민수"))
                .addMessage("응 알겠어", 11_000, (Person) null);
        HubItem reply = only(builder().setContentTitle("민수").setStyle(mine).build());
        assertEquals("나: 응 알겠어", reply.text);
    }

    @Test
    public void messagingWithoutAnyTitleUsesTheSender() {
        Notification.MessagingStyle style = new Notification.MessagingStyle(person("Me"))
                .addMessage("도착했어", 10_000, person("지영"));
        HubItem item = only(builder().setStyle(style).build());
        assertEquals("지영", item.title);
        assertEquals("도착했어", item.text);
    }

    @Test
    public void bigTextWinsOverTheShortText() {
        String big = "내일 회의는 10시에 3층 회의실에서 합니다. 자료는 오늘 저녁에 메일로 보내 드릴게요.";
        HubItem item = only(builder().setContentTitle("김 부장").setContentText("내일 회의는 10시에…")
                .setStyle(new Notification.BigTextStyle().bigText(big)).build());
        assertEquals("김 부장", item.title);
        assertEquals(big, item.text);
    }

    @Test
    public void plainNotificationAndItsTime() {
        HubItem item = only(builder().setContentTitle("택배").setContentText("오늘 도착 예정입니다").setWhen(90_000).build());
        assertEquals("택배", item.title);
        assertEquals("오늘 도착 예정입니다", item.text);
        assertEquals(90_000, item.when);
        assertFalse(item.canReply());
        assertFalse(item.groupConversation);

        // A reminder's time is the event's (in the future): the post time is used instead.
        HubItem reminder = only(builder().setContentTitle("회의").setContentText("10분 후").setWhen(100_000 + 600_000).build());
        assertEquals(100_000, reminder.when);
    }

    @Test
    public void inboxLinesWhenThereIsNoText() {
        HubItem item = only(builder().setContentTitle("메일 2통")
                .setStyle(new Notification.InboxStyle().addLine("은행  거래 내역").addLine("동창회  모임 안내")).build());
        assertEquals("은행  거래 내역\n동창회  모임 안내", item.text);
    }

    @Test
    public void nothingToShowIsLeftOut() {
        assertNull(HubStore.extract(app, sbn("com.example.chat", 1, builder().build(), 1000)));
    }

    @Test
    public void longTextIsClipped() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 300; i++) b.append("가나다라마바사 ");
        HubItem item = only(builder().setContentTitle("긴 글").setContentText(b.toString()).build());
        assertEquals(1000, item.text.length());
        assertTrue(item.text.endsWith("…"));
    }

    @Test
    public void freeFormReplyActionIsFound() {
        PendingIntent replyIntent = PendingIntent.getBroadcast(app, 1, new Intent("test.REPLY"), PendingIntent.FLAG_MUTABLE);
        PendingIntent readIntent = PendingIntent.getBroadcast(app, 2, new Intent("test.READ"), PendingIntent.FLAG_IMMUTABLE);
        Icon icon = Icon.createWithResource(app, android.R.drawable.ic_menu_send);
        Notification.Action read = new Notification.Action.Builder(icon, "읽음", readIntent).build();
        Notification.Action reply = new Notification.Action.Builder(icon, "답장", replyIntent)
                .addRemoteInput(new RemoteInput.Builder("key_text_reply").setLabel("메시지 입력").build())
                .setSemanticAction(Notification.Action.SEMANTIC_ACTION_REPLY)
                .build();
        HubItem item = only(builder().setContentTitle("민수").setContentText("어디야?").addAction(read).addAction(reply).build());
        assertTrue(item.canReply());
        assertEquals("key_text_reply", item.replyKey);
        assertEquals("메시지 입력", item.replyLabel);
        assertEquals(replyIntent, item.replyIntent);
    }

    @Test
    public void choicesOnlyIsNotAReply() {
        PendingIntent pi = PendingIntent.getBroadcast(app, 3, new Intent("test.ANSWER"), PendingIntent.FLAG_MUTABLE);
        Notification.Action answer = new Notification.Action.Builder(
                Icon.createWithResource(app, android.R.drawable.ic_menu_send), "응답", pi)
                .addRemoteInput(new RemoteInput.Builder("choice").setChoices(new CharSequence[] {"네", "아니요"})
                        .setAllowFreeFormInput(false).build())
                .build();
        HubItem item = only(builder().setContentTitle("설문").setContentText("참석하시나요?").addAction(answer).build());
        assertFalse(item.canReply());
        assertNull(item.replyIntent);
        assertNull(item.replyKey);
    }

    @Test
    public void replyOnlyInTheWearableExtenderIsFoundToo() {
        PendingIntent pi = PendingIntent.getBroadcast(app, 4, new Intent("test.WEAR"), PendingIntent.FLAG_MUTABLE);
        Notification.Action reply = new Notification.Action.Builder(
                Icon.createWithResource(app, android.R.drawable.ic_menu_send), "답장", pi)
                .addRemoteInput(new RemoteInput.Builder("wear_reply").build()).build();
        HubItem item = only(builder().setContentTitle("민수").setContentText("?")
                .extend(new Notification.WearableExtender().addAction(reply)).build());
        assertTrue(item.canReply());
        assertEquals("wear_reply", item.replyKey);
    }

    // ----- which notifications -----

    @Test
    public void groupSummaryIsReplacedByItsChildren() {
        Notification summary = builder().setContentTitle("새 메일 2통").setGroup("mail").setGroupSummary(true).build();
        Notification a = builder().setContentTitle("은행").setContentText("거래 내역").setGroup("mail").setWhen(10_000).build();
        Notification b = builder().setContentTitle("동창회").setContentText("모임 안내").setGroup("mail").setWhen(20_000).build();
        List<HubItem> items = HubStore.collect(app, new StatusBarNotification[] {
                sbn("com.example.mail", 1, summary, 30_000), sbn("com.example.mail", 2, a, 30_000), sbn("com.example.mail", 3, b, 30_000)}, null);
        assertEquals(2, items.size());
        assertEquals("동창회", items.get(0).title);
        assertEquals("은행", items.get(1).title);

        // A summary whose children are gone is shown by itself.
        List<HubItem> alone = HubStore.collect(app, new StatusBarNotification[] {sbn("com.example.mail", 1, summary, 30_000)}, null);
        assertEquals(1, alone.size());
        assertEquals("새 메일 2통", alone.get(0).title);
    }

    @Test
    public void ongoingOwnAndForegroundOnesAreLeftOut() {
        Notification normal = builder().setContentTitle("메시지").setContentText("안녕").build();
        Notification ongoing = builder().setContentTitle("음악").setContentText("재생 중").setOngoing(true).build();
        Notification noClear = builder().setContentTitle("고정").setContentText("지울 수 없음").build();
        noClear.flags |= Notification.FLAG_NO_CLEAR;
        Notification fgs = builder().setContentTitle("동기화").setContentText("실행 중").build();
        fgs.flags |= Notification.FLAG_FOREGROUND_SERVICE;
        List<HubItem> items = HubStore.collect(app, new StatusBarNotification[] {
                sbn("com.example.chat", 1, normal, 1000),
                sbn("com.example.music", 2, ongoing, 1000),
                sbn("com.example.pin", 3, noClear, 1000),
                sbn("com.example.sync", 4, fgs, 1000),
                sbn(app.getPackageName(), 5, normal, 1000),
                sbn(HubStore.LAUNCHER, 6, normal, 1000)}, null);
        assertEquals(1, items.size());
        assertEquals("com.example.chat", items.get(0).pkg);
    }

    @Test
    public void newestFirstAndAtMostFifty() {
        StatusBarNotification[] all = new StatusBarNotification[60];
        for (int i = 0; i < all.length; i++) {
            all[i] = sbn("com.example.chat", i, builder().setContentTitle("알림 " + i).setContentText("본문").setWhen((i + 1) * 1000L).build(), 100_000);
        }
        List<HubItem> items = HubStore.collect(app, all, null);
        assertEquals(HubStore.MAX_ITEMS, items.size());
        assertEquals("알림 59", items.get(0).title);
        assertEquals("알림 10", items.get(HubStore.MAX_ITEMS - 1).title);
    }

    // ----- the store -----

    private StatusBarNotification[] someNotifications() {
        return new StatusBarNotification[] {
                sbn("com.example.chat", 1, builder().setContentTitle("민수").setContentText("어디야?").setWhen(2000).build(), 5000),
                sbn("com.example.mail", 2, builder().setContentTitle("은행").setContentText("거래 내역").setWhen(1000).build(), 5000)};
    }

    @Test
    public void readsNothingUntilTurnedOnAndConnected() {
        int[] changes = {0};
        Runnable listener = () -> changes[0]++;
        HubStore.addListener(listener);

        HubStore.update(app, someNotifications(), null);
        assertTrue(HubStore.items().isEmpty());            // off (the default)
        assertFalse(HubStore.enabled(app));

        HubStore.attach(source);
        HubStore.update(app, someNotifications(), null);
        assertTrue(HubStore.items().isEmpty());            // still off

        HubStore.setEnabled(app, true);
        assertEquals(1, requeries);                         // the listener is asked to read again
        assertTrue(ToolkitPrefs.get(app).getBoolean(HubStore.PREF_ENABLED, false));
        HubStore.update(app, someNotifications(), null);
        assertEquals(2, HubStore.items().size());
        assertEquals("민수", HubStore.items().get(0).title);
        int before = changes[0];
        HubStore.update(app, someNotifications(), null);   // nothing new: no change reported
        assertEquals(before, changes[0]);

        HubStore.setEnabled(app, false);
        assertTrue(HubStore.items().isEmpty());
        HubStore.setEnabled(app, true);
        HubStore.update(app, someNotifications(), null);
        HubStore.detach(app);                               // access taken away
        assertTrue(HubStore.items().isEmpty());
        assertFalse(HubStore.connected());
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue(changes[0] > before);
        assertTrue(shadowOf(app.getContentResolver()).getNotifiedUris().stream()
                .anyMatch(n -> HubContract.URI.equals(n.uri)));
        HubStore.removeListener(listener);
    }

    // ----- the provider -----

    private Bundle roundTrip(Bundle b) {
        Parcel p = Parcel.obtain();
        try {
            p.writeBundle(b);
            p.setDataPosition(0);
            return p.readBundle(getClass().getClassLoader());
        } finally {
            p.recycle();
        }
    }

    private PendingIntent turnOnWithAChat() {
        PendingIntent open = PendingIntent.getActivity(app, 7, new Intent(Intent.ACTION_VIEW), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent replyIntent = PendingIntent.getBroadcast(app, 8, new Intent("test.REPLY"), PendingIntent.FLAG_MUTABLE);
        Notification.Action reply = new Notification.Action.Builder(
                Icon.createWithResource(app, android.R.drawable.ic_menu_send), "답장", replyIntent)
                .addRemoteInput(new RemoteInput.Builder("key_text_reply").setLabel("답장").build()).build();
        Notification.MessagingStyle style = new Notification.MessagingStyle(person("Me")).setConversationTitle("동아리")
                .setGroupConversation(true).addMessage("모임은 7시", 4000, person("하늘"));
        Notification chat = builder().setStyle(style).setContentIntent(open).setAutoCancel(true).addAction(reply).build();
        HubStore.attach(source);
        HubStore.setEnabled(app, true);
        HubStore.update(app, new StatusBarNotification[] {sbn("com.example.chat", 9, chat, 5000)}, null);
        return open;
    }

    @Test
    public void listCrossesTheProcessBoundary() {
        shadowOf(app).grantPermissions(HubContract.PERMISSION);
        Robolectric.setupContentProvider(HubProvider.class, HubContract.AUTHORITY);
        PendingIntent open = turnOnWithAChat();

        Bundle result = roundTrip(app.getContentResolver().call(HubContract.URI, HubContract.METHOD_LIST, null, null));
        assertEquals(HubContract.CURRENT_VERSION, result.getInt(HubContract.VERSION));
        assertTrue(result.getBoolean(HubContract.ENABLED));
        assertTrue(result.getBoolean(HubContract.ACCESS));
        ArrayList<Bundle> items = BundleCompat.getParcelableArrayList(result, HubContract.ITEMS, Bundle.class);
        assertNotNull(items);
        assertEquals(1, items.size());
        Bundle item = items.get(0);
        assertEquals(HubStore.items().get(0).key, item.getString(HubContract.KEY));
        assertEquals("com.example.chat", item.getString(HubContract.PACKAGE));
        assertEquals("동아리", item.getString(HubContract.TITLE));
        assertEquals("하늘: 모임은 7시", item.getString(HubContract.TEXT));
        assertEquals(4000, item.getLong(HubContract.WHEN));
        assertTrue(item.getBoolean(HubContract.GROUP_CONVERSATION));
        assertTrue(item.getBoolean(HubContract.AUTO_CANCEL));
        assertEquals("key_text_reply", item.getString(HubContract.REPLY_KEY));
        assertEquals("답장", item.getString(HubContract.REPLY_LABEL));
        assertEquals(open, BundleCompat.getParcelable(item, HubContract.CONTENT_INTENT, PendingIntent.class));
        assertNotNull(BundleCompat.getParcelable(item, HubContract.REPLY_INTENT, PendingIntent.class));
        assertFalse(item.getString(HubContract.APP_LABEL, "").isEmpty());
    }

    @Test
    public void listWhenOffSaysSoAndCarriesNothing() {
        shadowOf(app).grantPermissions(HubContract.PERMISSION);
        Robolectric.setupContentProvider(HubProvider.class, HubContract.AUTHORITY);
        turnOnWithAChat();
        HubStore.setEnabled(app, false);
        Bundle result = app.getContentResolver().call(HubContract.URI, HubContract.METHOD_LIST, null, null);
        assertNotNull(result);
        assertFalse(result.getBoolean(HubContract.ENABLED));
        ArrayList<Bundle> items = BundleCompat.getParcelableArrayList(result, HubContract.ITEMS, Bundle.class);
        assertNotNull(items);
        assertTrue(items.isEmpty());
    }

    @Test
    public void dismissGoesThroughTheListener() {
        shadowOf(app).grantPermissions(HubContract.PERMISSION);
        Robolectric.setupContentProvider(HubProvider.class, HubContract.AUTHORITY);
        turnOnWithAChat();
        String key = HubStore.items().get(0).key;

        Bundle unknown = app.getContentResolver().call(HubContract.URI, HubContract.METHOD_DISMISS, "0|nope|1|null|1", null);
        assertNotNull(unknown);
        assertFalse(unknown.getBoolean(HubContract.OK));
        assertTrue(cancelled.isEmpty());

        Bundle ok = app.getContentResolver().call(HubContract.URI, HubContract.METHOD_DISMISS, key, null);
        assertNotNull(ok);
        assertTrue(ok.getBoolean(HubContract.OK));
        assertEquals(List.of(key), cancelled);
        assertTrue(HubStore.items().isEmpty());   // gone at once, before the listener confirms
    }

    @Test
    public void callNeedsTheSharedPermission() {
        Robolectric.setupContentProvider(HubProvider.class, HubContract.AUTHORITY);
        try {
            app.getContentResolver().call(HubContract.URI, HubContract.METHOD_LIST, null, null);
            fail("expected a SecurityException");
        } catch (SecurityException expected) {
            // same signing key only
        }
    }
}
