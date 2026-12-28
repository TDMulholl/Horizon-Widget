package ca.horizon.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.util.SizeF;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HorizonWidget extends AppWidgetProvider {
    static final String TICK = "ca.horizon.widget.TICK", FETCH = "ca.horizon.widget.FETCH";
    private static final float MAX_BYTES = 8e6f; // all sizes together, well under what the system lets a widget hold

    @Override public void onReceive(final Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (FETCH.equals(action)) fetchSoon(context);
        if (!TICK.equals(action) && !FETCH.equals(action) && !AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)
                && !AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED.equals(action)) return;
        final BroadcastReceiver.PendingResult pending = goAsync();
        new Thread() {
            @Override public void run() {
                try {
                    refresh(context);
                } finally {
                    if (pending != null) pending.finish();
                }
            }
        }.start();
    }

    @Override public void onDisabled(Context context) {
        context.getSystemService(AlarmManager.class).cancel(tick(context));
        context.getSystemService(JobScheduler.class).cancelAll();
    }

    /** Redraws every placed widget, keeps the clock going and asks for new weather when it is due. */
    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, HorizonWidget.class));
        if (ids.length == 0) return;
        for (int id : ids) manager.updateAppWidget(id, views(context, manager.getAppWidgetOptions(id)));
        // Not a wake-up alarm: with the screen off it waits, and fires when the phone next wakes.
        long quarter = AlarmManager.INTERVAL_FIFTEEN_MINUTES, now = System.currentTimeMillis();
        context.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.RTC, now + quarter, quarter, tick(context));
        if (now - Prefs.of(context).getLong("weatherTime", 0) >= Weather.FRESH) fetchSoon(context);
    }

    static void fetchSoon(Context context) {
        context.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(1, new ComponentName(context, WeatherJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
    }

    private static PendingIntent tick(Context context) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, HorizonWidget.class).setAction(TICK), PendingIntent.FLAG_IMMUTABLE);
    }

    /** One picture for each size the launcher can show: the cover screen and the inner screen each get their own. */
    static RemoteViews views(Context context, Bundle options) {
        List<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
        List<SizeF> use = new ArrayList<SizeF>();
        if (sizes != null) for (SizeF s : sizes) if (s.getWidth() > 0 && s.getHeight() > 0 && !use.contains(s) && use.size() < 6) use.add(s);
        if (use.isEmpty()) {
            use.add(new SizeF(330, 120));
            use.add(new SizeF(660, 160));
        }
        float density = context.getResources().getDisplayMetrics().density, bytes = 0;
        for (SizeF s : use) bytes += s.getWidth() * s.getHeight() * density * density * 4;
        float scale = density * (float) Math.min(1, Math.sqrt(MAX_BYTES / bytes));
        long now = System.currentTimeMillis();
        String words = describe(context, scene(context, now, false));
        PendingIntent tap = tap(context);
        Map<SizeF, RemoteViews> all = new HashMap<SizeF, RemoteViews>();
        for (SizeF s : use) {
            RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
            v.setImageViewBitmap(R.id.scene, picture(scene(context, now, Prefs.isInner(s.getWidth())), s.getWidth(), s.getHeight(), scale));
            v.setContentDescription(R.id.scene, words);
            if (tap != null) v.setOnClickPendingIntent(R.id.scene, tap);
            all.put(s, v);
        }
        return new RemoteViews(all);
    }

    /** The size the widget has now on that screen, in dp, or a usual one while it is not placed there. */
    static SizeF size(Context context, boolean inner) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (int id : manager.getAppWidgetIds(new ComponentName(context, HorizonWidget.class))) {
            List<SizeF> sizes = manager.getAppWidgetOptions(id).getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if (sizes != null) for (SizeF s : sizes) if (s.getHeight() > 0 && s.getWidth() > 0 && Prefs.isInner(s.getWidth()) == inner) return s;
        }
        return inner ? new SizeF(760, 108) : new SizeF(420, 245);
    }

    static Bitmap picture(Scene scene, float widthDp, float heightDp, float scale) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(widthDp * scale)), Math.max(1, Math.round(heightDp * scale)), Bitmap.Config.ARGB_8888);
        scene.draw(new Canvas(b), b.getWidth(), b.getHeight(), scale);
        return b;
    }

    static Scene scene(Context context, long now, boolean inner) { return scene(context, now, inner, Prefs.theme(Prefs.of(context), inner)); }

    static Scene scene(Context context, long now, boolean inner, int theme) {
        SharedPreferences prefs = Prefs.of(context);
        Scene s = Scene.theme(theme);
        s.now = now;
        s.lat = Prefs.lat(prefs);
        s.lon = Prefs.lon(prefs);
        s.zone = Prefs.zone(prefs);
        s.weather = Weather.saved(context, now);
        s.darkInk = Prefs.bright(context, inner);
        s.inner = inner;
        s.showArc = Prefs.arc(prefs, inner);
        s.arcClear = Prefs.arcClear(prefs, inner) / 100f;
        s.showForecast = Prefs.forecast(prefs, inner);
        s.chance = Prefs.chance(prefs, inner);
        s.clouds = Prefs.clouds(prefs, inner) / 100f;
        s.thick = Prefs.lines(prefs, inner) / 100f;
        s.eggs = Prefs.eggs(prefs, inner);
        s.eggCount = Prefs.eggCount(prefs, inner);
        s.eggCycle = Prefs.eggCycle(prefs, inner);
        s.eggOften = Prefs.eggOften(prefs, inner);
        s.eggShuffle = Prefs.eggShuffle(prefs, inner);
        s.eggSize = Prefs.eggSize(prefs, inner) / 100f;
        s.eggClear = Prefs.eggClear(prefs, inner) / 100f;
        for (Eggs.Kind k : Eggs.KINDS) if (!Prefs.egg(prefs, k.id)) s.eggsOff.add(k.id);
        label(context, s);
        return s;
    }

    /** Writes the labels that are switched on, for the scene's time and weather. */
    static void label(Context context, Scene s) {
        SharedPreferences prefs = Prefs.of(context);
        s.riseText = s.setText = s.tempText = null;
        if (Prefs.times(prefs, s.inner)) {
            boolean day = Sky.isUp(Sky.SUN, s.now, s.lat, s.lon);
            Sky.Pass p = Sky.pass(day ? Sky.SUN : Sky.MOON, s.now, s.lat, s.lon);
            s.riseText = p == null ? "" : Prefs.clock(context, p.rise);
            s.setText = p == null ? "" : Prefs.clock(context, p.set);
        }
        String temp = Prefs.temperature(prefs, s.inner) && s.weather != null ? Prefs.degrees(prefs, s.weather.temp) : null;
        String date = Prefs.stardate(prefs, s.inner) ? "SD " + Eggs.stardate(s.now, s.zone) : null;
        s.tempText = temp == null ? date : date == null ? temp : temp + "  " + date;
    }

    /** What a tap on the widget does; null for nothing. */
    static PendingIntent tap(Context context) {
        SharedPreferences prefs = Prefs.of(context);
        Intent open = null;
        switch (Prefs.tap(prefs)) {
            case Prefs.TAP_NOTHING: return null;
            case Prefs.TAP_REFRESH: return PendingIntent.getBroadcast(context, 1, new Intent(context, HorizonWidget.class).setAction(FETCH), PendingIntent.FLAG_IMMUTABLE);
            case Prefs.TAP_WEATHER: open = weatherApp(context); break;
            case Prefs.TAP_APP: open = context.getPackageManager().getLaunchIntentForPackage(prefs.getString("tapPackage", "")); break;
            default:
        }
        if (open == null) open = new Intent(context, SetupActivity.class); // also when the chosen app is gone
        return PendingIntent.getActivity(context, 2, open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** The phone's weather app: the one Android knows, else Samsung's own. Null if there is neither. */
    static Intent weatherApp(Context context) {
        PackageManager apps = context.getPackageManager();
        Intent any = new Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_WEATHER");
        List<ResolveInfo> found = apps.queryIntentActivities(any, 0);
        if (!found.isEmpty()) {
            ActivityInfo a = found.get(0).activityInfo;
            return new Intent(any).setComponent(new ComponentName(a.packageName, a.name));
        }
        return apps.getLaunchIntentForPackage("com.sec.android.daemonapp");
    }

    static boolean brightWallpaper(Context context) {
        WallpaperColors colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
        return colors != null && (colors.getColorHints() & WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0;
    }

    private static String describe(Context context, Scene s) {
        boolean day = Sky.isUp(Sky.SUN, s.now, s.lat, s.lon);
        String sky = day ? "Sun is up" : Sky.isUp(Sky.MOON, s.now, s.lat, s.lon) ? "Moon is up" : "Night, moon is down";
        if (s.weather == null) return sky;
        sky += ". " + s.weather.words() + ", " + Prefs.degrees(Prefs.of(context), s.weather.temp);
        String[] kinds = {"", "Rain", "Snow", "Storm"};
        for (int i = 0; i < s.weather.hours.length; i++) {
            long start = s.weather.hours[i] - 3600000L;
            int kind = s.weather.falling(i, s.chance);
            if (kind != Weather.NOTHING && start > s.now) return sky + ". " + kinds[kind] + " expected around " + Prefs.clock(context, start);
        }
        return sky;
    }
}
