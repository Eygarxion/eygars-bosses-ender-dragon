package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.world.EndIsland;
import com.eygarxion.eygarsbosses.enderdragon.world.IslandShape;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
public abstract class EndPortalBlockMixin {
    @Redirect(
            method = "getPortalDestination",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/feature/EndPlatformFeature;createEndPlatform(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Z)V"))
    private void eygarsDragon$platform(ServerLevelAccessor level, BlockPos pos, boolean drop) {
        if (EndIsland.hasDais(level)) {
            EndPlatformFeature.createEndPlatform(
                    level,
                    new BlockPos(IslandShape.DAIS_X, IslandShape.DAIS_Y + 1, IslandShape.DAIS_Z),
                    false);
        } else {
            EndPlatformFeature.createEndPlatform(level, pos, drop);
        }
    }

    @Inject(method = "getPortalDestination", at = @At("RETURN"), cancellable = true)
    private void eygarsDragon$arrive(
            ServerLevel from,
            Entity entity,
            BlockPos portal,
            CallbackInfoReturnable<DimensionTransition> cir) {
        DimensionTransition t = cir.getReturnValue();
        if (t == null || t.newLevel().dimension() != Level.END || !EndIsland.hasDais(t.newLevel()))
            return;
        Vec3 p =
                new Vec3(
                        IslandShape.DAIS_X + 0.5, IslandShape.DAIS_Y + 1, IslandShape.DAIS_Z + 0.5);
        cir.setReturnValue(
                new DimensionTransition(
                        t.newLevel(), p, t.speed(), 180.0f, 0.0f, t.postDimensionTransition()));
    }
}
