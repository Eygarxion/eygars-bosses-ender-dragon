package com.eygarxion.eygarsbosses.enderdragon.boss;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

/**
 * Extra synced data on the vanilla EnderDragon (registered through the mixin).
 * STATE / ACTION hold (id | sequence << 8) so a repeated state/action is still
 * seen as a new one by clients and the animation restarts.
 */
public final class DragonData {
    private DragonData() {}

    /** Touching a vanilla field FIRST forces EnderDragon (and Mob/LivingEntity/Entity) to be
     *  initialised, so their own data ids are reserved before ours. Without this, our ids
     *  would collide with Mob's (crash: "Duplicate id value for 15"). */
    private static final EntityDataAccessor<Integer> VANILLA_PHASE = EnderDragon.DATA_PHASE;

    public static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
    /** entity held in the jaws (the client of a held player keeps itself in the mouth: no lag) */
    public static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
    /** where the breath REALLY ends this tick (world position), decided by the server: the flame that is
     *  drawn, the head that aims, the damage and the fire on the ground all use this one point */
    public static final EntityDataAccessor<org.joml.Vector3f> JET = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.VECTOR3);
    public static final float JET_NONE = -30000f;
    /** ticks since the dragon died, counted by the SERVER (drives the corpse decay on every client) */
    public static final EntityDataAccessor<Integer> DECAY = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);

    /** forces class init (ids must be reserved before any dragon exists) */
    public static void init() {}

    // ---------------------------------------------------------------- states
    public static final int SLEEP = 0, WAKE = 1, ROAR = 2, TAKEOFF = 3, FLY = 4, GLIDE = 5, HOVER = 6, LAND = 7,
            GROUND = 8, WALK = 9, DEATH_FALL = 10, DEATH = 11, ULT_RISE = 12, ULT_CHARGE = 13, ULT_FIRE = 14, ULT_END = 15;
    public static final String[] STATE_NAMES = {"sleep", "wake", "roar", "takeoff", "fly", "glide", "hover", "land",
            "ground", "walk", "death_fall", "death", "ult_rise", "ult_charge", "ult_fire", "ult_end"};

    // --------------------------------------------------------------- actions
    public static final int NONE = 0, FIREBALL = 1, BREATH_CHARGE = 2, BREATH_FIRE = 3, BREATH_END = 4, CLAW_R = 5, CLAW_L = 6,
            STOMP = 7, TAIL_WHIP = 8, GROUND_ROAR = 9, PIN = 10, BITE = 11, GRAB = 12, STRAFE_START = 13, STRAFE_FIRE = 14, TAIL_SLAM = 15;
    public static final String[] ACTION_NAMES = {"none", "fireball", "breath_charge", "breath_fire", "breath_end", "claw_right",
            "claw_left", "stomp", "tail_whip", "roar", "pin", "bite", "grab_shake", "strafe_start", "strafe_fire", "tail_slam"};

    public static boolean ultimate(int state) {
        return state >= ULT_RISE && state <= ULT_END;
    }

    public static int id(int packed) { return packed & 0xFF; }

    public static boolean flying(int state) {
        return state == FLY || state == GLIDE || state == HOVER || state == TAKEOFF || state == DEATH_FALL || ultimate(state);
    }

    public static boolean onGround(int state) {
        return state == SLEEP || state == WAKE || state == ROAR || state == GROUND || state == WALK || state == DEATH;
    }
}
