package ca.horizon.widget;

import android.graphics.Path;
import android.graphics.RectF;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Middle-earth on the cover screen, Starfleet on the inner one: small and far off. The settings, the clock, the sky and the date choose which. */
final class Eggs {
    private static final int FIRE = 0xFFFF8A2B, EMBER = 0xFFE2471C, LAMP = 0xFFFFC65C, BLUE = 0xFF6CC8FF, RED = 0xFFFF4D6D, BORG = 0xFF56E07A;

    private final Scene s;
    private final Calendar cal;
    private final float hours; // since local midnight
    private final int date; // month * 100 + day

    private Eggs(Scene scene) {
        s = scene;
        cal = Calendar.getInstance(s.zone);
        cal.setTimeInMillis(s.now);
        hours = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f;
        date = (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH);
    }

    // ---- Which one

    static final int NONE = 0, WALKERS = 1, MORDOR = 2, HOBBIT_HOLE = 3, EAGLES = 4, NAZGUL = 5, RIDER = 6, EYE = 7, BEACONS = 8, EVENSTAR = 9, FIREWORKS = 10, DOOM = 11;
    static final int STATION = 21, WORMHOLE = 22, GALAXY = 23, INTREPID = 24, DEFIANT = 25, LANDED = 26, CUBE = 27, INSIGNIA = 28, LIGHTS = 29, WARP = 30;

    /** One that can be switched on and off: its number, its name and when it shows. */
    static final class Kind {
        final int id;
        final boolean inner, moment; // a moment has its own time; the others take turns
        final String name, when;

        Kind(int id, boolean inner, boolean moment, String name, String when) {
            this.id = id;
            this.inner = inner;
            this.moment = moment;
            this.name = name;
            this.when = when;
        }
    }

    static final Kind[] KINDS = {
            new Kind(HOBBIT_HOLE, false, false, "Hobbit hole", "Lit windows after dark"),
            new Kind(MORDOR, false, false, "Mordor", "Barad-d\u00FBr and Mount Doom, far to the east"),
            new Kind(WALKERS, false, false, "The road to Mordor", "Four hobbits, then the Fellowship, then Frodo, Sam and Gollum as the day goes on"),
            new Kind(EAGLES, false, false, "The Eagles", "By day, in a mostly clear sky"),
            new Kind(EVENSTAR, false, false, "The star of E\u00E4rendil", "After dark, in a mostly clear sky"),
            new Kind(RIDER, false, true, "Gandalf at first light", "Just after sunrise"),
            new Kind(EYE, false, true, "The Eye of Sauron", "Takes the place of the midday sun, for half an hour"),
            new Kind(BEACONS, false, true, "The beacons of Gondor", "At dusk, one after another"),
            new Kind(NAZGUL, false, true, "Nazg\u00FBl", "During thunderstorms"),
            new Kind(FIREWORKS, false, true, "Bilbo\u2019s birthday", "Fireworks on the night of September 22"),
            new Kind(DOOM, false, true, "The fall of Sauron", "All day on March 25"),
            new Kind(STATION, true, false, "Deep Space Nine", "Low over the horizon"),
            new Kind(GALAXY, true, false, "Enterprise-D", "Crosses the sky during its turn"),
            new Kind(INTREPID, true, false, "Voyager", "Crosses the sky during its turn"),
            new Kind(DEFIANT, true, false, "Defiant", "Crosses the sky during its turn"),
            new Kind(LANDED, true, false, "Voyager, landed", "Down on the horizon"),
            new Kind(INSIGNIA, true, false, "Combadge constellation", "After dark, in a mostly clear sky"),
            new Kind(WORMHOLE, true, true, "The wormhole", "Opens beside Deep Space Nine as its turn begins"),
            new Kind(LIGHTS, true, true, "Four lights", "From 4:00 to 4:15 PM"),
            new Kind(CUBE, true, true, "Borg cube", "During thunderstorms"),
            new Kind(WARP, true, true, "First Contact Day", "The Enterprise at warp on April 5")};

    private boolean on(int id) { return !s.eggsOff.contains(id); }

    /** What shows now: first the moments that belong to this time, sky or date, then those whose turn it is, up to the number set. */
    static int[] pick(Scene s) {
        if (s.only != NONE) return new int[] {s.only};
        Eggs e = new Eggs(s);
        List<Integer> show = new ArrayList<Integer>(), now = new ArrayList<Integer>();
        e.moments(now);
        for (int id : s.called) if (e.may(id, now, show)) show.add(id);
        for (int id : now) if (!show.contains(id)) show.add(id);
        e.turns(show);
        int[] all = new int[Math.min(show.size(), s.eggCount)];
        for (int i = 0; i < all.length; i++) all[i] = show.get(i);
        return all;
    }

    /** Whether a double tap may bring it up beside the others: it is switched on, and at home in this light or moment. */
    private boolean may(int id, List<Integer> moments, List<Integer> beside) {
        for (Kind k : KINDS) if (k.id == id) return k.inner == s.inner && on(id) && !beside.contains(id) && (k.moment ? moments.contains(id) : fits(id, beside));
        return false;
    }

    /**
     * The next ones for a scene that has been drawn, as many as show at once. They come off a shuffled deck, so that each has had its turn before one
     * comes again. Changes the deck; empty if there is nothing to show.
     */
    static int[] next(Scene s, List<Integer> deck, java.util.Random rnd) {
        Eggs e = new Eggs(s);
        List<Integer> moments = new ArrayList<Integer>(), next = new ArrayList<Integer>(), old = new ArrayList<Integer>();
        e.moments(moments);
        for (int id : s.shown) old.add(id);
        for (int round = 0; round < 3 && next.size() < s.eggCount; round++) { // what is left of the deck, a new deck, then those that show already
            if (round == 1) {
                List<Integer> fresh = new ArrayList<Integer>();
                for (Kind k : KINDS) if (k.inner == s.inner && !next.contains(k.id) && !deck.contains(k.id)) fresh.add(k.id);
                java.util.Collections.shuffle(fresh, rnd);
                deck.addAll(fresh);
            }
            for (int i = 0; i < deck.size() && next.size() < s.eggCount; i++) {
                int id = deck.get(i);
                if (round < 2 && old.contains(id) || !e.may(id, moments, next)) continue;
                next.add(id);
                deck.remove(i--);
            }
        }
        int[] all = new int[next.size()];
        for (int i = 0; i < all.length; i++) all[i] = next.get(i);
        return all;
    }

