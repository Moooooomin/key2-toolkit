package io.github.moooooomin.key2launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

/**
 * Home screen pages side by side; swipe left/right to change page. Swiping right on the first page can open the feed.
 *
 * <p>Edit mode (long-press an empty spot, as in One UI / Pixel Launcher): the launcher shrinks this
 * view, pages get a gap and a card outline so the neighbours peek in, and an "add page" card follows
 * the last page. Touches then go to the pages as a whole: swipe to browse, tap a page to go back to it.
 */
public final class Workspace extends ViewGroup {

    public interface Listener {
        void onPageChanged(int page);
        /** Swiped right past the first page. */
        void onSwipePastFirst();
        /** Edit mode: the current page (or the add-page card, {@code page == pageCount()}) was tapped. */
        void onEditPageTapped(int page);
        /** Pages scrolled: 0 = first page .. 1 = last page (for moving the wallpaper along). */
        void onScroll(float fraction);
        /** True when a feed (the Google app's) can slide in from the left of the first page. */
        boolean feedReady();
        /** Swiping the feed in: {@link #FEED_START}, {@link #FEED_MOVE} (progress 0..1), {@link #FEED_END} (velocity px/s). */
        void onFeedScroll(int phase, float progress, float velocity);
    }

    public static final int FEED_START = 0, FEED_MOVE = 1, FEED_END = 2;

    /** Gap between pages in edit mode, as a fraction of the width (unscaled). */
    private static final float EDIT_GAP = 0.05f;

    private final List<HomeGridView> pages = new ArrayList<>();
    private final int touchSlop;
    private final int minFling;
    private int current;
    private float downX, downY, lastX;
    private boolean dragging;
    /** Swiping right on the first page pulls the feed in instead of the page. */
    private boolean feedScroll;
    private float feedProgress;
    private VelocityTracker velocity;
    private ValueAnimator snap;
    private Listener listener;
    private View addPage;
    private boolean editing;
    private float editProgress;

