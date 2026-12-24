package com.eygarxion.eygarsbosses.enderdragon.boss;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public interface DragonAccess {
    DragonBrain eygarsDragon$brain();

    int eygarsDragon$deathTicks();

    int DEATH_HOLD_AT = 150;
    int DEATH_EXTRA = 245;
    int DEATH_TOTAL = 200 + DEATH_EXTRA;

    /**
     * Ticks after the dragon went down: the eyes are shut at 124, three seconds later the body
     * catches fire and burns for twelve.
     */
    int BURN_START = 185, BURN_TICKS = 240;

    /** The head hits the ground, for a dragon that fell and for one that stood. */
    int HEAD_HIT_CRASH = 14, HEAD_HIT_STAND = 63;

    static int deathTicks(EnderDragon d) {
        return d instanceof DragonAccess r ? r.eygarsDragon$deathTicks() : d.dragonDeathTime;
    }
}
