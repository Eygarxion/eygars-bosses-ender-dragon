package com.eygarxion.eygarsbosses.enderdragon;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import java.util.function.Consumer;

/** Side bridge: client code installs its hooks here, so common code never loads client classes. */
public final class ClientHooks {
    private ClientHooks() {}

    /** per-tick client effects of a dragon (particles, sounds, camera shake); null on a dedicated server */
    public static Consumer<EnderDragon> dragonTick = null;
}
