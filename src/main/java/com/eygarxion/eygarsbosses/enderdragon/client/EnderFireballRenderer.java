package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.eygarxion.eygarsbosses.enderdragon.entity.EnderFireballEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import org.joml.Matrix4f;

public class EnderFireballRenderer extends EntityRenderer<EnderFireballEntity> {
    static final ResourceLocation TEX = EygarsEnderDragon.id("textures/entity/ender_fireball.png");

    public EnderFireballRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(
            EnderFireballEntity e,
            float yaw,
            float pt,
            PoseStack ps,
            MultiBufferSource buf,
            int light) {
        ps.pushPose();
        ps.translate(0, 0.5, 0);
        ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
        float t = e.tickCount + pt;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(TEX));
        for (int layer = 0; layer < 2; layer++) {
            ps.pushPose();
            float s = layer == 0 ? 2.4f + 0.25f * Mth.sin(t * 0.7f) : 1.4f;
            ps.mulPose(Axis.ZP.rotationDegrees((layer == 0 ? 1 : -1.6f) * t * 9f));
            ps.scale(s, s, s);
            Matrix4f m = ps.last().pose();
            int a = layer == 0 ? 210 : 255;
            v(vc, m, -0.5f, -0.5f, 0, 1, a);
            v(vc, m, 0.5f, -0.5f, 1, 1, a);
            v(vc, m, 0.5f, 0.5f, 1, 0, a);
            v(vc, m, -0.5f, 0.5f, 0, 0, a);
            ps.popPose();
        }
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    private static void v(
            VertexConsumer vc, Matrix4f m, float x, float y, float u, float v, int a) {
        vc.addVertex(m, x, y, 0)
                .setColor(255, 255, 255, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(EnderFireballEntity e) {
        return TEX;
    }
}
