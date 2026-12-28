package ca.horizon.widget;

import android.graphics.Path;
import java.util.Random;

/** The Eye of Sauron: a lidless eye with a slit, wreathed in flames, in the parts that each theme paints its own way. */
final class Eye {
    private static final int POINTS = 72;
    private static final float HIGH = 0.56f; // half the height of the eye, for a half width of 1

    final float x, y, wide; // the middle, and half the width of the eye without its flames
    final Path[] flames; // from the outermost, darkest fire to the innermost, brightest
    final Path eye, slit, veins = new Path();

    Eye(float x, float y, float wide) {
        this.x = x;
        this.y = y;
        this.wide = wide;
        flames = new Path[] {fire(30, 0.84f, 0.115f, 5), fire(38, 0.56f, 0.10f, 12), fire(46, 0.30f, 0.085f, 31)};
        eye = eyeball(1);
        float tall = wide * HIGH * 0.93f, half = wide * 0.105f;
        slit = new Path();
        slit.moveTo(x, y - tall);
        slit.cubicTo(x + half * 1.35f, y - tall * 0.35f, x + half * 1.35f, y + tall * 0.35f, x, y + tall);
        slit.cubicTo(x - half * 1.35f, y + tall * 0.35f, x - half * 1.35f, y - tall * 0.35f, x, y - tall);
        slit.close();
        Random rnd = new Random(8);
        for (int i = 0; i < 34; i++) { // streaks that run from the slit outward
            double a = (i + 0.7 * rnd.nextFloat()) * 2 * Math.PI / 34;
            if (Math.abs(Math.cos(a)) < 0.25) continue;
            float[] from = rim(a, 0.30f + 0.15f * rnd.nextFloat()), to = rim(a, 0.62f + 0.30f * rnd.nextFloat());
            veins.moveTo(from[0], from[1]);
            veins.quadTo((from[0] + to[0]) / 2, (from[1] + to[1]) / 2 + wide * 0.05f * (rnd.nextFloat() - 0.5f), to[0], to[1]);
        }
    }

    /** A point on the eye's edge, which comes to a corner at both sides; share draws it in or out. */
    private float[] rim(double a, float share) {
        double s = Math.sin(a);
        return new float[] {x + wide * share * (float) Math.cos(a), y + wide * share * HIGH * (float) (s * Math.pow(Math.abs(s), 0.25))};
    }

    /** Tongues of fire all around: each leaves the eye outward, is drawn upward by the heat, sways and thins out to nothing. */
    private Path fire(int tongues, float reach, float thick, int seed) {
        Random rnd = new Random(seed);
        Path all = new Path();
        all.addPath(eyeball(1.02f));
        int steps = 9;
        for (int i = 0; i < tongues; i++) {
            double a = (i + 0.6 * (rnd.nextFloat() - 0.5)) * 2 * Math.PI / tongues, up = -Math.sin(a), side = Math.abs(Math.cos(a));
            float[] at = rim(a, 0.93f);
            float len = wide * reach * (0.45f + 0.55f * rnd.nextFloat()) * (float) (0.72 + 0.28 * Math.max(up, side * side)), half = wide * thick * (0.75f + 0.5f * rnd.nextFloat());
            double turn = Math.atan2(Math.sin(a) * 1.3, Math.cos(a)), sway = rnd.nextFloat() * 6.28, bend = 0.35 + 0.35 * rnd.nextFloat();
            // toward straight up, the short way round
            double lift = -Math.PI / 2 - turn;
            while (lift < -Math.PI) lift += 2 * Math.PI;
            while (lift > Math.PI) lift -= 2 * Math.PI;
            if (up < -0.6) lift *= 0.35; // under the eye they lick along it
            float[][] left = new float[steps + 1][], right = new float[steps + 1][];
            float px = at[0], py = at[1];
            for (int k = 0; k <= steps; k++) {
                float t = k / (float) steps, w = half * (1 - t) * (1 + 0.5f * (float) Math.sin(t * 3));
                double way = turn + lift * bend * t * 1.6 + 0.55 * t * Math.sin(sway + t * 5);
                float nx = -(float) Math.sin(way), ny = (float) Math.cos(way);
                left[k] = new float[] {px + nx * w, py + ny * w};
                right[k] = new float[] {px - nx * w, py - ny * w};
                px += (float) Math.cos(way) * len / steps;
                py += (float) Math.sin(way) * len / steps;
            }
            Path p = new Path();
            p.moveTo(left[0][0], left[0][1]);
            for (int k = 1; k <= steps; k++) p.lineTo(left[k][0], left[k][1]);
            for (int k = steps - 1; k >= 0; k--) p.lineTo(right[k][0], right[k][1]);
            p.close();
            all.op(p, Path.Op.UNION);
        }
        return all;
    }

    private Path eyeball(float share) {
        Path p = new Path();
        for (int i = 0; i < POINTS; i++) {
            float[] at = rim(i * 2 * Math.PI / POINTS, share);
            if (i == 0) p.moveTo(at[0], at[1]); else p.lineTo(at[0], at[1]);
        }
        p.close();
        return p;
    }
}
