package io.github.moooooomin.key2launcher.weather;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import io.github.moooooomin.key2.common.Tr;

/**
 * Open-Meteo client (free, no API key). Coordinates are rounded to two decimals (~1 km)
 * before they leave the phone. Call from a background thread.
 */
public final class WeatherClient {

    /** A place found by name. */
    public static final class Place {
        public final String name;
        public final double lat;
        public final double lon;

        Place(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private static final int TIMEOUT_MS = 10_000;

    private WeatherClient() {
    }

    public static WeatherState fetch(double lat, double lon, String place) throws IOException, JSONException {
        String url = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f"
                        + "&current=temperature_2m,weather_code,is_day"
                        + "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset&timezone=auto&forecast_days=1"
                        // A few hours back (did it just stop raining?) and ahead (is rain coming?).
                        + "&hourly=precipitation,precipitation_probability,weather_code,temperature_2m"
                        + "&past_hours=3&forecast_hours=6",
                lat, lon);
        JSONObject root = new JSONObject(get(url));
        JSONObject current = root.getJSONObject("current");
        JSONObject daily = root.getJSONObject("daily");
        int offset = root.optInt("utc_offset_seconds", 0);
        // Air quality comes from a second Open-Meteo service; the weather still shows without it.
        double pm10 = Double.NaN, pm25 = Double.NaN, dust = Double.NaN;
        try {
            JSONObject air = new JSONObject(get(String.format(Locale.US,
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.2f&longitude=%.2f"
                            + "&current=pm10,pm2_5,dust&timezone=auto", lat, lon))).getJSONObject("current");
            pm10 = air.optDouble("pm10", Double.NaN);
            pm25 = air.optDouble("pm2_5", Double.NaN);
            dust = air.optDouble("dust", Double.NaN);
        } catch (IOException | JSONException ignored) {
            // No air quality this time.
        }
        return new WeatherState(
                current.getDouble("temperature_2m"),
                firstDouble(daily.getJSONArray("temperature_2m_max")),
                firstDouble(daily.getJSONArray("temperature_2m_min")),
                current.getInt("weather_code"),
                current.optInt("is_day", 1) == 1,
                place,
                System.currentTimeMillis(),
                localTime(daily.optJSONArray("sunrise"), offset),
                localTime(daily.optJSONArray("sunset"), offset),
                pm10, pm25, dust, hourly(root.optJSONObject("hourly"), offset), 0L);
    }

    /** The next day hour by hour and the next week day by day, as the service sends it (see {@link Forecast#parse}). */
    static String fetchForecast(double lat, double lon) throws IOException {
        return get(String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f"
                        + "&hourly=temperature_2m,weather_code,precipitation_probability,is_day&forecast_hours=30"
                        + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                        + "&timezone=auto&forecast_days=7", lat, lon));
    }

    /** The hourly block; anything missing or unreadable just leaves those values unknown. */
    static WeatherState.Hourly hourly(JSONObject hourly, int utcOffsetSeconds) {
        JSONArray time = hourly == null ? null : hourly.optJSONArray("time");
        if (time == null || time.length() == 0) return WeatherState.Hourly.NONE;
        JSONArray precip = hourly.optJSONArray("precipitation");
        JSONArray prob = hourly.optJSONArray("precipitation_probability");
        JSONArray code = hourly.optJSONArray("weather_code");
        JSONArray temp = hourly.optJSONArray("temperature_2m");
        int n = time.length();
        long[] t = new long[n];
        float[] p = new float[n], tp = new float[n];
        int[] pr = new int[n], c = new int[n];
        int count = 0;
        for (int i = 0; i < n; i++) {
            long at = localTime(time, i, utcOffsetSeconds);
            if (at <= 0 || (count > 0 && at <= t[count - 1])) continue;
            t[count] = at;
            p[count] = precip == null ? Float.NaN : (float) precip.optDouble(i, Double.NaN);
            pr[count] = prob == null ? -1 : prob.optInt(i, -1);
            c[count] = code == null ? -1 : code.optInt(i, -1);
            tp[count] = temp == null ? Float.NaN : (float) temp.optDouble(i, Double.NaN);
            count++;
        }
        if (count == 0) return WeatherState.Hourly.NONE;
        return new WeatherState.Hourly(java.util.Arrays.copyOf(t, count), java.util.Arrays.copyOf(p, count),
                java.util.Arrays.copyOf(pr, count), java.util.Arrays.copyOf(c, count), java.util.Arrays.copyOf(tp, count));
    }

    /** "2026-12-04T07:33" in the place's time zone -> epoch ms; 0 when missing. */
    static long localTime(JSONArray array, int utcOffsetSeconds) {
        return localTime(array, 0, utcOffsetSeconds);
    }

    /** The same for item {@code index}. */
    static long localTime(JSONArray array, int index, int utcOffsetSeconds) {
        if (array == null || array.length() <= index) return 0L;
        try {
            return java.time.LocalDateTime.parse(array.getString(index))
                    .toEpochSecond(java.time.ZoneOffset.ofTotalSeconds(utcOffsetSeconds)) * 1000L;
        } catch (JSONException | java.time.DateTimeException e) {
            return 0L;
        }
    }

    /**
     * Looks up a city by name. Major Korean cities come from {@link KoreanCities} (works offline);
     * anything else goes to Open-Meteo's geocoder, preferring capitals and big cities over villages
     * or mountains with the same name. Returns null when nothing is found.
     */
    public static Place geocode(String name) throws IOException, JSONException {
        Object[] local = KoreanCities.find(name);
        if (local != null) {
            return new Place((String) local[0], (double) local[1], (double) local[2]);
        }
        String url = "https://geocoding-api.open-meteo.com/v1/search?count=10&language=" + (Tr.isKorean() ? "ko" : "en") + "&format=json&name="
                + URLEncoder.encode(name.trim(), "UTF-8");
        JSONArray results = new JSONObject(get(url)).optJSONArray("results");
        if (results == null || results.length() == 0) {
            return null;
        }
        JSONObject best = null;
        int bestRank = Integer.MAX_VALUE;
        long bestPopulation = -1;
        for (int i = 0; i < results.length(); i++) {
            JSONObject r = results.getJSONObject(i);
            int rank = featureRank(r.optString("feature_code"));
            long population = r.optLong("population", 0);
            if (rank < bestRank || (rank == bestRank && population > bestPopulation)) {
                best = r;
                bestRank = rank;
                bestPopulation = population;
            }
        }
        return new Place(best.optString("name", name), best.getDouble("latitude"), best.getDouble("longitude"));
    }

    /** GeoNames feature codes: capital, then first/second-level admin seats, then other towns; mountains etc. last. */
    private static int featureRank(String code) {
        if (code == null) return 9;
        switch (code) {
            case "PPLC": return 0;
            case "PPLA": return 1;
            case "PPLA2": return 2;
            case "PPLA3": case "PPLA4": return 3;
            default: return code.startsWith("PPL") ? 4 : 9;
        }
    }

    private static double firstDouble(JSONArray array) throws JSONException {
        return array.length() > 0 ? array.getDouble(0) : Double.NaN;
    }

    private static String get(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + status);
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) > 0) {
                    out.write(buffer, 0, n);
                }
                return out.toString(StandardCharsets.UTF_8.name());
            }
        } finally {
            connection.disconnect();
        }
    }
}
