package io.github.moooooomin.key2.common.hub;

import android.net.Uri;

/**
 * The keyboard Hub between the two apps: the KEY2 toolkit holds the current notifications (only
 * while its '키보드 허브' switch is on, in memory) and the KEY2 launcher shows them in the
 * productivity tab. A content provider of the toolkit, guarded by the shared signature permission
 * {@link #PERMISSION}; observers of {@link #URI} are told when anything changes.
 *
 * <p>{@code call(URI, METHOD_LIST, null, null)} returns a Bundle with {@link #VERSION},
 * {@link #ENABLED}, {@link #ACCESS} and {@link #ITEMS} (an {@code ArrayList<Bundle>}, newest first,
 * one Bundle per notification with the item keys below). {@code call(URI, METHOD_DISMISS, key, null)}
 * clears one notification and returns {@link #OK}. Opening and replying are done by the caller
 * with the PendingIntents in the item.
 */
public final class HubContract {

    public static final String AUTHORITY = "io.github.moooooomin.key2toolkit.hub";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);
    public static final String PERMISSION = "io.github.moooooomin.key2.permission.KEY2_APPS";

    /** Version of this contract (in the "list" result). */
    public static final int CURRENT_VERSION = 1;

    public static final String METHOD_LIST = "list";
    public static final String METHOD_DISMISS = "dismiss";

    // "list" result
    public static final String VERSION = "version";
    /** boolean: the toolkit's '키보드 허브' switch is on. */
    public static final String ENABLED = "enabled";
    /** boolean: the toolkit's notification listener is connected (notification access granted). */
    public static final String ACCESS = "access";
    /** ArrayList&lt;Bundle&gt;: the notifications, newest first (empty unless enabled and connected). */
    public static final String ITEMS = "items";

    // "dismiss" result
    public static final String OK = "ok";

    // One item
    public static final String KEY = "key";
    public static final String PACKAGE = "pkg";
    public static final String APP_LABEL = "appLabel";
    public static final String TITLE = "title";
    public static final String TEXT = "text";
    /** long, epoch millis. */
    public static final String WHEN = "when";
    /** PendingIntent or absent. */
    public static final String CONTENT_INTENT = "contentIntent";
    /** PendingIntent of an action that takes free-form text, or absent. */
    public static final String REPLY_INTENT = "replyIntent";
    /** RemoteInput result key for {@link #REPLY_INTENT}. */
    public static final String REPLY_KEY = "replyKey";
    /** The app's label for the reply field ("답장" …), may be absent. */
    public static final String REPLY_LABEL = "replyLabel";
    public static final String GROUP_CONVERSATION = "groupConversation";
    /** boolean: the notification goes away when opened (the shade would clear it on tap). */
    public static final String AUTO_CANCEL = "autoCancel";

    private HubContract() {
    }
}