    public Workspace(Context context) {
        super(context);
        ViewConfiguration vc = ViewConfiguration.get(context);
        touchSlop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity() * 4;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** The card shown after the last page in edit mode. */
    public void setAddPageView(View view) {
        addPage = view;
    }

    public void setPages(List<HomeGridView> grids) {
        removeAllViews();
        pages.clear();
        for (HomeGridView g : grids) {
            pages.add(g);
            addView(g);
            g.setEditProgress(editProgress);
        }
        if (editing && addPage != null) {
            addView(addPage);
        }
        current = Math.max(0, Math.min(current, total() - 1));
        applyGap();
        requestLayout();
        post(() -> {
            if (snap == null || !snap.isRunning()) scrollTo(current * stride(), 0);
        });
    }

    public int pageCount() {
        return pages.size();
    }

    public HomeGridView page(int i) {
        return pages.get(i);
    }

    /** The current page; in edit mode it can be {@link #pageCount()} (the add-page card). */
    public int currentPage() {
        return current;
    }

    /** The current page's grid (the last page while the add-page card is shown). */
    public HomeGridView currentGrid() {
        return pages.get(Math.min(current, pages.size() - 1));
    }

    public boolean isEditing() {
        return editing;
    }

    /** Turns edit mode on (adds the add-page card) or off (removes it). The look follows {@link #setEditProgress}. */
    public void setEditing(boolean on) {
        if (on == editing) return;
        editing = on;
        dragging = false;
        if (addPage != null) {
            if (on && addPage.getParent() == null) {
                addView(addPage);
            } else if (!on && addPage.getParent() == this) {
                removeView(addPage);
            }
        }
        if (!on && current >= pages.size()) {
            current = pages.size() - 1;
            if (listener != null) listener.onPageChanged(current);
        }
        applyGap();
        requestLayout();
    }

    /** 0 = normal, 1 = edit mode: gap between pages and the page outline. */
    public void setEditProgress(float t) {
        editProgress = t;
        for (HomeGridView g : pages) g.setEditProgress(t);
        if (addPage != null) addPage.setAlpha(t);
        applyGap();
        if (snap == null || !snap.isRunning()) {
            scrollTo(current * stride(), 0);
        }
    }

    private int gap() {
        return Math.round(getWidth() * EDIT_GAP * editProgress);
    }

    private int stride() {
        return Math.max(1, getWidth() + gap());
    }

    private int total() {
        return pages.size() + (editing && addPage != null ? 1 : 0);
    }

    /** Pages keep their layout at i * width; the edit-mode gap is a translation. */
    private void applyGap() {
        int gap = gap();
        for (int i = 0; i < pages.size(); i++) pages.get(i).setTranslationX(i * gap);
        if (addPage != null) addPage.setTranslationX(pages.size() * gap);
    }

    /**
     * Moves the pages (or, left of the first page, the feed) by a finger's sideways movement of
     * {@code dx} pixels (positive = to the right). Shared by the screen and the keyboard touch pad.
     */
    private void dragBy(float dx) {
        int stride = stride();
        if (!editing && current == 0 && listener != null
                && (feedScroll || (getScrollX() <= 0 && getScrollX() - dx < 0 && listener.feedReady()))) {
            if (!feedScroll) {
                feedScroll = true;
                feedProgress = 0f;
                scrollTo(0, 0);
                listener.onFeedScroll(FEED_START, 0f, 0f);
            }
            feedProgress = Math.max(0f, Math.min(1f, feedProgress + dx / Math.max(1, getWidth())));
            listener.onFeedScroll(FEED_MOVE, feedProgress, 0f);
            return;
        }
        int max = (total() - 1) * stride;
        float x = getScrollX() - dx;
        if (x < 0 || x > max) x = getScrollX() - dx * 0.35f;   // resistance past the ends
        scrollTo((int) Math.max(-stride * 0.3f, Math.min(max + stride * 0.3f, x)), 0);
    }

    /**
     * The finger lifted ({@code up}) or the touch was taken over: settle on a page, or let the feed
     * open or close. The feed (Google app) only for a real sideways slide that ends here, not for a
     * touch taken over by something else (a swipe up opened the drawer: CANCEL).
     */
    private void release(float vx, boolean up) {
        int stride = stride();
        if (feedScroll) {
            feedScroll = false;
            dragging = false;
            listener.onFeedScroll(FEED_END, feedProgress, vx);
            return;
        }
        if (up && dragging && !editing && getScrollX() < -stride * 0.15f && listener != null) {
            listener.onSwipePastFirst();
        }
        int target = current;
        float offset = getScrollX() - current * stride;
        if (up && dragging) {
            if (vx < -minFling || offset > stride * 0.4f) target = current + 1;
            else if (vx > minFling || offset < -stride * 0.4f) target = current - 1;
        }
        dragging = false;
        setCurrentPage(target, true);
    }

    /** The keyboard's touch pad slides the pages: begin, move by {@code dx} screen pixels, end at {@code vx} px/s. */
    public void padDragBegin() {
        if (snap != null && snap.isRunning()) snap.cancel();
        dragging = true;
        feedScroll = false;
    }

    public void padDragBy(float dx) {
        if (dragging) dragBy(dx);
    }

    public void padDragEnd(float vx) {
        if (dragging || feedScroll) release(vx, true);
    }

    /** Puts the pages back in place if a slide was left half done (e.g. the app was left mid-animation). */
    public void settle() {
        if (!dragging && !feedScroll && (snap == null || !snap.isRunning()) && getScrollX() != current * stride()) {
            setCurrentPage(current, false);
        }
    }

    public void setCurrentPage(int page, boolean animate) {
        page = Math.max(0, Math.min(total() - 1, page));
        boolean changed = page != current;
        current = page;
        int target = page * stride();
        if (snap != null) snap.cancel();
        if (!animate || getWidth() == 0) {
            scrollTo(target, 0);
        } else {
            snap = ValueAnimator.ofInt(getScrollX(), target);
            snap.setDuration(260);
            snap.setInterpolator(new DecelerateInterpolator(1.6f));
            snap.addUpdateListener(a -> scrollTo((int) a.getAnimatedValue(), 0));
            snap.start();
        }
        if (changed && listener != null) listener.onPageChanged(page);
    }

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        if (listener != null && pages.size() > 0) {
            float span = (pages.size() - 1) * (float) stride();
            listener.onScroll(span <= 0 ? 0f : Math.max(0f, Math.min(1f, l / span)));
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec), h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        for (int i = 0; i < pages.size(); i++) {
            pages.get(i).layout(i * w, 0, (i + 1) * w, h);
        }
        if (addPage != null && addPage.getParent() == this) {
            addPage.layout(pages.size() * w, 0, (pages.size() + 1) * w, h);
        }
        applyGap();
        if (changed && (snap == null || !snap.isRunning())) {
            scrollTo(current * stride(), 0);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getX();
                downY = e.getY();
                dragging = false;
                if (snap != null && snap.isRunning()) {
                    snap.cancel();
                    dragging = true;
                }
                // In edit mode the pages are handled as a whole: icons and widgets get no touches.
                return editing || dragging;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX, dy = e.getY() - downY;
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    dragging = true;
                    lastX = e.getX();
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                break;
            default:
                break;
        }
        return dragging || editing;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (velocity == null) velocity = VelocityTracker.obtain();
        velocity.addMovement(e);
        int stride = stride();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getX();
                downY = e.getY();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - lastX;
                lastX = e.getX();
                float totalX = e.getX() - downX, totalY = e.getY() - downY;
                // Only a sideways slide moves the pages: a swipe up to the drawer that drifts a
                // little to the side must not pull the first page (and open the Google app).
                if (!dragging && Math.abs(totalX) > touchSlop && Math.abs(totalX) > Math.abs(totalY) * 1.2f) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    dragBy(dx);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                velocity.computeCurrentVelocity(1000);
                float vx = velocity.getXVelocity();
                velocity.recycle();
                velocity = null;
                if (feedScroll) {
                    release(vx, true);
                    return true;
                }
                boolean tap = !dragging && e.getActionMasked() == MotionEvent.ACTION_UP;
                if (editing && tap) {
                    int tapped = (int) Math.floor((e.getX() + getScrollX()) / stride);
                    tapped = Math.max(0, Math.min(total() - 1, tapped));
                    if (tapped != current) {
                        setCurrentPage(tapped, true);          // tapped a neighbour that peeks in
                    } else if (listener != null) {
                        listener.onEditPageTapped(current);
                    }
                    return true;
                }
                release(vx, e.getActionMasked() == MotionEvent.ACTION_UP);
                return true;
            }
            default:
                return true;
        }
    }
}
