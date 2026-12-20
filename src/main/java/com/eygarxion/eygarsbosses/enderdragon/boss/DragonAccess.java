package com.eygarxion.eygarsbosses.enderdragon.boss;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public interface DragonAccess {
    DragonBrain eygarsDragon$brain();

    int eygarsDragon$deathTicks();

    int DEATH_HOLD_AT = 150;
    int DEATH_EXTRA = 165;
    int DEATH_TOTAL = 200 + DEATH_EXTRA;

    static int deathTicks(EnderDragon d) {
        return d instanceof DragonAccess r ? r.eygarsDragon$deathTicks() : d.dragonDeathTime;
    }
}
