package ca.horizon.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import java.util.Random;

/** 16-bit look. Drawn on a grid of cells and then blown up with hard edges. Lengths here are in cells. */
class Pixel extends Scene {
    private int wide, high;
    private int[] cells;

    @Override void draw(Canvas canvas, int width, int height, float density) {
        int cell = Math.max(Math.round(2 * density), Math.round(height / 110f));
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

    @Override float below(boolean labels) { return labels ? Math.max(11, h * 0.17f) : Math.max(6, h * 0.15f); }

    private int[] behind; // the cells as they were before an Easter egg

    private void dot(int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < wide && y < high) cells[y * wide + x] = color;
    }

    @Override void eggBegins() { behind = cells.clone(); }

    @Override void eggEnds() {
        float see = Math.min(1, eggClear / 0.75f);
        if (see < 1) for (int i = 0; i < cells.length; i++) if (cells[i] != behind[i]) cells[i] = over(cells[i], behind[i], see);
        behind = null;
    }

    /** One cell laid over another, let through by this much. */
    private static int over(int top, int under, float see) {
        float a = (top >>> 24) / 255f * see, b = (under >>> 24) / 255f * (1 - a), all = a + b;
        return all <= 0 ? 0 : alpha(mix(under, top, a / all), all);
    }

    private void above(int x, int y, int color) { if (y < base) dot(x, y, color); }

    /** Colours sink toward blue at night. */
    private int dim(int color) { return mix(mix(color, inner ? 0xFF0E1222 : 0xFF2B3330, 0.45f), color, light); }

    @Override void arc(int body, Sky.Pass pass) {
        double here = pass.progress(now);
        int n = Math.round((w - 2 * edge) / 4);
        for (int i = 0; i <= n; i++) {
            double p = i / (double) n;
            double alt = Sky.at(body, pass.rise + (long) ((pass.set - pass.rise) * p), lat, lon)[0];
            int px = Math.round(x(p)), py = Math.round(y(alt, pass.peak)), size = thick >= 1.4f ? 2 : 1;
            for (int k = 0; k < size * size; k++) above(px + k % size, py + k / size, alpha(ink, p < here ? arc(0.95f, 1) : arc(0.45f, 0.75f)));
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
            if (d < strength * (1.05 - BAYER[(y & 3) * 4 + (x & 3)] / 18.0)) dot(x, y, d < 0.35 ? alpha(pal.sunHigh, 0.85f) : d < 0.65 ? alpha(pal.sunLow, 0.70f) : alpha(mix(pal.sunLow, pal.neonWarm, 0.6f), 0.50f));
        }
    }

