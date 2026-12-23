package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import org.json.JSONArray;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import io.github.moooooomin.key2launcher.shots.NewScreensShotTest;

/** The home screen widgets: what they show, ticking off a to-do, and how they look. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class WidgetsTest {

    private final Context c = RuntimeEnvironment.getApplication();

    @Before
    public void todos() {
        c.getSharedPreferences("productivity", Context.MODE_PRIVATE).edit().putString("todos",
                "[{\"t\":\"우유 사기\",\"d\":true},{\"t\":\"보고서 보내기\",\"d\":false},{\"t\":\"치과 예약\",\"d\":false}]").commit();
    }

    private View show(RemoteViews views, String name, int w, int h) throws Exception {
        float d = c.getResources().getDisplayMetrics().density;
        FrameLayout parent = new FrameLayout(c);
        View v = views.apply(c, parent);
        parent.addView(v, new FrameLayout.LayoutParams(-1, -1));
        parent.measure(View.MeasureSpec.makeMeasureSpec((int) (w * d), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((int) (h * d), View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, parent.getMeasuredWidth(), parent.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(parent.getWidth(), parent.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        canvas.drawColor(0xFF4A6FA5);
        parent.draw(canvas);
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return v;
    }

    @Test
    public void openTodosFirst() throws Exception {
        View v = show(TodoWidget.build(c, 3), "widget_todo", 220, 150);
        ViewGroup rows = v.findViewById(R.id.rows);
        assertEquals(3, rows.getChildCount());
        assertEquals("보고서 보내기", ((TextView) rows.getChildAt(0).findViewById(R.id.text)).getText().toString());
        assertEquals("우유 사기", ((TextView) rows.getChildAt(2).findViewById(R.id.text)).getText().toString());
        assertTrue(((TextView) v.findViewById(R.id.title)).getText().toString().endsWith(" 2"));
        assertEquals(1, ((ViewGroup) TodoWidget.build(c, 1).apply(c, new FrameLayout(c)).findViewById(R.id.rows)).getChildCount());
    }

    @Test
    public void ticksOnlyTheTodoThatWasDrawn() throws Exception {
        Intent tick = new Intent(c, TodoWidget.class).setAction("io.github.moooooomin.key2launcher.TOGGLE_TODO").putExtra("index", 1);
        new TodoWidget().onReceive(c, new Intent(tick).putExtra("text", "다른 할 일"));
        assertFalse(todo(1));
        new TodoWidget().onReceive(c, new Intent(tick).putExtra("text", "보고서 보내기"));
        assertTrue(todo(1));
        assertFalse(todo(2));
    }

    private boolean todo(int i) throws Exception {
        return new JSONArray(c.getSharedPreferences("productivity", Context.MODE_PRIVATE).getString("todos", "")).getJSONObject(i).getBoolean("d");
    }

    @Test
    public void weatherWithAndWithoutHours() throws Exception {
        View empty = show(WeatherWidget.build(c, true), "widget_weather_empty", 300, 130);
        assertEquals(View.GONE, empty.findViewById(R.id.temp).getVisibility());
        NewScreensShotTest.seedWeather(c);
        View v = show(WeatherWidget.build(c, true), "widget_weather", 300, 130);
        assertEquals(6, ((ViewGroup) v.findViewById(R.id.rows)).getChildCount());
        assertEquals(0, ((ViewGroup) show(WeatherWidget.build(c, false), "widget_weather_small", 300, 70).findViewById(R.id.rows)).getChildCount());
    }
}
