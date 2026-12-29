package ca.horizon.widget;

import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.Random;

/** The fantasy theme: a dark wood with glowing mushrooms and fireflies, and runes round the sun and moon. */
class Forest extends Storybook {
    private static final int GLOW = 0xFF7CF5D0, FIREFLY = 0xFFFFE37A, NEAR = 0xFF0C2A2A, DEEP = 0xFF061A1C;
    private static final int[] CAPS = {0xFF45E0C0, 0xFFB57BFF, 0xFFFF8FC0};
    private static final String[] RUNES = {"M-0.5 1 L-0.5 -1 L0.5 -0.4 L-0.5 0.2", "M0 1 L0 -1 M-0.6 -0.4 L0 -1 L0.6 -0.4", "M-0.5 1 L-0.5 -1 M0.5 1 L0.5 -1 M-0.5 -0.4 L0.5 0.4",
            "M-0.6 -1 L0.6 1 M0.6 -1 L-0.6 1", "M0 1 L0 -1 M0 -0.7 L0.6 -0.2 M0 0 L0.6 0.5", "M-0.5 1 L-0.5 -1 L0.5 0 L-0.5 0.4 M-0.1 0.3 L0.5 1"};

    @Override int inkColor() { return darkInk ? 0xFF20443F : 0xFFC9F5E6; }
    @Override int rainColor() { return darkInk ? 0xFF2F7A78 : 0xFF8AE6E0; }
    @Override int snowColor() { return darkInk ? 0xFF5F8F88 : 0xFFF0FFFA; }
    @Override float below(boolean labels) { return Math.max(h * 0.22f, (labels ? 34 : 12) * dp); }
    @Override float scenery() { return wide() ? 0.10f : 0.17f; }
    @Override float sceneryHeight() { return 0.20f * h; }
    @Override int dark() { return Color.WHITE; } // it is dark here by day as well

    private boolean white() { return weather != null && weather.snow(); }
    private int far() { return white() ? mix(darkInk ? 0xFF7FA79A : 0xFF24574F, Color.WHITE, darkInk ? 0.45f : 0.30f) : darkInk ? 0xFF7FA79A : 0xFF24574F; }
    private int middle() { return white() ? mix(darkInk ? 0xFF3F7467 : 0xFF153F3C, Color.WHITE, 0.30f) : darkInk ? 0xFF3F7467 : 0xFF153F3C; }

    // ---- Sky

    @Override void arc(int body, Sky.Pass pass) {
        along(body, pass, 11 * dp, new Bead() {
            @Override public void draw(float x, float y, boolean past, int number) {
                float size = (0.9f + 0.7f * (number * 7 % 5) / 4f) * thick * dp;
                y += (float) Math.sin(number * 2.4) * 1.6f * dp;
                int color = darkInk ? (past ? 0xFFC07F12 : 0xFF2F6B60) : past ? FIREFLY : GLOW;
                radial(x, y, size * 4, alpha(color, past ? arc(0.6f, 0.8f) : arc(0.35f, 0.6f)), alpha(color, arc(0.12f, 0.2f)));
                fill.setColor(alpha(color, past ? arc(0.95f, 1) : arc(0.65f, 0.95f)));
                c.drawCircle(x, y, size, fill);
            }
        });
    }

    private void runes(float x, float y, int color) {
        trace(circle(x, y, r * 1.24f), alpha(color, 0.9f), 0.9f * thick * dp);
        trace(circle(x, y, r * 1.62f), alpha(color, 0.9f), 0.9f * thick * dp);
        for (int i = 0; i < 12; i++) {
            c.save();
            c.rotate(i * 30 + 15, x, y);
            trace(at(RUNES[i % 6], x, y - r * 1.43f, r * 0.115f), color, 0.9f * dp);
            c.restore();
        }
    }

