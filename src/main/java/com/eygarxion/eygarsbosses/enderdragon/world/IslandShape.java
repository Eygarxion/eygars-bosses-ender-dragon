package com.eygarxion.eygarsbosses.enderdragon.world;

import java.util.ArrayList;
import java.util.List;

public final class IslandShape {
    private IslandShape() {}

    public static final byte AIR = 0,
            END_STONE = 1,
            OBSIDIAN = 2,
            CRYING = 3,
            BONE = 4,
            BRICKS = 5,
            AMETHYST = 6,
            AMETHYST_CLUSTER = 7,
            PURPUR = 8,
            POLISHED_BLACKSTONE = 9,
            END_ROD = 10,
            LODESTONE = 12,
            PURPUR_BLOCK = 13,
            BLACKSTONE = 14,
            BRICK_SLAB = 16,
            PURPUR_SLAB = 17;

    public static final int SPIKES = 16;
    public static final double SPIKE_RING = 95.0;
    public static final double R_ISLAND = 130.0;

    public static final double R_WRITE = 166.0;

    public static final int NEST_X = 0, NEST_Z = -36;
    public static final double NEST_R = 15.5;

    static final double[][] CLAWS = {
        {18, -21, 35, 13},
        {-21, -45, -60, 15},
        {11, -60, 100, 12},
        {-39, 9, 20, 16},
        {35, 31, -40, 14},
        {-12, 44, 70, 11}
    };

    static final double[][] TAIL = {{-11, -41}, {-23, -37}, {-33, -27}, {-39, -15}, {-41, -4}};

    static final double[][] BURNS = {
        {22, -8, 58, 14, 3.2},
        {-52, -30, -24, -58, 2.8},
        {-30, 34, -58, 22, 3.0},
        {26, 52, 50, 40, 2.4}
    };

    static final double[][] CRACKS = {
        {6, -24, 24, -10},
        {-14, -50, -30, -62},
        {44, -22, 60, -30},
        {-46, 26, -36, 40},
        {-27, 20, -16, 31},
        {36, -50, 47, -39},
        {58, 44, 70, 34},
        {-66, -8, -58, -24}
    };

    static final double[][] CRATERS = {{-98, 52, 6.5}, {74, -86, 7.5}};

    static double crater(double x, double z) {
        for (double[] c : CRATERS) {
            double dd = Math.hypot(x - c[0], z - c[1]);
            double R = c[2] * (0.85 + 0.3 * vnoise(x * 0.3, z * 0.3, 97));
            if (dd < R) return -1.9 * (1 - Math.pow(dd / R, 2));
            if (dd < R + 3) return 0.75 * Math.sin(Math.PI * (dd - R) / 3);
        }
        return 0;
    }

    static boolean inCrater(double x, double z, double k) {
        for (double[] c : CRATERS) if (Math.hypot(x - c[0], z - c[1]) < c[2] * k) return true;
        return false;
    }

    public static final int Y_MIN = 4, Y_MAX = 140;

