package com.eygarxion.eygarsbosses.enderdragon.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.boss.EnderDragonPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** lets the bigger dragon have bigger hitbox parts */
@Mixin(EnderDragonPart.class)
public interface EnderDragonPartAccessor {
    @Mutable
    @Accessor("size")
    void eygarsDragon$setSize(EntityDimensions size);
}
