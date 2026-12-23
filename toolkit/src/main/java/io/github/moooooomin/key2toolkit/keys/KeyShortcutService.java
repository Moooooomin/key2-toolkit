package io.github.moooooomin.key2toolkit.keys;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.util.SparseArray;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.List;
import java.util.Map;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.macro.MacroRunner;
import io.github.moooooomin.key2toolkit.macro.MacroStore;
import io.github.moooooomin.key2toolkit.shade.AutoShade;
import io.github.moooooomin.key2toolkit.text.TextInserter;
import io.github.moooooomin.key2toolkit.command.CommandActivity;
import io.github.moooooomin.key2toolkit.lang.LangSwitch;
import io.github.moooooomin.key2toolkit.touchpad.KeyInjector;
import io.github.moooooomin.key2.common.Tr;

/**
 * The toolkit's keys, in this order:
 * <ol>
 *   <li>the Korean/English key (Shift + Space or a key of your choice, see {@link LangSwitch});</li>
 *   <li>Speed key shortcuts: hold Speed and press a letter to open that letter's app from anywhere;
 *       Speed + Space opens the command palette; Speed + Sym (or the key set in the privacy shade's
 *       settings) shows or hides the privacy shade;</li>
 *   <li>the PC key layer: hold the layer key (Sym) and press a key to send Esc, Tab, arrows, … in
 *       the apps where it is on ({@link AppKeys#PC}; needs Shizuku to send keys);</li>
 *   <li>remapped keys, and sticky Shift / Alt ({@link KeyTweaks}; Shizuku);</li>
 *   <li>single keys while nothing is being typed: Space = one screen down, T = top, … in the apps
 *       where they are on ({@link AppKeys#SINGLE}).</li>
 * </ol>
 * Keys without a job here pass through untouched. To know which app is in front, whether a keyboard
 * is open and what to scroll, the service looks at the window structure when such a key is pressed;
 * nothing is kept or sent anywhere.
 */
public class KeyShortcutService extends AccessibilityService {

    private static final int STICKY_NONE = 0, STICKY_ONCE = 1, STICKY_LOCKED = 2;
    /** A modifier pressed and let go within this long, with no other key, is a tap. */
    private static final long TAP_MS = 350;
    /** The layer key let go within this long, with no other key, keeps its own meaning. */
    private static final long LAYER_TAP_MS = 500;

    private boolean speedDown;
    /** The Korean/English key went down here; its key up is swallowed too. */
    private int langConsumed = KeyEvent.KEYCODE_UNKNOWN;
    private boolean toldNoPermission, toldNoShizuku;

    /** Hold the Speed key alone this long (not typing) for Peek. */
    private static final long PEEK_MS = 700;

    private KeyInjector injector;
    private io.github.moooooomin.key2toolkit.peek.PeekOverlay peek;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable peekNow = this::showPeek;
    private Scroller scroller;
    private StickyBadge badge;
    private boolean keyboardShown;

    // The layer key held: its keys.
    private boolean layerDown, layerUsed;
    private long layerDownMs;
    private Map<Integer, String> layerMap;

    // Sticky modifiers.
    private int stickyShift, stickyAlt;
    private boolean shiftTap, altTap;
    private long shiftDownMs, altDownMs;

    /** Keys whose down this service swallowed: what to do with their repeats and key up. */
    private final SparseArray<Held> held = new SparseArray<>();

    /** A swallowed key: the key sent in its place (0: none), its meta state, a modifier around it, an action to repeat. */
    private static final class Held {
        final int out, meta, modifier, device, scan;
        /** Run when the key is let go (a scroll: by then the finger is off the touch pad, which would cancel a drag). */
        String upAction;
        final String repeatAction;

        Held(int out, int meta, int modifier, String repeatAction) {
            this(out, meta, modifier, repeatAction, KeyCharacterMap.VIRTUAL_KEYBOARD, 0);
        }

