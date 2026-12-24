package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.boss.Pinned;
import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin implements Pinned {
    @Unique private int eygarsDragon$pinned;

    @Override
    public void eygarsDragon$pin() {
        eygarsDragon$pinned = 3;
    }

    // There is no room to stand under the paw.
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$lieDown(CallbackInfo ci) {
        if (eygarsDragon$pinned <= 0) return;
        eygarsDragon$pinned--;
        ((Player) (Object) this).setPose(Pose.SWIMMING);
        ci.cancel();
    }

    // Vanilla gets off at the first touch of the sneak key.
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$struggle(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (self.getVehicle() instanceof CrystalGuardian g)
            cir.setReturnValue(g.struggle(self, self.isShiftKeyDown()));
    }
}
