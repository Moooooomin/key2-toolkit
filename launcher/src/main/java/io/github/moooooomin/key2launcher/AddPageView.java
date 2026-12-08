package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/** Edit mode: the card after the last page; tap it to add an empty page (as in One UI). */
public final class AddPageView extends View {

    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint plus = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    public AddPageView(Context context) {
        super(context);
        float dp = M3.dp(context, 1);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(2f * dp);
        outline.setColor(0xB3FFFFFF);
        outline.setPathEffect(new DashPathEffect(new float[] {10f * dp, 8f * dp}, 0));
        fill.setColor(0x14FFFFFF);
        plus.setColor(0xFFFFFFFF);
        plus.setStrokeWidth(3f * dp);
        plus.setStrokeCap(Paint.Cap.ROUND);
        text.setColor(0xFFFFFFFF);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(16f * dp);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setShadowLayer(6f * dp, 0, dp, 0x99000000);
        setContentDescription(Tr.t("페이지 추가"));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = M3.dp(getContext(), 1);
        float radius = 28 * dp;
        r.set(0, 0, getWidth(), getHeight());
        canvas.drawRoundRect(r, radius, radius, fill);
        r.inset(outline.getStrokeWidth(), outline.getStrokeWidth());
        canvas.drawRoundRect(r, radius, radius, outline);

        float cx = getWidth() / 2f, cy = getHeight() / 2f - 16 * dp;
        plus.setStyle(Paint.Style.FILL);
        plus.setColor(0x33FFFFFF);
        canvas.drawCircle(cx, cy, 36 * dp, plus);
        plus.setStyle(Paint.Style.STROKE);
        plus.setColor(0xFFFFFFFF);
        float arm = 14 * dp;
        canvas.drawLine(cx - arm, cy, cx + arm, cy, plus);
        canvas.drawLine(cx, cy - arm, cx, cy + arm, plus);
        canvas.drawText(Tr.t("페이지 추가"), cx, cy + 36 * dp + 30 * dp, text);
    }
}
