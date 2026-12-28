package ca.horizon.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.format.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Every setting. What each screen has for itself is stored under a name that ends in Cover or Inner. */
final class Prefs {
    static SharedPreferences of(Context c) { return c.getSharedPreferences("horizon", Context.MODE_PRIVATE); }
    static String key(String name, boolean inner) { return name + (inner ? "Inner" : "Cover"); }

    // London until the phone's own location is used.
    static double lat(SharedPreferences p) { return p.getFloat("lat", 51.51f); }
    static double lon(SharedPreferences p) { return p.getFloat("lon", -0.13f); }
    /** The name of the place that was typed in, or null while the phone's location counts. */
    static String place(SharedPreferences p) { return p.getString("place", null); }
    /** The time zone of the place. Times on the widget are the ones on the clocks there. */
    static TimeZone zone(SharedPreferences p) {
        String id = p.getString("zone", "");
        return id.isEmpty() ? TimeZone.getDefault() : TimeZone.getTimeZone(id);
    }

    /** Moves the app to a place; without a name it is where the phone is. Weather from far away no longer counts. */
    static void move(SharedPreferences p, double lat, double lon, String name, String zone) {
        SharedPreferences.Editor e = p.edit().putFloat("lat", (float) lat).putFloat("lon", (float) lon).putBoolean("located", name == null);
        if (name == null) e.remove("place").remove("zone"); else e.putString("place", name).putString("zone", zone);
        if (Math.abs(lat - lat(p)) + Math.abs(lon - lon(p)) > 0.3) e.remove("weather").remove("weatherTime");
        e.apply();
    }

    /** The Fold's cover screen is 344 to 480 dp wide, the inner one 690 or more, by display size setting. */
    static boolean isInner(float widthDp) { return widthDp > 500; }

    static int theme(SharedPreferences p, boolean inner) { return p.getInt(key("theme", inner), 0); }

    /** Whether the wallpaper behind the widget is bright, so lines and text go dark. The cover starts as bright; the inner screen follows Android's guess until set. */
    static boolean bright(Context c, boolean inner) {
        SharedPreferences p = of(c);
        String key = key("bright", inner);
        return p.contains(key) || !inner ? p.getBoolean(key, true) : HorizonWidget.brightWallpaper(c);
    }

    // Labels. Up to version 1.3 one switch, "labels", covered them all.
    static boolean temperature(SharedPreferences p, boolean inner) { return p.getBoolean(key("temperature", inner), p.getBoolean("labels", false)); }
    static boolean times(SharedPreferences p, boolean inner) { return p.getBoolean(key("times", inner), p.getBoolean("labels", false)); }
    static boolean stardate(SharedPreferences p, boolean inner) { return p.getBoolean(key("stardate", inner), inner && p.getBoolean("labels", false) && p.getBoolean("eggs", true)); }

    // Look, in percent where it is a number
    static boolean arc(SharedPreferences p, boolean inner) { return p.getBoolean(key("arc", inner), true); }
    /** How solid the arc is. 70 is the look it was drawn with, 100 is as solid as it gets. */
    static final int ARC = 70;
    static int arcClear(SharedPreferences p, boolean inner) { return p.getInt(key("arcClear", inner), ARC); }
    static int clouds(SharedPreferences p, boolean inner) { return p.getInt(key("clouds", inner), 100); }
    static int lines(SharedPreferences p, boolean inner) { return p.getInt(key("lines", inner), 100); }
    static boolean forecast(SharedPreferences p, boolean inner) { return p.getBoolean(key("forecast", inner), true); }
    static int chance(SharedPreferences p, boolean inner) { return p.getInt(key("chance", inner), 30); }

    // Easter eggs
    static final int[] CYCLES = {15, 30, 60, 180, 360, 1440}; // minutes
    static final int[] OFTEN = {25, 60, 85, 100}; // percent of the turns that show something
    static boolean eggs(SharedPreferences p, boolean inner) { return p.getBoolean(key("eggs", inner), p.getBoolean("eggs", true)); }
    static boolean egg(SharedPreferences p, int id) { return p.getBoolean("egg" + id, true); }
    static int eggCount(SharedPreferences p, boolean inner) { return p.getInt(key("eggCount", inner), 1); }
    static int eggCycle(SharedPreferences p, boolean inner) { return p.getInt(key("eggCycle", inner), 60); }
    static int eggOften(SharedPreferences p, boolean inner) { return p.getInt(key("eggOften", inner), 60); }
    static boolean eggShuffle(SharedPreferences p, boolean inner) { return p.getBoolean(key("eggShuffle", inner), false); }
    static int eggSize(SharedPreferences p, boolean inner) { return p.getInt(key("eggSize", inner), 100); }
    static int eggClear(SharedPreferences p, boolean inner) { return p.getInt(key("eggClear", inner), 75); }

    /** What a double tap brought up on this screen, for as long as one Easter egg stays. */
    static int[] called(SharedPreferences p, boolean inner, long now) {
        long since = now - p.getLong(key("eggCalledAt", inner), 0);
        List<Integer> ids = since < 0 || since >= eggCycle(p, inner) * 60000L ? new ArrayList<Integer>() : list(p, "eggCalled", inner);
        int[] all = new int[ids.size()];
        for (int i = 0; i < all.length; i++) all[i] = ids.get(i);
        return all;
    }

    static List<Integer> list(SharedPreferences p, String name, boolean inner) {
        List<Integer> all = new ArrayList<Integer>();
        for (String id : p.getString(key(name, inner), "").split(",")) if (!id.isEmpty()) all.add(Integer.valueOf(id));
        return all;
    }

    static String join(List<Integer> ids) {
        StringBuilder b = new StringBuilder();
        for (int id : ids) b.append(b.length() == 0 ? "" : ",").append(id);
        return b.toString();
    }

    static String join(int[] ids) {
        List<Integer> all = new ArrayList<Integer>();
        for (int id : ids) all.add(id);
        return join(all);
    }

    // Units
    static boolean fahrenheit(SharedPreferences p) { return p.getBoolean("fahrenheit", false); }
    static String degrees(SharedPreferences p, double celsius) {
        boolean f = fahrenheit(p);
        return Math.round(f ? celsius * 9 / 5 + 32 : celsius) + (f ? "\u00B0F" : "\u00B0C");
    }

    /** The hour as the person wants it: 0 follows the phone. */
    static String clock(Context c, long time) {
        int hours = of(c).getInt("hours", 0);
        java.text.DateFormat f = hours == 0 ? DateFormat.getTimeFormat(c) : new SimpleDateFormat(hours == 24 ? "HH:mm" : "h:mm a", Locale.US);
        f.setTimeZone(zone(of(c)));
        return f.format(new Date(time));
    }

    // What a tap on the widget does. TAP_APP opens the app stored under "tapPackage".
    static final int TAP_HORIZON = 0, TAP_WEATHER = 1, TAP_APP = 2, TAP_REFRESH = 3, TAP_NOTHING = 4;
    static int tap(SharedPreferences p) { return p.getInt("tap", TAP_HORIZON); }
    /** Whether two quick taps on the widget bring up the next Easter egg. */
    static boolean twice(SharedPreferences p) { return p.getBoolean("twice", true); }
}
