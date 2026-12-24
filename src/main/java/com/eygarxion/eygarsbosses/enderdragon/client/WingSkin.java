package com.eygarxion.eygarsbosses.enderdragon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/**
 * The skin of the wings, stretched every frame between the body, the elbow and the four fingers.
 * Flat pieces on the bones came apart wherever a wing bent. The model still has those pieces, they
 * tell which part of the texture belongs where.
 */
final class WingSkin {
    private static final float[] ROWS = {0, 0.13f, 0.26f, 0.39f, 0.52f, 0.65f, 0.78f, 0.89f, 1};
    // up to this row a finger is straight, the rest belongs to its last joint
    private static final int JOINT = 6;
    private static final float[] FINGER = {138, 158, 138, 108};

    // ribs 0 to 3 are the fingers
    private static final int ELBOW = 4, BODY = 5;

    /** From rib to rib, number of columns. */
    private static final int[][] PANELS = {
        {0, 1, 4}, {1, 2, 4}, {2, 3, 4}, {ELBOW, 3, 7}, {BODY, ELBOW, 6}
    };

    private final Vector3f[][][] ribs = new Vector3f[2][6][ROWS.length];
    private final Vector3f[][][][] points = new Vector3f[2][PANELS.length][ROWS.length][];
    private final Vector3f[][][][] normals = new Vector3f[2][PANELS.length][ROWS.length][];
    private final float[][][] uv = new float[2][PANELS.length][];
    private GeoBone built;

    WingSkin() {
        for (int s = 0; s < 2; s++) {
            for (Vector3f[] rib : ribs[s]) fill(rib);
            for (int k = 0; k < PANELS.length; k++)
                for (int i = 0; i < ROWS.length; i++) {
                    fill(points[s][k][i] = new Vector3f[PANELS[k][2] + 1]);
                    fill(normals[s][k][i] = new Vector3f[PANELS[k][2] + 1]);
                }
        }
    }

    private static void fill(Vector3f[] a) {
        for (int i = 0; i < a.length; i++) a[i] = new Vector3f();
    }

    static boolean covers(GeoBone b) {
        return b.getName().startsWith("wing_mem");
    }

    /**
     * @param air how hard the air presses against the wings from below, right and left, -1 to 1
     */
    void stretch(DragonProcedural.Ctx c, float[] air) {
        GeoBone first = c.bone("wing_mem1_r");
        if (first == null) return;
        if (first != built) build(c);
        built = first;
        Matrix4f chest = c.matrix(c.bone("chest")), hips = c.matrix(c.bone("hips"));
        for (int s = 0; s < 2; s++) {
            String side = s == 0 ? "_r" : "_l";
            float g = s == 0 ? 1 : -1;
            Matrix4f arm = c.matrix(c.bone("wing_arm" + side)),
                    fore = c.matrix(c.bone("wing_fore" + side));
            Vector3f along = arm.transformDirection(new Vector3f(g, 0, 0)).normalize();
            float bend = along.angle(fore.transformDirection(new Vector3f(g, 0, 0)));
            // a folded wing has no use for that much skin
            float open = 1 - 0.84f * (float) Math.pow(Math.min(1, bend / 2.83f), 0.9);

            Vector3f a = arm.transformDirection(new Vector3f(5.9f * g, 0, 70)).normalize();
            Vector3f b = fore.transformDirection(new Vector3f(5.9f * g, 0, 70)).normalize();
            Vector3f back = b.add(a);
            if (back.lengthSquared() < 0.01f) back.set(a);
            back.normalize(70.2f / 16 * open);
            Vector3f elbow = at(fore, 72 * g, 88, -28);

            Vector3f shoulder = at(chest, 16 * g, 87.5f, -28);
            Vector3f flank = at(hips, 8 * g, 80, 43).sub(shoulder).mul(0.25f + 0.75f * open);
            for (int i = 0; i < ROWS.length; i++) {
                back.mul(ROWS[i], ribs[s][ELBOW][i]).add(elbow);
                flank.mul(ROWS[i], ribs[s][BODY][i]).add(shoulder);
            }
            for (int f = 0; f < 4; f++) {
                Matrix4f m = c.matrix(c.bone("wing_f" + (f + 1) + side)),
                        tip = c.matrix(c.bone("wing_f" + (f + 1) + "t" + side));
                for (int i = 0; i < ROWS.length; i++)
                    ribs[s][f][i].set(
                            at(i <= JOINT ? m : tip, (148 + FINGER[f] * ROWS[i]) * g, 88, -28));
            }
            for (int k = 0; k < PANELS.length; k++) panel(s, k, air[s] * open * 6 / 16);
        }
    }

