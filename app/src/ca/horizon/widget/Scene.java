package ca.horizon.widget;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;

/** Draws the widget at any size. Everything not drawn stays transparent. This class is the Classic theme; the others override its parts. */
class Scene {
    static final String[] THEMES = {"Classic", "Synthwave", "Minimalist", "Pixel art", "Medieval", "Fantasy"};

    static Scene theme(int index) {
        switch (index) {
            case 1: return new Synthwave();
            case 2: return new Minimal();
            case 3: return new Pixel();
            case 4: return new Tapestry();
            case 5: return new Forest();
            default: return new Scene();
        }
    }

    // What to show
    long now;
    double lat, lon;
    Weather weather; // null: only the sky
    boolean darkInk; // for bright wallpapers
    boolean inner; // which screen: sets the colours and the Easter eggs
    boolean eggs;
    int eggCount = 1, eggCycle = 60, eggOften = 60; // how many at once, minutes for each turn, percent of turns that show something
    boolean eggShuffle;
    float eggSize = 1, eggClear = 0.75f; // 0 to 1; 0.75 is as they are drawn
    java.util.Set<Integer> eggsOff = new java.util.HashSet<Integer>();
    int[] called = {}; // the Easter eggs that a double tap brought up
    int[] shown = {}; // the Easter eggs that were drawn
    int only; // an Easter egg to show whatever the time, for previews
    boolean showArc = true, showForecast = true;
    float arcClear = Prefs.ARC / 100f; // 0 to 1
    int chance = 30; // least chance for a forecast mark, in percent
    float clouds = 1, thick = 1; // amount of cloud, width of lines
    java.util.TimeZone zone = java.util.TimeZone.getDefault();
    String riseText, setText, tempText; // null: no labels
    String nextText; // with the sun and the moon down: which of them rises next, and when

    Canvas c;
    float w, h, dp, base, top, r, edge, sunX, sunY;
    final List<float[]> busy = new ArrayList<float[]>(); // where Easter eggs are: x, y, half width, half height
    float[][] marks; // the forecast on the path
    int ink;
    Palette pal;
    boolean dayTime, bodyUp;
    double cover;
    Sky.Pass pass;
    float[] words; // where that text stands: middle, half width and half height; null while something is up
    float flake = 1; // size of snow
    float light; // 0 at night, 1 by day
    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    Path hills;

    void draw(Canvas canvas, int width, int height, float density) {
        c = canvas; w = width; h = height; dp = density;
        pal = Palette.of(inner);
        ink = inkColor();
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        boolean labels = riseText != null || tempText != null;
        base = h - below(labels);
        r = Math.max(8 * dp, Math.min(24 * dp, h * 0.115f));
        top = r * 2.2f;
        edge = r + 10 * dp;

        double[] sun = Sky.at(Sky.SUN, now, lat, lon);
        boolean day = Sky.isUp(Sky.SUN, now, lat, lon);
        int body = Sky.shown(now, lat, lon);
        pass = Sky.pass(body, now, lat, lon);
        boolean up = day || Sky.isUp(Sky.MOON, now, lat, lon);
        cover = weather == null ? 0 : weather.cloud;
        dayTime = day;
        bodyUp = up;
        light = (float) Math.max(0, Math.min(1, (sun[0] + 6) / 12)); // 0 at night, 1 by day

        float bx = w / 2, by = top;
        if (pass != null) {
            bx = x(pass.progress(now));
            by = y(Sky.at(body, now, lat, lon)[0], pass.peak);
        }
        sunX = bx;
        sunY = by;

        makeHills();
        marks = expected(body);
        busy.clear();
        words = up || nextText == null ? null : wordsAt();
        if (words != null) busy.add(words);
        if (!up && pass != null) busy.add(new float[] {risingX(), base - 8 * dp, 9 * dp, 14 * dp});
        shown = eggs || only != 0 ? Eggs.pick(this) : new int[0];
        boolean eye = false; // the Eye takes the place of the sun
        for (int egg : shown) eye |= egg == Eggs.EYE;
        if (eye) {
            if (!up) { // only when it is tried out
                bodyUp = up = true;
                bx = sunX = w / 2;
                by = sunY = top;
            }
            busy.add(new float[] {bx, by, r * 2.5f, r * 1.9f});
        }
        c.save();
        c.clipPath(hills);
        if (light < 0.5f) stars((1 - light * 2) * (float) (1 - cover / 115));
        if (sun[0] < 10 && sun[0] > -9) glow(sun);
        if (!up && pass != null && only != Eggs.EYE) dawning(body, risingX(), near());
        if (pass != null && showArc) arc(body, pass);
        c.restore();

        backClouds(bx, by);
        if (up) {
            c.save();
            c.clipPath(hills);
            if (eye) eye(new Eye(bx, by, r * 1.55f * Math.max(0.85f, Math.min(1.1f, eggSize)))); else if (day) sun(bx, by, sun[0], cover); else moon(bx, by, cover);
            c.restore();
        }
        c.save();
        c.clipPath(hills);
        behind();
        for (int egg : shown) Eggs.sky(this, egg);
        aroundWords();
        if (weather != null) {
            if (weather.thunder()) bolts(bx);
            if (weather.rain()) rain();
            if (weather.snow()) snow();
        }
        c.restore();
        if (shown.length > 0) {
            c.save();
            c.clipPath(hills);
            for (int egg : shown) Eggs.land(this, egg);
            c.restore();
        }
        ground();
        if (!up && pass != null) {
            float gx = risingX();
            waiting(gx, hill(gx, 0, hillSize()), Math.min(r * 0.80f, h - base - (labels ? 18 : 2) * dp), near());
        }
        for (float[] m : marks) mark((int) m[2], m[0], m[1]);
        if (weather != null) {
            c.save();
            aroundWords();
            if (weather.fog()) fog();
            if (weather.windy()) wind();
            c.restore();
        }
        if (words != null) words(body);
        if (labels) labels();
    }

