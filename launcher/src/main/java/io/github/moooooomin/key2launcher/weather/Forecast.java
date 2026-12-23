package io.github.moooooomin.key2launcher.weather;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The next hours and days from Open-Meteo, for the page behind the clock. Pure Java apart from org.json. */
public final class Forecast {

    public static final class Hour {
        /** Epoch ms of the hour, and its hour of the day at the place. */
        public final long at;
        public final int hourOfDay, code, probability;
        public final double temp;
        public final boolean day;

        Hour(long at, int hourOfDay, int code, int probability, double temp, boolean day) {
            this.at = at;
            this.hourOfDay = hourOfDay;
            this.code = code;
            this.probability = probability;
            this.temp = temp;
            this.day = day;
        }
    }

    public static final class Day {
        public final java.time.LocalDate date;
        public final int code, probability;
        public final double min, max;

        Day(java.time.LocalDate date, int code, int probability, double min, double max) {
            this.date = date;
            this.code = code;
            this.probability = probability;
            this.min = min;
            this.max = max;
        }
    }

    public final java.util.List<Hour> hours = new java.util.ArrayList<>();
    public final java.util.List<Day> days = new java.util.ArrayList<>();

    private Forecast() {
    }

    /** Reads the service's answer; hours or days that can't be read are left out. */
    public static Forecast parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        int offset = root.optInt("utc_offset_seconds", 0);
        Forecast f = new Forecast();
        JSONObject h = root.getJSONObject("hourly");
        JSONArray time = h.getJSONArray("time");
        for (int i = 0; i < time.length(); i++) {
            long at = WeatherClient.localTime(time, i, offset);
            double temp = h.getJSONArray("temperature_2m").optDouble(i, Double.NaN);
            if (at <= 0 || Double.isNaN(temp)) continue;
            f.hours.add(new Hour(at, java.time.LocalDateTime.parse(time.getString(i)).getHour(),
                    h.getJSONArray("weather_code").optInt(i, 3), chance(h, "precipitation_probability", i), temp,
                    h.getJSONArray("is_day").optInt(i, 1) == 1));
        }
        JSONObject d = root.getJSONObject("daily");
        JSONArray date = d.getJSONArray("time");
        for (int i = 0; i < date.length(); i++) {
            double min = d.getJSONArray("temperature_2m_min").optDouble(i, Double.NaN);
            double max = d.getJSONArray("temperature_2m_max").optDouble(i, Double.NaN);
            if (Double.isNaN(min) || Double.isNaN(max)) continue;
            try {
                f.days.add(new Day(java.time.LocalDate.parse(date.getString(i)), d.getJSONArray("weather_code").optInt(i, 3),
                        chance(d, "precipitation_probability_max", i), min, max));
            } catch (java.time.DateTimeException ignored) {
                // a date it can't read: leave the day out
            }
        }
        return f;
    }

    private static int chance(JSONObject o, String key, int i) {
        JSONArray a = o.optJSONArray(key);
        return a == null ? -1 : a.optInt(i, -1);
    }

    /** The hours still to come (the current one included), at most {@code max}. */
    public java.util.List<Hour> hoursFrom(long now, int max) {
        java.util.List<Hour> out = new java.util.ArrayList<>();
        for (Hour h : hours) if (h.at + 3600_000L > now && out.size() < max) out.add(h);
        return out;
    }
}
