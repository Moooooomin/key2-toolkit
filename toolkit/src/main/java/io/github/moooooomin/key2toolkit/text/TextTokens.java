package io.github.moooooomin.key2toolkit.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Places in a snippet that are filled in when it is typed: {커서} where the caret ends up, {클립보드}
 * what was copied, {날짜} and {시간}. The English names work too, whatever the phone's language.
 */
final class TextTokens {

    private static final Pattern TOKEN = Pattern.compile("\\{(커서|cursor|클립보드|clipboard|날짜|date|시간|time)\\}", Pattern.CASE_INSENSITIVE);

    /** The text to put in, without the copied text: Android only lets the app itself paste that. */
    final String text;
    /** Where the caret goes in {@link #text}. */
    final int caret;
    /** Where the copied text is pasted, or -1. */
    final int paste;

    private TextTokens(String text, int caret, int paste) {
        this.text = text;
        this.caret = caret;
        this.paste = paste;
    }

    static TextTokens fill(String snippet, String date, String time) {
        StringBuilder out = new StringBuilder();
        int caret = -1, paste = -1, from = 0;
        Matcher m = TOKEN.matcher(snippet);
        while (m.find()) {
            out.append(snippet, from, m.start());
            from = m.end();
            switch (m.group(1).toLowerCase(java.util.Locale.ROOT)) {
                case "커서": case "cursor":
                    if (caret < 0) caret = out.length();
                    break;
                case "클립보드": case "clipboard":
                    if (paste < 0) paste = out.length();
                    break;
                case "날짜": case "date":
                    out.append(date);
                    break;
                default:
                    out.append(time);
                    break;
            }
        }
        out.append(snippet, from, snippet.length());
        // (a caret at the very place of the paste goes after it)
        return new TextTokens(out.toString(), caret < 0 ? out.length() : caret, paste);
    }

    /** The caret in {@link #text} once {@code pasted} characters have gone in. */
    int caretAfter(int pasted) {
        return paste >= 0 && caret >= paste ? caret + pasted : caret;
    }
}
