package com.eygarxion.eygarsbosses.enderdragon.world;

import static com.eygarxion.eygarsbosses.enderdragon.world.IslandShape.*;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands on the island besides the terrain: rock outcrops and crystals on the outer ring, the
 * bones of an older dragon, the ruined gate behind the arrival dais with its avenue of columns, the
 * remains of the arena wall and the tusks around the nest. The floor of the arena stays open.
 */
final class IslandDecor {
    private IslandDecor() {}

    // ------------------------------------------------------------------ rocks

    /** A boulder or crag: an ellipsoid that leans and is eaten by noise, with dark layers. */
    record Rock(
            double x,
            double y,
            double z,
            double rx,
            double ry,
            double rz,
            double leanX,
            double leanZ,
            boolean geode) {
        boolean touches(int x0, int z0) {
            double r = Math.max(rx, rz) * 1.3 + ry * Math.max(Math.abs(leanX), Math.abs(leanZ)) + 1;
            return x + r >= x0 && x - r <= x0 + 16 && z + r >= z0 && z - r <= z0 + 16;
        }

        byte at(double px, double py, double pz) {
            double dy = (py - y) / ry;
            if (dy < -0.6 || dy > 1.35) return AIR;
            double dx = (px - x - leanX * (py - y)) / rx, dz = (pz - z - leanZ * (py - y)) / rz;
            double q = dx * dx + dy * dy + dz * dz;
            if (q > 1.9) return AIR;
            double n = noise3(px * 0.23, py * 0.3, pz * 0.23, 141);
            // Shelves: the outline jumps in and out every few blocks of height.
            double shelf = ((int) Math.floor(py * 0.34 + n) & 1) == 0 ? 0.12 : -0.1;
            double edge = 0.78 + (n - 0.5) * 1.1 + shelf;
            if (q > edge) return AIR;
            if (geode && q < edge * 0.55) return AMETHYST;
            double band = py + 2.4 * vnoise(px * 0.12, pz * 0.12, 143);
            if (((int) Math.floor(band)) % 6 == 0) return BLACKSTONE;
            if (geode && noise3(px * 0.4, py * 0.4, pz * 0.4, 149) > 0.74) return AMETHYST;
            return END_STONE;
        }
    }

    static double noise3(double x, double y, double z, int s) {
        int y0 = (int) Math.floor(y);
        double t = y - y0;
        t = t * t * (3 - 2 * t);
        return vnoise(x, z, s + y0 * 37) * (1 - t) + vnoise(x, z, s + (y0 + 1) * 37) * t;
    }

    static final List<Rock> ROCKS = new ArrayList<>();

    // ------------------------------------------------------------------ old dragon

    static final double BONES_ANGLE = 146.5;
    private static final double BU, BV, SKULL_X, SKULL_Z, SKULL_Y;

    static {
        double a = Math.toRadians(BONES_ANGLE);
        BU = -Math.cos(a);
        BV = -Math.sin(a);
        SKULL_X = -BU * 84;
        SKULL_Z = -BV * 84;
        SKULL_Y = surface0(SKULL_X, SKULL_Z) - 0.8;
    }

    /** The skull looks at the middle of the arena, half sunk into the ground. */
    static byte skull(double x, double y, double z) {
        double dx = x - SKULL_X, dz = z - SKULL_Z, w = y - SKULL_Y;
        if (dx * dx + dz * dz > 300 || w < -2 || w > 12) return AIR;
        double u = dx * BU + dz * BV, v = Math.abs(-dx * BV + dz * BU);
        // Eye sockets, with a last spark in the depth.
        if (ball(u - 1.8, v - 4.6, w - 5.5, 2.5, 2.3, 1.9))
            return v > 3.4 ? AIR : ball(u - 1.8, 0, w - 5.5, 1.1, 1, 1.1) ? CRYING : OBSIDIAN;
        if (ball(u - 12.6, v - 1.5, w - 4.6, 1.4, 0.9, 1.0)) return AIR;
        boolean brain = ball(u + 2.2, v, w - 5.0, 6.2, 5.2, 4.6);
        boolean brow = ball(u - 0.6, v - 3.4, w - 7.6, 4.4, 1.7, 1.2);
        double k = (u - 1) / 13.5;
        boolean snout = k >= 0 && k <= 1 && v <= 4.2 - 2.0 * k && w >= 2.2 && w <= 7.2 - 2.9 * k;
        boolean ridge = k >= 0 && k <= 0.9 && v < 0.8 && w >= 5 && w <= 8.0 - 2.9 * k;
        if (brain || brow || snout || ridge) return bone(x, y, z);
        // Teeth, every second block along the lip.
        if (k > 0.12 && k <= 1 && Math.abs(v - (3.6 - 2.0 * k)) < 0.6 && w > 0.4 && w < 2.2)
            if (Math.floorMod((int) Math.floor(u), 2) == 0) return BONE;
        // The jaw has dropped open.
        double jw = w - (1.4 - 1.9 * Math.max(0, Math.min(1, (u + 4) / 16)));
        if (u > -4 && u < 12.5 && v < 4.4 - 0.18 * Math.max(0, u) && v > 1.6 - 0.2 * u)
            if (jw > -1.4 && jw < 0.5) return bone(x, y, z);
        return AIR;
    }