    @Override void sun(float fx, float fy, double alt, double cover) {
        int cx = Math.round(fx), cy = Math.round(fy), n = Math.max(4, Math.round(r * 1.05f));
        int tone = mix(pal.sunLow, pal.sunHigh, (float) Math.max(0, Math.min(1, alt / 14)));
        for (int dy = -n - 3; dy <= n + 3; dy++) for (int dx = -n - 3; dx <= n + 3; dx++) {
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d > n + 0.4) {
                if (d < n + 2.6 && ((dx + dy) & 1) == 0) above(cx + dx, cy + dy, tone);
                continue;
            }
            int color = d > n - 0.7 ? mix(tone, 0xFF7A2A14, 0.40f) : dx + dy < -n * 0.55 ? mix(tone, Color.WHITE, 0.55f) : dx + dy > n * 0.75 ? mix(tone, pal.sunLow, 0.45f) : tone;
            above(cx + dx, cy + dy, color);
        }
    }

    @Override void eye(Eye e) {
        int n = Math.round(e.wide * 1.6f);
        for (int dy = -n; dy <= n; dy++) for (int dx = -n; dx <= n; dx++) { // firelight, thinner the farther out
            double d = Math.hypot(dx, dy * 1.2) / n;
            if (d < 0.95 - BAYER[(dy & 3) * 4 + (dx & 3)] / 24.0) above(Math.round(e.x) + dx, Math.round(e.y) + dy, alpha(0xFFFF7A2A, 0.45f));
        }
        int[] fire = {0xFFB3260C, 0xFFF0641A, 0xFFFFB437};
        for (int i = 0; i < fire.length; i++) stamp(e.flames[i], fire[i], 0);
        stamp(e.eye, 0xFF8A1B08, 0);
        int[] iris = {0xFFE2551A, 0xFFFFA62E, 0xFFFFE27A};
        for (int i = 0; i < iris.length; i++) {
            Path p = new Path();
            android.graphics.Matrix in = new android.graphics.Matrix();
            in.setScale(0.86f - 0.24f * i, 0.86f - 0.16f * i, e.x, e.y);
            e.eye.transform(in, p);
            stamp(p, iris[i], 0);
        }
        stamp(e.slit, 0xFF1A0503, Math.max(1, e.wide * 0.05f));
        stamp(e.slit, 0xFF1A0503, 0);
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
            int color = lit ? pal.moon : mix(pal.landDeep, pal.landDark, 0.3f);
            if (d > n - 0.7) color = lit ? mix(pal.moon, pal.far, 0.45f) : pal.landDark;
            else if (lit && (Math.hypot(dx + n * 0.3, dy + n * 0.2) < n * 0.24 || Math.hypot(dx - n * 0.35, dy - n * 0.35) < n * 0.30 || Math.hypot(dx - n * 0.3, dy + n * 0.5) < n * 0.15)) color = mix(pal.moon, pal.far, 0.25f);
            above(cx + dx, cy + dy, color);
        }
    }

    @Override void stars(float strength) {
        if (strength < 0.15f) return;
        Random rnd = new Random(7);
        int n = Math.round(wide * base / 170 * strength);
        for (int i = 0; i < n; i++) {
            int x = rnd.nextInt(wide), y = rnd.nextInt(Math.max(1, Math.round(base * 0.8f)));
            if (inWords(x, y)) continue;
            dot(x, y, alpha(ink, 0.9f));
            if (i % 6 == 0) for (int k = -1; k <= 1; k += 2) {
                dot(x + k, y, alpha(ink, 0.45f));
                dot(x, y + k, alpha(ink, 0.45f));
            }
        }
    }

    @Override void cloud(Cloud k, int bright, int under) {
        int rimColor = mix(under, pal.landDark, 0.50f), top = mix(bright, Color.WHITE, 0.45f * light);
        float tall = k.bottom - k.top;
        for (int y = (int) Math.floor(k.top); y <= k.bottom; y++) for (int x = (int) Math.floor(k.left); x <= k.right; x++) {
            if (!k.has(x, y)) continue;
            boolean rim = !k.has(x - 1, y) || !k.has(x + 1, y) || !k.has(x, y - 1) || !k.has(x, y + 1);
            float down = (y - k.top) / tall;
            boolean shaded = down > 0.76f || down > 0.60f && ((x + y) & 1) == 0;
            above(x, y, rim ? rimColor : shaded ? under : k.has(x, y - 3) ? bright : top);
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

    @Override void bolts(float bx) {
        float from = boltFrom(), tall = (base - from) * 0.92f;
        int i = 0, core = darkInk ? 0xFFF3C04A : 0xFFFFF6D0, side = darkInk ? 0xFFA8690F : pal.sunHigh;
        for (float x : boltPlaces(bx)) {
            float flip = i++ % 2 == 0 ? 1 : -1;
            for (int part = BOLT.length - 1; part >= 0; part--) for (int k = 1; k < BOLT[part].length; k++) {
                float[] a = BOLT[part][k - 1], b = BOLT[part][k];
                int steps = Math.max(1, Math.round((b[1] - a[1]) * tall * 2));
                for (int q = 0; q <= steps; q++) {
                    float t = q / (float) steps;
                    int px = Math.round(x + flip * (a[0] + (b[0] - a[0]) * t) * tall), py = Math.round(from + (a[1] + (b[1] - a[1]) * t) * tall);
                    if (part == 0 && a[1] < 0.6f) above(px + 1, py, side);
                    above(px, py, part == 0 ? core : side);
                }
            }
        }
    }

    // ---- Easter eggs: paths are stamped onto the grid

    private void stamp(Path p, int color, float width) {
        Bitmap b = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888);
        Paint flat = new Paint();
        flat.setColor(color);
        if (width > 0) {
            flat.setStyle(Paint.Style.STROKE);
            flat.setStrokeWidth(width);
        }
        new Canvas(b).drawPath(p, flat);
        int[] got = new int[wide * high];
        b.getPixels(got, 0, wide, 0, 0, wide, high);
        b.recycle();
        for (int i = 0; i < got.length; i++) if (got[i] >>> 24 > 127) cells[i] = got[i];
    }

    @Override boolean sprite(String[] rows, float x, float y) {
        int k = eggSize >= 1.5f ? 2 : 1; // cells only grow in whole steps
        int left = Math.round(x) - rows[0].length() * k / 2, top = Math.round(y) - rows.length * k;
        for (int j = 0; j < rows.length * k; j++) for (int i = 0; i < rows[0].length() * k; i++) {
            int color = letter(rows[j / k].charAt(i / k));
            if (color != 0) dot(left + i, top + j, color);
        }
        return true;
    }

    private int letter(char k) {
        switch (k) {
            case 'n': return alpha(nearColor(), 0.9f);
            case 'H': return mix(pal.near, rimColor(), 0.45f);
            case 'h': return mix(pal.near, pal.landDark, 0.25f);
            case 'k': return 0xFF1D2B28;
            case 'g': return 0xFF4FBF72;
            case 'o': return 0xFFFFB45C;
            case 'r': return 0xFFFF5A72;
            case 'b': return 0xFF6CC8FF;
            case 'v': return 0xFFA79BF0;
            case 'W': return 0xFFEAF6FF;
            case 'l': return dim(pal.land);
            case 'D': return 0xFF3F6B3A;
            case 'G': return 0xFFA3C08A;
            case 'E': return 0xFF6F9264;
            case 'F': return 0xFF40593E;
            case 't': return 0xFF66492E;
            case 'T': return 0xFF93714A;
            case 'm': return 0xFF8A9860;
            case 'e': return 0xFF625C4F;
            case 'X': return 0xFF827A68;
            case 'R': return 0xFFA83C2A;
            case 'q': return 0xFF9A7748;
            case 'y': return light < 0.6f ? 0xFFFFC65C : 0xFFCDB878;
            case 'w': return light < 0.6f ? 0xFFFFC65C : 0xFF4A4528;
            default: return 0;
        }
    }

    private static final String[][] MARKS = {null, {"..#..", "..#..", ".###.", "#####", "#####", ".###."}, {"#.#.#", ".###.", "#####", ".###.", "#.#.#"}, {"...#.", "..#..", ".####", "..#..", ".#..."}};

    @Override void mark(int kind, float x, float y) {
        String[] rows = MARKS[kind];
        int left = Math.round(x) - 2, top = Math.round(y) - rows.length / 2, halo = darkInk ? pal.lightInk : pal.landDark;
        for (int pass = 0; pass < 2; pass++) for (int j = 0; j < rows.length; j++) for (int i = 0; i < 5; i++) {
            if (rows[j].charAt(i) != '#') continue;
            if (pass == 1) above(left + i, top + j, markColor(kind));
            else for (int d = -1; d <= 1; d += 2) {
                above(left + i + d, top + j, halo);
                above(left + i, top + j + d, halo);
            }
        }
    }

    @Override void shape(Path p, int color) { stamp(p, color, 0); }
    @Override void solid(Path p, int color) { stamp(p, color, 0); }
    @Override void mist(Path p, int color, float strength) { stamp(p, alpha(mix(color, pal.cloudUnder, 0.6f - 0.6f * strength), 0.92f), 0); }
    @Override void model(Path p, int color, int rim) { stamp(p, color, 0); }
    @Override void trace(Path p, int color, float width) { stamp(p, color, Math.max(1.4f, width)); }

    @Override void lamp(float x, float y, float size, int color) {
        int px = Math.round(x), py = Math.round(y);
        for (int d = -1; d <= 1; d += 2) {
            dot(px + d, py, alpha(color, 0.45f));
            dot(px, py + d, alpha(color, 0.45f));
        }
        dot(px, py, mix(color, Color.WHITE, 0.35f));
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
        int dark = dim(white ? pal.landDeep : pal.landDark), rim = dim(white ? 0xFFFFFFFF : pal.landRim), mid = dim(white ? mix(pal.snowLight, pal.cloudUnder, 0.22f) : pal.land), deep = dim(white ? mix(pal.snowLight, pal.cloudUnder, 0.55f) : pal.landDeep);
        if (!inner) for (int from = 0; from < wide; from += 120) for (int at : new int[] {14, 21, 74}) if (open(from + at)) pine(from + at, white);
        for (int x = 0; x < wide; x++) {
            int top = Math.round(hill(x, 0, hillSize())), side = Math.min(x, wide - 1 - x);
            for (int y = top; y < high; y++) {
                int d = y - top;
                if (side < 6 && ((x + y) & 1) == 0 || side < 2) continue; // dithered ends
                if (y == high - 1 && (x & 1) == 0) continue;
                int color = d < (thick >= 1.4f ? 2 : 1) ? dark : d == 1 ? rim : d <= 3 ? (d == 3 && x % 5 < 2 ? deep : mid) : (d < 6 && ((x + y) & 1) == 0 ? mid : deep);
                dot(x, y, color);
            }
        }
    }

    private boolean open(int x) {
        if (!bodyUp && Math.abs(x - risingX()) < 12) return false;
        for (float[] b : busy) if (Math.abs(x - b[0]) < b[2] + 4 && b[1] + b[3] > base - 6) return false;
        return true;
    }

    private void pine(int x, boolean white) {
        int foot = Math.round(hill(x, 0, hillSize())), tall = Math.max(5, Math.min(11, Math.round(h * 0.13f)));
        if (x < 8 || x > wide - 9) return;
        dot(x, foot - 1, dim(0xFF6B4226));
        for (int k = 0; k < tall; k++) {
            int half = (tall - k) / 3 - (k % 3 == 2 ? 1 : 0);
            for (int dx = -Math.max(0, half); dx <= half; dx++) dot(x + dx, foot - 2 - k, dim(white && k % 3 == 2 ? 0xFFF4F8FF : dx < 0 ? pal.tree : mix(pal.tree, pal.landDark, 0.5f)));
        }
        dot(x, foot - 2 - tall, dim(white ? 0xFFF4F8FF : mix(pal.tree, pal.landDark, 0.5f)));
    }

    // ---- While neither the sun nor the moon is up

    @Override void dawning(int body, float gx, float near) {
        int color = body == Sky.SUN ? pal.sunLow : darkInk ? 0xFF7E94D8 : 0xFFBFD2FF;
        float reach = r * (2.2f + 1.3f * near);
        for (int y = 0; y < base; y++) for (int x = 0; x < wide; x++) {
            double d = Math.hypot((x - gx) / 1.6, y - base) / reach;
            if (x < 10) d += (10 - x) * 0.07;
            if (d < (0.55 + 0.45 * near) * (1 - BAYER[(y & 3) * 4 + (x & 3)] / 17.0)) above(x, y, alpha(color, 0.30f + 0.17f * near));
        }
    }

    @Override void waiting(float gx, float gy, float q, float near) {
        int x = Math.round(gx), y = Math.round(gy), n = Math.round(q);
        for (int i = 0; i < 2; i++) for (int k = -2; k <= 2; k++) dot(x + k, y - 5 - 3 * i + Math.abs(k), alpha(ink, 0.55f + 0.2f * near));
        if (n >= 4) for (int i = 0; i <= 8; i++) dot(x + (int) Math.round(n * Math.cos(Math.PI * i / 8)), y + 1 + (int) Math.round(n * Math.sin(Math.PI * i / 8)), alpha(pal.lightInk, 0.55f + 0.2f * near));
    }

    private static final String[] SUN_UP = {".....#.....", "..#.....#..", "....###....", "#..#####..#", "...#####...", "###########"}, MOON_UP = {"....###....", "...##......", "..###......", "..####...#.", "...######..", "###########"};

    @Override float[] wordsAt() { return new float[] {w / 2, wordsY(), (plain(nextText).length() * 4 + 15) / 2f + 2, 6}; }

    @Override void words(int body) {
        String text = plain(nextText);
        int left = Math.round(words[0] - words[2]) + 2, y = Math.round(words[1]) - 3;
        String[] rows = body == Sky.SUN ? SUN_UP : MOON_UP;
        for (int pass = 0; pass < 2; pass++) for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            if (rows[j].charAt(i) != '#') continue;
            if (pass == 1) dot(left + i, y - 1 + j, Color.WHITE);
            else for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) dot(left + i + dx, y - 1 + j + dy, pal.landDark);
        }
        write(text, left + 15, y);
    }

    // ---- 3x5 letters

    private static final String KEYS = "0123456789:.-apmCF\u00B0sdeinoru";
    private static final int[][] FONT = { // five rows, three bits each
            {7, 5, 5, 5, 7}, {2, 6, 2, 2, 7}, {7, 1, 7, 4, 7}, {7, 1, 3, 1, 7}, {5, 5, 7, 1, 1}, {7, 4, 7, 1, 7}, {7, 4, 7, 5, 7}, {7, 1, 1, 2, 2}, {7, 5, 7, 5, 7}, {7, 5, 7, 1, 7},
            {0, 2, 0, 2, 0}, {0, 0, 0, 0, 2}, {0, 0, 7, 0, 0}, {2, 5, 7, 5, 5}, {6, 5, 6, 4, 4}, {5, 7, 7, 5, 5}, {7, 4, 4, 4, 7}, {7, 4, 6, 4, 4}, {2, 5, 2, 0, 0}, {7, 4, 7, 1, 7}, {6, 5, 5, 5, 6},
            {7, 4, 6, 4, 7}, {7, 2, 2, 2, 7}, {6, 5, 5, 5, 5}, {7, 5, 5, 5, 7}, {6, 5, 6, 5, 5}, {5, 5, 5, 5, 7}};

    private static String plain(String s) { return s.toLowerCase(java.util.Locale.ROOT).replaceAll("(?<=[a-z])\\.", "").replace('c', 'C').replace('f', 'F').replaceAll("[\\s\\u00A0\\u202F]+", " "); }

    private void write(String text, int x) { write(text, x, high - 7); }

    private void write(String text, int x, int y) {
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < text.length(); i++) {
            int k = KEYS.indexOf(text.charAt(i));
            if (k < 0) continue;
            for (int row = 0; row < 5; row++) for (int col = 0; col < 3; col++) {
                if ((FONT[k][row] >> 2 - col & 1) == 0) continue;
                int px = x + i * 4 + col, py = y + row;
                if (pass == 1) dot(px, py, Color.WHITE);
                else for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) dot(px + dx, py + dy, pal.landDark);
            }
        }
    }

    @Override void labels() {
        if (riseText != null) {
            write(plain(riseText), 7);
            write(plain(setText), wide - 6 - plain(setText).length() * 4);
        }
        if (tempText != null) write(plain(tempText), (wide - plain(tempText).length() * 4) / 2);
    }
}
