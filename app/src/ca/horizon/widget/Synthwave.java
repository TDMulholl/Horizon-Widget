package ca.horizon.widget;

import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** Striped sun, neon-edged clouds and a grid floor. The floor is solid, so it reads on any wallpaper. */
class Synthwave extends Scene {
    private static final int PINK = 0xFFFF3D9A, CYAN = 0xFF4DEBFF, NIGHT = 0xFF1A0A3C;

    @Override int inkColor() { return darkInk ? 0xFF6A1FB0 : 0xFFFFC4F0; }
    @Override int rainColor() { return darkInk ? 0xFF0089C9 : weather.freezing() ? 0xFFD9FCFF : CYAN; }
    @Override int snowColor() { return darkInk ? 0xFF8A4DE8 : 0xFFEAFBFF; }
    @Override float below(boolean labels) { return Math.max(h * 0.24f, (labels ? 26 : 14) * dp); }
    @Override float hill(float px, float phase, float size) { return base; }

    private static LinearGradient down(float y0, float y1, int... colors) { return new LinearGradient(0, y0, 0, y1, colors, null, Shader.TileMode.CLAMP); }

    @Override void ground() {
        c.save();
        Path panel = new Path();
        float round = Math.min(16 * dp, (h - base) * 0.6f);
        panel.addRoundRect(new RectF(0, base, w, h), new float[] {0, 0, 0, 0, round, round, round, round}, Path.Direction.CW);
        mountains();
        c.clipPath(panel);
        fill.setColor(Color.BLACK);
        fill.setShader(down(base, h, 0xFF4A1378, NIGHT));
        c.drawRect(0, base, w, h, fill);
        fill.setShader(null);
        line.setStrokeWidth(1.1f * dp);
        float deep = h - base;
        line.setColor(alpha(PINK, 0.80f));
        for (int i = 1; i <= 5; i++) {
            float y = base + deep * (float) Math.pow(i / 5.5f, 1.7);
            c.drawLine(0, y, w, y, line);
        }
        float gap = 30 * dp;
        int n = (int) (w / gap) + 2;
        for (int i = -n; i <= n; i++) c.drawLine(w / 2 + i * gap * 0.55f, base, w / 2 + i * gap * 1.5f, h, line);
        c.restore();
        line.setColor(CYAN);
        line.setStrokeWidth(2 * dp);
        line.setShadowLayer(5 * dp, 0, 0, alpha(CYAN, 0.9f));
        c.drawLine(dp, base, w - dp, base, line);
        line.clearShadowLayer();
    }

    private void mountains() {
        float[] high = {0, 0.55f, 0.30f, 1, 0.45f, 0.70f, 0};
        float tall = Math.min(h * 0.12f, 20 * dp), wide = Math.min(w * 0.30f, 150 * dp);
        for (int side = -1; side <= 1; side += 2) {
            Path p = new Path();
            for (int i = 0; i < high.length; i++) {
                float x = wide * i / (high.length - 1);
                if (side > 0) x = w - x;
                if (i == 0) p.moveTo(x, base); else p.lineTo(x, base - tall * high[i]);
            }
            fill.setColor(NIGHT);
            c.drawPath(p, fill);
            line.setColor(0xFFB05CFF);
            line.setStrokeWidth(1.3f * dp);
            c.drawPath(p, line);
        }
    }

    @Override void sun(float x, float y, double alt, double cover) {
        radial(x, y, r * 2.2f, alpha(PINK, darkInk ? 0.45f : 0.60f), alpha(PINK, 0.14f));
        Path disc = new Path();
        disc.addCircle(x, y, r * 1.12f, Path.Direction.CW);
        stripes(disc, x, y);
        fill.setColor(Color.BLACK);
        fill.setShader(down(y - r, y + r, 0xFFFFE45E, 0xFFFF8A3C, 0xFFFF2E88));
        c.drawPath(disc, fill);
        fill.setShader(null);
    }

    private void stripes(Path disc, float x, float y) {
        for (int i = 0; i < 4; i++) {
            float at = y + r * (0.08f + 0.27f * i), thick = r * (0.055f + 0.035f * i);
            Path cut = new Path();
            cut.addRect(x - 2 * r, at, x + 2 * r, at + thick, Path.Direction.CW);
            disc.op(cut, Path.Op.DIFFERENCE);
        }
    }

    @Override void moon(float x, float y, double cover) {
        radial(x, y, r * 2.2f, alpha(CYAN, 0.45f), alpha(0xFF9A6BFF, 0.14f));
        fill.setColor(0xFF2A1456);
        c.drawCircle(x, y, r * 1.08f, fill);
        Path lit = litPart(x, y, r * 1.08f);
        fill.setColor(Color.BLACK);
        fill.setShader(down(y - r, y + r, 0xFFF4FFFF, 0xFF8FE9FF, 0xFFB98CFF));
        c.drawPath(lit, fill);
        fill.setShader(null);
        line.setColor(0xFFB98CFF);
        line.setStrokeWidth(1.2f * dp);
        c.drawCircle(x, y, r * 1.08f, line);
    }

    @Override void cloud(float cx, float cy, float s, int bright, int under, float strength) {
        boolean storm = weather.thunder();
        Path p = cloudShape(cx, cy, s);
        fill.setColor(Color.BLACK);
        fill.setShader(down(cy - s * 0.8f, cy, storm ? 0xFF3A1A6E : 0xFF7A3CC8, storm ? 0xFF180A38 : 0xFF34146E));
        c.drawPath(p, fill);
        fill.setShader(null);
        line.setShader(down(cy - s * 0.8f, cy, storm ? 0xFFB05CFF : 0xFFFF6BCB, storm ? 0xFFFF3D9A : CYAN));
        line.setStrokeWidth(1.5f * dp);
        c.drawPath(p, line);
        line.setShader(null);
    }

    @Override void bolt(Path p) {
        fill.setColor(0xFFFFF27A);
        c.drawPath(p, fill);
        line.setColor(PINK);
        line.setStrokeWidth(1.4f * dp);
        c.drawPath(p, line);
    }

    @Override void labelPaint(Paint t) {
        t.setColor(0xFFC9FBFF);
        t.setShadowLayer(3 * dp, 0, 0, NIGHT);
    }
}
