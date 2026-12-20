package com.eygarxion.eygarsbosses.enderdragon.boss;

/** Duck interface implemented on EnderDragon by EnderDragonMixin. */
public interface DragonAccess {
    DragonBrain eygarsDragon$brain();

    /** death ticks including the extra hold for the burning corpse (vanilla dragonDeathTime pauses at 150) */
    int eygarsDragon$deathTicks();

    int DEATH_HOLD_AT = 150;
    int DEATH_EXTRA = 165;
    int DEATH_TOTAL = 200 + DEATH_EXTRA;

    static int deathTicks(net.minecraft.world.entity.boss.enderdragon.EnderDragon d) {
        return d instanceof DragonAccess r ? r.eygarsDragon$deathTicks() : d.dragonDeathTime;
    }
}
