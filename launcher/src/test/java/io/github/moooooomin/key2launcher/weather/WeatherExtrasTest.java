package io.github.moooooomin.key2launcher.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Rainbow after rain, spring petals and the "rain soon" line. */
public class WeatherExtrasTest {

    private static final long H = 3600_000L, M = 60_000L;
    /** The update time in these tests: 14:20 on some day (ms since a midnight). */
    private static final long FETCH = 14 * H + 20 * M;

    /** Hourly values for the hours ending at 12:00 .. 18:00 (index 0 = 11-12, 3 = 14-15, ...). */
    private static WeatherState.Hourly hours(float[] precip, int[] prob, int[] code, float temp) {
        long[] t = new long[precip.length];
        float[] tp = new float[precip.length];
        for (int i = 0; i < t.length; i++) {
            t[i] = 12 * H + i * H;
            tp[i] = temp;
        }
        return new WeatherState.Hourly(t, precip, prob, code, tp);
    }

    private static WeatherState state(int code, WeatherState.Hourly hourly, long lastWetAt) {
        return new WeatherState(12, 15, 8, code, true, "서울", FETCH, 0L, 0L, Double.NaN, Double.NaN, Double.NaN, hourly, lastWetAt);
    }

    private static final int[] DRY_CODES = {3, 3, 3, 3, 3, 3, 3};
    private static final float[] NO_RAIN = {0f, 0f, 0f, 0f, 0f, 0f, 0f};

    // ----- rain soon -----

    @Test
    public void rainWithinTheHour() {
        // 14-15 is under way at 14:20 (70%): "within the hour".
        WeatherState s = state(3, hours(NO_RAIN, new int[] {0, 5, 10, 70, 90, 40, 10}, DRY_CODES, 12f), 0L);
        WeatherState.Soon soon = s.precipitationSoon(FETCH);
        assertNotNull(soon);
        assertEquals(1, soon.hours);
        assertEquals(70, soon.probability);
        assertFalse(soon.snow);
        assertEquals("1시간 안에 비 소식 (70%)", soon.text());
    }

    @Test
    public void rainInTheHourAfter() {
        // Only 16-17 is likely: it starts 1 h 40 min after 14:20.
        WeatherState s = state(3, hours(NO_RAIN, new int[] {0, 0, 0, 20, 30, 80, 90}, DRY_CODES, 12f), 0L);
        WeatherState.Soon soon = s.precipitationSoon(FETCH);
        assertNotNull(soon);
        assertEquals(2, soon.hours);
        assertEquals("2시간 안에 비 소식 (80%)", soon.text());
        // Further away than two hours: nothing yet.
        WeatherState later = state(3, hours(NO_RAIN, new int[] {0, 0, 0, 20, 30, 50, 90}, DRY_CODES, 12f), 0L);
        assertNull(later.precipitationSoon(FETCH));
    }

    @Test
    public void enoughRainForecastCountsEvenWithALowChance() {
        WeatherState s = state(2, hours(new float[] {0f, 0f, 0f, 0f, 0.3f, 0f, 0f}, new int[] {0, 0, 0, 10, 40, 10, 0}, DRY_CODES, 12f), 0L);
        assertEquals("1시간 안에 비 소식 (40%)", s.precipitationSoon(FETCH).text());
        // 0.1 mm at 40% is not worth a line.
        WeatherState light = state(2, hours(new float[] {0f, 0f, 0f, 0f, 0.1f, 0f, 0f}, new int[] {0, 0, 0, 10, 40, 10, 0}, DRY_CODES, 12f), 0L);
        assertNull(light.precipitationSoon(FETCH));
        // Unknown chance: just the words.
        WeatherState noChance = state(2, hours(new float[] {0f, 0f, 0f, 0.5f, 0f, 0f, 0f}, new int[] {-1, -1, -1, -1, -1, -1, -1}, DRY_CODES, 12f), 0L);
        assertEquals("1시간 안에 비 소식", noChance.precipitationSoon(FETCH).text());
    }