        Held(int out, int meta, int modifier, String repeatAction, int device, int scan) {
            this.device = device;
            this.scan = scan;
            this.out = out;
            this.meta = meta;
            this.modifier = modifier;
            this.repeatAction = repeatAction;
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event.getDeviceId() == KeyCharacterMap.VIRTUAL_KEYBOARD) {
            return false;   // sent by us (or another tool): already handled
        }
        int code = event.getKeyCode();
        if (debugReceiver != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0 && !event.isPrintingKey()) {
            // Debug builds: which code a special key (Sym, $, …) sends; letters and what is typed are never logged.
            android.util.Log.i("KEY2Keys", "key " + KeyEvent.keyCodeToString(code) + " scan " + event.getScanCode() + " device " + event.getDeviceId());
        }
        int expected = sentAsKeyboard.get(code);
        if (expected > 0) {
            sentAsKeyboard.put(code, expected - 1);
            return false;   // a key we gave back to the keyboard app, as if from the built-in keyboard
        }
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        Held h = held.get(code);
        if (h != null) {
            if (!down) {
                held.remove(code);
                if (h.upAction != null) perform(h.upAction);
                if (h.out != 0) send(KeyEvent.ACTION_UP, h.out, h.meta, 0, h.device, h.scan);
                if (h.modifier != 0) send(KeyEvent.ACTION_UP, h.modifier, 0, 0, h.device, 0);
            } else if (event.getRepeatCount() > 0) {
                if (h.out != 0) send(KeyEvent.ACTION_DOWN, h.out, h.meta, event.getRepeatCount(), h.device, h.scan);
                else if (h.repeatAction != null) perform(h.repeatAction);
            }
            return true;
        }
        if (down && event.getRepeatCount() == 0 && !KeyEvent.isModifierKey(code) && macros.running()) {
            macros.cancel();   // any key stops it (and still does what it does)
        }
        if (langKey(event)) {
            return true;
        }
        trackModifierTaps(event);
        if (code == ToolkitPrefs.speedKey(this)) {
            speedDown = down;
            if (down && event.getRepeatCount() == 0) SharedShortcuts.refresh(this);
            if (down && event.getRepeatCount() == 0 && KeyTweaks.peek(this) && !typing()) {
                handler.postDelayed(peekNow, PEEK_MS);
            } else if (!down) {
                hidePeek();
            }
            return false;   // the Speed key itself always passes through
        }
        if (down) hidePeek();   // another key: Speed + letter, not Peek
        if (speedDown) {
            return speedKey(event);
        }
        return layer(event) || remap(event) || sticky(event) || single(event);
    }

    // ----- Speed key shortcuts -----

