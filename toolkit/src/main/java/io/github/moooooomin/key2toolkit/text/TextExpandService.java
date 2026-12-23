package io.github.moooooomin.key2toolkit.text;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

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
        if (!mayExpand(event.getText())) return;   // most typing ends here, without asking the app for its text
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
        TextInserter.replace(node, text, start, cursor, expansion);
    }

    /**
     * Whether the text that came with the event has a trigger in it at all: a word starting with
     * ':' or ';' and a space after it. True when the event carries no text (then the field is asked).
     */
    static boolean mayExpand(List<CharSequence> eventText) {
        boolean any = false;
        for (CharSequence t : eventText) {
            if (t == null || t.length() == 0) continue;
            any = true;
            boolean wordStart = true, trigger = false;
            for (int i = 0; i < t.length(); i++) {
                char c = t.charAt(i);
                if (c == ' ' && trigger) return true;
                if (c == ' ' || c == '\n') {
                    wordStart = true;
                    trigger = false;
                } else {
                    if (wordStart) trigger = c == ':' || c == ';';
                    wordStart = false;
                }
            }
        }
        return !any;
    }

    @Override public void onInterrupt() { }
}
