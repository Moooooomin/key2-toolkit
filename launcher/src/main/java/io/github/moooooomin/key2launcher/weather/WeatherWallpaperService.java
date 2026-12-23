package io.github.moooooomin.key2launcher.weather;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import io.github.moooooomin.key2launcher.LauncherPrefs;

/**
 * The home screen's weather as a live wallpaper, so the rain and snow also show on the lock screen
 * and behind other home screens. Draws only while it can be seen, on its own thread; while the
 * launcher itself draws the weather sky over it ({@link #setCovered}) it rests.
 */
public class WeatherWallpaperService extends WallpaperService {

    private static final Set<SceneEngine> engines = new CopyOnWriteArraySet<>();
    private static volatile boolean covered;

    /** The weather wallpaper is set (its engine runs in this process), previews aside. */
    public static boolean active() {
        for (SceneEngine e : engines) if (!e.isPreview()) return true;
        return false;
    }

    /** The launcher shows the same sky on top: no need to draw it twice. */
    public static void setCovered(boolean on) {
        if (covered == on) return;
        covered = on;
        for (SceneEngine e : engines) e.update();
    }

    /** Opens Android's "set as wallpaper" page for it. */
    public static Intent chooser(Context context) {
        return new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, new ComponentName(context, WeatherWallpaperService.class));
    }

    @Override
    public Engine onCreateEngine() {
        return new SceneEngine();
    }

    private final class SceneEngine extends Engine {

        private final HandlerThread thread = new HandlerThread("weather-wallpaper");
        /** Held while a frame is drawn, so the surface isn't taken away in the middle of it. */
        private final Object frameLock = new Object();
        private Handler handler;
        private WeatherController weather;
        /** Used on {@link #thread} only. */
        private WeatherSceneView scene;
        private boolean running;
        private int width, height;
        private volatile boolean visible, surfaceReady;
        private final Runnable frame = this::draw;
        private final BroadcastReceiver power = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                update();
            }
        };

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            thread.start();
            handler = new Handler(thread.getLooper());
            weather = new WeatherController(WeatherWallpaperService.this);
            weather.setListener(state -> update());
            handler.post(() -> {
                scene = new WeatherSceneView(WeatherWallpaperService.this);
                scene.setHost(delay -> {
                    handler.removeCallbacks(frame);
                    handler.postDelayed(frame, delay);
                });
                scene.setMode(WeatherSceneView.MODE_SKY);
            });
            registerReceiver(power, new IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED));
            engines.add(this);
        }

        @Override
        public void onDestroy() {
            engines.remove(this);
            unregisterReceiver(power);
            weather.setListener(null);
            surfaceReady = false;
            thread.quitSafely();
            super.onDestroy();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            if (visible) weather.refreshIfStale();
            update();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            handler.post(() -> {
                width = w;
                height = h;
                scene.layout(0, 0, w, h);
            });
            surfaceReady = true;
            update();
            handler.post(frame);   // the new surface is empty until something is drawn, seen or not
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            synchronized (frameLock) {
                surfaceReady = false;
            }
            super.onSurfaceDestroyed(holder);
        }

        /** A steady colour: following the weather would recolour the whole system each time it changes. */
        @Override
        public WallpaperColors onComputeColors() {
            return new WallpaperColors(Color.valueOf(0xFF3A6EA5), Color.valueOf(0xFF9CC4E8), null);
        }

        /** Reads the weather and settings again, and starts or stops drawing. */
        void update() {
            handler.post(() -> {
                WeatherWallpaperService c = WeatherWallpaperService.this;
                WeatherState state = weather.cached();
                if (state != null) {
                    scene.setWeather(state.scene(), !state.isDay);
                    scene.setSunTimes(state.sunrise, state.sunset);
                    scene.setRainEnded(state.rainEndedAt());
                    boolean air = LauncherPrefs.weatherAir(c);
                    scene.setAir(air ? state.haze() : 0f, air ? state.hazeTint() : 0f);
                }
                scene.setWiper(LauncherPrefs.weatherWiper(c));
                scene.setBreath(LauncherPrefs.weatherBreath(c));
                scene.setPetals(LauncherPrefs.weatherPetals(c));
                scene.setQuality(LauncherPrefs.weatherQualityScale(c));
                PowerManager pm = getSystemService(PowerManager.class);
                scene.setPowerSave(pm != null && pm.isPowerSaveMode());
                boolean run = visible && (isPreview() || !covered);
                if (run && !running) scene.playIntro();
                running = run;
                scene.setHostVisible(run);
                handler.removeCallbacks(frame);
                if (run) handler.post(frame);
            });
        }

        private void draw() {
            if (scene == null || width == 0 || height == 0) return;
            synchronized (frameLock) {
                if (!surfaceReady) return;
                SurfaceHolder holder = getSurfaceHolder();
                Canvas canvas;
                try {
                    canvas = holder.lockHardwareCanvas();
                } catch (IllegalStateException | IllegalArgumentException e) {
                    return;   // the surface went away
                }
                if (canvas == null) return;
                try {
                    scene.drawHosted(canvas);
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        }
    }
}
