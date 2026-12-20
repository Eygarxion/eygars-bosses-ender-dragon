package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.world.EndIsland;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.network.chat.Component;
import java.util.UUID;

/** the dragon egg appears in the dragon's nest (it was guarding it), not on the exit portal */
@Mixin(EndDragonFight.class)
public abstract class EndDragonFightMixin {
    @Shadow @Final private ServerBossEvent dragonEvent;
    @Shadow private UUID dragonUUID;

    /** ultimate warning on the vanilla bar: "! Ender Dragon !" while the ultimate is prepared and poured */
    @Inject(method = "updateDragon", at = @At("TAIL"))
    private void eygarsDragon$ultTitle(EnderDragon d, CallbackInfo ci) {
        if (!com.eygarxion.eygarsbosses.enderdragon.DragonConfig.enabled() || !d.getUUID().equals(dragonUUID)) return;
        Component base = d.hasCustomName() ? d.getDisplayName() : Component.translatable("entity.minecraft.ender_dragon");
        boolean warn = ((com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess) d).eygarsDragon$brain().ultWarning();
        com.eygarxion.eygarsbosses.enderdragon.util.BossTitle.apply(dragonEvent, base, warn);
    }

    @Redirect(method = "setDragonKilled", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean eygarsDragon$eggInNest(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.DRAGON_EGG) && EndIsland.isOurIsland(level)) {
            BlockPos n = EndIsland.nest(level);
            // on the nest floor, clear of any debris lying there
            while (!level.getBlockState(n).isAir() && n.getY() < level.getMaxBuildHeight() - 1) n = n.above();
            return level.setBlockAndUpdate(n, state);
        }
        return level.setBlockAndUpdate(pos, state);
    }
}
