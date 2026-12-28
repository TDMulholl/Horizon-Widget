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
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.util.Locale;
import java.util.function.Consumer;

/** Opens from the widget: refreshes place and weather, and holds the two settings. */
public class SetupActivity extends Activity {
    private ImageView preview;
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
        preview = new ImageView(this);
        preview.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {0xFF24406B, 0xFF5D7FA8}));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(preview, new LinearLayout.LayoutParams(-1, px(140)));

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

        TextView credit = new TextView(this);
        credit.setText("Weather data by Open-Meteo.com (CC BY 4.0). Your location is rounded to about 1 km before it is sent there.");
        credit.setTextSize(13);
        credit.setPadding(0, gap, 0, 0);
        page.addView(credit);
        setContentView(page);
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
        Scene scene = HorizonWidget.scene(this, now);
        scene.darkInk = false; // the preview has its own dark ground
        float density = getResources().getDisplayMetrics().density;
        preview.setImageBitmap(HorizonWidget.picture(scene, getResources().getConfiguration().screenWidthDp - 40, 140, density));
        String place = prefs.getBoolean("located", false)
                ? String.format(Locale.US, "Your location (%.2f, %.2f)", Prefs.lat(prefs), Prefs.lon(prefs)) : "London (default)";
        String sky = scene.weather == null ? "No recent weather yet" : scene.weather.words() + ", " + Math.round(scene.weather.temp) + "\u00B0C, "
                + DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS);
        status.setText("Place: " + place + "\nWeather: " + sky);
        new Thread() {
            @Override public void run() { HorizonWidget.refresh(getApplicationContext()); }
        }.start();
    }

    private int px(int dp) { return Math.round(dp * getResources().getDisplayMetrics().density); }
}
