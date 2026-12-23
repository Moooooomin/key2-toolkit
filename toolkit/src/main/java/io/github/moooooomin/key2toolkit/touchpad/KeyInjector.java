package io.github.moooooomin.key2toolkit.touchpad;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import android.view.KeyEvent;

import io.github.moooooomin.key2toolkit.clip.ClipStore;
import rikka.shizuku.Shizuku;

/**
 * Sends key events with the shell's rights, through the same Shizuku-side service as the virtual
 * mouse ({@link VirtualMouseService#injectKey}). Used by the PC key layer, sticky Shift/Alt and
 * remapped keys. Without Shizuku (not running or not allowed) it is not {@link #ready()}, and those
 * features stay off so the keys keep their normal meaning.
 */
public final class KeyInjector {

    private static final String TAG = "KEY2Keys";
    private static KeyInjector instance;

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Shizuku.UserServiceArgs args;
    private volatile IVirtualMouse service;
    private boolean bound;
    private int users;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            if (binder != null && binder.pingBinder()) {
                service = IVirtualMouse.Stub.asInterface(binder);
                Log.i(TAG, "key injection ready");
                watchClipboard();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
            bound = false;
            handler.postDelayed(KeyInjector.this::bind, 1500);   // e.g. the touch pad stopped the shared service
        }
    };
    private final Shizuku.OnBinderReceivedListener binderReceived = this::bind;
    private final Shizuku.OnBinderDeadListener binderDead = () -> {
        service = null;
        bound = false;
    };
    private final Shizuku.OnRequestPermissionResultListener permissionResult = (code, result) -> {
        if (result == PackageManager.PERMISSION_GRANTED) bind();
    };

    private KeyInjector(Context context) {
        this.context = context.getApplicationContext();
        // Same service and arguments as MouseBridge, so both share one Shizuku process.
        args = new Shizuku.UserServiceArgs(new ComponentName(context.getPackageName(), VirtualMouseService.class.getName()))
                .daemon(false)
                .processNameSuffix("mouse")
                .debuggable(false)
                .version(MouseBridge.SERVICE_VERSION);
    }

    public static synchronized KeyInjector get(Context context) {
        if (instance == null) instance = new KeyInjector(context);
        return instance;
    }

    /** A service that wants to send keys starts using it (call {@link #release()} when done). */
    public synchronized void acquire() {
        if (++users > 1) return;
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceived);
            Shizuku.addBinderDeadListener(binderDead);
            Shizuku.addRequestPermissionResultListener(permissionResult);
        } catch (Throwable t) {
            Log.w(TAG, "Shizuku unavailable", t);
        }
    }

    public synchronized void release() {
        if (--users > 0) return;
        users = 0;
        try {
            Shizuku.removeBinderReceivedListener(binderReceived);
            Shizuku.removeBinderDeadListener(binderDead);
            Shizuku.removeRequestPermissionResultListener(permissionResult);
            if (bound) Shizuku.unbindUserService(args, connection, false);   // false: the mouse may still use it
        } catch (Throwable ignored) {
            // Shizuku gone
        }
        bound = false;
        service = null;
    }

    private synchronized void bind() {
        if (bound || users == 0 || !MouseBridge.permitted()) return;
        try {
            Shizuku.bindUserService(args, connection);
            bound = true;
        } catch (Throwable t) {
            Log.w(TAG, "can't start the key service", t);
        }
    }

    private final IClipWatcher clips = new IClipWatcher.Stub() {
        @Override
        public void onClip(String text, boolean sensitive) {
            if (ClipStore.enabled(context)) ClipStore.add(text, sensitive);
        }
    };

    /** Starts or stops hearing of copied text, as the clipboard history's switch says. */
    public void watchClipboard() {
        IVirtualMouse s = service;
        if (s == null) return;   // (again when it connects)
        try {
            s.watchClipboard(ClipStore.enabled(context) ? clips : null);
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "watchClipboard failed", e);
        }
    }

    /** True when keys can be sent now. */
    public boolean ready() {
        IVirtualMouse s = service;
        return s != null && s.asBinder().isBinderAlive();
    }

    /** One key event; see {@link IVirtualMouse#injectKey}. */
    public void key(int action, int keyCode, int metaState, int repeat) {
        IVirtualMouse s = service;
        if (s == null) return;
        try {
            s.injectKey(action, keyCode, metaState, repeat);
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "injectKey failed", e);
        }
    }

    /** One key event as if from the given device (scan code too); see {@link IVirtualMouse#injectKeyFrom}. */
    public void keyFrom(int action, int keyCode, int metaState, int repeat, int deviceId, int scanCode) {
        IVirtualMouse s = service;
        if (s == null) return;
        try {
            s.injectKeyFrom(action, keyCode, metaState, repeat, deviceId, scanCode);
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "injectKeyFrom failed", e);
        }
    }

    /** Key down and up. */
    public void tap(int keyCode, int metaState) {
        key(KeyEvent.ACTION_DOWN, keyCode, metaState, 0);
        key(KeyEvent.ACTION_UP, keyCode, metaState, 0);
    }

    /**
     * A key typed with a modifier the keyboard app can see both ways: the modifier key goes down
     * first and up last, and the key itself carries the modifier's meta state.
     */
    public void tapWith(int modifierKey, int modifierMeta, int keyCode, int metaState) {
        key(KeyEvent.ACTION_DOWN, modifierKey, modifierMeta, 0);
        key(KeyEvent.ACTION_DOWN, keyCode, metaState | modifierMeta, 0);
        key(KeyEvent.ACTION_UP, keyCode, metaState | modifierMeta, 0);
        key(KeyEvent.ACTION_UP, modifierKey, 0, 0);
    }
}