    private void moments(List<Integer> show) {
        boolean storm = s.weather != null && s.weather.thunder();
        if (s.inner) {
            if (storm && on(CUBE)) show.add(CUBE); // resistance is futile
            if (date == 405 && on(WARP)) show.add(WARP);
            if (hours >= 16 && hours < 16.25f && on(LIGHTS)) show.add(LIGHTS); // there are four
            return;
        }
        if (date == 325 && on(DOOM)) show.add(DOOM); // the Ring is destroyed
        if (date == 922 && !s.dayTime && on(FIREWORKS)) show.add(FIREWORKS);
        if (storm && on(NAZGUL)) show.add(NAZGUL);
        if (s.dayTime && s.pass != null) {
            if (Math.abs(s.now - (s.pass.rise + s.pass.set) / 2) < 15 * 60000L && on(EYE)) show.add(EYE);
            if (s.pass.progress(s.now) < 0.08 && on(RIDER)) show.add(RIDER); // "Look to my coming at first light"
        }
        if (!s.dayTime && s.light > 0 && hours >= 12 && on(BEACONS)) show.add(BEACONS); // lit one by one as the light goes
    }

    // Time is cut into turns of the length set, counted from local midnight on January 1, 1970.
    private long localMinutes(long t) { return (t + s.zone.getOffset(t)) / 60000L; }
    private long turn() { return localMinutes(s.now) / s.eggCycle; }
    private float turnPart() { return (localMinutes(s.now) % s.eggCycle) / (float) s.eggCycle; }

    /** Every turn belongs to someone; how often sets the share of turns that show it. The golden ratio spreads those evenly, at other hours each day. */
    private void turns(List<Integer> show) {
        long turn = turn();
        double spread = turn * 0.6180339887498949;
        if ((spread - Math.floor(spread)) * 100 >= s.eggOften) return;
        // Day or night is taken from the start of the turn, so that nothing changes in the middle of it.
        boolean night = !Sky.isUp(Sky.SUN, s.now - (long) (turnPart() * s.eggCycle * 60000L), s.lat, s.lon);
        List<Integer> pool = new ArrayList<Integer>();
        for (Kind k : KINDS) {
            if (k.inner != s.inner || k.moment || !on(k.id)) continue;
            if (s.eggCycle < 1440 && (k.id == EAGLES && night || (k.id == EVENSTAR || k.id == INSIGNIA) && !night)) continue;
            pool.add(k.id);
        }
        int n = pool.size(), placed = 0;
        if (n == 0) return;
        // With turns shorter than a day the order also moves on by the day, or the same hour would always bring the same one.
        long perDay = 1440 / s.eggCycle, move = 0;
        while (perDay > 1 && move < 3 && (perDay + move) * s.eggCount % n == 0) move++;
        long start = turn + localMinutes(s.now) / 1440 * move;
        for (int i = 0; i < n * 2 && placed < s.eggCount; i++) {
            long at = start * s.eggCount + i;
            int id = pool.get(s.eggShuffle ? shuffled(at / n, n)[(int) (at % n)] : (int) (at % n));
            if (show.contains(id) || !fits(id, show)) continue;
            show.add(id);
            placed++;
        }
    }

    /** A new order for every round, that does not begin with what ended the round before. */
    private static int[] shuffled(long round, int n) {
        int[] order = order(round, n);
        if (n > 2 && order[0] == order(round - 1, n)[n - 1]) {
            int first = order[0];
            order[0] = order[1];
            order[1] = first;
        }
        return order;
    }

