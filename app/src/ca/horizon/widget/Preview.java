package ca.horizon.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.SizeF;
import android.view.View;
import java.util.Calendar;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The widget as it will look, over a ground in the colours of that screen's wallpaper. Pictures are made off the main thread, the newest wish first. */
final class Preview extends View {
    interface Drawn { void drawn(Scene scene); }

    static final String[] SAMPLES = {"Weather now", "Clear", "Partly cloudy", "Rain", "Snow and wind", "Thunderstorm", "Fog", "Rain later"};
    static final ExecutorService WORK = Executors.newSingleThreadExecutor();

    private final Ui ui;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private Bitmap picture;
    private volatile int wish;
    private boolean bright;
    private SizeF size;

    boolean inner;
    int theme = -1; // -1: the one that is set. Else a sample of that theme.
    int minutes = -1; // of today; -1: now
    int sample, only;
    float tallest; // dp
    Drawn drawn;

    Preview(Ui ui, boolean inner, float tallest) {
        super(ui.context);
        this.ui = ui;
        this.inner = inner;
        this.tallest = tallest;
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        size = theme >= 0 ? new SizeF(230, 124) : HorizonWidget.size(getContext(), inner);
        int w = MeasureSpec.getSize(widthSpec);
        // The inner screen's wide widget would be tiny on the cover screen: there, a shorter piece of sky is shown larger.
        if (theme < 0 && size.getWidth() * ui.px(100) * 0.8f > w * 100f) size = new SizeF(w * 100f / ui.px(100) / 0.8f, size.getHeight());
        float h = Math.min(w * size.getHeight() / size.getWidth(), ui.px(tallest)), wide = h * size.getWidth() / size.getHeight();
        box.set((w - wide) / 2, 0, (w + wide) / 2, h);
        setMeasuredDimension(w, Math.round(h));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { refresh(); }

    long time() {
        if (minutes < 0) return System.currentTimeMillis();
        Calendar c = Calendar.getInstance(Prefs.zone(Prefs.of(getContext())));
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        c.set(Calendar.SECOND, 0);
        return c.getTimeInMillis();
    }

    void refresh() {
        if (box.width() < 1) return;
        final int mine = ++wish, chosen = theme, egg = only, weather = sample;
        final long now = time();
        final boolean in = inner;
        final SizeF s = size;
        final float scale = box.width() / s.getWidth();
        WORK.execute(new Runnable() {
            @Override public void run() {
                if (mine != wish) return;
                final Scene scene = chosen < 0 ? HorizonWidget.scene(getContext(), now, in) : HorizonWidget.scene(getContext(), now, in, chosen);
                if (chosen >= 0) { // a theme's sample shows the sun, high in the morning
                    Sky.Pass day = Sky.pass(Sky.SUN, now, scene.lat, scene.lon);
                    if (day != null) scene.now = day.rise + (day.set - day.rise) * 2 / 5;
                }
                scene.only = egg;
                if (weather > 0) scene.weather = sample(weather, now);
                if (chosen >= 0) {
                    scene.eggs = false;
                    scene.riseText = scene.setText = scene.tempText = scene.nextText = null;
                } else HorizonWidget.label(getContext(), scene);
                final Bitmap b = HorizonWidget.picture(scene, s.getWidth(), s.getHeight(), scale);
                post(new Runnable() {
                    @Override public void run() {
                        if (mine != wish) return;
                        picture = b;
                        bright = scene.darkInk;
                        setContentDescription((in ? "Inner" : "Cover") + " screen preview");
                        invalidate();
                        if (drawn != null) drawn.drawn(scene);
                    }
                });
            }
        });
    }

    static Weather sample(int index, long now) {
        int[] codes = {0, 0, 2, 63, 73, 95, 45, 2}, clouds = {0, 0, 45, 95, 90, 95, 60, 50}, degrees = {0, 18, 14, 9, -6, 23, 4, 16};
        Weather w = new Weather();
        w.code = codes[index];
        w.cloud = clouds[index];
        w.temp = degrees[index];
        w.wind = index == 4 ? 38 : 12;
        w.gust = w.wind * 1.3;
        w.windFrom = 290;
        if (index == 7) {
            w.hours = new long[] {now + 2 * 3600000L, now + 3 * 3600000L, now + 4 * 3600000L};
            w.codes = new int[] {61, 63, 95};
            w.chances = new int[] {100, 100, 100};
        }
        return w;
    }

    @Override protected void onDraw(Canvas c) {
        float round = Math.min(ui.px(theme >= 0 ? 14 : 24), box.height() * 0.2f);
        Path clip = new Path();
        clip.addRoundRect(box, round, round, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        c.translate(box.left, box.top);
        if (picture == null) {
            paint.setShader(null);
            paint.setColor(ui.track);
            c.drawRect(0, 0, box.width(), box.height(), paint);
        } else {
            ground(c, box.width(), box.height());
            c.drawBitmap(picture, null, new RectF(0, 0, box.width(), box.height()), paint);
        }
        c.restore();
    }

    /** Pale mist and river green, or deep space with a nebula. */
    private void ground(Canvas c, float w, float h) {
        paint.setShader(new LinearGradient(0, 0, 0, h, bright ? new int[] {0xFFD3D7D2, 0xFFE8EAE5, 0xFFC3CCBE} : new int[] {0xFF0A0C1A, 0xFF10152B, 0xFF161D38}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, paint);
        blot(c, w * 0.42f, h * 0.60f, w * 0.30f, bright ? 0x99FFFFFF : 0x4D2F7F94);
        blot(c, w * 0.80f, h * 0.35f, w * 0.26f, bright ? 0x66F6F4EE : 0x33C9693F);
        blot(c, w * 0.08f, h * 0.25f, w * 0.24f, bright ? 0x40A9B3A8 : 0x33554A9C);
        if (!bright) {
            Random rnd = new Random(3);
            for (int i = 0; i < 40; i++) {
                paint.setColor(Scene.alpha(0xFFCFE4F2, 0.15f + 0.4f * rnd.nextFloat()));
                c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, ui.px(1) * (0.3f + 0.5f * rnd.nextFloat()), paint);
            }
        }
        paint.setColor(0xFF000000);
    }

    private void blot(Canvas c, float x, float y, float r, int color) {
        paint.setShader(new RadialGradient(x, y, r, color, color & 0xFFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, paint);
        paint.setShader(null);
    }
}
