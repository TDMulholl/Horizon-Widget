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
    static void save(final String name, final long t, final Weather w, final boolean inner, final float wd, final float hd, final boolean eggs) {
        for (int th = 0; th < 4; th++) {
            final Scene s = Scene.theme(th);
            s.now = t; s.lat = 51.51; s.lon = -0.13; s.weather = w; s.inner = inner; s.darkInk = !inner; s.eggs = eggs; s.zone = ZONE;
            s.riseText = "7:51 AM"; s.setText = "4:46 PM"; s.tempText = inner ? "3\u00B0C  SD " + Eggs.stardate(t, ZONE) : "3\u00B0C";
            final String file = "/tmp/out/" + th + (inner ? "I_" : "C_") + name + ".png";
            Bitmap b = HorizonWidget.picture(s, wd, hd, 1.9f);
            try (OutputStream o = new FileOutputStream(file)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } catch (IOException e) { throw new RuntimeException(e); }
        }
    }

    @Test public void coverScreen() throws Exception {
        new File("/tmp/out").mkdirs();
        // one picture for each Easter egg at an hour that shows it
        Object[][] cover = {{"walkers4", at(12, 28, 4, 40), 25}, {"walkers9", at(12, 28, 9, 30), 25}, {"walkers3", at(12, 28, 16, 0), 50}, {"mordor", at(12, 28, 13, 30), 45}, {"mordor_night", at(12, 28, 22, 30), 20}, {"hole", at(12, 28, 19, 30), 20},
            {"eagles", at(12, 28, 10, 30), 25}, {"rider", at(12, 28, 8, 20), 20}, {"ring", at(12, 28, 12, 2), 0}, {"beacons", at(12, 28, 16, 25), 20}, {"evenstar", at(12, 28, 18, 30), 5}, {"fireworks", at(9, 22, 21, 0), 5}, {"doom", at(3, 25, 20, 30), 5}, {"plain", at(12, 28, 14, 30), 55}};
        for (Object[] a : cover) save((String) a[0], (Long) a[1], wx(1, (Integer) a[2], 8, 270), false, 420, 245, true);
    }

    @Test public void innerScreen() throws Exception {
        new File("/tmp/out").mkdirs();
        Object[][] inner = {{"station", at(12, 28, 9, 30), 45}, {"wormhole", at(12, 28, 19, 5), 10}, {"galaxy", at(12, 28, 10, 20), 45}, {"galaxy_night", at(12, 28, 17, 40), 5}, {"intrepid", at(12, 28, 14, 10), 25}, {"defiant", at(12, 28, 21, 40), 5}, {"landed", at(12, 28, 12, 40), 25},
            {"insignia", at(12, 28, 20, 30), 5}, {"lights", at(12, 28, 16, 5), 20}, {"warp", at(4, 5, 13, 30), 20}, {"plain", at(12, 28, 13, 30), 55}};
        for (Object[] a : inner) save((String) a[0], (Long) a[1], wx(1, (Integer) a[2], 8, 270), true, 760, 108, true);
    }

    @Test public void forecast() throws Exception {
        new File("/tmp/out").mkdirs();
        for (int k = 0; k < 2; k++) {
            save("storm", at(6, 21, 17, 30), wx(95, 90, 25, 250), k == 1, k == 1 ? 760 : 420, k == 1 ? 108 : 245, true);
            save("later", at(12, 28, 10, 10), later(at(12, 28, 10, 0)), k == 1, k == 1 ? 760 : 420, k == 1 ? 108 : 245, true);
            save("raining", at(6, 21, 11, 0), later(at(6, 21, 11, 0)), k == 1, k == 1 ? 760 : 420, k == 1 ? 108 : 245, true);
            save("night_later", at(12, 26, 22, 0), later(at(12, 26, 22, 0)), k == 1, k == 1 ? 760 : 420, k == 1 ? 108 : 245, true);
        }
        save("short", at(12, 28, 9, 30), later(at(12, 28, 9, 0)), false, 330, 80, true);
        save("tall", at(12, 28, 9, 30), later(at(12, 28, 9, 0)), true, 700, 260, true);
    }

    @Test public void wholeDay() throws Exception {
        new File("/tmp/out").mkdirs();
        for (int m = 0; m < 24 * 4; m++) for (int k = 0; k < 2; k++) { // every quarter hour of a day, on both screens, in a clear and a wet sky
            save("x" + k, at(12, 28, 0, 0) + m * 900000L, m % 2 == 0 ? wx(0, 5, 8, 270) : wx(63, 90, 35, 90), k == 1, 150, 60, true);
        }
    }

    static Weather later(long from) {
        Weather w = wx(from % 7 == 1 ? 63 : 2, 50, 12, 270);
        w.hours = new long[12]; w.codes = new int[] {2, 2, 2, 61, 63, 63, 71, 73, 95, 95, 3, 61}; w.chances = new int[12];
        for (int i = 0; i < 12; i++) { w.hours[i] = from + i * 3600000L; w.chances[i] = i == 11 ? 10 : 70; }
        return w;
    }

    /** The real provider: one correct view per size, for both screens, weather parsed from a stored reply. */
    @Test public void provider() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        String json = "{\"current\":{\"time\":\"2026-12-28T10:00\",\"interval\":900,\"temperature_2m\":-3.4,\"weather_code\":73,\"cloud_cover\":100,\"wind_speed_10m\":33.1,\"wind_direction_10m\":290,\"wind_gusts_10m\":51.0},\"hourly\":{\"time\":[" + (System.currentTimeMillis() / 1000 + 7300) + "],\"weather_code\":[73],\"precipitation_probability\":[null]}}";
        Prefs.of(c).edit().putString("weather", json).putLong("weatherTime", System.currentTimeMillis()).putBoolean("labels", true).commit();
        Bundle o = new Bundle();
        o.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, new ArrayList<SizeF>(Arrays.asList(new SizeF(330, 120), new SizeF(660, 150))));
        for (Bundle b : new Bundle[] {o, new Bundle()}) {
            RemoteViews v = HorizonWidget.views(c, b);
            ImageView i = (ImageView) v.apply(c, new FrameLayout(c));
            assertNotNull(i.getDrawable());
            assertTrue(i.getContentDescription().toString(), i.getContentDescription().toString().contains("Snow, windy, -3\u00B0C. Snow expected around "));
            assertTrue(i.hasOnClickListeners());
        }
        assertEquals("https://api.open-meteo.com/v1/forecast?latitude=51.51&longitude=-0.13&current=temperature_2m,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m&hourly=weather_code,precipitation_probability&forecast_hours=24&timeformat=unixtime", Weather.address(51.514321, -0.13));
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
