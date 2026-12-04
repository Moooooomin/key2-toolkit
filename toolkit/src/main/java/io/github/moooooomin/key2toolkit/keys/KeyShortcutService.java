package io.github.moooooomin.key2toolkit.keys;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.command.CommandActivity;

/**
 * Speed key shortcuts: hold the Speed key and press a letter to open that letter's app from
 * anywhere; Speed + Space opens the command palette. Also the Korean/English key (Shift + Space or a
 * key of your choice, see {@link io.github.moooooomin.key2toolkit.lang.LangSwitch}). Only those key
 * presses are looked at; everything else passes through untouched. Screen content is not read.
 */
public class KeyShortcutService extends AccessibilityService {

    private boolean speedDown;
    /** The Korean/English key went down here; its key up is swallowed too. */
    private int langConsumed = KeyEvent.KEYCODE_UNKNOWN;
    private boolean toldNoPermission;

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (langKey(event)) {
            return true;
        }
        if (code == ToolkitPrefs.speedKey(this)) {
            speedDown = event.getAction() == KeyEvent.ACTION_DOWN;
            return false;   // the Speed key itself always passes through
        }
        if (!speedDown) {
            return false;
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
                Toast.makeText(this, shortcut.label + "을(를) 열 수 없습니다", Toast.LENGTH_SHORT).show();
            }
        }
        return true;
    }

    /** The Korean/English key: switch the keyboard's language and keep the key from apps. */
    private boolean langKey(KeyEvent event) {
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (!down && code == langConsumed) {
            langConsumed = KeyEvent.KEYCODE_UNKNOWN;
            return true;
        }
        int mode = io.github.moooooomin.key2toolkit.lang.LangSwitch.mode(this);
        boolean match = (mode == io.github.moooooomin.key2toolkit.lang.LangSwitch.KEY_SHIFT_SPACE
                        && code == KeyEvent.KEYCODE_SPACE && event.isShiftPressed() && !speedDown)
                || (mode == io.github.moooooomin.key2toolkit.lang.LangSwitch.KEY_SINGLE
                        && code == io.github.moooooomin.key2toolkit.lang.LangSwitch.keyCode(this));
        if (!match || !down) {
            return false;
        }
        // Only while typing, when the 한/영 indicator can tell; otherwise always.
        Boolean typing = io.github.moooooomin.key2toolkit.ime.ImeIndicatorService.keyboardShown;
        if (Boolean.FALSE.equals(typing)) {
            return false;
        }
        if (event.getRepeatCount() > 0) {
            return true;
        }
        if (!io.github.moooooomin.key2toolkit.lang.LangSwitch.toggle(this)) {
            if (!toldNoPermission) {
                toldNoPermission = true;
                Toast.makeText(this, "한/영 전환 키: 툴킷의 '한/영 전환 키'에서 권한을 받아 주세요", Toast.LENGTH_LONG).show();
            }
            return false;
        }
        langConsumed = code;
        return true;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        io.github.moooooomin.key2toolkit.actions.GlobalActions.register(this);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        io.github.moooooomin.key2toolkit.actions.GlobalActions.unregister(this);
        return super.onUnbind(intent);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { speedDown = false; }
}