    private static boolean ball(double a, double b, double c, double ra, double rb, double rc) {
        a /= ra;
        b /= rb;
        c /= rc;
        return a * a + b * b + c * c <= 1;
    }

    private static byte bone(double x, double y, double z) {
        return hash3((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), 151) < 0.035
                ? AIR
                : BONE;
    }

    private static double[] fromSkull(double u, double v, double up, double r) {
        double x = SKULL_X + u * BU - v * BV, z = SKULL_Z + u * BV + v * BU;
        return new double[] {x, up, z, r};
    }

    private static void tube(byte mat, byte alt, double chance, double[]... p) {
        DECOR.add(new Tube(p, mat, alt, chance));
    }

    private static void skeleton() {
        for (int s = -1; s <= 1; s += 2) {
            double y = SKULL_Y;
            tube(
                    BONE,
                    BONE,
                    0,
                    fromSkull(-4, 3 * s, y + 8, 1.7),
                    fromSkull(-9, 5.6 * s, y + 12.5, 1.5),
                    fromSkull(-15, 7 * s, y + 15.2, 1.15),
                    fromSkull(-21, 6.4 * s, y + 15.6, 0.8),
                    fromSkull(-25, 5 * s, y + 14.4, 0.45));
            tube(
                    BONE,
                    BONE,
                    0,
                    fromSkull(-4, 4.6 * s, y + 4.5, 1.1),
                    fromSkull(-9, 7.4 * s, y + 5.6, 0.8),
                    fromSkull(-12, 8.4 * s, y + 7.4, 0.4));
        }
        // The spine runs out between two spires and bends along the outer ring.
        double u = -9, v = 0, dir = 0;
        for (int i = 0; i < 21; i++) {
            double[] c = fromSkull(u, v, 0, 1.75 - 0.03 * i);
            double sink = i < 6 ? 0.6 + i * 0.25 : 2.0 - Math.max(0, i - 14) * 0.45;
            c[1] = surface0(c[0], c[2]) + sink;
            double[] top = {c[0], c[1] + 3.4 - Math.abs(i - 10) * 0.12, c[2], 0.55};
            boolean lost = i == 5 || i == 16 || Math.hypot(c[0], c[2]) > edgeRadius(c[0], c[2]) - 2;
            if (!lost) {
                tube(BONE, BONE, 0, c, new double[] {c[0] + 0.1, c[1], c[2] + 0.1, c[3]});
                tube(BONE, BONE, 0, c, top);
            }
            double sideU = -Math.sin(dir), sideV = Math.cos(dir);
            if (i >= 8 && i <= 15 && !lost)
                for (int s = -1; s <= 1; s += 2) {
                    double size = 1 - Math.abs(i - 11) * 0.09, cut = hash(i, s, 153);
                    if (cut < 0.12) continue;
                    List<double[]> rib = new ArrayList<>();
                    for (int q = 0; q <= 8; q++) {
                        double t = q / 8.0;
                        if (cut < 0.4 && t > 0.65) break;
                        double out = 7.4 * size * Math.sin(Math.PI * 0.62 * t) * s;
                        double[] p = fromSkull(u + sideU * out, v + sideV * out, 0, 1.0 - 0.25 * t);
                        p[1] =
                                c[1]
                                        + 0.8
                                        + 8.2 * size * (Math.sin(Math.PI * (0.25 + 0.75 * t)))
                                        - 5.6 * size;
                        if (Math.hypot(p[0], p[2]) > edgeRadius(p[0], p[2]) - 1) break;
                        rib.add(p);
                    }
                    if (rib.size() > 1)
                        DECOR.add(new Tube(rib.toArray(new double[0][]), BONE, BONE, 0));
                }
            if (i >= 5 && i < 12) dir += 0.215;
            u -= Math.cos(dir) * 3.5;
            v -= Math.sin(dir) * 3.5;
        }
    }

