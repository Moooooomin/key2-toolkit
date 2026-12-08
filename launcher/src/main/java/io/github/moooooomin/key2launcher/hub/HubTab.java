package io.github.moooooomin.key2launcher.hub;

import android.content.Context;
import android.content.res.ColorStateList;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.moooooomin.key2.common.hub.HubContract;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/**
 * The productivity tab's "알림" page: the keyboard Hub (BlackBerry Hub style). Notifications from
 * the KEY2 toolkit, newest first, driven from the keyboard: J/K or ↓/↑ move, Enter or O opens,
 * R answers in a field under the row (Enter sends, Esc/Back cancels), D or Del clears. By touch:
 * tap opens, long-press offers reply / clear. Follows changes live while it is shown.
 *
 * <p>Fills the panel's list while shown; the panel hands it the keys first ({@link #handleKey}).
 */
public final class HubTab {

    private static final ExecutorService io = Executors.newSingleThreadExecutor();
    /** The last answer, shown at once the next time the tab opens (then refreshed). */
    private static HubClient.Snapshot last;

    private final Context context;
    private final LinearLayout list;
    private final TextView hint;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<View> rows = new ArrayList<>();
    private ContentObserver observer;
    private boolean shown, loading, loadAgain;
    private HubClient.Snapshot snapshot;
    private int selected;
    private String selectedKey;
    /** Inline reply: the entry being answered and its field. */
    private String replyKey;
    private TextInputLayout replyBox;
    private EditText replyInput;
    /** Opened with "clear when opened": cleared once the app's window takes over (as the shade does). */
    private HubClient.Entry clearAfterOpen;
    private long clearDeadline;

    /** {@code list} is the panel's scrolling list; the Hub fills it while it is shown. */
    public HubTab(Context context, LinearLayout list) {
        this.context = context;
        this.list = list;
        hint = M3.textView(context, Tr.t("J/K 이동 · Enter 열기 · R 답장 · D 지우기"), R.attr.textAppearanceLabelMedium,
                R.attr.colorOnSurfaceVariant);
        hint.setPadding(M3.dp(context, 4), 0, M3.dp(context, 4), M3.dp(context, 6));
        hint.setVisibility(View.GONE);
    }

    /** The key hint line; the panel puts it above its list. Visible only when there are notifications. */
    public TextView hint() {
        return hint;
    }

    /** The tab is showing (again). */
    public void show() {
        if (!shown) {
            shown = true;
            if (snapshot == null) snapshot = last;
            observer = new ContentObserver(main) {
                @Override
                public void onChange(boolean selfChange) {
                    reload();
                }
            };
            try {
                // Works before the toolkit (or its Hub) is installed: it only waits for a change.
                context.getContentResolver().registerContentObserver(HubContract.URI, true, observer);
            } catch (SecurityException e) {
                observer = null;
            }
        }
        render();
        reload();
    }

    /** Another tab, or the panel closed. */
    public void hide() {
        if (!shown) return;
        shown = false;
        if (observer != null) {
            context.getContentResolver().unregisterContentObserver(observer);
            observer = null;
        }
        clearAfterOpen = null;
        closeReply();
        rows.clear();
        hint.setVisibility(View.GONE);
    }

    /**
     * The launcher window lost or got focus (from the panel). A notification opened from here that
     * clears itself when opened is cleared once the app's window takes over, as the shade would;
     * if the app never came up, it stays.
     */
    public void onWindowFocusChanged(boolean hasFocus) {
        if (!hasFocus && clearAfterOpen != null && SystemClock.uptimeMillis() < clearDeadline) {
            HubClient.Entry e = clearAfterOpen;
            clearAfterOpen = null;
            dismiss(e, false);
        }
    }

    /** Back: closes the reply field. True if it did. */
    public boolean onBack() {
        if (!shown || replyKey == null) return false;
        closeReply();
        return true;
    }

    /** Keys while the tab is shown; true when used. Typing goes to the reply field while it is open. */
    public boolean handleKey(KeyEvent e) {
        if (!shown) return false;
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (replyKey != null) {
            if (code == KeyEvent.KEYCODE_ESCAPE) {
                if (down) closeReply();
                return true;
            }
            return false;   // letters and Enter go to the field (its Enter sends)
        }
        if (entries().isEmpty() || e.isCtrlPressed() || e.isAltPressed() || e.isMetaPressed()) return false;
        boolean first = down && e.getRepeatCount() == 0;
        switch (code) {
            case KeyEvent.KEYCODE_J:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (down) move(1);
                return true;
            case KeyEvent.KEYCODE_K:
            case KeyEvent.KEYCODE_DPAD_UP:
                if (down) move(-1);
                return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_O:
                if (first) openSelected();
                return true;
            case KeyEvent.KEYCODE_R:
                if (first) startReply();
                return true;
            case KeyEvent.KEYCODE_D:
            case KeyEvent.KEYCODE_DEL:
            case KeyEvent.KEYCODE_FORWARD_DEL:
                if (first) dismissSelected();
                return true;
            default:
                return false;
        }
    }

