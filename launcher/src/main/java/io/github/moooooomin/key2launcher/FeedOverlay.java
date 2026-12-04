package io.github.moooooomin.key2launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;
import android.util.Log;
import android.view.WindowManager;

import com.google.android.libraries.launcherclient.ILauncherOverlay;
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback;

/**
 * The Google app's feed as the screen left of the first home page, like the Pixel launcher: the
 * Google app draws it in its own window over the launcher and slides it in as the home screen is
 * swiped right ({@link #startScroll}, {@link #onScroll}, {@link #endScroll}).
 *
 * <p>The Google app decides which launchers may show it. If it doesn't attach ({@link #isReady()}
 * stays false), the launcher falls back to opening the Google app on that swipe.
 */
final class FeedOverlay {

    private static final String TAG = "KEY2Feed";
    private static final String GOOGLE_APP = "com.google.android.googlequicksearchbox";
    private static final String ACTION = "com.android.launcher3.WINDOW_OVERLAY";
    /** Client options: feed enabled (1) and the search bar / cards bits Launcher3 sends with it. */
    private static final int OPTIONS = 1 | 2 | 4;

    interface Listener {
        /** How far the feed is open, 0 (closed) .. 1 (open); also while the user swipes it closed. */
        void onFeedProgress(float progress);
    }

    private final Activity activity;
    private final Listener listener;
    private ILauncherOverlay overlay;
    private boolean bound, attached, resumed;
    private int status;
    private float progress;

    private final ILauncherOverlayCallback.Stub callback = new ILauncherOverlayCallback.Stub() {
        @Override
        public void overlayScrollChanged(float p) {
            activity.runOnUiThread(() -> {
                progress = p;
                listener.onFeedProgress(p);
            });
        }

        @Override
        public void overlayStatusChanged(int s) {
            activity.runOnUiThread(() -> {
                status = s;
                Log.i(TAG, "feed status " + s);
            });
        }
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            overlay = ILauncherOverlay.Stub.asInterface(binder);
            Log.i(TAG, "Google app feed service connected");
            attachWindow();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            overlay = null;
            attached = false;
            status = 0;
        }
    };

    FeedOverlay(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    /** True once the Google app has attached its feed to this launcher. */
    boolean isReady() {
        return overlay != null && attached && (status & 1) != 0;
    }

    float progress() {
        return progress;
    }

    /** Connects (when the feed setting is on); call from onStart. */
    void connect() {
        if (bound) return;
        Uri data = Uri.parse("app://" + activity.getPackageName() + ":" + Process.myUid()).buildUpon()
                .appendQueryParameter("v", "9").appendQueryParameter("cv", "14").build();
        Intent intent = new Intent(ACTION).setPackage(GOOGLE_APP).setData(data);
        try {
            bound = activity.bindService(intent, connection, Context.BIND_AUTO_CREATE | Context.BIND_ADJUST_WITH_ACTIVITY);
        } catch (SecurityException e) {
            bound = false;
        }
        Log.i(TAG, "bind to the Google app feed: " + bound);
    }

    void disconnect() {
        detachWindow();
        if (bound) {
            try {
                activity.unbindService(connection);
            } catch (IllegalArgumentException ignored) {
                // not bound
            }
        }
        bound = false;
        overlay = null;
        status = 0;
    }

    /** Hands the launcher window to the Google app (once the window and the service are both there). */
    void attachWindow() {
        if (overlay == null || activity.getWindow().getDecorView().getWindowToken() == null) return;
        WindowManager.LayoutParams lp = activity.getWindow().getAttributes();
        Bundle b = new Bundle();
        b.putParcelable("layout_params", lp);
        b.putParcelable("configuration", activity.getResources().getConfiguration());
        b.putInt("client_options", OPTIONS);
        try {
            overlay.windowAttached2(b, callback);
            attached = true;
            Log.i(TAG, "launcher window handed to the Google app");
            if (resumed) overlay.onResume(); else overlay.onPause();
        } catch (RemoteException e) {
            attached = false;
        }
    }

    void detachWindow() {
        if (overlay != null && attached) {
            try {
                overlay.windowDetached(activity.isChangingConfigurations());
            } catch (RemoteException ignored) {
                // gone
            }
        }
        attached = false;
    }

    void onResume() {
        resumed = true;
        if (overlay != null && attached) {
            try {
                overlay.onResume();
            } catch (RemoteException ignored) {
                // gone
            }
        }
    }

    void onPause() {
        resumed = false;
        if (overlay != null && attached) {
            try {
                overlay.onPause();
            } catch (RemoteException ignored) {
                // gone
            }
        }
    }

    void startScroll() {
        try {
            if (overlay != null) overlay.startScroll();
        } catch (RemoteException ignored) {
            // gone
        }
    }

    void onScroll(float p) {
        try {
            if (overlay != null) overlay.onScroll(Math.max(0f, Math.min(1f, p)));
        } catch (RemoteException ignored) {
            // gone
        }
    }

    void endScroll() {
        try {
            if (overlay != null) overlay.endScroll();
        } catch (RemoteException ignored) {
            // gone
        }
    }

    /** Opens it all the way, animated (e.g. a quick swipe). */
    void open() {
        try {
            if (overlay != null) overlay.openOverlay(1);
        } catch (RemoteException ignored) {
            // gone
        }
    }

    /** Closes it, animated (e.g. the home button). */
    void close() {
        try {
            if (overlay != null) overlay.closeOverlay(1);
        } catch (RemoteException ignored) {
            // gone
        }
    }
}
