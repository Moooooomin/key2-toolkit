package io.github.moooooomin.key2toolkit.hub;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.app.Notification;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Process;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import io.github.moooooomin.key2toolkit.R;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class HubWidgetTest {

    private final Application app = RuntimeEnvironment.getApplication();

    @After
    public void after() {
        HubStore.reset();
    }

    private View show(int rows, String name) throws Exception {
        float d = app.getResources().getDisplayMetrics().density;
        FrameLayout parent = new FrameLayout(app);
        View v = HubWidget.build(app, rows).apply(app, parent);
        parent.addView(v, new FrameLayout.LayoutParams(-1, -1));
        parent.measure(View.MeasureSpec.makeMeasureSpec((int) (300 * d), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((int) (180 * d), View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, parent.getMeasuredWidth(), parent.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(parent.getWidth(), parent.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        canvas.drawColor(0xFF4A6FA5);
        parent.draw(canvas);
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return v;
    }

    @Test
    public void newestRowsAndTheEmptyWidget() throws Exception {
        assertEquals(View.VISIBLE, show(3, "widget_hub_empty.png").findViewById(R.id.empty).getVisibility());
        ToolkitPrefs.get(app).edit().putBoolean(HubStore.PREF_ENABLED, true).commit();
        HubStore.attach(new HubStore.Source() {
            @Override public void requery() { }
            @Override public void cancel(String key) { }
        });
        StatusBarNotification[] active = new StatusBarNotification[5];
        for (int i = 0; i < active.length; i++) {
            Notification n = new Notification.Builder(app, "c").setSmallIcon(android.R.drawable.ic_dialog_email)
                    .setContentTitle("보낸 사람 " + i).setContentText("오늘 회의 자료를 보냈습니다. 확인해 주시고 의견이 있으면 알려 주세요 " + i).build();
            active[i] = new StatusBarNotification("com.app" + i, "com.app" + i, i, null, Process.myUid(), 0, 0, n, Process.myUserHandle(), 1000L + i);
        }
        HubStore.update(app, active, null);
        View v = show(3, "widget_hub.png");
        assertEquals(View.GONE, v.findViewById(R.id.empty).getVisibility());
        assertEquals(3, ((ViewGroup) v.findViewById(R.id.rows)).getChildCount());
    }

    @Test
    public void rowsFitTheHeight() {
        assertEquals(1, HubWidget.rows(60));
        assertEquals(3, HubWidget.rows(180));
        assertEquals(8, HubWidget.rows(2000));
    }
}
