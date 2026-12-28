package ca.horizon.widget;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Current conditions from Open-Meteo. Codes are WMO weather codes. */
final class Weather {
    static final long FRESH = 30 * 60000L, USABLE = 4 * 3600000L;

    int code;
    double cloud, wind, gust, windFrom, temp;
    long time;
    long[] hours = {}; // the end of each forecast hour
    int[] codes = {}, chances = {};

    static final int NOTHING = 0, RAIN = 1, SNOW = 2, STORM = 3;

    /** What is expected to fall in the forecast hour i, or nothing if its chance is under the given percentage. */
    int falling(int i, int chance) {
        int k = codes[i];
        if (chances[i] < chance) return NOTHING;
        return k >= 95 ? STORM : k >= 71 && k <= 77 || k == 85 || k == 86 ? SNOW : k >= 51 ? RAIN : NOTHING;
    }

    boolean fog() { return code == 45 || code == 48; }
    boolean thunder() { return code >= 95; }
    boolean freezing() { return code == 56 || code == 57 || code == 66 || code == 67; }
    boolean snow() { return code >= 71 && code <= 77 || code == 85 || code == 86; }
    boolean rain() { return code >= 51 && code <= 67 || code >= 80 && code <= 82 || thunder(); }
    boolean windy() { return wind >= 30 || gust >= 50; }

    /** 1 light, 2 moderate, 3 heavy. */
    int strength() {
        switch (code) {
            case 55: case 63: case 66: case 73: case 81: case 95: case 96: return 2;
            case 65: case 67: case 75: case 82: case 86: case 97: case 99: return 3;
            default: return 1;
        }
    }

    String words() {
        String s = thunder() ? "Thunderstorm" : freezing() ? "Freezing rain" : snow() ? "Snow" : code >= 51 && code <= 55 ? "Drizzle"
                : rain() ? "Rain" : fog() ? "Fog" : cloud > 85 ? "Overcast" : cloud > 25 ? "Partly cloudy" : "Clear";
        return windy() ? s + ", windy" : s;
    }

    static Weather parse(String json, long now) throws JSONException {
        JSONObject c = new JSONObject(json).getJSONObject("current");
        Weather w = new Weather();
        w.code = c.getInt("weather_code");
        w.cloud = c.getDouble("cloud_cover");
        w.wind = c.getDouble("wind_speed_10m");
        w.gust = c.getDouble("wind_gusts_10m");
        w.windFrom = c.getDouble("wind_direction_10m");
        w.temp = c.getDouble("temperature_2m");
        w.time = now;
        JSONObject h = new JSONObject(json).optJSONObject("hourly"); // missing in what version 1.2 saved
        if (h == null) return w;
        JSONArray at = h.getJSONArray("time"), codes = h.getJSONArray("weather_code"), chances = h.getJSONArray("precipitation_probability");
        w.hours = new long[at.length()];
        w.codes = new int[at.length()];
        w.chances = new int[at.length()];
        for (int i = 0; i < w.hours.length; i++) {
            w.hours[i] = at.getLong(i) * 1000;
            w.codes[i] = codes.optInt(i, 0);
            w.chances[i] = chances.optInt(i, 100); // not every model gives a chance: then the code decides
        }
        return w;
    }

    static String address(double lat, double lon) {
        // Two decimals is about 1 km: enough for weather, and no exact position leaves the phone.
        return String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f"
                + "&current=temperature_2m,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m"
                + "&hourly=weather_code,precipitation_probability&forecast_hours=24&timeformat=unixtime", lat, lon);
    }

    /** Fetches and saves. Call off the main thread. */
    static void refresh(Context context) throws IOException, JSONException {
        SharedPreferences prefs = Prefs.of(context);
        HttpURLConnection http = (HttpURLConnection) new URL(address(Prefs.lat(prefs), Prefs.lon(prefs))).openConnection();
        try {
            http.setConnectTimeout(15000);
            http.setReadTimeout(15000);
            if (http.getResponseCode() != 200) throw new IOException("HTTP " + http.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] part = new byte[4096];
            InputStream in = http.getInputStream();
            for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
            String json = out.toString("UTF-8");
            long now = System.currentTimeMillis();
            parse(json, now);
            prefs.edit().putString("weather", json).putLong("weatherTime", now).apply();
        } finally {
            http.disconnect();
        }
    }

    /** The last saved conditions, or null if there are none recent enough to show. */
    static Weather saved(Context context, long now) {
        SharedPreferences prefs = Prefs.of(context);
        long time = prefs.getLong("weatherTime", 0);
        if (now - time > USABLE) return null;
        try {
            return parse(prefs.getString("weather", ""), time);
        } catch (JSONException e) {
            return null;
        }
    }
}
