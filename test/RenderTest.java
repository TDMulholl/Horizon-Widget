package ca.horizon.widget;

import static org.junit.Assert.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36, qualifiers = "w344dp-h850dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RenderTest {
    static final TimeZone ZONE = TimeZone.getTimeZone("Europe/London");
    static long at(int mo, int d, int h, int mi) { Calendar c = Calendar.getInstance(ZONE); c.clear(); c.set(2026, mo - 1, d, h, mi); return c.getTimeInMillis(); }
    static Weather wx(int code, double cloud, double wind, double from) { Weather w = new Weather(); w.code = code; w.cloud = cloud; w.wind = wind; w.gust = wind * 1.4; w.windFrom = from; w.temp = 3; return w; }
    static void save(String name, long t, Weather w, float wd, float hd, boolean labels) throws Exception {
        for (int th = 0; th < 4; th++) for (int k = 0; k < 2; k++) { Scene s = Scene.theme(th); s.now = t; s.lat = 51.51; s.lon = -0.13; s.weather = w; s.darkInk = k == 1;
        if (labels) { s.riseText = "7:51 AM"; s.setText = "4:46 PM"; s.tempText = "3\u00B0C"; }
        Bitmap b = HorizonWidget.picture(s, wd, hd, 2f);
        try (OutputStream o = new FileOutputStream("/tmp/out/" + th + (k == 1 ? "L_" : "D_") + name + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } }
    }

    @Test public void pictures() throws Exception {
        new File("/tmp/out").mkdirs();
        long noon = at(12, 28, 12, 20), morning = at(12, 28, 9, 30), dusk = at(12, 28, 16, 25), after = at(12, 28, 17, 10), night = at(12, 24, 22, 0), june = at(6, 21, 13, 17), juneAm = at(6, 21, 9, 0);
        Object[][] all = {
            {"clear_noon_winter", noon, wx(0, 0, 8, 270)}, {"clear_noon_june", june, wx(0, 5, 8, 270)}, {"partly_morning", morning, wx(2, 45, 12, 270)},
            {"overcast", at(12, 28, 14, 0), wx(3, 100, 10, 270)}, {"drizzle", morning, wx(53, 90, 10, 90)}, {"rain", juneAm, wx(63, 95, 20, 90)}, {"heavy_rain_wind", at(6, 21, 16, 0), wx(65, 100, 45, 90)},
            {"thunder", at(6, 21, 17, 30), wx(95, 90, 25, 250)}, {"snow", at(12, 28, 13, 30), wx(73, 90, 15, 300)}, {"heavy_snow_wind", morning, wx(75, 100, 42, 300)}, {"freezing_rain", noon, wx(66, 100, 15, 60)},
            {"fog", morning, wx(45, 60, 4, 0)}, {"wind", at(12, 28, 14, 30), wx(1, 25, 38, 270)}, {"sunset", dusk, wx(2, 30, 8, 270)}, {"dusk", after, wx(0, 10, 8, 270)},
            {"night_moon", night, wx(0, 5, 8, 270)}, {"night_moon_cloud", at(12, 26, 23, 0), wx(2, 55, 8, 270)}, {"night_snow", at(12, 24, 20, 0), wx(71, 80, 8, 270)}, {"night_no_moon", at(12, 9, 21, 0), wx(0, 0, 8, 270)}, {"no_weather", noon, null}};
        for (Object[] a : all) {
            save(a[0] + "_cover", (Long) a[1], (Weather) a[2], 303, 160, false);
            save(a[0] + "_inner", (Long) a[1], (Weather) a[2], 660, 150, false);
        }
        save("size_short", morning, wx(2, 45, 12, 270), 330, 64, false);
        save("size_tall", morning, wx(73, 90, 12, 270), 330, 260, false);
        save("size_big", at(6, 21, 16, 0), wx(2, 50, 12, 270), 660, 320, false);
        save("labels_cover", at(12, 28, 5, 49), wx(2, 45, 12, 270), 303, 160, true);
        save("labels_inner", noon, wx(2, 45, 12, 270), 660, 150, true);
    }

    /** The real provider: one correct view per size, for both screens, weather parsed from a stored reply. */
    @Test public void provider() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        String json = "{\"current\":{\"time\":\"2026-12-28T10:00\",\"interval\":900,\"temperature_2m\":-3.4,\"weather_code\":73,\"cloud_cover\":100,\"wind_speed_10m\":33.1,\"wind_direction_10m\":290,\"wind_gusts_10m\":51.0}}";
        Prefs.of(c).edit().putString("weather", json).putLong("weatherTime", System.currentTimeMillis()).putBoolean("labels", true).commit();
        Bundle o = new Bundle();
        o.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, new ArrayList<SizeF>(Arrays.asList(new SizeF(330, 120), new SizeF(660, 150))));
        for (Bundle b : new Bundle[] {o, new Bundle()}) {
            RemoteViews v = HorizonWidget.views(c, b);
            ImageView i = (ImageView) v.apply(c, new FrameLayout(c));
            assertNotNull(i.getDrawable());
            assertTrue(i.getContentDescription().toString(), i.getContentDescription().toString().endsWith("Snow, windy, -3\u00B0C"));
            assertTrue(i.hasOnClickListeners());
        }
        assertEquals("https://api.open-meteo.com/v1/forecast?latitude=51.51&longitude=-0.13&current=temperature_2m,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m", Weather.address(51.514321, -0.13));
        assertNull(Weather.saved(c, System.currentTimeMillis() + 5 * 3600000L));
    }

    @Test public void placedWidgetAndSetup() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int id = org.robolectric.Shadows.shadowOf(m).createWidget(HorizonWidget.class, R.layout.widget);
        HorizonWidget.refresh(c);
        assertNotNull(((ImageView) org.robolectric.Shadows.shadowOf(m).getViewFor(id)).getDrawable());
        for (int t = 0; t < 4; t++) {
            Prefs.of(c).edit().putInt("themeCover", t).putInt("themeInner", 3 - t).putBoolean("labels", t % 2 == 0).commit();
            HorizonWidget.refresh(c);
        }
        assertTrue(Prefs.bright(c, false));
        assertEquals(1, c.getSystemService(android.app.job.JobScheduler.class).getAllPendingJobs().size());
        assertEquals(1, org.robolectric.Shadows.shadowOf(c.getSystemService(android.app.AlarmManager.class)).getScheduledAlarms().size());
        SetupActivity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1700, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 720, 1700);
        Bitmap b = Bitmap.createBitmap(720, 1700, Bitmap.Config.ARGB_8888);
        v.draw(new android.graphics.Canvas(b));
        try (OutputStream o = new FileOutputStream("/tmp/out/setup.png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
