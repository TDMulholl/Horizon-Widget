package ca.horizon.widget;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** What the illustrated themes share: a land with things standing on it, that goes dark with the sky. */
abstract class Storybook extends Scene {
    /** The land and all that stands on it. */
    abstract void land();
    abstract void puff(Cloud k);

    boolean labelled() { return riseText != null || tempText != null; }
    boolean wide() { return w > 3 * h; }

    /** The colour that daylight colours are multiplied by at night. */
    int dark() { return 0xFF8C9ED1; }

    private int dusk() {
        if (light > 0.98f || dark() == Color.WHITE) return c.save();
        Paint p = new Paint();
        p.setColorFilter(new LightingColorFilter(mix(dark(), Color.WHITE, light), 0));
        return c.saveLayer(0, 0, w, h, p);
    }

    @Override void ground() {
        int layer = dusk();
        c.clipPath(panel());
        land();
        c.restoreToCount(layer);
    }

    @Override void cloud(Cloud k, int bright, int under) {
        int layer = dusk();
        puff(k);
        c.restoreToCount(layer);
    }

    // ---- Shapes

    static Path at(String d, float x, float y, float u) { return Eggs.at(d, x, y, u, u); }

    static Path circle(float x, float y, float radius) {
        Path p = new Path();
        p.addCircle(x, y, radius, Path.Direction.CW);
        return p;
    }

    static Path box(float left, float top, float right, float bottom) {
        Path p = new Path();
        p.addRect(left, top, right, bottom, Path.Direction.CW);
        return p;
    }

    /** The whole widget with its two lower corners rounded. */
    private Path panel() {
        Path p = new Path();
        float round = Math.min(16 * dp, (h - base) * 0.6f);
        p.addRoundRect(new RectF(0, 0, w, h), new float[] {0, 0, 0, 0, round, round, round, round}, Path.Direction.CW);
        return p;
    }

    /** Everything under a rolling line, which lies lower than the horizon by the given amount. */
    Path under(float phase, float size, float lower) {
        Path p = new Path();
        p.moveTo(-3 * dp, hill(0, phase, size) + lower);
        for (float x = 0; x <= w + 3 * dp; x += 2 * dp) p.lineTo(x, hill(x, phase, size) + lower);
        p.lineTo(w + 3 * dp, h + 3 * dp);
        p.lineTo(-3 * dp, h + 3 * dp);
        p.close();
        return p;
    }

    void gradient(Path p, float from, float to, int... colors) {
        fill.setColor(Color.BLACK);
        fill.setShader(new LinearGradient(0, from, 0, to, colors, null, Shader.TileMode.CLAMP));
        c.drawPath(p, fill);
        fill.setShader(null);
    }

    interface Bead { void draw(float x, float y, boolean past, int number); }

    /** Steps along the path of the sun or moon, evenly spaced on the canvas. */
    void along(int body, Sky.Pass pass, float gap, Bead bead) {
        double here = pass.progress(now);
        float lastX = -1e6f, lastY = 0;
        int number = 0;
        for (int i = 0; i <= 600; i++) {
            double p = i / 600.0;
            float px = x(p), py = y(Sky.at(body, pass.rise + (long) ((pass.set - pass.rise) * p), lat, lon)[0], pass.peak);
            if (Math.hypot(px - lastX, py - lastY) < gap) continue;
            lastX = px;
            lastY = py;
            bead.draw(px, py, p <= here, number++);
        }
    }
}
