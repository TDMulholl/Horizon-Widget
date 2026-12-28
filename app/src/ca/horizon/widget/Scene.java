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
import java.util.Random;

/** Draws the widget at any size. Everything not drawn stays transparent. This class is the Classic theme; the others override its parts. */
class Scene {
    static final String[] THEMES = {"Classic", "Synthwave", "Minimalist", "Pixel art"};

    static Scene theme(int index) {
        switch (index) {
            case 1: return new Synthwave();
            case 2: return new Minimal();
            case 3: return new Pixel();
            default: return new Scene();
        }
    }

    // What to show
    long now;
    double lat, lon;
    Weather weather; // null: only the sky
    boolean darkInk; // for bright wallpapers
    String riseText, setText, tempText; // null: no labels

    Canvas c;
    float w, h, dp, base, top, r, edge;
    int ink;
    float flake = 1; // size of snow
    float light; // 0 at night, 1 by day
    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    Path hills;

    void draw(Canvas canvas, int width, int height, float density) {
        c = canvas; w = width; h = height; dp = density;
        ink = inkColor();
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        boolean labels = riseText != null;
        base = h - below(labels);
        r = Math.max(8 * dp, Math.min(24 * dp, h * 0.115f));
        top = r * 2.2f;
        edge = r + 10 * dp;

        double[] sun = Sky.at(Sky.SUN, now, lat, lon);
        boolean day = Sky.isUp(Sky.SUN, now, lat, lon);
        int body = day ? Sky.SUN : Sky.MOON;
        Sky.Pass pass = Sky.pass(body, now, lat, lon);
        boolean up = day || Sky.isUp(Sky.MOON, now, lat, lon);
        double cover = weather == null ? 0 : weather.cloud;
        light = (float) Math.max(0, Math.min(1, (sun[0] + 6) / 12)); // 0 at night, 1 by day

        float bx = w / 2, by = top;
        if (pass != null) {
            bx = x(pass.progress(now));
            by = y(Sky.at(body, now, lat, lon)[0], pass.peak);
        }

        makeHills();
        c.save();
        c.clipPath(hills);
        if (light < 0.5f) stars((1 - light * 2) * (float) (1 - cover / 115));
        if (sun[0] < 10 && sun[0] > -9) glow(sun);
        if (pass != null) arc(body, pass);
        c.restore();

        clouds(cover, false, bx, by);
        if (up) {
            c.save();
            c.clipPath(hills);
            if (day) sun(bx, by, sun[0], cover); else moon(bx, by, cover);
            c.restore();
        }
        c.save();
        c.clipPath(hills);
        if (weather != null) {
            if (weather.thunder()) bolts(bx);
            if (weather.rain()) rain();
            if (weather.snow()) snow();
        }
        c.restore();
        clouds(cover, up, bx, by);
        ground();
        if (weather != null) {
            if (weather.fog()) fog();
            if (weather.windy()) wind();
        }
        if (labels) labels();
    }

    int inkColor() { return darkInk ? 0xFF1C2733 : Color.WHITE; }
    int rainColor() { return darkInk ? 0xFF2F6FB5 : weather.freezing() ? 0xFFC8F2FF : 0xFF9CCBFF; }
    int snowColor() { return darkInk ? 0xFF6F93B8 : Color.WHITE; }

    /** Room under the horizon. */
    float below(boolean labels) { return Math.max(h * 0.15f, (labels ? 21 : 8) * dp); }

    // ---- The path across the sky

    float x(double progress) { return edge + (float) progress * (w - 2 * edge); }

    /** Height on the sky's dome, so the top of the arc is the true peak. Low winter arcs peak lower than high summer ones. */
    float y(double alt, double peak) {
        double reach = 0.68 + 0.32 * Math.min(1, peak / 70);
        return base - (float) (Math.max(-0.1, Math.sin(Math.toRadians(alt)) / Math.sin(Math.toRadians(Math.max(peak, 1)))) * reach) * (base - top);
    }

