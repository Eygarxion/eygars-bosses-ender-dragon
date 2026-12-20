package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reuse vanilla's death light rays */
@Mixin(EnderDragonRenderer.class)
public interface EnderDragonRendererInvoker {
    @Invoker("renderRays")
    static void eygarsDragon$renderRays(PoseStack poseStack, float progress, VertexConsumer buffer) {
        throw new AssertionError();
    }
}
