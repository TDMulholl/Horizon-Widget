package ca.horizon.widget;

import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.util.Random;

/** The medieval theme: everything is stitched in wool, over a linen border. */
class Tapestry extends Storybook {
    private static final int NAVY = 0xFF26364A, RUST = 0xFFA6452C, OCHRE = 0xFFCF9A3A, SAGE = 0xFF6D8156, TEAL = 0xFF3D6E6E, LINEN = 0xFFE6D8B8, SNOW = 0xFFEDEBE2, GREY = 0xFF7D8C93;

    @Override int inkColor() { return darkInk ? NAVY : LINEN; }
    @Override int rainColor() { return darkInk ? TEAL : 0xFF9CC7C2; }
    @Override int snowColor() { return darkInk ? 0xFF6F8794 : 0xFFF6F1E2; }
    @Override float below(boolean labels) { return Math.max(h * 0.27f, (labels ? 30 : 14) * dp); }
    @Override float scenery() { return wide() ? 0.17f : 0.28f; }
    @Override float sceneryHeight() { return 0.26f * h; }

    // ---- Stitches

    private float fine = 1; // thinner cords round small things

    /** Wool laid in short stitches across a shape, with a corded edge. */
    private void wool(Path p, int color, float angle, int edge) {
        RectF b = new RectF();
        p.computeBounds(b, true);
        fill.setColor(color);
        c.drawPath(p, fill);
        c.save();
        c.clipPath(p);
        c.rotate(angle, b.centerX(), b.centerY());
        float reach = (float) Math.hypot(b.width(), b.height()) / 2, tall = Math.abs(angle) < 5 ? b.height() / 2 + 0.08f * reach : reach;
        Random rnd = new Random(Math.round(b.width() / dp * 7));
        line.setStrokeWidth(dp);
        for (float y = b.centerY() - tall; y < b.centerY() + tall; y += 2.1f * dp) {
            float x = b.centerX() - reach - rnd.nextFloat() * 8 * dp;
            while (x < b.centerX() + reach) {
                float len = (6 + 5 * rnd.nextFloat()) * dp;
                line.setColor(rnd.nextBoolean() ? mix(color, Color.WHITE, 0.10f + 0.14f * rnd.nextFloat()) : mix(color, NAVY, 0.10f + 0.16f * rnd.nextFloat()));
                c.drawLine(x, y, x + len, y, line);
                x += len + 1.6f * dp;
            }
        }
        c.restore();
        cord(p, edge, 1.9f);
    }

