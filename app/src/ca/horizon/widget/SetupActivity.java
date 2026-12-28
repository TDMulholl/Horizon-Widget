package ca.horizon.widget;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import java.util.Locale;
import java.util.function.Consumer;

/** Opens from the widget: refreshes place and weather, and holds the look of each screen. */
public class SetupActivity extends Activity {
    private static final String[] SAMPLES = {"Weather now", "Clear noon", "Partly cloudy", "Rain", "Snow and wind", "Thunderstorm", "Fog", "Rain later", "Clear night"};

    private final ImageView[] previews = new ImageView[2]; // cover, inner
    private int sample;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        final SharedPreferences prefs = Prefs.of(this);
        int gap = px(20);
        final LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(gap, gap, gap, gap);
        page.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                int g = px(20);
                v.setPadding(g + i.left, g + i.top, g + i.right, g + i.bottom);
                return insets;
            }
        });
        for (int i = 0; i < 2; i++) screen(page, prefs, i == 1);
        page.addView(row("Preview", SAMPLES, 0, new Pick() {
            @Override public void picked(int index) {
                sample = index;
                show();
            }
        }));

        status = new TextView(this);
        status.setTextSize(15);
        status.setPadding(0, gap, 0, gap);
        page.addView(status);

        Button place = new Button(this);
        place.setText("Use my location");
        place.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (allowed()) locate(); else requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            }
        });
        page.addView(place);

        Switch labels = new Switch(this);
        labels.setText("Show temperature, rise and set times");
        labels.setTextSize(15);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        labels.setMinHeight(px(56));
        labels.setChecked(Prefs.labels(prefs));
        labels.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("labels", on).apply();
                show();
            }
        });
        page.addView(labels);

        Switch eggs = new Switch(this);
        eggs.setText("Easter eggs");
        eggs.setTextSize(15);
        eggs.setGravity(Gravity.CENTER_VERTICAL);
        eggs.setMinHeight(px(56));
        eggs.setChecked(Prefs.eggs(prefs));
        eggs.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("eggs", on).apply();
                show();
            }
        });
        page.addView(eggs);

        TextView credit = new TextView(this);
        credit.setText("Weather data by Open-Meteo.com (CC BY 4.0). Your location is rounded to about 1 km before it is sent there.");
        credit.setTextSize(13);
        credit.setPadding(0, gap, 0, 0);
        page.addView(credit);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private interface Pick { void picked(int index); }

    private void screen(LinearLayout page, final SharedPreferences prefs, final boolean inner) {
        TextView title = new TextView(this);
        title.setText(inner ? "Inner screen" : "Cover screen");
        title.setTextSize(20);
        title.setPadding(0, inner ? px(28) : 0, 0, px(8));
        page.addView(title);
        ImageView preview = previews[inner ? 1 : 0] = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(preview, new LinearLayout.LayoutParams(-1, inner ? px(110) : px(150)));
        page.addView(row("Theme", Scene.THEMES, Prefs.theme(prefs, inner), new Pick() {
            @Override public void picked(int index) {
                prefs.edit().putInt(inner ? "themeInner" : "themeCover", index).apply();
                show();
            }
        }));
        page.addView(row("Wallpaper", new String[] {"Light", "Dark"}, Prefs.bright(this, inner) ? 0 : 1, new Pick() {
            @Override public void picked(int index) {
                prefs.edit().putBoolean(inner ? "brightInner" : "brightCover", index == 0).apply();
                show();
            }
        }));
    }

    private View row(String name, String[] choices, final int start, final Pick pick) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(this);
        label.setText(name);
        label.setTextSize(15);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> items = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, choices);
        items.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(items);
        spinner.setSelection(start, false);
        spinner.setContentDescription(name);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private int last = start;
            @Override public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                if (index == last) return; // the first call only repeats the saved choice
                last = index;
                pick.picked(index);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        row.addView(spinner, new LinearLayout.LayoutParams(0, px(52), 2));
        return row;
    }

    /** Replaces the live sky with the sample picked in Preview. Only the previews use it. */
    private void applySample(Scene s) {
        if (sample == 0) return;
        int[] codes = {0, 0, 2, 63, 73, 95, 45, 2, 0}, clouds = {0, 0, 45, 95, 90, 95, 60, 50, 0};
        Weather w = new Weather();
        w.code = codes[sample];
        w.cloud = clouds[sample];
        w.wind = sample == 4 ? 38 : 12;
        w.gust = w.wind * 1.3;
        w.windFrom = 290;
        s.weather = w;
        boolean night = sample == SAMPLES.length - 1;
        // Step through the next month for a time that shows the sun near its top, or a moon well up in the dark.
        for (int i = 0; i < 24 * 30; i++) {
            long t = s.now + i * 3600000L;
            Sky.Pass p = Sky.pass(night ? Sky.MOON : Sky.SUN, t, s.lat, s.lon);
            boolean fits = p != null && p.progress(t) > 0.3 && p.progress(t) < 0.7
                    && (!night || Sky.at(Sky.SUN, t, s.lat, s.lon)[0] < -14 && Sky.isUp(Sky.MOON, t, s.lat, s.lon));
            if (fits) {
                s.now = t;
                if (sample == 7) {
                    w.hours = new long[] {p.set - 3 * 3600000L, p.set - 2 * 3600000L, p.set - 3600000L};
                    w.codes = new int[] {61, 63, 95};
                    w.chances = new int[] {60, 80, 60};
                }
                return;
            }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        show();
        if (allowed()) locate(); else loadWeather();
    }

    private boolean allowed() { return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED; }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (allowed()) locate();
    }

    private void locate() {
        LocationManager manager = getSystemService(LocationManager.class);
        String provider = manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) ? LocationManager.FUSED_PROVIDER : LocationManager.NETWORK_PROVIDER;
        if (!manager.isProviderEnabled(provider)) {
            loadWeather();
            return;
        }
        manager.getCurrentLocation(provider, null, getMainExecutor(), new Consumer<Location>() {
            @Override public void accept(Location l) {
                if (l != null) Prefs.of(SetupActivity.this).edit().putFloat("lat", (float) l.getLatitude()).putFloat("lon", (float) l.getLongitude())
                        .putBoolean("located", true).apply();
                loadWeather();
            }
        });
    }

    private void loadWeather() {
        new Thread() {
            @Override public void run() {
                try {
                    Weather.refresh(getApplicationContext());
                } catch (Exception e) {
                    android.util.Log.w("Horizon", "No new weather", e); // status keeps showing the age of the last one
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() { show(); }
                });
            }
        }.start();
    }

    private void show() {
        SharedPreferences prefs = Prefs.of(this);
        long now = System.currentTimeMillis(), time = prefs.getLong("weatherTime", 0);
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < 2; i++) {
            Scene scene = HorizonWidget.scene(this, now, i == 1);
            applySample(scene);
            previews[i].setImageBitmap(HorizonWidget.picture(scene, i == 1 ? 660 : 330, i == 1 ? 165 : 150, density * (i == 1 ? 0.6f : 1)));
            previews[i].setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    scene.darkInk ? new int[] {0xFFD5D8D6, 0xFFF1F3F2} : new int[] {0xFF1B2C4E, 0xFF456488}));
        }
        Weather live = Weather.saved(this, now);
        String place = prefs.getBoolean("located", false)
                ? String.format(Locale.US, "Your location (%.2f, %.2f)", Prefs.lat(prefs), Prefs.lon(prefs)) : "London (default)";
        String sky = live == null ? "No recent weather yet" : live.words() + ", " + Math.round(live.temp) + "\u00B0C, "
                + DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS);
        status.setText("Place: " + place + "\nWeather: " + sky);
        new Thread() {
            @Override public void run() { HorizonWidget.refresh(getApplicationContext()); }
        }.start();
    }

    private int px(int dp) { return Math.round(dp * getResources().getDisplayMetrics().density); }
}