    // ------------------------------------------------------------------ ruins

    private static final int GATE_Z = 80;

    private static boolean gone(int x, int y, int z, double share) {
        return hash3(x, y, z, 157) < share;
    }

    private static byte masonry(int x, int y, int z) {
        double h = hash3(x, y, z, 159);
        return h < 0.10 ? PURPUR_BLOCK : h < 0.14 ? END_STONE : BRICKS;
    }

    /** Two towers with what is left of the arch between them. */
    private static byte gate(int x, int y, int z) {
        int dz = z - GATE_Z, ax = Math.abs(x);
        if (Math.abs(dz) > 4 || ax > 14) return AIR;
        int g = GATE_Y, h = y - g;
        if (h < -2 || h > 24) return AIR;
        int side = x < 0 ? 0 : 1, full = side == 0 ? 21 : 12;
        int cx = ax - 9;
        // stepped foot
        if (h <= 1 && Math.abs(cx) <= 4 - Math.max(0, h) && Math.abs(dz) <= 4 - Math.max(0, h))
            return gone(x, y, z, 0.07) ? AIR : POLISHED_BLACKSTONE;
        double worn = full - 3.2 * vnoise(x * 0.9 + 3, z * 0.9, 161) * (side == 0 ? 0.7 : 1.7);
        if (h > 1 && h <= worn && Math.abs(cx) <= 2 && Math.abs(dz) <= 2) {
            boolean corner = Math.abs(cx) == 2 && Math.abs(dz) == 2;
            if (corner) return gone(x, y, z, 0.05) ? AIR : PURPUR;
            boolean shell = Math.abs(cx) == 2 || Math.abs(dz) == 2;
            // rune channel in the front and the back
            if (Math.abs(dz) == 2 && cx == 0 && h > 3 && h < full - 2)
                return h % 5 == 0 ? OBSIDIAN : CRYING;
            if (shell && (h == 7 || h == 14)) return PURPUR_BLOCK;
            return shell && gone(x, y, z, 0.05) ? AIR : masonry(x, y, z);
        }
        if (h > 1 && (h == 7 || h == 14) && h < worn && Math.abs(cx) <= 3 && Math.abs(dz) <= 3)
            return gone(x, y, z, 0.25) ? AIR : BRICK_SLAB;
        // the arch springs from the taller tower and breaks off past the middle
        double ang = Math.atan2(h - 13.0, x), rad = Math.hypot(x, h - 13.0);
        if (h >= 13
                && rad >= 6.2
                && rad <= 9.4
                && Math.abs(dz) <= 1
                && x < 3.2 - 1.6 * hash(h, z, 163)) {
            if (rad > 8.2 && Math.abs(dz) <= 1) return gone(x, y, z, 0.08) ? AIR : BRICKS;
            if (rad < 7.2) return ((int) Math.floor(ang * 6) & 1) == 0 ? PURPUR_BLOCK : BRICKS;
            return masonry(x, y, z);
        }
        return AIR;
    }

    static final int GATE_Y = (int) Math.floor(surface0(0.5, GATE_Z + 0.5));

    // x, z, height, whole
    private static final int[][] COLUMNS = {
        {-9, 46, 10, 1},
        {9, 46, 4, 0},
        {-9, 54, 3, 0},
        {9, 54, 11, 1},
        {-9, 62, 11, 1},
        {9, 62, 8, 0}
    };
    private static final int[] COLUMN_Y = new int[COLUMNS.length];

