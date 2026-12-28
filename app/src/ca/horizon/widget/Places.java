package ca.horizon.widget;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Finds places by the start of their name, through Open-Meteo's search of GeoNames. */
final class Places {
    static String server = "https://geocoding-api.open-meteo.com"; // tests put their own here
    static final int SHOWN = 6;

    static final class Place {
        final String name, region, country, code, zone;
        final double lat, lon;

        Place(JSONObject o) throws JSONException {
            name = o.getString("name");
            region = o.optString("admin1"); // the search leaves out what is empty
            country = o.optString("country");
            code = o.optString("country_code");
            zone = o.optString("timezone");
            lat = o.getDouble("latitude");
            lon = o.getDouble("longitude");
        }

        /** Region and country, as far as they add something. */
        String where() {
            String r = region.equals(name) ? "" : region;
            return r.isEmpty() ? country : country.isEmpty() ? r : r + ", " + country;
        }

        String full() { return where().isEmpty() ? name : name + ", " + where(); }

        boolean in(String part) {
            for (String s : new String[] {region, country, code}) if (s.toLowerCase(Locale.ROOT).startsWith(part)) return true;
            return false;
        }
    }

    /** Off the main thread. The search only takes whole words after a comma, so half-typed ones are matched here. */
    static List<Place> find(String typed, String language) throws IOException, JSONException {
        List<Place> found = parse(get(address(typed, 20, language)));
        if (typed.toLowerCase(Locale.ROOT).startsWith("st ")) found.addAll(0, parse(get(address("St. " + typed.substring(3), 20, language)))); // St Louis is listed as St. Louis
        int comma = typed.indexOf(',');
        if (found.isEmpty() && comma > 0) {
            String part = typed.substring(comma + 1).trim().toLowerCase(Locale.ROOT);
            for (Place p : parse(get(address(typed.substring(0, comma), 100, language)))) if (p.in(part)) found.add(p);
        }
        List<Place> all = new ArrayList<Place>();
        List<String> names = new ArrayList<String>();
        for (Place p : found) if (all.size() < SHOWN && !names.contains(p.full())) { // a city and its district can share a name
            names.add(p.full());
            all.add(p);
        }
        return all;
    }

    static String address(String name, int count, String language) throws IOException {
        return server + "/v1/search?name=" + URLEncoder.encode(name.trim(), "UTF-8") + "&count=" + count + "&language=" + language + "&format=json";
    }

    static List<Place> parse(String json) throws JSONException {
        List<Place> all = new ArrayList<Place>();
        JSONArray results = new JSONObject(json).optJSONArray("results"); // missing when nothing matches
        for (int i = 0; results != null && i < results.length(); i++) all.add(new Place(results.getJSONObject(i)));
        return all;
    }

    static String get(String address) throws IOException {
        HttpURLConnection http = (HttpURLConnection) new URL(address).openConnection();
        try {
            http.setConnectTimeout(15000);
            http.setReadTimeout(15000);
            if (http.getResponseCode() != 200) throw new IOException("HTTP " + http.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] part = new byte[4096];
            InputStream in = http.getInputStream();
            for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
            return out.toString("UTF-8");
        } finally {
            http.disconnect();
        }
    }
}
