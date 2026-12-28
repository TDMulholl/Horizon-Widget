package ca.horizon.widget;

import android.graphics.Path;
import android.graphics.RectF;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Middle-earth on the cover screen, Starfleet on the inner one. What shows depends on the clock, the sky and the date. */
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

    static void sky(Scene s, float bx, float by) {
        Eggs e = new Eggs(s);
        if (s.inner) e.space(bx, by); else e.middleEarthSky(bx, by);
    }

    static void land(Scene s) {
        Eggs e = new Eggs(s);
        if (s.inner) e.landing(); else e.middleEarth();
    }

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
    private float man() { return Math.min(s.base * 0.17f, Math.max(s.person, Math.max(9 * s.dp, Math.min(15 * s.dp, s.base * 0.085f)))); }

    private void middleEarthSky(float bx, float by) {
        float u = man() / 10;
        if (s.dayTime && s.pass != null) {
            // The One Ring, when the sun stands at its highest
            if (Math.abs(s.now - (s.pass.rise + s.pass.set) / 2) < 8 * 60000L) ring(bx, by);
            // The Eagles are coming, on clear days
            if (s.cover < 38 && s.weather != null && !s.weather.windy()) {
                float ex = s.w * (bx < s.w / 2 ? 0.66f : 0.30f), ey = s.base * 0.50f;
                eagle(ex, ey, u * 1.5f);
                eagle(ex + 17 * u, ey - 6 * u, u * 1.1f);
                eagle(ex + 27 * u, ey + 3 * u, u * 0.9f);
            }
        }
        if (s.weather != null && s.weather.thunder()) nazgul(s.w * 0.50f, s.base * 0.60f, u * 1.6f);
        // The light of Earendil, in the west after dusk
        if (!s.dayTime && s.light > 0.02f || !s.dayTime && hours > 16 && hours < 21) star(s.w * 0.80f, s.base * 0.46f, u * 3.2f);
        // Gandalf's fireworks for Bilbo's birthday, September 22
        if (date == 922 && !s.dayTime) {
            burst(s.w * 0.70f, s.base * 0.42f, u * 11, LAMP);
            burst(s.w * 0.55f, s.base * 0.58f, u * 8, EMBER);
            burst(s.w * 0.86f, s.base * 0.60f, u * 7, 0xFF7FBF6A);
        }
    }

    private void ring(float x, float y) {
        Path p = new Path();
        p.addCircle(x, y, s.r * 1.22f, Path.Direction.CW);
        s.trace(p, 0xFFB97A17, s.r * 0.26f);
        s.trace(p, 0xFFFFD775, s.r * 0.13f);
        Path fire = new Path();
        for (int i = 0; i < 18; i++) fire.addArc(new RectF(x - s.r * 1.22f, y - s.r * 1.22f, x + s.r * 1.22f, y + s.r * 1.22f), i * 20, i % 3 == 0 ? 11 : 5);
        s.trace(fire, EMBER, Math.max(0.8f * s.dp, s.r * 0.045f));
    }

    private void eagle(float x, float y, float u) { s.solid(at("M-8 -2 Q-4 -5 -1 -1 L0 -1.6 L1.2 -1 Q4 -5 8 -3 Q4 -2.6 1.6 1 L0.4 2.6 L-1 1 Q-4 -2.4 -8 -2 Z", x, y, u, u), s.nearColor()); }

    private void nazgul(float x, float y, float u) {
        s.solid(at("M-13 -3 L-9 -9 Q-5 -8 -2.2 -2 L-1 -2.4 L0.2 -2 Q4 -9 10 -10 L14 -4 Q11.5 -5 10 -2.6 Q8 -4 6 -0.6 Q4 -1.6 2 1.4 Q5 3 9 2.4 Q5 4.6 0.6 2.8"
                + " L-2 2.2 Q-5 2.6 -7.4 1 L-10 1.6 L-9.6 0.2 L-7 -0.4 Q-4.6 0.8 -2.6 0.4 Q-4 -2 -6 -1.6 Q-7 -4 -9 -2.6 Q-10.6 -4.2 -13 -3 Z M-1.6 -2.2 L-1 -5 Q0 -6.2 0.9 -5 L1.3 -2 Z", x, y, u, u), s.nearColor());
    }

    private void star(float x, float y, float size) {
        s.lamp(x, y, size * 0.22f, 0xFFEAF6FF);
        s.solid(at("M0 -1.5 Q0.1 -0.1 1.1 0 Q0.1 0.1 0 1.5 Q-0.1 0.1 -1.1 0 Q-0.1 -0.1 0 -1.5 Z", x, y, size, size), s.darkInk ? s.pal.far : 0xFFEAF6FF);
    }

    private void burst(float x, float y, float size, int color) {
        Path p = new Path();
        for (int i = 0; i < 12; i++) {
            double t = Math.PI * 2 * i / 12;
            float a = size * (i % 2 == 0 ? 1 : 0.7f), dx = (float) Math.cos(t), dy = (float) Math.sin(t);
            p.moveTo(x + dx * a * 0.35f, y + dy * a * 0.35f);
            p.lineTo(x + dx * a, y + dy * a);
        }
        s.trace(p, color, 1.2f * s.dp);
    }

    private void middleEarth() {
        float u = man() / 10;
        mordor(u);
        shire(u);
        beacons(u);
        if (s.dayTime && s.pass != null && s.pass.progress(s.now) < 0.08) { // "Look to my coming at first light"
            rider(s.w * 0.37f, ground(s.w * 0.37f), u * 1.25f);
            return;
        }
        walkers(u);
    }

    /** East is on the left: the widget faces south. */
    private void mordor(float u) {
        boolean fallen = date == 325; // the Ring is destroyed
        float x = s.w * 0.215f, y = ground(x) + s.dp, m = u * 1.25f;
        int rock = s.farColor();
        if (s.light < 0.6f || fallen) s.lamp(x, y - 24 * m, 2.4f * m, EMBER);
        s.shape(at("M-26 0 L-17 -8 L-14 -9 L-6 -21 L-3.4 -23 L-1.4 -21.6 L1.4 -22 L3 -23.4 L6 -20 L13 -10 L17 -8.4 L27 0 Z", x, y, m, m), rock);
        s.trace(at("M0 -21.6 L-0.8 -17 L1 -14 L-0.6 -10.6 M1 -14 L3 -11", x, y, m, m), s.light < 0.6f || fallen ? FIRE : EMBER, 0.9f * s.dp);
        if (fallen) s.trace(at("M-1 -24 Q-6 -31 -11 -30 M0 -24 Q-1 -33 2 -37 M1 -24 Q7 -31 12 -31", x, y, m, m), FIRE, 1.3f * s.dp);
        float tx = s.w * 0.075f;
        y = ground(tx) + s.dp;
        s.shape(at("M-5 0 L-3.6 -5 L-2.6 -6 L-2.2 -18 L-3.4 -20 L-3.6 -27 L-1.8 -22.5 L1.8 -22.5 L3.6 -27 L3.4 -20 L2.2 -18 L2.6 -6 L3.6 -5 L5 0 Z", tx, y, m, m), rock);
        if (fallen) return;
        s.lamp(tx, y - 25.4f * m, 0.9f * m, FIRE);
        s.solid(at("M-2.3 -25.4 Q0 -27.8 2.3 -25.4 Q0 -23 -2.3 -25.4 Z", tx, y, m, m), FIRE);
        s.solid(at("M0 -27 L0.45 -25.4 L0 -23.8 L-0.45 -25.4 Z", tx, y, m, m), 0xFF2A0E05);
    }

    private void shire(float u) {
        float x = s.w * 0.885f, y = ground(x) + s.dp, m = u * 1.1f;
        s.shape(at("M-19 0 Q-15 -11 -3 -13 Q10 -14 19 0 Z", x, y, m, m), s.darkInk || s.inner ? s.pal.land : s.pal.landDeep);
        s.solid(at("M8 -11 L8 -15.5 L10 -15.5 L10 -10 Z", x, y, m, m), s.farColor());
        Path door = new Path();
        door.addCircle(x - 3 * m, y - 4.6f * m, 4.2f * m, Path.Direction.CW);
        s.solid(door, s.light < 0.6f ? LAMP : 0xFFD9C27A);
        door = new Path();
        door.addCircle(x - 3 * m, y - 4.6f * m, 3.2f * m, Path.Direction.CW);
        s.solid(door, 0xFF3F6B3A);
        s.lamp(x - 3 * m, y - 4.6f * m, 0.45f * m, LAMP);
        for (int i = 0; i < 2; i++) {
            Path window = new Path();
            window.addCircle(x + (5 + 5.4f * i) * m, y - 5 * m, 1.5f * m, Path.Direction.CW);
            s.solid(window, s.light < 0.6f ? LAMP : 0xFF4A4528);
        }
    }

    /** The beacons are lit: one after another as the light goes. */
    private void beacons(float u) {
        if (s.dayTime || s.light <= 0 || hours < 12) return;
        int lit = 1 + (int) ((0.42f - s.light) / 0.42f * 5);
        for (int i = 0; i < Math.min(5, lit); i++) {
            float x = s.w * (0.70f - 0.085f * i), y = ground(x);
            s.solid(at("M-2 0 L-1 -2.6 L1 -2.6 L2 0 Z", x, y, u, u), s.nearColor());
            s.lamp(x, y - 4 * u, 1.3f * u, FIRE);
        }
    }

    /** One day is the whole road: four hobbits leave the Shire, nine walk from Rivendell, and Frodo, Sam and Gollum reach Mordor. */
    private void walkers(float u) {
        float road = hours / 24, x = s.w * (0.76f - 0.42f * road), step = 6.6f * u;
        int color = s.nearColor();
        if (road < 0.25f) {
            for (int i = 0; i < 4; i++) walker(x + i * step * 0.9f, u * 0.68f, i == 0 ? 'f' : 'h', color);
        } else if (road < 0.62f) {
            String all = "gahlfhbhd"; // Gandalf, Aragorn, Legolas, Boromir, Gimli and the four hobbits
            for (int i = 0; i < all.length(); i++) {
                char who = all.charAt(i);
                walker(x + (i - 4) * step, u * (who == 'h' || who == 'f' ? 0.66f : who == 'd' ? 0.74f : 1), who, color);
            }
        } else {
            walker(x, u * 0.72f, 'f', color);
            walker(x + step, u * 0.72f, 'h', color);
            float gx = x + step * 3.4f;
            s.solid(at("M-3.2 0 L-2.6 -2.4 L-3.6 -3.2 Q-4.6 -4.6 -3.2 -5 Q-2 -5 -2 -3.8 Q0.6 -4.6 2 -2.4 L2.6 0 L1.8 0 L1.2 -1.6 L-1.4 -1.6 L-2.4 0 Z", gx, ground(gx), u, u), color);
        }
    }

    private void walker(float x, float u, char who, int color) {
        float y = ground(x);
        s.solid(at("M-2.6 0 L-1.7 -6.2 Q-1.4 -8 0 -8 Q1.5 -8 1.9 -6 L2.8 0 L1 0 L0.2 -1.6 L-0.8 0 Z M-1.3 -9 Q-1.2 -10.3 0 -10.3 Q1.3 -10.3 1.3 -9 Q1.3 -7.7 0 -7.7 Q-1.3 -7.7 -1.3 -9 Z", x, y, u, u), color);
        if (who == 'g') {
            s.solid(at("M-2.9 -9.4 L2.9 -9.4 L1.4 -10.2 L1.2 -13.6 L-1.2 -10.2 Z", x, y, u, u), color);
            s.trace(at("M-3.4 0 L-3.4 -11.6", x, y, u, u), color, 0.8f * s.dp);
            if (s.light < 0.4f) s.lamp(x - 3.4f * u, y - 12 * u, 0.8f * u, 0xFFEAF6FF);
        } else if (who == 'l') s.trace(at("M2.4 -3 Q4.4 -6.4 2 -10", x, y, u, u), color, 0.7f * s.dp);
        else if (who == 'b') s.solid(at("M1 -3.4 Q1 -6.8 3 -6.8 Q5 -6.8 5 -3.4 Q4 -1.6 3 -1.4 Q2 -1.6 1 -3.4 Z", x, y, u, u), color);
        else if (who == 'd') s.trace(at("M-2.8 -1 L-2.8 -9 M-4.2 -8.8 L-1.4 -8.8", x, y, u, u), color, 0.9f * s.dp);
        else if (who == 'a') s.trace(at("M1.6 -5 L4 -0.8", x, y, u, u), color, 0.7f * s.dp);
        else if (who == 'f') s.lamp(x - 1.2f * u, y - 5.4f * u, 0.42f * u, LAMP); // he has it
    }

    private void rider(float x, float y, float u) {
        s.solid(at("M-9 -6 Q-12 -6.4 -13 -3.6 Q-11 -4.6 -8.8 -4.4 L-9.6 -2 L-11.4 0.2 L-10.2 0.4 L-7.8 -1.8 L-6.6 -3.8 L-1.6 -3.6 L1.4 -1.8 L0.2 0.2 L1.4 0.4 L3.2 -2 L2.2 -4 L4.6 -2.8 L6.6 -3.4 L6.4 -4.2 L4.8 -4 L3.6 -5.6"
                + " L5 -8.2 L6 -9.8 L8.8 -8.8 L9.2 -9.8 L6.6 -12 L5.6 -13 L5.4 -11.8 Q2.6 -10.6 0.8 -8 Q-4 -7.4 -9 -6 Z", x, y, u, u), s.nearColor());
        s.solid(at("M-5.6 -5.4 Q-4.8 -13 -2.4 -13.6 Q-0.8 -13.4 -0.4 -10 L0.6 -6 L-1 -4 Z M-2.9 -14.6 Q-2.8 -16 -1.6 -16 Q-0.4 -16 -0.4 -14.6 Q-0.4 -13.3 -1.6 -13.3 Q-2.9 -13.3 -2.9 -14.6 Z", x, y, u, u), s.nearColor());
        s.trace(at("M1.2 -5.6 L4.6 -17", x, y, u, u), s.nearColor(), 0.9f * s.dp);
        s.lamp(x + 4.7f * u, y - 17.4f * u, 0.9f * u, 0xFFFFF6DC);
    }

    // ---- Starfleet

    private static final String GALAXY = "M0 9.4 Q3 6.8 19 5 Q27 2.6 33 2.2 L40 2.2 Q45 3.2 58 6 Q65 8 65 9.6 Q60 12 41 13.2 Q14 13 0 9.4 Z M36 12.6 L55 12 Q57 17 63 20 L44 21.4 Q40 17 36 12.6 Z"
            + " M33.6 22.4 Q36 18.6 44 18.8 L66 18.6 Q82 19.4 90 21.6 Q81 24.6 64 26.8 Q44 28.6 37 26.8 Q33.4 25 33.6 22.4 Z M65 20 L71 14 L79 14 L76 21 Z M55 12.6 Q55.4 10 61 10 L96 10.4 Q100 11.4 100 13 L95 15 L60 15.6 Q55.4 15.2 55 12.6 Z";
    private static final String INTREPID = "M0 11.6 Q9 8 25 6 L33 3.2 L41 3.2 L46 6 L63 8.8 Q67 10.4 66 12.4 L50 15.4 Q20 15.4 0 11.6 Z M29 14.6 L66 11.6 L89 15 Q90 17.4 86 18.6 Q62 25.4 43 23.6 Q33 21.6 29 14.6 Z M71 13.6 L76 8 L84 8 L82 15 Z M62 6.6 Q62 4 66 4 L97 5 Q100 6 100 7.2 L96 9 L66 9.2 Q62 9 62 6.6 Z";
    private static final String DEFIANT = "M0 13 L2 11 L15 10 Q25 2.4 48 1.6 L79 1.6 L85 4 L85 8 L72 9 L75 14 L72 19 L85 20 L85 24 L79 26.4 L48 26.4 Q25 25.6 15 18 L2 17 L0 15 Z";

    private void space(float bx, float by) {
        float sky = s.base;
        boolean storm = s.weather != null && s.weather.thunder();
        // Three watches a day, one ship each: Enterprise-D, Voyager, Defiant. Each crosses the view in eight hours.
        int watch = (int) (hours / 8);
        float along = hours % 8 / 8, size = Math.min(sky * 0.70f, 92 * s.dp), x = s.w * (0.92f - 0.62f * along), y = sky * 0.70f;
        if (s.bodyUp && Math.abs(bx - x) < size * 0.5f + s.r * 2.8f) { // clear of the sun or moon
            float gap = size * 0.5f + s.r * 2.8f;
            x = x >= bx && bx + gap < s.w * 0.95f || bx - gap < s.w * 0.28f ? bx + gap : bx - gap;
        }
        y -= sky * 0.25f * Math.max(0, Math.min(1, (x / s.w - 0.64f) / 0.10f)); // climbs over Voyager on the ground
        if (!s.dayTime && s.cover < 38) insignia(s.w * 0.45f, sky * 0.26f, sky * 0.34f);
        float dx = s.w * 0.115f, dy = sky * 0.56f, station = Math.min(sky * 0.70f, 84 * s.dp);
        if (hours % 3 < 0.25f) wormhole(dx + station * 1.15f, dy - station * 0.05f, station * 0.36f);
        station(dx, dy, station);
        if (storm) cube(s.w * 0.50f, sky * 0.66f, Math.min(sky * 0.42f, 50 * s.dp)); // resistance is futile
        if (date == 405) warp(x, y, size); // First Contact Day
        ship(watch, x, y, size);
        if (hours >= 16 && hours < 16.25f) for (int i = 0; i < 4; i++) s.lamp(s.w * 0.60f + i * 13 * s.dp, sky * 0.55f, 2.6f * s.dp, 0xFFFFF3D0); // there are four lights
    }

    private void ship(int kind, float x, float y, float size) {
        float u = size / 100, left = x - size / 2, top = y - 14 * u;
        int hull = s.nearColor();
        s.shape(at(kind == 0 ? DEFIANT : kind == 1 ? GALAXY : INTREPID, left, top, u, u), hull);
        float dot = Math.max(0.9f * s.dp, 1.5f * u);
        if (kind == 0) {
            for (int side = 0; side < 2; side++) {
                float ny = top + (side == 0 ? 4 : 24) * u;
                s.lamp(left + 47 * u, ny, dot, RED);
                s.lamp(left + 84 * u, ny + (side == 0 ? 2 : -2) * u, dot, BLUE);
            }
            return;
        }
        float ny = top + (kind == 1 ? 12.8f : 6.6f) * u;
        s.trace(at("M0 0 L30 0", left + 64 * u, ny, u, u), BLUE, Math.max(0.9f * s.dp, 1.4f * u));
        s.lamp(left + (kind == 1 ? 58 : 64.5f) * u, ny, dot, RED);
        s.lamp(left + (kind == 1 ? 35.5f : 35) * u, top + (kind == 1 ? 23.6f : 18.6f) * u, dot, BLUE);
        Path windows = new Path();
        for (int i = 0; i < 6; i++) {
            windows.moveTo(left + (12 + 7 * i) * u, top + 9.6f * u);
            windows.lineTo(left + (14 + 7 * i) * u, top + 9.6f * u);
        }
        if (s.r > 9 * s.dp) s.trace(windows, 0xFFFFE9BE, Math.max(0.6f * s.dp, 0.8f * u));
    }

    private void warp(float x, float y, float size) {
        for (int i = -1; i <= 1; i++) s.trace(at("M0 0 L1 0", x + size * 0.5f, y + i * size * 0.05f, s.w * (0.30f - 0.06f * Math.abs(i)), 1), i == 0 ? 0xFFEAF6FF : BLUE, 1.4f * s.dp);
    }

    private void station(float x, float y, float size) { // Deep Space Nine
        float u = size / 100;
        int hull = s.nearColor();
        for (int side = -1; side <= 1; side += 2) for (int up = -1; up <= 1; up += 2) {
            s.trace(at("M45 2 Q53 24 27 44", x, y, side * u, up * u), hull, Math.max(1.2f * s.dp, 5.4f * u));
            s.trace(at("M20 3 Q25 20 11 32", x, y, side * u, up * u), hull, Math.max(1 * s.dp, 4 * u));
        }
        Path ring = new Path();
        ring.addOval(new RectF(x - 50 * u, y - 7 * u, x + 50 * u, y + 7 * u), Path.Direction.CW);
        s.trace(ring, hull, Math.max(1.2f * s.dp, 4.4f * u));
        s.shape(at("M-12 -4 L-8 -13 L-3.4 -17 L-2.6 -27 L2.6 -27 L3.4 -17 L8 -13 L12 -4 L12 5 L7 12 L4 24 L-4 24 L-7 12 L-12 5 Z", x, y, u, u), hull);
        for (int side = -1; side <= 1; side += 2) for (int up = -1; up <= 1; up += 2) s.lamp(x + side * 27 * u, y + up * 44 * u, 0.9f * s.dp, FIRE);
        s.lamp(x, y - 8 * u, 1.1f * s.dp, LAMP);
        s.lamp(x, y + 14 * u, 0.9f * s.dp, LAMP);
    }

    private void wormhole(float x, float y, float size) {
        s.lamp(x, y, size * 0.30f, BLUE);
        for (int arm = 0; arm < 5; arm++) {
            Path p = new Path();
            for (int i = 0; i <= 14; i++) {
                double t = arm * Math.PI * 2 / 5 + i * 0.16, d = size * (0.22 + 0.78 * i / 14);
                float px = x + (float) (Math.cos(t) * d), py = y + (float) (Math.sin(t) * d * 0.72);
                if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
            }
            s.trace(p, arm % 2 == 0 ? BLUE : 0xFFB9A6FF, 1.2f * s.dp);
        }
    }

    private void cube(float x, float y, float size) {
        float u = size / 20;
        s.lamp(x, y, size * 0.20f, BORG);
        s.shape(at("M0 -11 L9.5 -5.5 L9.5 5.5 L0 11 L-9.5 5.5 L-9.5 -5.5 Z", x, y, u, u), 0xFF1E2A26);
        s.trace(at("M0 -11 L9.5 -5.5 L9.5 5.5 L0 11 L-9.5 5.5 L-9.5 -5.5 Z", x, y, u, u), 0xFF3C8F55, 0.9f * s.dp);
        s.trace(at("M-9.5 -5.5 L0 0 L9.5 -5.5 M0 0 L0 11 M-7 -1.4 L-3 0.9 L-3 5 M-8 3 L-5 4.8 M-2 7.4 L-2 4 M3 1.4 L7 -0.9 L7 2.4 M2.4 6.6 L5 5 L5 7 M-4 -5.6 L0 -3.4 L4 -5.8 M-1 -8 L2 -6.4", x, y, u, u), BORG, 0.8f * s.dp);
    }

    /** Stars in the shape of a combadge. */
    private void insignia(float x, float y, float size) {
        float u = size / 2;
        s.trace(at("M0 -1 Q-0.42 -0.1 -0.62 0.95 Q-0.1 0.2 0.62 0.72 Q0.42 -0.2 0 -1", x, y, u, u), 0x8095ADB9, 0.7f * s.dp);
        float[][] at = {{0, -1}, {-0.62f, 0.95f}, {-0.01f, 0.50f}, {0.62f, 0.72f}, {-0.36f, 0}, {0.37f, -0.13f}};
        for (float[] q : at) s.lamp(x + q[0] * u, y + q[1] * u, 0.8f * s.dp, 0xFFD3E6EC);
    }

    /** Voyager set down on her landing struts, unless she is on watch. */
    private void landing() {
        if ((int) (hours / 8) == 2) return;
        float size = Math.min(s.base * 0.62f, 80 * s.dp), u = size / 100, x = s.w * 0.80f, y = Math.min(ground(x + 42 * u), ground(x + 76 * u)) - 27 * u;
        s.trace(at("M44 22 L42 27 M52 22 L54 27 M66 21 L64 27 M74 20 L76 27", x, y, u, u), s.nearColor(), Math.max(0.9f * s.dp, 1.6f * u));
        s.shape(at(INTREPID, x, y, u, u), s.nearColor());
        s.lamp(x + 64.5f * u, y + 6.6f * u, Math.max(0.8f * s.dp, 1.3f * u), RED);
        s.lamp(x + 35 * u, y + 18.6f * u, Math.max(0.8f * s.dp, 1.3f * u), BLUE);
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