    // ----- Data -----

    private List<HubClient.Entry> entries() {
        HubClient.Snapshot s = snapshot;
        return s == null || s.state != HubClient.State.READY ? new ArrayList<>() : s.entries;
    }

    @Nullable
    private HubClient.Entry selectedEntry() {
        List<HubClient.Entry> all = entries();
        return selected >= 0 && selected < all.size() ? all.get(selected) : null;
    }

    private int indexOf(@Nullable String key) {
        List<HubClient.Entry> all = entries();
        for (int i = 0; key != null && i < all.size(); i++) {
            if (all.get(i).key.equals(key)) return i;
        }
        return -1;
    }

    /** Asks the toolkit again (in the background); one load at a time, the last request wins. */
    private void reload() {
        if (loading) {
            loadAgain = true;
            return;
        }
        loading = true;
        Context app = context.getApplicationContext();
        io.execute(() -> {
            HubClient.Snapshot s = HubClient.load(app);
            main.post(() -> {
                loading = false;
                last = s;
                if (shown) {
                    snapshot = s;
                    render();
                }
                if (loadAgain) {
                    loadAgain = false;
                    if (shown) reload();
                }
            });
        });
    }

    // ----- Showing -----

    private void render() {
        if (!shown) return;
        boolean typing = replyInput != null && replyInput.hasFocus();
        list.removeAllViews();
        rows.clear();
        HubClient.Snapshot s = snapshot;
        hint.setVisibility(View.GONE);
        if (s == null) {
            list.addView(note(Tr.t("알림을 불러오는 중…")));
            return;
        }
        switch (s.state) {
            case NO_TOOLKIT:
                blocked(Tr.t("알림 탭은 KEY2 툴킷이 받은 알림을 보여 줍니다. 툴킷을 설치한 뒤 '키보드 허브'를 켜 주세요."),
                        Tr.t("툴킷 받기"), () -> HubClient.openReleases(context));
                return;
            case OLD_TOOLKIT:
                blocked(Tr.t("설치된 KEY2 툴킷에 키보드 허브가 없습니다. 툴킷을 새 버전으로 업데이트해 주세요."),
                        Tr.t("새 버전 받기"), () -> HubClient.openReleases(context));
                return;
            case UNREACHABLE:
                blocked(Tr.t("KEY2 툴킷과 연결하지 못했습니다. 런처와 같은 곳에서 받은 툴킷인지 확인해 주세요."), null, null);
                return;
            case OFF:
                blocked(Tr.t("툴킷에서 '키보드 허브'를 켜 주세요. 켜면 알림 제목과 내용을 여기서 보고, 키보드로 열고 답장할 수 있습니다. ")
                        + Tr.t("알림은 폰의 메모리에만 머물고 저장하거나 보내지 않습니다."), Tr.t("툴킷 열기"), () -> HubClient.openToolkit(context));
                return;
            case NO_ACCESS:
                if (s.permitted) {
                    blocked(Tr.t("툴킷이 아직 알림에 연결되지 않았습니다. 잠시 기다리거나 툴킷을 한 번 열어 주세요."),
                            Tr.t("툴킷 열기"), () -> HubClient.openToolkit(context));
                } else {
                    blocked(Tr.t("KEY2 툴킷의 알림 접근을 허용해 주세요. 다음 화면에서 'KEY2 런처 알림 점'을 켜면 됩니다."),
                            Tr.t("허용하러 가기"), () -> HubClient.openAccess(context));
                }
                return;
            default:
                break;
        }
        List<HubClient.Entry> all = s.entries;
        if (all.isEmpty()) {
            closeReply();
            list.addView(note(Tr.t("새 알림이 없습니다.")));
            return;
        }
        int at = indexOf(selectedKey);
        selected = at >= 0 ? at : Math.max(0, Math.min(selected, all.size() - 1));
        selectedKey = all.get(selected).key;
        if (replyKey != null && indexOf(replyKey) < 0) closeReply();   // the conversation went away
        long now = System.currentTimeMillis();
        for (int i = 0; i < all.size(); i++) {
            HubClient.Entry e = all.get(i);
            View row = row(e, i, now);
            rows.add(row);
            list.addView(row);
            if (e.key.equals(replyKey) && replyBox != null) list.addView(replyBox, replyParams());
        }
        hint.setVisibility(View.VISIBLE);
        if (typing && replyInput != null) replyInput.requestFocus();
        scrollToSelected();
    }