    /** Two twisted threads, one darker than the other. */
    private void cord(Path p, int color, float width) {
        width *= thick * fine * dp;
        super.trace(p, color, width);
        line.setPathEffect(new DashPathEffect(new float[] {2.6f * dp, 2.6f * dp}, 0));
        line.setStrokeCap(Paint.Cap.BUTT);
        super.trace(p, mix(color, Color.WHITE, 0.30f), width * 0.62f);
        line.setPathEffect(null);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    // ---- Sky

    @Override void arc(int body, Sky.Pass pass) {
        final float[] from = new float[2];
        along(body, pass, 5.2f * dp, new Bead() {
            @Override public void draw(float x, float y, boolean past, int number) {
                if (number % 2 == 1) {
                    line.setColor(past ? alpha(darkInk ? RUST : 0xFFD8785A, arc(0.95f, 1)) : alpha(ink, arc(0.55f, 0.9f)));
                    line.setStrokeWidth(2.1f * thick * dp);
                    c.drawLine(from[0], from[1], x, y, line);
                }
                from[0] = x;
                from[1] = y;
            }
        });
    }

    @Override void sun(float x, float y, double alt, double cover) {
        fine = Math.min(1, r / (20 * dp));
        for (int i = 0; i < 10; i++) {
            c.save();
            c.rotate(36 * i + 17, x, y);
            wool(at("M0.88 -0.26 L1.62 0 L0.88 0.26 Z", x, y, r), i % 2 == 0 ? RUST : OCHRE, 0, NAVY);
            c.restore();
        }
        wool(circle(x, y, r), RUST, 30, NAVY);
        wool(circle(x, y, r * 0.74f), OCHRE, -30, NAVY);
        wool(circle(x, y, r * 0.36f), 0xFFF0D48A, 60, RUST);
        fine = 1;
    }

    @Override void moon(float x, float y, double cover) {
        wool(circle(x, y, r * 1.05f), TEAL, 40, NAVY);
        wool(litPart(x, y, r * 1.05f), 0xFFEFE6CB, -35, NAVY);
    }

    @Override void eye(Eye e) {
        int[] fire = {RUST, 0xFFD0702E, OCHRE};
        for (int i = 0; i < fire.length; i++) wool(e.flames[i], fire[i], 80, i == 0 ? 0xFF6E2417 : fire[i - 1]);
        wool(e.eye, 0xFFF0C04A, 0, 0xFF6E2417);
        fill.setColor(0xFF1C1412);
        c.drawPath(e.slit, fill);
    }

    /** Small crosses. */
    @Override void stars(float strength) {
        Random rnd = new Random(4);
        int n = Math.round(w * base / (3000 * dp * dp));
        line.setStrokeWidth(1.1f * dp);
        line.setColor(alpha(ink, Math.max(0, strength)));
        for (int i = 0; i < n; i++) {
            float x = rnd.nextFloat() * w, y = (0.02f + rnd.nextFloat() * 0.78f) * base, u = (1.2f + 1.4f * rnd.nextFloat()) * dp;
            if (inWords(x, y)) continue;
            c.drawLine(x - u, y, x + u, y, line);
            c.drawLine(x, y - u, x, y + u, line);
        }
    }

    @Override void puff(Cloud k) {
        boolean dark = weather.rain() || weather.snow();
        int edge = dark ? NAVY : TEAL;
        Path p = k.path();
        wool(p, weather.thunder() ? mix(GREY, NAVY, 0.4f) : dark ? GREY : 0xFFEDE4CC, 0, edge);
        c.save();
        c.clipPath(p);
        for (float[] f : k.puffs) {
            if (f[2] < 5 * dp) continue;
            Path curl = new Path();
            float q = f[2] * 0.6f;
            curl.addArc(new RectF(f[0] - q, f[1] - q, f[0] + q, f[1] + q), 180, 200);
            cord(curl, edge, 1.3f);
        }
        c.restore();
    }

    @Override void bolt(Path p, float x, float from, float tall) {
        super.trace(p, NAVY, 3 * dp);
        super.trace(p, OCHRE, 1.6f * dp);
        solid(p, 0xFFF6E3A8);
    }

    // ---- Land

    @Override void land() {
        boolean white = weather != null && weather.snow();
        float s = hillSize(), strip = labelled() ? 18 * dp : Math.min(19 * dp, (h - base) * 0.52f), end = h - strip, u = Math.min(1.05f * dp, h * 0.23f / 56);
        wool(under(0, s, 0), white ? SNOW : SAGE, 4, NAVY);
        wool(under(2.2f, s, (end - base) * 0.6f + s * 0.3f), white ? 0xFFC3D0D2 : TEAL, -4, NAVY);
        fine = Math.max(0.45f, Math.min(1, u / (0.85f * dp)));
        float x = w * (wide() ? 0.11f : 0.16f);
        tower(x, hill(x, 0, s) + 3 * dp, u);
        for (int i = 0; i < 2; i++) {
            x = w * (wide() ? 0.86f + 0.07f * i : 0.78f + 0.13f * i);
            tree(x, hill(x, 0, s) + 3 * dp, u * (i == 0 ? 1.05f : 0.85f));
        }
        fine = 1;
        border(end, strip);
    }

    /** A wooden tower on its mound. */
    private void tower(float x, float y, float u) {
        wool(at("M-26 1 Q-18 -14 0 -15 Q18 -14 26 1 Z", x, y, u), OCHRE, 10, NAVY);
        wool(at("M-12 -13 L-12 -34 L-15 -34 L-15 -42 L-10 -42 L-10 -39 L-5 -39 L-5 -42 L5 -42 L5 -39 L10 -39 L10 -42 L15 -42 L15 -34 L12 -34 L12 -13 Z", x, y, u), RUST, 90, NAVY);
        wool(at("M-4 -14 L-4 -22 Q0 -28 4 -22 L4 -14 Z", x, y, u), NAVY, 0, OCHRE);
        cord(at("M0 -42 L0 -57", x, y, u), NAVY, 1.5f);
        wool(at("M0 -57 L15 -53 L0 -48 Z", x, y, u), OCHRE, 0, RUST);
    }

    private void tree(float x, float y, float u) {
        String leaf = "M0 0 Q-7 -4 -4 -11 Q0 -17 4 -11 Q7 -4 0 0 Z";
        cord(at("M-1.5 0 Q-1 -10 -1.5 -16 M1.5 0 Q1 -10 1.5 -16 M-1.5 -16 Q-12 -17 -12 -25 M1.5 -16 Q12 -17 12 -25 M0 -15 L0 -30", x, y, u), RUST, 1.9f);
        wool(at(leaf, x - 12 * u, y - 24 * u, u), SAGE, 60, NAVY);
        wool(at(leaf, x + 12 * u, y - 24 * u, u), TEAL, -60, NAVY);
        wool(at(leaf, x, y - 29 * u, u * 1.15f), OCHRE, 80, NAVY);
    }

    /** Linen with slanting bars and lozenges, plain where a label stands. */
    private void border(float top, float tall) {
        Path linen = box(-4 * dp, top, w + 4 * dp, h + 4 * dp);
        wool(linen, LINEN, 0, NAVY);
        float gap = 34 * dp, high = top + tall * 0.18f, low = h - tall * 0.18f;
        int i = 0;
        for (float x = gap / 2; x < w + gap; x += gap, i++) {
            if (riseText != null && (x < 92 * dp || x > w - 80 * dp) || tempText != null && Math.abs(x - 2 * dp - w / 2) < (tempText.length() * 3.6f + 26) * dp) continue;
            Path bars = new Path();
            for (int k = 0; k < 2; k++) {
                bars.moveTo(x - (13 + 4 * k) * dp, low);
                bars.lineTo(x - (6 + 4 * k) * dp, high);
            }
            cord(bars, i % 2 == 0 ? RUST : TEAL, 1.6f);
            wool(at("M0 -1 L1 0 L0 1 L-1 0 Z", x + 5 * dp, (high + low) / 2, (low - high) * 0.48f), i % 2 == 0 ? OCHRE : RUST, 45, NAVY);
        }
        cord(linen, NAVY, 2);
    }

    // ---- Easter eggs, marks and labels

    @Override int farColor() { return darkInk ? 0xFF7F8A86 : 0xFF6F7F92; }
    @Override int nearColor() { return darkInk ? NAVY : 0xFFD9CCAC; }
    @Override int rimColor() { return LINEN; }
    @Override int floorInk() { return LINEN; }

    @Override int markColor(int kind) { return kind == Weather.STORM ? (darkInk ? RUST : OCHRE) : kind == Weather.RAIN ? rainColor() : darkInk ? NAVY : 0xFFF6F1E2; }

    @Override void labelPaint(Paint t) { t.setColor(light > 0.5f ? NAVY : 0xFF10161F); }
}
