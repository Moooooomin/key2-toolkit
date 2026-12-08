package io.github.moooooomin.key2toolkit.hub;

import android.app.PendingIntent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

import io.github.moooooomin.key2.common.hub.HubContract;

/**
 * One notification in the keyboard Hub, as a person would read it in an inbox. Immutable; made by
 * {@link HubStore} from the notification listener, kept only in memory.
 */
public final class HubItem {

    /** The notification's key (for dismissing it). */
    @NonNull public final String key;
    /** Package of the app that posted it. */
    @NonNull public final String pkg;
    @NonNull public final String appLabel;
    /** Conversation title or EXTRA_TITLE; may be empty. */
    @NonNull public final String title;
    /** Last message with its sender, else the big text or EXTRA_TEXT; may be empty. */
    @NonNull public final String text;
    /** When it happened (epoch millis): last message time, the notification's time, or when it was posted. */
    public final long when;
    /** What tapping the notification would open; may be null. */
    @Nullable public final PendingIntent contentIntent;
    /** The action that takes a free-form reply, or null. */
    @Nullable public final PendingIntent replyIntent;
    /** RemoteInput result key for {@link #replyIntent}, or null. */
    @Nullable public final String replyKey;
    /** The app's label for its reply field ("답장" …), or null. */
    @Nullable public final String replyLabel;
    /** A group chat (MessagingStyle), so the text starts with the sender's name. */
    public final boolean groupConversation;
    /** The notification goes away when opened (FLAG_AUTO_CANCEL). */
    public final boolean autoCancel;

    HubItem(@NonNull String key, @NonNull String pkg, @NonNull String appLabel, @NonNull String title, @NonNull String text,
            long when, @Nullable PendingIntent contentIntent, @Nullable PendingIntent replyIntent, @Nullable String replyKey,
            @Nullable String replyLabel, boolean groupConversation, boolean autoCancel) {
        this.key = key;
        this.pkg = pkg;
        this.appLabel = appLabel;
        this.title = title;
        this.text = text;
        this.when = when;
        this.contentIntent = contentIntent;
        this.replyIntent = replyIntent;
        this.replyKey = replyKey;
        this.replyLabel = replyLabel;
        this.groupConversation = groupConversation;
        this.autoCancel = autoCancel;
    }

    /** True when it can be answered with typed text. */
    public boolean canReply() {
        return replyIntent != null && replyKey != null;
    }

    /** The item for the launcher (see {@link HubContract}); PendingIntents cross processes as Parcelables. */
    @NonNull
    public Bundle toBundle() {
        Bundle b = new Bundle();
        b.putString(HubContract.KEY, key);
        b.putString(HubContract.PACKAGE, pkg);
        b.putString(HubContract.APP_LABEL, appLabel);
        b.putString(HubContract.TITLE, title);
        b.putString(HubContract.TEXT, text);
        b.putLong(HubContract.WHEN, when);
        if (contentIntent != null) b.putParcelable(HubContract.CONTENT_INTENT, contentIntent);
        if (canReply()) {
            b.putParcelable(HubContract.REPLY_INTENT, replyIntent);
            b.putString(HubContract.REPLY_KEY, replyKey);
            if (replyLabel != null) b.putString(HubContract.REPLY_LABEL, replyLabel);
        }
        b.putBoolean(HubContract.GROUP_CONVERSATION, groupConversation);
        b.putBoolean(HubContract.AUTO_CANCEL, autoCancel);
        return b;
    }

    /** Same content (used to tell the launcher only about real changes). */
    boolean sameAs(HubItem o) {
        return key.equals(o.key) && when == o.when && title.equals(o.title) && text.equals(o.text)
                && appLabel.equals(o.appLabel) && groupConversation == o.groupConversation && autoCancel == o.autoCancel
                && Objects.equals(contentIntent, o.contentIntent) && Objects.equals(replyIntent, o.replyIntent)
                && Objects.equals(replyKey, o.replyKey) && Objects.equals(replyLabel, o.replyLabel);
    }

    @NonNull
    @Override
    public String toString() {
        return "HubItem{" + pkg + " " + key + "}";   // never the content (logs)
    }
}
