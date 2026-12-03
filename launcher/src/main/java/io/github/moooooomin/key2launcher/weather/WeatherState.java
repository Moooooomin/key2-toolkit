package io.github.moooooomin.key2launcher.weather;

import java.util.Locale;

/** Current weather plus today's high/low. Pure Java (no Android types) so it can be unit-tested. */
public final class WeatherState {

    /** Animated scene to show for a weather code. */
    public enum Scene { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, THUNDER }

    public final double temperature;
    public final double max;
    public final double min;
    /** WMO weather interpretation code (as returned by Open-Meteo). */
    public final int code;
    public final boolean isDay;
    public final String place;
    public final long fetchedAt;

    public WeatherState(double temperature, double max, double min, int code, boolean isDay, String place, long fetchedAt) {
        this.temperature = temperature;
        this.max = max;
        this.min = min;
        this.code = code;
        this.isDay = isDay;
        this.place = place;
        this.fetchedAt = fetchedAt;
    }

    public Scene scene() {
        return sceneFor(code);
    }

    /** Maps WMO codes (0–99) to a scene. Unknown codes fall back to CLOUDY. */
    public static Scene sceneFor(int code) {
        if (code == 0) return Scene.CLEAR;
        if (code == 1 || code == 2) return Scene.PARTLY;
        if (code == 3) return Scene.CLOUDY;
        if (code == 45 || code == 48) return Scene.FOG;
        if (code >= 51 && code <= 57) return Scene.DRIZZLE;
        if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return Scene.RAIN;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return Scene.SNOW;
        if (code >= 95 && code <= 99) return Scene.THUNDER;
        return Scene.CLOUDY;
    }

    /** Short Korean description for a WMO code. */
    public static String describe(int code) {
        switch (code) {
            case 0: return "맑음";
            case 1: return "대체로 맑음";
            case 2: return "구름 조금";
            case 3: return "흐림";
            case 45: case 48: return "안개";
            case 51: case 53: case 55: return "이슬비";
            case 56: case 57: return "어는 이슬비";
            case 61: case 63: return "비";
            case 65: return "강한 비";
            case 66: case 67: return "어는 비";
            case 71: case 73: return "눈";
            case 75: return "많은 눈";
            case 77: return "싸락눈";
            case 80: case 81: return "소나기";
            case 82: return "강한 소나기";
            case 85: case 86: return "눈 소나기";
            case 95: return "뇌우";
            case 96: case 99: return "우박 동반 뇌우";
            default: return "흐림";
        }
    }

    /** e.g. "서울 · 3° 맑음 · 최고 7° 최저 -2°". */
    public String summary() {
        return String.format(Locale.KOREA, "%s · %d° %s · 최고 %d° 최저 %d°",
                place, round(temperature), describe(code), round(max), round(min));
    }

    /** Rounds half away from zero, so -1.5° shows as -2° (Math.round would give -1°). */
    public static long round(double value) {
        return (long) Math.signum(value) * Math.round(Math.abs(value));
    }
}