    private boolean speedKey(KeyEvent event) {
        int code = event.getKeyCode();
        int shadeKey = io.github.moooooomin.key2toolkit.shade.PrivacyShade.shortcutKey(this);
        if (shadeKey != 0 && code == shadeKey) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                io.github.moooooomin.key2toolkit.shade.PrivacyShade.toggle(this);
            }
            return true;
        }
        if (code == KeyEvent.KEYCODE_SPACE) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                startActivity(new Intent(this, CommandActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            }
            return true;
        }
        if (code < KeyEvent.KEYCODE_A || code > KeyEvent.KEYCODE_Z) {
            return false;
        }
        char letter = (char) ('a' + (code - KeyEvent.KEYCODE_A));
        LetterShortcuts.Shortcut shortcut = SharedShortcuts.lookup(this, letter);
        if (shortcut == null) {
            return false;   // no shortcut: Ctrl + letter keeps working in apps (copy, paste, …)
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            try {
                startActivity(shortcut.toIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, shortcut.label + Tr.t("을(를) 열 수 없습니다"), Toast.LENGTH_SHORT).show();
            }
        }
        return true;
    }

    // ----- Peek: the newest notifications while the Speed key is held -----

    private void showPeek() {
        if (!speedDown) return;
        if (peek == null) peek = new io.github.moooooomin.key2toolkit.peek.PeekOverlay(this);
        // On the lock screen only which apps have how many: the overlay shows above it, without unlocking.
        android.app.KeyguardManager keyguard = getSystemService(android.app.KeyguardManager.class);
        boolean locked = keyguard == null || keyguard.isKeyguardLocked();
        peek.show(peekRows(io.github.moooooomin.key2toolkit.hub.HubStore.items(), locked), peekEmptyText());
    }

    private void hidePeek() {
        handler.removeCallbacks(peekNow);
        if (peek != null) peek.hide();
    }

    /**
     * The newest notifications from the keyboard Hub (empty when it is off). {@code locked}: one line
     * per app with the number of its notifications, no title or text.
     */
    public static java.util.List<io.github.moooooomin.key2toolkit.peek.PeekOverlay.Row> peekRows(
            java.util.List<io.github.moooooomin.key2toolkit.hub.HubItem> items, boolean locked) {
        java.util.List<io.github.moooooomin.key2toolkit.peek.PeekOverlay.Row> rows = new java.util.ArrayList<>();
        if (locked) {
            java.util.Map<String, Integer> counts = new java.util.HashMap<>();
            for (io.github.moooooomin.key2toolkit.hub.HubItem item : items) counts.merge(item.pkg, 1, Integer::sum);
            for (io.github.moooooomin.key2toolkit.hub.HubItem item : items) {   // newest first
                Integer n = counts.remove(item.pkg);
                if (n == null) continue;   // this app has its line already
                rows.add(new io.github.moooooomin.key2toolkit.peek.PeekOverlay.Row(item.pkg, item.appLabel, null,
                        String.format(java.util.Locale.ROOT, Tr.t("알림 %d개"), n), item.when));
                if (rows.size() >= 5) break;
            }
            return rows;
        }
        for (io.github.moooooomin.key2toolkit.hub.HubItem item : items) {
            rows.add(new io.github.moooooomin.key2toolkit.peek.PeekOverlay.Row(item.pkg, item.appLabel, item.title, item.text, item.when));
            if (rows.size() >= 5) break;
        }
        return rows;
    }

    private String peekEmptyText() {
        if (!io.github.moooooomin.key2toolkit.hub.HubStore.enabled(this)) {
            return io.github.moooooomin.key2.common.Tr.t("툴킷에서 '키보드 허브'를 켜면 여기서 최근 알림을 봅니다");
        }
        return io.github.moooooomin.key2toolkit.hub.HubStore.connected()
                ? io.github.moooooomin.key2.common.Tr.t("새 알림이 없습니다")
                : io.github.moooooomin.key2.common.Tr.t("툴킷의 알림 접근을 허용해 주세요");
    }

    // ----- the Korean/English key -----

    /** The Korean/English key: switch the keyboard's language and keep the key from apps. */
    private boolean langKey(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (!down && code == langConsumed) {
            langConsumed = KeyEvent.KEYCODE_UNKNOWN;
            return true;
        }
        int mode = LangSwitch.mode(this);
        boolean shift = event.isShiftPressed() || (code == KeyEvent.KEYCODE_SPACE && stickyShift != STICKY_NONE);
        boolean match = (mode == LangSwitch.KEY_SHIFT_SPACE && code == KeyEvent.KEYCODE_SPACE && shift && !speedDown)
                || (mode == LangSwitch.KEY_SINGLE && code == LangSwitch.keyCode(this));
        if (!match || !down) {
            return false;
        }
        if (!typing()) {
            return false;   // not typing: Shift + Space may scroll up instead (single keys)
        }
        if (event.getRepeatCount() > 0) {
            return true;
        }
        if (!LangSwitch.toggle(this)) {
            if (!toldNoPermission) {
                toldNoPermission = true;
                Toast.makeText(this, Tr.t("한/영 전환 키: 툴킷의 '한/영 전환 키'에서 권한을 받아 주세요"), Toast.LENGTH_LONG).show();
            }
            return false;
        }
        if (stickyShift == STICKY_ONCE) setSticky(STICKY_NONE, stickyAlt);
        langConsumed = code;
        return true;
    }

    // ----- the PC key layer -----

    private boolean layer(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (code == AppKeys.layerKey(this)) {
            if (down) {
                if (event.getRepeatCount() > 0) return layerDown;
                String pkg = foregroundPackage();
                if (isOwnApp(pkg) || !AppKeys.activeIn(this, pkg, AppKeys.PC)) return false;   // (own app: keys can be picked)
                if (!injector.ready()) {
                    return false;   // no Shizuku: Sym keeps its normal meaning (the settings say why)
                }
                layerDown = true;
                layerUsed = false;
                layerDownMs = event.getEventTime();
                layerMap = AppKeys.effectiveMap(this, pkg, AppKeys.PC);
                return true;
            }
            if (!layerDown) return false;
            layerDown = false;
            if (!layerUsed && event.getEventTime() - layerDownMs < LAYER_TAP_MS) {
                // Tapped alone: its own meaning (e.g. Sym's symbol menu), as if from the built-in keyboard.
                send(KeyEvent.ACTION_DOWN, code, 0, 0, event.getDeviceId(), event.getScanCode());
                send(KeyEvent.ACTION_UP, code, 0, 0, event.getDeviceId(), event.getScanCode());
            }
            return true;
        }
        if (!layerDown || KeyEvent.isModifierKey(code)) {
            return false;   // Shift/Alt pass, so Shift + layer + Tab sends Shift + Tab
        }
        if (!down) {
            return true;
        }
        layerUsed = true;
        String action = layerMap.get(code | (event.isShiftPressed() ? AppKeys.SHIFT : 0));
        if (action == null && event.isShiftPressed()) action = layerMap.get(code);
        start(code, action, event);
        return true;
    }

    // ----- remapped keys and sticky modifiers -----

    private boolean remap(KeyEvent event) {
        int code = event.getKeyCode();
        String to = KeyTweaks.remaps(this).get(code);
        if (to == null || event.getAction() != KeyEvent.ACTION_DOWN || KeyTweaks.protectedKey(code)
                || isOwnApp(foregroundPackage())) return false;   // (own app: keys can be picked)
        if (!injector.ready()) {
            tellNoShizuku();
            return false;
        }
        if (KeyTweaks.TO_SHIFT.equals(to) || KeyTweaks.TO_ALT.equals(to)) {
            boolean shift = KeyTweaks.TO_SHIFT.equals(to);
            int now = shift ? stickyShift : stickyAlt;
            int next = now == STICKY_NONE ? STICKY_ONCE : now == STICKY_ONCE ? STICKY_LOCKED : STICKY_NONE;
            setSticky(shift ? next : stickyShift, shift ? stickyAlt : next);
            held.put(code, new Held(0, 0, 0, null));
            return true;
        }
        start(code, to, event);
        return true;
    }

    /** Notices Shift / Alt being tapped alone (never swallows them). */
    private void trackModifierTaps(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        boolean shift = code == KeyEvent.KEYCODE_SHIFT_LEFT || code == KeyEvent.KEYCODE_SHIFT_RIGHT;
        boolean alt = code == KeyEvent.KEYCODE_ALT_LEFT || code == KeyEvent.KEYCODE_ALT_RIGHT;
        if (!shift && !alt) {
            if (down) shiftTap = altTap = false;
            return;
        }
        if (down) {
            if (event.getRepeatCount() > 0) return;
            if (shift) {
                shiftTap = true;
                shiftDownMs = event.getEventTime();
            } else {
                altTap = true;
                altDownMs = event.getEventTime();
            }
            return;
        }
        boolean tapped = shift ? shiftTap && event.getEventTime() - shiftDownMs < TAP_MS
                : altTap && event.getEventTime() - altDownMs < TAP_MS;
        if (!tapped || !KeyTweaks.sticky(this, shift ? KeyTweaks.STICKY_SHIFT : KeyTweaks.STICKY_ALT)
                || !injector.ready() || !typing()) {
            return;
        }
        int now = shift ? stickyShift : stickyAlt;
        int next = now == STICKY_NONE ? STICKY_ONCE : now == STICKY_ONCE ? STICKY_LOCKED : STICKY_NONE;
        setSticky(shift ? next : stickyShift, shift ? stickyAlt : next);
    }

    /** A printing key while Shift / Alt is stuck: typed again with the modifier. */
    private boolean sticky(KeyEvent event) {
        if (stickyShift == STICKY_NONE && stickyAlt == STICKY_NONE) return false;
        int code = event.getKeyCode();
        if (event.getAction() != KeyEvent.ACTION_DOWN || !event.isPrintingKey() || code == KeyEvent.KEYCODE_SPACE) return false;
        if (!injector.ready() || !typing()) {
            setSticky(STICKY_NONE, STICKY_NONE);
            return false;
        }
        boolean shift = stickyShift != STICKY_NONE && !event.isShiftPressed();
        boolean alt = stickyAlt != STICKY_NONE && !event.isAltPressed();
        if (!shift && !alt) return false;
        int modifier = alt ? KeyEvent.KEYCODE_ALT_LEFT : KeyEvent.KEYCODE_SHIFT_LEFT;
        int meta = (event.getMetaState() & KeyEvent.META_SHIFT_MASK)
                | (shift ? KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON : 0)
                | (alt ? KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON : 0);
        // As if typed on the built-in keyboard (its own symbol map applies to Alt + key).
        int device = event.getDeviceId(), scan = event.getScanCode();
        if (shift && alt) send(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, meta, 0, device, 0);
        send(KeyEvent.ACTION_DOWN, modifier, meta, 0, device, 0);
        send(KeyEvent.ACTION_DOWN, code, meta, 0, device, scan);
        held.put(code, new Held(code, meta, modifier, null, device, scan));
        if (shift && alt) {
            // (rare) release the extra Shift right away: the key and Alt are released on key up
            send(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0, 0, device, 0);
        }
        setSticky(stickyShift == STICKY_ONCE ? STICKY_NONE : stickyShift, stickyAlt == STICKY_ONCE ? STICKY_NONE : stickyAlt);
        return true;
    }

    /** Keys we sent as if from the built-in keyboard, still to come back through here (let them pass). */
    private final android.util.SparseIntArray sentAsKeyboard = new android.util.SparseIntArray();

    /** Sends a key; one marked as from a real keyboard is let through when it comes back to this service. */
    private void send(int action, int keyCode, int meta, int repeat, int device, int scan) {
        if (device == KeyCharacterMap.VIRTUAL_KEYBOARD) {
            injector.key(action, keyCode, meta, repeat);
            return;
        }
        sentAsKeyboard.put(keyCode, sentAsKeyboard.get(keyCode) + 1);
        injector.keyFrom(action, keyCode, meta, repeat, device, scan);
    }

    private void setSticky(int shift, int alt) {
        if (shift == stickyShift && alt == stickyAlt) return;
        stickyShift = shift;
        stickyAlt = alt;
        if (badge == null) badge = new StickyBadge(this);
        String text = (shift == STICKY_NONE ? "" : shift == STICKY_LOCKED ? Tr.t("⇧ 고정") : "⇧")
                + (shift != STICKY_NONE && alt != STICKY_NONE ? "  " : "")
                + (alt == STICKY_NONE ? "" : alt == STICKY_LOCKED ? Tr.t("Alt 고정") : "Alt");
        badge.show(text);
    }

    // ----- single keys while not typing -----

    private boolean single(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) return false;
        if (event.isCtrlPressed() || event.isAltPressed() || event.isMetaPressed() || event.isSymPressed() || event.isFunctionPressed()) {
            return false;
        }
        if (KeyEvent.isModifierKey(event.getKeyCode()) || typing()) return false;
        String pkg = foregroundPackage();
        if (!AppKeys.activeIn(this, pkg, AppKeys.SINGLE)) return false;
        String action = AppKeys.effectiveMap(this, pkg, AppKeys.SINGLE)
                .get(event.getKeyCode() | (event.isShiftPressed() ? AppKeys.SHIFT : 0));
        if (action == null) return false;
        if (AppKeys.needsShizuku(action) && !injector.ready()) {
            tellNoShizuku();
            return false;
        }
        start(event.getKeyCode(), action, event);
        return true;
    }

    // ----- doing an action -----

    /** Starts the action for a key that went down (null: the key is just swallowed). */
    private void start(int code, String action, KeyEvent event) {
        int out = AppKeys.pcKeyCode(action);
        if (out != 0) {
            int meta = event.getMetaState() & (KeyEvent.META_SHIFT_MASK | KeyEvent.META_ALT_MASK | KeyEvent.META_CTRL_MASK);
            injector.key(KeyEvent.ACTION_DOWN, out, meta, 0);
            held.put(code, new Held(out, meta, 0, null));
            return;
        }
        boolean repeats = AppKeys.SCROLL_DOWN.equals(action) || AppKeys.SCROLL_UP.equals(action);
        Held h = new Held(0, 0, 0, repeats ? action : null);
        held.put(code, h);
        if (action == null) return;
        if (action.startsWith("scroll_") && !repeats) h.upAction = action;   // on key up (see Held.upAction)
        else perform(action);
    }

    private void perform(String action) {
        if (scroller == null) scroller = new Scroller(this);
        switch (action) {
            case AppKeys.SCROLL_PAGE_DOWN: scroller.scroll(true, true, false); break;
            case AppKeys.SCROLL_PAGE_UP: scroller.scroll(false, true, false); break;
            case AppKeys.SCROLL_DOWN: scroller.scroll(true, false, false); break;
            case AppKeys.SCROLL_UP: scroller.scroll(false, false, false); break;
            case AppKeys.SCROLL_TOP:
            case AppKeys.SCROLL_BOTTOM:
                boolean bottom = AppKeys.SCROLL_BOTTOM.equals(action);
                // Web pages jump at once on Home / End; lists ignore them and are scrolled step by step.
                if (injector != null && injector.ready()) injector.tap(bottom ? KeyEvent.KEYCODE_MOVE_END : KeyEvent.KEYCODE_MOVE_HOME, 0);
                scroller.scroll(bottom, true, true);
                break;
            case AppKeys.BACK: performGlobalAction(GLOBAL_ACTION_BACK); break;
            case AppKeys.HOME: performGlobalAction(GLOBAL_ACTION_HOME); break;
            case AppKeys.RECENTS: performGlobalAction(GLOBAL_ACTION_RECENTS); break;
            case AppKeys.NOTIFICATIONS: performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS); break;
            case AppKeys.QUICK_SETTINGS: performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS); break;
            case AppKeys.SCREENSHOT: performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT); break;
            case AppKeys.CLIPBOARD: io.github.moooooomin.key2toolkit.clip.ClipPickerActivity.open(this); break;
            default:
                List<String> steps = MacroStore.all(this).get(MacroStore.nameOf(action));
                if (steps != null) macros.run(steps);
                break;
        }
    }

    /** Runs a macro's steps; a step that can't be done ends it with a word about it. */
    private final MacroRunner macros = new MacroRunner(handler, new MacroRunner.Host() {
        @Override
        public boolean type(String text) {
            try {
                return TextInserter.insert(findFocus(AccessibilityNodeInfo.FOCUS_INPUT), text);
            } catch (RuntimeException e) {
                return false;
            }
        }

        @Override
        public boolean chord(int metaState, int keyCode) {
            if (!injector.ready()) return false;
            injector.tap(keyCode, metaState);
            return true;
        }

        @Override
        public boolean open(String pkg) {
            Intent app = getPackageManager().getLaunchIntentForPackage(pkg);
            if (app == null) return false;
            startActivity(app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        }

        @Override
        public boolean perform(String action) {
            int key = AppKeys.pcKeyCode(action);
            if (key != 0) return chord(0, key);
            KeyShortcutService.this.perform(action);
            return true;
        }
    }, () -> Toast.makeText(this, Tr.t("매크로를 끝까지 하지 못했습니다 (입력칸 · 앱 · Shizuku를 확인해 주세요)"), Toast.LENGTH_LONG).show());

    // ----- what is on screen -----

    private String foregroundPackage() {
        try {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            return root == null || root.getPackageName() == null ? null : root.getPackageName().toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private boolean isOwnApp(String pkg) {
        return getPackageName().equals(pkg);
    }

    /** True while something is being typed: a keyboard window is open or an input field has focus. */
    private boolean typing() {
        if (keyboardShown) return true;
        try {
            AccessibilityNodeInfo focus = findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            return focus != null && focus.isEditable();
        } catch (RuntimeException e) {
            return false;
        }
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
        } catch (RuntimeException ignored) {
            // keep false
        }
        keyboardShown = shown;
        if (!shown && (stickyShift != STICKY_NONE || stickyAlt != STICKY_NONE)) setSticky(STICKY_NONE, STICKY_NONE);
    }

    private void tellNoShizuku() {
        if (toldNoShizuku) return;
        toldNoShizuku = true;
        Toast.makeText(this, Tr.t("PC 키·키 바꾸기는 Shizuku가 켜져 있어야 동작합니다"), Toast.LENGTH_LONG).show();
    }

    private android.content.BroadcastReceiver debugReceiver;

    /**
     * Debug builds: adb shell am broadcast -a io.github.moooooomin.key2toolkit.DEBUG_KEYS --es action scroll_top
     * runs an action as if its key was pressed (--ei inject 63 sends a key), and logs what keys would do in the app in front.
     */
    private void registerDebugReceiver() {
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0) return;
        debugReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, Intent intent) {
                String pkg = foregroundPackage();
                android.util.Log.i("KEY2Keys", "debug: app " + pkg + " typing " + typing() + " single " + AppKeys.activeIn(KeyShortcutService.this, pkg, AppKeys.SINGLE)
                        + " pc " + AppKeys.activeIn(KeyShortcutService.this, pkg, AppKeys.PC) + " injector " + injector.ready());
                String action = intent.getStringExtra("action");
                if (action != null) perform(action);
                int tap = intent.getIntExtra("inject", 0);
                int device = intent.getIntExtra("device", -1), scan = intent.getIntExtra("scan", 0);
                if (tap != 0) {
                    send(KeyEvent.ACTION_DOWN, tap, 0, 0, device, scan);
                    send(KeyEvent.ACTION_UP, tap, 0, 0, device, scan);
                }
            }
        };
        registerReceiver(debugReceiver, new android.content.IntentFilter("io.github.moooooomin.key2toolkit.DEBUG_KEYS"),
                android.Manifest.permission.DUMP, null, RECEIVER_EXPORTED);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        registerDebugReceiver();
        io.github.moooooomin.key2toolkit.actions.GlobalActions.register(this);
        injector = KeyInjector.get(this);
        injector.acquire();
        refreshKeyboard();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        io.github.moooooomin.key2toolkit.actions.GlobalActions.unregister(this);
        if (injector != null) injector.release();
        if (badge != null) badge.hide();
        hidePeek();
        macros.cancel();
        if (scroller != null) scroller.stop();
        if (debugReceiver != null) unregisterReceiver(debugReceiver);
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        int type = event.getEventType();
        if (type == AccessibilityEvent.TYPE_WINDOWS_CHANGED || type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            refreshKeyboard();
            if (AutoShade.used(this)) AutoShade.frontIs(this, foregroundPackage());
        }
    }

    @Override
    public void onInterrupt() {
        sentAsKeyboard.clear();
        speedDown = false;
        layerDown = false;
        held.clear();
    }
}