    private static byte column(int x, int y, int z) {
        if (Math.abs(x) > 12 || z < 43 || z > 65) return AIR;
        for (int i = 0; i < COLUMNS.length; i++) {
            int[] c = COLUMNS[i];
            int dx = Math.abs(x - c[0]), dz = Math.abs(z - c[1]);
            if (dx > 2 || dz > 2) continue;
            int h = y - COLUMN_Y[i];
            if (h < -1 || h > c[2] + 4) return AIR;
            if (h <= 1)
                return gone(x, y, z, 0.06)
                        ? AIR
                        : h == 1 && dx + dz == 4 ? AIR : POLISHED_BLACKSTONE;
            if (dx <= 1 && dz <= 1) {
                double top = c[3] == 1 ? c[2] : c[2] - 2.4 * hash(x, z, 165);
                if (h <= top) {
                    if (dx + dz == 2) return PURPUR;
                    if (dx + dz == 1 && h % 4 == 3) return PURPUR_BLOCK;
                    return dx + dz == 0 ? OBSIDIAN : BRICKS;
                }
            }
            if (c[3] == 1) {
                if (h == c[2] + 1) return dx + dz == 4 ? AIR : BRICKS;
                if (h == c[2] + 2 && dx <= 1 && dz <= 1) return dx + dz == 0 ? CRYING : BRICK_SLAB;
                if (h == c[2] + 3 && dx + dz == 0) return END_ROD;
            }
            return AIR;
        }
        return AIR;
    }

    /** What is left of a low wall around the arena. */
    private static byte wall(int x, int y, int z, int ty) {
        if (y <= ty || y > ty + 5) return AIR;
        double r = Math.hypot(x + 0.5, z + 0.5);
        if (r < 78.2 || r > 81.2) return AIR;
        if (z > 0 && Math.abs(x) < 15) return AIR;
        double a = Math.atan2(z + 0.5, x + 0.5);
        double n = vnoise(Math.cos(a) * 9 + 60, Math.sin(a) * 9 - 60, 167);
        if (n < 0.52) return AIR;
        if (nearSpire(x, z) < 12.5 || Math.hypot(x - SKULL_X, z - SKULL_Z) < 19) return AIR;
        double top = 1 + (n - 0.52) * 11 + (hash(x, z, 169) - 0.5) * 1.6;
        int h = y - ty;
        boolean mid = r > 78.9 && r < 80.5;
        if (h == 1 && !mid) return gone(x, y, z, 0.45) ? AIR : BRICK_SLAB;
        if (!mid || h > top) return AIR;
        if (h + 1 > top && h > 1) return hash(x, z, 171) < 0.5 ? BRICK_SLAB : PURPUR_SLAB;
        return h == 3 ? PURPUR_BLOCK : masonry(x, y, z);
    }

    static double nearSpire(double x, double z) {
        double best = 1e9;
        for (int i = 0; i < SPIKES; i++) {
            double[] c = SPIRE_POS[i];
            best = Math.min(best, Math.hypot(x - c[0], z - c[1]));
        }
        return best;
    }

    /** Loose stones around the ruins. */
    private static byte rubble(int x, int y, int z, int ty) {
        if (y != ty + 1) return AIR;
        double g = Math.hypot(x * 0.8, z - GATE_Z);
        double near = z > 40 && z < 66 && Math.abs(x) > 5 && Math.abs(x) < 15 ? 0.045 : 0;
        if (g < 17 && z > 75) near = Math.max(near, 0.13 * (1 - g / 17));
        if (near <= 0 || hash(x, z, 173) > near) return AIR;
        double h = hash(x, z, 175);
        return h < 0.5 ? BRICK_SLAB : h < 0.75 ? PURPUR_SLAB : BRICKS;
    }

