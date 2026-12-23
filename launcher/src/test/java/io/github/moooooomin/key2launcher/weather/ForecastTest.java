package io.github.moooooomin.key2launcher.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Reading the hours and days ahead. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ForecastTest {

    private static final String JSON = "{\"utc_offset_seconds\":32400,\"hourly\":{"
            + "\"time\":[\"2026-12-23T22:00\",\"2026-12-23T23:00\",\"2026-12-24T00:00\"],"
            + "\"temperature_2m\":[1.4,null,-0.4],\"weather_code\":[61,61,71],\"precipitation_probability\":[80,70,null],\"is_day\":[0,0,0]},"
            + "\"daily\":{\"time\":[\"2026-12-23\",\"2026-12-24\"],\"weather_code\":[61,71],"
            + "\"temperature_2m_max\":[4.2,1.0],\"temperature_2m_min\":[-2.0,null]}}";

    @Test
    public void readsHoursAndDaysAndSkipsHoles() throws Exception {
        Forecast f = Forecast.parse(JSON);
        assertEquals(2, f.hours.size());
        assertEquals(22, f.hours.get(0).hourOfDay);
        assertEquals(80, f.hours.get(0).probability);
        assertEquals(-1, f.hours.get(1).probability);
        assertEquals(java.time.Instant.parse("2026-12-23T13:00:00Z").toEpochMilli(), f.hours.get(0).at);
        assertEquals(1, f.days.size());
        assertEquals(java.time.LocalDate.of(2026, 12, 23), f.days.get(0).date);
        assertEquals(-1, f.days.get(0).probability);
    }

    @Test
    public void keepsTheHourWeAreIn() throws Exception {
        Forecast f = Forecast.parse(JSON);
        long at = f.hours.get(0).at;
        assertEquals(2, f.hoursFrom(at + 59 * 60_000L, 24).size());
        assertEquals(1, f.hoursFrom(at + 61 * 60_000L, 24).size());
        assertEquals(1, f.hoursFrom(at, 1).size());
        assertTrue(f.hoursFrom(at + 24 * 3600_000L, 24).isEmpty());
    }
}
