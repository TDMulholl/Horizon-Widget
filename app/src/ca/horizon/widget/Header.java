package ca.horizon.widget;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import java.util.Random;

/** The top of the app: the sky outside right now, with the sun or moon where it stands, over hills that run into the page. */
final class Header extends View {
    private final Ui ui;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), name = new Paint(Paint.ANTI_ALIAS_FLAG), more = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int inset;
    private float page, along = 1; // how far the sun has come on its way up as the app opens
    private double altitude = 40, part = 0.5, cloud;
    private boolean day = true, up = true;
    private String words = "", brief = ""; // brief where there is no room for the weather as well
    private double[] moonLight = {1, 0};

    Header(Ui ui) {
        super(ui.context);
        this.ui = ui;
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setTextSize(sp(32));
        name.setLetterSpacing(-0.01f);
        name.setColor(Color.WHITE);
        more.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        more.setTextSize(sp(13));
        more.setColor(0xF2FFFFFF);
        setAccessibilityHeading(true);
    }

    private float sp(float size) { return size * getResources().getDisplayMetrics().density * Math.min(1.3f, getResources().getConfiguration().fontScale); }

    void inset(int top) {
        inset = top;
        requestLayout();
    }

    /** The hills slide a little as the pages turn. */
    void page(float at) {
        page = at;
        invalidate();
    }

    /** Takes the sky of this moment. */
    void show(long now, double lat, double lon, Weather weather) {
        altitude = Sky.at(Sky.SUN, now, lat, lon)[0];
        day = Sky.isUp(Sky.SUN, now, lat, lon);
        int body = day ? Sky.SUN : Sky.MOON;
        up = day || Sky.isUp(Sky.MOON, now, lat, lon);
        Sky.Pass pass = Sky.pass(body, now, lat, lon);
        part = pass == null ? 0.5 : Math.max(0, Math.min(1, pass.progress(now)));
        moonLight = Sky.moonLight(now, lat, lon);
        cloud = weather == null ? 0 : weather.cloud;
        words = brief = next(now, lat, lon);
        if (weather != null) words = weather.words() + ", " + Prefs.degrees(Prefs.of(getContext()), weather.temp) + (words.isEmpty() ? "" : "  \u00B7  " + words);
        setContentDescription("Horizon. " + words);
        invalidate();
    }

    /** How long until the sun next sets or rises; empty where it does neither within a day. */
    static String next(long now, double lat, double lon) {
        boolean day = Sky.isUp(Sky.SUN, now, lat, lon);
        for (int m = 1; m <= 24 * 60; m++) if (Sky.isUp(Sky.SUN, now + m * 60000L, lat, lon) != day) {
            int left = Math.max(1, m - 1); // whole minutes, to agree with the times on the widget
            return (day ? "Sunset in " : "Sunrise in ") + (left < 60 ? left + " min" : left / 60 + " h" + (left % 60 == 0 ? "" : " " + left % 60 + " min"));
        }
        return "";
    }

    void rise() {
        ValueAnimator move = ValueAnimator.ofFloat(0, 1).setDuration(1100);
        move.setInterpolator(new DecelerateInterpolator(2));
        move.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                along = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        move.start();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) { setMeasuredDimension(MeasureSpec.getSize(widthSpec), inset + Math.round(sp(62)) + ui.px(42)); }

    // Top, middle and low colour of the sky at these heights of the sun
    private static final double[] HEIGHTS = {-14, -5, 1, 14};
    private static final int[][] SKIES = {{0xFF0A0F2B, 0xFF1A2350, 0xFF39407A}, {0xFF1C1F4D, 0xFF4F3A78, 0xFFC0627E}, {0xFF39386F, 0xFF8C4A72, 0xFFF0A063}, {0xFF1F5590, 0xFF2F6BA5, 0xFF93C4E6}};

    private int sky(int band) {
        int i = 0;
        while (i < HEIGHTS.length - 2 && altitude > HEIGHTS[i + 1]) i++;
        float t = (float) Math.max(0, Math.min(1, (altitude - HEIGHTS[i]) / (HEIGHTS[i + 1] - HEIGHTS[i])));
        int color = Scene.mix(SKIES[i][band], SKIES[i + 1][band], t);
        int grey = Scene.mix(altitude > 0 ? new int[] {0xFF46566A, 0xFF56677B, 0xFFA3B1BD}[band] : new int[] {0xFF151A2A, 0xFF262D40, 0xFF454D63}[band], color, 0.15f);
        return Scene.mix(color, grey, (float) Math.max(0, Math.min(1, (cloud - 50) / 45)));
    }

    private float hill(float x, float phase, float size) {
        double u = x / ui.px(100) + phase;
        return size * (float) (0.55 * Math.sin(u * 0.9) + 0.30 * Math.sin(u * 1.7 + 1.1) + 0.15 * Math.sin(u * 3.3 + 2));
    }

    private Path hills(float y, float phase, float size) {
        Path p = new Path();
        p.moveTo(0, getHeight());
        for (float x = 0; x <= getWidth() + ui.px(4); x += ui.px(4)) p.lineTo(x, y - hill(x, phase, size));
        p.lineTo(getWidth() + ui.px(4), getHeight());
        p.close();
        return p;
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), land = h - ui.px(17);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.BLACK);
        paint.setShader(new LinearGradient(0, 0, 0, land, new int[] {sky(0), sky(1), sky(2)}, new float[] {0, 0.62f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        // The path keeps to the right of the words
        float left = ui.px(24);
        String words = more.measureText(this.words) > w - ui.px(170) ? brief : this.words;
        float text = Math.max(name.measureText("Horizon"), more.measureText(words)), r = ui.px(11);
        float from = Math.min(left + text + ui.px(26), w - ui.px(120));
        float to = w - ui.px(30), high = inset + ui.px(22);
        float dark = (float) Math.max(0, Math.min(1, (-altitude - 2) / 10)) * (float) (1 - cloud / 130);
        if (dark > 0) {
            Random rnd = new Random(12);
            for (int i = 0; i < w / ui.px(7); i++) {
                paint.setColor(Scene.alpha(0xFFFFFFFF, dark * (0.25f + 0.6f * rnd.nextFloat())));
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * land * 0.8f, size = ui.px(1) * (0.4f + 0.6f * rnd.nextFloat());
                if (x > left + text + ui.px(6) || y < inset + ui.px(12)) c.drawCircle(x, y, size, paint); // none among the words
            }
        }

        for (int i = 0; i <= 22; i++) {
            double p = i / 22.0;
            paint.setColor(Scene.alpha(0xFFFFFFFF, p <= part * along ? 0.55f : 0.25f));
            c.drawCircle(from + (to - from) * (float) p, arc(p, high, land), ui.px(1), paint);
        }
        if (up) {
            double p = part * along;
            float x = from + (to - from) * (float) p, y = arc(p, high, land);
            int tone = day ? Scene.mix(0xFFFFB066, 0xFFFFE08A, (float) Math.max(0, Math.min(1, altitude / 15))) : 0xFFF1EFE2;
            float veil = (float) Math.max(0, Math.min(1, (cloud - 50) / 50)); // behind cloud
            tone = Scene.mix(tone, sky(1), veil * 0.45f);
            paint.setColor(Color.BLACK);
            paint.setShader(new RadialGradient(x, y, r * 3.6f, new int[] {Scene.alpha(tone, 0.55f - 0.3f * veil), Scene.alpha(tone, 0.16f), Scene.alpha(tone, 0)}, new float[] {0.15f, 0.5f, 1}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r * 3.6f, paint);
            paint.setShader(null);
            paint.setColor(day ? tone : Scene.mix(sky(1), 0xFFFFFFFF, 0.12f));
            c.drawCircle(x, y, r, paint);
            if (!day) {
                paint.setColor(tone);
                c.drawPath(Scene.litPart(x, y, r, moonLight), paint);
            }
        }

        paint.setColor(Scene.mix(sky(2), ui.back, 0.45f));
        c.drawPath(hills(land - ui.px(3), 2.2f + page * 0.35f, ui.px(8)), paint);
        paint.setColor(ui.back);
        c.drawPath(hills(land + ui.px(6), page * 0.8f, ui.px(6)), paint);

        float shade = ui.px(3), y = inset + ui.px(12) - name.ascent();
        name.setShadowLayer(shade, 0, 0, 0x40000000);
        more.setShadowLayer(shade, 0, 0, 0x59000000);
        c.drawText("Horizon", left - ui.px(1), y, name);
        c.drawText(words, left, y + ui.px(5) - more.ascent(), more);
    }

    private static float arc(double p, float high, float land) { return land - (float) Math.sin(Math.PI * p) * (land - high); }
}
