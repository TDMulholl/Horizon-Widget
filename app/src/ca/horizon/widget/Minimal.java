package ca.horizon.widget;

import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import java.util.Random;

/** One colour, thin outlines, flat horizon. Shapes in front cut out what is behind them. */
class Minimal extends Scene {
    private final Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
    { flake = 0.65f; cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR)); }

    @Override int inkColor() { return darkInk ? pal.darkInk : pal.lightInk; }
    @Override int rainColor() { return ink; }
    @Override int snowColor() { return ink; }
    @Override float hill(float px, float phase, float size) { return base; }

    private void pen(float width, float strength) {
        line.setStrokeWidth(width * thick * dp);
        line.setColor(alpha(ink, strength));
    }

    private void outline(Path p, float width) {
        c.drawPath(p, cut);
        pen(width, 1);
        line.setShadowLayer(1.5f * dp, 0, 0, shade(0.35f));
        c.drawPath(p, line);
        line.clearShadowLayer();
    }

    @Override void ground() {
        line.setShadowLayer(1.5f * dp, 0, 0, shade(0.35f));
        pen(1.5f, 1);
        c.drawLine(4 * dp, base, w - 4 * dp, base, line);
        line.clearShadowLayer();
    }

    @Override void glow(double[] sun) { }

    /** No light here, only two thin rings that open as the time comes. */
    @Override void dawning(int body, float gx, float near) {
        for (int i = 0; i < 2; i++) {
            pen(0.9f, (0.20f + 0.20f * near) * (1 - 0.4f * i));
            c.drawCircle(gx, base, r * (1.15f + 0.35f * near) * (1 + 0.5f * i), line);
        }
    }

    @Override void arc(int body, Sky.Pass pass) {
        double here = pass.progress(now);
        int n = 120;
        Path past = new Path(), next = new Path();
        for (int i = 0; i <= n; i++) {
            double p = i / (double) n;
            float px = x(p), py = y(Sky.at(body, pass.rise + (long) ((pass.set - pass.rise) * p), lat, lon)[0], pass.peak);
            Path at = p <= here ? past : next;
            if (at.isEmpty()) at.moveTo(px, py); else at.lineTo(px, py);
        }
        pen(1.1f, arc(0.65f, 1));
        c.drawPath(past, line);
        pen(1.1f, arc(0.30f, 0.65f));
        c.drawPath(next, line);
    }

    @Override void sun(float x, float y, double alt, double cover) {
        Path p = new Path();
        p.addCircle(x, y, r * 0.95f, Path.Direction.CW);
        c.drawCircle(x, y, r * 1.25f, cut);
        outline(p, 1.7f);
    }

    @Override void eye(Eye e) {
        outline(e.flames[0], 1.3f);
        outline(e.eye, 1.6f);
        fill.setColor(ink);
        c.drawPath(e.slit, fill);
    }


    @Override void moon(float x, float y, double cover) {
        c.drawCircle(x, y, r * 1.25f, cut);
        Path p = new Path();
        p.addCircle(x, y, r * 0.95f, Path.Direction.CW);
        outline(p, 1.2f);
        fill.setColor(ink);
        Path lit = litPart(x, y, r * 0.95f);
        if (darkInk) p.op(lit, Path.Op.DIFFERENCE); // dark ink fills the dark side, so the phase reads right
        c.drawPath(darkInk ? p : lit, fill);
    }

    @Override void stars(float strength) {
        Random rnd = new Random(7);
        fill.setColor(alpha(ink, 0.75f * Math.max(0, strength)));
        int n = Math.round(w * base / (4200 * dp * dp));
        for (int i = 0; i < n; i++) {
            float x = rnd.nextFloat() * w, y = rnd.nextFloat() * base * 0.8f;
            if (!inWords(x, y)) c.drawCircle(x, y, 0.9f * dp, fill);
        }
    }

    @Override void cloud(Cloud k, int bright, int under) { outline(k.path(), 1.4f); }

    @Override void bolt(Path p, float x, float from, float tall) {
        fill.setColor(ink);
        c.drawPath(p, fill);
    }

    @Override int farColor() { return ink; }
    @Override int nearColor() { return ink; }
    @Override void shape(Path p, int color) { outline(p, 1); }
    @Override void model(Path p, int color, int rim) { outline(p, 0.9f); }
    @Override void mist(Path p, int color, float strength) { outline(p, 0.9f); }
    @Override int markColor(int kind) { return ink; }
    @Override void solid(Path p, int color) { if (color == ink) super.solid(p, ink); else trace(p, ink, 0.9f * dp); }
    @Override void trace(Path p, int color, float width) { super.trace(p, ink, Math.min(width, 1.2f * dp)); }

    @Override void lamp(float x, float y, float size, int color) {
        fill.setColor(ink);
        c.drawCircle(x, y, size * 0.8f, fill);
    }

    @Override void fog() {
        float gap = Math.min(h * 0.10f, 13 * dp);
        pen(1.5f, 0.85f);
        for (int i = 0; i < 3; i++) {
            float y = base - gap * (i + 1), half = w * (0.36f - 0.07f * i), mid = w * (0.5f + (i % 2 == 0 ? -0.04f : 0.05f));
            c.drawLine(mid - half, y, mid + half * 0.35f, y, line);
            c.drawLine(mid + half * 0.50f, y, mid + half, y, line);
        }
    }
}
