package io.github.moooooomin.key2launcher.shots;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Helpers for the PNG renders under build/shots (looked at by hand; not compared). */
final class Shots {

    static final File OUT = new File("build/shots");

    private Shots() {
    }

    static void save(Bitmap bitmap, String name) throws IOException {
        OUT.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(OUT, name))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    /** Draws an already laid-out view over a background colour (0 = transparent). */
    static Bitmap draw(View view, int background) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, view.getWidth()), Math.max(1, view.getHeight()), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        if (background != 0) c.drawColor(background);
        view.draw(c);
        return b;
    }

    /** Lays a view out at a width with its natural height, then draws it. */
    static Bitmap drawTall(View view, int width, int background) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        return draw(view, background);
    }

    /** A stand-in for the system wallpaper behind the launcher window. */
    static Bitmap overWallpaper(View view) {
        Bitmap b = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setShader(new LinearGradient(0, 0, 0, b.getHeight(), new int[] {0xFF1F4E79, 0xFF5B7DB1, 0xFFC9A27E},
                new float[] {0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, b.getWidth(), b.getHeight(), p);
        view.draw(c);
        return b;
    }

    /** Images stacked top to bottom with a gap. */
    static Bitmap stack(List<Bitmap> parts, int gap, int background) {
        int w = 0, h = 0;
        for (Bitmap b : parts) {
            w = Math.max(w, b.getWidth());
            h += b.getHeight() + gap;
        }
        Bitmap out = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(background);
        int y = 0;
        for (Bitmap b : parts) {
            c.drawBitmap(b, 0, y, null);
            y += b.getHeight() + gap;
        }
        return out;
    }

    static <T extends View> List<T> find(View root, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(root, type, out);
        return out;
    }

    private static <T extends View> void collect(View v, Class<T> type, List<T> out) {
        if (type.isInstance(v)) out.add(type.cast(v));
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), type, out);
        }
    }

    /** Views whose content description starts with a prefix. */
    static List<View> byDescription(View root, String prefix) {
        List<View> out = new ArrayList<>();
        for (View v : find(root, View.class)) {
            CharSequence d = v.getContentDescription();
            if (d != null && d.toString().startsWith(prefix)) out.add(v);
        }
        return out;
    }
}
