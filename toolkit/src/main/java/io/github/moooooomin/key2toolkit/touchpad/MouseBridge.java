package io.github.moooooomin.key2toolkit.touchpad;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import rikka.shizuku.Shizuku;

/**
 * The toolkit's side of the virtual mouse: finds Shizuku, starts {@link VirtualMouseService} in a
 * Shizuku process, and passes mouse reports to it. Without Shizuku (not running, or not allowed)
 * it is simply not ready, and the touch pad uses its own on-screen pointer instead.
 */
public final class MouseBridge {

    interface Listener {
        void onMouseReadyChanged(boolean ready);
    }

    private static final String TAG = "KEY2Touchpad";
    static final int PERMISSION_REQUEST = 4602;
    /** Version of the Shizuku-side service; Shizuku restarts it when this changes (2: key injection, 3: from a device). */
    public static final int SERVICE_VERSION = 3;

    private final Context context;
    private final Listener listener;
    private final Shizuku.UserServiceArgs args;
    private IVirtualMouse mouse;
    private boolean bound, wanted, opened, touchScreen;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            if (binder == null || !binder.pingBinder()) {
                return;
            }
            mouse = IVirtualMouse.Stub.asInterface(binder);
            Log.i(TAG, "virtual mouse service connected");
            if (wanted) {
                openNow();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            mouse = null;
            opened = false;
            bound = false;
            notifyReady(false);
        }
    };

    private final Shizuku.OnBinderReceivedListener binderReceived = this::bind;
    private final Shizuku.OnBinderDeadListener binderDead = () -> {
        mouse = null;
        opened = false;
        bound = false;
        notifyReady(false);
    };
    private final Shizuku.OnRequestPermissionResultListener permissionResult = (code, result) -> {
        if (result == PackageManager.PERMISSION_GRANTED) bind();
    };

    MouseBridge(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
        args = new Shizuku.UserServiceArgs(new ComponentName(context.getPackageName(), VirtualMouseService.class.getName()))
                .daemon(false)
                .processNameSuffix("mouse")
                .debuggable(false)
                .version(SERVICE_VERSION);
    }

    /** True when the Shizuku service is running. */
    public static boolean shizukuRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    /** True when Shizuku runs and lets this app use it. */
    public static boolean permitted() {
        try {
            return Shizuku.pingBinder() && !Shizuku.isPreV11()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Shows Shizuku's "allow this app" dialog. */
    public static void requestPermission() {
        try {
            if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
                Shizuku.requestPermission(PERMISSION_REQUEST);
            }
        } catch (Throwable t) {
            Log.w(TAG, "Shizuku permission request failed", t);
        }
    }

    void start() {
        Shizuku.addBinderReceivedListenerSticky(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);
        Shizuku.addRequestPermissionResultListener(permissionResult);
    }

    void stop() {
        setWanted(false);
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);
        Shizuku.removeRequestPermissionResultListener(permissionResult);
        if (bound) {
            try {
                Shizuku.unbindUserService(args, connection, true);
            } catch (Throwable ignored) {
                // Shizuku gone
            }
            bound = false;
        }
        mouse = null;
    }

    private void bind() {
        if (bound || !permitted()) {
            return;
        }
        try {
            Shizuku.bindUserService(args, connection);
            bound = true;
        } catch (Throwable t) {
            Log.w(TAG, "can't start the virtual mouse service", t);
        }
    }

    /** Wanted: the mouse exists (cursor mode on, no keyboard on screen); not wanted: it is removed. */
    void setWanted(boolean want) {
        if (want == wanted) {
            return;
        }
        wanted = want;
        if (want) {
            bind();
            openNow();
        } else if (opened && mouse != null) {
            try {
                mouse.close();
            } catch (RemoteException ignored) {
                // service gone
            }
            opened = false;
            notifyReady(false);
        }
    }

    private void openNow() {
        if (mouse == null || opened) {
            return;
        }
        try {
            opened = mouse.open();
            touchScreen = opened && mouse.hasTouch();
        } catch (RemoteException e) {
            opened = false;
            touchScreen = false;
        }
        Log.i(TAG, "virtual mouse " + (opened ? "made" : "failed") + (touchScreen ? " with touch screen" : ""));
        notifyReady(opened);
    }

    private void notifyReady(boolean ready) {
        listener.onMouseReadyChanged(ready);
    }

    boolean ready() {
        return opened && mouse != null;
    }

    /** True when the virtual touch screen exists (smooth two-finger scrolling). */
    boolean hasTouch() {
        return ready() && touchScreen;
    }

    /** The virtual finger: x and y in screen pixels of a w x h display. */
    void touch(boolean down, float x, float y, int w, int h) {
        if (!hasTouch()) {
            return;
        }
        try {
            mouse.touch(down, Math.round(x / Math.max(1, w - 1) * 32767f), Math.round(y / Math.max(1, h - 1) * 32767f));
        } catch (RemoteException e) {
            opened = false;
            notifyReady(false);
        }
    }

    void report(int buttons, int dx, int dy, int wheel, int pan) {
        if (!ready()) {
            return;
        }
        try {
            mouse.report(buttons, dx, dy, wheel, pan);
        } catch (RemoteException e) {
            opened = false;
            notifyReady(false);
        }
    }
}
