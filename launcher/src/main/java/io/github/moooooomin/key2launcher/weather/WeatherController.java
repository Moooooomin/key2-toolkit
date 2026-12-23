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
                Location location = LauncherPrefs.useLocation(context) ? lastKnownLocation() : null;
                String place = location != null ? placeName(location) : LauncherPrefs.cityName(context);
                double[] at = position(location);
                state = withLastWet(WeatherClient.fetch(at[0], at[1], place));
                save(state);
                io.github.moooooomin.key2launcher.WeatherWidget.refreshAll(context);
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

    /** {latitude, longitude} the weather is for: the phone's place if there is one, else the chosen city. */
    private double[] position(Location location) {
        return location != null ? new double[] {location.getLatitude(), location.getLongitude()}
                : new double[] {LauncherPrefs.cityLat(context), LauncherPrefs.cityLon(context)};
    }

    /** The hours and days loaded last, or null. */
    public Forecast savedForecast() {
        try {
            return Forecast.parse(cache.getString("forecast", ""));
        } catch (org.json.JSONException e) {
            return null;   // nothing saved yet
        }
    }

    /**
     * The next hours and days, on the main thread: the saved ones at once if there are any, then new
     * ones if those are old or for another place. Null when there is nothing and it can't be loaded.
     */
    public void loadForecast(java.util.function.Consumer<Forecast> result) {
        executor.execute(() -> {
            double[] at = position(LauncherPrefs.useLocation(context) ? lastKnownLocation() : null);
            String place = String.format(Locale.US, "%.2f,%.2f", at[0], at[1]);
            Forecast saved = place.equals(cache.getString("forecast_place", "")) ? savedForecast() : null;
            Forecast first = saved;
            if (first != null) main.post(() -> result.accept(first));
            long age = System.currentTimeMillis() - cache.getLong("forecast_at", 0L);
            if (saved != null && age >= 0 && age < MAX_AGE_MS) return;
            Forecast fresh = null;
            try {
                String json = WeatherClient.fetchForecast(at[0], at[1]);
                fresh = Forecast.parse(json);
                cache.edit().putString("forecast", json).putString("forecast_place", place)
                        .putLong("forecast_at", System.currentTimeMillis()).apply();
                io.github.moooooomin.key2launcher.WeatherWidget.refreshAll(context);
            } catch (Exception ignored) {
                // Offline or service error: the saved forecast stays.
            }
            Forecast latest = fresh;
            if (latest != null || first == null) main.post(() -> result.accept(latest));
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
