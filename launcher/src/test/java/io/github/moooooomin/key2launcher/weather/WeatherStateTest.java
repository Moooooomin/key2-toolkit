package io.github.moooooomin.key2launcher.weather;

import static org.junit.Assert.assertEquals;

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
}
