package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.util.BossTitle;
import com.eygarxion.eygarsbosses.enderdragon.world.EndIsland;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.end.EndDragonFight;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(EndDragonFight.class)
public abstract class EndDragonFightMixin {
    @Shadow @Final private ServerBossEvent dragonEvent;
    @Shadow private UUID dragonUUID;

    @Inject(method = "updateDragon", at = @At("TAIL"))
    private void eygarsDragon$ultTitle(EnderDragon d, CallbackInfo ci) {
        if (!DragonConfig.enabled() || !d.getUUID().equals(dragonUUID)) return;
        Component base =
                d.hasCustomName()
                        ? d.getDisplayName()
                        : Component.translatable("entity.minecraft.ender_dragon");
        boolean warn = ((DragonAccess) d).eygarsDragon$brain().ultWarning();
        BossTitle.apply(dragonEvent, base, warn);
    }

    @Redirect(
            method = "setDragonKilled",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean eygarsDragon$eggInNest(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.DRAGON_EGG) && EndIsland.isOurIsland(level)) {
            BlockPos n = EndIsland.nest(level);

            while (!level.getBlockState(n).isAir() && n.getY() < level.getMaxBuildHeight() - 1)
                n = n.above();
            return level.setBlockAndUpdate(n, state);
        }
        return level.setBlockAndUpdate(pos, state);
    }
}