    /** Scenery that stands behind the Easter eggs. */
    void behind() { }

    int inkColor() { return darkInk ? pal.darkInk : pal.lightInk; }
    int rainColor() { return darkInk ? pal.rainDark : weather.freezing() ? pal.snowLight : pal.rainLight; }
    int snowColor() { return darkInk ? pal.snowDark : pal.snowLight; }

    /** Room under the horizon. */
    float below(boolean labels) { return Math.max(h * 0.15f, (labels ? 21 : 8) * dp); }

    // ---- The path across the sky

    float x(double progress) { return edge + (float) progress * (w - 2 * edge); }

    /** Height on the sky's dome, so the top of the arc is the true peak. Low winter arcs peak lower than high summer ones. */
    float y(double alt, double peak) {
        double reach = 0.68 + 0.32 * Math.min(1, peak / 70);
        return base - (float) (Math.max(-0.1, Math.sin(Math.toRadians(alt)) / Math.sin(Math.toRadians(Math.max(peak, 1)))) * reach) * (base - top);
    }

    /** How solid a part of the arc is, for its strength in the usual look and at its most solid. */
    float arc(float usual, float most) {
        float middle = Prefs.ARC / 100f;
        return arcClear <= middle ? usual * arcClear / middle : usual + (most - usual) * (arcClear - middle) / (1 - middle);
    }

    void arc(int body, Sky.Pass pass) {
        fill.setShader(null);
        int n = Math.max(24, Math.round(w / (9 * dp)));
        double here = pass.progress(now);
        for (int i = 0; i <= n; i++) {
            double p = i / (double) n;
            double alt = Sky.at(body, pass.rise + (long) ((pass.set - pass.rise) * p), lat, lon)[0];
            fill.setColor(alpha(ink, p < here ? arc(darkInk ? 0.85f : 0.70f, 1) : arc(darkInk ? 0.45f : 0.35f, 0.70f)));
            fill.setShadowLayer(1.5f * dp, 0, 0, shade(arc(0.35f, 0.5f)));
            c.drawCircle(x(p), y(alt, pass.peak), 1.1f * thick * dp, fill);
        }
        fill.clearShadowLayer();
    }

    /** The path of the sun or moon at the hours when rain, snow or a storm is expected: x, y and what falls. */
    float[][] expected(int body) {
        List<float[]> list = new ArrayList<float[]>();
        float last = -1e6f, gap = 15 * dp;
        for (int i = 0; showForecast && pass != null && weather != null && i < weather.hours.length; i++) {
            long t = weather.hours[i] - 30 * 60000L; // each value covers the hour before it: mark its middle
            int kind = weather.falling(i, chance);
            if (kind == Weather.NOTHING || t < now || t < pass.rise || t > pass.set) continue;
            float px = x(pass.progress(t)), py = y(Sky.at(body, t, lat, lon)[0], pass.peak);
            if (px - last < gap || bodyUp && Math.hypot(px - sunX, py - sunY) < r * 2.2f) continue;
            list.add(new float[] {px, Math.min(py, hill(px, 0, hillSize()) - 8 * dp), kind});
            last = px;
        }
        return list.toArray(new float[0][]);
    }

    /** How much of each side is taken by the theme's own scenery, as a share of the width. */
    float scenery() { return 0.03f; }
    /** How high that scenery stands over the horizon. */
    float sceneryHeight() { return 0.10f * h; }

    void mark(int kind, float x, float y) {
        float u = 4.6f * dp;
        int color = markColor(kind);
        Path p = Eggs.at(kind == Weather.STORM ? "M0.3 -1.1 L-0.62 0.2 L-0.08 0.2 L-0.3 1.1 L0.62 -0.25 L0.08 -0.25 Z"
                : kind == Weather.RAIN ? "M0 -1 Q0.72 -0.05 0.66 0.38 Q0.55 0.98 0 0.98 Q-0.55 0.98 -0.66 0.38 Q-0.72 -0.05 0 -1 Z" : "M-0.95 0 L0.95 0 M-0.48 -0.82 L0.48 0.82 M0.48 -0.82 L-0.48 0.82", x, y, u, u);
        line.setShadowLayer(2.5f * dp, 0, 0, shade(0.7f));
        fill.setShadowLayer(2.5f * dp, 0, 0, shade(0.7f));
        if (kind == Weather.SNOW) trace(p, color, 1.3f * dp); else {
            fill.setColor(color);
            c.drawPath(p, fill);
        }
        line.clearShadowLayer();
        fill.clearShadowLayer();
    }