    @Test
    public void snowSoonByCodeOrTemperature() {
        int[] codes = {3, 3, 3, 73, 73, 3, 3};
        WeatherState s = state(3, hours(NO_RAIN, new int[] {0, 0, 0, 80, 80, 0, 0}, codes, 3f), 0L);
        assertEquals("곧 눈 소식 (80%)", s.precipitationSoon(FETCH).text());
        WeatherState cold = state(3, hours(NO_RAIN, new int[] {0, 0, 0, 65, 0, 0, 0}, DRY_CODES, -2f), 0L);
        assertTrue(cold.precipitationSoon(FETCH).snow);
        // A rain code wins over the cold.
        WeatherState freezingRain = state(3, hours(NO_RAIN, new int[] {0, 0, 0, 65, 0, 0, 0}, new int[] {3, 3, 3, 66, 3, 3, 3}, -1f), 0L);
        assertFalse(freezingRain.precipitationSoon(FETCH).snow);
    }

    @Test
    public void noRainSoonLineWhileItRainsOrWhenTheForecastIsOld() {
        int[] prob = {90, 90, 90, 90, 90, 90, 90};
        assertNull(state(61, hours(NO_RAIN, prob, DRY_CODES, 12f), 0L).precipitationSoon(FETCH));   // raining now
        assertNull(state(71, hours(NO_RAIN, prob, DRY_CODES, 0f), 0L).precipitationSoon(FETCH));    // snowing now
        assertNull(state(3, hours(NO_RAIN, prob, DRY_CODES, 12f), 0L).precipitationSoon(FETCH + 4 * H));
        assertNull(state(3, WeatherState.Hourly.NONE, 0L).precipitationSoon(FETCH));
        // The line moves on with the clock: at 16:30 the 16-17 hour is "within the hour".
        WeatherState s = state(3, hours(NO_RAIN, new int[] {0, 0, 0, 0, 0, 80, 0}, DRY_CODES, 12f), 0L);
        assertEquals(2, s.precipitationSoon(FETCH).hours);
        assertEquals(1, s.precipitationSoon(16 * H + 30 * M).hours);
        assertNull(s.precipitationSoon(17 * H + 10 * M));   // that hour is over
    }

    // ----- rainbow -----

    @Test
    public void rainEndedAtTheEndOfTheLastRainyHour() {
        // Rain 11-13, dry since: it stopped around 13:00. Rain 12-14: around 14:00.
        WeatherState s = state(1, hours(new float[] {1.2f, 0.4f, 0f, 0f, 0f, 0f, 0f}, new int[7], new int[] {61, 61, 3, 3, 3, 3, 3}, 12f), 0L);
        WeatherState s2 = state(1, hours(new float[] {0f, 1.2f, 0.4f, 0f, 0f, 0f, 0f}, new int[7], new int[] {3, 61, 61, 3, 3, 3, 3}, 12f), 0L);
        assertEquals(13 * H, s.rainEndedAt());
        assertEquals(14 * H, s2.rainEndedAt());
    }

    @Test
    public void rainInTheHourUnderWayEndedBeforeTheUpdate() {
        // 14-15 has drizzle in it, but it is dry at 14:20: it stopped before the update.
        WeatherState s = state(0, hours(new float[] {0f, 0f, 0f, 0.3f, 0f, 0f, 0f}, new int[7], new int[] {3, 3, 3, 51, 3, 3, 3}, 12f), 0L);
        assertEquals(FETCH, s.rainEndedAt());
        // Rain forecast for later doesn't count as "after rain".
        WeatherState later = state(0, hours(new float[] {0f, 0f, 0f, 0f, 2f, 0f, 0f}, new int[7], new int[] {3, 3, 3, 3, 61, 3, 3}, 12f), 0L);
        assertEquals(0L, later.rainEndedAt());
    }