    void arc(int body, Sky.Pass pass) {
        fill.setShader(null);
        int n = Math.max(24, Math.round(w / (9 * dp)));
        double here = pass.progress(now);
        for (int i = 0; i <= n; i++) {
            double p = i / (double) n;
            double alt = Sky.at(body, pass.rise + (long) ((pass.set - pass.rise) * p), lat, lon)[0];
            fill.setColor(alpha(ink, p < here ? (darkInk ? 0.85f : 0.70f) : (darkInk ? 0.45f : 0.35f)));
            fill.setShadowLayer(1.5f * dp, 0, 0, shade(0.35f));
            c.drawCircle(x(p), y(alt, pass.peak), 1.1f * dp, fill);
        }
        fill.clearShadowLayer();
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
        fill.setShader(new LinearGradient(0, base - size, 0, h, alpha(white ? Color.WHITE : ink, white ? 0.60f : 0.20f), alpha(ink, 0), Shader.TileMode.CLAMP));
        c.drawPath(land, fill);
        fill.setShader(null);
        line.setColor(ink);
        line.setShadowLayer(2 * dp, 0, 0.5f * dp, shade(0.45f));
        line.setStrokeWidth(1.6f * dp);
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
        radial(gx, base, h * 0.62f, alpha(0xFFFF9A5A, strength), alpha(0xFFFF6F91, strength * 0.35f));
        c.restore();
        fadeSides(0.12f);
        c.restoreToCount(layer);
    }

    // ---- Sun, moon, stars

    void sun(float x, float y, double alt, double cover) {
        float t = (float) Math.max(0, Math.min(1, alt / 18));
        int core = mix(0xFFFF8A45, 0xFFFFD257, t);
        float strong = 1 - (float) Math.max(0, cover - 40) / 100;
        if (cover > 85) core = mix(core, 0xFFF3EBD6, 0.45f); // pale through a full overcast
        radial(x, y, r * 2.3f, alpha(core, 0.55f * strong), alpha(core, 0.16f * strong));
        fill.setColor(Color.BLACK);
        fill.setShader(new LinearGradient(0, y - r, 0, y + r, mix(core, Color.WHITE, 0.35f), core, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, fill);
        fill.setShader(null);
    }

    /** The sunlit part of the moon, turned the way it hangs in the sky now. */
    Path litPart(float x, float y, float r) {
        double[] m = Sky.moonLight(now, lat, lon);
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
        fill.setColor(0xB03A4560); // the unlit side
        c.drawCircle(x, y, r, fill);
        Path p = litPart(x, y, r);
        c.save();
        fill.setColor(0xFFF6F2E4);
        c.drawPath(p, fill);
        c.clipPath(p);
        fill.setColor(0x26808AA0);
        c.drawCircle(x + r * 0.35f, y - r * 0.30f, r * 0.24f, fill);
        c.drawCircle(x - r * 0.25f, y + r * 0.15f, r * 0.30f, fill);
        c.drawCircle(x + r * 0.42f, y + r * 0.42f, r * 0.15f, fill);
        c.restore();
        line.setStrokeWidth(0.8f * dp);
        line.setColor(darkInk ? 0xFF4A5A78 : 0x66F6F2E4);
        c.drawCircle(x, y, r, line);
    }

    void stars(float strength) {
        Random rnd = new Random(7);
        int n = Math.round(w * base / (1500 * dp * dp));
        for (int i = 0; i < n; i++) {
            float size = (0.5f + 0.8f * rnd.nextFloat() * rnd.nextFloat()) * dp;
            fill.setColor(alpha(ink, Math.max(0, strength) * (0.35f + 0.6f * rnd.nextFloat())));
            c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * base * 0.85f, size, fill);
        }
    }

    // ---- Weather

    /** Which way things blow across the view. The view faces south, so a west wind blows to the left. */
    float drift() {
        return weather == null ? 0 : (float) (Math.sin(Math.toRadians(weather.windFrom)) * Math.min(1, weather.wind / 45));
    }

