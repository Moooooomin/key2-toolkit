package io.github.moooooomin.key2launcher.shots;

import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;
import java.time.LocalDateTime;

import io.github.moooooomin.key2launcher.ChargeClockActivity;
import io.github.moooooomin.key2launcher.ForecastActivity;
import io.github.moooooomin.key2launcher.weather.Forecast;

/** Renders the forecast sheet and the charging clock. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class NewScreensShotTest {

    private static void settle(long ms) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    static String forecast() {
        LocalDateTime from = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        int[] codes = {0, 2, 3, 61, 63, 71, 95, 45};
        StringBuilder time = new StringBuilder(), temp = new StringBuilder(), code = new StringBuilder(), chance = new StringBuilder(), day = new StringBuilder();
        for (int i = 0; i < 26; i++) {
            String c = i == 0 ? "" : ",";
            LocalDateTime at = from.plusHours(i);
            time.append(c).append('"').append(at.toString(), 0, 16).append('"');
            temp.append(c).append(Math.round(6 * Math.sin(i / 4.0)) - 2);
            code.append(c).append(codes[i / 3 % codes.length]);
            chance.append(c).append(i * 13 % 100);
            day.append(c).append(at.getHour() > 6 && at.getHour() < 18 ? 1 : 0);
        }
        StringBuilder date = new StringBuilder(), min = new StringBuilder(), max = new StringBuilder(), daily = new StringBuilder(), rain = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            String c = i == 0 ? "" : ",";
            date.append(c).append('"').append(from.toLocalDate().plusDays(i)).append('"');
            min.append(c).append(-8 + i * 2 % 5);
            max.append(c).append(2 + i * 3 % 7);
            daily.append(c).append(codes[i]);
            rain.append(c).append(i * 17 % 90);
        }
        return "{\"utc_offset_seconds\":" + java.time.ZoneId.systemDefault().getRules().getOffset(java.time.Instant.now()).getTotalSeconds()
                + ",\"hourly\":{\"time\":[" + time + "],\"temperature_2m\":[" + temp + "],\"weather_code\":[" + code
                + "],\"precipitation_probability\":[" + chance + "],\"is_day\":[" + day + "]},\"daily\":{\"time\":[" + date
                + "],\"weather_code\":[" + daily + "],\"temperature_2m_max\":[" + max + "],\"temperature_2m_min\":[" + min
                + "],\"precipitation_probability_max\":[" + rain + "]}}";
    }

    /** Weather loaded just now, and the forecast saved for the chosen city, so nothing asks the internet. */
    public static void seedWeather(android.content.Context app) {
        app.getSharedPreferences("weather_cache", 0).edit().putFloat("temp", 3f).putFloat("max", 6f).putFloat("min", -4f)
                .putInt("code", 61).putBoolean("day", true).putString("place", "서울").putLong("at", System.currentTimeMillis())
                .putString("forecast", forecast())
                .putString("forecast_place", String.format(java.util.Locale.US, "%.2f,%.2f",
                        io.github.moooooomin.key2launcher.LauncherPrefs.cityLat(app), io.github.moooooomin.key2launcher.LauncherPrefs.cityLon(app)))
                .putLong("forecast_at", System.currentTimeMillis()).commit();
    }

    @Test
    public void forecastSheet() throws Exception {
        android.app.Application app = org.robolectric.RuntimeEnvironment.getApplication();
        Forecast f = Forecast.parse(forecast());
        assertTrue(f.hours.size() == 26 && f.days.size() == 7);
        seedWeather(app);
        ForecastActivity activity = Robolectric.buildActivity(ForecastActivity.class).setup().get();
        Thread.sleep(1000);
        settle(300);
        Shots.save(Shots.overWallpaper(activity.getWindow().getDecorView()), "forecast.png");
    }

    @Test
    public void chargingClock() throws Exception {
        android.app.Application app = org.robolectric.RuntimeEnvironment.getApplication();
        app.sendStickyBroadcast(new android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED)
                .putExtra(android.os.BatteryManager.EXTRA_LEVEL, 86).putExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
                .putExtra(android.os.BatteryManager.EXTRA_STATUS, android.os.BatteryManager.BATTERY_STATUS_CHARGING));
        Activity activity = Robolectric.buildActivity(ChargeClockActivity.class).setup().get();
        settle(3000);
        View decor = activity.getWindow().getDecorView();
        Shots.save(Shots.draw(decor, 0xFF000000), "charge_clock.png");
        activity.finish();
    }
}