    private void blocked(String text, @Nullable String button, @Nullable Runnable action) {
        closeReply();
        list.addView(note(text));
        if (button != null && action != null) {
            MaterialButton b = new MaterialButton(context);
            b.setText(button);
            b.setOnClickListener(v -> action.run());
            list.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private TextView note(String text) {
        TextView t = M3.textView(context, text, R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
        t.setPadding(M3.dp(context, 4), M3.dp(context, 12), M3.dp(context, 4), M3.dp(context, 8));
        return t;
    }

    /** Title and text views of a row, to restyle it when the selection moves. */
    private static final class Holder {
        final TextView title, text, time;

        Holder(TextView title, @Nullable TextView text, TextView time) {
            this.title = title;
            this.text = text;
            this.time = time;
        }
    }

    private View row(HubClient.Entry e, int index, long now) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(M3.dp(context, 8), M3.dp(context, 10), M3.dp(context, 10), M3.dp(context, 10));

        ImageView icon = new ImageView(context);
        icon.setImageDrawable(HubClient.icon(context, e.pkg));
        icon.setContentDescription(e.appLabel);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(M3.dp(context, 36), M3.dp(context, 36));
        ilp.topMargin = M3.dp(context, 2);
        row.addView(icon, ilp);

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPaddingRelative(M3.dp(context, 12), 0, 0, 0);
        LinearLayout top = new LinearLayout(context);
        top.setGravity(Gravity.CENTER_VERTICAL);
        String titleText = e.title.isEmpty() ? e.appLabel : e.title;
        TextView title = M3.textView(context, titleText, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
        title.setTypeface(title.getTypeface(), Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        String when = HubClient.relativeTime(e.when, now);
        TextView time = M3.textView(context, when, R.attr.textAppearanceLabelMedium, R.attr.colorOnSurfaceVariant);
        time.setPaddingRelative(M3.dp(context, 8), 0, 0, 0);
        top.addView(time);
        texts.addView(top);
        TextView text = null;
        if (!e.text.isEmpty()) {
            text = M3.textView(context, e.text, R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
            text.setMaxLines(2);
            text.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(text);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.setTag(new Holder(title, text, time));
        row.setContentDescription(e.appLabel + ", " + titleText + (e.text.isEmpty() ? "" : ", " + e.text) + ", " + when);
        row.setOnClickListener(v -> {
            select(index);
            openSelected();
        });
        row.setOnLongClickListener(v -> {
            select(index);
            menu(v, e);
            return true;
        });
        row.setFocusable(false);   // the Hub's own selection, not Android's focus ring
        style(row, index == selected);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = M3.dp(context, 2);
        row.setLayoutParams(lp);
        return row;
    }

    private void style(View row, boolean isSelected) {
        float radius = M3.dp(context, 16);
        GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(radius);
        mask.setColor(0xFFFFFFFF);
        Drawable content = null;
        if (isSelected) {
            GradientDrawable fill = new GradientDrawable();
            fill.setCornerRadius(radius);
            fill.setColor(M3.color(context, R.attr.colorSecondaryContainer));
            content = fill;
        }
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(M3.color(context, R.attr.colorControlHighlight)), content, mask));
        row.setSelected(isSelected);
        Object tag = row.getTag();
        if (tag instanceof Holder) {
            Holder h = (Holder) tag;
            int strong = M3.color(context, isSelected ? R.attr.colorOnSecondaryContainer : R.attr.colorOnSurface);
            int soft = M3.color(context, isSelected ? R.attr.colorOnSecondaryContainer : R.attr.colorOnSurfaceVariant);
            h.title.setTextColor(strong);
            h.time.setTextColor(soft);
            if (h.text != null) h.text.setTextColor(soft);
        }
    }

    private void select(int index) {
        if (index == selected && index < rows.size() && rows.get(index).isSelected()) return;
        if (selected >= 0 && selected < rows.size()) style(rows.get(selected), false);
        selected = index;
        List<HubClient.Entry> all = entries();
        selectedKey = index >= 0 && index < all.size() ? all.get(index).key : null;
        if (index >= 0 && index < rows.size()) style(rows.get(index), true);
    }

    private void move(int delta) {
        int n = rows.size();
        if (n == 0) return;
        int next = Math.max(0, Math.min(n - 1, selected + delta));
        if (next == selected) return;
        select(next);
        scrollToSelected();
    }

    private void scrollToSelected() {
        if (selected < 0 || selected >= rows.size()) return;
        View row = rows.get(selected);
        row.post(() -> {
            int extra = replyBox != null && replyBox.getParent() == list && list.indexOfChild(replyBox) == list.indexOfChild(row) + 1
                    ? replyBox.getHeight() : 0;
            row.requestRectangleOnScreen(new Rect(0, 0, row.getWidth(), row.getHeight() + extra), false);
        });
    }

    // ----- Actions -----

    private void openSelected() {
        HubClient.Entry e = selectedEntry();
        if (e == null) return;
        if (!HubClient.open(context, e)) {
            toast(Tr.t("열 수 있는 앱이 없습니다"));
            return;
        }
        if (e.autoCancel) {
            clearAfterOpen = e;
            clearDeadline = SystemClock.uptimeMillis() + 3000;
        }
        reload();
    }

    private void startReply() {
        HubClient.Entry e = selectedEntry();
        if (e == null) return;
        if (!e.canReply()) {
            toast(Tr.t("이 알림에는 바로 답장할 수 없습니다 · Enter로 열어 주세요"));
            return;
        }
        if (e.key.equals(replyKey) && replyInput != null) {
            replyInput.requestFocus();
            return;
        }
        closeReply();
        replyKey = e.key;
        replyBox = new TextInputLayout(context, null, R.attr.textInputOutlinedStyle);
        replyBox.setHint(e.replyLabel != null ? e.replyLabel : Tr.t("답장"));
        replyBox.setHelperText(Tr.t("Enter 보내기 · Esc 취소"));
        replyInput = new TextInputEditText(replyBox.getContext());
        replyInput.setSingleLine(true);
        replyInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        replyInput.setOnEditorActionListener((v, actionId, ev) -> {
            // A hardware Enter calls this twice (down and up): send once.
            boolean enter = actionId == EditorInfo.IME_NULL && ev != null && ev.getAction() == KeyEvent.ACTION_DOWN;
            if (enter || actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) sendReply();
            return true;
        });
        replyBox.addView(replyInput);
        list.addView(replyBox, list.indexOfChild(rows.get(selected)) + 1, replyParams());
        replyInput.requestFocus();
        scrollToSelected();
    }

    private LinearLayout.LayoutParams replyParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(M3.dp(context, 56));
        lp.topMargin = M3.dp(context, 2);
        lp.bottomMargin = M3.dp(context, 6);
        return lp;
    }

    private void sendReply() {
        int at = indexOf(replyKey);
        if (at < 0 || replyInput == null) {
            closeReply();
            return;
        }
        String text = String.valueOf(replyInput.getText()).trim();
        if (text.isEmpty()) return;
        HubClient.Entry e = entries().get(at);
        if (HubClient.reply(context, e, text)) {
            toast(Tr.t("답장을 보냈습니다 · ") + (e.title.isEmpty() ? e.appLabel : e.title));
            closeReply();
            main.postDelayed(this::reload, 600);   // the app updates its notification
        } else {
            toast(Tr.t("답장을 보내지 못했습니다 · Enter로 앱을 열어 주세요"));
        }
    }

    private void closeReply() {
        if (replyBox != null && replyBox.getParent() instanceof ViewGroup) {
            ((ViewGroup) replyBox.getParent()).removeView(replyBox);
        }
        replyKey = null;
        replyBox = null;
        replyInput = null;
    }

    private void dismissSelected() {
        HubClient.Entry e = selectedEntry();
        if (e != null) dismiss(e, true);
    }

    private void dismiss(HubClient.Entry e, boolean report) {
        Context app = context.getApplicationContext();
        io.execute(() -> {
            boolean ok = HubClient.dismiss(app, e.key);
            main.post(() -> {
                if (ok && snapshot != null) {
                    snapshot = snapshot.without(e.key);
                    if (e.key.equals(replyKey)) closeReply();
                    render();
                } else if (!ok && report) {
                    toast(Tr.t("지우지 못했습니다"));
                }
                if (shown) reload();
            });
        });
    }

    private void menu(View anchor, HubClient.Entry e) {
        PopupMenu menu = new PopupMenu(context, anchor);
        menu.getMenu().add(0, 1, 0, Tr.t("열기"));
        if (e.canReply()) menu.getMenu().add(0, 2, 1, Tr.t("답장"));
        menu.getMenu().add(0, 3, 2, Tr.t("지우기"));
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) openSelected();
            else if (item.getItemId() == 2) startReply();
            else dismiss(e, true);
            return true;
        });
        menu.show();
    }

    private void toast(String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }
}
