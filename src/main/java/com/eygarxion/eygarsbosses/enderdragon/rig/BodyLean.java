package com.eygarxion.eygarsbosses.enderdragon.rig;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;

import net.minecraft.util.Mth;

/** What turning and climbing do to the body, on top of the clips. */
public final class BodyLean {
    public interface Bones {
        void turn(String bone, float x, float y, float z);
    }

    public float bank, climb, swing;

    /**
     * @param rate degrees the dragon turned in the last tick, to the right is positive
     */
    public void follow(int st, float rate, float vy, float dt) {
        boolean air = DragonData.flying(st) && st != DragonData.TAKEOFF;
        boolean cruise = st == DragonData.FLY || st == DragonData.GLIDE;
        float roll = air ? Mth.clamp(-rate * (cruise ? 7f : 3f), -32f, 32f) : 0;
        bank += (roll * Mth.DEG_TO_RAD - bank) * soft(3.6f, dt);
        climb += ((cruise ? Mth.clamp(vy * 0.9f, -0.45f, 0.45f) : 0) - climb) * soft(3f, dt);
        float side = DragonData.onGround(st) ? Mth.clamp(rate, -6f, 6f) : 0;
        swing += (side * Mth.DEG_TO_RAD - swing) * soft(4f, dt);
    }

    private static float soft(float k, float dt) {
        return 1 - (float) Math.exp(-k * dt);
    }

    public void apply(Bones b) {
        if (Math.abs(bank) + Math.abs(climb) > 1e-3f) {
            b.turn("body", climb, 0, bank);
            // the neck looks into the turn and holds the head level
            for (int i = 2; i <= 6; i++)
                b.turn("neck" + i, -climb * 0.08f, bank * 0.07f, -bank * 0.12f);
            b.turn("head", -climb * 0.2f, 0, -bank * 0.2f);
            for (int i = 1; i <= 6; i++) b.turn("tail" + i, 0, -bank * 0.10f, 0);
            b.turn("wing_r", 0, 0, bank * 0.14f);
            b.turn("wing_l", 0, 0, bank * 0.14f);
        }
        if (Math.abs(swing) > 1e-3f) {
            for (int i = 1; i <= 8; i++) b.turn("tail" + i, 0, swing * (0.35f + 0.09f * i), 0);
            b.turn("chest", 0, -swing * 0.5f, swing * 0.3f);
        }
    }

    public void clear() {
        bank = climb = swing = 0;
    }
}