    static void build() {
        for (int i = 0; i < COLUMNS.length; i++)
            COLUMN_Y[i] = (int) Math.floor(surface0(COLUMNS[i][0] + 0.5, COLUMNS[i][1] + 0.5));
        skeleton();

        // Fallen pieces of the avenue and the gate.
        double y = surface0(-15, 52);
        tube(
                BRICKS,
                PURPUR_BLOCK,
                0.25,
                new double[] {-18.5, y + 0.9, 55.5, 1.45},
                new double[] {-12.5, y + 1.0, 50, 1.45});
        y = surface0(14, 74);
        tube(
                BRICKS,
                PURPUR_BLOCK,
                0.25,
                new double[] {13, y + 1.1, 75.5, 1.7},
                new double[] {18.5, y + 1.0, 72.5, 1.6});

        // Tusks and black glass behind the nest, leaning away from the sleeper.
        for (int i = 0; i < 13; i++) {
            double a = Math.toRadians(-90 + (i - 6) * 17.5 + (hash(i, 1, 181) - 0.5) * 7);
            double r = NEST_R + 4.2 + hash(i, 2, 181) * 2.4;
            double x = NEST_X + Math.cos(a) * r, z = NEST_Z + Math.sin(a) * r;
            double len = 5.5 + hash(i, 3, 181) * 5 + (i % 3 == 0 ? 3 : 0), g = surface0(x, z);
            double ox = Math.cos(a), oz = Math.sin(a);
            boolean bone = i % 3 != 1;
            tube(
                    bone ? BONE : OBSIDIAN,
                    bone ? BONE : CRYING,
                    0.16,
                    new double[] {x, g - 1.5, z, bone ? 1.25 : 1.7},
                    new double[] {x + ox * len * 0.36, g + len * 0.5, z + oz * len * 0.36, 0.95},
                    new double[] {
                        x + ox * len * (bone ? 0.42 : 0.6),
                        g + len,
                        z + oz * len * (bone ? 0.42 : 0.6),
                        0.4
                    });
        }

        // Crags between the spires and on the rim.
        for (int k = 0; k < 46; k++) {
            double ang = k * 7.83 + hash(k, 1, 191) * 6;
            double r = 98 + Math.sqrt(hash(k, 2, 191)) * 25;
            double[] c = onRing(r, ang);
            r = Math.min(r, edgeRadius(c[0], c[1]) - 4);
            c = onRing(r, ang);
            double big = hash(k, 3, 191), h = 3 + big * big * 12 + (k % 7 == 0 ? 4 : 0);
            double w = 2.6 + big * 4.2;
            if (nearSpire(c[0], c[1]) < 13 + w) continue;
            if (c[1] > 0 && Math.abs(c[0]) < 18) continue;
            double[] skull = {SKULL_X, SKULL_Z};
            if (Math.hypot(c[0] - skull[0], c[1] - skull[1]) < 22) continue;
            boolean onBones = false;
            for (Tube t : DECOR)
                if (t.mat == BONE
                        && c[0] > t.minX - w - 1
                        && c[0] < t.maxX + w + 1
                        && c[1] > t.minZ - w - 1
                        && c[1] < t.maxZ + w + 1) onBones = true;
            if (onBones) continue;
            double out = 0.1 + hash(k, 4, 191) * 0.25;
            ROCKS.add(
                    new Rock(
                            c[0],
                            surface(c[0], c[1]) - 0.5,
                            c[1],
                            w,
                            h,
                            w * (0.7 + hash(k, 5, 191) * 0.6),
                            c[0] / r * out,
                            c[1] / r * out,
                            hash(k, 6, 191) < 0.3));
        }
    }

    private static final ThreadLocal<List<Rock>> NEAR = new ThreadLocal<>();

    static void nearChunk(int x0, int z0) {
        List<Rock> l = new ArrayList<>();
        for (Rock r : ROCKS) if (r.touches(x0, z0)) l.add(r);
        NEAR.set(l);
    }

    static void clearNear() {
        NEAR.remove();
    }

    static byte block(int x, int y, int z, int ty) {
        double px = x + 0.5, py = y + 0.5, pz = z + 0.5;
        byte b = skull(px, py, pz);
        if (b != AIR) return b;
        if (z > 40 && Math.abs(x) < 20) {
            b = gate(x, y, z);
            if (b == AIR) b = column(x, y, z);
            if (b == AIR) b = rubble(x, y, z, ty);
            if (b != AIR) return b;
        }
        b = wall(x, y, z, ty);
        if (b != AIR) return b;
        List<Rock> near = NEAR.get();
        for (Rock r : near != null ? near : ROCKS) {
            b = r.at(px, py, pz);
            if (b != AIR) return b;
        }
        return AIR;
    }
}
