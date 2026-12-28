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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.SizeF;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HorizonWidget extends AppWidgetProvider {
    static final String TICK = "ca.horizon.widget.TICK";
    private static final float MAX_BYTES = 8e6f; // all sizes together, well under what the system lets a widget hold

    @Override public void onReceive(final Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (!TICK.equals(action) && !AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)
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
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, SetupActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Map<SizeF, RemoteViews> all = new HashMap<SizeF, RemoteViews>();
        for (SizeF s : use) {
            RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
            v.setImageViewBitmap(R.id.scene, picture(scene(context, now, Prefs.isInner(s.getWidth())), s.getWidth(), s.getHeight(), scale));
            v.setContentDescription(R.id.scene, words);
            v.setOnClickPendingIntent(R.id.scene, open);
            all.put(s, v);
        }
        return new RemoteViews(all);
    }

    static Bitmap picture(Scene scene, float widthDp, float heightDp, float scale) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(widthDp * scale)), Math.max(1, Math.round(heightDp * scale)), Bitmap.Config.ARGB_8888);
        scene.draw(new Canvas(b), b.getWidth(), b.getHeight(), scale);
        return b;
    }

    static Scene scene(Context context, long now, boolean inner) {
        SharedPreferences prefs = Prefs.of(context);
        Scene s = Scene.theme(Prefs.theme(prefs, inner));
        s.now = now;
        s.lat = Prefs.lat(prefs);
        s.lon = Prefs.lon(prefs);
        s.weather = Weather.saved(context, now);
        s.darkInk = Prefs.bright(context, inner);
        s.inner = inner;
        s.eggs = Prefs.eggs(prefs);
        if (Prefs.labels(prefs)) {
            boolean day = Sky.isUp(Sky.SUN, now, s.lat, s.lon);
            Sky.Pass p = Sky.pass(day ? Sky.SUN : Sky.MOON, now, s.lat, s.lon);
            java.text.DateFormat f = DateFormat.getTimeFormat(context);
            s.riseText = p == null ? "" : f.format(new Date(p.rise));
            s.setText = p == null ? "" : f.format(new Date(p.set));
            if (s.weather != null) s.tempText = Math.round(s.weather.temp) + "\u00B0C";
            if (inner && s.eggs) s.tempText = (s.tempText == null ? "" : s.tempText + "  ") + "SD " + Eggs.stardate(now, s.zone);
        }
        return s;
    }

    static boolean brightWallpaper(Context context) {
        WallpaperColors colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
        return colors != null && (colors.getColorHints() & WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0;
    }

    private static String describe(Context context, Scene s) {
        boolean day = Sky.isUp(Sky.SUN, s.now, s.lat, s.lon);
        String sky = day ? "Sun is up" : Sky.isUp(Sky.MOON, s.now, s.lat, s.lon) ? "Moon is up" : "Night, moon is down";
        if (s.weather == null) return sky;
        sky += ". " + s.weather.words() + ", " + Math.round(s.weather.temp) + "\u00B0C";
        String[] kinds = {"", "Rain", "Snow", "Storm"};
        for (int i = 0; i < s.weather.hours.length; i++) {
            long start = s.weather.hours[i] - 3600000L;
            int kind = s.weather.falling(i);
            if (kind != Weather.NOTHING && start > s.now) return sky + ". " + kinds[kind] + " expected around " + DateFormat.getTimeFormat(context).format(new Date(start));
        }
        return sky;
    }
}
