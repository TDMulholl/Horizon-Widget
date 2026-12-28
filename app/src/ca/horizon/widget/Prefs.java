package ca.horizon.widget;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static SharedPreferences of(Context c) { return c.getSharedPreferences("horizon", Context.MODE_PRIVATE); }
    // London until the phone's own location is used.
    static double lat(SharedPreferences p) { return p.getFloat("lat", 51.51f); }
    static double lon(SharedPreferences p) { return p.getFloat("lon", -0.13f); }
    /** The Fold's cover screen is 344 to 480 dp wide, the inner one 690 or more, by display size setting. */
    static boolean isInner(float widthDp) { return widthDp > 500; }

    static int theme(SharedPreferences p, boolean inner) { return p.getInt(inner ? "themeInner" : "themeCover", 0); }

    /** Whether the wallpaper behind the widget is bright, so lines and text go dark. The cover starts as bright; the inner screen follows Android's guess until set. */
    static boolean bright(Context c, boolean inner) {
        SharedPreferences p = of(c);
        String key = inner ? "brightInner" : "brightCover";
        return p.contains(key) || !inner ? p.getBoolean(key, true) : HorizonWidget.brightWallpaper(c);
    }

    static boolean eggs(SharedPreferences p) { return p.getBoolean("eggs", true); }
    static boolean labels(SharedPreferences p) { return p.getBoolean("labels", false); }
}
