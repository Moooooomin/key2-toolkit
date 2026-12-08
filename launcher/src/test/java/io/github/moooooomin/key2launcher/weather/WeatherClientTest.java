package io.github.moooooomin.key2launcher.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Reading Open-Meteo's hourly block (org.json needs Robolectric on the PC). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class WeatherClientTest {

    private static final int SEOUL = 9 * 3600;

    @Test
    public void readsHourlyValuesInThePlacesTimeZone() throws Exception {
        JSONObject hourly = new JSONObject("{\"time\":[\"2026-12-08T10:00\",\"2026-12-08T11:00\",\"2026-12-08T12:00\"],"
                + "\"precipitation\":[1.5,0.6,null],\"precipitation_probability\":[100,null,40],"
                + "\"weather_code\":[61,53,3],\"temperature_2m\":[7.0,7.2,7.4]}");
        WeatherState.Hourly h = WeatherClient.hourly(hourly, SEOUL);
        assertEquals(3, h.size());
        assertEquals(java.time.LocalDateTime.of(2026, 12, 8, 10, 0).toEpochSecond(java.time.ZoneOffset.ofHours(9)) * 1000L, h.time[0]);
        assertEquals(3600_000L, h.time[1] - h.time[0]);
        assertEquals(1.5f, h.precip[0], 0.001f);
        assertTrue(Float.isNaN(h.precip[2]));
        assertEquals(-1, h.probability[1]);
        assertEquals(40, h.probability[2]);
        assertEquals(53, h.code[1]);
        assertEquals(7.4f, h.temp[2], 0.001f);
    }

    @Test
    public void missingFieldsAreUnknownNotAnError() throws Exception {
        WeatherState.Hourly h = WeatherClient.hourly(new JSONObject("{\"time\":[\"2026-12-08T10:00\",\"oops\"],\"precipitation\":[0.2]}"), SEOUL);
        assertEquals(1, h.size());   // the unreadable time is left out
        assertEquals(0.2f, h.precip[0], 0.001f);
        assertEquals(-1, h.probability[0]);
        assertEquals(-1, h.code[0]);
        assertTrue(Float.isNaN(h.temp[0]));
        assertSame(WeatherState.Hourly.NONE, WeatherClient.hourly(null, SEOUL));
        assertSame(WeatherState.Hourly.NONE, WeatherClient.hourly(new JSONObject("{}"), SEOUL));
    }
}