    int markColor(int kind) {
        return kind == Weather.STORM ? (darkInk ? mix(pal.sunLow, pal.darkInk, 0.15f) : pal.sunHigh) : kind == Weather.RAIN ? (darkInk ? mix(pal.rainDark, pal.darkInk, 0.2f) : pal.rainLight) : (darkInk ? mix(pal.snowDark, pal.darkInk, 0.35f) : pal.snowLight);
    }

    // ---- Horizon

    float hill(float px, float phase, float size) {
        double u = px / (150 * dp) + phase;
        return base - size * (float) (0.5 + 0.30 * Math.sin(u * 1.7) + 0.20 * Math.sin(u * 3.1 + 1.3));
    }

    Path ridge(float phase, float size) {
        Path p = new Path();
        p.moveTo(0, hill(0, phase, size));
        for (float px = 0; px <= w + 3 * dp; px += 3 * dp) p.lineTo(px, hill(px, phase, size));
        return p;
    }

    float hillSize() { return Math.min(h * 0.085f, 15 * dp); }

    void makeHills() { // all that is above the horizon
        hills = ridge(0, hillSize());
        hills.lineTo(w + 3 * dp, 0);
        hills.lineTo(0, 0);
        hills.close();
    }

    void ground() {
        float size = hillSize();
        boolean white = weather != null && weather.snow();
        Path land = ridge(0, size);
        land.lineTo(w + 3 * dp, h);
        land.lineTo(0, h);
        land.close();
        // fades to nothing at the bottom and at both sides
        int layer = c.saveLayer(0, 0, w, h, null);
        fill.setColor(Color.BLACK);
        fill.setShader(new LinearGradient(0, base - size, 0, h, alpha(white ? pal.snowLight : pal.land, white ? 0.80f : 0.62f), alpha(white ? pal.snowLight : pal.land, 0), Shader.TileMode.CLAMP));
        c.drawPath(land, fill);
        fill.setShader(null);
        line.setColor(ink);
        line.setShadowLayer(2 * dp, 0, 0.5f * dp, shade(0.45f));
        line.setStrokeWidth(1.6f * thick * dp);
        c.drawPath(ridge(0, size), line);
        line.clearShadowLayer();
        fadeSides(0.14f);
        c.restoreToCount(layer);
    }

