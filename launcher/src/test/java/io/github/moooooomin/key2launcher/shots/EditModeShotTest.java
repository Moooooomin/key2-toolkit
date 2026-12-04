package io.github.moooooomin.key2launcher.shots;

import static org.junit.Assert.assertEquals;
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
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowLauncherApps;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.TreeMap;

import io.github.moooooomin.key2launcher.HomeStore;
import io.github.moooooomin.key2launcher.LauncherActivity;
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
}