    void clouds(double cover, boolean front, float bx, float by) {
        if (weather == null || cover < 12 && !weather.rain() && !weather.snow()) return;
        boolean wet = weather.rain() || weather.snow();
        boolean storm = weather.thunder();
        int bright = mix(0xFF8E9BB3, wet ? 0xFFDDE4EC : 0xFFFFFFFF, 0.25f + 0.75f * light);
        int under = mix(0xFF55617A, wet ? 0xFF93A1B3 : 0xFFC9D6E4, 0.25f + 0.75f * light);
        if (storm) { bright = mix(bright, 0xFF59647A, 0.55f); under = mix(under, 0xFF363F55, 0.65f); }
        float size = Math.min(h * 0.30f, 58 * dp);
        if (front) { // one cloud tucked under the sun or moon, never over its middle
            if (cover < 35) return;
            float s = r * 1.55f;
            cloud(bx + (bx < w / 2 ? 1 : -1) * r * 0.95f, Math.min(by + r * 1.05f, base - hillSize()), s, bright, under, 0.95f);
            return;
        }
        Random rnd = new Random(now / (3 * 3600000L));
        double full = wet ? Math.max(cover, 75) : cover;
        int n = Math.max(1, (int) Math.round(full / 100 * w / (size * (full > 85 ? 1.05 : 1.7))));
        float slot = w / n;
        for (int i = 0; i < n; i++) {
            float s = size * (0.72f + 0.38f * rnd.nextFloat());
            float cx = slot * (i + 0.5f) + slot * 0.45f * (rnd.nextFloat() - 0.5f);
            cx = Math.max(s * 0.95f, Math.min(w - s * 0.95f, cx));
            float cy = h * 0.21f + s * 0.36f + h * 0.10f * rnd.nextFloat();
            cloud(cx, cy, s, bright, under, 0.94f);
        }
    }

    /** cy is the flat underside. */
    Path cloudShape(float cx, float cy, float s) {
        Path p = new Path();
        p.addRoundRect(new RectF(cx - s * 0.88f, cy - s * 0.34f, cx + s * 0.88f, cy), s * 0.17f, s * 0.17f, Path.Direction.CW);
        puff(p, cx - s * 0.42f, cy - s * 0.34f, s * 0.25f);
        puff(p, cx - s * 0.02f, cy - s * 0.44f, s * 0.36f);
        puff(p, cx + s * 0.42f, cy - s * 0.30f, s * 0.24f);
        return p;
    }

    void cloud(float cx, float cy, float s, int bright, int under, float strength) {
        Path p = cloudShape(cx, cy, s);
        if (darkInk) { // enough tone to stand off a pale sky
            bright = mix(bright, 0xFFB4C2D3, 0.40f);
            under = mix(under, 0xFF7088A6, 0.55f);
        }
        fill.setColor(Color.BLACK); // the paint's own alpha would thin the shader
        fill.setShader(new LinearGradient(0, cy - s * 0.8f, 0, cy, alpha(bright, strength), alpha(under, strength), Shader.TileMode.CLAMP));
        fill.setShadowLayer(3 * dp, 0, 1 * dp, 0x38101828);
        c.drawPath(p, fill);
        fill.clearShadowLayer();
        fill.setShader(null);
    }

    static void puff(Path p, float x, float y, float r) {
        Path q = new Path();
        q.addCircle(x, y, r, Path.Direction.CW);
        p.op(q, Path.Op.UNION);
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

    void bolts(float bx) {
        float s = Math.min(h * 0.40f, 60 * dp), y = h * 0.36f;
        float[] at = w > 480 * dp ? new float[] {0.24f, 0.71f} : new float[] {bx < w / 2 ? 0.74f : 0.27f};
        for (float f : at) {
            float x = w * f;
            if (Math.abs(x - bx) < r * 4) x = bx + (x < bx ? -4 : 4) * r; // clear of the sun or moon
            Path p = new Path();
            p.moveTo(x + s * 0.10f, y);
            p.lineTo(x - s * 0.20f, y + s * 0.52f);
            p.lineTo(x - s * 0.01f, y + s * 0.52f);
            p.lineTo(x - s * 0.12f, y + s);
            p.lineTo(x + s * 0.24f, y + s * 0.36f);
            p.lineTo(x + s * 0.05f, y + s * 0.36f);
            p.lineTo(x + s * 0.24f, y);
            p.close();
            boltGlow(x, y + s * 0.4f, s * 0.9f);
            bolt(p);
        }
    }

    void boltGlow(float x, float y, float radius) { radial(x, y, radius, 0x66FFE27A, 0x18FFE27A); }

    void bolt(Path p) {
        fill.setColor(0xFFFFDD66);
        c.drawPath(p, fill);
        if (!darkInk) return;
        line.setColor(0xFFC98A12);
        line.setStrokeWidth(1.1f * dp);
        c.drawPath(p, line);
    }

    void fog() {
        int mist = darkInk ? mix(ink, 0xFF9FB2C8, 0.75f) : ink;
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
        line.setStrokeWidth(1.7f * dp);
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
        c.drawText(riseText, 14 * dp, y, t);
        t.setTextAlign(Paint.Align.RIGHT);
        c.drawText(setText, w - 14 * dp, y, t);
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
