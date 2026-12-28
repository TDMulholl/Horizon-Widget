package ca.horizon.widget;

import android.graphics.Path;
import android.graphics.RectF;
import java.util.Random;

/** One outline made of round puffs on a shared base, used for a single cloud and for a whole overcast bank. */
final class Cloud {
    float[][] puffs; // x, y, radius
    float left, right, top = Float.MAX_VALUE, bottom, slab;

    /** A cloud with its flat base at y. It rises toward the middle, off centre by a little so that no two look alike. */
    static Cloud single(float cx, float y, float size, int lobes, float lean) {
        Cloud k = new Cloud();
        k.puffs = new float[lobes][];
        k.bottom = y;
        k.slab = size * 0.26f;
        float at = 0;
        for (int i = 0; i < lobes; i++) {
            double place = (i + 0.5) / lobes + lean * 0.16;
            float r = size * (0.15f + 0.24f * (float) Math.pow(Math.max(0, Math.sin(Math.PI * Math.min(1, Math.max(0, place)))), 1.3)) * (i % 2 == 0 ? 1 : 0.92f);
            if (i > 0) at += (k.puffs[i - 1][2] + r) * 0.68f;
            k.puffs[i] = new float[] {at, y - Math.max(r, k.slab / 2), r};
        }
        float mid = (k.puffs[0][0] - k.puffs[0][2] + at + k.puffs[lobes - 1][2]) / 2;
        for (float[] p : k.puffs) p[0] += cx - mid;
        return k.measure(size * 0.06f);
    }

    /** An unbroken layer from x0 to x1. */
    static Cloud bank(float x0, float x1, float y, float size, long seed) {
        Random rnd = new Random(seed);
        java.util.ArrayList<float[]> all = new java.util.ArrayList<float[]>();
        for (float x = x0 + size * 0.2f; x < x1 - size * 0.15f; ) {
            float end = Math.min(1, Math.min(x - x0, x1 - x) / (size * 0.9f)); // thins out toward both ends
            // broad swells, with a little chance on top, so that it does not read as a row of beads
            double swell = 0.5 + 0.32 * Math.sin(x / size * 1.35 + seed) + 0.18 * Math.sin(x / size * 3.1 + seed * 2);
            float r = size * (0.15f + (0.05f + 0.20f * (float) swell + 0.07f * rnd.nextFloat()) * end);
            all.add(new float[] {x, y - r * (0.93f + 0.07f * rnd.nextFloat()), r});
            x += r * (0.80f + 0.35f * rnd.nextFloat());
        }
        Cloud k = new Cloud();
        k.puffs = all.toArray(new float[0][]);
        k.bottom = y;
        k.slab = size * 0.26f;
        return k.measure(0);
    }

    private Cloud measure(float out) {
        left = puffs[0][0] - puffs[0][2] - out;
        right = puffs[puffs.length - 1][0] + puffs[puffs.length - 1][2] + out;
        for (float[] p : puffs) top = Math.min(top, p[1] - p[2]);
        return this;
    }

    boolean has(float x, float y) {
        if (y <= bottom && y >= bottom - slab && x >= left && x <= right) {
            float half = slab / 2, in = Math.min(x - left, right - x);
            if (in >= half || Math.hypot(half - in, y - (bottom - half)) <= half) return true;
        }
        for (float[] p : puffs) if (Math.abs(x - p[0]) <= p[2] && Math.hypot(x - p[0], y - p[1]) <= p[2]) return true;
        return false;
    }

    Path path() {
        Path all = new Path();
        all.addRoundRect(new RectF(left, bottom - slab, right, bottom), slab / 2, slab / 2, Path.Direction.CW);
        for (float[] p : puffs) {
            Path q = new Path();
            q.addCircle(p[0], p[1], p[2], Path.Direction.CW);
            all.op(q, Path.Op.UNION);
        }
        return all;
    }
}
