package io.github.moooooomin.key2launcher;

import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2.common.ui.M3;

/**
 * Moving around the home screen with arrow keys (the KEY2 has none, but the toolkit's PC key layer
 * sends them: Sym + W A S D): a ring marks an icon on the current page or in the dock, Enter opens
 * it, arrows past the left or right edge change the page, Esc (or touching the screen) hides the ring.
 */
final class KeyFocus {

    private final Workspace workspace;
    private final ViewGroup dock;
    private final GradientDrawable ring = new GradientDrawable();
    private View focused;

    KeyFocus(Workspace workspace, ViewGroup dock) {
        this.workspace = workspace;
        this.dock = dock;
        ring.setShape(GradientDrawable.RECTANGLE);
        ring.setColor(0x33FFFFFF);
        ring.setStroke(M3.dp(workspace.getContext(), 2), 0xE6FFFFFF);
        ring.setCornerRadius(M3.dp(workspace.getContext(), 14));
    }

    /** Handles arrows, Enter and Esc; false for other keys (and Esc when nothing is marked). */
    boolean onKeyDown(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT: return move(-1, 0);
            case KeyEvent.KEYCODE_DPAD_RIGHT: return move(1, 0);
            case KeyEvent.KEYCODE_DPAD_UP: return move(0, -1);
            case KeyEvent.KEYCODE_DPAD_DOWN: return move(0, 1);
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                if (focused == null) return false;
                View v = focused;
                clear();
                v.performClick();
                return true;
            case KeyEvent.KEYCODE_ESCAPE:
                if (focused == null) return false;
                clear();
                return true;
            default:
                return false;
        }
    }

    /**
     * Takes the icons out of Android's own focus before any arrow is pressed: otherwise the first
     * arrow only gives one of them Android's focus (and is used up doing so).
     */
    void prepare() {
        candidates();
    }

    boolean active() {
        return focused != null;
    }

    void clear() {
        if (focused != null) focused.getOverlay().remove(ring);
        focused = null;
    }

    private boolean move(int dx, int dy) {
        List<View> all = candidates();
        if (all.isEmpty()) return true;
        if (focused == null || !all.contains(focused)) {
            mark(all.get(0));
            return true;
        }
        View next = nearest(all, focused, dx, dy);
        if (next != null) {
            mark(next);
            return true;
        }
        if (dx != 0) {
            int page = workspace.currentPage() + dx;
            if (page >= 0 && page < workspace.pageCount()) {
                Rect from = bounds(focused);
                clear();
                workspace.setCurrentPage(page, true);
                workspace.postDelayed(() -> {
                    // Same row, coming in from the side we left through.
                    View best = null;
                    long bestScore = Long.MAX_VALUE;
                    for (View v : candidates()) {
                        Rect r = bounds(v);
                        long score = Math.abs(r.centerY() - from.centerY()) * 4L + (dx > 0 ? r.left : -r.right);
                        if (score < bestScore) {
                            bestScore = score;
                            best = v;
                        }
                    }
                    if (best != null) mark(best);
                }, 320);
            }
        }
        return true;
    }

    private void mark(View v) {
        clear();
        View android = v.getRootView().findFocus();
        if (android != null) android.clearFocus();   // the first arrow gave some view Android's focus
        focused = v;
        int inset = M3.dp(v.getContext(), 2);
        ring.setBounds(-inset, -inset, v.getWidth() + inset, v.getHeight() + inset);
        v.getOverlay().add(ring);
    }

    /** Icons that can be opened: on the current page, then the dock. */
    private List<View> candidates() {
        List<View> out = new ArrayList<>();
        HomeGridView grid = workspace.currentGrid();
        if (grid != null) collect(grid, out);
        if (dock != null && dock.getVisibility() == View.VISIBLE) collect(dock, out);
        out.sort((a, b) -> {
            Rect ra = bounds(a), rb = bounds(b);
            return ra.top / 40 != rb.top / 40 ? Integer.compare(ra.top, rb.top) : Integer.compare(ra.left, rb.left);
        });
        return out;
    }

    /** Tappable views in the group, looking one level into wrappers (dock slots hold their icon in a frame). */
    private static void collect(ViewGroup group, List<View> out) {
        collect(group, out, 2);
    }

    private static void collect(ViewGroup group, List<View> out, int depth) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View v = group.getChildAt(i);
            if (v.getVisibility() != View.VISIBLE || !v.isShown() || v.getWidth() == 0) continue;
            if (v.hasOnClickListeners()) {
                // Our ring marks it: keep Android's own focus (and its grey focus box) off it.
                v.setDefaultFocusHighlightEnabled(false);
                v.setFocusable(View.NOT_FOCUSABLE);
                out.add(v);
            }
            else if (depth > 1 && v instanceof ViewGroup) collect((ViewGroup) v, out, depth - 1);
        }
    }

    /** The closest icon in the direction (dx, dy), favouring ones straight ahead. */
    private static View nearest(List<View> all, View from, int dx, int dy) {
        Rect f = bounds(from);
        View best = null;
        long bestScore = Long.MAX_VALUE;
        for (View v : all) {
            if (v == from) continue;
            Rect r = bounds(v);
            int ax = r.centerX() - f.centerX(), ay = r.centerY() - f.centerY();
            int along = dx != 0 ? ax * dx : ay * dy;
            int across = dx != 0 ? Math.abs(ay) : Math.abs(ax);
            if (along <= 4) continue;
            long score = along + across * 3L;
            if (score < bestScore) {
                bestScore = score;
                best = v;
            }
        }
        return best;
    }

    private static Rect bounds(View v) {
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        return new Rect(at[0], at[1], at[0] + v.getWidth(), at[1] + v.getHeight());
    }
}
