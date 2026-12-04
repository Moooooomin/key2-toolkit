package io.github.moooooomin.key2launcher.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WeatherStateTest {

    @Test
    public void mapsWmoCodesToScenes() {
        assertEquals(WeatherState.Scene.CLEAR, WeatherState.sceneFor(0));
        assertEquals(WeatherState.Scene.PARTLY, WeatherState.sceneFor(2));
        assertEquals(WeatherState.Scene.CLOUDY, WeatherState.sceneFor(3));
        assertEquals(WeatherState.Scene.FOG, WeatherState.sceneFor(48));
        assertEquals(WeatherState.Scene.DRIZZLE, WeatherState.sceneFor(53));
        assertEquals(WeatherState.Scene.RAIN, WeatherState.sceneFor(63));
        assertEquals(WeatherState.Scene.RAIN, WeatherState.sceneFor(81));
        assertEquals(WeatherState.Scene.SNOW, WeatherState.sceneFor(75));
        assertEquals(WeatherState.Scene.SNOW, WeatherState.sceneFor(86));
        assertEquals(WeatherState.Scene.THUNDER, WeatherState.sceneFor(95));
        assertEquals(WeatherState.Scene.CLOUDY, WeatherState.sceneFor(42));
    }

    @Test
    public void summaryRoundsTemperatures() {
        WeatherState s = new WeatherState(2.6, 7.4, -1.5, 0, true, "서울", 0L);
        assertEquals("서울 · 3° 맑음 · 최고 7° 최저 -2°", s.summary());
    }

    @Test
    public void glanceIsShortAndRounded() {
        WeatherState s = new WeatherState(-0.5, 4.5, -3.2, 61, false, "부산", 0L);
        assertEquals("부산 -1° 비 · 5° / -3°", s.glance());
    }

    private static final long H = 3600_000L, M = 60_000L;
    private static final long RISE = 7 * H + 30 * M, SET = 17 * H + 15 * M;   // ms of a day, as if UTC

    @Test
    public void nightAndTwilightFollowTheSun() {
        float[] noon = WeatherState.skyAt(12 * H, RISE, SET);
        assertEquals(0f, noon[0], 0.001f);
        assertTrue(noon[1] < 0.01f);
        float[] atSunset = WeatherState.skyAt(SET, RISE, SET);
        assertEquals(0f, atSunset[0], 0.001f);
        assertEquals(1f, atSunset[1], 0.001f);
        float[] blueHour = WeatherState.skyAt(SET + 30 * M, RISE, SET);
        assertTrue(blueHour[0] > 0.5f && blueHour[0] < 1f);
        assertTrue(blueHour[1] > 0.4f);
        float[] midnight = WeatherState.skyAt(24 * H, RISE, SET);
        assertEquals(1f, midnight[0], 0.001f);
        float[] dawn = WeatherState.skyAt(RISE - 20 * M, RISE, SET);
        assertTrue(dawn[0] > 0.1f && dawn[0] < 0.9f);
        // A cached day keeps working the next day: only the time of day counts.
        assertEquals(atSunset[1], WeatherState.skyAt(SET + 24 * H, RISE, SET)[1], 0.001f);
        assertNull(WeatherState.skyAt(12 * H, 0L, 0L));
    }

    private static WeatherState air(double pm10, double pm25, double dust) {
        return new WeatherState(10, 12, 3, 0, true, "서울", 0L, 0L, 0L, pm10, pm25, dust);
    }

    @Test
    public void airGradesUseTheKoreanScale() {
        assertEquals(0, air(25, 10, 1).airGrade());
        assertEquals(1, air(60, 20, 1).airGrade());
        assertEquals(2, air(60, 40, 1).airGrade());          // PM2.5 is the worse one
        assertEquals(3, air(180, 40, 1).airGrade());
        assertEquals(-1, air(Double.NaN, Double.NaN, Double.NaN).airGrade());
        assertEquals("", air(60, 20, 1).airWarning());
        assertEquals("초미세먼지 나쁨", air(60, 40, 1).airWarning());
        assertEquals("황사 매우 나쁨", air(200, 40, 150).airWarning());
        assertEquals("서울 10° 맑음 · 12° / 3° · 초미세먼지 나쁨", air(60, 40, 1).glance(true));
        assertEquals("서울 10° 맑음 · 12° / 3°", air(60, 40, 1).glance(false));
    }

    @Test
    public void hazeGrowsWithBadAir() {
        assertEquals(0f, air(25, 10, 1).haze(), 0.001f);
        assertTrue(air(60, 40, 1).haze() > 0.2f);
        assertTrue(air(180, 90, 1).haze() > 0.9f);
        assertTrue(air(200, 40, 150).hazeTint() > 0.6f);    // mostly desert dust: yellow
        assertTrue(air(120, 70, 5).hazeTint() < 0.05f);      // smog: grey
    }
}
