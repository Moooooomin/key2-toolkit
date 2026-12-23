package io.github.moooooomin.key2toolkit.text;

import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;

/** Puts a snippet (with its {@link TextTokens}) into an input field of the app in front. */
public final class TextInserter {

    private TextInserter() {
    }

    /** At the caret, over what is selected. False for a password field or one that doesn't take it. */
    public static boolean insert(AccessibilityNodeInfo node, String snippet) {
        if (node == null || !node.isEditable() || node.isPassword()) return false;
        CharSequence now = node.isShowingHintText() || node.getText() == null ? "" : node.getText();
        int a = node.getTextSelectionStart(), b = node.getTextSelectionEnd();
        if (a < 0 || b < 0 || a > now.length() || b > now.length()) a = b = now.length();
        return replace(node, now, Math.min(a, b), Math.max(a, b), snippet);
    }

    /** {@code from..to} of the field's text {@code now} becomes the snippet. */
    static boolean replace(AccessibilityNodeInfo node, CharSequence now, int from, int to, String snippet) {
        TextTokens filled = TextTokens.fill(snippet, SnippetStore.date(), SnippetStore.time());
        String updated = now.subSequence(0, from) + filled.text + now.subSequence(to, now.length());
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated);
        if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return false;
        int pasted = 0;
        if (filled.paste >= 0) {
            setCaret(node, from + filled.paste);
            // Only the app in front may read the clipboard: it pastes, and the longer text says how much.
            if (node.performAction(AccessibilityNodeInfo.ACTION_PASTE) && node.refresh() && node.getText() != null) {
                pasted = Math.max(0, node.getText().length() - updated.length());
            }
        }
        setCaret(node, from + filled.caretAfter(pasted));
        return true;
    }

    private static void setCaret(AccessibilityNodeInfo node, int at) {
        Bundle sel = new Bundle();
        sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, at);
        sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, at);
        node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel);
    }
}
