package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;

import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    // Vanilla gets off at the first touch of the sneak key.
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$struggle(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (self.getVehicle() instanceof CrystalGuardian g)
            cir.setReturnValue(g.struggle(self, self.isShiftKeyDown()));
    }
}
