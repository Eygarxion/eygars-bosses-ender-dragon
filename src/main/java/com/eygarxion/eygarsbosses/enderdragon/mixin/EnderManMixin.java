package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.EnderMan;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderMan.class)
public abstract class EnderManMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$neverTheDragon(LivingEntity target, CallbackInfo ci) {
        if (target instanceof EnderDragon && DragonConfig.enabled()) ci.cancel();
    }
}
