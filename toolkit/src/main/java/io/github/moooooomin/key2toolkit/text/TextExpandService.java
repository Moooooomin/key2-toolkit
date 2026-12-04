package io.github.moooooomin.key2toolkit.text;

import android.accessibilityservice.AccessibilityService;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Text expansion: right after you type a trigger followed by a space (":웃음 "), the trigger is
 * replaced with its text. Password fields are skipped; what you type is not stored or sent.
 */
public class TextExpandService extends AccessibilityService {

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        io.github.moooooomin.key2toolkit.actions.GlobalActions.register(this);
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        io.github.moooooomin.key2toolkit.actions.GlobalActions.unregister(this);
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) return;
        AccessibilityNodeInfo node = event.getSource();
        if (node == null) return;
        if (node.isPassword() || !node.isEditable() || node.isShowingHintText()) return;
        CharSequence text = node.getText();
        if (text == null || text.length() < 3) return;
        int cursor = node.getTextSelectionEnd();
        if (cursor < 0 || cursor > text.length()) cursor = text.length();
        String before = text.subSequence(0, cursor).toString();
        if (!before.endsWith(" ")) return;
        int start = Math.max(before.lastIndexOf(' ', before.length() - 2), before.lastIndexOf('\n', before.length() - 2)) + 1;
        String trigger = before.substring(start, before.length() - 1);
        if (trigger.isEmpty() || (trigger.charAt(0) != ':' && trigger.charAt(0) != ';')) return;
        String expansion = SnippetStore.expand(this, trigger);
        if (expansion == null) return;
        String updated = before.substring(0, start) + expansion + text.subSequence(cursor, text.length());
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated);
        if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            int caret = start + expansion.length();
            Bundle sel = new Bundle();
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, caret);
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, caret);
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel);
        }
    }

    @Override public void onInterrupt() { }
}
