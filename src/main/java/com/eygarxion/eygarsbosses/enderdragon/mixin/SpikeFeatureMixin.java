package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.world.EndIsland;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** The End's towers are ours: the list (used by world gen AND by the dragon fight when it
 *  respawns crystals / rebuilds the towers) and the builder (claw spires). */
@Mixin(SpikeFeature.class)
public abstract class SpikeFeatureMixin {
    @Inject(method = "getSpikesForLevel", at = @At("HEAD"), cancellable = true)
    private static void eygarsDragon$spikes(WorldGenLevel level, CallbackInfoReturnable<List<SpikeFeature.EndSpike>> cir) {
        if (EndIsland.enabled()) cir.setReturnValue(EndIsland.spikes());
    }

    @Inject(method = "placeSpike", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$placeSpike(ServerLevelAccessor level, RandomSource random, SpikeConfiguration config, SpikeFeature.EndSpike spike, CallbackInfo ci) {
        if (!EndIsland.enabled()) return;
        EndIsland.placeSpire(level, random, config, spike);
        ci.cancel();
    }
}
