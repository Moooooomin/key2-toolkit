package io.github.moooooomin.key2toolkit.touchpad;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import android.util.Log;

import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Runs in a Shizuku process (shell user, which may use /dev/uhid) and makes two virtual devices
 * through the kernel's uhid interface:
 * <ul>
 *   <li>a USB mouse: the phone shows its own pointer, and clicks and wheel turns reach apps like
 *       those of a real mouse;</li>
 *   <li>a one-finger touch screen on the phone's display, used for two-finger scrolling: apps get
 *       a real finger drag, so they scroll smoothly and fling (the wheel moves in whole notches on
 *       this kernel, and a drag injected by an accessibility service is cancelled by the touch
 *       pad's own events).</li>
 * </ul>
 * These only write the reports the toolkit sends. The service also sends keys, and tells the toolkit
 * about copied text while the clipboard history is on ({@link ClipReader}).
 */
public class VirtualMouseService extends IVirtualMouse.Stub {

    private static final String TAG = "KEY2Mouse";

    // linux/uhid.h: event types and sizes (the struct is packed; the largest member is create2).
    private static final int UHID_DESTROY = 1, UHID_GET_REPORT = 9, UHID_GET_REPORT_REPLY = 10,
            UHID_CREATE2 = 11, UHID_INPUT2 = 12, UHID_SET_REPORT = 13, UHID_SET_REPORT_REPLY = 14;
    private static final int EVENT_SIZE = 4 + 128 + 64 + 64 + 2 + 2 + 4 + 4 + 4 + 4 + 4096;
    private static final int BUS_USB = 0x03, BUS_VIRTUAL = 0x06;
    private static final int VENDOR = 0x1209;   // pid.codes, for open source projects

    private final Device mouse = new Device("KEY2 Touchpad Mouse", BUS_USB, 0x4B32, HidDescriptors.MOUSE);
    // Internal (not USB), so the phone puts it on its own display.
    private final Device touch = new Device("KEY2 Touchpad Scroll", BUS_VIRTUAL, 0x4B33, HidDescriptors.TOUCH);

    public VirtualMouseService() {
    }

    @Override
    public void destroy() {
        close();
        System.exit(0);
    }

    @Override
    public synchronized boolean open() {
        boolean ok = mouse.open();
        if (ok) {
            touch.open();   // optional: without it, two-finger scrolling uses the wheel
        }
        return ok;
    }

    @Override
    public synchronized boolean hasTouch() {
        return touch.isOpen();
    }

    @Override
    public synchronized void report(int buttons, int dx, int dy, int wheel, int pan) {
        ByteBuffer b = mouse.input(7);
        if (b == null) return;
        b.put((byte) (buttons & 0x07));
        b.putShort((short) clamp(dx, -32767, 32767));
        b.putShort((short) clamp(dy, -32767, 32767));
        b.put((byte) clamp(wheel, -127, 127));
        b.put((byte) clamp(pan, -127, 127));
        mouse.send();
    }

    @Override
    public synchronized void touch(boolean down, int x, int y) {
        ByteBuffer b = touch.input(8);
        if (b == null) return;
        b.put((byte) 1);                    // report id
        b.put((byte) (down ? 0x03 : 0x00));  // tip switch + in range
        b.put((byte) 0);                    // contact id
        b.putShort((short) clamp(x, 0, 32767));
        b.putShort((short) clamp(y, 0, 32767));
        b.put((byte) (down ? 1 : 0));        // contact count
        touch.send();
    }

    @Override
    public synchronized void close() {
        touch.close();
        mouse.close();
    }

    @Override
    public boolean grantPermission(String packageName, String permission) {
        // Only the toolkit itself, and only the one permission it asks for.
        if (!"io.github.moooooomin.key2toolkit".equals(packageName)
                || !"android.permission.WRITE_SECURE_SETTINGS".equals(permission)) {
            return false;
        }
        try {
            java.lang.Process p = new ProcessBuilder("pm", "grant", packageName, permission).redirectErrorStream(true).start();
            return p.waitFor() == 0;
        } catch (java.io.IOException | InterruptedException e) {
            Log.w(TAG, "pm grant failed", e);
            return false;
        }
    }

    /** When each injected key went down (the matching key up carries the same down time). */
    private final android.util.SparseLongArray keyDownTimes = new android.util.SparseLongArray();
    private Object inputManager;
    private java.lang.reflect.Method injectInputEvent;

    @Override
    public synchronized void injectKey(int action, int keyCode, int metaState, int repeat) {
        injectKeyFrom(action, keyCode, metaState, repeat, android.view.KeyCharacterMap.VIRTUAL_KEYBOARD, 0);
    }

    @Override
    public synchronized void injectKeyFrom(int action, int keyCode, int metaState, int repeat, int deviceId, int scanCode) {
        long now = android.os.SystemClock.uptimeMillis();
        long downTime = now;
        if (action == android.view.KeyEvent.ACTION_DOWN) {
            if (repeat == 0) keyDownTimes.put(keyCode, now); else downTime = keyDownTimes.get(keyCode, now);
        } else {
            downTime = keyDownTimes.get(keyCode, now);
            keyDownTimes.delete(keyCode);
        }
        android.view.KeyEvent event = new android.view.KeyEvent(downTime, now, action, keyCode, repeat, metaState,
                deviceId, scanCode, android.view.KeyEvent.FLAG_FROM_SYSTEM, android.view.InputDevice.SOURCE_KEYBOARD);
        try {
            if (injectInputEvent == null) {
                // IInputManager through the service manager: the same on every Android version (the
                // InputManager wrappers moved around in 14). Shell has INJECT_EVENTS.
                Class<?> sm = Class.forName("android.os.ServiceManager");
                android.os.IBinder binder = (android.os.IBinder) sm.getMethod("getService", String.class).invoke(null, "input");
                Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
                inputManager = stub.getMethod("asInterface", android.os.IBinder.class).invoke(null, binder);
                injectInputEvent = inputManager.getClass().getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            }
            injectInputEvent.invoke(inputManager, event, 0);   // 0 = INJECT_INPUT_EVENT_MODE_ASYNC
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w(TAG, "key injection failed", e);
            injectInputEvent = null;
        }
    }

    private ClipReader clips;

    @Override
    public synchronized void watchClipboard(IClipWatcher watcher) {
        if (clips == null && watcher == null) return;
        try {
            if (clips == null) clips = new ClipReader();
            clips.watch(watcher);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w(TAG, "clipboard unavailable", e);
        }
    }

    /** One uhid device: its file, and a reader that answers the kernel's report requests. */
    private static final class Device {
        private final String name;
        private final int bus, product;
        private final byte[] descriptor;
        private final byte[] event = new byte[EVENT_SIZE];
        private FileDescriptor fd;
        private volatile boolean reading;

        Device(String name, int bus, int product, byte[] descriptor) {
            this.name = name;
            this.bus = bus;
            this.product = product;
            this.descriptor = descriptor;
        }

        boolean isOpen() {
            return fd != null;
        }

        synchronized boolean open() {
            if (fd != null) {
                return true;
            }
            try {
                fd = Os.open("/dev/uhid", OsConstants.O_RDWR | OsConstants.O_CLOEXEC, 0);
                ByteBuffer b = buffer(UHID_CREATE2);
                putString(b, name, 128);
                putString(b, "key2toolkit/touchpad", 64);
                putString(b, "", 64);
                b.putShort((short) descriptor.length);
                b.putShort((short) bus);
                b.putInt(VENDOR);
                b.putInt(product);
                b.putInt(1);
                b.putInt(0);
                b.put(descriptor);
                write();
                startReader(fd);
                return true;
            } catch (ErrnoException | java.io.InterruptedIOException | RuntimeException e) {
                Log.w(TAG, "can't make " + name, e);
                closeQuietly();
                return false;
            }
        }

        /** Starts an input report of {@code size} bytes; null when the device isn't there. */
        synchronized ByteBuffer input(int size) {
            if (fd == null) return null;
            ByteBuffer b = buffer(UHID_INPUT2);
            b.putShort((short) size);
            return b;
        }

        synchronized void send() {
            if (fd == null) return;
            try {
                write();
            } catch (ErrnoException | java.io.InterruptedIOException e) {
                Log.w(TAG, name + " report failed", e);
            }
        }

        synchronized void close() {
            if (fd == null) return;
            try {
                buffer(UHID_DESTROY);
                write();
            } catch (ErrnoException | java.io.InterruptedIOException ignored) {
                // closing removes it anyway
            }
            closeQuietly();
        }

        private void closeQuietly() {
            reading = false;
            if (fd != null) {
                try {
                    Os.close(fd);
                } catch (ErrnoException ignored) {
                    // already closed
                }
                fd = null;
            }
        }

        /** The kernel may ask for reports and waits for an answer; these devices have none to give. */
        private void startReader(final FileDescriptor device) {
            reading = true;
            Thread t = new Thread(() -> {
                byte[] in = new byte[EVENT_SIZE];
                StructPollfd[] polls = {new StructPollfd()};
                polls[0].fd = device;
                polls[0].events = (short) OsConstants.POLLIN;
                while (reading) {
                    try {
                        if (Os.poll(polls, 500) <= 0) continue;
                        int n = Os.read(device, in, 0, in.length);
                        if (n < 8) continue;
                        ByteBuffer r = ByteBuffer.wrap(in, 0, n).order(ByteOrder.LITTLE_ENDIAN);
                        int type = r.getInt();
                        if (type == UHID_GET_REPORT || type == UHID_SET_REPORT) {
                            int id = r.getInt();
                            synchronized (Device.this) {
                                if (fd == null) break;
                                ByteBuffer b = buffer(type == UHID_GET_REPORT ? UHID_GET_REPORT_REPLY : UHID_SET_REPORT_REPLY);
                                b.putInt(id);
                                b.putShort((short) (type == UHID_GET_REPORT ? OsConstants.EIO : 0));
                                write();
                            }
                        }
                    } catch (ErrnoException | java.io.InterruptedIOException e) {
                        break;
                    }
                }
            }, "uhid-" + product);
            t.setDaemon(true);
            t.start();
        }

        private ByteBuffer buffer(int type) {
            java.util.Arrays.fill(event, (byte) 0);
            ByteBuffer b = ByteBuffer.wrap(event).order(ByteOrder.LITTLE_ENDIAN);
            b.putInt(type);
            return b;
        }

        private void write() throws ErrnoException, java.io.InterruptedIOException {
            Os.write(fd, event, 0, event.length);
        }
    }

    private static void putString(ByteBuffer b, String s, int size) {
        byte[] raw = s.getBytes(StandardCharsets.UTF_8);
        int n = Math.min(raw.length, size - 1);
        b.put(raw, 0, n);
        b.position(b.position() + size - n);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

}