    @Test
    public void noRainbowWhileRainingOrAfterSnow() {
        WeatherState.Hourly rain = hours(new float[] {0f, 0f, 1f, 0f, 0f, 0f, 0f}, new int[7], new int[] {3, 3, 61, 3, 3, 3, 3}, 12f);
        assertEquals(0L, state(61, rain, 0L).rainEndedAt());   // still raining
        WeatherState.Hourly snow = hours(new float[] {0f, 0f, 1f, 0f, 0f, 0f, 0f}, new int[7], new int[] {3, 3, 73, 3, 3, 3, 3}, -1f);
        assertEquals(0L, state(3, snow, 0L).rainEndedAt());
        // Precipitation without a code: rain if it is mild, snow if it is freezing.
        WeatherState.Hourly unknownMild = hours(new float[] {0f, 0f, 1f, 0f, 0f, 0f, 0f}, new int[7], new int[] {-1, -1, -1, -1, -1, -1, -1}, 8f);
        assertEquals(14 * H, state(3, unknownMild, 0L).rainEndedAt());
        WeatherState.Hourly unknownCold = hours(new float[] {0f, 0f, 1f, 0f, 0f, 0f, 0f}, new int[7], new int[] {-1, -1, -1, -1, -1, -1, -1}, -3f);
        assertEquals(0L, state(3, unknownCold, 0L).rainEndedAt());
    }

    @Test
    public void anEarlierUpdateThatSawRainCounts() {
        WeatherState s = state(1, WeatherState.Hourly.NONE, FETCH - 35 * M);
        assertEquals(FETCH - 35 * M, s.rainEndedAt());
        assertEquals(0L, state(1, WeatherState.Hourly.NONE, 0L).rainEndedAt());
    }

    @Test
    public void rainbowFadesOutWithinAnHour() {
        long end = 14 * H;
        assertEquals(1f, WeatherState.rainbowFade(end, end), 0.001f);
        assertEquals(1f, WeatherState.rainbowFade(end + 30 * M, end), 0.001f);
        float fading = WeatherState.rainbowFade(end + 48 * M, end);
        assertTrue(fading > 0.1f && fading < 0.9f);
        assertEquals(0f, WeatherState.rainbowFade(end + 61 * M, end), 0.001f);
        assertEquals(0f, WeatherState.rainbowFade(end, 0L), 0.001f);
        assertTrue(WeatherState.rainbowSky(WeatherState.Scene.PARTLY));
        assertFalse(WeatherState.rainbowSky(WeatherState.Scene.RAIN));
        assertFalse(WeatherState.rainbowSky(WeatherState.Scene.FOG));
    }

    // ----- petals -----

    @Test
    public void petalsInCherryBlossomSeasonOnDryDays() {
        assertFalse(WeatherState.petalSeason(3, 24));
        assertTrue(WeatherState.petalSeason(3, 25));
        assertTrue(WeatherState.petalSeason(4, 5));
        assertTrue(WeatherState.petalSeason(4, 20));
        assertFalse(WeatherState.petalSeason(4, 21));
        assertFalse(WeatherState.petalSeason(12, 8));
        assertTrue(WeatherState.petalWeather(WeatherState.Scene.CLEAR));
        assertTrue(WeatherState.petalWeather(WeatherState.Scene.CLOUDY));
        assertFalse(WeatherState.petalWeather(WeatherState.Scene.DRIZZLE));
        assertFalse(WeatherState.petalWeather(WeatherState.Scene.SNOW));
        assertFalse(WeatherState.petalWeather(WeatherState.Scene.FOG));
    }

    // ----- cache -----

    @Test
    public void hourlySurvivesTheCache() {
        WeatherState.Hourly h = new WeatherState.Hourly(new long[] {12 * H, 13 * H}, new float[] {0.4f, Float.NaN},
                new int[] {70, -1}, new int[] {61, -1}, new float[] {7.5f, Float.NaN});
        WeatherState.Hourly back = WeatherState.Hourly.decode(h.encode());
        assertEquals(2, back.size());
        assertEquals(13 * H, back.time[1]);
        assertEquals(0.4f, back.precip[0], 0.0001f);
        assertTrue(Float.isNaN(back.precip[1]));
        assertEquals(70, back.probability[0]);
        assertEquals(-1, back.code[1]);
        assertTrue(Float.isNaN(back.temp[1]));
        assertSame(WeatherState.Hourly.NONE, WeatherState.Hourly.decode(""));
        assertSame(WeatherState.Hourly.NONE, WeatherState.Hourly.decode(null));
        assertEquals(1, WeatherState.Hourly.decode("x,1,2;" + 12 * H + ",0.5,60,61,3.0;7,8").size());   // damaged entries skipped
    }
}
