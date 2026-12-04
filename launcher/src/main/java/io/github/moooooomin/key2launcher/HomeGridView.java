package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;

import io.github.moooooomin.key2.common.ui.M3;

/**
 * Home screen grid with fixed cells, filled from the bottom (just above the dock). Children carry
 * their cell index ({@link HomeStore#index}) as their tag. Highlights the cell under a dragged icon.
 */
public final class HomeGridView extends ViewGroup {

    private int columns = 5;
    private int rows = 1;
    private int cellHeight;
    private int highlight = -1;
    private int highlightSpanX = 1, highlightSpanY = 1;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Paint pageFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pageStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float editProgress;
    private int fixedRows;

    public HomeGridView(Context context) {
        super(context);
        setWillNotDraw(false);
        cellHeight = M3.dp(context, 90);
        fill.setColor(0x2EFFFFFF);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(M3.dp(context, 1.5f));
        stroke.setColor(0x99FFFFFF);
        pageStroke.setStyle(Paint.Style.STROKE);
        pageStroke.setStrokeWidth(M3.dp(context, 1.5f));
    }

    /** Edit mode (0..1): the page gets a card outline so it reads as one page among others. */
    public void setEditProgress(float t) {
        if (t != editProgress) {
            editProgress = t;
            invalidate();
        }
    }

    public void setColumns(int columns) {
        this.columns = Math.max(1, Math.min(HomeStore.MAX_COLUMNS, columns));
        requestLayout();
    }

    /** A set number of rows (cells get taller or shorter to fill the page); 0 = as many as fit. */
    public void setFixedRows(int rows) {
        fixedRows = Math.max(0, rows);
        requestLayout();
    }

    public void setCellHeight(int px) {
        cellHeight = px;
        requestLayout();
    }

    public int columns() {
        return columns;
    }

    public int rows() {
        return rows;
    }

    public void addCell(int index, View cell) {
        addCell(index, 1, 1, cell);
    }

    /** Adds an item covering {@code spanX} x {@code spanY} cells, anchored at its bottom-left cell. */
    public void addCell(int index, int spanX, int spanY, View cell) {
        cell.setTag(new int[] {index, spanX, spanY});
        addView(cell);
    }

    public int cellHeight() {
        return cellHeight;
    }

    public int cellWidthPx() {
        return cellWidth();
    }

    private int cellWidth() {
        return Math.max(1, (getWidth() - getPaddingLeft() - getPaddingRight()) / columns);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        if (fixedRows > 0) {
            rows = fixedRows;
            cellHeight = Math.max(1, (h - getPaddingTop() - getPaddingBottom()) / fixedRows);
        } else {
            rows = Math.max(1, (h - getPaddingTop() - getPaddingBottom()) / cellHeight);
        }
        int cw = Math.max(1, (w - getPaddingLeft() - getPaddingRight()) / columns);
        for (int i = 0; i < getChildCount(); i++) {
            int[] tag = (int[]) getChildAt(i).getTag();
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw * tag[1], MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(cellHeight * tag[2], MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int[] tag = (int[]) child.getTag();
            if (!cellRect(tag[0], tag[1], tag[2], rect)) {
                child.layout(0, 0, 0, 0);   // no room on this screen (e.g. after changing columns)
                continue;
            }
            child.layout((int) rect.left, (int) rect.top, (int) rect.right, (int) rect.bottom);
        }
    }

    /** Cell bounds in this view's coordinates; false if the cell is outside the visible grid. */
    public boolean cellRect(int index, RectF out) {
        return cellRect(index, 1, 1, out);
    }

    /** Bounds of an item anchored at {@code index}; false if it doesn't fit on this screen. */
    public boolean cellRect(int index, int spanX, int spanY, RectF out) {
        int row = HomeStore.rowOf(index), col = HomeStore.columnOf(index);
        if (row + spanY > rows || col + spanX > columns) {
            return false;
        }
        int cw = cellWidth();
        float left = getPaddingLeft() + col * cw;
        float bottom = getHeight() - getPaddingBottom() - row * cellHeight;
        out.set(left, bottom - cellHeight * spanY, left + cw * spanX, bottom);
        return true;
    }

    /** Cell index at a point in this view's coordinates, or -1. */
    public int cellAt(float x, float y) {
        int cw = cellWidth();
        int col = (int) Math.floor((x - getPaddingLeft()) / cw);
        int row = (int) Math.floor((getHeight() - getPaddingBottom() - y) / cellHeight);
        if (col < 0 || col >= columns || row < 0 || row >= rows) {
            return -1;
        }
        return HomeStore.index(row, col);
    }

    public void setHighlight(int index) {
        setHighlight(index, 1, 1);
    }

    public void setHighlight(int index, int spanX, int spanY) {
        if (index != highlight || spanX != highlightSpanX || spanY != highlightSpanY) {
            highlight = index;
            highlightSpanX = spanX;
            highlightSpanY = spanY;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (editProgress > 0f) {
            float radius = M3.dp(getContext(), 28);
            rect.set(0, 0, getWidth(), getHeight());
            pageFill.setColor(Math.round(0x24 * editProgress) << 24 | 0xFFFFFF);
            pageStroke.setColor(Math.round(0x80 * editProgress) << 24 | 0xFFFFFF);
            canvas.drawRoundRect(rect, radius, radius, pageFill);
            rect.inset(pageStroke.getStrokeWidth() / 2f, pageStroke.getStrokeWidth() / 2f);
            canvas.drawRoundRect(rect, radius, radius, pageStroke);
        }
        if (highlight >= 0 && cellRect(highlight, highlightSpanX, highlightSpanY, rect)) {
            float inset = M3.dp(getContext(), 4);
            rect.inset(inset, inset);
            float radius = M3.dp(getContext(), 18);
            canvas.drawRoundRect(rect, radius, radius, fill);
            canvas.drawRoundRect(rect, radius, radius, stroke);
        }
    }
}
