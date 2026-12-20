package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.rig.HitShape;
import com.eygarxion.eygarsbosses.enderdragon.rig.HitShapeHolder;
import net.minecraft.world.entity.boss.EnderDragonPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** gives every dragon part its exact (animated) shape */
@Mixin(EnderDragonPart.class)
public abstract class EnderDragonPartMixin implements HitShapeHolder {
    @Unique private final HitShape eygarsDragon$shape = new HitShape();

    @Override
    public HitShape eygarsDragon$shape() {
        return eygarsDragon$shape;
    }
}
