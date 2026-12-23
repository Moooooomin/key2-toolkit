package io.github.moooooomin.key2toolkit.touchpad;

import android.content.ClipData;
import android.content.ClipDescription;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Hears of copied text in the Shizuku process: Android 10+ tells only the app in front and the
 * keyboard, and the shell. Talks to the clipboard service directly, as there is no app context here.
 */
public final class ClipReader {

    /** The label of what the toolkit itself puts on the clipboard: known already, so not read again. */
    public static final String OWN = "KEY2";

    private static final String TAG = "KEY2Clip", SHELL = "com.android.shell";
    private static final String LISTENER = "android.content.IOnPrimaryClipChangedListener";
    private static final String SENSITIVE = "android.content.extra.IS_SENSITIVE";

    private final Object clipboard;
    private Object registered;
    private IClipWatcher watcher;
    /** Android calls this: transaction 1 (its only one) says that the clipboard changed. */
    private final Binder callback = new Binder() {
        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code != IBinder.FIRST_CALL_TRANSACTION) return super.onTransact(code, data, reply, flags);
            data.enforceInterface(LISTENER);
            tell();
            return true;
        }
    };
    private final IBinder.DeathRecipient gone = () -> watch(null);

    ClipReader() throws ReflectiveOperationException {
        IBinder binder = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "clipboard");
        clipboard = Class.forName("android.content.IClipboard$Stub").getMethod("asInterface", IBinder.class).invoke(null, binder);
    }

    /** Null stops. */
    synchronized void watch(IClipWatcher next) {
        try {
            if (watcher != null) watcher.asBinder().unlinkToDeath(gone, 0);
        } catch (RuntimeException ignored) {
            // already dead
        }
        watcher = next;
        try {
            if (next != null) next.asBinder().linkToDeath(gone, 0);
            if (next != null && registered == null) {
                callback.attachInterface(null, LISTENER);
                Object listener = Class.forName(LISTENER + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, callback);
                call("addPrimaryClipChangedListener", listener);
                registered = listener;
            } else if (next == null && registered != null) {
                call("removePrimaryClipChangedListener", registered);
                registered = null;
            }
        } catch (ReflectiveOperationException | RemoteException | RuntimeException e) {
            Log.w(TAG, "can't watch the clipboard", e);
        }
    }

    private void tell() {
        IClipWatcher w;
        synchronized (this) {
            w = watcher;
        }
        if (w == null) return;
        try {
            // The description comes first: unlike the text, reading it does not make Android say so on the screen.
            ClipDescription about = (ClipDescription) call("getPrimaryClipDescription", null);
            if (about != null && (sensitive(about) || (about.getLabel() != null && OWN.contentEquals(about.getLabel())))) return;
            ClipData clip = (ClipData) call("getPrimaryClip", null);
            if (clip == null || clip.getItemCount() == 0) return;
            CharSequence text = clip.getItemAt(0).getText();
            if (text == null || text.length() == 0 || text.length() > 20_000) return;   // (a binder call holds less than 1 MB)
            w.onClip(text.toString(), clip.getDescription() != null && sensitive(clip.getDescription()));
        } catch (ReflectiveOperationException | RemoteException | RuntimeException e) {
            Log.w(TAG, "can't read the clipboard", e);
        }
    }

    private static boolean sensitive(ClipDescription about) {
        return about.getExtras() != null && about.getExtras().getBoolean(SENSITIVE, false);
    }

    /**
     * The parameters grew with Android: (listener,) package, [attribution tag,] user, [device]. Each
     * is filled by its type: this package first, then no tag; user and device 0.
     */
    private Object call(String name, Object listener) throws ReflectiveOperationException {
        for (Method m : clipboard.getClass().getMethods()) {
            if (!m.getName().equals(name)) continue;
            return m.invoke(clipboard, arguments(m.getParameterTypes(), listener));
        }
        throw new NoSuchMethodException(name);
    }

    static Object[] arguments(Class<?>[] types, Object listener) {
        Object[] args = new Object[types.length];
        boolean named = false;
        for (int i = 0; i < types.length; i++) {
            if (types[i] == int.class) {
                args[i] = 0;
            } else if (types[i] == String.class) {
                args[i] = named ? null : SHELL;
                named = true;
            } else {
                args[i] = listener;
            }
        }
        return args;
    }
}
