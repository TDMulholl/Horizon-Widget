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

    @Test public void pictures() throws Exception {
        new File("/tmp/out").mkdirs();
        Object[][] all = {
            {"few_1010", at(12, 28, 10, 10), wx(1, 25, 8, 270)}, {"partly_1430", at(12, 28, 14, 30), wx(2, 55, 12, 270)}, {"broken_0930", at(12, 28, 9, 30), wx(2, 78, 12, 270)}, {"overcast_1330", at(12, 28, 13, 30), wx(3, 100, 10, 270)},
            {"rain_1100", at(6, 21, 11, 0), wx(63, 95, 20, 90)}, {"thunder_1730", at(6, 21, 17, 30), wx(95, 90, 25, 250)}, {"snowwind_1500", at(12, 28, 15, 0), wx(75, 100, 42, 300)}, {"fog_0900", at(12, 28, 9, 0), wx(45, 60, 4, 0)},
            {"dawn_0820", at(12, 28, 8, 20), wx(1, 20, 8, 270)}, {"noon_1202", at(12, 28, 12, 2), wx(0, 5, 8, 270)}, {"dusk_1625", at(12, 28, 16, 25), wx(1, 20, 8, 270)}, {"night_2200", at(12, 24, 22, 0), wx(0, 5, 8, 270)}, {"moon_0628", at(12, 28, 6, 28), wx(2, 60, 8, 270)},
            {"four_1605", at(12, 28, 16, 5), wx(1, 20, 8, 270)}, {"wormhole_1805", at(12, 28, 18, 5), wx(0, 0, 8, 270)}, {"bilbo_2100", at(9, 22, 21, 0), wx(0, 5, 8, 270)}, {"doom_0325", at(3, 25, 20, 30), wx(0, 5, 8, 270)}};
        for (Object[] a : all) {
            save((String) a[0], (Long) a[1], (Weather) a[2], false, 420, 245, true);
            save((String) a[0], (Long) a[1], (Weather) a[2], true, 760, 108, true);
        }
        long t = at(12, 28, 14, 30);
        save("noeggs", t, wx(2, 55, 12, 270), false, 420, 245, false);
        save("noeggs", t, wx(2, 55, 12, 270), true, 760, 108, false);
        save("short", t, wx(2, 55, 12, 270), false, 330, 80, true);
        save("tall", t, wx(2, 55, 12, 270), true, 700, 260, true);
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