    static double hash(int x, int z, int s) {
        long h = x * 374761393L + z * 668265263L + s * 1442695041L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    static double hash3(int x, int y, int z, int s) {
        return hash(x + y * 7919, z - y * 104729, s);
    }

    static double vnoise(double x, double z, int s) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double tx = x - x0, tz = z - z0;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = hash(x0, z0, s),
                b = hash(x0 + 1, z0, s),
                c = hash(x0, z0 + 1, s),
                d = hash(x0 + 1, z0 + 1, s);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    static double fbm(double x, double z, int s) {
        return (vnoise(x / 24, z / 24, s) * 0.6
                + vnoise(x / 9, z / 9, s + 1) * 0.3
                + vnoise(x / 4, z / 4, s + 2) * 0.1);
    }

    static double smooth(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }

    public static double edgeRadius(double x, double z) {
        double a = Math.atan2(z, x);
        double n =
                vnoise(Math.cos(a) * 3 + 50, Math.sin(a) * 3 + 50, 91) * 0.65
                        + vnoise(Math.cos(a) * 8 + 90, Math.sin(a) * 8 + 90, 92) * 0.35;
        double gully = smooth(0.66, 0.9, vnoise(Math.cos(a) * 17 + 20, Math.sin(a) * 17 - 30, 93));
        return R_ISLAND - 6 + 14 * n - 6.5 * gully;
    }

    public static final int DAIS_X = 0, DAIS_Z = 70;

    public static final int DAIS_Y = (int) Math.floor(surface0(DAIS_X + 0.5, DAIS_Z + 0.5));

    public static double surface(double x, double z) {
        if (Math.abs(x - 0.5 - DAIS_X) <= 4.5 && Math.abs(z - 0.5 - DAIS_Z) <= 4.5)
            return DAIS_Y + 0.5;
        return surface0(x, z);
    }

    static double surface0(double x, double z) {
        double r = Math.sqrt(x * x + z * z);
        double re = edgeRadius(x, z);
        double h = 63.0 + 1.6 * Math.pow(Math.min(r, 76) / 76.0, 2);

        double ang0 = Math.atan2(z, x);
        double ridge =
                0.35 + 1.25 * vnoise(Math.cos(ang0) * 2.6 + 31, Math.sin(ang0) * 2.6 - 12, 95);
        h += 5.5 * ridge * smooth(78 + 6 * ridge, 112, r);
        h += (fbm(x * 0.5 + 300, z * 0.5 - 200, 96) - 0.5) * 4.2 * smooth(84, 104, r);

        h -= 5.0 * smooth(re - 16, re - 5, r) + 3.0 * smooth(re - 3.5, re, r);
        double n = fbm(x, z, 11) - 0.5;
        h += n * (r < 70 ? 0.45 : 2.2);

        double keep = smooth(102, 110, r);
        if (keep > 0) {
            double sl = fbm(x * 0.045 + 40, z * 0.045 - 17, 23);
            h +=
                    keep
                            * (1.3 * smooth(0.60, 0.62, sl)
                                    + 1.0 * smooth(0.70, 0.715, sl)
                                    - 1.4 * smooth(0.36, 0.33, sl));
        }

        double dn = Math.hypot(x - NEST_X, z - NEST_Z);
        if (dn < NEST_R + 9) {
            double ne = nestEdge(x, z);
            if (dn < ne) h -= 1.4 * (1 - smooth(ne * 0.62, ne, dn));
            else if (dn < ne + 4.5) {
                double a = Math.atan2(z - NEST_Z, x - NEST_X);
                double bank =
                        0.25 + 0.6 * vnoise(Math.cos(a) * 3.1 + 11, Math.sin(a) * 3.1 - 5, 73);
                bank *= 0.35 + 0.65 * smooth(-0.2, 0.75, -Math.sin(a));
                h += bank * Math.sin(Math.PI * (dn - ne) / 4.5);
            }
        }
        h += crater(x, z);
        if (r > 80) h += terraces(x, z, r, re);

        return h;
    }

    static final double[][] SPIRE_POS = new double[SPIKES][];

    static {
        for (int i = 0; i < SPIKES; i++) SPIRE_POS[i] = spirePos(i);
    }

    /**
     * Steps and low cliffs on the outer ring. The ground under the spires and around the dais stays
     * as it always was: the dragon's crystals and the arrival point of older worlds depend on it.
     */
    static double terraces(double x, double z, double r, double re) {
        double open = smooth(80, 92, r) * smooth(re - 2, re - 12, r);
        if (z > 40) open *= smooth(16, 26, Math.hypot(x - DAIS_X, (z - DAIS_Z) * 0.8));
        if (open <= 0) return 0;
        for (double[] c : SPIRE_POS) open *= smooth(9, 18, Math.hypot(x - c[0], z - c[1]));
        double n = fbm(x * 0.62 + 90, z * 0.62 - 40, 131);
        double up =
                2.4 * smooth(0.50, 0.53, n)
                        + 2.6 * smooth(0.60, 0.625, n)
                        + 3.0 * smooth(0.69, 0.71, n);
        return open * (up - 2.0 * smooth(0.36, 0.33, n));
    }

    static double nestEdge(double x, double z) {
        double a = Math.atan2(z - NEST_Z, x - NEST_X);
        return NEST_R + 4.4 * (vnoise(Math.cos(a) * 2.3 + 7, Math.sin(a) * 2.3 + 3, 71) - 0.5);
    }

    static double segDist(
            double x, double z, double x0, double z0, double x1, double z1, double[] tOut) {
        double vx = x1 - x0, vz = z1 - z0, l2 = vx * vx + vz * vz;
        double t = Math.max(0, Math.min(1, ((x - x0) * vx + (z - z0) * vz) / l2));
        if (tOut != null) tOut[0] = t;
        return Math.hypot(x0 + vx * t - x, z0 + vz * t - z);
    }

    static double clawDepth(double x, double z) {
        double best = 0;
        double[] tt = new double[1];
        for (double[] c : CLAWS) {
            if (Math.abs(x - c[0]) > c[3] || Math.abs(z - c[1]) > c[3]) continue;
            double a = Math.toRadians(c[2]), dx = Math.cos(a), dz = Math.sin(a);
            for (int k = -1; k <= 1; k++) {
                double ox = c[0] - dz * k * 2.4 + dx * k * k * -1.2,
                        oz = c[1] + dx * k * 2.4 + dz * k * k * -1.2;
                double L = c[3] * (k == 0 ? 0.5 : 0.42);
                double d = segDist(x, z, ox - dx * L, oz - dz * L, ox + dx * L, oz + dz * L, tt);
                double w = 1.25 * (0.35 + 0.65 * Math.sin(Math.PI * Math.min(1, tt[0] * 1.15)));

                if (d < w)
                    best =
                            Math.max(
                                    best,
                                    1.7 * (1 - d / w) * (0.4 + 0.6 * Math.sin(Math.PI * tt[0]))
                                            + 0.45);
            }
        }
        return best;
    }

    static double tailDepth(double x, double z) {
        if (x > -6 || x < -46 || z < -46 || z > 2) return 0;
        double best = 0;
        double[] tt = new double[1];
        for (int i = 0; i + 1 < TAIL.length; i++) {
            double d = segDist(x, z, TAIL[i][0], TAIL[i][1], TAIL[i + 1][0], TAIL[i + 1][1], tt);
            double u = (i + tt[0]) / (TAIL.length - 1);
            double w = 3.0 * (1 - 0.55 * u);
            if (d < w) best = Math.max(best, 1.4 * (1 - u * 0.8) * (1 - Math.pow(d / w, 2)));
        }
        return best;
    }

    static double scars(double x, double z) {
        if (x * x + z * z > 80 * 80) return 0;
        return Math.max(clawDepth(x, z), tailDepth(x, z));
    }

    static double burn(double x, double z) {
        double best = 0;
        for (double[] b : BURNS) {
            double d =
                    segDist(x, z, b[0], b[1], b[2], b[3], null)
                            + (fbm(x * 0.35, z * 0.35, 77) - 0.5) * 3.0;
            if (d < b[4]) best = Math.max(best, 1 - d / b[4]);
        }
        return best;
    }

    /** Distance to the next glowing crack in the arena floor. */
    static double fissure(int x, int z) {
        double best = 9;
        for (double[] c : CRACKS) {
            if (x < Math.min(c[0], c[2]) - 5
                    || x > Math.max(c[0], c[2]) + 5
                    || z < Math.min(c[1], c[3]) - 5
                    || z > Math.max(c[1], c[3]) + 5) continue;
            double wob = (vnoise(x * 0.45, z * 0.45, 79) - 0.5) * 4.0;
            best =
                    Math.min(
                            best,
                            segDist(x + 0.5 + wob, z + 0.5 - wob, c[0], c[1], c[2], c[3], null));
        }
        return best;
    }

    public static double bottom(double x, double z) {
        double r = Math.sqrt(x * x + z * z);
        double re = edgeRadius(x, z);
        if (r >= re) return Double.MAX_VALUE;
        double k = 1 - r / re;
        double depth =
                3.5
                        + 9 * smooth(0, 0.07, k)
                        + 58 * Math.pow(k, 1.3)
                        + (fbm(x * 1.3, z * 1.3, 21) - 0.5) * 16 * Math.sqrt(k)
                        + 11 * Math.pow(Math.max(0, vnoise(x * 0.13, z * 0.13, 25) - 0.45), 1.0);
        return surface(x, z) - depth;
    }

    static final class Tube {
        final double[][] pts;
        final byte mat, alt;
        final double altChance;
        final double minX, maxX, minY, maxY, minZ, maxZ;

        Tube(double[][] pts, byte mat, byte alt, double altChance) {
            this.pts = pts;
            this.mat = mat;
            this.alt = alt;
            this.altChance = altChance;
            double a = 1e9, b = -1e9, c = 1e9, dd = -1e9, e = 1e9, f = -1e9;
            for (double[] p : pts) {
                a = Math.min(a, p[0] - p[3]);
                b = Math.max(b, p[0] + p[3]);
                c = Math.min(c, p[1] - p[3]);
                dd = Math.max(dd, p[1] + p[3]);
                e = Math.min(e, p[2] - p[3]);
                f = Math.max(f, p[2] + p[3]);
            }
            minX = a;
            maxX = b;
            minY = c;
            maxY = dd;
            minZ = e;
            maxZ = f;
        }

        boolean inside(double x, double y, double z) {
            if (x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ) return false;
            for (int i = 0; i + 1 < pts.length; i++) {
                double[] a = pts[i], b = pts[i + 1];
                double vx = b[0] - a[0], vy = b[1] - a[1], vz = b[2] - a[2];
                double l2 = vx * vx + vy * vy + vz * vz;
                double t =
                        l2 < 1e-9
                                ? 0
                                : Math.max(
                                        0,
                                        Math.min(
                                                1,
                                                ((x - a[0]) * vx
                                                                + (y - a[1]) * vy
                                                                + (z - a[2]) * vz)
                                                        / l2));
                double px = a[0] + vx * t - x, py = a[1] + vy * t - y, pz = a[2] + vz * t - z;
                double rad = a[3] + (b[3] - a[3]) * t;
                if (px * px + py * py + pz * pz <= rad * rad) return true;
            }
            return false;
        }
    }

    static final List<Tube> DECOR = new ArrayList<>();

    // Tubes that can touch the chunk being generated. block() is called for every block of a
    // chunk, so checking only these instead of all of them saves most of the work. Worldgen
    // runs on several threads, hence the ThreadLocal.
    private static final ThreadLocal<List<Tube>> NEAR = new ThreadLocal<>();

    private static final ThreadLocal<int[]> NEAR_SPIRES = new ThreadLocal<>();

    public static void nearChunk(int x0, int z0) {
        List<Tube> near = new ArrayList<>();
        for (Tube t : DECOR)
            if (t.maxX >= x0 && t.minX <= x0 + 16 && t.maxZ >= z0 && t.minZ <= z0 + 16) near.add(t);
        NEAR.set(near);
        NEAR_SPIRES.set(
                java.util.stream.IntStream.range(0, SPIKES)
                        .filter(
                                i ->
                                        Math.abs(x0 + 8 - SPIRE_C[i][0]) <= SPIRE_REACH + 8
                                                && Math.abs(z0 + 8 - SPIRE_C[i][1])
                                                        <= SPIRE_REACH + 8)
                        .toArray());
        IslandDecor.nearChunk(x0, z0);
    }

    public static void clearNear() {
        NEAR.remove();
        NEAR_SPIRES.remove();
        IslandDecor.clearNear();
    }

    static final List<double[]> ALTARS = new ArrayList<>();

    static double[] onRing(double r, double angDeg) {
        double a = Math.toRadians(angDeg);
        return new double[] {Math.cos(a) * r, Math.sin(a) * r};
    }

    static {
        for (int k = 0; k < 5; k++) {
            if (k == 1 || k == 2) continue;
            double ang = 11.25 + k * 72 + 22.5 + (hash(k, 9, 207) - 0.5) * 20;
            double[] c = onRing(106, ang);
            double tx = -Math.sin(Math.toRadians(ang)), tz = Math.cos(Math.toRadians(ang));
            double nx = Math.cos(Math.toRadians(ang)), nz = Math.sin(Math.toRadians(ang));
            for (int rib = 0; rib < 3; rib++) {
                double off = (rib - 1) * 5.0;
                double span = 9.5 - Math.abs(rib - 1) * 1.5, apex = 21 - Math.abs(rib - 1) * 4;
                List<double[]> p = new ArrayList<>();
                for (int i = 0; i <= 24; i++) {
                    double u = i / 24.0;
                    double lat = (u * 2 - 1) * span;
                    double hgt = apex * Math.pow(Math.sin(Math.PI * u), 0.75);
                    double lean = 2.5 * Math.sin(Math.PI * u);
                    double x = c[0] + tx * lat + nx * (off - lean),
                            z = c[1] + tz * lat + nz * (off - lean);
                    double gy = surface(c[0], c[1]);
                    double rad = 1.9 - 0.8 * Math.sin(Math.PI * u);
                    p.add(new double[] {x, gy - 1 + hgt, z, rad});
                }
                DECOR.add(new Tube(p.toArray(new double[0][]), BONE, BONE, 0));
            }

            double gy = surface(c[0], c[1]);
            List<double[]> sp = new ArrayList<>();
            for (int i = 0; i <= 8; i++) {
                double u = (i / 8.0) * 2 - 1;
                sp.add(
                        new double[] {
                            c[0] + nx * (u * 7 - 2.5),
                            gy + 20.5 - 4 * u * u,
                            c[1] + nz * (u * 7 - 2.5),
                            1.4
                        });
            }
            DECOR.add(new Tube(sp.toArray(new double[0][]), BONE, BONE, 0));
        }

        for (int k = 0; k < 30; k++) {
            if (hash(k, 8, 205) < 0.36) continue;
            double ang = k * 12 + hash(k, 3, 5) * 11;
            double r = 110 + hash(k, 4, 5) * 14;
            {
                double[] c0 = onRing(r, ang);
                r = Math.min(r, edgeRadius(c0[0], c0[1]) - 5);
            }
            double[] c = onRing(r, ang);
            double gy = surface(c[0], c[1]);
            double hgt = 6 + hash(k, 5, 5) * 13, rad = 2.2 + hash(k, 6, 5) * 2.2;
            double ox = Math.cos(Math.toRadians(ang)) * hgt * 0.35,
                    oz = Math.sin(Math.toRadians(ang)) * hgt * 0.35;
            DECOR.add(
                    new Tube(
                            new double[][] {
                                {c[0], gy - 2, c[1], rad},
                                {c[0] + ox * 0.6, gy + hgt * 0.6, c[1] + oz * 0.6, rad * 0.55},
                                {c[0] + ox, gy + hgt, c[1] + oz, 0.4}
                            },
                            OBSIDIAN,
                            AMETHYST,
                            0.35));

            double by = bottom(c[0] * 0.93, c[1] * 0.93);
            if (by < 1e8) {
                double len = 8 + hash(k, 7, 5) * 16;
                DECOR.add(
                        new Tube(
                                new double[][] {
                                    {c[0] * 0.93, by + 3, c[1] * 0.93, rad * 0.9},
                                    {c[0] * 0.93, by - len * 0.55, c[1] * 0.93, rad * 0.5},
                                    {c[0] * 0.93, by - len, c[1] * 0.93, 0.35}
                                },
                                OBSIDIAN,
                                AMETHYST,
                                0.45));
            }
        }

        for (int k = 0; k < 14; k++) {
            double ang = hash(k, 1, 211) * 360, r = 60 + hash(k, 2, 211) * 16;

            double[] c = onRing(r, ang);
            if (c[1] > 8 && Math.abs(c[0]) < 12) continue;
            if (Math.hypot(c[0] - NEST_X, c[1] - NEST_Z) < NEST_R + 9) continue;
            double gy = surface(c[0], c[1]);
            double size = 0.9 + Math.pow(hash(k, 3, 211), 2.2) * 3.4;
            if (hash(k, 4, 211) < 0.38) {
                double la = hash(k, 5, 211) * Math.PI * 2,
                        len = 3 + size * 2.2,
                        tilt = 0.35 + hash(k, 6, 211) * 0.5;
                DECOR.add(
                        new Tube(
                                new double[][] {
                                    {c[0], gy - 1, c[1], 0.7 + size * 0.38},
                                    {
                                        c[0] + Math.cos(la) * len * tilt,
                                        gy + len * (1 - tilt * 0.6),
                                        c[1] + Math.sin(la) * len * tilt,
                                        0.35
                                    }
                                },
                                OBSIDIAN,
                                CRYING,
                                0.1));
            } else {
                double la = hash(k, 5, 211) * Math.PI * 2;
                DECOR.add(
                        new Tube(
                                new double[][] {
                                    {c[0], gy - size * 0.35, c[1], size},
                                    {
                                        c[0] + Math.cos(la) * size * 1.1,
                                        gy - size * 0.2,
                                        c[1] + Math.sin(la) * size * 1.1,
                                        size * 0.62
                                    }
                                },
                                END_STONE,
                                BLACKSTONE,
                                0.12));
            }
        }

        for (int k = 0; k < 6; k++) {
            double ang = k * 60 + 33.75;
            double[] c = onRing(84, ang);
            ALTARS.add(new double[] {Math.round(c[0]), Math.round(c[1]), ang});
        }
    }

    public static byte anySpire(int x, int y, int z) {
        int[] near = NEAR_SPIRES.get();
        for (int k = 0; k < (near != null ? near.length : SPIKES); k++) {
            int i = near != null ? near[k] : k;
            int[] c = SPIRE_C[i];
            if (Math.abs(x - c[0]) > SPIRE_REACH || Math.abs(z - c[1]) > SPIRE_REACH) continue;
            byte b = spireBlock(c[0], c[1], SPIRE_H[i], SPIRE_G[i], x, y, z);
            if (b != AIR) return b;
        }
        return AIR;
    }

    static final int[][] SPIRE_C = new int[SPIKES][];
    static final int[] SPIRE_H = new int[SPIKES];
    static final double[] SPIRE_G = new double[SPIKES];

    static double[] spirePos(int i) {
        return onRing(
                SPIKE_RING + (hash(i, 1, 201) - 0.5) * 13.0,
                i * 360.0 / SPIKES + (hash(i, 2, 201) - 0.5) * 9.0);
    }

    public static double spireGround(int i) {
        double[] c = spirePos(i);
        return surface(c[0], c[1]);
    }

    public static int[] spireCenter(int i) {
        double[] c = spirePos(i);
        return new int[] {(int) Math.round(c[0]), (int) Math.round(c[1])};
    }

    public static int spireHeight(int i) {
        int[] pattern = {34, 44, 38, 50, 36, 46, 40, 52};
        return (int) Math.round(spireGround(i))
                + pattern[i % 8]
                + (i / 8) * 3
                + (int) Math.round((hash(i, 3, 201) - 0.5) * 10);
    }

    public static boolean spireGuarded(int i) {
        return false;
    }

    /** How far a spire reaches sideways from its centre, roots and thorns included. */
    public static final int SPIRE_REACH = 15;

    /** Height of the claws around the crystal above the top of the spire. */
    private static final double CROWN = 5.5;

    public static byte spireBlock(int cx, int cz, int height, double ground, int x, int y, int z) {
        double t = (y - ground) / (height - ground);
        if (t < -0.25 || y > height + CROWN) return AIR;
        double len = Math.hypot(cx, cz);
        double inx = -cx / len, inz = -cz / len;
        double up = Math.min(1, Math.max(0, t));
        double bend = 3.0 * Math.pow(up, 2.0);
        double ccx = cx + inx * bend, ccz = cz + inz * bend;
        double dx = x + 0.5 - (ccx + 0.5), dz = z + 0.5 - (ccz + 0.5);
        double d = Math.hypot(dx, dz);
        if (y >= height - 3) {
            byte c = crown(cx, cz, height, dx, y, dz);
            if (c != AIR) return c;
        }
        if (t > 1.0) return AIR;

        double ang = Math.atan2(dz, dx);
        double rad = 2.4 + 2.9 * Math.pow(1 - up, 1.1) + 2.6 * Math.pow(1 - up, 7);
        rad *=
                1
                        + 0.08 * Math.sin(ang * 5 + y * 0.15)
                        + 0.10 * (vnoise(ang * 2 + 20, y * 0.21, cx) - 0.5);
        // Roots that grip the ground.
        if (t < 0.2) {
            double lobe = Math.max(0, Math.cos(ang * 5 + cx * 0.7));
            rad += 5.2 * Math.pow(1 - Math.max(0, t) / 0.2, 2.2) * lobe * lobe * lobe;
        }
        if (d <= rad) {
            double helix = (ang - up * Math.PI * 5) % (Math.PI * 2 / 3);
            if (helix < 0) helix += Math.PI * 2 / 3;
            if (d > rad - 1.5 && helix < 0.24) return CRYING;
            return hash3(x, y, z, 77) < 0.015 ? CRYING : OBSIDIAN;
        }

        for (int k = 0; k < 3; k++) {
            double ta = k * 2.094 + cx * 0.1;
            double t0 = 0.42 + 0.13 * k;
            double ay = ground + (height - ground) * t0;
            if (d > 12 || y < ay - 3 || y > ay + 9) continue;
            for (int s = 0; s <= 14; s++) {
                double u = s / 14.0;
                double rr = 3.4 + u * 5.4;
                double px = ccx + Math.cos(ta) * rr,
                        pz = ccz + Math.sin(ta) * rr,
                        py = ay + u * u * 7.0;
                double tr = 1.6 * (1 - u) + 0.65;
                if (Math.pow(x + 0.5 - (px + 0.5), 2)
                                + Math.pow(y - py, 2)
                                + Math.pow(z + 0.5 - (pz + 0.5), 2)
                        <= tr * tr) return u > 0.85 ? CRYING : OBSIDIAN;
            }
        }
        return AIR;
    }

    /** Four claws that close around the crystal without covering it. */
    private static byte crown(int cx, int cz, int height, double dx, int y, double dz) {
        for (int k = 0; k < 4; k++) {
            // turned so that a gap faces the arena
            double a = Math.atan2(-cz, -cx) + Math.PI / 4 + k * Math.PI / 2;
            for (int s = 0; s <= 16; s++) {
                double u = s / 16.0;
                double rr = 2.4 + 2.3 * Math.sin(Math.PI * Math.min(1, u * 0.86 + 0.08));
                double px = Math.cos(a) * rr, pz = Math.sin(a) * rr;
                double py = height - 2.5 + u * (CROWN + 2.2), tr = 0.65 * Math.pow(1 - u, 2) + 0.7;
                double ex = dx - px, ez = dz - pz, ey = y - py;
                if (ex * ex + ey * ey + ez * ez <= tr * tr) return u > 0.8 ? CRYING : OBSIDIAN;
            }
        }
        return AIR;
    }

    public static int[] spireTop(int cx, int cz) {
        double len = Math.hypot(cx, cz);
        return new int[] {
            (int) Math.round(cx - cx / len * 3.0), (int) Math.round(cz - cz / len * 3.0)
        };
    }

    public static byte block(int x, int y, int z) {
        return block(x, y, z, surface(x + 0.5, z + 0.5), bottom(x + 0.5, z + 0.5));
    }

    public static byte block(int x, int y, int z, double top, double bot) {
        double r = Math.sqrt((double) x * x + (double) z * z);
        int ty = (int) Math.floor(top);
        byte b = AIR;
        if (bot < 1e8 && y >= bot && y <= ty) {
            b = END_STONE;
            if (y < ty - 2) {
                // Dark layers in the cliffs, thicker towards the bottom of the island.
                double layer =
                        y + 3.2 * vnoise(x * 0.07, z * 0.07, 27) + vnoise(x * 0.3, z * 0.3, 28);
                int m = Math.floorMod((int) Math.floor(layer), 11);
                if (m == 0) b = BLACKSTONE;
                else if (y < bot + 3 && fbm(x * 1.3, z * 1.3, 35) > 0.74) b = AMETHYST;
                else if (y < bot + 2 && fbm(x * 1.1, z * 1.1, 29) > 0.68) b = OBSIDIAN;
            }

            if (y == ty && r < 70 && r > 9 && fbm(x * 1.7, z * 1.7, 31) > 0.72)
                b = hash(x, z, 9) < 0.3 ? CRYING : OBSIDIAN;

            if (y == ty
                    && r > 75
                    && r < 78.2
                    && fbm(x * 0.09, z * 0.09, 33) > 0.6
                    && hash(x, z, 34) < 0.7) b = BRICKS;
            if (y == ty && inCrater(x + 0.5, z + 0.5, 0.75) && hash(x, z, 98) < 0.4)
                b = hash(x, z, 99) < 0.25 ? OBSIDIAN : BLACKSTONE;
            if (y == ty && r < 80) {
                double sc = scars(x + 0.5, z + 0.5);
                double bu = burn(x + 0.5, z + 0.5);
                if (sc > 0.9 && clawDepth(x + 0.5, z + 0.5) > 0)
                    b = hash(x, z, 91) < 0.22 ? OBSIDIAN : BLACKSTONE;
                else if (bu > 0 && hash(x, z, 92) < 0.25 + bu * 1.2)
                    b = bu > 0.55 && hash(x, z, 93) < 0.3 ? OBSIDIAN : BLACKSTONE;
                if (r > 16) {
                    double k = fissure(x, z);
                    if (k < 0.62) b = CRYING;
                    else if (k < 1.7 && hash(x, z, 94) < 0.75) b = BLACKSTONE;
                }
            }
        }

        double dn = Math.hypot(x + 0.5 - NEST_X, z + 0.5 - NEST_Z);
        if (dn < NEST_R + 8) {
            double ne = nestEdge(x + 0.5, z + 0.5);
            if (b == END_STONE && y == ty) {
                double h = hash(x, z, 41);
                if (dn < ne) {
                    if (fbm(x * 0.22, z * 0.22, 45) > 0.56) b = h < 0.25 ? OBSIDIAN : BLACKSTONE;
                    else if (h < 0.05) b = BONE;
                    else if (h < 0.075) b = AMETHYST;
                } else if (dn < ne + 4.5 && h < 0.16) b = h < 0.07 ? OBSIDIAN : BLACKSTONE;
            }
            if (b == AIR && y == ty + 1 && dn < ne - 1 && dn > ne * 0.55 && hash(x, z, 43) < 0.03)
                b = AMETHYST_CLUSTER;
            if (b == AIR && y == ty + 1 && dn < ne + 3 && dn > ne - 2 && hash(x, z, 47) < 0.045)
                b = BONE;
        }

        if (y == ty && b != AIR) {
            double wear = fbm(x * 0.16 + 9, z * 0.16 - 4, 61);
            double redge = 13.5 + (vnoise(x * 0.4, z * 0.4, 62) - 0.5) * 5;
            if (r > 14 && r < 21 && wear > 0.42) {
                // Eight worn rays and a ring around the portal.
                double a = Math.atan2(z + 0.5, x + 0.5) / (Math.PI / 4);
                double off = Math.abs(a - Math.rint(a)) * r * Math.PI / 4;
                if (off < 0.9 && r < 19) b = hash(x, z, 69) < 0.3 ? CRYING : OBSIDIAN;
                else if (r > 18.6 && r < 20.2 && hash(x, z, 70) < 0.8) b = PURPUR_BLOCK;
            }
            if (r > 4.5 && r < redge) {
                if (wear > 0.47)
                    b =
                            (r > 9.0 && r < 10.4 && hash(x, z, 63) < 0.7)
                                    ? (hash(x, z, 64) < 0.25 ? CRYING : OBSIDIAN)
                                    : (hash(x, z, 65) < 0.18 ? END_STONE : BRICKS);
            } else if (z > 16 && z < DAIS_Z - 5) {
                double px = 3.2 * Math.sin(z * 0.085) + 1.5 * Math.sin(z * 0.23 + 1.0);
                if (Math.abs(x - px) < 2.2 && wear > 0.5 && hash(x, z, 66) < 0.7) b = BRICKS;
            }
            int ddx = Math.abs(x - DAIS_X), ddz = Math.abs(z - DAIS_Z);
            if (ddx <= 2 && ddz <= 2) b = OBSIDIAN;
            else if (ddx <= 4 && ddz <= 4 && hash(x, z, 67) < 0.5)
                b = hash(x, z, 68) < 0.5 ? OBSIDIAN : BLACKSTONE;
        }
        {
            int ddx = x - DAIS_X, ddz = z - DAIS_Z;
            if (ddx == 0 && ddz == 0 && y == DAIS_Y - 1) b = LODESTONE;

            if (ddz == -4 && ddx == -4 && (y == DAIS_Y + 1 || y == DAIS_Y + 2)) b = OBSIDIAN;
            if (ddz == -4 && ddx == 4 && y == DAIS_Y + 1) b = OBSIDIAN;
        }

        if (b == AIR && r > 132) b = islet(x, y, z);

        if (b == AIR || y > ty) {
            List<Tube> tubes = NEAR.get();
            for (Tube t : tubes != null ? tubes : DECOR) {
                if (t.inside(x + 0.5, y + 0.5, z + 0.5)) {
                    b = t.altChance > 0 && hash3(x, y, z, 51) < t.altChance ? t.alt : t.mat;
                    break;
                }
            }
            if (b == AIR && y <= ty + 30) b = IslandDecor.block(x, y, z, ty);
        }
        return b;
    }

    static final double[][] ISLETS = new double[15][];

    static {
        for (int k = 0; k < ISLETS.length; k++) {
            double a = Math.toRadians(k * 24 + 9 + (hash(k, 3, 71) - 0.5) * 16);
            double rr = 147 + hash(k, 5, 72) * 6;
            ISLETS[k] =
                    new double[] {
                        Math.cos(a) * rr,
                        52 + hash(k, 7, 73) * 34,
                        Math.sin(a) * rr,
                        2.4 + Math.pow(hash(k, 9, 74), 1.6) * 7.0
                    };
        }
    }

    static byte islet(int x, int y, int z) {
        for (int k = 0; k < ISLETS.length; k++) {
            double[] c = ISLETS[k];
            double dx = x + 0.5 - c[0], dz = z + 0.5 - c[2], rad = c[3];
            double d2 = dx * dx + dz * dz;
            if (d2 > (rad + 1) * (rad + 1)) continue;
            double d = Math.sqrt(d2) / (rad * (0.85 + 0.3 * vnoise(x * 0.4, z * 0.4, 75 + k)));
            if (d < 1) {
                double top = c[1] + (1 - d) * 1.2, bot = c[1] - (1 - d * d) * rad * 1.9 - 1;
                if (y <= top && y >= bot) return END_STONE;

                double sh = (top + 1 + rad * 1.1 * (1 - d * 3.2));
                if (d < 0.3 && y > top && y <= sh)
                    return (k % 2 == 0) ? (hash3(x, y, z, 77) < 0.3 ? CRYING : OBSIDIAN) : AMETHYST;
            }
        }
        return AIR;
    }

    static {
        IslandDecor.build();
    }

    static final int[] ALTAR_Y = new int[6];

    static {
        for (int k = 0; k < ALTARS.size(); k++)
            ALTAR_Y[k] = (int) Math.floor(surface(ALTARS.get(k)[0] + 0.5, ALTARS.get(k)[1] + 0.5));
    }

    static byte altar(int x, int y, int z) {
        for (int k = 0; k < ALTARS.size(); k++) {
            double[] a = ALTARS.get(k);
            int ax = (int) a[0], az = (int) a[1];
            int dx = x - ax, dz = z - az;
            if (Math.abs(dx) > 5 || Math.abs(dz) > 5) continue;
            int gy = ALTAR_Y[k];
            double brk = hash3(x, y, z, 61);
            if (y == gy + 1 && Math.abs(dx) <= 4 && Math.abs(dz) <= 4 && brk > 0.25)
                return Math.abs(dx) == 4 || Math.abs(dz) == 4 ? BRICKS : POLISHED_BLACKSTONE;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y >= gy + 2 && y <= gy + 3)
                return OBSIDIAN;
            if (dx == 0 && dz == 0 && y == gy + 4) return CRYING;
            if (dx == 0 && dz == 0 && y == gy + 5) return END_ROD;

            if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                int hcol = 2 + (int) (hash(ax + dx, az + dz, 63) * 5);
                if (y > gy + 1 && y <= gy + 1 + hcol) return PURPUR;
            }
        }
        return AIR;
    }

    static {
        for (int i = 0; i < SPIKES; i++) {
            SPIRE_C[i] = spireCenter(i);
            SPIRE_G[i] = spireGround(i);
            SPIRE_H[i] = spireHeight(i);
        }
    }
}
