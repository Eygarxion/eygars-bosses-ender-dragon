package com.eygarxion.eygarsbosses.enderdragon.rig;

/**
 * Lays the neck so that the jaws end up on a point. Three numbers are searched for: how far the
 * whole neck tilts at the shoulder, how much every joint bends on top of the clip, and how much
 * every joint turns sideways. The same amount goes into every joint, so the neck always stays one
 * even curve and can not fold.
 */
public final class NeckStrike {
    private static final String[] CHAIN = {
        "neck1", "neck2", "neck3", "neck4", "neck5", "neck6", "head"
    };
    // Between the teeth, seen from the pivot of the head.
    private static final float TX = 0, TY = -6, TZ = -36;
    private static final float TILT = 0.95f, BEND = 0.30f, TURN = 0.13f;

    private final Rig rig;
    private final int[] bones = new int[CHAIN.length];
    private final float[] base = new float[CHAIN.length * 3], e = new float[3], f = new float[3];
    private final float[] v = new float[3], w = new float[3];
    private final double[][] j = new double[3][4];
    public final boolean ok;

    public NeckStrike(Rig rig) {
        this.rig = rig;
        boolean all = true;
        for (int i = 0; i < bones.length; i++) all &= (bones[i] = rig.bone(CHAIN[i])) >= 0;
        ok = all;
    }

    public int[] bones() {
        return bones;
    }

    private void lay(Rig.Pose p, float[] x) {
        for (int i = 0; i < bones.length; i++) {
            int b = bones[i] * 3;
            p.rot[b] = base[i * 3] + (i == 0 ? x[0] * 0.6f : i == 1 ? x[0] * 0.4f : 0) + x[1];
            p.rot[b + 1] = base[i * 3 + 1] + x[2];
            p.local(bones[i]);
        }
    }

    public void jaws(Rig.Pose p, float[] out) {
        int h = bones[bones.length - 1];
        p.point(
                h,
                rig.pivot[h * 3] + TX,
                rig.pivot[h * 3 + 1] + TY,
                rig.pivot[h * 3 + 2] + TZ,
                out);
    }

    /**
     * Changes the neck of a finished pose. The target is in model units, weight 0 leaves the clip
     * alone and 1 puts the jaws on the target.
     */
    public void apply(Rig.Pose p, float[] target, float weight) {
        if (!ok || weight <= 1e-3f) return;
        for (int i = 0; i < bones.length; i++)
            System.arraycopy(p.rot, bones[i] * 3, base, i * 3, 3);
        jaws(p, e);
        float gx = e[0] + (target[0] - e[0]) * weight,
                gy = e[1] + (target[1] - e[1]) * weight,
                gz = e[2] + (target[2] - e[2]) * weight;
        float[] lim = {TILT, BEND, TURN};
        v[0] = v[1] = v[2] = 0;
        for (int it = 0; it < 7; it++) {
            double rx = gx - e[0], ry = gy - e[1], rz = gz - e[2];
            if (rx * rx + ry * ry + rz * rz < 0.2) break;
            final float h = 0.01f;
            for (int c = 0; c < 3; c++) {
                System.arraycopy(v, 0, w, 0, 3);
                w[c] += h;
                lay(p, w);
                jaws(p, f);
                for (int r = 0; r < 3; r++) j[r][c] = (f[r] - e[r]) / h;
            }
            step(rx, ry, rz);
            for (int c = 0; c < 3; c++)
                v[c] = Math.max(-lim[c], Math.min(lim[c], v[c] + (float) j[c][3]));
            lay(p, v);
            jaws(p, e);
        }
        lay(p, v);
        p.fk();
    }

    /** Damped least squares, one step: (JtJ + k) d = Jt r, the answer lands in j[.][3]. */
    private void step(double rx, double ry, double rz) {
        double[][] a = new double[3][4];
        double[] r = {rx, ry, rz};
        // Bending costs more than tilting, that keeps the curve open.
        double[] damp = {60, 900, 900};
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) for (int q = 0; q < 3; q++) a[i][k] += j[q][i] * j[q][k];
            a[i][i] += damp[i];
            for (int q = 0; q < 3; q++) a[i][3] += j[q][i] * r[q];
        }
        for (int i = 0; i < 3; i++) {
            double d = a[i][i];
            for (int k = i; k < 4; k++) a[i][k] /= d;
            for (int q = 0; q < 3; q++) {
                if (q == i) continue;
                double m = a[q][i];
                for (int k = i; k < 4; k++) a[q][k] -= m * a[i][k];
            }
        }
        for (int i = 0; i < 3; i++) j[i][3] = Math.max(-0.35, Math.min(0.35, a[i][3]));
    }

    private static float smooth(float a, float b, float t) {
        float u = Math.max(0, Math.min(1, (t - a) / (b - a)));
        return u * u * (3 - 2 * u);
    }

    /** Share of the aim in the bite clip, t in seconds. */
    public static float biteWeight(float t) {
        return smooth(0.36f, 0.54f, t) * (1 - smooth(0.70f, 1.15f, t));
    }

    /** The grab starts where the bite ended and lets go of the point while the head rises. */
    public static float grabWeight(float t) {
        return 1 - smooth(0.0f, 0.4f, t);
    }
}
