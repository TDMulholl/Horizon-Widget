package ca.horizon.widget;

import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** Striped sun, neon-edged clouds and a grid floor. The floor is solid, so it reads on any wallpaper. */
class Synthwave extends Scene {
    @Override int inkColor() { return darkInk ? 0xFF6B3F86 : mix(pal.neonWarm, Color.WHITE, 0.65f); }
    @Override int rainColor() { return darkInk ? 0xFF2F8478 : weather.freezing() ? pal.snowLight : pal.neonCool; }
    @Override int snowColor() { return darkInk ? 0xFF8A66A8 : pal.snowLight; }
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
        fill.setShader(down(base, h, pal.neonFloor, pal.neonFloorDeep));
        c.drawRect(0, base, w, h, fill);
        fill.setShader(null);
        line.setStrokeWidth(1.1f * thick * dp);
        float deep = h - base;
        line.setColor(alpha(pal.neonWarm, 0.62f));
        for (int i = 1; i <= 5; i++) {
            float y = base + deep * (float) Math.pow(i / 5.5f, 1.7);
            c.drawLine(0, y, w, y, line);
        }
        float gap = Math.max(30 * dp, w / 18);
        int n = (int) (w / gap) + 2;
        for (int i = -n; i <= n; i++) c.drawLine(w / 2 + i * gap * 0.62f, base, w / 2 + i * gap * 1.5f, h, line);
        c.restore();
        line.setColor(pal.neonCool);
        line.setStrokeWidth(2 * thick * dp);
        line.setShadowLayer(5 * dp, 0, 0, alpha(pal.neonCool, 0.9f));
        c.drawLine(dp, base, w - dp, base, line);
        line.clearShadowLayer();
    }

    private float mountainWidth() { return Math.min(w * 0.30f, 150 * dp); }

    private void mountains() {
        float[] high = {0, 0.55f, 0.30f, 1, 0.45f, 0.70f, 0};
        float tall = Math.min(h * 0.12f, 20 * dp), wide = mountainWidth();
        for (int side = -1; side <= 1; side += 2) {
            Path p = new Path();
            for (int i = 0; i < high.length; i++) {
                float x = wide * i / (high.length - 1);
                if (side > 0) x = w - x;
                if (i == 0) p.moveTo(x, base); else p.lineTo(x, base - tall * high[i]);
            }
            fill.setColor(pal.neonFloorDeep);
            c.drawPath(p, fill);
            line.setColor(mix(pal.neonWarm, pal.neonCool, 0.4f));
            line.setStrokeWidth(1.3f * thick * dp);
            c.drawPath(p, line);
        }
    }

    @Override void sun(float x, float y, double alt, double cover) {
        radial(x, y, r * 2.2f, alpha(pal.neonWarm, darkInk ? 0.45f : 0.60f), alpha(pal.neonWarm, 0.14f));
        Path disc = new Path();
        disc.addCircle(x, y, r * 1.12f, Path.Direction.CW);
        stripes(disc, x, y);
        fill.setColor(Color.BLACK);
        fill.setShader(down(y - r, y + r, pal.neonSun));
        c.drawPath(disc, fill);
        fill.setShader(null);
    }

    @Override void ring(Ring g) {
        radial(g.x, g.y, g.wide * 1.55f, alpha(pal.neonWarm, 0.65f), alpha(pal.neonWarm, 0.18f));
        gold(g, 0xFF8E2F6B, 0xFFFF9A4A, 0xFFFFE98A, 0xFF5A1F5E);
        letters(g, 0xFFE0147A, 0xFFFFFFFF, 0xFF6A0F52);
        line.setShadowLayer(3 * dp, 0, 0, pal.neonWarm);
        trace(g.edge, pal.neonWarm, 1.1f * thick * dp);
        line.clearShadowLayer();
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
        radial(x, y, r * 2.2f, alpha(pal.neonCool, 0.45f), alpha(pal.neonWarm, 0.14f));
        fill.setColor(pal.neonDeep);
        c.drawCircle(x, y, r * 1.08f, fill);
        Path lit = litPart(x, y, r * 1.08f);
        fill.setColor(Color.BLACK);
        fill.setShader(down(y - r, y + r, 0xFFF4FFFF, pal.neonCool, mix(pal.neonWarm, pal.neonCool, 0.5f)));
        c.drawPath(lit, fill);
        fill.setShader(null);
        line.setColor(mix(pal.neonWarm, pal.neonCool, 0.5f));
        line.setStrokeWidth(1.2f * thick * dp);
        c.drawCircle(x, y, r * 1.08f, line);
    }

    @Override void cloud(Cloud k, int bright, int under) {
        boolean storm = weather.thunder();
        Path p = k.path();
        fill.setColor(Color.BLACK);
        fill.setShader(down(k.top, k.bottom, storm ? mix(pal.neonCloud, pal.neonDeep, 0.6f) : pal.neonCloud, pal.neonDeep));
        c.drawPath(p, fill);
        fill.setShader(null);
        line.setShader(down(k.top, k.bottom, pal.neonWarm, storm ? mix(pal.neonWarm, pal.neonCloud, 0.5f) : pal.neonCool));
        line.setStrokeWidth(1.4f * thick * dp);
        c.drawPath(p, line);
        line.setShader(null);
    }

    @Override void bolt(Path p, float x, float from, float tall) {
        radial(x, from + tall * 0.45f, tall * 0.5f, alpha(pal.neonWarm, 0.36f), alpha(pal.neonWarm, 0.10f));
        line.setColor(pal.neonWarm);
        line.setStrokeWidth(1.8f * dp);
        line.setShadowLayer(4 * dp, 0, 0, pal.neonWarm);
        c.drawPath(p, line);
        line.clearShadowLayer();
        fill.setColor(0xFFFFF4FB);
        c.drawPath(p, fill);
    }

    @Override int farColor() { return mix(pal.neonDeep, pal.neonCloud, 0.35f); }
    @Override int nearColor() { return inner ? mix(pal.neonWarm, pal.neonCool, 0.55f) : pal.neonFloorDeep; }

    @Override void model(Path p, int color, int rim) { super.model(p, inner ? mix(pal.neonDeep, pal.neonCloud, 0.9f) : mix(pal.neonDeep, pal.neonCloud, 0.5f), rim); }
    @Override float scenery() { return (mountainWidth() + 4 * dp) / w; }
    @Override int rimColor() { return pal.neonCool; }

    @Override int markColor(int kind) { return kind == Weather.STORM ? pal.neonSun[darkInk ? 1 : 0] : kind == Weather.RAIN ? (darkInk ? 0xFF1F6E64 : pal.neonCool) : (darkInk ? 0xFF6B4A8C : pal.snowLight); }

    @Override void labelPaint(Paint t) {
        t.setColor(0xFFC9FBFF);
        t.setShadowLayer(3 * dp, 0, 0, pal.neonFloorDeep);
    }
}
