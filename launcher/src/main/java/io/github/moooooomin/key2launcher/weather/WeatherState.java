package io.github.moooooomin.key2launcher.weather;

import java.util.Locale;
import io.github.moooooomin.key2.common.Tr;

/**
 * Current weather plus today's high/low, sunrise/sunset, air quality and the hourly precipitation
 * around now (for "rain soon" and the rainbow after rain). Pure Java (no Android types) so it can be
 * unit-tested.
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
    /** Precipitation hour by hour, a few hours back and ahead of {@link #fetchedAt}; never null. */
    public final Hourly hourly;
    /** When rain was last seen in an earlier update (epoch ms), 0 = not recently. Kept by WeatherController. */
    public final long lastWetAt;

    public WeatherState(double temperature, double max, double min, int code, boolean isDay, String place, long fetchedAt) {
        this(temperature, max, min, code, isDay, place, fetchedAt, 0L, 0L, Double.NaN, Double.NaN, Double.NaN);
    }

    public WeatherState(double temperature, double max, double min, int code, boolean isDay, String place, long fetchedAt,
                        long sunrise, long sunset, double pm10, double pm25, double dust) {
        this(temperature, max, min, code, isDay, place, fetchedAt, sunrise, sunset, pm10, pm25, dust, Hourly.NONE, 0L);
    }

    public WeatherState(double temperature, double max, double min, int code, boolean isDay, String place, long fetchedAt,
                        long sunrise, long sunset, double pm10, double pm25, double dust, Hourly hourly, long lastWetAt) {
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
        this.hourly = hourly != null ? hourly : Hourly.NONE;
        this.lastWetAt = lastWetAt;
    }

    /** The same weather with {@link #lastWetAt} set. */
    public WeatherState withLastWetAt(long at) {
        return new WeatherState(temperature, max, min, code, isDay, place, fetchedAt, sunrise, sunset, pm10, pm25, dust, hourly, at);
    }

    // ----- hourly precipitation -----

    /**
     * Open-Meteo's hourly values. Each one covers the hour before its time stamp: the value at 14:00
     * is the rain from 13:00 to 14:00. Missing values are NaN (amounts, temperature) or -1 (chance, code).
     */
    public static final class Hourly {
        public static final Hourly NONE = new Hourly(new long[0], new float[0], new int[0], new int[0], new float[0]);

        /** End of the hour each value covers (epoch ms), ascending. */
        public final long[] time;
        /** Rain, showers and snow in that hour (mm). */
        public final float[] precip;
        /** Chance of more than 0.1 mm in that hour (%). */
        public final int[] probability;
        /** WMO weather code for that hour. */
        public final int[] code;
        /** Temperature (°C). */
        public final float[] temp;

        public Hourly(long[] time, float[] precip, int[] probability, int[] code, float[] temp) {
            int n = time.length;
            if (precip.length != n || probability.length != n || code.length != n || temp.length != n) {
                throw new IllegalArgumentException("hourly arrays differ in length");
            }
            this.time = time;
            this.precip = precip;
            this.probability = probability;
            this.code = code;
            this.temp = temp;
        }

        public int size() {
            return time.length;
        }

        /** "time,precip,probability,code,temp;..." for the weather cache. */
        public String encode() {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < time.length; i++) {
                if (i > 0) b.append(';');
                b.append(time[i]).append(',').append(Float.isNaN(precip[i]) ? "" : Float.toString(precip[i]))
                        .append(',').append(probability[i]).append(',').append(code[i])
                        .append(',').append(Float.isNaN(temp[i]) ? "" : Float.toString(temp[i]));
            }
            return b.toString();
        }

        /** Reads {@link #encode()}'s text back; entries it can't read are skipped, never throws. */
        public static Hourly decode(String text) {
            if (text == null || text.isEmpty()) return NONE;
            String[] items = text.split(";");
            long[] t = new long[items.length];
            float[] p = new float[items.length], tp = new float[items.length];
            int[] pr = new int[items.length], c = new int[items.length];
            int n = 0;
            for (String item : items) {
                String[] f = item.split(",", -1);
                if (f.length < 5) continue;
                try {
                    t[n] = Long.parseLong(f[0]);
                    p[n] = f[1].isEmpty() ? Float.NaN : Float.parseFloat(f[1]);
                    pr[n] = Integer.parseInt(f[2]);
                    c[n] = Integer.parseInt(f[3]);
                    tp[n] = f[4].isEmpty() ? Float.NaN : Float.parseFloat(f[4]);
                    n++;
                } catch (NumberFormatException ignored) {
                    // a damaged entry: leave it out
                }
            }
            if (n == 0) return NONE;
            return new Hourly(java.util.Arrays.copyOf(t, n), java.util.Arrays.copyOf(p, n), java.util.Arrays.copyOf(pr, n),
                    java.util.Arrays.copyOf(c, n), java.util.Arrays.copyOf(tp, n));
        }

        /** Rain (not snow) fell in hour i: a rain code, or at least 0.1 mm that wasn't snow. */
        boolean rained(int i) {
            if (isRainCode(code[i])) return true;
            if (isSnowCode(code[i]) || !(precip[i] >= 0.1f)) return false;
            return !(temp[i] <= 0.5f);   // NaN (unknown) counts as rain
        }

        /** Hour i is likely snow rather than rain: a snow code, or cold enough without a rain code. */
        boolean snowy(int i) {
            return isSnowCode(code[i]) || (!isRainCode(code[i]) && temp[i] <= 1f);
        }
    }

    /** Drizzle, rain, showers and thunderstorms (WMO). */
    static boolean isRainCode(int code) {
        return (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || (code >= 95 && code <= 99);
    }

    /** Snow, snow grains and snow showers (WMO). */
    static boolean isSnowCode(int code) {
        return (code >= 71 && code <= 77) || code == 85 || code == 86;
    }

    /** It is raining, drizzling, storming or snowing now. */
    public boolean precipitatingNow() {
        Scene s = scene();
        return s == Scene.DRIZZLE || s == Scene.RAIN || s == Scene.THUNDER || s == Scene.SNOW;
    }

    // ----- rainbow after rain -----

    /** How far back rain still counts, and how long after it the rainbow shows (fading out over the last part). */
    private static final long RAIN_LOOKBACK_MS = 3 * 3600_000L;
    static final long RAINBOW_MS = 60 * 60_000L, RAINBOW_FADE_MS = 25 * 60_000L;

    /**
     * When the rain stopped (epoch ms), or 0 if it is still raining or hasn't rained lately: the end of
     * the last hour with rain in the hourly data (the weather now is dry, so rain in an hour that began
     * before this update ended before it), or the last update that still saw rain ({@link #lastWetAt}).
     * Snow doesn't count. Depends only on this update, not on the clock.
     */
    public long rainEndedAt() {
        if (precipitatingNow()) return 0L;
        long end = lastWetAt > 0 && lastWetAt <= fetchedAt ? lastWetAt : 0L;
        for (int i = 0; i < hourly.size(); i++) {
            long t = hourly.time[i];
            if (t - 3600_000L < fetchedAt && t >= fetchedAt - RAIN_LOOKBACK_MS && hourly.rained(i)) {
                end = Math.max(end, Math.min(t, fetchedAt));
            }
        }
        return end;
    }

    /** Rainbow strength 0..1 at {@code now} for rain that stopped at {@code endedAt}: full, then fading out an hour after. */
    public static float rainbowFade(long now, long endedAt) {
        if (endedAt <= 0 || now < endedAt - 5 * 60_000L) return 0f;
        long age = now - endedAt;
        if (age >= RAINBOW_MS) return 0f;
        return (float) (1 - smooth(RAINBOW_MS - RAINBOW_FADE_MS, RAINBOW_MS, age));
    }

    /** Skies a rainbow can show in: the sun out between the clouds (under a full overcast it barely shows). */
    public static boolean rainbowSky(Scene scene) {
        return scene == Scene.CLEAR || scene == Scene.PARTLY || scene == Scene.CLOUDY;
    }

    // ----- spring petals -----

    /** Cherry blossom season in Korea, roughly: from Jeju's first blossoms to Seoul's last. */
    static final int PETALS_FROM_MONTH = 3, PETALS_FROM_DAY = 25, PETALS_TO_MONTH = 4, PETALS_TO_DAY = 20;

    /** True from 25 March to 20 April (inclusive). */
    public static boolean petalSeason(int month, int dayOfMonth) {
        int d = month * 100 + dayOfMonth;
        return d >= PETALS_FROM_MONTH * 100 + PETALS_FROM_DAY && d <= PETALS_TO_MONTH * 100 + PETALS_TO_DAY;
    }

    /** Petals drift on dry days: not in rain, snow or fog. */
    public static boolean petalWeather(Scene scene) {
        return scene == Scene.CLEAR || scene == Scene.PARTLY || scene == Scene.CLOUDY;
    }

    // ----- rain soon -----

    /** Rain or snow expected soon (for the line under the weather). */
    public static final class Soon {
        /** 1 = within the hour, 2 = in the hour after. */
        public final int hours;
        /** Chance (%), -1 when unknown. */
        public final int probability;
        public final boolean snow;

        public Soon(int hours, int probability, boolean snow) {
            this.hours = hours;
            this.probability = probability;
            this.snow = snow;
        }

        /** e.g. "1시간 안에 비 소식 (70%)" or "곧 눈 소식 (70%)". */
        public String text() {
            String what = snow ? Tr.t("곧 눈 소식") : String.format(Locale.KOREA, Tr.t("%d시간 안에 비 소식"), hours);
            return probability >= 0 ? String.format(Locale.KOREA, "%s (%d%%)", what, probability) : what;
        }
    }

    /** "Rain soon" thresholds: a likely chance, or enough rain forecast to notice. */
    static final int SOON_PROBABILITY = 60;
    static final float SOON_PRECIP_MM = 0.2f;
    /** Older forecasts than this are not used for "rain soon". */
    private static final long SOON_MAX_AGE_MS = 3 * 3600_000L;

    /**
     * Rain or snow on the way while it is dry now: the first hour starting within the next two hours
     * with at least a 60% chance or 0.2 mm forecast; null when there is none (or the forecast is old).
     */
    public Soon precipitationSoon(long now) {
        if (precipitatingNow() || now - fetchedAt > SOON_MAX_AGE_MS || now < fetchedAt - 3600_000L) return null;
        for (int i = 0; i < hourly.size(); i++) {
            long start = hourly.time[i] - 3600_000L;
            if (hourly.time[i] <= now || start >= now + 2 * 3600_000L) continue;
            boolean likely = hourly.probability[i] >= SOON_PROBABILITY || hourly.precip[i] >= SOON_PRECIP_MM;
            if (likely) {
                return new Soon(start < now + 3600_000L ? 1 : 2, hourly.probability[i], hourly.snowy(i));
            }
        }
        return null;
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

    private static final String[] GRADES = {Tr.t("좋음"), Tr.t("보통"), Tr.t("나쁨"), Tr.t("매우 나쁨")};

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
        String what = yellowDust() ? Tr.t("황사") : gradePm25(pm25) >= gradePm10(pm10) ? Tr.t("초미세먼지") : Tr.t("미세먼지");
        return what + " " + GRADES[grade];
    }

    /** e.g. "미세먼지 45 · 초미세먼지 22 (보통)", or "" when unknown. */
    public String airDetail() {
        int grade = airGrade();
        if (grade < 0) return "";
        StringBuilder b = new StringBuilder();
        if (!Double.isNaN(pm10)) b.append(Tr.t("미세먼지 ")).append(Math.round(pm10));
        if (!Double.isNaN(pm25)) b.append(b.length() > 0 ? " · " : "").append(Tr.t("초미세먼지 ")).append(Math.round(pm25));
        if (yellowDust()) b.append(Tr.t(" · 황사"));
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
            case 0: return Tr.t("맑음");
            case 1: return Tr.t("대체로 맑음");
            case 2: return Tr.t("구름 조금");
            case 3: return Tr.t("흐림");
            case 45: case 48: return Tr.t("안개");
            case 51: case 53: case 55: return Tr.t("이슬비");
            case 56: case 57: return Tr.t("어는 이슬비");
            case 61: case 63: return Tr.t("비");
            case 65: return Tr.t("강한 비");
            case 66: case 67: return Tr.t("어는 비");
            case 71: case 73: return Tr.t("눈");
            case 75: return Tr.t("많은 눈");
            case 77: return Tr.t("싸락눈");
            case 80: case 81: return Tr.t("소나기");
            case 82: return Tr.t("강한 소나기");
            case 85: case 86: return Tr.t("눈 소나기");
            case 95: return Tr.t("뇌우");
            case 96: case 99: return Tr.t("우박 동반 뇌우");
            default: return Tr.t("흐림");
        }
    }

    /** e.g. "서울 · 3° 맑음 · 최고 7° 최저 -2°". */
    public String summary() {
        return String.format(Locale.KOREA, Tr.t("%s · %d° %s · 최고 %d° 최저 %d°"),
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
