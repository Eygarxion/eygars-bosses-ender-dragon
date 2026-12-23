package com.eygarxion.eygarsbosses.enderdragon.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * GeckoLib's glow layer with one difference. The shader takes the fog out of the color and out of
 * the alpha, so with normal blending the eyes and wing veins lost their light twice and were darker
 * than the wing from 20 blocks on. Here it counts once.
 */
final class GlowType extends RenderStateShard {
    private GlowType() {
        super("", () -> {}, () -> {});
    }

    private static final TransparencyStateShard ONCE =
            new TransparencyStateShard(
                    "eygars_dragon_glow",
                    () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
                    },
                    () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    });

    static final Function<ResourceLocation, RenderType> OF =
            Util.memoize(
                    texture ->
                            RenderType.create(
                                    "eygars_dragon_glow",
                                    DefaultVertexFormat.NEW_ENTITY,
                                    VertexFormat.Mode.QUADS,
                                    1536,
                                    false,
                                    true,
                                    RenderType.CompositeState.builder()
                                            .setShaderState(
                                                    RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                                            .setTextureState(
                                                    new TextureStateShard(texture, false, false))
                                            .setTransparencyState(ONCE)
                                            .setOverlayState(OVERLAY)
                                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                                            .createCompositeState(false)));
}
