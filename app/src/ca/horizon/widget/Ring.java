package ca.horizon.widget;

import android.graphics.Matrix;
import android.graphics.Path;

/** The One Ring: a band seen a little from above and tilted, in the parts that each theme paints its own way. */
final class Ring {
    private static final float FLAT = 0.42f, DEEP = 0.235f, INSIDE = 0.91f, TILT = -9; // height of the opening, half the band's height, inner width, degrees

    final float x, y, wide; // wide: half its width
    final Path front = new Path(), back, lip, edge, script = new Path(); // the outer face, the inner face behind the opening, the upper rim, the outline and the letters
    private final Matrix turn = new Matrix();

    Ring(float x, float y, float wide) {
        this.x = x;
        this.y = y;
        this.wide = wide;
        turn.setRotate(TILT, x, y);
        float d = wide * DEEP;
        Path top = oval(y - d, 1), hole = oval(y - d, INSIDE), under = oval(y + d, INSIDE);
        front.addRect(x - wide, y - d, x + wide, y + d, Path.Direction.CW);
        front.op(oval(y + d, 1), Path.Op.UNION);
        edge = new Path(front);
        edge.op(top, Path.Op.UNION);
        front.op(top, Path.Op.DIFFERENCE);
        lip = new Path(top);
        lip.op(hole, Path.Op.DIFFERENCE);
        back = new Path(hole);
        back.op(under, Path.Op.DIFFERENCE);
        Path through = new Path(hole); // the sky shows here
        through.op(under, Path.Op.INTERSECT);
        edge.op(through, Path.Op.DIFFERENCE);
        for (Path p : new Path[] {front, lip, back, edge}) p.transform(turn);
        write(false, 11, 0.90f, 0.080f);
        write(true, 9, 0.78f, 0.062f);
    }

    private Path oval(float middle, float share) {
        Path p = new Path();
        p.addOval(x - wide * share, middle - wide * share * FLAT, x + wide * share, middle + wide * share * FLAT, Path.Direction.CW);
        return p;
    }

    // In the manner of the inscription's flowing Tengwar: slanted, with long tails, open double bows and marks floating above
    private static final String[] LETTERS = {
            "M0.1 -0.9 Q-0.4 0.9 -1.1 2.1 M-0.1 -0.3 Q0.5 -1.1 0.8 -0.5 Q0.9 0.4 0.1 0.8 Q-0.2 0.9 -0.3 0.6 M0.75 -0.6 Q1.3 -1.1 1.5 -0.5 Q1.5 0.4 0.8 0.8",
            "M1.3 -2.3 Q0.4 -2.2 0.1 -0.8 Q-0.2 0.3 -0.7 0.9 M0 -0.4 Q0.6 -1 0.9 -0.5 Q0.9 0.3 0.3 0.8 Q1.1 1.1 1.6 0.4",
            "M1 -0.8 Q0 -1 -0.4 0 Q-0.5 1 0.4 0.8 Q1.1 0.5 1.3 -0.6 M0.9 0.1 Q0.7 1.6 -0.4 2.2 M0.2 -1.9 L0.21 -1.8 M0.7 -2.2 L0.71 -2.1 M1.1 -1.8 L1.11 -1.7",
            "M-0.7 0.4 Q-0.2 -1.1 0.2 -0.6 Q0.4 0 0 0.8 Q0.6 -1.1 1 -0.6 Q1.2 0 0.8 0.8 Q1.2 1 1.7 0.3 M0.2 -1.7 Q0.6 -2.2 1.1 -1.8",
            "M0.9 -0.7 Q0.2 -1.1 0 -0.4 Q0.1 0.1 0.7 0.1 Q-0.3 0.2 -0.4 0.9 Q-0.1 1.6 0.7 1.2 Q1.4 0.7 1.6 -0.2"};

    private void write(boolean behind, int count, float reach, float size) {
        for (int i = 0; i < count; i++) {
            float at = (float) Math.sin((i / (count - 1f) * 2 - 1) * reach), turned = (float) Math.sqrt(1 - at * at);
            float[] m = flat(at, behind);
            Path p = Eggs.at(LETTERS[(behind ? i * 3 + 1 : i * 2) % LETTERS.length], m[0], m[1], wide * size * 0.80f * turned, wide * size);
            p.transform(turn);
            script.addPath(p);
        }
    }

    private float[] flat(float at, boolean behind) {
        float share = behind ? INSIDE : 1;
        return new float[] {x + wide * share * at, y + (behind ? -1 : 1) * wide * share * FLAT * (float) Math.sqrt(1 - at * at)};
    }

    /** The middle of the band's outer or inner face, at -1 to 1 of its width. */
    float[] on(float at, boolean behind) {
        float[] p = flat(at, behind);
        turn.mapPoints(p);
        return p;
    }
}