    private static int[] order(long round, int n) {
        java.util.Random rnd = new java.util.Random(round * 7919 + 17);
        int[] order = new int[n];
        for (int i = 0; i < n; i++) order[i] = i;
        for (int i = n - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1), was = order[i];
            order[i] = order[j];
            order[j] = was;
        }
        return order;
    }

    /** Not in this light, or not beside what is already there. */
    private boolean fits(int id, List<Integer> show) {
        if (id == EAGLES) return s.dayTime && s.cover <= 60;
        if (id == EVENSTAR || id == INSIGNIA) return !s.dayTime && s.cover <= 60;
        if (id == MORDOR) return !show.contains(DOOM) && !show.contains(BEACONS);
        if (id == GALAXY) return !show.contains(WARP);
        if (id == LANDED) return !show.contains(INTREPID); // there is one Voyager
        return id != INTREPID || !show.contains(LANDED);
    }

    /** What flies or shines: drawn before the horizon. */
    static void sky(Scene s, int egg) {
        s.eggBegins();
        Eggs e = new Eggs(s);
        float base = s.base, u = e.man() / 10;
        switch (egg) {
            case EAGLES: {
                float x = e.inSky(0.68f, base * 0.44f, 25 * u, 9 * u), y = base * 0.46f;
                x -= 7 * u;
                e.eagle(x, y, u);
                e.eagle(x + 13 * u, y - 5 * u, u * 0.72f);
                e.eagle(x + 21 * u, y + 2 * u, u * 0.60f);
                break;
            }
            case NAZGUL: e.nazgul(e.inSky(0.50f, base * 0.60f, 17 * u, 10 * u), base * 0.60f, u * 1.15f); break;
            case EVENSTAR: e.star(e.inSky(0.80f, base * 0.42f, 4 * u, 4 * u), base * 0.42f, u * 2.2f); break;
            case FIREWORKS: {
                float x = e.inSky(0.72f, base * 0.52f, s.w * 0.12f, u * 12);
                e.burst(x, base * 0.44f, u * 7, LAMP);
                e.burst(x - s.w * 0.10f, base * 0.56f, u * 4.6f, EMBER);
                e.burst(x + s.w * 0.10f, base * 0.60f, u * 5, 0xFF7FBF6A);
                break;
            }
            case WORMHOLE: e.station(true); break;
            case STATION: e.station(e.on(WORMHOLE) && s.only == NONE && e.turnPart() * s.eggCycle < Math.max(5, Math.min(15, s.eggCycle / 4f))); break;
            case GALAXY: case INTREPID: case DEFIANT: case WARP: e.ship(egg); break;
            case CUBE: e.cube(); break;
            case INSIGNIA: e.insignia(e.inSky(0.42f, base * 0.30f, 14 * s.dp * s.eggSize, 14 * s.dp * s.eggSize), base * 0.30f, base * 0.24f * s.eggSize); break;
            case LIGHTS: {
                float gap = 9 * s.dp * s.eggSize, mid = e.inSky(0.60f, base * 0.62f, 2 * gap, 3 * s.dp);
                for (int i = 0; i < 4; i++) s.lamp(mid + (i - 1.5f) * gap, base * 0.62f, 1.1f * s.dp * s.eggSize, 0xFFFFF3D0);
                break;
            }
            default:
        }
        s.eggEnds();
    }

    /** What stands on the ground: drawn just before the horizon line. */
    static void land(Scene s, int egg) {
        s.eggBegins();
        Eggs e = new Eggs(s);
        float u = e.man() / 10;
        switch (egg) {
            case WALKERS: e.walkers(u); break;
            case RIDER: e.rider(e.onGround(0.34f, 14 * u, 9 * u), u); break;
            case MORDOR: e.mordor(u, false); break;
            case DOOM: e.mordor(u, true); break;
            case HOBBIT_HOLE: e.hobbitHole(u); break;
            case BEACONS: e.beacons(u); break;
            case LANDED: e.landed(); break;
            default:
        }
        s.eggEnds();
    }

    /** The free place nearest to x: clear of the sun or moon, of its cloud and of the forecast marks. */
    private float free(float x, float y, float wide, float high, float side) {
        float left = Math.max(side, s.w * 0.03f) + wide, right = s.w - left, step = 2 * s.dp;
        if (left > right) left = right = s.w / 2;
        x = Math.max(left, Math.min(right, x));
        for (int i = 0; i * step < s.w; i++) for (int way = 1; way >= -1; way -= 2) {
            float at = x + way * i * step;
            if (at >= left && at <= right && !taken(at, y, wide, high)) return keep(at, y, wide, high);
        }
        return keep(x, y, wide, high);
    }

    private float keep(float x, float y, float wide, float high) {
        s.busy.add(new float[] {x, y, wide, high});
        return x;
    }

    private boolean taken(float x, float y, float wide, float high) {
        if (s.bodyUp && x + wide > s.sunX - s.r * 1.5f && x - wide < s.sunX + s.r * (s.cover > 30 ? 2.6f : 1.5f) && Math.abs(y - s.sunY) < high + s.r * 1.4f) return true;
        for (float[] b : s.busy) if (Math.abs(x - b[0]) < wide + b[2] + 4 * s.dp && Math.abs(y - b[1]) < high + b[3]) return true;
        for (float[] m : s.marks) if (Math.abs(x - m[0]) < wide + 6 * s.dp && Math.abs(y - m[1]) < high + 6 * s.dp) return true;
        return false;
    }

    /** What flies low keeps clear of the mountains as well. */
    private float inSky(float share, float y, float wide, float high) { return free(s.w * share, y, wide, high, y + high > s.base - s.sceneryHeight() ? s.w * s.scenery() : 0); }

    /** For what stands on the ground: also clear of the theme's own mountains. */
    private float onGround(float share, float wide, float high) { return free(s.w * share, s.base - high, wide, high, s.w * s.scenery()); }

    /** Distance: everything drawn until end() is let through by this much. */
    private int haze(float strength) { return s.canvas().saveLayerAlpha(0, 0, s.w, s.h, Math.round(255 * Math.min(1, strength + (1 - strength) * Math.max(0, s.eggClear - 0.75f) * 4))); }

    private void end(int layer) { s.canvas().restoreToCount(layer); }

    /** The same scale as the LCARS watch face: 1000 units a year. */
    static String stardate(long now, TimeZone zone) {
        Calendar c = Calendar.getInstance(zone);
        c.setTimeInMillis(now);
        double day = c.get(Calendar.DAY_OF_YEAR) - 1 + (c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)) / 1440.0;
        return String.format(Locale.US, "%.1f", c.get(Calendar.YEAR) % 100 * 1000 + day * 1000 / 366);
    }

    // ---- Middle-earth

    private float ground(float x) { return s.hill(x, 0, s.hillSize()) + 0.6f * s.dp; }

    /** The height of a man, in canvas units. */
    private float man() { return s.eggSize * Math.min(s.base * 0.14f, Math.max(8 * s.dp, Math.min(10.5f * s.dp, s.base * 0.052f))); }

    private static final String[] P_EAGLE = {"n.....n", ".nn.nn.", "...n..."}, P_EAGLE_FAR = {"n...n", ".nnn."};

    private void eagle(float x, float y, float u) {
        if (s.sprite(u > man() / 11 ? P_EAGLE : P_EAGLE_FAR, x, y)) return;
        int layer = haze(0.72f);
        // wings raised, fingers spread at the tips, a fanned tail
        s.solid(at("M-8.6 -3.4 L-7.6 -3.5 L-7.9 -4.2 L-6.6 -3.9 L-6.4 -4.6 Q-3.4 -4.2 -1.1 -1 L-0.7 -1.5 Q0 -2.1 0.8 -1.4 L1.3 -0.9 Q3.6 -4 6.6 -4.3 L6.7 -3.6 L8 -3.8 L7.7 -3.1 L8.7 -2.9"
                + " Q4.4 -2.2 1.4 0.5 L0.9 1.9 L1.1 3 L0.1 2.6 L-0.8 3 L-0.6 1.8 L-1 0.4 Q-4 -2.4 -8.6 -3.4 Z", x, y, u, u), s.nearColor());
        end(layer);
    }

    private static final String[] P_NAZGUL = {"..n.........n..", ".nnn.......nnn.", "nnnnn..nn.nnnnn", "n.n.nnnnnnn.n.n", ".....nnnn......", "...nnn..nn.....", ".nn............"};

    private void nazgul(float x, float y, float u) {
        if (s.sprite(P_NAZGUL, x, y)) return;
        int layer = haze(0.66f);
        s.solid(at("M-13 -3 L-9 -9 Q-5 -8 -2.2 -2 L-1 -2.4 L0.2 -2 Q4 -9 10 -10 L14 -4 Q11.5 -5 10 -2.6 Q8 -4 6 -0.6 Q4 -1.6 2 1.4 Q5 3 9 2.4 Q12 2 14 3.4 Q9 4.4 5 4 Q3 3.8 0.6 2.8"
                + " L-2 2.2 Q-5 2.6 -7.4 1 L-10 1.6 L-9.6 0.2 L-7 -0.4 Q-4.6 0.8 -2.6 0.4 Q-4 -2 -6 -1.6 Q-7 -4 -9 -2.6 Q-10.6 -4.2 -13 -3 Z M-1.6 -2.2 L-1.2 -4.6 Q-0.2 -6.4 0.8 -4.8 L1.5 -2 Z", x, y, u, u), s.nearColor());
        s.trace(at("M-2.2 -2 L-9 -9 M-3.4 -1 L-9.6 -4 M0.6 -1.8 L10 -10 M2 -0.6 L10.2 -4", x, y, u, u), s.rimColor(), 0.35f * s.dp);
        end(layer);
    }

    private void star(float x, float y, float size) {
        s.lamp(x, y, size * 0.16f, 0xFFEAF6FF);
        s.solid(at("M0 -1.6 Q0.06 -0.06 1.1 0 Q0.06 0.06 0 1.6 Q-0.06 0.06 -1.1 0 Q-0.06 -0.06 0 -1.6 Z", x, y, size, size), s.darkInk ? s.pal.far : 0xFFEAF6FF);
    }

    private void burst(float x, float y, float size, int color) {
        for (int i = 0; i < 14; i++) {
            double t = Math.PI * 2 * i / 14 + 0.2;
            float a = size * (i % 2 == 0 ? 1 : 0.72f), dx = (float) Math.cos(t), dy = (float) Math.sin(t);
            Path p = new Path();
            p.moveTo(x + dx * a * 0.45f, y + dy * a * 0.45f);
            p.quadTo(x + dx * a * 0.8f, y + dy * a * 0.8f, x + dx * a, y + dy * a + size * 0.10f); // sparks begin to fall
            s.trace(p, color, 0.6f * s.dp);
            s.lamp(x + dx * a, y + dy * a + size * 0.10f, 0.45f * s.dp, color);
        }
    }

    /** A far ridge that fades away downward and at both ends, with peaks at the given heights. */
    private void ridge(float x, float y, float wide, float tall, float[] high, int color, float strength) {
        Path p = new Path();
        p.moveTo(x - wide / 2, y + s.dp);
        for (int i = 0; i < high.length; i++) {
            float at = x - wide / 2 + wide * (i + 0.5f) / high.length, in = Math.min(1, Math.min(i + 0.6f, high.length - i - 0.4f) / 3);
            p.lineTo(at, y - tall * high[i] * in);
        }
        p.lineTo(x + wide / 2, y + s.dp);
        p.close();
        s.mist(p, color, strength);
    }

    private static final float[] SAWS = {0.30f, 0.52f, 0.38f, 0.70f, 0.50f, 0.62f, 0.44f, 0.78f, 0.56f, 0.90f, 0.60f, 0.74f, 0.48f, 0.66f, 0.42f, 0.58f, 0.34f, 0.46f, 0.28f};

    /** East is on the left: the widget faces south. */
    private void mordor(float u, boolean fallen) {
        float x = onGround(0.23f, 40 * u, 9 * u) - 4 * u, y = ground(x), m = u * 0.92f;
        int rock = s.farColor();
        ridge(x + 5 * m, y, 92 * m, 9 * m, SAWS, rock, 0.42f);
        // Mount Doom, with a thread of smoke
        float mx = x + 9 * m;
        if (s.light < 0.6f || fallen) s.lamp(mx, y - 17 * m, (fallen ? 1.5f : 0.9f) * m, EMBER);
        s.mist(at("M-17 0.6 L-11 -5 L-8.6 -6.6 L-3.6 -14.6 L-2 -16.2 L-0.7 -15.4 L0.8 -15.8 L2.2 -16.4 L4 -14 L8.4 -7 L11.4 -5.2 L18 0.6 Z", mx, y, m, m), rock, 0.72f);
        s.trace(at("M0.2 -15.4 L-0.5 -12.6 L0.7 -10.4 L-0.2 -8.2 M0.7 -10.4 L1.9 -8.6", mx, y, m, m), s.light < 0.6f || fallen ? FIRE : EMBER, 0.45f * s.dp);
        s.trace(at(fallen ? "M-0.6 -17 Q-3.6 -23 -7.4 -22 M0 -17 Q-0.8 -25 1.6 -28 M0.7 -17 Q4.6 -23 8.4 -22.4" : "M0 -17 Q-1.6 -19 0.4 -21 Q2.6 -23 1.6 -25.6", mx, y, m, m), fallen ? FIRE : rock, (fallen ? 0.7f : 0.45f) * s.dp);
        // Barad-dur: buttressed, tapering, horned
        float tx = x - 15 * m;
        s.mist(at("M-4.2 0.6 L-3.4 -3 L-2.5 -3.6 L-2.2 -8 L-1.6 -8.8 L-1.3 -15.6 L-1.9 -16.6 L-2 -21 L-0.9 -18 L0.9 -18 L2 -21 L1.9 -16.6 L1.3 -15.6 L1.6 -8.8 L2.2 -8 L2.5 -3.6 L3.4 -3 L4.2 0.6 Z", tx, y, m, m), rock, 0.85f);
        if (!fallen) s.lamp(tx, y - 19.4f * m, 0.55f * m, FIRE);
    }

    private static final String[] P_HOLE = {".....lllll...", "...lllllllll.", "..lllyyllwwll", ".lllyDDylwwll", "llllyDDylllll"};

    /** A round door in the hillside. At night its light falls on the step. */
    private void hobbitHole(float u) {
        float x = onGround(0.80f, 18 * u, 8 * u), y = ground(x) + 0.4f * s.dp, m = u * 0.86f;
        if (s.sprite(P_HOLE, x, y)) return;
        boolean dark = s.light < 0.6f;
        s.mist(at("M-19 0.6 Q-12 -1 -8.4 -5 Q-3.4 -9.6 3 -9 Q9.4 -8.2 12.6 -3.6 Q15 -0.6 21 0.6 Z", x, y, m, m), s.pal.land, 0.95f);
        s.trace(at("M7 -8.3 L7 -10.6 M7.2 -11.4 Q6 -13 7.4 -14.4 Q8.8 -15.8 7.8 -17.4", x, y, m, m), s.farColor(), 0.5f * s.dp);
        circle(x - 1.6f * m, y - 3.5f * m, 3.1f * m, dark ? LAMP : 0xFFCDB878);
        circle(x - 1.6f * m, y - 3.5f * m, 2.5f * m, 0xFF3F6B3A);
        s.trace(at("M-1.6 -6 L-1.6 -1 M-3 -5.5 L-3 -1.5 M-0.2 -5.5 L-0.2 -1.5", x, y, m, m), 0xFF2C4F2A, 0.3f * s.dp);
        circle(x - 1.6f * m, y - 3.5f * m, 0.42f * m, 0xFFE9C566);
        for (int i = 0; i < 2; i++) circle(x + (4.6f + 3.9f * i) * m, y - 3.7f * m, 1.15f * m, dark ? LAMP : 0xFF55502F);
        if (dark) s.lamp(x - 1.6f * m, y - 0.6f * m, 0.4f * m, LAMP);
    }

    private void circle(float x, float y, float r, int color) {
        Path p = new Path();
        p.addCircle(x, y, r, Path.Direction.CW);
        s.solid(p, color);
    }

    private void beacons(float u) {
        float wide = 120 * u, x = onGround(0.50f, wide / 2, 9 * u), y = ground(x);
        ridge(x, y, wide, 9 * u, SAWS, s.farColor(), 0.42f);
        int lit = s.only != NONE ? 4 : Math.min(4, 1 + (int) ((0.42f - s.light) / 0.42f * 4));
        int[] peaks = {15, 11, 7, 3}; // toward the east, as they were lit from Gondor
        for (int i = 0; i < lit; i++) {
            float in = Math.min(1, Math.min(peaks[i] + 0.6f, SAWS.length - peaks[i] - 0.4f) / 3);
            s.lamp(x - wide / 2 + wide * (peaks[i] + 0.5f) / SAWS.length, y - 9 * u * SAWS[peaks[i]] * in - 0.5f * u, 0.6f * u, FIRE);
        }
    }

    private static final String[] P_MAN = {".n.", "nnn", "nnn", "nnn", "n.n"}, P_GANDALF = {"n..n.", "n.nnn", "n..n.", "n.nnn", "n.nnn", "n.n.n"}, P_HOBBIT = {".n.", "nnn", "n.n"}, P_FRODO = {".n.", "non", "n.n"}, P_DWARF = {"n.n.", "nnnn", "nnnn", "n.nn"}, P_GOLLUM = {"n....", "nnnn.", ".n..n"};

    /** The road from the Shire to Mordor takes a day, seen in glimpses: four hobbits, then nine, then Frodo, Sam and Gollum. */
    private void walkers(float u) {
        float road = hours / 24, step = s instanceof Pixel ? (s.eggSize >= 1.5f ? 10 : 5) : 5.6f * u;
        String who = road < 0.25f ? "fhhh" : road < 0.62f ? "gahlfhbhd" : "fh..c"; // Gandalf, Aragorn, Legolas, Boromir, Gimli; c is following
        float half = step * who.length() / 2, x = onGround(0.80f - 0.44f * road, half, 6 * u) - half + step / 2;
        for (int i = 0; i < who.length(); i++) if (who.charAt(i) != '.') walker(x + i * step, u, who.charAt(i));
    }

    private void walker(float x, float man, char who) {
        float y = ground(x);
        if (s.sprite(who == 'g' ? P_GANDALF : who == 'f' ? P_FRODO : who == 'h' ? P_HOBBIT : who == 'd' ? P_DWARF : who == 'c' ? P_GOLLUM : P_MAN, x, y)) return;
        int color = s.nearColor(), layer = haze(0.82f);
        float u = man * (who == 'h' || who == 'f' ? 0.66f : who == 'd' ? 0.74f : who == 'c' ? 0.7f : 1), thin = 0.5f * s.dp;
        if (who == 'c') {
            s.solid(at("M-3.2 0 L-2.6 -2.4 L-3.6 -3.2 Q-4.6 -4.6 -3.2 -5 Q-2 -5 -2 -3.8 Q0.6 -4.6 2 -2.4 L2.6 0 L1.8 0 L1.2 -1.6 L-1.4 -1.6 L-2.4 0 Z", x, y, u, u), color);
        } else {
            // a stride to the left: hood, cloak blown back, one leg ahead
            s.solid(at("M-2.2 0 L-1.4 -2.6 L-1.5 -6.2 Q-1.3 -7.9 -0.2 -8 Q1.2 -8 1.6 -6.2 Q2 -3.4 3 -1.2 L1.7 -1.4 L2 0 L1 0 L0.3 -2.2 L-1.2 0 Z", x, y, u, u), color);
            s.solid(at("M-1.5 -8.6 Q-1.5 -10.2 -0.2 -10.3 Q1.2 -10.2 1.3 -8.7 L1.5 -7.6 L-0.8 -7.7 Q-1.4 -8 -1.5 -8.6 Z", x, y, u, u), color);
        }
        if (who == 'g') {
            s.solid(at("M-2.7 -9.3 Q0 -10 2.6 -9.1 L1.3 -10 Q1.2 -12 2 -13.4 Q-0.4 -12.4 -1.2 -10 Z", x, y, u, u), color);
            s.trace(at("M-3 0 L-3.3 -11.4 M-1.4 -5.6 L-3.1 -6", x, y, u, u), color, thin);
        } else if (who == 'l') s.trace(at("M2.2 -2.8 Q4.2 -6.4 1.7 -10.4", x, y, u, u), color, thin);
        else if (who == 'b') s.solid(at("M1 -4.6 Q1 -6.9 2.7 -6.9 Q4.4 -6.9 4.4 -4.6 Q4.4 -2.3 2.7 -2.3 Q1 -2.3 1 -4.6 Z", x, y, u, u), color);
        else if (who == 'd') s.trace(at("M-2.6 -0.6 L-2.6 -9 M-3.8 -9.2 Q-2.6 -7.4 -1.4 -9.2", x, y, u, u), color, thin * 1.2f);
        else if (who == 'a') s.trace(at("M1.2 -5.2 L3.6 -0.6", x, y, u, u), color, thin);
        end(layer);
        if (who == 'f') s.lamp(x - 0.9f * u, y - 5.6f * u, 0.30f * u, LAMP); // he has it
    }

    private static final String[] P_RIDER = {"....n......W", "...nnn....n.", "...nnn..nnn.", "...nnnn.nnnn", "..nnnnnnnn..", "nnnnnnnnn...", "n.nnnnnnnn..", "..nn...n.nn.", ".n.n....n..."};

    private void rider(float x, float u) {
        float y = ground(x);
        if (s.sprite(P_RIDER, x, y)) return;
        int layer = haze(0.85f), color = s.nearColor();
        s.solid(at("M-9 -6 Q-12 -6.4 -13 -3.6 Q-11 -4.6 -8.8 -4.4 L-9.6 -2 L-11.4 0.2 L-10.4 0.4 L-7.8 -1.8 L-6.6 -3.8 Q-4 -3 -1.6 -3.6 L1.4 -1.8 L0.2 0.2 L1.2 0.4 L3.2 -2 L2.2 -4 L4.6 -2.8 L6.8 -3.6 L6.4 -4.2 L4.8 -4 L3.6 -5.6"
                + " Q4 -7.4 5.2 -8.6 L6.2 -9.6 L8.6 -8.7 L9.2 -9.7 L6.8 -11.9 L6.1 -13 L5.5 -12 Q3 -11.4 1.4 -8.6 Q-0.6 -7.2 -4 -7.2 Q-7 -7.4 -9 -6 Z", x, y, u, u), color);
        s.solid(at("M-1.2 -4.2 L-0.2 -7 Q0.2 -10.4 -0.6 -12 Q-1.2 -13 -2.2 -12.8 Q-4.2 -11.6 -5 -8.8 Q-6 -6.6 -8.6 -5.4 Q-5 -5 -3 -6.6 Z M-2.8 -13.6 Q-2.8 -15.4 -1.4 -15.4 Q0 -15.3 0 -13.8 Q-0.1 -12.5 -1.4 -12.5 Q-2.6 -12.5 -2.8 -13.6 Z", x, y, u, u), color);
        s.trace(at("M-0.6 -9.4 L2.4 -9 M1.2 -5.6 L4 -16.4", x, y, u, u), color, 0.6f * s.dp);
        end(layer);
        s.lamp(x + 4.1f * u, y - 16.8f * u, 0.5f * u, 0xFFFFF6DC);
    }

    // ---- Starfleet

    private int hull() { return s.mix(s.pal.near, s.pal.landDark, 0.18f); }

    private static final String[] P_STATION = {"...o.....o...", "..h.......h..", ".h....h....h.", ".h...hHh...h.", "h....hHh....h", "h...hHHHh...h", "HhHhHHoHHhHhH", "h...hHHHh...h", "h....hHh....h", ".h...hHh...h.", ".h....h....h.", "..h.......h..", "...o.....o..."};
    private static final String[] P_WORMHOLE = {"..bvb..", ".b...v.", "v.bWb.b", ".v...b.", "..bvb.."};

    /** Deep Space Nine, low over the horizon; as its turn begins the wormhole is open beside it. */
    private void station(boolean open) {
        float size = s.eggSize * Math.max(19 * s.dp, Math.min(28 * s.dp, s.base * 0.26f)), u = size / 100;
        float y = Math.min(s.base * 0.72f, s.base - size * 0.66f), reach = size * (open ? 1.2f : 0.56f), x = inSky(open ? 0.17f : 0.13f, y, reach, size * 0.5f) - (open ? size * 0.64f : 0), hole = x + size * 1.35f;
        if (s.sprite(P_STATION, x, y + 6)) {
            if (open) s.sprite(P_WORMHOLE, x + 14, y + 2);
            return;
        }
        if (open) wormhole(hole, y - size * 0.06f, size * 0.30f);
        int layer = haze(0.78f), hull = hull(), rim = s.rimColor();
        for (int up = -1; up <= 1; up += 2) s.solid(at("M12 -8 Q17 -22 9 -35 L7.4 -34 Q12 -21 7.6 -8 Z", x, y, u, up * u), s.mix(hull, s.pal.landDark, 0.5f)); // the far pylon
        ringPart(x, y, 50 * u, 11 * u, 3.4f * u, hull);
        for (int side = -1; side <= 1; side += 2) for (int up = -1; up <= 1; up += 2) // near pylons: swept in, thinning to the docking tip
            s.model(at("M50.5 0 Q54 -25 29 -45 L26.4 -43.6 Q44.6 -24 43.4 0 Z", x, y, side * u, up * u), hull, rim);
        s.model(at("M-44 -1.2 L44 -1.2 L44 1.2 L-44 1.2 Z", x, y, u, u), hull, rim); // crossover bridges
        ringPart(x, y, 25 * u, 5.4f * u, 4.4f * u, hull);
        s.model(at("M-10 -2 L-8.4 -6 L-4.4 -9 L-3.4 -14 L-2.2 -16.4 L-0.9 -17.4 L-0.6 -23 L0.6 -23 L0.9 -17.4 L2.2 -16.4 L3.4 -14 L4.4 -9 L8.4 -6 L10 -2 L10 2 L7 7 L4.6 10 L3.4 18 L1.6 23 L0.8 28 L-0.8 28 L-1.6 23 L-3.4 18 L-4.6 10 L-7 7 L-10 2 Z", x, y, u, u), hull, rim);
        end(layer);
        for (int side = -1; side <= 1; side += 2) for (int up = -1; up <= 1; up += 2) glint(x + side * 27.6f * u, y + up * 44 * u, 0.38f, FIRE);
        for (int i = -3; i <= 3; i++) glint(x + i * 6.6f * u, y + (4.8f - 0.26f * i * i) * u, 0.26f, LAMP);
        glint(x, y - 6 * u, 0.34f, LAMP);
    }

    private void ringPart(float x, float y, float wide, float high, float thick, int color) {
        Path out = new Path(), in = new Path();
        out.addOval(new RectF(x - wide, y - high, x + wide, y + high), Path.Direction.CW);
        in.addOval(new RectF(x - wide + thick, y - high + thick * 0.62f, x + wide - thick, y + high - thick * 0.62f), Path.Direction.CW);
        out.op(in, Path.Op.DIFFERENCE);
        s.model(out, color, s.rimColor());
    }

    /** A pinprick of light, too small for a halo. */
    private void glint(float x, float y, float size, int color) { circle(x, y, size * s.dp, color); }

    private void wormhole(float x, float y, float size) {
        s.lamp(x, y, size * 0.16f, 0xFFCDEBFF);
        for (int arm = 0; arm < 7; arm++) {
            Path p = new Path();
            for (int i = 0; i <= 12; i++) {
                double t = arm * Math.PI * 2 / 7 + i * 0.17, d = size * (0.20 + 0.80 * i / 12);
                float px = x + (float) (Math.cos(t) * d), py = y + (float) (Math.sin(t) * d * 0.80);
                if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
            }
            s.trace(p, arm % 2 == 0 ? 0xB06CC8FF : 0x90A79BF0, 0.55f * s.dp);
        }
    }

    // Side views, 100 units long, bow to the left. Each part: outline, then how dark it is.
    private static final String[][] GALAXY_PARTS = {
            {"M66 21.4 L71.6 16 L80.4 16 L77.4 23 Z", "0.35"},
            {"M33.6 23 Q35 19.4 43 19 L66 19 Q82 19.8 91 22.4 Q81 25.4 64 27.6 Q45 29.4 37.4 27.4 Q33.2 25.6 33.6 23 Z", "0.12"},
            {"M37 12 L55 11.6 Q56.6 16.6 62.6 20.2 L43.6 21.4 Q40.4 16.6 37 12 Z", "0.22"},
            {"M0 9.2 Q4 7 18 5.4 Q27 3.2 32.6 2.6 L34 1.4 L38.6 1.4 L40 2.6 Q47 3.6 58.6 6 Q65 7.8 65 9.2 Q60 11.6 41 12.8 Q15 12.6 0 9.2 Z", "0"},
            {"M56 15.4 Q56.2 13 61.4 12.8 L95 13.4 Q100 14.2 100 15.8 L95 17.6 L61 18.2 Q56.2 17.8 56 15.4 Z", "0.05"}};
    private static final String[][] INTREPID_PARTS = {
            {"M71 14 L76.6 8.4 L84 8.4 L81.6 15 Z", "0.35"},
            {"M29 14.4 L66 11.8 L90 15.2 Q91 17 86.6 18.4 Q64 24.8 44 23.4 Q33.4 21.4 29 14.4 Z", "0.16"},
            {"M0 11.6 Q9 8.4 25 6.4 L32.6 4 L34.6 2.6 L39.4 2.6 L41.6 4 L47 6.2 L63 8.8 Q67 10.4 66 12 L50 14.8 Q20 15 0 11.6 Z", "0"},
            {"M62 6.4 Q62.2 4 66.4 4 L97 5 Q100 5.8 100 7 L96 8.6 L66.4 8.9 Q62 8.8 62 6.4 Z", "0.05"}};
    private static final String[][] DEFIANT_PARTS = {
            {"M0 9.8 L3 8 L15 7 L20 4.4 Q34 1.4 50 1.4 L61 2.8 L89 4 L98 6 L100 9 L98 12.6 L84 14.8 L40 15.4 L19 13 L3.4 12.2 Z", "0"},
            {"M33 8.8 Q33.4 6 38 5.8 L88 5.6 L95 7.2 L95 11 L86 12.6 L38 12 Q33.4 11.6 33 8.8 Z", "0.30"}};

    private static final String[] P_GALAXY = {".....HHHH...........", ".HHHHHHHHHHHH.......", "hhhhhhhhhhhhh.......", "......hhhhh..rbbbbbb", "......chhhhhhhhhhh..", ".......hhhhhhhh....."};
    private static final String[] P_INTREPID = {".....HHH...rbbbbb", "..HHHHHHHHhhhhhh.", "hhhhhhhhhhhhhh...", ".....bhhhhhhhhh..", ".......hhhhhh...."};
    private static final String[] P_DEFIANT = {"....HHHHHH...", ".HHHHHHHHHHH.", "hhhhrhhhhhhhb", "..hhhhhhhhhh."};

    private float shipSize() { return s.eggSize * Math.max(22 * s.dp, Math.min(38 * s.dp, s.base * 0.32f)); }

    /** A ship crosses the view from right to left in its turn. */
    private void ship(int kind) {
        float size = shipSize(), y = s.base * 0.66f, x = s.w * (0.90f - 0.76f * turnPart());
        x = free(x, y, size * 0.54f, size * 0.16f, 0);
        if (kind == WARP) {
            for (int i = 1; i <= 8; i++) s.trace(at("M0 0 L1 0", x + size * 0.42f, y + size * 0.02f, s.w * 0.022f * i, 1), 0x306CC8FF, 0.7f * s.dp); // a streak that thins out behind
            kind = GALAXY;
        }
        draw(kind, x, y, size, 0.84f);
    }

    private void draw(int kind, float x, float y, float size, float strength) {
        if (s.sprite(kind == GALAXY ? P_GALAXY : kind == INTREPID ? P_INTREPID : P_DEFIANT, x, y + 3)) return;
        float u = size / 100, left = x - size / 2, top = y - (kind == GALAXY ? 14 : kind == INTREPID ? 13 : 8) * u;
        int layer = haze(strength), hull = hull();
        if (s instanceof Minimal) { // one outline round the whole ship
            Path all = new Path();
            for (String[] part : kind == GALAXY ? GALAXY_PARTS : kind == INTREPID ? INTREPID_PARTS : DEFIANT_PARTS) all.op(at(part[0], left, top, u, u), Path.Op.UNION);
            s.model(all, hull, hull);
        } else for (String[] part : kind == GALAXY ? GALAXY_PARTS : kind == INTREPID ? INTREPID_PARTS : DEFIANT_PARTS)
            s.model(at(part[0], left, top, u, u), s.mix(hull, s.pal.landDark, Float.parseFloat(part[1])), s.rimColor());
        end(layer);
        if (kind == DEFIANT) {
            glint(left + 36 * u, top + 8.8f * u, 0.55f, RED);
            glint(left + 97 * u, top + 9 * u, 0.6f, BLUE);
            for (int i = 0; i < 3; i++) glint(left + (24 + 3.4f * i) * u, top + 5.6f * u, 0.22f, 0xFFFFE9BE);
            return;
        }
        boolean big = kind == GALAXY;
        float ny = top + (big ? 15.6f : 6.4f) * u;
        s.trace(at("M0 0 L27 0", left + (big ? 66 : 70) * u, ny, u, u), 0xD06CC8FF, 0.55f * s.dp);
        s.lamp(left + (big ? 59 : 64.6f) * u, ny, 0.55f * s.dp, RED);
        s.lamp(left + (big ? 35.6f : 36) * u, top + (big ? 24.4f : 18.4f) * u, 0.5f * s.dp, BLUE);
        for (int i = 0; i < 7; i++) if (i != 3) glint(left + (11 + 6.6f * i) * u, top + (big ? 9.6f : 11.4f) * u, 0.22f, 0xFFFFE9BE);
        for (int i = 0; i < 4; i++) glint(left + (46 + 6 * i) * u, top + (big ? 23 : 17.6f) * u, 0.2f, 0xFFFFE9BE);
    }

    /** Voyager on her landing struts. */
    private void landed() {
        float size = shipSize() * 1.05f, u = size / 100, x = onGround(0.76f, size * 0.55f, size * 0.16f), y = ground(x) - 14 * u;
        if (!(s instanceof Pixel)) s.trace(at("M-6 9 L-8 14 M2 9 L4 14 M16 8 L14 14 M24 7 L26 14", x, y, u, u), hull(), 0.5f * s.dp);
        draw(INTREPID, x, s instanceof Pixel ? ground(x) - 3 : y, size, 0.88f);
    }

    private static final String[] P_CUBE = {"....k....", "..kkgkk..", "kkgkkkgkk", "kgkkkkkgk", "kkgkgkgkk", "kgkkgkkgk", "kkgkgkgkk", "..kkgkk..", "....k...."};

    private void cube() {
        float size = s.eggSize * Math.max(18 * s.dp, Math.min(28 * s.dp, s.base * 0.24f)), u = size / 22, y = s.base * 0.68f, x = inSky(0.50f, y, size * 0.5f, size * 0.5f);
        if (s.sprite(P_CUBE, x, y + 4)) return;
        int layer = haze(0.85f);
        int[] tone = {0xFF31423C, 0xFF1C2824, 0xFF121B18};
        s.shape(at("M0 -11 L9.5 -5.5 L0 0 L-9.5 -5.5 Z", x, y, u, u), tone[0]);
        s.shape(at("M-9.5 -5.5 L0 0 L0 11 L-9.5 5.5 Z", x, y, u, u), tone[1]);
        s.shape(at("M9.5 -5.5 L0 0 L0 11 L9.5 5.5 Z", x, y, u, u), tone[2]);
        // conduits along the grain of each face
        s.trace(at("M-7.6 -2.6 L-3.8 -0.4 L-3.8 2.4 M-8.2 0.8 L-5.6 2.3 L-5.6 5 M-2 1.6 L-2 5.2 L-4 4.1 M-1.6 7.8 L-3.6 6.7 M7.6 -2.6 L4.6 -0.9 L4.6 2 M8 1.4 L5.8 2.7 L5.8 5.4 M2 1.4 L2 4.6 L3.6 3.7 M1.8 7.6 L4 6.4"
                + " M-5 -5.6 L-1.6 -3.6 M-1.6 -7.8 L3 -5.2 L5.4 -6.6 M1.6 -2.6 L4 -4", x, y, u, u), 0xB04FBF72, 0.4f * s.dp);
        s.trace(at("M0 -11 L9.5 -5.5 L9.5 5.5 L0 11 L-9.5 5.5 L-9.5 -5.5 Z M-9.5 -5.5 L0 0 L9.5 -5.5 M0 0 L0 11", x, y, u, u), 0x704FBF72, 0.4f * s.dp);
        end(layer);
        s.lamp(x - 4.4f * u, y + 3.4f * u, 0.5f * s.dp, BORG);
    }

    /** Stars in the shape of a combadge. */
    private void insignia(float x, float y, float size) {
        float u = Math.min(size, 26 * s.dp) / 2;
        s.trace(at("M0 -1 Q-0.42 -0.1 -0.62 0.95 Q-0.1 0.2 0.62 0.72 Q0.42 -0.2 0 -1", x, y, u, u), 0x4095ADB9, 0.4f * s.dp);
        float[][] at = {{0, -1}, {-0.62f, 0.95f}, {-0.01f, 0.50f}, {0.62f, 0.72f}, {-0.36f, 0}, {0.37f, -0.13f}};
        for (float[] q : at) if (s instanceof Pixel) s.lamp(x + q[0] * u, y + q[1] * u, 1, 0xFFD3E6EC); else glint(x + q[0] * u, y + q[1] * u, 0.65f, 0xFFD3E6EC);
    }

    // ---- Paths

    /** Reads M, L, Q and Z with absolute coordinates, scaled and moved into place. */
    static Path at(String d, float x, float y, float sx, float sy) {
        Path p = new Path();
        p.setFillType(Path.FillType.WINDING);
        String[] t = d.replaceAll("([MLQZ])", " $1 ").trim().split("\\s+");
        char mode = 'M';
        float[] v = new float[4];
        int n = 0;
        for (String word : t) {
            char k = word.charAt(0);
            if (k == 'M' || k == 'L' || k == 'Q' || k == 'Z') {
                mode = k;
                n = 0;
                if (k == 'Z') p.close();
                continue;
            }
            float f = Float.parseFloat(word);
            v[n] = n % 2 == 0 ? x + f * sx : y + f * sy;
            n++;
            if (mode == 'Q' && n == 4) {
                p.quadTo(v[0], v[1], v[2], v[3]);
                n = 0;
            } else if (mode != 'Q' && n == 2) {
                if (mode == 'M') p.moveTo(v[0], v[1]); else p.lineTo(v[0], v[1]);
                n = 0;
            }
        }
        return p;
    }
}
