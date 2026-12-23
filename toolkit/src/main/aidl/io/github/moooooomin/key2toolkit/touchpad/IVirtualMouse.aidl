package io.github.moooooomin.key2toolkit.touchpad;

import io.github.moooooomin.key2toolkit.touchpad.IClipWatcher;

// A virtual USB mouse made by the Shizuku-side service (VirtualMouseService).
interface IVirtualMouse {
    // Called by Shizuku when the service should go away.
    void destroy() = 16777114;

    // Creates the mouse (the system pointer appears once it moves); false if /dev/uhid can't be used.
    boolean open() = 1;

    // One mouse report: buttons (bit 0 left, bit 1 right, bit 2 middle), movement, wheel and pan notches.
    oneway void report(int buttons, int dx, int dy, int wheel, int pan) = 2;

    // Removes the mouse (the pointer disappears).
    void close() = 3;

    // One finger on the virtual touch screen made with the mouse: down or up, position 0..32767 on
    // each axis of the display. Two-finger scrolling drags with it, so apps scroll and fling as
    // under a real finger (the wheel only moves in whole notches on this kernel).
    oneway void touch(boolean down, int x, int y) = 4;

    // True when the virtual touch screen was made too.
    boolean hasTouch() = 5;

    // Runs "pm grant <package> <permission>" with the shell's rights (only for this app's own
    // package; used for WRITE_SECURE_SETTINGS, which the Korean/English key needs). True if granted.
    boolean grantPermission(String packageName, String permission) = 6;

    // One key event, as if typed on a keyboard (with the shell's right to inject input): action is
    // KeyEvent.ACTION_DOWN or ACTION_UP, metaState KeyEvent.META_* flags, repeat the repeat count.
    // Used for PC keys (Esc, Tab, arrows, ...), sticky Shift/Alt and remapped keys. The event comes
    // from the virtual keyboard (device id -1), so the toolkit's own key filter lets it pass.
    oneway void injectKey(int action, int keyCode, int metaState, int repeat) = 7;

    // The same, as if from the given input device with the given scan code (a key given back to
    // the keyboard app, e.g. Sym tapped alone, looks like it came from the built-in keyboard).
    oneway void injectKeyFrom(int action, int keyCode, int metaState, int repeat, int deviceId, int scanCode) = 8;

    // Tells the watcher about each copied text from now on; null stops. Clipboard history only.
    oneway void watchClipboard(IClipWatcher watcher) = 9;
}
