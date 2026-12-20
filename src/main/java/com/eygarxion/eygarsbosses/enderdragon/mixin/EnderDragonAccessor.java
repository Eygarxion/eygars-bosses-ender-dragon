package com.eygarxion.eygarsbosses.enderdragon.mixin;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EnderDragon.class)
public interface EnderDragonAccessor {
    @Accessor("dragonFight")
    EndDragonFight eygarsDragon$getFight();

    @Accessor("dragonFight")
    void eygarsDragon$setFight(EndDragonFight fight);

    /** vanilla crystal healing */
    @Invoker("checkCrystals")
    void eygarsDragon$checkCrystals();

    @Invoker("reallyHurt")
    boolean eygarsDragon$reallyHurt(net.minecraft.world.damagesource.DamageSource src, float amount);
}
