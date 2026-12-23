package io.github.moooooomin.key2toolkit.shots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.clip.ClipPickerActivity;
import io.github.moooooomin.key2toolkit.clip.ClipStore;
import io.github.moooooomin.key2toolkit.glance.GlanceScreenActivity;
import io.github.moooooomin.key2toolkit.macro.MacrosActivity;

/** Renders the clipboard picker, a macro's editor and the glance screen to build/shots. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class NewScreensShotTest {

    private final Application app = RuntimeEnvironment.getApplication();

    private static void save(Activity a, String name, int back) throws Exception {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(800));
        View decor = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(back);
        decor.draw(c);
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test
    public void clipboardPicker() throws Exception {
        for (String s : new String[] {"https://example.com/a/very/long/address?that=does&not=fit&in=one&line=of&the=card&at=all&really=not&ever", "서울시 중구 세종대로 110",
                "줄 하나\n줄 둘\n줄 셋", "역 앞 카페요"}) ClipStore.add(s, false);
        Activity a = Robolectric.buildActivity(ClipPickerActivity.class).setup().get();
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_J));
        save(a, "clip_picker.png", 0xFF7A8899);
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
        assertTrue("the key up would land in the app behind", !a.isFinishing());
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
        assertTrue(a.isFinishing());
        assertEquals("줄 하나\n줄 둘\n줄 셋", a.getSystemService(android.content.ClipboardManager.class).getPrimaryClip().getItemAt(0).getText().toString());
    }

    @Test
    public void macroEditor() throws Exception {
        ToolkitPrefs.get(app).edit().putString("macros", "[{\"n\":\"인사 보내기\",\"s\":[\"text:안녕하세요! {날짜} 일정 보내 드립니다.\",\"key:66\",\"wait:1000\",\"home\"]}]").commit();
        save(Robolectric.buildActivity(MacrosActivity.class, new Intent(app, MacrosActivity.class).putExtra("name", "인사 보내기")).setup().get(), "macro_editor.png", 0xFFFFFFFF);
    }

    @Test
    public void glanceScreen() throws Exception {
        save(Robolectric.buildActivity(GlanceScreenActivity.class, new Intent(app, GlanceScreenActivity.class)
                .putExtra("package", app.getPackageName()).putExtra("preview", true)).setup().get(), "glance.png", 0xFF000000);
    }
}
