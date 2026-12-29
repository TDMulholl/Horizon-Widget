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
        for (int th = 0; th < Scene.THEMES.length; th++) {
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

    @Test public void placedWidget() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int id = org.robolectric.Shadows.shadowOf(m).createWidget(HorizonWidget.class, R.layout.widget);
        HorizonWidget.refresh(c);
        assertNotNull(((ImageView) org.robolectric.Shadows.shadowOf(m).getViewFor(id)).getDrawable());
        for (int t = 0; t < 6; t++) {
            Prefs.of(c).edit().putInt("themeCover", t).putInt("themeInner", 5 - t).putBoolean("labels", t % 2 == 0).commit();
            HorizonWidget.refresh(c);
        }
        assertTrue(Prefs.bright(c, false));
        assertEquals(1, c.getSystemService(android.app.job.JobScheduler.class).getAllPendingJobs().size());
        assertEquals(1, org.robolectric.Shadows.shadowOf(c.getSystemService(android.app.AlarmManager.class)).getScheduledAlarms().size());
    }

    static void press(View v) { assertNotNull(v); assertTrue(v.performClick() || v instanceof Toggle); }

    static <T extends View> T find(View in, Class<T> type, String starts) {
        CharSequence d = in.getContentDescription(), t = in instanceof TextView ? ((TextView) in).getText() : null;
        if (type.isInstance(in) && (d != null && d.toString().startsWith(starts) || t != null && t.toString().startsWith(starts))) return type.cast(in);
        if (in instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) in).getChildCount(); i++) {
            T got = find(((android.view.ViewGroup) in).getChildAt(i), type, starts);
            if (got != null) return got;
        }
        return null;
    }

    static void settle() throws Exception {
        for (int i = 0; i < 3; i++) {
            Preview.WORK.submit(new Runnable() { public void run() { } }).get();
            org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }

    static void shoot(SetupActivity a, String name) throws Exception {
        View v = a.getWindow().getDecorView();
        for (int k = 0; k < 2; k++) {
            android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
            v.measure(View.MeasureSpec.makeMeasureSpec(m.widthPixels, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(m.heightPixels, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, m.widthPixels, m.heightPixels);
            settle();
        }
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new android.graphics.Canvas(b));
        new File("/tmp/out").mkdirs();
        try (OutputStream o = new FileOutputStream("/tmp/out/app_" + name + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }

    static void walk(String name, boolean scrolled) throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Prefs.of(c).edit().putBoolean("labels", true).putInt("themeInner", 1).putBoolean("brightInner", false).commit();
        SetupActivity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        for (int i = 0; i < 5; i++) {
            a.pager.go(i, false);
            shoot(a, name + i);
            if (!scrolled) continue;
            View scroll = a.pager.getChildAt(i).findViewWithTag("scroll");
            for (int k = 1; k < 4 && scroll.canScrollVertically(1); k++) {
                scroll.scrollBy(0, 1000);
                shoot(a, name + i + "_" + k);
            }
        }
    }

    @Test @Config(qualifiers = "w420dp-h1000dp-xhdpi") public void appLight() throws Exception { walk("light", true); }
    @Test @Config(qualifiers = "w344dp-h840dp-night-xhdpi") public void appDark() throws Exception { walk("dark", false); }
    @Test @Config(qualifiers = "w840dp-h960dp-night-xhdpi") public void appInner() throws Exception { walk("inner", false); }

    static void drag(View v, float x0, float y0, float x1, float y1) {
        long t = android.os.SystemClock.uptimeMillis();
        v.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t, 0, x0, y0, 0));
        for (int i = 1; i <= 10; i++) v.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + i * 16, 2, x0 + (x1 - x0) * i / 10, y0 + (y1 - y0) * i / 10, 0));
        v.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + 176, 1, x1, y1, 0));
    }

    /** Swipes turn pages, a slider keeps its own drags, and what is set reaches the widget. */
    @Test @Config(qualifiers = "w420dp-h1000dp-xhdpi") public void appWorks() throws Exception {
        SharedPreferences p = Prefs.of(RuntimeEnvironment.getApplication());
        SetupActivity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        shoot(a, "works");
        assertEquals(0, a.pager.page());
        drag(a.pager, 700, 1400, 200, 1420); settle(); shoot(a, "works");
        assertEquals(1, a.pager.page());
        drag(a.pager, 200, 1400, 700, 1420); settle(); shoot(a, "works");
        assertEquals(0, a.pager.page());
        drag(a.pager, 400, 1400, 420, 700); settle();
        assertEquals(0, a.pager.page());
        assertTrue(a.pager.getChildAt(0).findViewWithTag("scroll").getScrollY() > 200);
        Slider day = find(a.pager.getChildAt(0), Slider.class, "Time of day");
        int[] at = new int[2], me = new int[2];
        day.getLocationInWindow(at); a.pager.getLocationInWindow(me);
        float y = at[1] - me[1] + day.getHeight() / 2f;
        drag(a.pager, at[0] + 20, y, at[0] + day.getWidth() * 0.75f, y); settle();
        assertEquals(0, a.pager.page());
        assertEquals(18 * 60, day.value(), 30);

        press(find(a.pager.getChildAt(0), LinearLayout.class, "Pixel art"));
        assertEquals(3, Prefs.theme(p, false));
        press(find(a.pager.getChildAt(1), Toggle.class, "Stardate"));
        assertTrue(Prefs.stardate(p, true));
        View eggs = a.pager.getChildAt(2);
        press(find(eggs, TextView.class, "At the same time, 3"));
        press(find(eggs, TextView.class, "Each stays for, 6 hours"));
        press(find(eggs, TextView.class, "How often there is one, Always"));
        press(find(eggs, Toggle.class, "Mordor"));
        press(find(eggs, View.class, "Try out The Eagles")); shoot(a, "works");
        assertEquals("Trying out: The Eagles", find(eggs, TextView.class, "Trying out").getText().toString());
        Scene s = HorizonWidget.scene(a, System.currentTimeMillis(), false);
        assertEquals(3, s.eggCount); assertEquals(360, s.eggCycle); assertEquals(100, s.eggOften); assertTrue(s.eggsOff.contains(Eggs.MORDOR));
        press(find(a.pager.getChildAt(3), TextView.class, "Temperature, \u00B0F"));
        press(find(a.pager.getChildAt(3), TextView.class, "Clock, 24"));
        assertEquals("23\u00B0F", Prefs.degrees(p, -5));
        assertEquals("16:30", Prefs.clock(a, at(12, 28, 16, 30) + ZONE.getOffset(at(12, 28, 16, 30)) - TimeZone.getDefault().getOffset(at(12, 28, 16, 30))));
        press(find(a.pager.getChildAt(3), TextView.class, "Nothing"));
        assertTrue(org.robolectric.Shadows.shadowOf(HorizonWidget.tap(a, false)).isBroadcast()); // it still counts a double tap
        p.edit().putBoolean("twice", false).commit(); assertNull(HorizonWidget.tap(a, false)); p.edit().putBoolean("twice", true).commit();
        press(find(a.pager.getChildAt(3), TextView.class, "Refresh the weather")); // the first of two is the button
        p.edit().putInt("tap", Prefs.TAP_REFRESH).commit();
        assertTrue(org.robolectric.Shadows.shadowOf(HorizonWidget.tap(a, false)).isBroadcast());
        p.edit().putInt("tap", Prefs.TAP_APP).putString("tapPackage", "gone.app").commit();
        assertTrue(org.robolectric.Shadows.shadowOf(HorizonWidget.tap(a, false)).isActivity());
        assertEquals(a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName, Notes.ALL[0][0]);
        assertNotNull(find(a.pager.getChildAt(4), TextView.class, "Installed"));
    }

    static void gather(View in, Class<?> type, List<View> to) {
        if (type.isInstance(in)) to.add(in);
        if (in instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) in).getChildCount(); i++) gather(((android.view.ViewGroup) in).getChildAt(i), type, to);
    }

    /** A finger on the middle of the view, given to the window as Android does. */
    static void tap(SetupActivity a, View v) throws Exception {
        View scroll = v;
        while (scroll != null && !"scroll".equals(scroll.getTag())) scroll = scroll.getParent() instanceof View ? (View) scroll.getParent() : null;
        int[] me = new int[2], box = new int[2];
        if (scroll != null) {
            v.getLocationInWindow(me); scroll.getLocationInWindow(box);
            scroll.scrollBy(0, me[1] - box[1] - scroll.getHeight() / 2);
        }
        v.getLocationInWindow(me);
        float x = me[0] + v.getWidth() * 0.6f, y = me[1] + v.getHeight() / 2f;
        View window = a.getWindow().getDecorView();
        long t = android.os.SystemClock.uptimeMillis();
        window.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t, 0, x, y, 0));
        org.robolectric.shadows.ShadowLooper.idleMainLooper(120, java.util.concurrent.TimeUnit.MILLISECONDS);
        window.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + 120, 1, x, y, 0));
        org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /** Every switch, on every page, changes at a real touch, is saved, and changes back. Chips, themes, eyes and tabs too. */
    @Test @Config(qualifiers = "w420dp-h1000dp-xhdpi") public void touches() throws Exception {
        SharedPreferences p = Prefs.of(RuntimeEnvironment.getApplication());
        SetupActivity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        int count = 0;
        for (int round = 0; round < 4; round++) { // cover, inner, and the Easter eggs of both
            int page = Math.min(round, 2);
            a.pager.go(page, false); shoot(a, "touch");
            if (round == 3) { tap(a, find(a.pager.getChildAt(2), TextView.class, "Inner: Starfleet")); shoot(a, "touch"); }
            List<View> all = new ArrayList<View>();
            gather(a.pager.getChildAt(page), Toggle.class, all);
            assertTrue(all.size() >= 5);
            for (View v : all) for (int k = 0; k < 2; k++) {
                boolean was = ((Toggle) v).isChecked();
                Map<String, ?> before = new HashMap<String, Object>(p.getAll());
                tap(a, v);
                assertEquals(((Toggle) v).getText().toString(), !was, ((Toggle) v).isChecked());
                assertNotEquals(((Toggle) v).getText().toString(), before, p.getAll());
                count++;
            }
        }
        System.out.println(count + " taps on switches");
        View eggs = a.pager.getChildAt(2);
        tap(a, find(eggs, TextView.class, "At the same time, 2")); assertEquals(2, Prefs.eggCount(p, true));
        tap(a, find(eggs, View.class, "Try out Borg cube")); shoot(a, "touch"); assertNotNull(find(eggs, TextView.class, "Trying out: Borg cube"));
        tap(a, find(a.getWindow().getDecorView(), TextView.class, "General")); shoot(a, "touch"); assertEquals(3, a.pager.page());
        tap(a, find(a.pager.getChildAt(3), TextView.class, "Temperature, \u00B0F")); assertTrue(Prefs.fahrenheit(p));
        a.pager.go(0, false); shoot(a, "touch");
        tap(a, find(a.pager.getChildAt(0), LinearLayout.class, "Minimalist")); assertEquals(2, Prefs.theme(p, false));
    }

    /** On every width, nothing that stands on the ground or flies low is behind the Synthwave mountains. */
    @Test public void clearOfMountains() throws Exception {
        for (int in = 0; in < 2; in++) for (int width = in == 1 ? 400 : 300; width <= 900; width += 25) for (Eggs.Kind k : Eggs.KINDS) {
            if (k.inner != (in == 1)) continue;
            Scene s = Scene.theme(1);
            s.now = at(12, 28, 13, 30); s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.inner = k.inner; s.darkInk = !k.inner; s.only = k.id;
            HorizonWidget.picture(s, width, 108, 1);
            float edge = Math.min(width * 0.30f, 150);
            for (float[] b : s.busy) if (b[1] + b[3] > s.base - 10 && b[2] < (width - 2 * edge) / 2 - 5)
                assertTrue(k.name + " at width " + width, b[0] - b[2] >= edge && b[0] + b[2] <= width - edge);
        }
    }

    /** The header over a day. */
    @Test @Config(qualifiers = "w420dp-h200dp-xhdpi") public void header() throws Exception {
        assertEquals("Sunset in 3 h 58 min", Header.next(at(12, 28, 12, 0), 51.51, -0.13));
        assertTrue(Header.next(at(12, 28, 20, 0), 51.51, -0.13).startsWith("Sunrise in 12 h "));
        long[] times = {at(12, 28, 7, 40), at(12, 28, 8, 20), at(12, 28, 12, 0), at(12, 28, 15, 0), at(12, 28, 16, 30), at(12, 28, 17, 10), at(12, 28, 21, 0), at(12, 28, 12, 0), at(6, 21, 13, 0), at(12, 26, 23, 0)};
        Bitmap all = Bitmap.createBitmap(1740, 5 * 300, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(all);
        for (int i = 0; i < times.length; i++) {
            Header h = new Header(new Ui(Robolectric.buildActivity(android.app.Activity.class).get()));
            h.inset(60);
            h.show(times[i], 51.51, -0.13, i == 7 ? wx(73, 100, 33, 270) : i % 3 == 0 ? null : wx(1, 20, 5, 270));
            h.measure(View.MeasureSpec.makeMeasureSpec(840, View.MeasureSpec.EXACTLY), 0);
            h.layout(0, 0, 840, h.getMeasuredHeight());
            c.save(); c.translate(i % 2 * 870, i / 2 * 300); h.draw(c); c.restore();
        }
        new File("/tmp/out").mkdirs();
        try (OutputStream o = new FileOutputStream("/tmp/out/app_header.png")) { all.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }

    static Scene egg(long t, boolean inner, int count, int cycle, int often, boolean shuffle) {
        Scene s = new Scene();
        s.now = t; s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.inner = inner; s.eggs = true; s.eggCount = count; s.eggCycle = cycle; s.eggOften = often; s.eggShuffle = shuffle;
        s.weather = wx(1, 20, 8, 270);
        return s;
    }

    /** Every timing: never too many, none twice, none that is off, about as often as asked, and nothing changes within a turn. */
    @Test public void turnsCover() throws Exception { turns(0); }
    @Test public void turnsInner() throws Exception { turns(1); }

    static void turns(int inner) throws Exception {
        for (int count = 1; count <= 3; count++) for (int cycle : Prefs.CYCLES) for (int often : Prefs.OFTEN) for (int shuffle = 0; shuffle < 2; shuffle++) {
            int shown = 0, turns = 120; Set<Integer> seen = new HashSet<Integer>();
            int off = inner == 1 ? Eggs.STATION : Eggs.MORDOR;
            for (int i = 0; i < turns; i++) {
                Scene s = egg(at(6, 1, 0, 0) + i * cycle * 60000L, inner == 1, count, cycle, often, shuffle == 1);
                s.eggsOff.add(off);
                for (Eggs.Kind k : Eggs.KINDS) if (k.moment) s.eggsOff.add(k.id);
                Bitmap b = Bitmap.createBitmap(40, 16, Bitmap.Config.ARGB_8888);
                s.draw(new android.graphics.Canvas(b), 40, 16, 0.1f);
                Set<Integer> now = new HashSet<Integer>();
                for (int id : s.shown) { assertTrue(now.add(id)); assertNotEquals(off, id); }
                assertTrue(now.size() <= count);
                if (!now.isEmpty()) shown++;
                seen.addAll(now);
            }
            String set = "inner " + inner + " count " + count + " cycle " + cycle + " often " + often + " shuffle " + shuffle + ": " + shown + " of " + turns + ", " + seen;
            if (cycle == 60 && shuffle == 0) System.out.println(set);
            assertTrue(set, Math.abs(shown * 100 / turns - often) <= 6);
            assertTrue(set, seen.size() >= (cycle == 1440 ? 3 : 4)); // day-long turns are sampled at midnight, when one of them is not out
        }
    }

    @Test public void everyEggDraws() throws Exception {
        for (Eggs.Kind k : Eggs.KINDS) for (int th = 0; th < Scene.THEMES.length; th++) { // each one draws something by itself, in every theme
            int[] sums = new int[2];
            for (int with = 0; with < 2; with++) {
                Scene s = Scene.theme(th);
                s.now = at(12, 28, 13, 30); s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.inner = k.inner; s.darkInk = !k.inner; s.only = with == 1 ? k.id : 0;
                Bitmap b = HorizonWidget.picture(s, 420, 160, 2);
                int[] px = new int[b.getWidth() * b.getHeight()];
                b.getPixels(px, 0, b.getWidth(), 0, 0, b.getWidth(), b.getHeight());
                sums[with] = Arrays.hashCode(px);
            }
            assertNotEquals(k.name + " in theme " + th, sums[0], sums[1]);
        }
    }

    /** The Eye at the phone's size, low, and beside clouds; the arc from faint to solid. */
    @Test public void eyeAndArc() throws Exception {
        Bitmap all = Bitmap.createBitmap(4 * 810, 6 * 480, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(all);
        for (int th = 0; th < Scene.THEMES.length; th++) for (int k = 0; k < 4; k++) {
            Scene s = Scene.theme(th);
            s.now = k == 2 ? at(6, 21, 13, 2) : at(12, 28, 12, 2); s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.darkInk = k != 1; s.eggs = true;
            if (k == 2) s.weather = wx(3, 95, 10, 270);
            if (k == 3) s.weather = wx(2, 50, 10, 270);
            Bitmap b = HorizonWidget.picture(s, 420, k == 3 ? 120 : 245, 1.9f);
            assertTrue("theme " + th + " " + k, Arrays.stream(s.shown).anyMatch(id -> id == Eggs.EYE));
            c.save(); c.translate(k * 810, th * 480);
            c.drawColor(0); android.graphics.Paint g = new android.graphics.Paint(); g.setColor(k == 1 ? 0xFF10162A : 0xFFDDE1DB); c.drawRect(0, 0, 798, 466, g);
            c.drawBitmap(b, 0, 0, null); c.restore();
        }
        try (OutputStream o = new FileOutputStream("/tmp/out/eye.png")) { all.compress(Bitmap.CompressFormat.PNG, 100, o); }
        for (int th = 0; th < Scene.THEMES.length; th++) {
            long[] sum = new long[3];
            for (int k = 0; k < 3; k++) {
                Scene s = Scene.theme(th);
                s.now = at(12, 28, 10, 0); s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.arcClear = new float[] {0.05f, 0.7f, 1}[k];
                Bitmap b = HorizonWidget.picture(s, 420, 245, 1);
                for (int y = 0; y < 245; y++) for (int x = 0; x < 420; x++) sum[k] += b.getPixel(x, y) >>> 24;
            }
            assertTrue("arc in theme " + th, sum[0] < sum[1] && sum[1] < sum[2]);
        }
    }

    static final String LONDON = "{\"id\":2643743,\"name\":\"London\",\"latitude\":51.50853,\"longitude\":-0.12574,\"country_code\":\"GB\",\"timezone\":\"Europe/London\",\"country\":\"United Kingdom\",\"admin1\":\"England\"}";
    static final String LONDON_OHIO = "{\"id\":1,\"name\":\"London\",\"latitude\":39.88645,\"longitude\":-83.44825,\"country_code\":\"US\",\"timezone\":\"America/New_York\",\"country\":\"United States\",\"admin1\":\"Ohio\"}";
    static final String TOKYO = "{\"id\":2,\"name\":\"Tokyo\",\"latitude\":35.6895,\"longitude\":139.69171,\"country_code\":\"JP\",\"timezone\":\"Asia/Tokyo\",\"country\":\"Japan\",\"admin1\":\"Tokyo\"}";

    static com.sun.net.httpserver.HttpServer server(final List<String> asked) throws Exception {
        com.sun.net.httpserver.HttpServer web = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        web.createContext("/", x -> {
            String q = java.net.URLDecoder.decode(x.getRequestURI().getRawQuery(), "UTF-8").toLowerCase();
            synchronized (asked) { asked.add(q); }
            String name = q.substring(5, q.indexOf('&')), r = name.startsWith("lon") && !name.contains(",") ? LONDON + "," + LONDON + "," + LONDON_OHIO : name.startsWith("tok") ? TOKYO : "";
            byte[] b = (r.isEmpty() ? "{\"generationtime_ms\":0.5}" : "{\"results\":[" + r + "]}").getBytes("UTF-8");
            x.sendResponseHeaders(name.equals("down") ? 500 : 200, b.length); x.getResponseBody().write(b); x.close();
        });
        web.start();
        Places.server = "http://127.0.0.1:" + web.getAddress().getPort();
        return web;
    }

    static void until(java.util.concurrent.Callable<Boolean> done) throws Exception {
        for (int i = 0; i < 100 && !done.call(); i++) { Thread.sleep(30); org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS); }
        assertTrue(done.call());
    }

    /** Typing a place, choosing it from the list by touch, and what then follows it. */
    @Test @Config(qualifiers = "w420dp-h850dp-xhdpi") public void places() throws Exception {
        TimeZone.setDefault(ZONE);
        List<String> asked = new ArrayList<String>();
        com.sun.net.httpserver.HttpServer web = server(asked);
        try {
            assertEquals(2, Places.find("Lon", "en").size()); // the double is dropped
            assertEquals("London, England, United Kingdom", Places.find("London, eng", "en").get(0).full());
            assertEquals(1, Places.find("london, oh", "en").size());
            assertEquals("Tokyo, Japan", Places.find("Tok", "en").get(0).full());
            asked.clear(); Places.find("st lou", "en"); assertTrue(asked.toString(), asked.get(1).startsWith("name=st. lou&"));
            asked.clear();
            SharedPreferences p = Prefs.of(RuntimeEnvironment.getApplication());
            p.edit().putString("weather", "{}").putLong("weatherTime", System.currentTimeMillis()).apply();
            final SetupActivity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
            a.pager.go(3, false); shoot(a, "touch");
            final View page = a.pager.getChildAt(3);
            List<View> fields = new ArrayList<View>();
            gather(page, android.widget.EditText.class, fields);
            final android.widget.EditText field = (android.widget.EditText) fields.get(0);
            tap(a, field); assertTrue(field.hasFocus());
            for (String t : new String[] {"L", "Lo", "Lon"}) field.setText(t); // quick typing asks once
            until(() -> find(page, LinearLayout.class, "London, Ohio, United States") != null);
            assertEquals(asked.toString(), 1, asked.size());
            shoot(a, "places0");
            field.setText("Nowhereville");
            until(() -> { List<View> t = new ArrayList<View>(); gather(page, TextView.class, t); for (View v : t) if (((TextView) v).getText().toString().startsWith("No place starts")) return true; return false; });
            field.setText("Down");
            until(() -> { List<View> t = new ArrayList<View>(); gather(page, TextView.class, t); for (View v : t) if (((TextView) v).getText().toString().startsWith("The place search")) return true; return false; });
            field.setText("Toky");
            until(() -> find(page, LinearLayout.class, "Tokyo, Japan") != null);
            shoot(a, "touch");
            tap(a, find(page, LinearLayout.class, "Tokyo, Japan"));
            assertEquals("Tokyo, Japan", Prefs.place(p)); assertEquals(35.69, Prefs.lat(p), 0.01); assertEquals(139.69, Prefs.lon(p), 0.01);
            assertNotEquals("{}", p.getString("weather", "")); // London's is gone; Tokyo's may be in already
            assertEquals("", field.getText().toString());
            assertEquals("Asia/Tokyo", HorizonWidget.scene(a, 0, false).zone.getID());
            p.edit().putBoolean("timesCover", true).putInt("hours", 24).apply();
            Scene s = HorizonWidget.scene(a, at(12, 27, 22, 0), false); // noon in Tokyo
            assertEquals("06:49", s.riseText); assertEquals("16:35", s.setText);
            until(() -> { List<View> t = new ArrayList<View>(); gather(page, TextView.class, t); for (View v : t) if (((TextView) v).getText().toString().startsWith("Tokyo, Japan\nTimes are the local time there.")) return true; return false; });
            shoot(a, "places1");
            Prefs.move(p, 51.51, -0.13, null, null);
            assertNull(Prefs.place(p)); assertEquals(ZONE.getID(), Prefs.zone(p).getID());
        } finally { web.stop(0); }
    }

    /** The deck brings each one that may show before any comes again, never what is already there, and keeps to the settings. */
    /** With both down the widget says which comes first, on both screens and in every theme; with one up it does not. */
    @Test public void nextRise() throws Exception {
        android.content.Context context = RuntimeEnvironment.getApplication(); boolean sun = false, moon = false;
        for (long t = at(12, 28, 0, 0); t < at(12, 28, 0, 0) + 30L * 86400000 && !(sun && moon); t += 1800000) {
            Scene s = HorizonWidget.scene(context, t, false, 0);
            boolean up = Sky.isUp(Sky.SUN, t, s.lat, s.lon) || Sky.isUp(Sky.MOON, t, s.lat, s.lon);
            assertEquals(up, s.nextText == null);
            if (up) continue;
            int first = Sky.shown(t, s.lat, s.lon);
            assertTrue(Sky.pass(first, t, s.lat, s.lon).rise <= Sky.pass(1 - first, t, s.lat, s.lon).rise && Sky.pass(first, t, s.lat, s.lon).rise > t);
            assertTrue(s.nextText, s.nextText.startsWith(first == Sky.SUN ? "Sunrise " : "Moonrise "));
            if (first == Sky.SUN ? sun : moon) continue;
            if (first == Sky.SUN) sun = true; else moon = true;
            for (int in = 0; in < 2; in++) for (int theme = 0; theme < Scene.THEMES.length; theme++) {
                Scene d = HorizonWidget.scene(context, t, in == 1, theme);
                HorizonWidget.picture(d, in == 1 ? 760 : 420, in == 1 ? 108 : 245, 1);
                assertNotNull(d.words); assertTrue(d.words[0] - d.words[2] > 0 && d.words[1] - d.words[3] > 0 && d.words[1] + d.words[3] < d.base);
            }
        }
        assertTrue(sun && moon);
    }

    @Test public void deck() throws Exception {
        for (int in = 0; in < 2; in++) for (int night = 0; night < 2; night++) for (int count = 1; count < 3; count++) {
            List<Integer> deck = new ArrayList<Integer>(); Random rnd = new Random(5); Map<Integer, Integer> seen = new HashMap<Integer, Integer>();
            int[] last = {};
            for (int i = 0; i < 40; i++) {
                Scene s = Scene.theme(0); s.now = at(12, 28, night == 1 ? 21 : 14, 0); s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.inner = in == 1; s.eggs = true; s.eggCount = count; s.eggsOff.add(in == 1 ? Eggs.DEFIANT : Eggs.MORDOR); s.called = last;
                HorizonWidget.picture(s, 420, 245, 0.5f);
                if (i > 0) assertArrayEquals(last, s.shown);
                int[] next = Eggs.next(s, deck, rnd);
                assertEquals(count, next.length);
                for (int id : next) { if (count == 1) for (int old : s.shown) assertNotEquals(old, id); assertFalse(s.eggsOff.contains(id)); seen.merge(id, 1, Integer::sum); }
                last = next;
            }
            Set<Integer> want = new HashSet<Integer>(in == 1 ? Arrays.asList(Eggs.STATION, Eggs.GALAXY, Eggs.INTREPID, Eggs.LANDED, Eggs.BIRD_OF_PREY, Eggs.WARBIRD, Eggs.LIGHTSHIP, Eggs.CRYSTAL) : Arrays.asList(Eggs.HOBBIT_HOLE, Eggs.WALKERS, Eggs.TREEBEARD, Eggs.MUMAK, Eggs.MINAS_TIRITH, Eggs.SWAN_SHIP));
            if (in == 1 && night == 1) want.add(Eggs.INSIGNIA); if (in == 0) want.add(night == 1 ? Eggs.EVENSTAR : Eggs.EAGLES);
            assertEquals(want, seen.keySet());
            assertTrue(seen.toString(), Collections.max(seen.values()) - Collections.min(seen.values()) <= (count == 1 ? 3 : 12));
        }
    }

    /** One tap opens after a moment, two bring up another Easter egg, whichever window the second one reaches. */
    @Test public void twoTaps() throws Exception {
        Context c = RuntimeEnvironment.getApplication(); SharedPreferences p = Prefs.of(c);
        android.app.PendingIntent t = HorizonWidget.tap(c, true);
        Intent wait = org.robolectric.Shadows.shadowOf(t).getSavedIntent();
        assertEquals(TapActivity.class.getName(), wait.getComponent().getClassName()); assertTrue(wait.getBooleanExtra("inner", false));
        assertNotEquals(t, HorizonWidget.tap(c, false));
        org.robolectric.shadows.ShadowApplication app = org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication());
        for (int k = 0; k < 3; k++) {
            app.clearNextStartedActivities(); app.getBroadcastIntents().clear();
            org.robolectric.android.controller.ActivityController<TapActivity> a = Robolectric.buildActivity(TapActivity.class, wait).setup();
            org.robolectric.shadows.ShadowLooper.idleMainLooper(150, java.util.concurrent.TimeUnit.MILLISECONDS);
            assertNull(app.peekNextStartedActivity());
            if (k == 1) a.newIntent(wait);
            if (k == 2) a.get().dispatchTouchEvent(android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_DOWN, 5, 5, 0));
            org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
            assertTrue(a.get().isFinishing());
            if (k == 0) assertEquals(SetupActivity.class.getName(), app.getNextStartedActivity().getComponent().getClassName()); else assertNull(app.getNextStartedActivity());
            assertEquals(k == 0 ? 0 : 1, app.getBroadcastIntents().stream().filter(i -> HorizonWidget.NEXT.equals(i.getAction()) && i.getBooleanExtra("inner", false)).count());
        }
        HorizonWidget.nextEgg(c, true);
        Scene s = HorizonWidget.scene(c, System.currentTimeMillis(), true);
        assertEquals(1, s.called.length); HorizonWidget.picture(s, 760, 108, 1); assertArrayEquals(s.called, s.shown);
        assertEquals(0, HorizonWidget.scene(c, System.currentTimeMillis() + 61 * 60000L, true).called.length);
        assertEquals(0, HorizonWidget.scene(c, System.currentTimeMillis(), false).called.length);
        p.edit().putInt("tap", Prefs.TAP_REFRESH).commit();
        assertTrue(org.robolectric.Shadows.shadowOf(HorizonWidget.tap(c, false)).isBroadcast());
        assertEquals(HorizonWidget.TAP, org.robolectric.Shadows.shadowOf(HorizonWidget.tap(c, false)).getSavedIntent().getAction());
        p.edit().putInt("tap", Prefs.TAP_HORIZON).putBoolean("eggsCover", false).commit();
        assertEquals(SetupActivity.class.getName(), org.robolectric.Shadows.shadowOf(HorizonWidget.tap(c, false)).getSavedIntent().getComponent().getClassName());
        assertEquals(TapActivity.class.getName(), org.robolectric.Shadows.shadowOf(HorizonWidget.tap(c, true)).getSavedIntent().getComponent().getClassName());
        p.edit().putBoolean("twice", false).commit();
        assertEquals(SetupActivity.class.getName(), org.robolectric.Shadows.shadowOf(HorizonWidget.tap(c, true)).getSavedIntent().getComponent().getClassName());
    }

    /** The new looks, at the phone's sizes. */
    @Test public void looks() throws Exception {
        for (int th = 0; th < Scene.THEMES.length; th++) for (int k = 0; k < 6; k++) for (int in = 0; in < 2; in++) {
            Scene s = Scene.theme(th);
            boolean inner = in == 1;
            s.now = at(12, 28, 10, 20); s.lat = 51.51; s.lon = -0.13; s.zone = ZONE; s.inner = inner; s.darkInk = !inner; s.weather = later(at(12, 28, 10, 0)); s.eggs = true; s.eggOften = 100;
            if (k == 0) s.eggCount = 3;
            if (k == 1) { s.eggSize = 2; s.eggClear = 1; s.eggCount = 2; }
            if (k == 2) { s.eggClear = 0.2f; s.eggSize = 0.6f; }
            if (k == 3) { s.clouds = 0; s.showArc = false; s.tempText = "57\u00B0F"; }
            if (k == 4) { s.thick = 2; s.clouds = 1.6f; s.riseText = "7:51 AM"; s.setText = "4:46 PM"; }
            if (k == 5) { s.thick = 0.6f; s.clouds = 0.4f; s.showForecast = false; }
            Bitmap b = HorizonWidget.picture(s, inner ? 760 : 420, inner ? 108 : 245, 1.9f);
            try (OutputStream o = new FileOutputStream("/tmp/out/" + th + (inner ? "I_" : "C_") + "look" + k + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        }
    }
}
