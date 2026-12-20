package com.eygarxion.eygarsbosses.enderdragon;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import java.util.function.Consumer;

public final class ClientHooks {
    private ClientHooks() {}

    public static Consumer<EnderDragon> dragonTick = null;
}
