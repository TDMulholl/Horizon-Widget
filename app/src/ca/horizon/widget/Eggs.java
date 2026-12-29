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

    static final int NONE = 0, WALKERS = 1, MORDOR = 2, HOBBIT_HOLE = 3, EAGLES = 4, NAZGUL = 5, RIDER = 6, EYE = 7, BEACONS = 8, EVENSTAR = 9, FIREWORKS = 10, DOOM = 11, TREEBEARD = 12, MUMAK = 13, MINAS_TIRITH = 14, SWAN_SHIP = 15;
    static final int STATION = 21, WORMHOLE = 22, GALAXY = 23, INTREPID = 24, DEFIANT = 25, LANDED = 26, CUBE = 27, INSIGNIA = 28, LIGHTS = 29, WARP = 30, BIRD_OF_PREY = 31, WARBIRD = 32, LIGHTSHIP = 33, CRYSTAL = 34;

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
            new Kind(TREEBEARD, false, false, "Treebeard", "Merry and Pippin ride along"),
            new Kind(MUMAK, false, false, "M\u00FBmak", "On its way to the Pelennor Fields"),
            new Kind(MINAS_TIRITH, false, false, "Minas Tirith", "The White City under its mountain, lit after dark"),
            new Kind(SWAN_SHIP, false, false, "The Grey Havens", "A white ship, bound for the west"),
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
            new Kind(BIRD_OF_PREY, true, false, "Klingon Bird-of-Prey", "Cloaked as its turn begins and ends"),
            new Kind(WARBIRD, true, false, "Romulan Warbird", "Crosses the sky during its turn"),
            new Kind(LIGHTSHIP, true, false, "Bajoran lightship", "Crosses the sky under sail during its turn"),
            new Kind(CRYSTAL, true, false, "Crystalline Entity", "High in the sky"),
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
            case BIRD_OF_PREY: case WARBIRD: case LIGHTSHIP: e.visitor(egg); break;
            case CRYSTAL: e.crystal(); break;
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
            case TREEBEARD: e.treebeard(u); break;
            case MUMAK: e.mumak(u); break;
            case MINAS_TIRITH: e.whiteCity(u); break;
            case SWAN_SHIP: e.swanShip(u); break;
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
        if (s.bodyUp && x + wide > s.sunX - s.r * 1.5f && x - wide < s.sunX + s.r * 1.5f && Math.abs(y - s.sunY) < high + s.r * 1.4f) return true;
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

    private static final String[] P_TREEBEARD = {"...D.D.DD..", "..DD.t.tDD.", "...Dt.tt.D.", "...TtttT...", "...tytyt...", "...TtTtt...", ".n.mtTmt.n.", ".ttmmmmttt.", ".t.mmmmt.t.", "tt.tmmTt.tt", "t..tmtTt..t", "tt.tTttt..t", "t..tt.tt.t.", "...T...t...", "..tt...tt..", ".ttT...ttt."};

    /** Strides to the left as its turn goes on: a trunk with a long old face and a beard of moss, a hobbit on each shoulder. */
    private void treebeard(float u) {
        float x = onGround(0.70f - 0.25f * turnPart(), 11 * u, 16 * u), y = ground(x);
        if (s.sprite(P_TREEBEARD, x, y)) return;
        int bark = s.mix(s.nearColor(), 0xFF6E5236, 0.55f), lit = s.mix(bark, 0xFFD9BE93, 0.42f), deep = s.mix(bark, 0xFF14100A, 0.55f), moss = s.mix(0xFF7E8C58, bark, 0.12f), leaf = s.mix(s.pal.tree, 0xFF5E7A3A, 0.4f);
        float fine = 0.38f * s.dp;
        int layer = haze(0.94f);
        // the far leg, then the near one, both ending in roots
        s.solid(at("M0 -9 L1.7 -5.4 L2.3 -2.8 L2.2 -1 L0.8 0.3 L3.1 -0.1 L4.3 0.5 L5 -0.2 L8.2 0.4 L5.6 -1.2 L5 -3.2 L4.7 -5.8 L3.8 -9.6 Z", x, y, u, u), s.mix(bark, deep, 0.45f));
        s.solid(at("M-3.5 -9.4 L-4.7 -5.6 L-4.3 -3.2 L-5.8 -1 L-8.8 0.1 L-5.9 -0.1 L-5.2 0.6 L-3.8 -0.1 L-2.1 0.6 L-2.3 -1.2 L-1.5 -3.4 L-1.8 -5.6 L0.4 -9 Z", x, y, u, u), bark);
        // the arms: long, knotted at the elbow, with twigs for fingers
        s.solid(at("M3.4 -19 L7 -17.2 L9 -15 L10.9 -16.8 L9.6 -13.6 L9.3 -10 L10.8 -7 L9.4 -8.2 L9.9 -5.2 L8.6 -7.8 L8 -5.4 L7.6 -8.2 L6.4 -6.8 L7.4 -10 L7.1 -13.6 L5.8 -15 L3.2 -16.2 Z", x, y, u, u), s.mix(bark, deep, 0.35f));
        s.solid(at("M-3 -19 L-7 -17 L-8.8 -15 L-11 -16.4 L-9.6 -13.4 L-10 -9.4 L-11.8 -6.6 L-10.3 -7.6 L-10.7 -4.6 L-9.3 -7.2 L-8.6 -4.8 L-8.3 -7.6 L-7 -6.4 L-7.9 -9.6 L-7.2 -13.4 L-5.8 -14.8 L-3 -16 Z", x, y, u, u), bark);
        // trunk and head are one
        s.solid(at("M-3.5 -8 L-4 -11.6 L-3.4 -15 L-4.4 -18.2 L-3 -19.8 L-3.1 -22 L-2.6 -23.4 L-3.2 -24.8 L-2.5 -27 Q-0.6 -28.6 1.7 -27.4 L2.8 -25 L2.5 -22.4 L3 -19.8 L4.6 -18 L3.7 -14.6 L4.2 -11.2 L3.8 -8 L1.8 -7 L0.2 -8.2 L-1.6 -7 Z", x, y, u, u), bark);
        s.solid(at("M1.9 -27 L2.8 -25 L2.5 -22.4 L3 -19.8 L4.6 -18 L3.7 -14.6 L4.2 -11.2 L3.8 -8 L2.2 -7.4 L2.4 -12 L1.8 -16 L2 -20 L1.2 -23 Z", x, y, u, u), s.mix(bark, deep, 0.5f)); // the side in shade
        s.trace(at("M-2.7 -8.6 L-3 -11.4 L-2.6 -14 M-1.2 -8 L-1 -10.6 M0.6 -8.6 L0.9 -11.4 L0.5 -13 M2.6 -8.6 L3 -12 L2.6 -15 M-3.7 -6.6 L-3.4 -3.6 L-4.6 -1.2 M-2.6 -6.6 L-2.6 -3.4 M2.8 -6.2 L3.4 -3 L4.6 -1 M-8.4 -14 L-8.7 -9.6 M8.2 -14 L8.4 -10", x, y, u, u), deep, fine);
        s.trace(at("M-3.5 -8.6 L-3.8 -11.6 L-3.2 -15 M-4.4 -5.6 L-4 -3.2 L-5.6 -0.9 M-9.4 -13.2 L-9.7 -9.6 M-6.8 -16.7 L-8.6 -14.8 M-2.9 -22 L-2.5 -23.4 L-3 -24.8 L-2.4 -26.8", x, y, u, u), lit, fine);
        // the face: brow, sunken eyes, long nose
        s.solid(at("M-2.7 -24.9 Q-1.6 -25.6 -0.5 -24.8 Q0.6 -25.7 1.8 -25 L1.7 -23.7 Q0.8 -23.1 0.1 -23.6 L-0.9 -23.5 Q-1.8 -23 -2.5 -23.6 Z", x, y, u, u), deep);
        s.solid(at("M-0.8 -25 L0 -25 L0.2 -22 L0.7 -21.2 Q-0.3 -20.4 -1.4 -21.2 L-0.8 -22.4 Z", x, y, u, u), lit);
        s.trace(at("M-2.2 -22.6 L-1.8 -20.8 M1.5 -22.6 L1.3 -20.8 M-1.9 -26.6 Q-0.4 -27.2 1.2 -26.6", x, y, u, u), deep, fine);
        // the beard
        s.solid(at("M-2.7 -21.2 L-3.2 -17.6 L-2.6 -18.2 L-2.5 -14.6 L-1.8 -16.2 L-1.3 -11.8 L-0.5 -14.8 L0.2 -12.6 L0.8 -15.6 L1.5 -14 L1.7 -17.6 L2.4 -17 L2.2 -21.2 Q1 -20 -0.3 -20.1 Q-1.6 -20 -2.7 -21.2 Z", x, y, u, u), moss);
        s.trace(at("M-2.2 -20.2 L-2.2 -16.6 M-1.2 -19.4 L-1.2 -14 M-0.2 -19.4 L-0.2 -15 M0.8 -19.6 L0.7 -16.4 M1.6 -20.2 L1.5 -17", x, y, u, u), s.mix(moss, deep, 0.45f), fine);
        // a crown of twigs, thin on top
        s.trace(at("M-1.8 -27 L-3.4 -29.8 L-5.4 -30.6 M-3.4 -29.8 L-3 -32 M-0.4 -27.8 L-0.8 -31 L0.2 -33.4 M-0.8 -31 L-2 -32.4 M1 -27.6 L2.4 -30.4 L2 -32.8 M2.4 -30.4 L4.6 -31.6 M2.2 -26.6 L4.6 -28 L6.4 -28", x, y, u, u), bark, 0.5f * u);
        float[][] leaves = {{-5.8f, -30.8f, 1}, {-4.4f, -31.2f, 0.7f}, {-3, -32.6f, 0.9f}, {-1.8f, -33, 0.7f}, {0.3f, -34, 1}, {-0.6f, -32.4f, 0.6f}, {2, -33.4f, 0.8f}, {3.4f, -31.6f, 0.7f}, {5.2f, -32, 1}, {4.6f, -28.8f, 0.7f}, {6.8f, -28.2f, 0.9f}};
        for (int i = 0; i < leaves.length; i++) circle(x + leaves[i][0] * u, y + leaves[i][1] * u, leaves[i][2] * u, i % 3 == 0 ? s.mix(leaf, 0xFFC9D48A, 0.3f) : leaf);
        // the hobbits
        for (int side = -1; side <= 1; side += 2) {
            s.solid(at("M-0.9 0.3 L-0.8 -1.4 Q0 -2.2 0.8 -1.4 L0.9 0.3 L1.2 1.6 L0.5 1.6 L0 0.4 L-0.5 1.6 L-1.2 1.6 Z", x + 5.7f * side * u, y - 17.9f * u, u, u), side < 0 ? s.mix(0xFF7A3B2C, bark, 0.2f) : s.mix(0xFF3E5E6A, bark, 0.2f));
            circle(x + 5.7f * side * u, y - 20.2f * u, 0.75f * u, s.mix(0xFFB98A5E, bark, 0.25f));
        }
        end(layer);
        glint(x - 1.65f * u, y - 24.1f * u, 0.36f, LAMP);
        glint(x + 0.95f * u, y - 24.1f * u, 0.36f, LAMP);
    }

    private static final String[] P_MUMAK = {"...........R....R.....", "...........RR...RR....", "..........qqqqqqqq....", "..........qRRRRRRq....", "..........q.nq.nq.....", "..........qqqqqqqqq...", "...........qqRqRqq....", ".....XXXe.eRRRRRRee...", "....XXXXXXeRRRRRRRee..", "....XeXXXXeRRRRRRRRee.", "....XXRXXXeeReRReReee.", "W...XXeeXXeeeeeeeeeee.", ".W.WXX.eeeeeeeeeeeeee.", "W.WWX..eee.ee...ee.ee.", ".WW.X..eee.ee...ee.ee.", "....X..eee.ee...ee.ee.", "...XX..eXe.ee...ee.Xee"};

    /** A beast of the Haradrim, as tall as a house: war paint, four tusks bound with iron, and a tower of poles and red cloth. */
    private void mumak(float u) {
        u *= 0.74f;
        float x = onGround(0.66f - 0.25f * turnPart(), 24 * u, 22 * u) + 6 * u, y = ground(x - 6 * u);
        if (s.sprite(P_MUMAK, x, y)) return;
        int hide = s.mix(s.nearColor(), 0xFF77705F, 0.62f), deep = s.mix(hide, 0xFF14120E, 0.50f), lit = s.mix(hide, 0xFFE8DDC2, 0.38f), cloth = 0xFFA23A28, wood = s.mix(0xFF9A7748, hide, 0.2f), dark = s.mix(wood, 0xFF14120E, 0.55f);
        int ivory = s.darkInk ? 0xFFF4EDD6 : 0xFFE9E2CC, shade = s.mix(ivory, hide, 0.5f);
        float fine = 0.36f * s.dp;
        int layer = haze(0.92f);
        // legs on the far side, and the far tusks
        s.solid(at("M-3.6 -13 L-2.6 -6.6 L-3 -1.4 L-3.6 -0.2 L0.4 -0.2 L0 -1.4 L0.4 -6.6 L1.4 -13 Z M2.6 -13 L4 -7 L3.6 -1.4 L3 -0.2 L7 -0.2 L6.6 -1.4 L7.4 -7 L8 -13 Z", x, y, u, u), deep);
        s.solid(at("M-15 -16.6 Q-17.4 -11.4 -22.6 -10.8 Q-27 -11 -29.4 -16.4 Q-26.8 -12.8 -22.8 -12.8 Q-18.8 -13.2 -17 -17 Z", x, y, u, u), shade);
        // body and the near legs
        s.solid(at("M-9.4 -13 L-8.7 -7 L-9.2 -5.6 L-8.6 -1.6 L-9.6 0 L-4 0 L-4.6 -1.6 L-4.2 -5.6 L-4.4 -7 L-3 -11.4 Q1.6 -9.8 6.4 -12 L7.4 -8.4 L8.6 -6 L7.9 -1.6 L7 0 L12.4 0 L11.8 -1.6 L12.8 -6 L13 -10 L13.4 -16 L14.6 -11 L14.2 -8 L15.2 -11 Q14.6 -18 11.6 -20.6 Q7 -23 1 -23 Q-5.6 -23.2 -8 -21 Z", x, y, u, u), hide);
        s.solid(at("M-3 -11.4 Q1.6 -9.8 6.4 -12 L7 -14.4 Q1.4 -12.6 -4 -14 Z", x, y, u, u), s.mix(hide, deep, 0.6f)); // the belly
        s.trace(at("M-8 -9 L-5.2 -8.6 M-8.4 -6.6 L-4.8 -6.4 M-8.2 -4 L-5 -4 M8.6 -9.4 L12.4 -9.8 M9 -6.4 L12.4 -6.6 M8.6 -4 L11.6 -4.2 M8.6 -15.6 Q11 -14 12.4 -15.6 M-8.8 -0.7 L-8 -0.7 M-7 -0.7 L-6.2 -0.7 M-5.4 -0.7 L-4.8 -0.7 M7.8 -0.7 L8.6 -0.7 M9.4 -0.7 L10.2 -0.7", x, y, u, u), deep, fine);
        s.trace(at("M-9.2 -12.8 L-8.5 -7 L-9 -5.6 L-8.4 -1.8 M7.6 -8.4 L8.8 -6 L8.1 -1.8 M10 -21.2 Q13 -19.6 13.8 -15.6", x, y, u, u), lit, fine);
        // the head, held high, and the trunk
        s.solid(at("M-6 -21.6 Q-7.6 -26 -11.6 -26 Q-15.4 -25.6 -16.6 -21.4 Q-17.4 -18 -17 -14 L-17.2 -7.4 Q-17.4 -4 -19.4 -2 L-18 -1 Q-15.4 -3 -14.9 -7 L-14 -12.4 Q-11 -10.6 -8 -12.6 Q-5 -16 -6 -21.6 Z", x, y, u, u), s.mix(hide, lit, 0.16f));
        s.trace(at("M-16.8 -14.6 L-14.6 -14 M-16.9 -12.4 L-14.4 -11.8 M-17 -10.2 L-14.6 -9.6 M-17 -8 L-14.8 -7.4 M-17 -6 L-15.2 -5.2", x, y, u, u), deep, fine);
        s.trace(at("M-11.6 -25.8 Q-15.2 -25.4 -16.4 -21.4 Q-17.2 -18 -16.8 -14 L-17 -7.4", x, y, u, u), lit, fine);
        s.trace(at("M-14 -24.4 Q-15.4 -21.6 -15.4 -18.4 M-12.4 -25 Q-13.8 -23 -13.8 -21.4", x, y, u, u), cloth, 0.9f * u); // war paint
        s.solid(at("M-10.8 -23.6 Q-6.4 -25 -4.2 -20.8 Q-3.4 -17 -5 -14.8 L-5.8 -15.8 L-6.6 -12.6 L-7.8 -15.4 Q-9.8 -16.6 -10.6 -19 Q-11.4 -21.4 -10.8 -23.6 Z", x, y, u, u), s.mix(hide, deep, 0.30f)); // a torn ear
        s.trace(at("M-10.8 -23.6 Q-6.4 -25 -4.2 -20.8 Q-3.4 -17 -5 -14.8 M-9.6 -21.4 Q-7 -20 -6.6 -15.4 M-8.6 -22.6 Q-5.8 -21 -5.6 -17", x, y, u, u), lit, fine);
        circle(x - 13.2f * u, y - 19.4f * u, 0.5f * u, 0xFF14100A);
        // tusks
        s.solid(at("M-12.8 -13.2 Q-14.4 -7.8 -19 -6 Q-21.6 -5.4 -23.6 -7.2 Q-20.6 -6.8 -18.6 -8.2 Q-15.8 -10 -14.8 -13.6 Z", x, y, u, u), shade);
        s.solid(at("M-13 -15.6 Q-15.6 -9.6 -21.6 -8.6 Q-27 -8.4 -30 -14.6 Q-26.8 -10.8 -22 -11 Q-17.6 -11.4 -15.4 -16.4 Z", x, y, u, u), ivory);
        s.trace(at("M-16.4 -13.6 L-15 -12 M-18.6 -11.9 L-17.8 -9.8 M-21.8 -11 L-21.8 -8.7 M-25 -11.6 L-25.8 -9.8", x, y, u, u), s.mix(cloth, 0xFF14100A, 0.35f), 0.55f * u); // iron and rope
        // the cloth over its back, with a ragged hem
        s.solid(at("M-6 -22.4 L-5 -15 L-4 -13.4 L-3 -15 L-1.6 -12.8 L-0.4 -14.8 L1 -12.6 L2.2 -14.8 L3.8 -12.8 L5 -14.8 L6.6 -13 L7.4 -15 L8.6 -14 L9.4 -22 Q2 -24 -6 -22.4 Z", x, y, u, u), cloth);
        s.trace(at("M-5.4 -18.6 Q2 -17 9 -18.6 M-5.2 -17.4 Q2 -15.8 8.8 -17.4", x, y, u, u), 0xFFD9A650, fine);
        // the tower: a deck, its rail, a floor above and an awning
        s.solid(at("M-5.4 -29.8 L-4.6 -24.4 L7.6 -24.4 L8.4 -29.8 Z", x, y, u, u), s.mix(dark, wood, 0.25f));
        s.trace(at("M-5.6 -30 L-4.4 -22.8 M-1.2 -30 L-1 -23 M3.8 -30 L3.6 -23 M8.6 -30 L7.4 -22.8 M-5.4 -29.4 L-1 -24.6 M-1.2 -29.4 L-4.6 -24.8 M-1 -29.4 L3.6 -24.6 M3.8 -29.4 L-1 -24.6 M4 -29.4 L7.6 -24.6 M8.4 -29.4 L3.8 -24.6", x, y, u, u), wood, 0.5f * u);
        s.solid(at("M-6.4 -24.8 L9.4 -24.8 L9 -23.6 L-6 -23.6 Z M-7.2 -30.8 L10.2 -30.8 L9.8 -29.6 L-6.8 -29.6 Z", x, y, u, u), wood);
        for (int i = 0; i < 4; i++) { // the men of Harad
            circle(x + (-4.4f + 3.8f * i) * u, y - 33.4f * u, 0.7f * u, dark);
            s.solid(at("M-0.9 0 L-0.7 -2 L0.7 -2 L0.9 0 Z", x + (-4.4f + 3.8f * i) * u, y - 30.7f * u, u, u), dark);
        }
        s.trace(at("M-6.6 -30.6 L-5.2 -37 M9.6 -30.6 L8.2 -37 M-7 -32 L10 -32 M1.5 -30.6 L1.5 -37.6", x, y, u, u), wood, 0.5f * u);
        s.solid(at("M-7.4 -36.4 L-5.4 -38.4 Q1.4 -40.6 8.4 -38.4 L10.4 -36.4 L8.6 -37 L7 -36 L5 -37 L3.2 -36 L1.4 -37 L-0.6 -36 L-2.4 -37 L-4 -36 L-5.6 -37 Z", x, y, u, u), cloth);
        s.trace(at("M-2.8 -31 L-6 -39.6 M4.8 -31 L9.6 -40.4 M-5 -38 L-6.6 -45 M8 -38 L9.4 -46", x, y, u, u), dark, 0.42f * u); // spears and standards
        s.solid(at("M-6.6 -45 L-1.8 -44.4 L-3.4 -43 L-1.4 -41.6 L-5.9 -41.4 Z M9.4 -46 L14.2 -45 L12.6 -43.8 L14.4 -42 L8.7 -42.2 Z", x, y, u, u), cloth);
        end(layer);
    }

    private static final String[] P_CITY = {".......W.......", ".......W.......", "......HWH......", "......HWH......", "....HHHWHHH....", "....HyHWHyH....", "..HHHHHWHHHHH..", "..HyHHyWyHHyH..", "HHHHHHHWHHHHHHH", "HyHHyHHWHHyHHyH", "HHHHHHHWHHHHHHH"};

    /** Seven walls, each above the last, split by the great prow of rock. */
    private void whiteCity(float u) {
        float x = onGround(0.36f, 26 * u, 14 * u), y = ground(x), m = u * 0.95f;
        if (s.sprite(P_CITY, x, y)) return;
        int far = s.farColor(), wall = s.mix(0xFFF4F1E4, far, s.light < 0.6f ? 0.42f : 0.08f), shade = s.mix(wall, far, 0.45f);
        s.mist(at("M-20 0.6 L-13 -6 L-7 -15 L-2 -20 L3 -28 L6 -33 L9 -29.6 L14 -23 L19 -13 L25 -9 L32 0.6 Z", x, y, m, m), far, 0.66f);
        int layer = haze(0.94f);
        float[] halves = {17, 15.2f, 13.2f, 11, 8.6f, 6};
        for (int i = 0; i < halves.length; i++) { // round walls: their near side bows down, and the side away from the light is in shade
            float half = halves[i], head = -2.5f * i - 2.6f;
            String left = -half + " " + head, right = half + " " + head;
            s.solid(at("M" + left + " Q0 " + (head + 1.6f) + " " + right + " L" + half + " 0.6 L" + -half + " 0.6 Z", x, y, m, m), i % 2 == 0 ? wall : s.mix(wall, shade, 0.30f));
            s.solid(at("M" + half * 0.45f + " " + (head + 0.65f) + " Q" + half * 0.75f + " " + (head + 0.4f) + " " + right + " L" + half + " " + (head + 2.6f) + " L" + half * 0.45f + " " + (head + 3.2f) + " Z", x, y, m, m), shade);
            s.trace(at("M" + left + " Q0 " + (head + 1.6f) + " " + right, x, y, m, m), far, 0.35f * s.dp);
            for (int side = -1; side <= 1; side += 2) s.solid(at("M-0.7 0.8 L-0.7 -1.2 L0 -2.4 L0.7 -1.2 L0.7 0.8 Z", x + side * half * m, y + head * m, m, m), side < 0 ? wall : shade); // turrets
        }
        s.solid(at("M-1.8 0.6 L-0.7 -15.6 L0.9 -15.6 L2.4 0.6 Z", x, y, m, m), s.mix(shade, far, 0.45f)); // the prow of rock
        s.solid(at("M-1.6 -16 L-1.2 -22 L-1.7 -22.6 L-1 -23.4 L0 -29.4 L1 -23.4 L1.7 -22.6 L1.2 -22 L1.6 -16 Z", x, y, m, m), wall);
        s.solid(at("M0.3 -16 L0.3 -27.6 L1 -23.4 L1.7 -22.6 L1.2 -22 L1.6 -16 Z", x, y, m, m), shade);
        end(layer);
        if (s.light < 0.6f) for (int i = 0; i < 6; i++) for (int k = -3; k <= 3; k++) if ((i * 3 + k + 9) % 3 != 0 && Math.abs(k) < 5 - i * 0.6f && k != 0) glint(x + k * (4.6f - 0.62f * i) * m, y - (2.5f * i + 0.9f) * m, 0.32f, LAMP);
    }

    private static final String[] P_SHIP = {"......W......", ".....WWW.....", "....WWWWW....", "...WWWWWWW.WW", "..WWWWWWWW.W.", "......n....W.", "HHHHHHHHHHHH.", ".HHHHHHHHHH.."};

    /** West is on the right. */
    private void swanShip(float u) {
        float x = onGround(0.52f + 0.22f * turnPart(), 15 * u, 11 * u), y = ground(x) - 1.6f * u;
        if (s.sprite(P_SHIP, x, y)) return;
        int far = s.farColor(), sail = s.darkInk ? 0xFFFAF8EE : 0xFFEAF0F4, hull = s.mix(sail, far, 0.35f);
        s.radial(x + 2 * u, y - 7 * u, 17 * u, s.alpha(0xFFFFF3D0, s.light < 0.6f ? 0.32f : 0.5f), s.alpha(0xFFFFF3D0, 0.10f));
        int layer = haze(0.92f);
        s.trace(at("M0 -1 L0 -20", x, y, u, u), far, 0.5f * s.dp);
        s.solid(at("M0.5 -19 Q9.4 -13 7.4 -3.4 Q4 -4.8 0.5 -3.6 Z", x, y, u, u), sail);
        s.solid(at("M-0.6 -17 Q-6.6 -11 -7.6 -3.6 Q-4 -4.6 -0.6 -3.4 Z", x, y, u, u), s.mix(sail, far, 0.18f));
        s.trace(at("M0.5 -19 Q9.4 -13 7.4 -3.4 Q4 -4.8 0.5 -3.6 M3.6 -15.4 Q5.2 -9 3.8 -4.2 M-0.6 -17 Q-6.6 -11 -7.6 -3.6 Q-4 -4.6 -0.6 -3.4", x, y, u, u), far, 0.35f * s.dp);
        String body = "M-11.6 -3.8 Q-9 -1.6 -5 -1.8 L6 -1.8 Q10.6 -2.2 10.2 -6 Q9.8 -9.4 12 -9.6 Q13.4 -9.6 14.6 -8 L12.8 -8 Q12 -7.6 12.2 -5.6 Q12.4 0.6 6 1.4 L-6 1.4 Q-10.4 0.6 -11.6 -3.8 Z";
        s.solid(at(body, x, y, u, u), hull);
        s.trace(at(body, x, y, u, u), far, 0.4f * s.dp);
        s.trace(at("M-16 1.7 L-10 1.7 M9 1.7 L17 1.7", x, y, u, u), far, 0.45f * s.dp); // the water
        end(layer);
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

    // ---- Those they met

    private static final String[][] BIRD_PARTS = { // from above, nose to the left: how lit, then the plates of far wing, far gun, hull, near wing, near gun
            {"0.86", "M-15 -23.8 L-15.5 -25.1 L0 -30.6 L5.2 -32 L2.2 -30 Z", "0"},
            {"0.71", "M-14.6 -22.6 L-15 -23.8 L0.6 -29.4 L5.8 -30.8 L2.8 -28.9 Z", "0"},
            {"0.86", "M-14.2 -21.3 L-14.6 -22.6 L1.2 -28.2 L6.4 -29.6 L3.4 -27.7 Z", "0"},
            {"0.71", "M-13.8 -20.1 L-14.2 -21.3 L1.8 -27 L6.9 -28.4 L4 -26.5 Z", "0"},
            {"0.86", "M-13.3 -18.9 L-13.8 -20.1 L2.4 -25.8 L7.5 -27.3 L4.5 -25.3 Z", "0"},
            {"1.00", "M-10.7 -11.1 L-13.3 -18.9 L5.5 -25.6 L14.2 -20 Z", "0"},
            {"0.29", "M2.9 -28.9 L1.7 -29.1 L0.6 -31.4 L0.6 -33.5 L1.7 -33.3 L2.9 -31 Z", "1"},
            {"0.71", "M0.6 -31.4 L1.7 -29.1 L-20.6 -21.1 L-21.8 -23.4 Z", "1"},
            {"0.00", "M0.6 -33.5 L0.6 -31.4 L-21.8 -23.4 L-21.8 -25.5 Z", "1"},
            {"0.86", "M1.7 -29.1 L2.9 -28.9 L-19.4 -21 L-20.6 -21.1 Z M-20.6 -25.4 L-21.8 -25.5 L0.6 -33.5 L1.7 -33.3 Z", "1"},
            {"0.00", "M-19.4 -21 L-19.4 -23.1 L2.9 -31 L2.9 -28.9 Z", "1"},
            {"0.71", "M-19.4 -23.1 L-20.6 -25.4 L1.7 -33.3 L2.9 -31 Z", "1"},
            {"0.29", "M-19.4 -21 L-20.6 -21.1 L-21.8 -23.4 L-21.8 -25.5 L-20.6 -25.4 L-19.4 -23.1 Z M-20 -22.1 L-20.6 -22.2 L-21.2 -23.3 L-21.2 -24.4 L-20.6 -24.3 L-20 -23.2 Z", "1"},
            {"0.57", "M-21.2 -23.3 L-20.6 -22.2 L-38.6 -15.8 L-39.2 -16.9 Z", "1"},
            {"0.00", "M-21.2 -24.4 L-21.2 -23.3 L-39.2 -16.9 L-39.2 -18 Z", "1"},
            {"0.71", "M-20.6 -22.2 L-20 -22.1 L-38 -15.7 L-38.6 -15.8 Z M-38.6 -17.9 L-39.2 -18 L-21.2 -24.4 L-20.6 -24.3 Z", "1"},
            {"0.00", "M-38 -15.7 L-38 -16.8 L-20 -23.2 L-20 -22.1 Z", "1"},
            {"0.57", "M-38 -16.8 L-38.6 -17.9 L-20.6 -24.3 L-20 -23.2 Z", "1"},
            {"0.29", "M-38 -15.7 L-38.6 -15.8 L-39.2 -16.9 L-39.2 -18 L-38.6 -17.9 L-38 -16.8 Z", "1"},
            {"0.29", "M18.4 -19 L18.4 -17.8 L11.8 -18.3 L11.8 -20.7 Z", "2"},
            {"0.86", "M18.4 -17.8 L19.8 -15.5 L14.1 -14.3 L11.8 -18.3 Z M11.8 -18.3 L14.1 -14.3 L1.8 -9.7 L-0.7 -14.3 Z", "2"},
            {"0.00", "M11.8 -20.7 L11.8 -18.3 L-0.7 -14.3 L-0.7 -17.3 Z M19.8 -18.7 L18.4 -19 L11.8 -20.7 L14.1 -20.6 Z", "2"},
            {"1.00", "M19.8 -15.5 L22.2 -12.7 L17.9 -9.6 L14.1 -14.3 Z M14.1 -14.3 L17.9 -9.6 L5.9 -4.6 L1.8 -9.7 Z M1.8 -17.6 L-0.7 -17.3 L11.8 -20.7 L14.1 -20.6 Z", "2"},
            {"0.43", "M25.9 -9.8 L24.5 -10.5 L22.2 -12.7 L19.8 -15.5 L18.4 -17.8 L18.4 -19 L19.8 -18.7 L22.2 -16.6 L24.5 -13.7 L25.9 -11 Z", "2"},
            {"0.86", "M17.9 -17.4 L14.1 -20.6 L19.8 -18.7 L22.2 -16.6 Z", "2"},
            {"1.00", "M22.2 -12.7 L24.5 -10.5 L21.7 -6.2 L17.9 -9.6 Z", "2"},
            {"0.71", "M-0.7 -14.3 L1.8 -9.7 L-7.3 -5.1 L-9.1 -8.8 Z", "2"},
            {"0.00", "M-0.7 -17.3 L-0.7 -14.3 L-9.1 -8.8 L-9.1 -11.3 Z", "2"},
            {"0.86", "M1.8 -9.7 L5.9 -4.6 L-4.4 -1.3 L-7.3 -5.1 Z", "2"},
            {"1.00", "M17.9 -9.6 L21.7 -6.2 L9.9 -1 L5.9 -4.6 Z M24.5 -10.5 L25.9 -9.8 L24 -5.3 L21.7 -6.2 Z", "2"},
            {"0.71", "M21.7 -12.5 L17.9 -17.4 L22.2 -16.6 L24.5 -13.7 Z", "2"},
            {"1.00", "M5.9 -14.3 L1.8 -17.6 L14.1 -20.6 L17.9 -17.4 Z M-7.3 -11.7 L-9.1 -11.3 L-0.7 -17.3 L1.8 -17.6 Z", "2"},
            {"0.00", "M24 -5.3 L24 -7.7 L25.9 -11 L25.9 -9.8 Z", "2"},
            {"0.57", "M24 -7.7 L21.7 -12.5 L24.5 -13.7 L25.9 -11 Z", "2"},
            {"0.71", "M-9.1 -8.8 L-7.3 -5.1 L-14.3 -0.5 L-15.1 -2.5 Z", "2"},
            {"0.00", "M-9.1 -11.3 L-9.1 -8.8 L-15.1 -2.5 L-15.1 -4.1 Z", "2"},
            {"1.00", "M5.9 -4.6 L9.9 -1 L-1.5 1.1 L-4.4 -1.3 Z M21.7 -6.2 L24 -5.3 L12.5 -0.2 L9.9 -1 Z", "2"},
            {"0.86", "M-7.3 -5.1 L-4.4 -1.3 L-13 1.4 L-14.3 -0.5 Z M9.9 -8.9 L5.9 -14.3 L17.9 -17.4 L21.7 -12.5 Z", "2"},
            {"1.00", "M-4.4 -9.5 L-7.3 -11.7 L1.8 -17.6 L5.9 -14.3 Z M-14.3 -4.5 L-15.1 -4.1 L-9.1 -11.3 L-7.3 -11.7 Z M-4.4 -1.3 L-1.5 1.1 L-11.7 2.3 L-13 1.4 Z", "2"},
            {"0.00", "M12.5 -0.2 L12.5 -3.3 L24 -7.7 L24 -5.3 Z", "2"},
            {"0.71", "M12.5 -3.3 L9.9 -8.9 L21.7 -12.5 L24 -7.7 Z", "2"},
            {"0.57", "M-15.1 -2.5 L-14.3 -0.5 L-22.5 3.1 L-23 1.6 Z", "2"},
            {"0.86", "M9.9 -1 L12.5 -0.2 L0.3 1.3 L-1.5 1.1 Z", "2"},
            {"0.00", "M-15.1 -4.1 L-15.1 -2.5 L-23 1.6 L-23 0.4 Z", "2"},
            {"1.00", "M-13 -3.6 L-14.3 -4.5 L-7.3 -11.7 L-4.4 -9.5 Z", "2"},
            {"0.86", "M-14.3 -0.5 L-13 1.4 L-21.6 4.4 L-22.5 3.1 Z", "2"},
            {"0.43", "M-10.9 2 L-11.7 2.3 L-13 1.4 L-14.3 -0.5 L-15.1 -2.5 L-15.1 -4.1 L-14.3 -4.5 L-13 -3.6 L-11.7 -1.7 L-10.9 0.4 Z M-10.9 2 L-11.7 2.3 L-13 1.4 L-14.3 -0.5 L-15.1 -2.5 L-15.1 -4.1 L-14.3 -4.5 L-13 -3.6 L-11.7 -1.7 L-10.9 0.4 Z", "2"},
            {"0.86", "M-1.5 -5.5 L-4.4 -9.5 L5.9 -14.3 L9.9 -8.9 Z M-14.3 -4.5 L-15.1 -4.1 L-23 0.4 L-22.5 0.1 Z M-1.5 1.1 L0.3 1.3 L-10.9 2 L-11.7 2.3 Z M-13 1.4 L-11.7 2.3 L-20.7 5 L-21.6 4.4 Z", "2"},
            {"0.14", "M0.3 1.3 L0.3 -1.2 L12.5 -3.3 L12.5 -0.2 Z", "2"},
            {"0.86", "M-11.7 -1.7 L-13 -3.6 L-4.4 -9.5 L-1.5 -5.5 Z", "2"},
            {"1.00", "M-21.6 0.7 L-22.5 0.1 L-14.3 -4.5 L-13 -3.6 Z", "2"},
            {"0.00", "M-20.7 5 L-20.2 4.6 L-10.9 2 L-11.7 2.3 Z", "2"},
            {"0.71", "M0.3 -1.2 L-1.5 -5.5 L9.9 -8.9 L12.5 -3.3 Z", "2"},
            {"0.14", "M-10.9 2 L-10.9 0.4 L0.3 -1.2 L0.3 1.3 Z", "2"},
            {"0.57", "M-23 1.6 L-22.5 3.1 L-34.4 8.4 L-34.9 7 Z", "2"},
            {"0.71", "M-10.9 0.4 L-11.7 -1.7 L-1.5 -5.5 L0.3 -1.2 Z", "2"},
            {"0.00", "M-23 0.4 L-23 1.6 L-34.9 7 L-34.9 6 Z", "2"},
            {"0.86", "M-22.5 3.1 L-21.6 4.4 L-33.6 9.6 L-34.4 8.4 Z M-20.7 1.9 L-21.6 0.7 L-13 -3.6 L-11.7 -1.7 Z", "2"},
            {"0.00", "M-20.2 4.6 L-20.2 3.5 L-10.9 0.4 L-10.9 2 Z", "2"},
            {"0.86", "M-40 5.8 L-38.5 8.6 L-43 10.4 L-44.5 7.2 Z", "2"},
            {"0.71", "M-34.2 6.6 L-33.6 7.9 L-38.5 8.6 L-40 5.8 Z", "2"},
            {"0.57", "M-20.2 3.5 L-20.7 1.9 L-11.7 -1.7 L-10.9 0.4 Z", "2"},
            {"0.14", "M-40 4 L-40 5.8 L-44.5 7.2 L-44.5 5.3 Z", "2"},
            {"0.43", "M-34.2 5.6 L-34.2 6.6 L-40 5.8 L-40 4 Z", "2"},
            {"0.00", "M-22.5 0.1 L-23 0.4 L-34.9 6 L-34.4 5.6 Z", "2"},
            {"1.00", "M-21.6 4.4 L-20.7 5 L-32.8 10.2 L-33.6 9.6 Z M-33.6 7.9 L-32.8 9.1 L-36.2 11.6 L-38.5 8.6 Z M-38.5 8.6 L-36.2 11.6 L-40.5 13.6 L-43 10.4 Z M-33.6 6.2 L-34.4 5.6 L-22.5 0.1 L-21.6 0.7 Z", "2"},
            {"0.00", "M-32.8 10.2 L-32.3 9.8 L-20.2 4.6 L-20.7 5 Z", "2"},
            {"0.14", "M-33.6 5.4 L-34.2 5.6 L-40 4 L-38.5 4 Z", "2"},
            {"1.00", "M-43 5.2 L-44.5 5.3 L-40 4 L-38.5 4 Z", "2"},
            {"0.86", "M-44.5 7.2 L-43 10.4 L-47.3 12.7 L-48.3 10.5 Z", "2"},
            {"0.14", "M-44.5 5.3 L-44.5 7.2 L-48.3 10.5 L-48.3 9.1 Z", "2"},
            {"0.86", "M-32.8 7.4 L-33.6 6.2 L-21.6 0.7 L-20.7 1.9 Z", "2"},
            {"0.00", "M-32.3 9.8 L-32.3 8.8 L-20.2 3.5 L-20.2 4.6 Z", "2"},
            {"0.57", "M-31.3 9.6 L-31.9 9.8 L-32.8 9.1 L-33.6 7.9 L-34.2 6.6 L-34.2 5.6 L-33.6 5.4 L-32.8 6 L-31.9 7.3 L-31.3 8.6 Z", "2"},
            {"1.00", "M-32.8 9.1 L-31.9 9.8 L-33.9 13.6 L-36.2 11.6 Z", "2"},
            {"0.57", "M-32.3 8.8 L-32.8 7.4 L-20.7 1.9 L-20.2 3.5 Z", "2"},
            {"0.43", "M-32.3 9.8 L-32.8 10.2 L-33.6 9.6 L-34.4 8.4 L-34.9 7 L-34.9 6 L-34.4 5.6 L-33.6 6.2 L-32.8 7.4 L-32.3 8.8 Z", "2"},
            {"1.00", "M-43 10.4 L-40.5 13.6 L-45.6 14.8 L-47.3 12.7 Z M-36.2 5.8 L-38.5 4 L-33.6 5.4 L-32.8 6 Z M-47.3 9 L-48.3 9.1 L-44.5 5.3 L-43 5.2 Z M-36.2 11.6 L-33.9 13.6 L-38 15.7 L-40.5 13.6 Z M-31.9 9.8 L-31.3 9.6 L-32.4 13.8 L-33.9 13.6 Z M-40.5 7.2 L-43 5.2 L-38.5 4 L-36.2 5.8 Z", "2"},
            {"0.86", "M-33.9 8.9 L-36.2 5.8 L-32.8 6 L-31.9 7.3 Z", "2"},
            {"0.71", "M-48.3 10.5 L-47.3 12.7 L-49.6 14.1 L-50 13.3 Z", "2"},
            {"0.14", "M-48.3 9.1 L-48.3 10.5 L-50 13.3 L-50 12.7 Z", "2"},
            {"1.00", "M-40.5 13.6 L-38 15.7 L-44 16.1 L-45.6 14.8 Z", "2"},
            {"0.14", "M-32.4 13.8 L-32.4 12 L-31.3 8.6 L-31.3 9.6 Z", "2"},
            {"0.86", "M-47.3 12.7 L-45.6 14.8 L-49.1 14.9 L-49.6 14.1 Z", "2"},
            {"0.57", "M-32.4 12 L-33.9 8.9 L-31.9 7.3 L-31.3 8.6 Z", "2"},
            {"1.00", "M-49.6 12.6 L-50 12.7 L-48.3 9.1 L-47.3 9 Z M-45.6 10.3 L-47.3 9 L-43 5.2 L-40.5 7.2 Z M-33.9 13.6 L-32.4 13.8 L-36.4 15.9 L-38 15.7 Z M-45.6 14.8 L-44 16.1 L-48.5 15.4 L-49.1 14.9 Z M-38 10.5 L-40.5 7.2 L-36.2 5.8 L-33.9 8.9 Z M-49.1 13.1 L-49.6 12.6 L-47.3 9 L-45.6 10.3 Z", "2"},
            {"0.57", "M-48.1 15.3 L-48.5 15.4 L-49.1 14.9 L-49.6 14.1 L-50 13.3 L-50 12.7 L-49.6 12.6 L-49.1 13.1 L-48.5 13.9 L-48.1 14.7 Z", "2"},
            {"1.00", "M-38 15.7 L-36.4 15.9 L-43 16.1 L-44 16.1 Z", "2"},
            {"0.14", "M-48.5 15.4 L-48.1 15.3 L-43 16.1 L-44 16.1 Z M-36.4 15.9 L-36.4 13.9 L-32.4 12 L-32.4 13.8 Z", "2"},
            {"1.00", "M-44 12.5 L-45.6 10.3 L-40.5 7.2 L-38 10.5 Z", "2"},
            {"0.86", "M-36.4 13.9 L-38 10.5 L-33.9 8.9 L-32.4 12 Z", "2"},
            {"1.00", "M-48.5 13.9 L-49.1 13.1 L-45.6 10.3 L-44 12.5 Z", "2"},
            {"0.29", "M-48.1 15.3 L-48.1 14.7 L-43 14.7 L-43 16.1 Z", "2"},
            {"0.86", "M-48.1 14.7 L-48.5 13.9 L-44 12.5 L-43 14.7 Z", "2"},
            {"0.29", "M-43 16.1 L-43 14.7 L-36.4 13.9 L-36.4 15.9 Z", "2"},
            {"0.86", "M-43 14.7 L-44 12.5 L-38 10.5 L-36.4 13.9 Z", "2"},
            {"0.86", "M25.1 -8.3 L30.2 0.8 L11.4 7.5 L0.2 0.5 Z", "3"},
            {"0.71", "M29.5 1.3 L35.3 2.3 L31.3 5.1 L15.2 10.8 L11.4 7.5 Z", "3"},
            {"0.43", "M33.2 4.7 L39 5.7 L35 8.4 L19.1 14.1 L15.2 10.8 Z", "3"},
            {"0.71", "M36.9 8.1 L42.6 9.1 L38.7 11.8 L22.9 17.4 L19.1 14.1 Z", "3"},
            {"0.43", "M40.6 11.4 L46.3 12.4 L42.4 15.2 L26.8 20.7 L22.9 17.4 Z", "3"},
            {"0.71", "M44.2 14.8 L50 15.8 L46.1 18.6 L30.6 24.1 L26.8 20.7 Z", "3"},
            {"0.29", "M48.9 20.2 L47.8 20.1 L46.6 17.8 L46.6 15.7 L47.8 15.8 L48.9 18.1 Z", "4"},
            {"0.71", "M46.6 17.8 L47.8 20.1 L25.5 28 L24.3 25.7 Z", "4"},
            {"0.00", "M46.6 15.7 L46.6 17.8 L24.3 25.7 L24.3 23.6 Z", "4"},
            {"0.86", "M47.8 20.1 L48.9 20.2 L26.6 28.2 L25.5 28 Z M25.5 23.8 L24.3 23.6 L46.6 15.7 L47.8 15.8 Z", "4"},
            {"0.00", "M26.6 28.2 L26.6 26.1 L48.9 18.1 L48.9 20.2 Z", "4"},
            {"0.71", "M26.6 26.1 L25.5 23.8 L47.8 15.8 L48.9 18.1 Z", "4"},
            {"0.29", "M26.1 27.1 L25.5 27 L24.9 25.8 L24.9 24.7 L25.5 24.8 L26.1 26 Z M26.6 28.2 L25.5 28 L24.3 25.7 L24.3 23.6 L25.5 23.8 L26.6 26.1 Z", "4"},
            {"0.57", "M24.9 25.8 L25.5 27 L7.5 33.4 L6.9 32.2 Z", "4"},
            {"0.00", "M24.9 24.7 L24.9 25.8 L6.9 32.2 L6.9 31.1 Z", "4"},
            {"0.71", "M25.5 27 L26.1 27.1 L8.1 33.5 L7.5 33.4 Z M7.5 31.2 L6.9 31.1 L24.9 24.7 L25.5 24.8 Z", "4"},
            {"0.00", "M8.1 33.5 L8.1 32.4 L26.1 26 L26.1 27.1 Z", "4"},
            {"0.57", "M8.1 32.4 L7.5 31.2 L25.5 24.8 L26.1 26 Z", "4"},
            {"0.29", "M8.1 33.5 L7.5 33.4 L6.9 32.2 L6.9 31.1 L7.5 31.2 L8.1 32.4 Z", "4"}};
    private static final String[][] WARBIRD_PARTS = {
            {"M22 19 Q38 32 62 33.6 L88 29 L97 21 L85 21.4 Q62 27.4 42 21.4 L27 17 Z", "0.30"},
            {"M79 12 L96 12.4 L100 17 L96 21.6 L79 22 Q75.6 17 79 12 Z", "0.18"},
            {"M20 15 Q36 1.6 62 0.4 L90 5 L98 13 L85 12.6 Q62 6.6 42 12.6 L27 17 Z", "0"},
            {"M0 18.4 L5 14.8 L15 12.4 L27 13.4 L32 17 L25 20.4 L12 21.8 L3 20.8 Z", "0.08"}};
    private static final String[] P_BIRD = {"...........G...........", "........GEFFE..........", "......EFFEGGGG.........", "...EFF..GGGGGGGG.......", ".........GGGGGGGG......", ".........GGGGGGGEE.....", "........GGGGGEEGGG.....", ".......GGGEEEGGGGG.....", ".....GEFFFF.GGGGGGG....", ".GGGEF.......GGGEEEF...", "GGGGF..........EFEEEE..", "EEEF............EEEFEEE", ".................FEEEEF", ".................EEFF..", "...............FFF.....", ".............FF........"};
    private static final String[] P_WARBIRD = {".....DDDDDDDD..", "...DDDDDDDDDDD.", "HDDDD......DDgg", "HHDDD......DDgg", "...DDDDDDDDDDD.", ".....DDDDDDDD.."};
    private static final String[] P_LIGHTSHIP = {"...o....oo...", "..ooo..oooo..", ".ooooo.oooooo", ".ooooo.ooooo.", "..oooo.oooo..", "...oo..oo....", ".HHHHHHHHHH..", "...oo..oo....", "..ooo..ooo...", "...o....o...."};

    /** Ships that are not Starfleet's, on the same course. */
    private void visitor(int kind) {
        float size = shipSize() * (kind == WARBIRD ? 1.12f : kind == BIRD_OF_PREY ? 1.10f : 0.80f), u = size / 100, part = turnPart(), y = s.base * (kind == BIRD_OF_PREY ? 0.60f : 0.64f), high = size * (kind == LIGHTSHIP ? 0.46f : kind == BIRD_OF_PREY ? 0.34f : 0.20f);
        float x = free(s.w * (0.88f - 0.74f * part), y, size * 0.54f, high, 0);
        if (s.sprite(kind == BIRD_OF_PREY ? P_BIRD : kind == WARBIRD ? P_WARBIRD : P_LIGHTSHIP, x, y + (kind == BIRD_OF_PREY ? 8 : 4))) return;
        if (kind == LIGHTSHIP) lightship(x, y, u); else if (kind == BIRD_OF_PREY) birdOfPrey(x, y, u, s.only == NONE && (part < 0.12f || part > 0.88f)); else warbird(x - size / 2, y - 17 * u, u);
    }

    private void birdOfPrey(float x, float y, float u, boolean cloaked) {
        int layer = haze(cloaked ? 0.20f : 0.94f), dark = 0xFF24352A, light = 0xFF9DBE80;
        Path[] whole = new Path[5]; // far wing, far gun, hull, near wing, near gun
        for (int i = 0; i < whole.length; i++) whole[i] = new Path();
        for (String[] p : BIRD_PARTS) whole[p[2].charAt(0) - '0'].addPath(at(p[1], x, y, u, u));
        if (s instanceof Minimal) for (Path p : whole) {
            Path one = new Path();
            one.op(p, p, Path.Op.UNION);
            s.model(one, dark, dark);
        } else {
            for (int i = 0; i < whole.length; i++) {
                s.solid(whole[i], s.mix(dark, light, 0.5f)); // so that no wallpaper shows between the plates
                for (String[] p : BIRD_PARTS) if (p[2].charAt(0) - '0' == i) s.solid(at(p[1], x, y, u, u), s.mix(dark, light, Float.parseFloat(p[0])));
            }
        }
        end(layer);
        if (cloaked) { // the air ripples where it is
            for (int i = 0; i < 4; i++) s.trace(at("M-34 0 Q-17 -4 0 0 Q17 4 34 0", x, y + (-9 + 6 * i) * u, u, u), 0x508FE6D0, 0.4f * s.dp);
            return;
        }
        s.lamp(x + -48.5f * u, y + 13f * u, 0.5f * s.dp, RED); // the torpedo tube
    }

    private void warbird(float left, float top, float u) {
        int layer = haze(0.86f), hull = s.mix(hull(), 0xFF4C8066, 0.55f), rim = s.mix(s.rimColor(), 0xFFBFE8C0, 0.4f);
        if (s instanceof Minimal) {
            Path all = new Path();
            for (String[] p : WARBIRD_PARTS) all.op(at(p[0], left, top, u, u), Path.Op.UNION);
            s.model(all, hull, hull);
        } else for (String[] p : WARBIRD_PARTS) s.model(at(p[0], left, top, u, u), s.mix(hull, s.pal.landDark, Float.parseFloat(p[1])), rim);
        end(layer);
        s.trace(at("M81 14.8 L95 15 M81 19.2 L95 19", left, top, u, u), 0xD056E07A, 0.55f * s.dp);
        s.lamp(left + 4 * u, top + 18 * u, 0.42f * s.dp, BORG);
        for (int i = 0; i < 6; i++) glint(left + (46 + 7 * i) * u, top + (5.4f - 0.1f * i) * u, 0.22f, 0xFFD8FFC8);
    }

    /** A Bajoran ship of wood and brass that sails on sunlight. */
    private void lightship(float x, float y, float u) {
        int brass = s.mix(0xFFC98A45, s.pal.landDark, 0.10f), cloth = 0xFFE8B468;
        int layer = haze(0.90f);
        String[] sails = {"M-8 -3 L-40 -27 Q-29 -29 -25 -40 Q-15 -35 -5 -45 L-1 -3 Z", "M2 -3 L7 -48 Q17 -39 27 -41 Q29 -30 42 -27 L12 -3 Z", "M-8 5 L-28 24 Q-19 25 -15 33 Q-8 29 -3 35 L-1 5 Z", "M2 5 L6 37 Q13 30 21 32 Q23 24 32 22 L11 5 Z"};
        String[] ribs = {"M-7 -3 L-40 -27 M-5 -3 L-25 -40 M-1 -3 L-5 -45", "M2 -3 L7 -48 M6 -3 L27 -41 M12 -3 L42 -27", "M-8 5 L-28 24 M-5 5 L-15 33 M-1 5 L-3 35", "M2 5 L6 37 M6 5 L21 32 M11 5 L32 22"};
        for (int i = 0; i < 4; i++) {
            s.mist(at(sails[i], x, y, u, u), s.mix(cloth, brass, i < 2 ? 0 : 0.35f), 0.95f);
            s.trace(at(ribs[i], x, y, u, u), brass, 0.4f * s.dp);
            s.trace(at(sails[i], x, y, u, u), s.mix(cloth, 0xFFFFFFFF, 0.45f), 0.4f * s.dp);
        }
        s.model(at("M-34 2 Q-18 -4 6 -3.6 L26 -2 L36 1 L26 4.4 Q0 8 -18 5.6 Z", x, y, u, u), brass, 0xFFFFE3B0);
        end(layer);
        for (int i = 0; i < 3; i++) glint(x + (-14 + 7 * i) * u, y + 0.6f * u, 0.32f, 0xFFFFF0C8);
    }

    private static final String[] P_CRYSTAL = {"....W....", ".v..b..v.", "..b.b.b..", "...bWb...", "WbbWWWbbW", "...bWb...", "..b.b.b..", ".v..b..v.", "....W...."};

    /** A snowflake the size of a moon: every arm branches, and every branch again. */
    private void crystal() {
        float size = s.eggSize * Math.max(11 * s.dp, Math.min(17 * s.dp, s.base * 0.15f)), y = s.base * 0.50f, x = inSky(0.66f, y, size, size);
        if (s.sprite(P_CRYSTAL, x, y + 4)) return;
        s.radial(x, y, size * 1.25f, 0x669FC4FF, 0x229FC4FF);
        int layer = haze(0.92f);
        Path arms = new Path(), twigs = new Path();
        for (int i = 0; i < 11; i++) {
            double t = Math.PI * 2 * i / 11 + 0.15;
            float len = size * (i % 2 == 0 ? 1 : 0.74f);
            arms.moveTo(x, y);
            arms.lineTo(x + (float) Math.cos(t) * len, y + (float) Math.sin(t) * len);
            for (int k = 1; k <= 3; k++) for (int side = -1; side <= 1; side += 2) {
                float from = len * (0.28f + 0.19f * k), out = len * (0.30f - 0.06f * k);
                float px = x + (float) Math.cos(t) * from, py = y + (float) Math.sin(t) * from;
                twigs.moveTo(px, py);
                twigs.lineTo(px + (float) Math.cos(t + side * 0.75) * out, py + (float) Math.sin(t + side * 0.75) * out);
            }
        }
        s.trace(twigs, 0xFFA9B4F5, 0.45f * s.dp);
        s.trace(arms, 0xFFD5E6FF, 0.75f * s.dp);
        end(layer);
        for (int i = 0; i < 11; i += 2) {
            double t = Math.PI * 2 * i / 11 + 0.15;
            glint(x + (float) Math.cos(t) * size, y + (float) Math.sin(t) * size, 0.45f, 0xFFF2F8FF);
        }
        s.lamp(x, y, size * 0.09f, 0xFFE6F2FF);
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
