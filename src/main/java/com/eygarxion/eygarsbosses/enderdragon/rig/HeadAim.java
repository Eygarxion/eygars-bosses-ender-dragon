package com.eygarxion.eygarsbosses.enderdragon.rig;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;

import net.minecraft.util.Mth;

/** Keeps the head on the target. The model and the hitboxes run the same numbers. */
public final class HeadAim {
    public static final String[] BONES = {
        "neck1", "neck2", "neck3", "neck4", "neck5", "neck6", "head"
    };
    public static final float[] SHARE = {0.06f, 0.09f, 0.12f, 0.15f, 0.17f, 0.18f, 0.23f};

    public float yaw, pitch;
    private float yawSpeed, pitchSpeed;

    public static boolean wanted(int st, int act) {
        // the jaws have their own aim, see NeckStrike
        if (act == DragonData.BITE || act == DragonData.GRAB) return false;
        return switch (st) {
            case DragonData.GROUND,
                            DragonData.WALK,
                            DragonData.HOVER,
                            DragonData.ROAR,
                            DragonData.ULT_FIRE,
                            DragonData.ULT_RISE ->
                    true;
            default ->
                    act == DragonData.FIREBALL
                            || act == DragonData.BREATH_CHARGE
                            || act == DragonData.BREATH_FIRE;
        };
    }

    /**
     * @param offYaw how far the drawn head still points past the target, the aim itself included
     * @param dt seconds since the last call
     */
    public void follow(
            boolean on, float offYaw, float offPitch, int st, int act, boolean firing, float dt) {
        float wy = 0, wp = 0;
        if (on) {
            boolean air = DragonData.flying(st), ult = st == DragonData.ULT_FIRE;
            float k = firing || act == DragonData.FIREBALL ? 1f : 0.7f;
            wy = Mth.wrapDegrees((yaw + offYaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            wp = pitch + offPitch;
            // straight behind: stay on the side it already looks to
            if (Math.abs(wy) > 2.5f && wy * yaw < 0) wy = -wy;
            if (air) {
                float keep = 1 - Mth.clamp((Math.abs(wy) - 1.2f) / 0.5f, 0, 1);
                float lim = ult ? 1.1f : 0.75f;
                wy = Mth.clamp(wy, -lim, lim) * k * keep;
                wp = Mth.clamp(wp, ult ? -1.2f : -0.6f, 0.45f) * k * keep;
            } else {
                wy = Mth.clamp(wy * k, -1.15f, 1.15f);
                wp = Mth.clamp(wp * k, -0.7f, 0.5f);
            }
        }
        float w = firing ? 11f : act == DragonData.NONE ? 5f : 7f;
        yawSpeed = ease(yaw, wy, yawSpeed, w, dt);
        yaw += yawSpeed * dt;
        pitchSpeed = ease(pitch, wp, pitchSpeed, w, dt);
        pitch += pitchSpeed * dt;
    }

    /** Speed after dt seconds of a spring that does not swing past its goal. */
    private static float ease(float x, float goal, float v, float w, float dt) {
        float d = 1 + w * dt;
        return (v + w * w * dt * (goal - x)) / (d * d);
    }

    public boolean idle() {
        return Math.abs(yaw) + Math.abs(pitch) < 1e-3f;
    }

    public void clear() {
        yaw = pitch = yawSpeed = pitchSpeed = 0;
    }

    public static float yawOf(float x, float z) {
        return (float) Math.atan2(-x, -z);
    }

    public static float pitchOf(float x, float y, float z) {
        return (float) Math.atan2(y, Math.sqrt(x * x + z * z));
    }
}
