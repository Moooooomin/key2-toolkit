package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import io.github.moooooomin.key2.common.ui.M3;

import java.util.Set;

/**
 * Resize handles around a widget (or the clock block) on the home grid. Drag a handle to grow or
 * shrink it by whole cells; tap outside to finish.
 */
final class ResizeFrame extends View {

    interface Listener {
        void onResized(int anchor, int spanX, int spanY);
    }

    private final HomeGridView grid;
    private final float originX, originY;
    private final Set<Integer> occupied;
    private final int minX, minY, maxY;
    private final boolean horizontal, vertical;
    private final Listener listener;
    private final int startAnchor, startX, startY;
    private int col, row, spanX, spanY;
    private int handle = -1;   // 0 left, 1 top, 2 right, 3 bottom
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    ResizeFrame(Context context, HomeGridView grid, float originX, float originY, int anchor, int spanX, int spanY,
                Set<Integer> occupied, int minX, int minY, int maxY, boolean horizontal, boolean vertical, Listener listener) {
        super(context);
        this.grid = grid;
        this.originX = originX;
        this.originY = originY;
        this.occupied = occupied;
        this.minX = minX;
        this.minY = minY;
        this.maxY = maxY;
        this.horizontal = horizontal;
        this.vertical = vertical;
        this.listener = listener;
        startAnchor = anchor;
        startX = spanX;
        startY = spanY;
        col = HomeStore.columnOf(anchor);
        row = HomeStore.rowOf(anchor);
        this.spanX = spanX;
        this.spanY = spanY;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(M3.dp(context, 2));
        line.setColor(0xFFFFFFFF);
        dot.setColor(0xFFFFFFFF);
        dot.setShadowLayer(M3.dp(context, 3), 0, 0, 0x66000000);
        shade.setColor(0x26FFFFFF);
    }

    private boolean rect(RectF out) {
        if (!grid.cellRect(HomeStore.index(row, col), spanX, spanY, out)) return false;
        out.offset(originX, originY);
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!rect(r)) return;
        float radius = M3.dp(getContext(), 18);
        canvas.drawRoundRect(r, radius, radius, shade);
        canvas.drawRoundRect(r, radius, radius, line);
        float d = M3.dp(getContext(), 8);
        if (horizontal) {
            canvas.drawCircle(r.left, r.centerY(), d, dot);
            canvas.drawCircle(r.right, r.centerY(), d, dot);
        }
        if (vertical) {
            canvas.drawCircle(r.centerX(), r.top, d, dot);
            canvas.drawCircle(r.centerX(), r.bottom, d, dot);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!rect(r)) return false;
        float x = e.getX(), y = e.getY(), slop = M3.dp(getContext(), 28);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                handle = -1;
                if (horizontal && Math.abs(x - r.left) < slop && Math.abs(y - r.centerY()) < slop * 1.5f) handle = 0;
                else if (vertical && Math.abs(y - r.top) < slop && Math.abs(x - r.centerX()) < slop * 1.5f) handle = 1;
                else if (horizontal && Math.abs(x - r.right) < slop && Math.abs(y - r.centerY()) < slop * 1.5f) handle = 2;
                else if (vertical && Math.abs(y - r.bottom) < slop && Math.abs(x - r.centerX()) < slop * 1.5f) handle = 3;
                if (handle < 0 && !r.contains(x, y)) {
                    finish();
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (handle >= 0) drag(x, y);
                return true;
            default:
                handle = -1;
                return true;
        }
    }

    private void drag(float x, float y) {
        float cw = grid.cellWidthPx(), ch = grid.cellHeight();
        float left0 = originX + grid.getPaddingLeft();
        float bottom0 = originY + grid.getHeight() - grid.getPaddingBottom();
        int nCol = col, nRow = row, nX = spanX, nY = spanY;
        switch (handle) {
            case 0: {
                int edge = Math.round((x - left0) / cw);
                nCol = Math.min(edge, col + spanX - minX);
                nX = col + spanX - nCol;
                break;
            }
            case 2:
                nX = Math.max(minX, Math.round((x - left0) / cw) - col);
                break;
            case 1:
                nY = Math.max(minY, Math.min(maxY, Math.round((bottom0 - y) / ch) - row));
                break;
            default: {
                int edge = Math.round((bottom0 - y) / ch);
                nRow = Math.min(edge, row + spanY - minY);
                nY = row + spanY - nRow;
                if (nY > maxY) {
                    nRow = row + spanY - maxY;
                    nY = maxY;
                }
                break;
            }
        }
        if (nCol < 0 || nRow < 0) return;
        if (HomeStore.fits(occupied, HomeStore.index(nRow, nCol), nX, nY, grid.rows(), grid.columns())) {
            col = nCol;
            row = nRow;
            spanX = nX;
            spanY = nY;
            invalidate();
        }
    }

    void finish() {
        int anchor = HomeStore.index(row, col);
        if (anchor != startAnchor || spanX != startX || spanY != startY) {
            listener.onResized(anchor, spanX, spanY);
        }
        if (getParent() != null) ((android.view.ViewGroup) getParent()).removeView(this);
    }
}
