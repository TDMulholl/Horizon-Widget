package ca.horizon.widget;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static SharedPreferences of(Context c) { return c.getSharedPreferences("horizon", Context.MODE_PRIVATE); }
    // London until the phone's own location is used.
    static double lat(SharedPreferences p) { return p.getFloat("lat", 51.51f); }
    static double lon(SharedPreferences p) { return p.getFloat("lon", -0.13f); }
    static boolean labels(SharedPreferences p) { return p.getBoolean("labels", false); }
}
