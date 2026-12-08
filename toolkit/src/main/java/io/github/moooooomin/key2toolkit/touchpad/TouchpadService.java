package io.github.moooooomin.key2toolkit.touchpad;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.List;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * The KEY2 keyboard as a touch pad (Android 14+: an accessibility service may take the touch
 * pad's movement for itself, so no Shizuku or root is needed).
 *
 * <ul>
 *   <li>Default mode: the pad is left to the phone, which scrolls with it. (Scrolling cannot be
 *       done better from here: Android cancels a drag injected by an accessibility service as soon
 *       as any other motion event arrives, the touch pad's own included.)</li>
 *   <li>Cursor mode: a mouse pointer. Slide to move it, tap to click, rest the finger and lift to
 *       long-press, slide two fingers to scroll. With Shizuku this is a real (virtual USB) mouse made
 *       by {@link VirtualMouseService}: the phone's own pointer, instant clicks, wheel scrolling.
 *       Without it, an on-screen arrow and clicks sent as gestures (no two-finger scrolling).</li>
 *   <li>While typing the pad is left to the keyboard app (BlackBerry keyboard flicks keep working);
 *       holding the Speed key and sliding moves the text cursor instead, and holding Shift (with or
 *       without the Speed key) and sliding selects text.</li>
 * </ul>
 * Pressing keys also touches the pad, so a touch that comes with a key press is ignored. Double-press
 * the Speed key to switch modes.
 * <p>
 * While the privacy shade is up and set to move with the pad, sliding one finger up or down moves its
 * clear band and two fingers scroll (as in the cursor mode); the pad does nothing else (no pointer,
 * clicks or mode switch). While typing, the keyboard keeps its own slides and the Speed key held with
 * a slide moves the band.
 */
public class TouchpadService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener, MouseBridge.Listener {

    private static final String TAG = "KEY2Touchpad";
    private static final int PAD_SOURCES = InputDevice.SOURCE_TOUCH_NAVIGATION | InputDevice.SOURCE_TOUCHPAD;
    /** Touch pad units are ~21 per mm; this much movement before anything happens (about 1.5 mm). */
    private static final float SLOP = 32f;
    /** A touch that starts this soon after a key press belongs to typing. */
    private static final long TYPING_GUARD_MS = 300;
    private static final long TAP_MS = 280, CLICK_DELAY_MS = 110, DOUBLE_SPEED_MS = 400;
    /** Text cursor: pad units per character and per line. */
    private static final float TEXT_STEP_X = 55f, TEXT_STEP_Y = 110f;
    /** Two-finger scrolling: pad units per wheel notch (a notch scrolls about 64 dp), when there is no virtual touch screen. */
    private static final float WHEEL_STEP = 70f;
    /** Two-finger scrolling with the virtual finger: screen pixels per pad unit. */
    private static final float DRAG_SCALE = 1.7f;
    private static final String DEBUG_MOUSE = "io.github.moooooomin.key2toolkit.DEBUG_MOUSE";
    /** Privacy shade: pad units for the band to cross the whole screen (about a slide over the keyboard and a half). */
    private static final float SHADE_UNITS = 1100f;

    private static TouchpadService running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PointerOverlay pointer;
    private MouseBridge mouse;
    private android.content.BroadcastReceiver debugReceiver;

    private int mode;
    private float cursorScale;
    private boolean keyboardShown;
    private boolean speedDown, shiftDown, otherKeyWithSpeed;
    private long lastKeyDownMs, speedDownMs, lastSpeedTapMs;
    private int sources = -1, observed = -1;

    // The current touch on the pad.
    private boolean touching, moved, ignoring, longPressed, twoFingers, toldNoWheel;
    private float downX, downY, lastX, lastY, textAccX, textAccY, speed, mouseAccX, mouseAccY, wheelAccX, wheelAccY;
    // The virtual finger of two-finger scrolling: down or not, and where it is on the screen.
    private boolean fingerDown;
    private float fingerX, fingerY;
    private long downMs, lastMoveMs;
    private int action;   // what this touch does once it moves
    private static final int ACT_NONE = 0, ACT_CURSOR = 2, ACT_TEXT = 3, ACT_WHEEL = 4, ACT_SHADE = 5;
    /** The pad is taken to move the privacy shade's band. */
    private boolean shadeTaken;

    private final Runnable click = this::click;
    private final Runnable longPress = this::longPress;

    /** The running service, or null; the tile and settings use it to apply a new mode at once. */
    static TouchpadService running() {
        return running;
    }

    /** The privacy shade came up or went away, or its touch pad setting changed. */
    public static void shadeChanged() {
        TouchpadService s = running;
        if (s != null) s.handler.post(s::updateSources);
    }

    /** The privacy shade is up and set to move with the pad: the pad moves its band and does nothing else. */
    private boolean shadeMode() {
        return io.github.moooooomin.key2toolkit.shade.PrivacyShade.shown()
                && io.github.moooooomin.key2toolkit.shade.PrivacyShade.padMoves(this);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        running = this;
        pointer = new PointerOverlay(this);
        mouse = new MouseBridge(this, this);
        mouse.start();
        ToolkitPrefs.get(this).registerOnSharedPreferenceChangeListener(this);
        registerDebugReceiver();
        io.github.moooooomin.key2toolkit.actions.GlobalActions.register(this);
        loadPrefs();
        refreshKeyboard();
        updateSources();
        TouchpadTile.requestUpdate(this);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        running = null;
        ToolkitPrefs.get(this).unregisterOnSharedPreferenceChangeListener(this);
        io.github.moooooomin.key2toolkit.actions.GlobalActions.unregister(this);
        handler.removeCallbacksAndMessages(null);
        if (pointer != null) pointer.remove();
        if (mouse != null) mouse.stop();
        if (debugReceiver != null) {
            unregisterReceiver(debugReceiver);
            debugReceiver = null;
        }
        TouchpadTile.requestUpdate(this);
        return super.onUnbind(intent);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        if (key != null && key.startsWith("touchpad_")) {
            loadPrefs();
            updateSources();
        } else if (io.github.moooooomin.key2toolkit.shade.PrivacyShade.PAD.equals(key)) {
            updateSources();
        }
    }

    @Override
    public void onMouseReadyChanged(boolean ready) {
        if (ready) {
            pointer.remove();   // the phone draws its own pointer now
        }
    }

    /** True when the virtual mouse is there (Shizuku); otherwise the on-screen arrow is used. */
    private boolean realMouse() {
        return mouse != null && mouse.ready();
    }

    /** Debug builds: adb shell am broadcast -a ...DEBUG_MOUSE --ei dx 50 --ei wheel -1 (tests the mouse without touching the pad). */
    private void registerDebugReceiver() {
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0 || Build.VERSION.SDK_INT < 33) {
            return;
        }
        debugReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, Intent intent) {
                Log.d(TAG, "debug mouse: ready " + realMouse() + " shizuku " + MouseBridge.shizukuRunning()
                        + " permitted " + MouseBridge.permitted());
                if (intent.getBooleanExtra("click", false)) {
                    click();
                    return;
                }
                int drag = intent.getIntExtra("drag", 0);   // pad units, as if two fingers slid this far down (negative: up)
                if (drag != 0) {
                    fingerDown = false;
                    wheelAccX = wheelAccY = 0f;
                    for (int i = 1; i <= 20; i++) {
                        final boolean last = i == 20;
                        handler.postDelayed(() -> {
                            dragFinger(0f, drag / 20f);
                            if (last) liftFinger();
                        }, i * 16L);
                    }
                    return;
                }
                mouse.report(intent.getIntExtra("buttons", 0), intent.getIntExtra("dx", 0), intent.getIntExtra("dy", 0),
                        intent.getIntExtra("wheel", 0), intent.getIntExtra("pan", 0));
            }
        };
        // Only senders holding DUMP (adb shell) can reach it; other apps can't move the mouse.
        registerReceiver(debugReceiver, new android.content.IntentFilter(DEBUG_MOUSE), android.Manifest.permission.DUMP, null,
                RECEIVER_EXPORTED);
    }

    private void loadPrefs() {
        mode = TouchpadPrefs.mode(this);
        cursorScale = TouchpadPrefs.cursorScale(this);
        if (mode != TouchpadPrefs.MODE_CURSOR && pointer != null) {
            pointer.hide();
        }
    }

    // ----- what the service listens to -----

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        int type = event.getEventType();
        if (type == AccessibilityEvent.TYPE_WINDOWS_CHANGED || type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            refreshKeyboard();
        }
    }

    @Override
    public void onInterrupt() {
        speedDown = false;
        shiftDown = false;
    }

    private void refreshKeyboard() {
        boolean shown = false;
        try {
            List<AccessibilityWindowInfo> windows = getWindows();
            for (AccessibilityWindowInfo w : windows) {
                if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                    shown = true;
                    break;
                }
            }
        } catch (RuntimeException e) {
            shown = false;
        }
        if (shown != keyboardShown) {
            keyboardShown = shown;
            updateSources();
        }
    }

    /**
     * Takes the touch pad only when this service has something to do with it: the cursor mode
     * (not while typing), or the Speed key or Shift held while typing (text cursor, selection). (Handing a two-finger
     * touch back to the phone by only watching it doesn't make the phone scroll: it never saw the
     * first finger go down.)
     */
    private void updateSources() {
        boolean shade = shadeMode();
        boolean cursor = !shade && mode == TouchpadPrefs.MODE_CURSOR && !keyboardShown;
        boolean take = shade ? !keyboardShown || speedDown : cursor || (keyboardShown && (speedDown || shiftDown));
        shadeTaken = shade && take;
        int want = take ? PAD_SOURCES : 0;
        int watch = 0;
        if (!cursor && pointer != null) {
            pointer.hide();
        }
        if (mouse != null) {
            mouse.setWanted(cursor || (shade && !keyboardShown));   // (the shade: for two-finger scrolling)
        }
        if ((want == sources && watch == observed) || Build.VERSION.SDK_INT < 34) {
            return;
        }
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) {
            return;
        }
        try {
            info.setMotionEventSources(want);
            if (Build.VERSION.SDK_INT >= 35) {
                setObserved(info, watch);
            }
            setServiceInfo(info);
            sources = want;
            observed = watch;
            Log.i(TAG, "touch pad " + (want == 0 ? "left to the system" : watch != 0 ? "watched" : "taken")
                    + " (mode " + mode + ", keyboard " + keyboardShown + ", speed " + speedDown + ", shade " + shadeTaken + ")");
        } catch (RuntimeException e) {
            Log.w(TAG, "motion event sources " + want + "/" + watch + " refused", e);
        }
    }

    /**
     * AccessibilityServiceInfo#setObservedMotionEventSources (Android 15, not in the public SDK
     * stubs yet): events from these sources reach the service and still go on to the system.
     */
    private static void setObserved(AccessibilityServiceInfo info, int sources) {
        try {
            AccessibilityServiceInfo.class.getMethod("setObservedMotionEventSources", int.class).invoke(info, sources);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w(TAG, "observed motion event sources unavailable", e);
        }
    }

    // ----- keys: the Speed key, and typing that touches the pad -----

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        long now = SystemClock.uptimeMillis();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (code == ToolkitPrefs.speedKey(this)) {
            if (down && event.getRepeatCount() == 0) {
                speedDown = true;
                speedDownMs = now;
                otherKeyWithSpeed = false;
                updateSources();
            } else if (!down) {
                speedDown = false;
                updateSources();
                boolean alone = !otherKeyWithSpeed && now - speedDownMs < 300;
                if (alone && now - lastSpeedTapMs < DOUBLE_SPEED_MS) {
                    lastSpeedTapMs = 0;
                    if (shadeMode()) {
                        Toast.makeText(this, Tr.t("프라이버시 셰이드가 켜져 있는 동안 터치패드는 한 손가락으로 띠를 옮기고 두 손가락으로 스크롤합니다"),
                                Toast.LENGTH_LONG).show();
                    } else {
                        toggleMode();
                    }
                } else {
                    lastSpeedTapMs = alone ? now : 0;
                }
            }
            return false;   // the Speed key always reaches apps too
        }
        if (code == KeyEvent.KEYCODE_SHIFT_LEFT || code == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            if (shiftDown != down) {
                shiftDown = down;
                updateSources();   // Shift + slide while typing selects text
            }
            return false;
        }
        if (down) {
            lastKeyDownMs = now;
            lastSpeedTapMs = 0;
            if (speedDown) otherKeyWithSpeed = true;
            if (touching && !moved) {
                ignoring = true;   // this touch was a key press
            }
            handler.removeCallbacks(click);
            handler.removeCallbacks(longPress);
        }
        return false;
    }

    private void toggleMode() {
        int next = mode == TouchpadPrefs.MODE_CURSOR ? TouchpadPrefs.MODE_SYSTEM : TouchpadPrefs.MODE_CURSOR;
        TouchpadPrefs.setMode(this, next);   // the listener applies it
        Toast.makeText(this, next == TouchpadPrefs.MODE_CURSOR ? Tr.t("터치패드: 커서") : Tr.t("터치패드: 기본 (스크롤)"), Toast.LENGTH_SHORT).show();
        if (next == TouchpadPrefs.MODE_CURSOR && !keyboardShown) {
            handler.postDelayed(() -> {
                if (!realMouse()) pointer.show();
            }, 300);
        }
        TouchpadTile.requestUpdate(this);
    }

    // ----- the touch pad -----

    @Override
    public void onMotionEvent(MotionEvent event) {
        try {
            handleMotion(event);
        } catch (RuntimeException e) {
            Log.w(TAG, "touch pad event failed", e);
        }
    }

    private void handleMotion(MotionEvent e) {
        long now = SystemClock.uptimeMillis();
        int masked = e.getActionMasked();
        switch (masked) {
            case MotionEvent.ACTION_DOWN: {
                touching = true;
                moved = false;
                longPressed = false;
                action = ACT_NONE;
                downX = lastX = e.getX();
                downY = lastY = e.getY();
                downMs = lastMoveMs = now;
                textAccX = textAccY = 0f;
                speed = 0f;
                wheelAccX = wheelAccY = 0f;
                twoFingers = false;
                if (fingerDown) liftFinger();
                ignoring = now - lastKeyDownMs < TYPING_GUARD_MS;
                handler.removeCallbacks(click);
                if (shadeTaken != shadeMode()) updateSources();   // the shade went away without telling (its service stopped)
                if (!ignoring && mode == TouchpadPrefs.MODE_CURSOR && !keyboardShown && !speedDown && !shadeTaken) {
                    handler.postDelayed(longPress, ViewConfiguration.getLongPressTimeout() + 150L);
                }
                break;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                handler.removeCallbacks(longPress);
                longPressed = false;
                if (!keyboardShown && !ignoring && (shadeTaken || mode == TouchpadPrefs.MODE_CURSOR)) {
                    // Two fingers: scroll with the mouse wheel (the cursor mode, and the shade's band on one finger).
                    twoFingers = true;
                    moved = true;
                    action = ACT_WHEEL;
                    if (!realMouse() && !toldNoWheel) {
                        toldNoWheel = true;
                        Toast.makeText(this, Tr.t("두 손가락 스크롤은 Shizuku가 켜져 있어야 합니다"), Toast.LENGTH_SHORT).show();
                    }
                } else if (!moved) {
                    ignoring = true;
                }
                break;
            case MotionEvent.ACTION_MOVE: {
                if (!touching) return;
                float x = e.getX(), y = e.getY();
                float dx = x - lastX, dy = y - lastY;
                lastX = x;
                lastY = y;
                if (ignoring) return;
                if (!moved) {
                    if (Math.hypot(x - downX, y - downY) < SLOP) return;
                    if (now - lastKeyDownMs < TYPING_GUARD_MS) {
                        ignoring = true;
                        return;
                    }
                    moved = true;
                    longPressed = false;   // rested, then moved on: just move
                    handler.removeCallbacks(longPress);
                    startAction();
                    dx = x - downX;
                    dy = y - downY;
                }
                continueAction(dx, dy, Math.max(1L, now - lastMoveMs));
                lastMoveMs = now;
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                boolean up = masked == MotionEvent.ACTION_UP;
                handler.removeCallbacks(longPress);
                boolean cursorTouch = up && !moved && !twoFingers && !ignoring && mode == TouchpadPrefs.MODE_CURSOR
                        && !keyboardShown && !speedDown && !shadeTaken;
                if (cursorTouch && longPressed) {
                    handler.postDelayed(this::sendLongPress, CLICK_DELAY_MS);
                } else if (cursorTouch && now - downMs < TAP_MS) {
                    handler.postDelayed(click, CLICK_DELAY_MS);   // cancelled if a key press turns up
                }
                if (fingerDown) {
                    liftFinger();   // the app flings if the fingers were still moving
                }
                touching = false;
                moved = false;
                longPressed = false;
                break;
            }
            default:
                break;
        }
    }

    private void startAction() {
        if (speedDown) {
            otherKeyWithSpeed = true;   // Speed + slide: not a Speed key tap
        }
        if (shadeTaken) {
            action = ACT_SHADE;
        } else if (keyboardShown) {
            action = speedDown || shiftDown ? ACT_TEXT : ACT_NONE;   // (Shift: the move extends the selection)
        } else if (mode == TouchpadPrefs.MODE_CURSOR) {
            action = ACT_CURSOR;
        } else {
            action = ACT_NONE;
        }
    }

    private void continueAction(float dx, float dy, long dtMs) {
        switch (action) {
            case ACT_CURSOR: {
                // Pointer acceleration from the finger's speed (pad units per ms), smoothed so one
                // uneven event doesn't make the pointer jump.
                float v = (float) Math.hypot(dx, dy) / dtMs;
                speed += (v - speed) * 0.35f;
                float gain = cursorScale * (0.6f + Math.min(2.4f, speed * 1.6f));
                if (realMouse()) {
                    // Mouse counts; the phone adds its own pointer speed on top.
                    mouseAccX += dx * gain * 0.8f;
                    mouseAccY += dy * gain * 0.8f;
                    int mx = (int) mouseAccX, my = (int) mouseAccY;
                    if (mx != 0 || my != 0) {
                        mouseAccX -= mx;
                        mouseAccY -= my;
                        mouse.report(0, mx, my, 0, 0);
                    }
                } else {
                    pointer.moveBy(dx * gain, dy * gain);
                }
                break;
            }
            case ACT_WHEEL: {
                if (mouse.hasTouch()) {
                    dragFinger(dx, dy);
                    break;
                }
                // Content follows the fingers, as on the touch screen: fingers down = scroll up.
                wheelAccX += dx;
                wheelAccY += dy;
                int notchesY = (int) (wheelAccY / WHEEL_STEP), notchesX = (int) (wheelAccX / WHEEL_STEP);
                if (notchesY != 0 || notchesX != 0) {
                    wheelAccY -= notchesY * WHEEL_STEP;
                    wheelAccX -= notchesX * WHEEL_STEP;
                    mouse.report(0, 0, 0, notchesY, -notchesX);
                }
                break;
            }
            case ACT_SHADE:
                io.github.moooooomin.key2toolkit.shade.PrivacyShade.moveBand(dy / SHADE_UNITS);
                break;
            case ACT_TEXT:
                textAccX += dx;
                textAccY += dy;
                while (Math.abs(textAccX) >= TEXT_STEP_X) {
                    moveTextCursor(textAccX > 0, AccessibilityNodeInfo.MOVEMENT_GRANULARITY_CHARACTER);
                    textAccX -= Math.signum(textAccX) * TEXT_STEP_X;
                }
                while (Math.abs(textAccY) >= TEXT_STEP_Y) {
                    moveTextCursor(textAccY > 0, AccessibilityNodeInfo.MOVEMENT_GRANULARITY_LINE);
                    textAccY -= Math.signum(textAccY) * TEXT_STEP_Y;
                }
                break;
            default:
                break;
        }
    }

    /**
     * Two-finger scrolling with the virtual touch screen: a finger is put down on the screen once
     * the fingers move (low on the screen for an upward slide, high for a downward one, so there is
     * room) and follows them; it is put down again in the middle if it runs out of screen.
     */
    private void dragFinger(float dx, float dy) {
        android.graphics.Rect b = pointer.screen();
        int w = b.width(), h = b.height();
        if (!fingerDown) {
            wheelAccX += dx;
            wheelAccY += dy;
            if (Math.hypot(wheelAccX, wheelAccY) < 12f) {
                return;
            }
            boolean vertical = Math.abs(wheelAccY) >= Math.abs(wheelAccX);
            fingerX = vertical ? w * 0.5f : (wheelAccX < 0 ? w * 0.8f : w * 0.2f);
            fingerY = !vertical ? h * 0.5f : (wheelAccY < 0 ? h * 0.75f : h * 0.25f);
            mouse.touch(true, fingerX, fingerY, w, h);
            fingerDown = true;
            dx = wheelAccX;
            dy = wheelAccY;
        }
        float nx = fingerX + dx * DRAG_SCALE, ny = fingerY + dy * DRAG_SCALE;
        if (nx < w * 0.06f || nx > w * 0.94f || ny < h * 0.08f || ny > h * 0.92f) {
            // Out of room: lift without a fling and start again in the middle.
            mouse.touch(true, fingerX, fingerY, w, h);
            mouse.touch(false, fingerX, fingerY, w, h);
            fingerX = w * 0.5f;
            fingerY = h * 0.5f;
            mouse.touch(true, fingerX, fingerY, w, h);
            return;
        }
        fingerX = nx;
        fingerY = ny;
        mouse.touch(true, fingerX, fingerY, w, h);
    }

    private void liftFinger() {
        android.graphics.Rect b = pointer.screen();
        mouse.touch(false, fingerX, fingerY, b.width(), b.height());
        fingerDown = false;
    }

    private void moveTextCursor(boolean forward, int granularity) {
        AccessibilityNodeInfo node = findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (node == null) {
            return;
        }
        Bundle args = new Bundle();
        args.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_MOVEMENT_GRANULARITY_INT, granularity);
        args.putBoolean(AccessibilityNodeInfo.ACTION_ARGUMENT_EXTEND_SELECTION_BOOLEAN, shiftDown);
        node.performAction(forward ? AccessibilityNodeInfo.ACTION_NEXT_AT_MOVEMENT_GRANULARITY
                : AccessibilityNodeInfo.ACTION_PREVIOUS_AT_MOVEMENT_GRANULARITY, args);
    }

    // ----- clicks at the pointer (sent after the finger lifts: Android cancels a gesture injected
    // while the touch pad is still sending events) -----

    private void click() {
        if (mode != TouchpadPrefs.MODE_CURSOR || shadeTaken || SystemClock.uptimeMillis() - lastKeyDownMs < TYPING_GUARD_MS) {
            return;
        }
        if (realMouse()) {
            mouse.report(1, 0, 0, 0, 0);
            handler.postDelayed(() -> mouse.report(0, 0, 0, 0, 0), 40);
            return;
        }
        if (!pointer.isShown()) {
            pointer.show();   // the first tap after the pointer faded out only brings it back
            return;
        }
        tapAt(pointer.x(), pointer.y(), 40);
        pointer.pulse();
        pointer.show();
    }

    /** The finger rested long enough: show it on the pointer now, press when it lifts. */
    private void longPress() {
        if (!touching || moved || ignoring || mode != TouchpadPrefs.MODE_CURSOR || keyboardShown || shadeTaken) {
            return;
        }
        longPressed = true;
        if (!realMouse()) {
            pointer.show();
            pointer.pulse();
        }
    }

    private void sendLongPress() {
        if (SystemClock.uptimeMillis() - lastKeyDownMs < TYPING_GUARD_MS) {
            return;
        }
        if (realMouse()) {
            mouse.report(1, 0, 0, 0, 0);
            handler.postDelayed(() -> mouse.report(0, 0, 0, 0, 0), ViewConfiguration.getLongPressTimeout() + 250L);
            return;
        }
        tapAt(pointer.x(), pointer.y(), ViewConfiguration.getLongPressTimeout() + 250L);
        pointer.show();
    }

    private void tapAt(float x, float y, long durationMs) {
        Path path = new Path();
        path.moveTo(x, y);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, durationMs)).build(), null, null);
    }
}
