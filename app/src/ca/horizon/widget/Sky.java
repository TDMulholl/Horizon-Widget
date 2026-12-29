package ca.horizon.widget;

/** Where the sun and moon are, for one place and time. Angles are degrees, times are ms since 1970. */
final class Sky {
    static final int SUN = 0, MOON = 1;
    private static final long STEP = 10 * 60000L, REACH = 26 * 3600000L;

    /** One body's trip across the sky: when it rose, when it sets and how high it gets. */
    static final class Pass {
        long rise, set;
        double peak;
        /** 0 at rising, 1 at setting. */
        double progress(long t) {
            return Math.max(0, Math.min(1, (t - rise) / (double) (set - rise)));
        }
    }

    private static double sin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double cos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double atan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double asin(double v) { return Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, v)))); }

    /** {altitude, azimuth}. Altitude is what an observer sees: parallax and refraction are included. */
    static double[] at(int body, long t, double lat, double lon) {
        double d = t / 86400000.0 + 2440587.5 - 2451545.0; // days since J2000
        double[] ecl = body == SUN ? sunEcliptic(d) : moonEcliptic(d);
        double eps = 23.4393 - 3.563e-7 * d, l = ecl[0], b = ecl[1];
        double ra = atan2(sin(l) * cos(eps) - Math.tan(Math.toRadians(b)) * sin(eps), cos(l));
        double dec = asin(sin(b) * cos(eps) + cos(b) * sin(eps) * sin(l));
        double hour = 280.46062 + 360.98564737 * d + lon - ra;
        double alt = asin(sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(hour));
        double az = atan2(-sin(hour) * cos(dec), sin(dec) * cos(lat) - cos(dec) * cos(hour) * sin(lat));
        if (body == MOON) alt -= asin(6378.14 / ecl[2]) * cos(alt);
        if (alt > -1.5) alt += 1.02 / Math.tan(Math.toRadians(alt + 10.3 / (alt + 5.11))) / 60;
        return new double[] {alt, (az + 360) % 360};
    }

    /** {longitude, latitude} */
    static double[] sunEcliptic(double d) {
        double g = 357.529 + 0.98560028 * d;
        return new double[] {280.459 + 0.98564736 * d + 1.915 * sin(g) + 0.020 * sin(2 * g), 0};
    }

    /** {longitude, latitude, distance in km}: the largest terms of the lunar theory. */
    static double[] moonEcliptic(double d) {
        double L = 218.3164 + 13.17639648 * d, D = 297.8502 + 12.19074912 * d, M = 357.5291 + 0.98560028 * d;
        double A = 134.9634 + 13.06499295 * d, F = 93.2721 + 13.22935024 * d;
        double lon = L + 6.289 * sin(A) + 1.274 * sin(2 * D - A) + 0.658 * sin(2 * D) + 0.214 * sin(2 * A)
                - 0.185 * sin(M) - 0.114 * sin(2 * F) + 0.059 * sin(2 * D - 2 * A) + 0.057 * sin(2 * D - M - A)
                + 0.053 * sin(2 * D + A) + 0.046 * sin(2 * D - M) - 0.041 * sin(M - A) - 0.035 * sin(D) - 0.030 * sin(M + A);
        double lat = 5.128 * sin(F) + 0.281 * sin(A + F) + 0.278 * sin(A - F) + 0.173 * sin(2 * D - F)
                + 0.055 * sin(2 * D - A + F) + 0.046 * sin(2 * D - A - F) + 0.033 * sin(2 * D + F);
        double km = 385001 - 20905 * cos(A) - 3699 * cos(2 * D - A) - 2956 * cos(2 * D) - 570 * cos(2 * A);
        return new double[] {lon, lat, km};
    }

    /** Rising and setting are when the upper edge touches the horizon. */
    static double height(int body, long t, double lat, double lon) { return at(body, t, lat, lon)[0] + 0.267; }

    /** The one the view is about: the sun or else the moon while it is up, and with both down the one that rises first. */
    static int shown(long t, double lat, double lon) {
        if (isUp(SUN, t, lat, lon)) return SUN;
        if (isUp(MOON, t, lat, lon)) return MOON;
        Pass sun = pass(SUN, t, lat, lon), moon = pass(MOON, t, lat, lon);
        return sun != null && (moon == null || sun.rise < moon.rise) ? SUN : MOON;
    }

    static boolean isUp(int body, long t, double lat, double lon) { return height(body, t, lat, lon) > 0; }

    /** The pass that is under way at t, or the next one if the body is down. Null if none is near (polar regions). */
    static Pass pass(int body, long t, double lat, double lon) {
        boolean up = isUp(body, t, lat, lon);
        Pass p = new Pass();
        p.rise = cross(body, t, up ? -STEP : STEP, lat, lon);
        if (p.rise == 0) return null;
        p.set = cross(body, up ? t : p.rise + STEP, STEP, lat, lon);
        if (p.set == 0) return null;
        for (int i = 0; i <= 100; i++) p.peak = Math.max(p.peak, at(body, p.rise + (p.set - p.rise) * i / 100, lat, lon)[0]);
        return p;
    }

    private static long cross(int body, long from, long step, double lat, double lon) {
        boolean start = isUp(body, from, lat, lon);
        for (long t = from; Math.abs(t - from) < REACH; t += step) {
            if (isUp(body, t + step, lat, lon) == start) continue;
            long same = t, other = t + step;
            while (Math.abs(other - same) > 1000) {
                long mid = (same + other) / 2;
                if (isUp(body, mid, lat, lon) == start) same = mid; else other = mid;
            }
            return other;
        }
        return 0;
    }

    /** {lit fraction 0..1, direction of the lit edge in degrees clockwise from straight up as the observer sees it}. */
    static double[] moonLight(long t, double lat, double lon) {
        double d = t / 86400000.0 + 2440587.5 - 2451545.0;
        double[] s = sunEcliptic(d), m = moonEcliptic(d);
        double lit = (1 - cos(m[1]) * cos(m[0] - s[0])) / 2;
        double[] sun = at(SUN, t, lat, lon), moon = at(MOON, t, lat, lon);
        double da = sun[1] - moon[1];
        double tilt = atan2(cos(sun[0]) * sin(da), sin(sun[0]) * cos(moon[0]) - cos(sun[0]) * sin(moon[0]) * cos(da));
        return new double[] {lit, tilt};
    }
}