    /** Fades the open layer out toward both sides, so nothing ends in a hard edge on the wallpaper. */
    void fadeSides(float part) {
        Paint mask = new Paint();
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        mask.setShader(new LinearGradient(0, 0, w, 0, new int[] {0, Color.BLACK, Color.BLACK, 0}, new float[] {0, part, 1 - part, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, mask);
    }

    /** Dawn or dusk color, on the side where the sun is. */
    void glow(double[] sun) {
        float strength = (float) (1 - Math.abs(sun[0]) / 10) * 0.55f;
        float gx = sun[1] < 180 ? x(0.04) : x(0.96);
        if (strength <= 0) return;
        int layer = c.saveLayer(0, 0, w, h, null);
        c.save();
        c.scale(2.6f, 1, gx, base);
        radial(gx, base, h * 0.62f, alpha(pal.sunLow, strength), alpha(mix(pal.sunLow, pal.neonWarm, 0.5f), strength * 0.35f));
        c.restore();
        fadeSides(0.12f);
        c.restoreToCount(layer);
    }

    // ---- While neither the sun nor the moon is up

    float risingX() { return x(0.02); }

    /** How soon the next one rises: 0 from five hours ahead, 1 as it does. */
    float near() { return Math.max(0, Math.min(1, 1 - (pass.rise - now) / (5 * 3600000f))); }

    /** What is drawn on the land with has to show on it. */
    int floorInk() { return ink; }
    /** The same for the scenery at the side. */
    int sideInk() { return ink; }

    /** A faint light where it will rise, stronger as the time comes. It stands behind everything else. */
    void dawning(int body, float gx, float near) {
        int color = body == Sky.SUN ? (darkInk ? 0xFFF09A3E : 0xFFFFB05A) : darkInk ? 0xFF7E94D8 : 0xFFBFD2FF;
        float gy = hill(gx, 0, hillSize());
        int layer = c.saveLayer(0, 0, w, h, null);
        c.save();
        c.scale(1.6f, 1, gx, gy);
        radial(gx, gy, r * (1.9f + 1.1f * near), alpha(color, 0.22f + 0.30f * near), alpha(color, 0.07f + 0.10f * near));
        c.restore();
        fadeSides(0.07f);
        c.restoreToCount(layer);
    }

    /** Its disc in dashes under the horizon, and two small arrows that point up. */
    void waiting(float gx, float gy, float q, float near) {
        line.setColor(alpha(sideInk(), 0.45f + 0.25f * near));
        line.setStrokeWidth(1.4f * thick * dp);
        float k = Math.min(4.6f * dp, r * 0.35f);
        for (int i = 0; i < 2; i++) {
            float y = gy - k * (1.2f + 1.15f * i);
            Path p = new Path();
            p.moveTo(gx - k, y);
            p.lineTo(gx, y - k * 0.8f);
            p.lineTo(gx + k, y);
            c.drawPath(p, line);
        }
        if (q < 4 * dp) return; // no room under the horizon
        c.save();
        c.clipOutPath(hills);
        line.setPathEffect(new android.graphics.DashPathEffect(new float[] {2.6f * dp, 3.4f * dp}, 0));
        line.setColor(alpha(floorInk(), 0.50f + 0.25f * near));
        line.setStrokeWidth(1.2f * thick * dp);
        c.drawCircle(gx, gy + dp, q, line);
        line.setPathEffect(null);
        c.restore();
    }

    boolean inWords(float x, float y) { return words != null && Math.abs(x - words[0]) < words[2] && Math.abs(y - words[1]) < words[3]; }

    /** Rain, fog and wind leave the text free. */
    private void aroundWords() { if (words != null) c.clipOutRect(words[0] - words[2], words[1] - words[3] * 0.85f, words[0] + words[2], words[1] + words[3] * 0.85f); }

    private boolean low() { return h < 150 * dp; }

    private Paint wordPaint() {
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextSize((low() ? 13 : 15) * dp);
        t.setColor(ink);
        t.setShadowLayer(3 * dp, 0, 0, shade(0.8f));
        return t;
    }

    private float symbolSize() { return (low() ? 7 : 8.5f) * dp; }

    /** Under the top of the path. */
    float wordsY() { return base - (base - top) * (low() ? 0.48f : 0.42f); }

    float[] wordsAt() { return new float[] {w / 2, wordsY(), (wordPaint().measureText(nextText) + 3.4f * symbolSize()) / 2 + 5 * dp, (low() ? 10 : 12) * dp}; }

    /** The sun or moon half over a line, and the time it rises. */
    void words(int body) {
        float q = symbolSize(), x = words[0] - words[2] + 5 * dp + 1.2f * q, y = words[1] + 0.35f * q;
        line.setColor(ink);
        line.setStrokeWidth(1.5f * dp);
        line.setShadowLayer(3 * dp, 0, 0, shade(0.8f));
        Path p = new Path();
        if (body == Sky.SUN) {
            p.addArc(new RectF(x - 0.62f * q, y - 0.62f * q, x + 0.62f * q, y + 0.62f * q), 180, 180);
            for (int i = 0; i < 5; i++) {
                double a = Math.PI * (1 + i / 4.0);
                if (i == 0 || i == 4) continue;
                p.moveTo(x + (float) Math.cos(a) * q * 0.92f, y + (float) Math.sin(a) * q * 0.92f);
                p.lineTo(x + (float) Math.cos(a) * q * 1.25f, y + (float) Math.sin(a) * q * 1.25f);
            }
        } else {
            Path cut = new Path(), above = new Path();
            p.addCircle(x, y - 0.35f * q, q, Path.Direction.CW);
            cut.addCircle(x + 0.55f * q, y - 0.60f * q, 0.88f * q, Path.Direction.CW);
            above.addRect(x - 2 * q, y - 2 * q, x + 2 * q, y, Path.Direction.CW);
            p.op(cut, Path.Op.DIFFERENCE);
            p.op(above, Path.Op.INTERSECT);
        }
        p.moveTo(x - 1.2f * q, y);
        p.lineTo(x + 1.2f * q, y);
        c.drawPath(p, line);
        line.clearShadowLayer();
        c.drawText(nextText, x + 2.2f * q, words[1] + (low() ? 4.6f : 5.4f) * dp, wordPaint());
    }

    // ---- Sun, moon, stars

    void sun(float x, float y, double alt, double cover) {
        float t = (float) Math.max(0, Math.min(1, alt / 18));
        int core = mix(pal.sunLow, pal.sunHigh, t);
        float strong = 1 - (float) Math.max(0, cover - 40) / 100;
        if (cover > 85) core = mix(core, 0xFFF3EBD6, 0.45f); // pale through a full overcast
        radial(x, y, r * 2.3f, alpha(core, 0.55f * strong), alpha(core, 0.16f * strong));
        fill.setColor(Color.BLACK);
        fill.setShader(new LinearGradient(0, y - r, 0, y + r, mix(core, Color.WHITE, 0.35f), core, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, fill);
        fill.setShader(null);
    }

    /** The sunlit part of the moon, turned the way it hangs in the sky now. */
    Path litPart(float x, float y, float r) { return litPart(x, y, r, Sky.moonLight(now, lat, lon)); }

    static Path litPart(float x, float y, float r, double[] m) {
        float lit = (float) m[0], k = Math.abs(1 - 2 * lit) * r;
        Path p = new Path();
        p.addArc(new RectF(x - r, y - r, x + r, y + r), -90, 180);
        p.arcTo(new RectF(x - k, y - r, x + k, y + r), 90, lit > 0.5f ? 180 : -180);
        p.close();
        Matrix turn = new Matrix();
        turn.setRotate((float) m[1] - 90, x, y);
        p.transform(turn);
        return p;
    }

    void moon(float x, float y, double cover) {
        double[] m = Sky.moonLight(now, lat, lon);
        float lit = (float) m[0], strong = 1 - (float) cover / 160;
        radial(x, y, r * 2.2f, alpha(0xFFDCE6FF, 0.42f * strong * (0.4f + 0.6f * lit)), alpha(0xFFDCE6FF, 0.10f * strong));
        fill.setColor(alpha(mix(pal.far, pal.landDeep, 0.5f), 0.78f)); // the unlit side
        c.drawCircle(x, y, r, fill);
        Path p = litPart(x, y, r);
        c.save();
        fill.setColor(pal.moon);
        c.drawPath(p, fill);
        c.clipPath(p);
        fill.setColor(0x26808AA0);
        c.drawCircle(x + r * 0.35f, y - r * 0.30f, r * 0.24f, fill);
        c.drawCircle(x - r * 0.25f, y + r * 0.15f, r * 0.30f, fill);
        c.drawCircle(x + r * 0.42f, y + r * 0.42f, r * 0.15f, fill);
        c.restore();
        line.setStrokeWidth(0.8f * thick * dp);
        line.setColor(darkInk ? pal.far : 0x66F6F2E4);
        c.drawCircle(x, y, r, line);
    }

    void eye(Eye e) {
        eye(e, new int[] {0xFFB3260C, 0xFFF0641A, 0xFFFFB437}, new int[] {0xFFFFF0A8, 0xFFFFC23C, 0xFFF0701A, 0xFF9E1F08}, 0xFF1A0503, 0xFFFF7A1E);
    }

    /** Glow, three layers of fire, the burning eye and its slit. */
    void eye(Eye e, int[] fire, int[] iris, int slit, int glow) {
        radial(e.x, e.y, e.wide * 1.75f, alpha(glow, 0.62f), alpha(glow, 0.20f));
        Matrix flat = new Matrix();
        flat.setScale(1, 0.80f, e.x, e.y);
        float[] ends = {1.75f, 1.52f, 1.30f};
        for (int i = 0; i < fire.length; i++) { // hot at the eye, gone at the tips
            RadialGradient heat = new RadialGradient(e.x, e.y, e.wide * ends[i], new int[] {fire[Math.min(i + 1, 2)], fire[i], alpha(fire[i], i == 0 ? 0.45f : 0.30f)}, new float[] {0.52f, 0.72f, 1}, Shader.TileMode.CLAMP);
            heat.setLocalMatrix(flat);
            fill.setColor(Color.BLACK);
            fill.setShader(heat);
            c.drawPath(e.flames[i], fill);
        }
        RadialGradient burning = new RadialGradient(e.x, e.y, e.wide, iris, new float[] {0.08f, 0.32f, 0.62f, 1}, Shader.TileMode.CLAMP);
        fill.setShader(burning);
        c.drawPath(e.eye, fill);
        fill.setShader(null);
        trace(e.veins, alpha(iris[3], 0.50f), Math.max(0.5f * dp, e.wide * 0.018f));
        line.setShadowLayer(e.wide * 0.08f, 0, 0, iris[3]); // the lidless edge, charred rather than drawn
        trace(e.eye, alpha(iris[3], 0.75f), Math.max(0.6f * dp, e.wide * 0.022f));
        line.clearShadowLayer();
        fill.setColor(slit);
        fill.setShadowLayer(e.wide * 0.07f, 0, 0, iris[3]);
        c.drawPath(e.slit, fill);
        fill.clearShadowLayer();
    }

    void stars(float strength) {
        Random rnd = new Random(7);
        int n = Math.round(w * base / (1500 * dp * dp));
        for (int i = 0; i < n; i++) {
            float size = (0.5f + 0.8f * rnd.nextFloat() * rnd.nextFloat()) * dp;
            fill.setColor(alpha(ink, Math.max(0, strength) * (0.35f + 0.6f * rnd.nextFloat())));
            float x = rnd.nextFloat() * w, y = rnd.nextFloat() * base * 0.85f;
            if (!inWords(x, y)) c.drawCircle(x, y, size, fill);
        }
    }

    // ---- Weather

    /** Which way things blow across the view. The view faces south, so a west wind blows to the left. */
    float drift() {
        return weather == null ? 0 : (float) (Math.sin(Math.toRadians(weather.windFrom)) * Math.min(1, weather.wind / 45));
    }

    int cloudTone(int color) {
        if (weather.thunder()) color = mix(color, pal.storm, color == pal.cloudTop ? 0.45f : 0.72f);
        else if (weather.rain() || weather.snow()) color = mix(color, pal.cloudUnder, 0.35f);
        return mix(color, pal.night, 0.55f * (1 - light));
    }

    float cloudSize() { return Math.min(h * 0.27f, 50 * dp); }

    float cloudBase() { return Math.max(h * 0.20f, cloudSize() * 0.86f); }

    boolean overcast() { return clouds >= 0.6f && (cover >= 88 || cover >= 60 && (weather.rain() || weather.snow())); }

    // One fixed pattern of size, puffs, height and side step. The number of clouds follows the cloud cover and nothing else.
    private static final float[] SIZE = {1, 0.66f, 0.86f, 0.60f, 0.94f, 0.74f}, DROP = {0.10f, 0.75f, 0.35f, 0.95f, 0, 0.55f}, STEP = {-0.5f, 0.6f, -0.2f, 0.7f, -0.6f, 0.3f}, LEAN = {0.6f, -0.5f, -0.8f, 0.4f, 0.2f, -0.3f};
    private static final int[] LOBES = {5, 3, 4, 3, 5, 4};

    void backClouds(float bx, float by) {
        if (weather == null || clouds <= 0 || cover < 12 && !weather.rain() && !weather.snow()) return;
        int top = cloudTone(pal.cloudTop), under = cloudTone(pal.cloudUnder);
        float size = cloudSize(), y = cloudBase();
        if (overcast()) {
            float side = 6 * dp;
            cloud(Cloud.bank(side + size * 0.5f, w - side - size * 0.3f, y + size * 0.05f, size * 1.05f, 5), mix(top, under, 0.10f), mix(top, under, 0.60f));
            cloud(Cloud.bank(side, w - side, y + size * 0.36f, size * 0.86f, 8), top, under);
            return;
        }
        float each = (cover < 38 ? 230 : cover < 70 ? 150 : 112) / clouds * dp * Math.max(0.75f, size / (50 * dp));
        float margin = 8 * dp, clear = r * 2.7f;
        boolean across = bodyUp && by - r * 1.2f < y + size * 0.6f; // the sun or moon is at cloud height: leave it room
        float[][] spans = across ? new float[][] {{margin, bx - clear}, {bx + clear, w - margin}} : new float[][] {{margin, w - margin}};
        int k = 0;
        for (float[] span : spans) {
            float room = span[1] - span[0];
            if (room < size * 0.9f) continue;
            int n = Math.max(1, Math.round(room / each));
            float slot = room / n;
            for (int i = 0; i < n; i++, k++) {
                int q = k % SIZE.length;
                float s = Math.min(size * SIZE[q], slot * 0.86f / (0.45f + 0.24f * LOBES[q]));
                Cloud made = Cloud.single(0, y + size * 0.30f * DROP[q], s, LOBES[q], LEAN[q]);
                float slack = (slot - (made.right - made.left)) / 2;
                cloud(Cloud.single(span[0] + slot * (i + 0.5f) + slack * 0.8f * STEP[q], y + size * 0.30f * DROP[q], s, LOBES[q], LEAN[q]), top, under);
            }
        }
    }

    void cloud(Cloud k, int bright, int under) {
        if (darkInk) under = mix(under, pal.far, 0.18f); // enough tone to stand off a pale sky
        fill.setColor(Color.BLACK); // the paint's own alpha would thin the shader
        fill.setShader(new LinearGradient(0, k.top, 0, k.bottom, alpha(bright, 0.97f), alpha(under, 0.97f), Shader.TileMode.CLAMP));
        fill.setShadowLayer(3 * dp, 0, 1 * dp, 0x40101828);
        c.drawPath(k.path(), fill);
        fill.clearShadowLayer();
        fill.setShader(null);
    }

    void rain() {
        int strength = weather.strength();
        boolean drizzle = weather.code <= 57, ice = weather.freezing();
        float from = h * 0.36f, slant = drift() * 0.75f, len = (drizzle ? 5 : 8 + 2 * strength) * dp;
        int color = rainColor();
        Random rnd = new Random(11);
        float gap = (drizzle ? 13 : 15 - 3 * strength) * dp;
        line.setStrokeWidth((drizzle ? 1.1f : 1.2f + 0.2f * strength) * dp);
        line.setShadowLayer(1.5f * dp, 0, 0, shade(0.30f));
        for (float px = -h * 0.4f; px < w + h * 0.4f; px += gap) {
            float y = from + rnd.nextFloat() * (base - from), x = px + rnd.nextFloat() * gap;
            line.setColor(alpha(color, 0.55f + 0.4f * rnd.nextFloat()));
            c.drawLine(x, y, x + slant * len, y + len, line);
            if (strength > 1 || drizzle) {
                y = from + rnd.nextFloat() * (base - from);
                c.drawLine(x + gap / 2, y, x + gap / 2 + slant * len, y + len, line);
            }
            if (ice && rnd.nextFloat() < 0.55f) {
                fill.setColor(0xF0F2FCFF);
                c.drawCircle(x + gap * 0.6f, from + rnd.nextFloat() * (base - from), 1.5f * dp, fill);
            }
        }
        line.clearShadowLayer();
    }

    void snow() {
        int strength = weather.strength();
        float from = h * 0.34f, area = w * (base - from) / (dp * dp);
        Random rnd = new Random(23);
        int n = Math.round(area / (620 - 160 * strength));
        for (int i = 0; i < n; i++) {
            float x = rnd.nextFloat() * w, y = from + rnd.nextFloat() * (base - from), s = (1.1f + 1.3f * rnd.nextFloat()) * flake * dp;
            int color = alpha(snowColor(), 0.6f + 0.4f * rnd.nextFloat());
            if (i % 5 == 0) {
                line.setColor(color);
                line.setStrokeWidth(0.9f * dp);
                line.setShadowLayer(1.5f * dp, 0, 0, shade(0.35f));
                float a = rnd.nextFloat() * 60, q = 3.6f * (0.4f + 0.6f * flake) * dp;
                for (int k = 0; k < 3; k++) {
                    double t = Math.toRadians(a + 60 * k);
                    float ex = q * (float) Math.cos(t), ey = q * (float) Math.sin(t);
                    c.drawLine(x - ex, y - ey, x + ex, y + ey, line);
                }
                line.clearShadowLayer();
            } else {
                fill.setColor(color);
                fill.setShadowLayer(1.5f * dp, 0, 0, shade(0.35f));
                c.drawCircle(x, y, s, fill);
                fill.clearShadowLayer();
            }
        }
    }

    // Lightning in units of its own height: a main channel and two forks, each point {x, y, half width}.
    static final float[][][] BOLT = {
            {{0.02f, 0, 0.020f}, {-0.05f, 0.13f, 0.019f}, {0.03f, 0.19f, 0.018f}, {-0.06f, 0.36f, 0.016f}, {-0.01f, 0.41f, 0.015f}, {-0.10f, 0.60f, 0.012f}, {-0.03f, 0.66f, 0.010f}, {-0.09f, 0.84f, 0.007f}, {-0.07f, 1, 0.001f}},
            {{0.02f, 0.19f, 0.012f}, {0.11f, 0.31f, 0.010f}, {0.09f, 0.37f, 0.008f}, {0.19f, 0.52f, 0.006f}, {0.18f, 0.64f, 0.001f}},
            {{-0.095f, 0.59f, 0.008f}, {-0.18f, 0.70f, 0.006f}, {-0.17f, 0.75f, 0.005f}, {-0.23f, 0.88f, 0.001f}}};

    float[] boltPlaces(float bx) {
        float[] at = w > 2.6f * h ? new float[] {0.30f, 0.66f} : new float[] {bx < w / 2 ? 0.68f : 0.32f};
        for (int i = 0; i < at.length; i++) {
            at[i] *= w;
            if (Math.abs(at[i] - bx) < r * 3.5f) at[i] = bx + (at[i] < bx ? -3.5f : 3.5f) * r;
            if (words != null && Math.abs(at[i] - words[0]) < words[2] + 0.28f * (base - top)) at[i] = words[0] + (at[i] < words[0] ? -1 : 1) * (words[2] + 0.28f * (base - top));
        }
        return at;
    }

    float boltFrom() { return cloudBase() + cloudSize() * 0.28f; }

    void bolts(float bx) {
        float from = boltFrom(), tall = (base - from) * 0.90f, thick = Math.max(0.9f * dp, Math.min(1.5f * dp, 0.020f * tall)) / (0.020f * tall);
        int i = 0;
        for (float x : boltPlaces(bx)) {
            Path all = new Path();
            float flip = i++ % 2 == 0 ? 1 : -1;
            for (float[][] part : BOLT) {
                Path p = new Path();
                for (int k = 0; k < part.length; k++) {
                    float px = x + flip * part[k][0] * tall - part[k][2] * thick * tall, py = from + part[k][1] * tall;
                    if (k == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                for (int k = part.length - 1; k >= 0; k--) p.lineTo(x + flip * part[k][0] * tall + part[k][2] * thick * tall, from + part[k][1] * tall);
                p.close();
                all.op(p, Path.Op.UNION);
            }
            bolt(all, x, from, tall);
        }
    }

    void bolt(Path p, float x, float from, float tall) {
        radial(x - tall * 0.03f, from + tall * 0.45f, tall * 0.55f, alpha(pal.sunHigh, 0.34f), alpha(pal.sunHigh, 0.10f));
        fill.setColor(darkInk ? 0xFFF3C04A : 0xFFFFF6DC);
        fill.setShadowLayer(4 * dp, 0, 0, pal.sunHigh);
        c.drawPath(p, fill);
        fill.clearShadowLayer();
        if (!darkInk) return;
        line.setColor(0xFFA8690F); // an edge, so that it holds on a pale sky
        line.setStrokeWidth(0.6f * dp);
        c.drawPath(p, line);
    }

    void fog() {
        int mist = darkInk ? mix(ink, pal.cloudUnder, 0.80f) : ink;
        Random rnd = new Random(5);
        float lift = Math.min(h * 0.11f, 15 * dp);
        line.setShadowLayer(2 * dp, 0, 0, shade(0.22f));
        for (int i = 0; i < 4; i++) {
            float y = base + lift * 0.3f - i * lift, from = w * (0.04f + 0.16f * rnd.nextFloat()), to = w * (0.80f + 0.16f * rnd.nextFloat());
            line.setStrokeWidth(Math.min(5 * dp, lift * 0.42f));
            line.setShader(new LinearGradient(from, 0, to, 0, new int[] {alpha(mist, 0), alpha(mist, 0.62f - 0.09f * i), alpha(mist, 0.62f - 0.09f * i), alpha(mist, 0)},
                    new float[] {0, 0.25f, 0.75f, 1}, Shader.TileMode.CLAMP));
            Path p = new Path();
            p.moveTo(from, y);
            for (float x = from; x < to; x += 4 * dp) p.lineTo(x, y + (float) Math.sin(x / (34 * dp) + i * 2) * lift * 0.14f);
            c.drawPath(p, line);
        }
        line.setShader(null);
        line.clearShadowLayer();
    }

    /** Long strokes with a curl at the end that points where the wind blows. */
    void wind() {
        float way = drift() < 0 ? -1 : 1, len = Math.min(w * 0.26f, 120 * dp), curl = Math.min(h * 0.055f, 8 * dp);
        float[][] at = {{0.30f, 0.50f, 1}, {0.68f, 0.60f, 0.8f}, {0.46f, 0.72f, 0.6f}};
        line.setStrokeWidth(1.7f * thick * dp);
        line.setShadowLayer(2 * dp, 0, 0, shade(0.40f));
        for (float[] a : at) {
            float x = w * a[0], y = h * a[1], half = len * a[2] / 2, end = x + way * half;
            line.setShader(new LinearGradient(x - way * half, 0, end, 0, alpha(ink, 0), alpha(ink, 0.92f), Shader.TileMode.CLAMP));
            Path p = new Path();
            p.moveTo(x - way * half, y);
            p.quadTo(x - way * half * 0.4f, y + curl * 0.5f, end, y);
            RectF loop = new RectF(end - curl, y - 2 * curl, end + curl, y);
            p.arcTo(loop, 90, -way * 230);
            c.drawPath(p, line);
        }
        line.setShader(null);
        line.clearShadowLayer();
    }

    // ---- What the Easter eggs are drawn with; each theme has its own hand

    int farColor() { return darkInk ? mix(pal.far, pal.cloudUnder, 0.25f) : pal.far; }
    int nearColor() { return pal.near; }

    private int eggLayer;

    /** Everything an Easter egg draws goes between these two, so that it can be made fainter as a whole. */
    void eggBegins() { eggLayer = eggClear >= 0.75f ? c.save() : c.saveLayerAlpha(0, 0, w, h, Math.round(255 * eggClear / 0.75f)); }
    void eggEnds() { c.restoreToCount(eggLayer); }

    /** Only pixel art has these: drawings made cell by cell. Its bottom row stands at y, its middle column at x. */
    boolean sprite(String[] rows, float x, float y) { return false; }

    /** Where the light comes from, seen from x, y. */
    float[] toLight(float x, float y) {
        float dx = bodyUp ? sunX - x : -0.4f, dy = bodyUp ? sunY - y : -1, d = Math.max(0.001f, (float) Math.hypot(dx, dy));
        return new float[] {dx / d, dy / d};
    }

    /** A solid body: shaded away from the sun or moon, with a thin lit edge toward it. */
    void model(Path p, int color, int rim) {
        RectF b = new RectF();
        p.computeBounds(b, true);
        float[] l = toLight(b.centerX(), b.centerY());
        float reach = Math.max(1, Math.abs(l[0]) * b.width() / 2 + Math.abs(l[1]) * b.height() / 2);
        fill.setColor(Color.BLACK);
        fill.setShader(new LinearGradient(b.centerX() + l[0] * reach, b.centerY() + l[1] * reach, b.centerX() - l[0] * reach, b.centerY() - l[1] * reach,
                mix(color, rim, 0.30f), mix(color, darkInk ? pal.darkInk : pal.landDark, 0.45f), Shader.TileMode.CLAMP));
        c.drawPath(p, fill);
        fill.setShader(null);
        Path away = new Path(p), lit = new Path(p);
        away.offset(-l[0] * 0.65f * dp, -l[1] * 0.65f * dp);
        lit.op(away, Path.Op.DIFFERENCE);
        fill.setColor(alpha(rim, 0.9f));
        c.drawPath(lit, fill);
    }

    Canvas canvas() { return c; }

    /** Something far away: solid at its top and fading toward its foot. */
    void mist(Path p, int color, float strength) {
        RectF b = new RectF();
        p.computeBounds(b, true);
        fill.setColor(Color.BLACK);
        fill.setShader(new LinearGradient(0, b.top, 0, b.bottom, alpha(color, strength), alpha(color, strength * 0.45f), Shader.TileMode.CLAMP));
        c.drawPath(p, fill);
        fill.setShader(null);
    }

    int rimColor() { return darkInk ? pal.cloudTop : pal.lightInk; }

    /** A silhouette large enough to carry the theme's outline. */
    void shape(Path p, int color) {
        fill.setColor(color);
        c.drawPath(p, fill);
    }

    /** A small silhouette: always solid. */
    void solid(Path p, int color) {
        fill.setColor(color);
        c.drawPath(p, fill);
    }

    void trace(Path p, int color, float width) {
        line.setColor(color);
        line.setStrokeWidth(width);
        c.drawPath(p, line);
    }

    void lamp(float x, float y, float size, int color) {
        radial(x, y, size * 3.2f, alpha(color, 0.65f), alpha(color, 0.18f));
        fill.setColor(mix(color, Color.WHITE, 0.35f));
        c.drawCircle(x, y, size, fill);
    }

    void labelPaint(Paint t) {
        t.setColor(ink);
        t.setShadowLayer(3 * dp, 0, 0, shade(0.8f));
    }

    void labels() {
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextSize(12 * dp);
        labelPaint(t);
        float y = h - 5 * dp;
        if (riseText != null) {
            c.drawText(riseText, 14 * dp, y, t);
            t.setTextAlign(Paint.Align.RIGHT);
            c.drawText(setText, w - 14 * dp, y, t);
        }
        if (tempText == null) return;
        t.setTextAlign(Paint.Align.CENTER);
        c.drawText(tempText, w / 2, y, t);
    }

    // ---- Paint helpers

    void radial(float x, float y, float radius, int inner, int middle) {
        fill.setColor(Color.BLACK);
        fill.setShader(new RadialGradient(x, y, radius, new int[] {inner, middle, alpha(middle, 0)}, new float[] {0, 0.55f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, radius, fill);
        fill.setShader(null);
    }

    int shade(float a) { return alpha(darkInk ? Color.WHITE : Color.BLACK, a); }

    static int alpha(int color, float a) { return color & 0xFFFFFF | Math.round(255 * Math.max(0, Math.min(1, a))) << 24; }

    static int mix(int a, int b, float t) {
        return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t), Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
}
