package io.github.moooooomin.key2launcher.preview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.google.android.material.R;
import io.github.moooooomin.key2.common.Tr;

/**
 * Two phones in the current theme: the app drawer (with themed icons when on) and a settings screen,
 * so a colour or brightness choice shows where it applies.
 */
public final class ThemePreview extends DrawerPreview {

    public ThemePreview(Context context) {
        super(context, 230);
    }

    @Override
    protected void onDraw(Canvas c) {
        float scale = getHeight() / (PHONE_H + 16f);
        float w = PHONE_W * scale, gap = 20 * scale * 2.2f;
        float left = (getWidth() - (2 * w + gap)) / 2f;
        beginPhone(c, left, 8 * scale, scale);
        drawDrawer(c);
        endPhone(c);
        beginPhone(c, left + w + gap, 8 * scale, scale);
        drawSettings(c);
        endPhone(c);
    }

    private void drawSettings(Canvas c) {
        int surface = color(R.attr.colorSurface);
        int container = color(R.attr.colorSurfaceContainer);
        int onSurface = color(R.attr.colorOnSurface);
        int onVariant = color(R.attr.colorOnSurfaceVariant);
        int primary = color(R.attr.colorPrimary);
        p.setColor(surface);
        c.drawRect(x(0), y(0), x(PHONE_W), y(PHONE_H), p);
        statusBar(c, onSurface);

        text.setTextAlign(Paint.Align.LEFT);
        text.setTypeface(Typeface.DEFAULT);
        label(c, Tr.t("설정"), 20, 96, 34, onSurface, false);

        String[] groups = {Tr.t("홈 화면"), Tr.t("앱 서랍")};
        String[][] titles = {{Tr.t("한 줄에 놓을 앱 개수"), Tr.t("알림 점"), Tr.t("팝업 위젯")}, {Tr.t("자주 쓰는 앱"), Tr.t("글자별로 나눠 보기")}};
        boolean[][] on = {{false, true, true}, {true, false}};
        float yy = 128;
        for (int g = 0; g < groups.length; g++) {
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            label(c, groups[g], 24, yy + 18, 14, primary, false);
            text.setTypeface(Typeface.DEFAULT);
            yy += 28;
            for (int i = 0; i < titles[g].length; i++) {
                p.setColor(container);
                r.set(x(12), y(yy), x(PHONE_W - 12), y(yy + 72));
                c.drawRoundRect(r, (i == 0 ? 20 : 6) * k, (i == 0 ? 20 : 6) * k, p);
                p.setColor(color(R.attr.colorSecondaryContainer));
                c.drawCircle(x(48), y(yy + 36), 20 * k, p);
                p.setColor(color(R.attr.colorOnSecondaryContainer));
                c.drawCircle(x(48), y(yy + 36), 6 * k, p);
                label(c, titles[g][i], 82, yy + 33, 16, onSurface, false);
                label(c, i == 0 && g == 0 ? Tr.t("4개 · 5개 · 6개") : Tr.t("켜면 바로 바뀝니다"), 82, yy + 54, 13, onVariant, false);
                if (!(g == 0 && i == 0)) toggle(c, PHONE_W - 60, yy + 36, on[g][i]);
                yy += 76;
            }
            yy += 8;
        }
        text.setTextAlign(Paint.Align.CENTER);
    }

    /** Material 3 switch. */
    private void toggle(Canvas c, float cx, float cy, boolean checked) {
        r.set(x(cx - 26), y(cy - 16), x(cx + 26), y(cy + 16));
        if (checked) {
            p.setColor(color(R.attr.colorPrimary));
            c.drawRoundRect(r, 16 * k, 16 * k, p);
            p.setColor(color(R.attr.colorOnPrimary));
            c.drawCircle(x(cx + 10), y(cy), 12 * k, p);
        } else {
            p.setColor(color(R.attr.colorSurfaceContainerHighest));
            c.drawRoundRect(r, 16 * k, 16 * k, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * k);
            p.setColor(color(R.attr.colorOutline));
            c.drawRoundRect(r, 16 * k, 16 * k, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x(cx - 10), y(cy), 8 * k, p);
        }
    }
}
