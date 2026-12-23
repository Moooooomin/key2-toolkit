package io.github.moooooomin.key2toolkit.keys;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;

/**
 * Scrolls the app in front from the keyboard: asks the biggest scrollable view on screen to scroll
 * (the accessibility scroll actions most lists and web pages support) and, where there is none,
 * drags the screen like a finger that stops before lifting (no fling).
 */
final class Scroller {

    private static final int MAX_STEPS = 60;
    private final AccessibilityService service;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int stepsLeft;
    private Runnable repeating;

    Scroller(AccessibilityService service) {
        this.service = service;
    }

    /** page: one screen; small: about a fifth; toEnd: keep going to the top or bottom. */
    void scroll(boolean down, boolean page, boolean toEnd) {
        scroll(down, page, toEnd, true);
    }

    private void scroll(boolean down, boolean page, boolean toEnd, boolean retry) {
        stop();
        AccessibilityNodeInfo target = findScrollable(service.getRootInActiveWindow());
        if (target == null && retry) {
            // Chrome and others build their page's structure on first request: ask once more shortly.
            repeating = () -> scroll(down, page, toEnd, false);
            handler.postDelayed(repeating, 200);
            return;
        }
        android.util.Log.i("KEY2Keys", "scroll " + (down ? "down" : "up") + (page ? " page" : "") + (toEnd ? " to end" : "")
                + " target " + (target == null ? "none" : target.getClassName() + " " + target.getActionList()));
        if (target == null) {
            drag(null, down, page || toEnd ? 0.7f : 0.22f);
            return;
        }
        if (!page && !toEnd) {
            Rect r = new Rect();
            target.getBoundsInScreen(r);
            drag(r, down, 0.22f);
            return;
        }
        if (!step(target, down) || !toEnd) return;
        stepsLeft = MAX_STEPS;
        repeating = new Runnable() {
            @Override
            public void run() {
                if (--stepsLeft <= 0) return;
                target.refresh();
                boolean moved = step(target, down);
                if (!moved) android.util.Log.i("KEY2Keys", "scroll to end: stopped after " + (MAX_STEPS - stepsLeft) + " steps");
                if (moved) handler.postDelayed(this, 45);
            }
        };
        handler.postDelayed(repeating, 45);
    }

    void stop() {
        if (repeating != null) handler.removeCallbacks(repeating);
        repeating = null;
    }

    private static boolean step(AccessibilityNodeInfo node, boolean down) {
        AccessibilityNodeInfo.AccessibilityAction directional = down
                ? AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN
                : AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_UP;
        if (node.getActionList().contains(directional) && node.performAction(directional.getId())) return true;
        return node.performAction(down ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    /** The biggest visible view that can scroll, preferring ones that scroll vertically. */
    static AccessibilityNodeInfo findScrollable(AccessibilityNodeInfo root) {
        if (root == null) return null;
        AccessibilityNodeInfo best = null;
        long bestArea = 0;
        Rect r = new Rect();
        Rect screen = new Rect();
        root.getBoundsInScreen(screen);
        long big = (long) screen.width() * screen.height() * 2 / 5;   // a scrollable this big is the page itself
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < 500) {
            AccessibilityNodeInfo n = queue.poll();
            if (n == null) continue;
            if (n.isScrollable() && n.isVisibleToUser()) {
                n.getBoundsInScreen(r);
                long area = (long) r.width() * r.height();
                boolean vertical = n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN)
                        || n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_UP);
                if (vertical) area *= 2;   // a page list wins over a sideways strip of the same size
                if (area > bestArea) {
                    bestArea = area;
                    best = n;
                }
                if (vertical && (long) r.width() * r.height() >= big) return n;   // no need to look inside a web page's thousands of nodes
            }
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo child = n.getChild(i);
                if (child != null) queue.add(child);   // null when the view has just gone; the queue refuses nulls
            }
        }
        return best;
    }

    /** Drags within the bounds (the screen if null) by a fraction of its height, then holds still. */
    private void drag(Rect bounds, boolean down, float fraction) {
        DisplayMetrics dm = service.getResources().getDisplayMetrics();
        Rect r = bounds != null && !bounds.isEmpty() ? bounds : new Rect(0, 0, dm.widthPixels, dm.heightPixels);
        float x = r.centerX();
        float distance = r.height() * fraction;
        float from = down ? r.centerY() + distance / 2f : r.centerY() - distance / 2f;
        float to = down ? from - distance : from + distance;   // content follows the finger
        Path move = new Path();
        move.moveTo(x, from);
        move.lineTo(x, to);
        GestureDescription.StrokeDescription stroke = new GestureDescription.StrokeDescription(move, 0, 260, true);
        Path hold = new Path();
        hold.moveTo(x, to);
        GestureDescription.StrokeDescription still = stroke.continueStroke(hold, 0, 90, false);
        service.dispatchGesture(new GestureDescription.Builder().addStroke(stroke).build(), new AccessibilityService.GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                service.dispatchGesture(new GestureDescription.Builder().addStroke(still).build(), null, null);
            }
        }, null);
    }
}
