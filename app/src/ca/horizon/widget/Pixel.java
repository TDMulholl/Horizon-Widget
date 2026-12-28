package ca.horizon.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import java.util.Random;

/** 16-bit look. Drawn on a grid of cells and then blown up with hard edges. Lengths here are in cells. */
class Pixel extends Scene {
    private int wide, high;
    private int[] cells;

    @Override void draw(Canvas canvas, int width, int height, float density) {
        int cell = Math.max(Math.round(2 * density), Math.round(height / 64f));
        wide = (width + cell - 1) / cell;
        high = (height + cell - 1) / cell;
        cells = new int[wide * high];
        Bitmap b = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888);
        super.draw(new Canvas(b), wide, high, density / cell);
        b.setPixels(cells, 0, wide, 0, 0, wide, high);
        Paint hard = new Paint();
        hard.setFilterBitmap(false);
        canvas.drawBitmap(b, null, new Rect(0, 0, wide * cell, high * cell), hard);
        b.recycle();
    }

    @Override int inkColor() { return darkInk ? 0xFF22305A : Color.WHITE; }
    @Override int rainColor() { return darkInk ? 0xFF2C6BE0 : weather.freezing() ? 0xFFC8F2FF : 0xFF7DB8FF; }
    @Override int snowColor() { return darkInk ? 0xFF6E93D6 : Color.WHITE; }
    @Override float below(boolean labels) { return labels ? Math.max(11, h * 0.17f) : Math.max(6, h * 0.15f); }

    private void dot(int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < wide && y < high) cells[y * wide + x] = color;
    }

    private void above(int x, int y, int color) { if (y < base) dot(x, y, color); }

    /** Colours sink toward blue at night. */
    private int dim(int color) { return mix(mix(color, 0xFF1A2350, 0.55f), color, light); }

    @Override void arc(int body, Sky.Pass pass) {
        double here = pass.progress(now);
        int n = Math.round((w - 2 * edge) / 4);
        for (int i = 0; i <= n; i++) {
            double p = i / (double) n;
            double alt = Sky.at(body, pass.rise + (long) ((pass.set - pass.rise) * p), lat, lon)[0];
            above(Math.round(x(p)), Math.round(y(alt, pass.peak)), alpha(ink, p < here ? 0.95f : 0.45f));
        }
    }

    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    @Override void glow(double[] sun) {
        float strength = (float) (1 - Math.abs(sun[0]) / 10), gx = sun[1] < 180 ? x(0.04) : x(0.96), reach = h * 0.42f;
        for (int y = 0; y < base; y++) for (int x = 0; x < wide; x++) {
            double d = Math.hypot((x - gx) / 2.2, y - base) / reach;
            // ordered dither: fewer cells the farther out, and toward the sides
            int side = Math.min(x, wide - 1 - x);
            if (side < 10) d += (10 - side) * 0.09;
            if (d < strength * (1.05 - BAYER[(y & 3) * 4 + (x & 3)] / 18.0)) dot(x, y, d < 0.35 ? 0xD9FFA24D : d < 0.65 ? 0xB3FF7A66 : 0x80C65A96);
        }
    }

    @Override void sun(float fx, float fy, double alt, double cover) {
        int cx = Math.round(fx), cy = Math.round(fy), n = Math.max(4, Math.round(r * 1.05f));
        boolean low = alt < 8;
        for (int dy = -n - 3; dy <= n + 3; dy++) for (int dx = -n - 3; dx <= n + 3; dx++) {
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d > n + 0.4) {
                if (d < n + 2.6 && ((dx + dy) & 1) == 0) above(cx + dx, cy + dy, low ? 0xFFFF9A5A : 0xFFFFD84A);
                continue;
            }
            int color = d > n - 0.7 ? (low ? 0xFFD8432F : 0xFFE88A1A) : dx + dy < -n * 0.55 ? 0xFFFFF3B0 : dx + dy > n * 0.75 ? (low ? 0xFFFF6B3D : 0xFFFFB52E) : (low ? 0xFFFF9447 : 0xFFFFD33D);
            above(cx + dx, cy + dy, color);
        }
    }

    @Override void moon(float fx, float fy, double cover) {
        int cx = Math.round(fx), cy = Math.round(fy), n = Math.max(4, Math.round(r * 1.05f));
        double[] m = Sky.moonLight(now, lat, lon);
        double t = Math.toRadians(m[1]);
        for (int dy = -n; dy <= n; dy++) for (int dx = -n; dx <= n; dx++) {
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d > n + 0.4) continue;
            double toward = dx * Math.sin(t) - dy * Math.cos(t), across = dx * Math.cos(t) + dy * Math.sin(t);
            boolean lit = toward >= (1 - 2 * m[0]) * Math.sqrt(Math.max(0, n * n - across * across));
            int color = lit ? 0xFFFFF6D8 : 0xFF3B4778;
            if (d > n - 0.7) color = lit ? 0xFFC9B98C : 0xFF26305C;
            else if (lit && (Math.hypot(dx + n * 0.3, dy + n * 0.2) < n * 0.24 || Math.hypot(dx - n * 0.35, dy - n * 0.35) < n * 0.30 || Math.hypot(dx - n * 0.3, dy + n * 0.5) < n * 0.15)) color = 0xFFDCCFA6;
            above(cx + dx, cy + dy, color);
        }
    }

    @Override void stars(float strength) {
        if (strength < 0.15f) return;
        Random rnd = new Random(7);
        int n = Math.round(wide * base / 170 * strength);
        for (int i = 0; i < n; i++) {
            int x = rnd.nextInt(wide), y = rnd.nextInt(Math.max(1, Math.round(base * 0.8f)));
            dot(x, y, alpha(ink, 0.9f));
            if (i % 6 == 0) for (int k = -1; k <= 1; k += 2) {
                dot(x + k, y, alpha(ink, 0.45f));
                dot(x, y + k, alpha(ink, 0.45f));
            }
        }
    }

    private static boolean inCloud(float x, float y, float s) { // y is 0 at the flat underside, up is negative
        if (y > 0) return false;
        return Math.abs(x) <= s * 0.82f && y >= -s * 0.24f && !(Math.abs(x) > s * 0.82f - 1 && (y > -1 || y < -s * 0.26f + 1))
                || Math.hypot(x + s * 0.46f, y + s * 0.27f) <= s * 0.28f || Math.hypot(x, y + s * 0.42f) <= s * 0.37f || Math.hypot(x - s * 0.46f, y + s * 0.25f) <= s * 0.26f;
    }

    @Override void cloud(float fx, float fy, float s, int bright, int under, float strength) {
        int cx = Math.round(fx), cy = Math.round(fy), n = (int) Math.ceil(s);
        int edgeColor = mix(under, 0xFF2B3A66, 0.60f), top = mix(bright, Color.WHITE, 0.35f * light), low = mix(under, 0xFF7F97C4, 0.30f);
        for (int dy = -n; dy <= 0; dy++) for (int dx = -n; dx <= n; dx++) {
            if (!inCloud(dx, dy, s)) continue;
            boolean rim = !inCloud(dx - 1, dy, s) || !inCloud(dx + 1, dy, s) || !inCloud(dx, dy - 1, s) || !inCloud(dx, dy + 1, s);
            boolean shaded = dy > -s * 0.20f || dy > -s * 0.32f && ((dx + dy) & 1) == 0;
            above(cx + dx, cy + dy, rim ? edgeColor : shaded ? low : inCloud(dx, dy - 3, s) ? bright : top);
        }
    }

    @Override void rain() {
        Random rnd = new Random(11);
        int strength = weather.strength(), n = Math.round(w * (base - h * 0.36f) / (weather.code <= 57 ? 75 : 95 - 20 * strength));
        int len = weather.code <= 57 ? 2 : 2 + strength;
        float slant = drift() * 0.75f;
        for (int i = 0; i < n; i++) {
            int x = rnd.nextInt(wide), y = Math.round(h * 0.36f) + rnd.nextInt(Math.max(1, Math.round(base - h * 0.36f)));
            if (weather.freezing() && i % 4 == 0) {
                above(x, y, 0xFFF2FCFF);
                above(x + 1, y, 0xFF9AD4F0);
                continue;
            }
            for (int k = 0; k < len; k++) above(x + Math.round(slant * k), y + k, alpha(rainColor(), k == 0 ? 0.6f : 1));
        }
    }

    @Override void snow() {
        Random rnd = new Random(23);
        int n = Math.round(w * (base - h * 0.34f) / (110 - 25 * weather.strength()));
        for (int i = 0; i < n; i++) {
            int x = rnd.nextInt(wide), y = Math.round(h * 0.34f) + rnd.nextInt(Math.max(1, Math.round(base - h * 0.34f)));
            above(x, y, snowColor());
            if (i % 3 == 0) for (int k = -1; k <= 1; k += 2) {
                above(x + k, y, alpha(snowColor(), 0.8f));
                above(x, y + k, alpha(snowColor(), 0.8f));
            }
        }
    }

    private static final String[] BOLT = {"...oooo", "..oyyo.", "..oyyo.", ".oyyo..", ".oyyooo", "oyyyyyo", "ooooyyo", "...oyo.", "..oyo..", "..oyo..", ".oyo...", ".oo....", ".o....."};

    @Override void bolts(float bx) {
        int times = Math.max(1, Math.round(h * 0.40f / BOLT.length));
        float[] at = wide > 180 ? new float[] {0.24f, 0.71f} : new float[] {bx < w / 2 ? 0.74f : 0.27f};
        for (float f : at) {
            float x = w * f;
            if (Math.abs(x - bx) < r * 4) x = bx + (x < bx ? -4 : 4) * r;
            for (int row = 0; row < BOLT.length * times; row++) for (int col = 0; col < 7 * times; col++) {
                char k = BOLT[row / times].charAt(col / times);
                if (k != '.') above(Math.round(x) + col - 3 * times, Math.round(h * 0.36f) + row, k == 'y' ? 0xFFFFF06A : 0xFFE8921A);
            }
        }
    }

    @Override void fog() {
        for (int i = 0; i < 4; i++) {
            int y = Math.round(base) - 1 - i * Math.max(3, Math.round(h * 0.07f)), from = Math.round(w * (0.05f + 0.06f * ((i * 3) % 4))), to = Math.round(w * (0.95f - 0.07f * ((i * 5) % 3)));
            for (int x = from; x < to; x++) {
                if ((x + i * 7) % 23 < 3) continue;
                boolean end = x - from < 8 || to - x < 8;
                if (!end || (x & 1) == 0) dot(x, y, alpha(ink, 0.80f));
                if (((x + y) & 1) == 0 && !end) dot(x, y + 1, alpha(ink, 0.50f));
            }
        }
    }

    @Override void wind() {
        int way = drift() < 0 ? -1 : 1;
        float[][] at = {{0.30f, 0.50f, 1}, {0.68f, 0.60f, 0.8f}, {0.46f, 0.72f, 0.6f}};
        for (float[] a : at) {
            int len = Math.round(Math.min(w * 0.24f, 44) * a[2]), y = Math.round(h * a[1]), end = Math.round(w * a[0]) + way * len / 2;
            for (int k = 0; k < len; k++) if (k < len * 0.6f || (k & 1) == 0) dot(end - way * k, y, ink);
            int[][] hook = {{1, 0}, {2, -1}, {2, -2}, {1, -3}, {0, -3}, {-1, -2}};
            for (int[] q : hook) dot(end + way * q[0], y + q[1], ink);
        }
    }

    @Override void ground() {
        boolean white = weather != null && weather.snow();
        int dark = dim(white ? 0xFF6D86B8 : 0xFF1F5A34), rim = dim(white ? 0xFFFFFFFF : 0xFF8FE05A), mid = dim(white ? 0xFFDCE8FA : 0xFF4DB049), deep = dim(white ? 0xFFA9BFE2 : 0xFF2F8A45);
        for (int from = 0; from < wide; from += 120) for (int at : new int[] {14, 21, 74}) pine(from + at, white);
        for (int x = 0; x < wide; x++) {
            int top = Math.round(hill(x, 0, hillSize())), side = Math.min(x, wide - 1 - x);
            for (int y = top; y < high; y++) {
                int d = y - top;
                if (side < 6 && ((x + y) & 1) == 0 || side < 2) continue; // dithered ends
                if (y == high - 1 && (x & 1) == 0) continue;
                int color = d == 0 ? dark : d == 1 ? rim : d <= 3 ? (d == 3 && x % 5 < 2 ? deep : mid) : (d < 6 && ((x + y) & 1) == 0 ? mid : deep);
                dot(x, y, color);
            }
        }
    }

    private void pine(int x, boolean white) {
        int foot = Math.round(hill(x, 0, hillSize())), tall = Math.max(5, Math.min(11, Math.round(h * 0.13f)));
        if (x < 8 || x > wide - 9) return;
        dot(x, foot - 1, dim(0xFF6B4226));
        for (int k = 0; k < tall; k++) {
            int half = (tall - k) / 3 - (k % 3 == 2 ? 1 : 0);
            for (int dx = -Math.max(0, half); dx <= half; dx++) dot(x + dx, foot - 2 - k, dim(white && k % 3 == 2 ? 0xFFF4F8FF : dx < 0 ? 0xFF2F7D4A : 0xFF1C5538));
        }
        dot(x, foot - 2 - tall, dim(white ? 0xFFF4F8FF : 0xFF1C5538));
    }

    // ---- 3x5 letters

    private static final String KEYS = "0123456789:.-apmCF\u00B0";
    private static final int[][] FONT = { // five rows, three bits each
            {7, 5, 5, 5, 7}, {2, 6, 2, 2, 7}, {7, 1, 7, 4, 7}, {7, 1, 3, 1, 7}, {5, 5, 7, 1, 1}, {7, 4, 7, 1, 7}, {7, 4, 7, 5, 7}, {7, 1, 1, 2, 2}, {7, 5, 7, 5, 7}, {7, 5, 7, 1, 7},
            {0, 2, 0, 2, 0}, {0, 0, 0, 0, 2}, {0, 0, 7, 0, 0}, {2, 5, 7, 5, 5}, {6, 5, 6, 4, 4}, {5, 7, 7, 5, 5}, {7, 4, 4, 4, 7}, {7, 4, 6, 4, 4}, {2, 5, 2, 0, 0}};

    private static String plain(String s) { return s.toLowerCase(java.util.Locale.ROOT).replace(".", "").replace('c', 'C').replace('f', 'F').replaceAll("[\\s\\u00A0\\u202F]+", " "); }

    private void write(String text, int x) {
        int y = high - 7;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < text.length(); i++) {
            int k = KEYS.indexOf(text.charAt(i));
            if (k < 0) continue;
            for (int row = 0; row < 5; row++) for (int col = 0; col < 3; col++) {
                if ((FONT[k][row] >> 2 - col & 1) == 0) continue;
                int px = x + i * 4 + col, py = y + row;
                if (pass == 1) dot(px, py, Color.WHITE);
                else for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) dot(px + dx, py + dy, 0xFF16233F);
            }
        }
    }

    @Override void labels() {
        String rise = plain(riseText), set = plain(setText);
        write(rise, 7);
        write(set, wide - 6 - set.length() * 4);
        if (tempText != null) write(plain(tempText), (wide - tempText.length() * 4) / 2);
    }
}
