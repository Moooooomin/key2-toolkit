package io.github.moooooomin.key2launcher.weather;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import io.github.moooooomin.key2launcher.LauncherPrefs;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import io.github.moooooomin.key2.common.Tr;

/** Loads weather for the configured place (or current location), caches it, refreshes when stale. */
public final class WeatherController {

    public interface Listener {
        void onWeather(WeatherState state);
    }

    private static final long MAX_AGE_MS = 30 * 60 * 1000L;
    private static final String CACHE = "weather_cache";

    private final Context context;
    private final SharedPreferences cache;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private Listener listener;
    private boolean loading;

    public WeatherController(Context context) {
        this.context = context.getApplicationContext();
        this.cache = context.getSharedPreferences(CACHE, Context.MODE_PRIVATE);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Last saved weather, or null. */
    public WeatherState cached() {
        if (!cache.contains("code")) {
            return null;
        }
        return new WeatherState(
                cache.getFloat("temp", 0f), cache.getFloat("max", 0f), cache.getFloat("min", 0f),
                cache.getInt("code", 3), cache.getBoolean("day", true),
                cache.getString("place", LauncherPrefs.DEFAULT_CITY), cache.getLong("at", 0L),
                cache.getLong("sunrise", 0L), cache.getLong("sunset", 0L),
                cache.getFloat("pm10", Float.NaN), cache.getFloat("pm25", Float.NaN), cache.getFloat("dust", Float.NaN),
                WeatherState.Hourly.decode(cache.getString("hourly", "")), cache.getLong("wet_at", 0L));
    }

    /**
     * Remembers the last update that saw rain, so a sky that cleared up between two updates still
     * counts as "just after rain" (for the rainbow) even if the hourly data has nothing.
     */
    private WeatherState withLastWet(WeatherState s) {
        WeatherState.Scene scene = s.scene();
        boolean rain = scene == WeatherState.Scene.DRIZZLE || scene == WeatherState.Scene.RAIN || scene == WeatherState.Scene.THUNDER;
        return s.withLastWetAt(rain ? s.fetchedAt : cache.getLong("wet_at", 0L));
    }

    public void refreshIfStale() {
        WeatherState last = cached();
        if (last == null || System.currentTimeMillis() - last.fetchedAt > MAX_AGE_MS) {
            refresh();
        }
    }

    public void refresh() {
        if (loading || !LauncherPrefs.weatherEnabled(context)) {
            return;
        }
        loading = true;
        executor.execute(() -> {
            WeatherState state = null;
            try {
                double lat = LauncherPrefs.cityLat(context);
                double lon = LauncherPrefs.cityLon(context);
                String place = LauncherPrefs.cityName(context);
                Location location = LauncherPrefs.useLocation(context) ? lastKnownLocation() : null;
                if (location != null) {
                    lat = location.getLatitude();
                    lon = location.getLongitude();
                    place = placeName(location);
                }
                state = withLastWet(WeatherClient.fetch(lat, lon, place));
                save(state);
            } catch (Exception ignored) {
                // Offline or service error: keep showing the cached weather.
            }
            WeatherState result = state;
            main.post(() -> {
                loading = false;
                if (result != null && listener != null) {
                    listener.onWeather(result);
                }
            });
        });
    }

    private void save(WeatherState s) {
        cache.edit()
                .putFloat("temp", (float) s.temperature).putFloat("max", (float) s.max).putFloat("min", (float) s.min)
                .putInt("code", s.code).putBoolean("day", s.isDay).putString("place", s.place).putLong("at", s.fetchedAt)
                .putLong("sunrise", s.sunrise).putLong("sunset", s.sunset)
                .putFloat("pm10", (float) s.pm10).putFloat("pm25", (float) s.pm25).putFloat("dust", (float) s.dust)
                .putString("hourly", s.hourly.encode()).putLong("wet_at", s.lastWetAt)
                .apply();
    }

    private Location lastKnownLocation() {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        LocationManager lm = context.getSystemService(LocationManager.class);
        Location best = null;
        for (String provider : new String[] {LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) {
                    best = l;
                }
            } catch (SecurityException | IllegalArgumentException ignored) {
                // Provider missing or permission revoked.
            }
        }
        return best;
    }

    @SuppressWarnings("deprecation")
    private String placeName(Location location) {
        try {
            if (Geocoder.isPresent()) {
                List<Address> list = new Geocoder(context, Tr.isKorean() ? Locale.KOREA : Locale.getDefault()).getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    String name = a.getSubLocality() != null ? a.getSubLocality()
                            : a.getLocality() != null ? a.getLocality() : a.getAdminArea();
                    if (name != null) {
                        return name;
                    }
                }
            }
        } catch (Exception ignored) {
            // Geocoder unavailable.
        }
        return Tr.t("현재 위치");
    }
}