    @Override void sun(float x, float y, double alt, double cover) {
        radial(x, y, r * 3, alpha(0xFFFFD35A, 0.7f), alpha(0xFFB8E86A, 0.2f));
        fill.setColor(Color.BLACK);
        fill.setShader(new RadialGradient(x - r * 0.2f, y - r * 0.25f, r * 1.2f, new int[] {0xFFFFFFF0, 0xFFFFE37A, 0xFFF2A93A}, null, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, fill);
        fill.setShader(null);
        runes(x, y, darkInk ? 0xFFA86A10 : 0xFFFFE08A);
    }

    @Override void moon(float x, float y, double cover) {
        radial(x, y, r * 3, alpha(GLOW, 0.5f), alpha(GLOW, 0.14f));
        fill.setColor(0xFF12302F);
        c.drawCircle(x, y, r, fill);
        gradient(litPart(x, y, r), y - r, y + r, Color.WHITE, 0xFFBFF5E6);
        runes(x, y, darkInk ? 0xFF1F7A68 : GLOW);
    }

    @Override void puff(Cloud k) {
        boolean wet = weather.rain() || weather.snow();
        int top = mix(0xFF3F7C78, weather.thunder() ? 0xFF6F8F8A : wet ? 0xFF93B0A8 : 0xFFF2FBF4, light), low = mix(0xFF1C4448, weather.thunder() ? 0xFF2F5054 : wet ? 0xFF4E7470 : 0xFF9CC7B6, light);
        Path p = k.path();
        fill.setShadowLayer(4 * dp, 0, dp, 0x40103830);
        gradient(p, k.top, k.bottom, top, low);
        fill.clearShadowLayer();
        trace(p, alpha(mix(GLOW, Color.WHITE, light), 0.45f), 0.8f * thick * dp);
    }

    @Override void bolt(Path p, float x, float from, float tall) {
        radial(x, from + tall * 0.45f, tall * 0.5f, alpha(GLOW, 0.45f), alpha(GLOW, 0.12f));
        trace(p, 0xFF1C8C78, 2 * dp);
        solid(p, 0xFFF2FFFA);
    }

    // ---- The wood

    /** The far trees: in front of the sun, behind everything that walks by. */
    @Override void behind() {
        Random rnd = new Random(8);
        float side = wide() ? 0.24f : 0.30f, s = hillSize();
        for (float x = 0; x < w; x += 9 * dp * (0.7f + 0.6f * rnd.nextFloat())) {
            float edge = Math.max(0, 1 - Math.min(x, w - x) / w / side);
            fir(x, hill(x, 0, s) + 4 * dp, h * (0.07f + 0.22f * edge) * (0.75f + 0.4f * rnd.nextFloat()), alpha(far(), 0.85f));
        }
    }

    @Override void land() {
        float s = hillSize(), deep = h - base, side = wide() ? 0.24f : 0.30f;
        Random rnd = new Random(9);
        for (float x = 0; x < w; x += 13 * dp * (0.7f + 0.6f * rnd.nextFloat())) {
            float edge = 1 - Math.min(x, w - x) / w / side, tall = h * 0.33f * edge * edge * (0.75f + 0.4f * rnd.nextFloat());
            if (edge > 0 && tall > 4 * dp) fir(x, hill(x, 0, s) + 4 * dp, tall, middle());
        }
        gradient(under(0, s, 0), base - s, h, white() ? mix(far(), Color.WHITE, 0.35f) : middle(), NEAR);
        gradient(under(2.4f, s, deep * 0.5f), base, h, NEAR, DEEP);
        oak(w * (wide() ? 0.025f : 0.03f), h - deep * 0.35f, h * 0.38f / 60, 1, rnd);
        oak(w * (wide() ? 0.975f : 0.97f), h - deep * 0.35f, h * 0.33f / 60, -1, rnd);
        float u = Math.min(dp, h / 190), lift = deep * (labelled() ? 0.26f : 0.5f);
        int i = 0;
        for (float x = w * 0.13f; x < w * 0.92f; x += (wide() ? 62 : 48) * dp, i++) {
            float y = hill(x, 2.4f, s) + lift + 3 * dp;
            mushroom(x, y, u * (1.05f + 0.35f * (i % 2)), CAPS[i % 3]);
            mushroom(x + 9 * u, y + 2 * dp, u * 0.65f, CAPS[i % 3]);
        }
        for (i = 0; i < (wide() ? 34 : 24); i++) {
            float x = rnd.nextFloat() * w, y = base - h * 0.18f + rnd.nextFloat() * (deep + h * 0.14f), size = (0.7f + 0.6f * rnd.nextFloat()) * dp;
            if (labelled() && y > h - 20 * dp) y -= 20 * dp;
            radial(x, y, size * 4.5f, alpha(FIREFLY, 0.6f), alpha(FIREFLY, 0.15f));
            fill.setColor(0xFFFFF7C4);
            c.drawCircle(x, y, size, fill);
        }
    }

    private void fir(float x, float y, float tall, int color) {
        Path p = new Path();
        p.moveTo(x, y - tall);
        for (int side = 1; side >= -1; side -= 2) for (int i = 1; i <= 5; i++) {
            float t = (side > 0 ? i : 6 - i) / 5f, out = side * tall * 0.21f * t, at = y - tall + tall * 0.94f * t;
            if (side > 0) p.lineTo(x + out, at);
            p.lineTo(x + out * 0.5f, at - tall * 0.045f);
            if (side < 0) p.lineTo(x + out, at);
        }
        p.close();
        p.addPath(box(x - tall * 0.02f, y - tall * 0.1f, x + tall * 0.02f, y + 3 * dp));
        fill.setColor(color);
        c.drawPath(p, fill);
    }

    /** An old tree at the side, with sparks of light in its leaves. */
    private void oak(float x, float y, float u, int way, Random rnd) {
        float[][] leaves = {{-16, -36, 9}, {-8, -48, 10}, {4, -52, 11}, {15, -46, 9}, {19, -34, 8}};
        fill.setColor(NEAR);
        c.drawPath(Eggs.at("M-6 6 Q-3 -8 -4 -20 Q-9 -30 -18 -33 Q-9 -33 -4 -27 Q-5 -38 -12 -47 Q-3 -42 0 -31 Q4 -42 14 -46 Q6 -38 4 -27 Q10 -33 20 -31 Q9 -28 4.5 -19 Q4 -8 8 6 Z", x, y, way * u, u), fill);
        for (int i = 0; i < leaves.length; i++) {
            fill.setColor(i % 2 == 0 ? NEAR : 0xFF11383A);
            c.drawCircle(x + way * leaves[i][0] * u, y + leaves[i][1] * u, leaves[i][2] * u, fill);
        }
        fill.setColor(alpha(GLOW, 0.75f));
        for (int i = 0; i < 9; i++) c.drawCircle(x + (rnd.nextFloat() - 0.5f) * 44 * u, y - (34 + 22 * rnd.nextFloat()) * u, 0.7f * dp, fill);
    }

    private void mushroom(float x, float y, float u, int cap) {
        radial(x, y - 5 * u, 15 * u, alpha(cap, 0.6f), alpha(cap, 0.16f));
        fill.setColor(0xFFE9FFF4);
        c.drawPath(at("M-1.1 0 Q-0.5 -3 -0.9 -6 L0.9 -6 Q0.5 -3 1.1 0 Z", x, y, u), fill);
        gradient(at("M-5 -5.4 Q-4.6 -10.5 0 -11 Q4.6 -10.5 5 -5.4 Q0 -4 -5 -5.4 Z", x, y, u), y - 11 * u, y - 5 * u, mix(cap, Color.WHITE, 0.55f), cap);
        fill.setColor(0xD0FFFFFF);
        c.drawCircle(x - 2 * u, y - 7.5f * u, 0.7f * u, fill);
        c.drawCircle(x + 1.2f * u, y - 8.8f * u, 0.6f * u, fill);
        c.drawCircle(x + 2.8f * u, y - 6.8f * u, 0.5f * u, fill);
    }

    // ---- Easter eggs, marks and labels

    @Override int farColor() { return darkInk ? 0xFF5F8A80 : 0xFF4F8F86; }
    @Override int nearColor() { return darkInk ? NEAR : 0xFFBFEFE0; }
    @Override int floorInk() { return GLOW; }
    @Override int sideInk() { return GLOW; }
    @Override int rimColor() { return 0xFFE4FFF5; }
    @Override int markColor(int kind) { return kind == Weather.STORM ? (darkInk ? 0xFFB87410 : FIREFLY) : kind == Weather.RAIN ? rainColor() : darkInk ? 0xFF3F7A72 : 0xFFF0FFFA; }

    @Override void labelPaint(Paint t) {
        t.setColor(0xFFD6FFF0);
        t.setShadowLayer(3 * dp, 0, 0, DEEP);
    }
}
