package io.github.moooooomin.key2toolkit.actions;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * The KEY2 launcher's gestures (same signing key only: the receiver needs the KEY2_APPS signature
 * permission). Ordered broadcast; the result code is 1 when the action ran, 0 when no toolkit
 * accessibility service is on.
 */
public class GlobalActionReceiver extends BroadcastReceiver {

    public static final String ACTION = "io.github.moooooomin.key2.action.GLOBAL";
    public static final String EXTRA_ACTION = "global_action";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION.equals(intent.getAction())) return;
        boolean done = GlobalActions.perform(intent.getIntExtra(EXTRA_ACTION, -1));
        if (isOrderedBroadcast()) setResultCode(done ? 1 : 0);
    }
}