    private void panel(int s, int k, float puff) {
        Vector3f[] a = ribs[s][PANELS[k][0]], b = ribs[s][PANELS[k][1]];
        Vector3f[][] p = points[s][k], n = normals[s][k];
        int cols = PANELS[k][2], last = ROWS.length - 1;
        for (int i = 0; i <= last; i++)
            for (int j = 0; j <= cols; j++) a[i].lerp(b[i], (float) j / cols, p[i][j]);
        Vector3f across = new Vector3f();
        for (int i = 0; i <= last; i++)
            for (int j = 0; j <= cols; j++) {
                // the fingers start at one point
                int r = k < 3 ? Math.max(1, i) : i;
                b[r].sub(a[r], across);
                p[Math.min(last, i + 1)][j].sub(p[Math.max(0, i - 1)][j], n[i][j]).cross(across);
                if (n[i][j].lengthSquared() < 1e-12f) n[i][j].set(0, 1, 0);
                n[i][j].normalize(up(s, k));
            }
        if (puff == 0) return;
        for (int i = 1; i <= last; i++)
            for (int j = 1; j < cols; j++) {
                float bulge = Mth.sin(Mth.PI * j / cols) * Mth.sin(2.3f * ROWS[i]);
                p[i][j].fma(puff * bulge, n[i][j]);
            }
    }

    /** Down a rib times across to the next one points out of the back on some panels only. */
    private static int up(int s, int k) {
        return (s == 0) == (k >= 3) ? 1 : -1;
    }

    private static Vector3f at(Matrix4f m, float x, float y, float z) {
        return m.transformPosition(new Vector3f(x / 16, y / 16, z / 16));
    }

    private void build(DragonProcedural.Ctx c) {
        for (int s = 0; s < 2; s++)
            for (int k = 0; k < PANELS.length; k++) {
                float g = s == 0 ? 1 : -1;
                // corners in the plane of the piece: top left, top right, bottom left, bottom right
                float[][] q;
                if (k < 3) {
                    double turn = Math.toRadians(k == 0 ? 26 : 25);
                    q =
                            new float[][] {
                                {148, -28},
                                {148, -28},
                                {148 + FINGER[k], -28},
                                {
                                    148 + FINGER[k + 1] * (float) Math.cos(turn),
                                    -28 + FINGER[k + 1] * (float) Math.sin(turn)
                                }
                            };
                } else if (k == 3) {
                    q = new float[][] {{72.5f, -28}, {148, -28}, {77.9f, 42}, {181.4f, 74.7f}};
                } else {
                    q = new float[][] {{18, -28}, {72, -28}, {22.2f, 30}, {77.9f, 42}};
                }
                uv[s][k] = texture(c.bone("wing_mem" + (k + 1) + (s == 0 ? "_r" : "_l")), q, g, k);
            }
    }

    private static float[] texture(GeoBone piece, float[][] q, float g, int k) {
        GeoVertex lo = null, hi = null;
        for (GeoQuad quad : piece.getCubes().get(0).quads()) {
            if (quad == null || quad.direction() != Direction.UP) continue;
            lo = quad.vertices()[0];
            for (GeoVertex v : quad.vertices())
                if (v.position().x != lo.position().x && v.position().z != lo.position().z) hi = v;
        }
        int cols = PANELS[k][2], n = 0;
        float[] out = new float[ROWS.length * (cols + 1) * 2];
        for (float row : ROWS) {
            float t = Math.max(row, 0.012f);
            float lx = Mth.lerp(t, q[0][0], q[2][0]), lz = Mth.lerp(t, q[0][1], q[2][1]);
            float rx = Mth.lerp(t, q[1][0], q[3][0]), rz = Mth.lerp(t, q[1][1], q[3][1]);
            // stay clear of the transparent pixels along the edges
            float in = Math.min(0.5f, 1.3f / Math.max(1e-3f, (float) Math.hypot(rx - lx, rz - lz)));
            for (int j = 0; j <= cols; j++) {
                float w = in + (1 - 2 * in) * j / cols;
                float x = Mth.lerp(w, lx, rx) * g / 16, z = Mth.lerp(w, lz, rz) / 16;
                float fx = (x - lo.position().x) / (hi.position().x - lo.position().x);
                float fz = (z - lo.position().z) / (hi.position().z - lo.position().z);
                out[n++] = Mth.lerp(fx, lo.texU(), hi.texU());
                out[n++] = Mth.lerp(fz, lo.texV(), hi.texV());
            }
        }
        return out;
    }

    void draw(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, int color) {
        if (built == null) return;
        for (int s = 0; s < 2; s++)
            for (int k = 0; k < PANELS.length; k++) {
                int cols = PANELS[k][2];
                for (int i = 0; i + 1 < ROWS.length; i++)
                    for (int j = 0; j < cols; j++)
                        for (int v = 0; v < 8; v++) {
                            // the back first, then the same four corners the other way round
                            float side = v < 4 ? 1 : -1;
                            int q = up(s, k) * side > 0 ? v & 3 : 3 - (v & 3);
                            int y = q == 1 || q == 2 ? i + 1 : i, x = q >= 2 ? j + 1 : j;
                            int o = (y * (cols + 1) + x) * 2;
                            Vector3f p = points[s][k][y][x], n = normals[s][k][y][x];
                            vc.addVertex(pose, p.x, p.y, p.z)
                                    .setColor(color)
                                    .setUv(uv[s][k][o], uv[s][k][o + 1])
                                    .setOverlay(overlay)
                                    .setLight(light)
                                    .setNormal(pose, n.x * side, n.y * side, n.z * side);
                        }
            }
    }
}
