package io.github.moooooomin.key2launcher.weather;

import java.util.Locale;

/**
 * Current weather plus today's high/low, sunrise/sunset and air quality. Pure Java (no Android
 * types) so it can be unit-tested.
 */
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
    /** Today's sunrise and sunset (epoch ms), 0 when unknown. */
    public final long sunrise, sunset;
    /** Particulate matter (µg/m³) and the dust part of it (황사); NaN when unknown. */
    public final double pm10, pm25, dust;

    public WeatherState(double temperature, double max, double min, int code, boolean isDay, String place, long fetchedAt) {
        this(temperature, max, min, code, isDay, place, fetchedAt, 0L, 0L, Double.NaN, Double.NaN, Double.NaN);
    }

    public WeatherState(double temperature, double max, double min, int code, boolean isDay, String place, long fetchedAt,
                        long sunrise, long sunset, double pm10, double pm25, double dust) {
        this.temperature = temperature;
        this.max = max;
        this.min = min;
        this.code = code;
        this.isDay = isDay;
        this.place = place;
        this.fetchedAt = fetchedAt;
        this.sunrise = sunrise;
        this.sunset = sunset;
        this.pm10 = pm10;
        this.pm25 = pm25;
        this.dust = dust;
    }

    // ----- sun -----

    private static final long DAY_MS = 24L * 3600_000L;
    private static final double BLUE_HOUR_MS = 45 * 60_000.0;
    private static final double TWILIGHT_MS = 45 * 60_000.0;

    /**
     * How dark the sky is and how strong the dawn / dusk colours are at {@code now}: {night 0..1,
     * twilight 0..1}. Night turns on over the 45 minutes after sunset and off over the 45 minutes
     * before sunrise; twilight peaks at sunrise and sunset. Uses only the time of day, so a
     * cached day's times still work the next day. Null when the times are unknown.
     */
    public static float[] skyAt(long now, long sunrise, long sunset) {
        if (sunrise <= 0 || sunset <= 0) {
            return null;
        }
        double dRise = wrap(now - sunrise), dSet = wrap(now - sunset);
        double night;
        if (Math.abs(dSet) <= Math.abs(dRise)) {
            night = smooth(0, BLUE_HOUR_MS, dSet);
        } else {
            night = 1 - smooth(-BLUE_HOUR_MS, 0, dRise);
        }
        double twilight = Math.max(Math.exp(-sq(dRise / TWILIGHT_MS)), Math.exp(-sq(dSet / TWILIGHT_MS)));
        return new float[] {(float) night, (float) twilight};
    }

    /** {night, twilight} for this weather now, falling back to day / night when the sun times are unknown. */
    public float[] skyNow(long now) {
        float[] sky = skyAt(now, sunrise, sunset);
        return sky != null ? sky : new float[] {isDay ? 0f : 1f, 0f};
    }

    private static double wrap(long d) {
        long m = Math.floorMod(d, DAY_MS);
        return m > DAY_MS / 2 ? m - DAY_MS : m;
    }

    private static double smooth(double lo, double hi, double v) {
        double t = Math.max(0, Math.min(1, (v - lo) / (hi - lo)));
        return t * t * (3 - 2 * t);
    }

    private static double sq(double v) {
        return v * v;
    }

    // ----- air quality (Korean grades: 좋음 / 보통 / 나쁨 / 매우 나쁨) -----

    private static final String[] GRADES = {"좋음", "보통", "나쁨", "매우 나쁨"};

    static int gradePm10(double v) {
        return Double.isNaN(v) ? -1 : v <= 30 ? 0 : v <= 80 ? 1 : v <= 150 ? 2 : 3;
    }

    static int gradePm25(double v) {
        return Double.isNaN(v) ? -1 : v <= 15 ? 0 : v <= 35 ? 1 : v <= 75 ? 2 : 3;
    }

    /** 0 좋음 .. 3 매우 나쁨 (the worse of PM10 and PM2.5), -1 when unknown. */
    public int airGrade() {
        return Math.max(gradePm10(pm10), gradePm25(pm25));
    }

    /** True when most of the dust in the air is 황사 (desert dust) rather than smog. */
    public boolean yellowDust() {
        return !Double.isNaN(dust) && !Double.isNaN(pm10) && pm10 > 80 && dust >= 0.5 * pm10;
    }

    /** e.g. "초미세먼지 나쁨" or "황사 매우 나쁨" when the air is bad (나쁨 or worse), else "". */
    public String airWarning() {
        int grade = airGrade();
        if (grade < 2) return "";
        String what = yellowDust() ? "황사" : gradePm25(pm25) >= gradePm10(pm10) ? "초미세먼지" : "미세먼지";
        return what + " " + GRADES[grade];
    }

    /** e.g. "미세먼지 45 · 초미세먼지 22 (보통)", or "" when unknown. */
    public String airDetail() {
        int grade = airGrade();
        if (grade < 0) return "";
        StringBuilder b = new StringBuilder();
        if (!Double.isNaN(pm10)) b.append("미세먼지 ").append(Math.round(pm10));
        if (!Double.isNaN(pm25)) b.append(b.length() > 0 ? " · " : "").append("초미세먼지 ").append(Math.round(pm25));
        if (yellowDust()) b.append(" · 황사");
        return b.append(" (").append(GRADES[grade]).append(")").toString();
    }

    /** How hazy to draw the air, 0 (clean) .. 1 (very bad); starts in the upper half of 보통. */
    public float haze() {
        double a = Double.isNaN(pm25) ? 0 : (pm25 - 20) / 70.0;
        double b = Double.isNaN(pm10) ? 0 : (pm10 - 35) / 130.0;
        double v = Math.max(0, Math.min(1, Math.max(a, b)));
        return (float) Math.pow(v, 0.85);
    }

    /** 0 grey smog .. 1 yellow 황사, for the haze colour. */
    public float hazeTint() {
        if (Double.isNaN(dust) || Double.isNaN(pm10)) return 0f;
        double share = Math.max(0, Math.min(1, dust / Math.max(pm10, 1)));
        return (float) (share * smooth(40, 120, dust));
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

    /** Short line for the home screen, e.g. "서울 3° 맑음 · 7° / -2°". */
    public String glance() {
        return String.format(Locale.KOREA, "%s %d° %s · %d° / %d°",
                place, round(temperature), describe(code), round(max), round(min));
    }

    /** {@link #glance()} plus " · 미세먼지 나쁨" when the air is bad and {@code air} is on. */
    public String glance(boolean air) {
        String warning = air ? airWarning() : "";
        return warning.isEmpty() ? glance() : glance() + " · " + warning;
    }

    /** Rounds half away from zero, so -1.5° shows as -2° (Math.round would give -1°). */
    public static long round(double value) {
        return (long) Math.signum(value) * Math.round(Math.abs(value));
    }
}
