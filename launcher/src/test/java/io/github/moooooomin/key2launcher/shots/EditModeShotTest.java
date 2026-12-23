package io.github.moooooomin.key2launcher.shots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.view.View;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowLauncherApps;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.TreeMap;

import io.github.moooooomin.key2launcher.HomeStore;
import io.github.moooooomin.key2launcher.LauncherActivity;
import io.github.moooooomin.key2launcher.HomeGridView;
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2launcher.Workspace;

/** Renders the home screen, then edit mode (long-press an empty spot): shrunk pages, page actions, add page. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class EditModeShotTest {

    private static final String[] NAMES = {"메시지", "날씨", "캘린더", "지도", "사진", "음악", "메일", "메모", "시계", "계산기"};

    @Before
    public void setUp() {
        Context app = RuntimeEnvironment.getApplication();
        LauncherPrefs.get(app).edit().putBoolean(LauncherPrefs.ONBOARDING_DONE, true).putBoolean(LauncherPrefs.SETUP_DONE, true)
                .putBoolean(LauncherPrefs.WEATHER_ENABLED, false).apply();
        // A few launcher apps, best effort (the shadow API differs between Robolectric versions).
        try {
            ShadowLauncherApps launcherApps = Shadow.extract(app.getSystemService(LauncherApps.class));
            UserHandle user = Process.myUserHandle();
            for (int i = 0; i < NAMES.length; i++) {
                ActivityInfo info = new ActivityInfo();
                info.packageName = "com.example.app" + i;
                info.name = info.packageName + ".Main";
                info.nonLocalizedLabel = NAMES[i];
                info.applicationInfo = new ApplicationInfo();
                info.applicationInfo.packageName = info.packageName;
                info.applicationInfo.nonLocalizedLabel = NAMES[i];
                info.exported = true;
                launcherApps.addActivity(user, launcherActivityInfo(app, info, user));
            }
            HomeStore store = new HomeStore(app);
            TreeMap<Integer, String> cells = new TreeMap<>();
            for (int i = 0; i < 5; i++) cells.put(HomeStore.index(0, i), new ComponentName("com.example.app" + i, "com.example.app" + i + ".Main").flattenToString());
            for (int i = 5; i < 9; i++) cells.put(HomeStore.index(1, i - 5), new ComponentName("com.example.app" + i, "com.example.app" + i + ".Main").flattenToString());
            store.save(0, cells);
        } catch (Throwable t) {
            System.out.println("No fake apps: " + t);
        }
    }

    /** LauncherActivityInfo has only hidden constructors; fill whichever one this SDK has. */
    private static LauncherActivityInfo launcherActivityInfo(Context context, ActivityInfo info, UserHandle user) throws Exception {
        StringBuilder seen = new StringBuilder();
        for (java.lang.reflect.Constructor<?> ctor : LauncherActivityInfo.class.getDeclaredConstructors()) {
            seen.append(ctor).append(" | ");
            Class<?>[] types = ctor.getParameterTypes();
            Object[] args = new Object[types.length];
            boolean ok = true;
            for (int i = 0; i < types.length; i++) {
                args[i] = argument(types[i], context, info, user);
                if (args[i] == null && types[i] != Object.class && !types[i].getName().contains("Incremental")) ok = false;
            }
            if (!ok) continue;
            ctor.setAccessible(true);
            try {
                LauncherActivityInfo made = (LauncherActivityInfo) ctor.newInstance(args);
                if (made.getComponentName() != null) return made;   // some constructors leave it empty
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // try the next one
            }
        }
        throw new IllegalStateException("no usable constructor: " + seen);
    }

    private static Object argument(Class<?> type, Context context, ActivityInfo info, UserHandle user) throws Exception {
        if (type == Context.class) return context;
        if (type == ActivityInfo.class) return info;
        if (type == UserHandle.class) return user;
        if (type.getName().endsWith("LauncherActivityInfoInternal")) {
            for (java.lang.reflect.Constructor<?> ctor : type.getDeclaredConstructors()) {
                Class<?>[] types = ctor.getParameterTypes();
                if (!java.util.Arrays.asList(types).contains(ActivityInfo.class)) continue;   // (the order of constructors varies)
                Object[] args = new Object[types.length];
                for (int i = 0; i < types.length; i++) {
                    if (types[i] == ActivityInfo.class) args[i] = info;
                    else if (types[i] == UserHandle.class) args[i] = user;
                    else if (types[i].getName().contains("IncrementalStatesInfo")) {
                        try {
                            args[i] = types[i].getDeclaredConstructor(boolean.class, float.class, long.class).newInstance(false, 1f, 0L);
                        } catch (ReflectiveOperationException e) {
                            args[i] = null;
                        }
                    }
                }
                ctor.setAccessible(true);
                try {
                    return ctor.newInstance(args);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // try the next one
                }
            }
        }
        return null;
    }

    private static Object call(Object target, String method, Object... args) throws Exception {
        for (Method m : target.getClass().getDeclaredMethods()) {
            if (m.getName().equals(method) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(method);
    }

    private static void settle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(800));
    }

    @Test
    public void editMode() throws Exception {
        LauncherActivity activity = Robolectric.buildActivity(LauncherActivity.class).setup().get();
        settle();
        View decor = activity.getWindow().getDecorView();
        Shots.save(Shots.overWallpaper(decor), "home_normal.png");

        call(activity, "enterEditMode");
        settle();
        Shots.save(Shots.overWallpaper(decor), "home_edit.png");

        Workspace workspace = Shots.find(decor, Workspace.class).get(0);
        assertTrue(workspace.isEditing());
        int pagesBefore = workspace.pageCount();
        workspace.setCurrentPage(workspace.pageCount(), false);   // the add-page card
        settle();
        Shots.save(Shots.overWallpaper(decor), "home_edit_addcard.png");

        call(activity, "onEditPageTapped", workspace.pageCount());   // tap "+"
        settle();
        assertEquals(pagesBefore + 1, workspace.pageCount());
        Shots.save(Shots.overWallpaper(decor), "home_edit_added.png");

        call(activity, "exitEditMode", true);
        settle();
        assertTrue(!workspace.isEditing());
        Shots.save(Shots.overWallpaper(decor), "home_after_edit.png");

        // The productivity tab on its to-do list.
        activity.getSharedPreferences("productivity", android.content.Context.MODE_PRIVATE).edit().putInt("tab", 1)
                .putString("todos", "[{\"t\":\"우유 사기\",\"d\":true},{\"t\":\"보고서 보내기\",\"d\":false}]").apply();
        call(activity, "openProductivity");
        settle();
        Shots.save(Shots.overWallpaper(decor), "home_productivity.png");
    }

    /** A widget from a backup shows as a box in its place. */
    @Test
    public void lostWidgetBox() throws Exception {
        HomeStore store = new HomeStore(RuntimeEnvironment.getApplication());
        TreeMap<Integer, String> cells = store.cells(0, 5);
        cells.put(HomeStore.index(3, 0), HomeStore.lost("com.example.gone/.Widget", 3, 2));
        store.save(0, cells);
        LauncherActivity activity = Robolectric.buildActivity(LauncherActivity.class).setup().get();
        settle();
        Shots.save(Shots.overWallpaper(activity.getWindow().getDecorView()), "home_lost_widget.png");
    }

    @Test
    public void productivityCalendar() throws Exception {
        android.app.Application app = RuntimeEnvironment.getApplication();
        shadowOf(app).grantPermissions(android.Manifest.permission.READ_CALENDAR);
        app.getSharedPreferences("productivity", android.content.Context.MODE_PRIVATE).edit().putInt("tab", 0).apply();
        LauncherActivity activity = Robolectric.buildActivity(LauncherActivity.class).setup().get();
        settle();
        call(activity, "openProductivity");
        settle();
        Shots.save(Shots.overWallpaper(activity.getWindow().getDecorView()), "home_productivity_calendar.png");
    }

    private static HomeGridView firstPage(LauncherActivity activity) {
        return Shots.find(activity.getWindow().getDecorView(), Workspace.class).get(0).page(0);
    }

    /** Coming back to the home screen keeps it as it is, and builds it again only when something it shows changed. */
    @Test
    public void rebuiltOnlyWhenChanged() {
        ActivityController<LauncherActivity> c = Robolectric.buildActivity(LauncherActivity.class).setup();
        settle();
        c.pause().stop().restart().resume();   // (the first layout may have noted its number of rows)
        settle();
        LauncherActivity activity = c.get();
        HomeGridView before = firstPage(activity);

        c.pause().stop().restart().resume();
        settle();
        assertSame(before, firstPage(activity));

        c.pause().stop();
        LauncherPrefs.get(activity).edit().putBoolean(LauncherPrefs.LABELS_HOME, false).apply();   // a setting
        c.restart().resume();
        settle();
        HomeGridView settings = firstPage(activity);
        assertNotSame(before, settings);

        c.pause().stop();
        activity.onShortcutsChanged("com.example.app1");   // a chat app's new shortcuts: none of them is on the home screen
        c.restart().resume();
        settle();
        assertSame(settings, firstPage(activity));

        c.pause().stop();
        activity.onAppsChanged();   // an app was updated meanwhile
        assertSame(settings, firstPage(activity));   // not while out of sight
        c.restart().resume();
        settle();
        assertNotSame(settings, firstPage(activity));
    }

    private static boolean weatherMoves(LauncherActivity activity) throws Exception {
        java.lang.reflect.Field scene = LauncherActivity.class.getDeclaredField("sceneView");
        scene.setAccessible(true);
        Object view = scene.get(activity);
        java.lang.reflect.Field animate = view.getClass().getDeclaredField("animate");
        animate.setAccessible(true);
        return animate.getBoolean(view);
    }

    /** The drawer lists its apps when it opens (nothing is listed while closed), and the weather behind it rests. */
    @Test
    public void drawerListsAppsAndRestsTheWeather() throws Exception {
        LauncherActivity activity = Robolectric.buildActivity(LauncherActivity.class).setup().get();
        settle();
        androidx.recyclerview.widget.RecyclerView list = Shots.find(activity.getWindow().getDecorView(),
                androidx.recyclerview.widget.RecyclerView.class).get(0);
        assertTrue(weatherMoves(activity));

        call(activity, "openDrawer", "", false);
        settle();
        int all = list.getAdapter().getItemCount();
        assertTrue("apps listed: " + all, all > NAMES.length);
        assertTrue(!weatherMoves(activity));
        Shots.save(Shots.overWallpaper(activity.getWindow().getDecorView()), "home_drawer.png");

        activity.getOnBackPressedDispatcher().onBackPressed();
        settle();
        assertTrue(weatherMoves(activity));

        call(activity, "openDrawer", "날씨", true);   // typed on the home screen
        settle();
        int found = list.getAdapter().getItemCount();
        assertTrue("found: " + found, found >= 3 && found < all);   // the heading, the one app and the web search
        Shots.save(Shots.overWallpaper(activity.getWindow().getDecorView()), "home_drawer_search.png");
        activity.getOnBackPressedDispatcher().onBackPressed();
        settle();

        call(activity, "openDrawer", "", false);   // and all of them again
        settle();
        assertEquals(all, list.getAdapter().getItemCount());

        activity.getOnBackPressedDispatcher().onBackPressed();
        call(activity, "openProductivity");
        assertTrue(!weatherMoves(activity));
    }
}
