package com.eygarxion.eygarsbosses.enderdragon.boss;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import org.joml.Vector3f;

public final class DragonData {
    private DragonData() {}

    public static EntityDataAccessor<Integer> STATE;
    public static EntityDataAccessor<Integer> ACTION;

    public static EntityDataAccessor<Integer> HELD;

    public static EntityDataAccessor<Integer> TARGET;

    public static EntityDataAccessor<Vector3f> JET;

    public static final float JET_NONE = -30000f;

    public static EntityDataAccessor<Integer> DECAY;

    /** Where the bite goes, only valid during BITE and GRAB. */
    public static EntityDataAccessor<Vector3f> BITE_AT;

    /** The dragon died in the air and hit the ground, that has its own death clip. */
    public static EntityDataAccessor<Boolean> CRASHED;

    // The accessors are created in the static block of the entity mixin, so they are defined
    // by the entity class itself (NeoForge warns otherwise) and right after the vanilla ones.
    // Loading the entity class here makes sure they exist before anyone reads them.
    public static void init() {
        try {
            Class.forName(EnderDragon.class.getName(), true, EnderDragon.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    public static final int SLEEP = 0,
            WAKE = 1,
            ROAR = 2,
            TAKEOFF = 3,
            FLY = 4,
            GLIDE = 5,
            HOVER = 6,
            LAND = 7,
            GROUND = 8,
            WALK = 9,
            DEATH_FALL = 10,
            DEATH = 11,
            ULT_RISE = 12,
            ULT_CHARGE = 13,
            ULT_FIRE = 14,
            ULT_END = 15;
    public static final String[] STATE_NAMES = {
        "sleep",
        "wake",
        "roar",
        "takeoff",
        "fly",
        "glide",
        "hover",
        "land",
        "ground",
        "walk",
        "death_fall",
        "death",
        "ult_rise",
        "ult_charge",
        "ult_fire",
        "ult_end"
    };

    public static final int NONE = 0,
            FIREBALL = 1,
            BREATH_CHARGE = 2,
            BREATH_FIRE = 3,
            BREATH_END = 4,
            CLAW_R = 5,
            CLAW_L = 6,
            STOMP = 7,
            TAIL_WHIP = 8,
            GROUND_ROAR = 9,
            PIN = 10,
            BITE = 11,
            GRAB = 12,
            STRAFE_START = 13,
            STRAFE_FIRE = 14,
            TAIL_SLAM = 15;
    public static final String[] ACTION_NAMES = {
        "none",
        "fireball",
        "breath_charge",
        "breath_fire",
        "breath_end",
        "claw_right",
        "claw_left",
        "stomp",
        "tail_whip",
        "roar",
        "pin",
        "bite",
        "grab_shake",
        "strafe_start",
        "strafe_fire",
        "tail_slam"
    };

    public static boolean ultimate(int state) {
        return state >= ULT_RISE && state <= ULT_END;
    }

    public static int id(int packed) {
        return packed & 0xFF;
    }

    public static boolean flying(int state) {
        return state == FLY
                || state == GLIDE
                || state == HOVER
                || state == TAKEOFF
                || state == DEATH_FALL
                || ultimate(state);
    }

    public static boolean onGround(int state) {
        return state == SLEEP
                || state == WAKE
                || state == ROAR
                || state == GROUND
                || state == WALK
                || state == DEATH;
    }
}
