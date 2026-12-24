package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.texture.AutoGlowingTexture;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class GuardianRenderer extends GeoEntityRenderer<CrystalGuardian> {
    static final class Model extends GeoModel<CrystalGuardian> {
        static final ResourceLocation GEO = EygarsEnderDragon.id("geo/crystal_guardian.geo.json"),
                TEXTURE = EygarsEnderDragon.id("textures/entity/crystal_guardian.png"),
                CLIPS = EygarsEnderDragon.id("animations/crystal_guardian.animation.json");

        @Override
        public ResourceLocation getModelResource(CrystalGuardian g) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(CrystalGuardian g) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(CrystalGuardian g) {
            return CLIPS;
        }

        @Override
        public void setCustomAnimations(
                CrystalGuardian g, long id, AnimationState<CrystalGuardian> s) {
            GeoBone body = getAnimationProcessor().getBone("body");
            if (body == null) return;
            float pt = s.getPartialTick(), r = Mth.DEG_TO_RAD;
            float pitch = Mth.lerp(pt, g.pitchO, g.pitch) * r;
            body.setRotX(body.getRotX() + pitch);
            body.setRotZ(body.getRotZ() - Mth.lerp(pt, g.leanO, g.lean) * r);
            // The head stays more level than the body.
            GeoBone head = getAnimationProcessor().getBone("head");
            if (head != null) head.setRotX(head.getRotX() - pitch * 0.4f);
        }
    }

    public GuardianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        withScale(CrystalGuardian.SIZE);
        shadowRadius = 1.6f;
        addRenderLayer(
                new AutoGlowingGeoLayer<>(this) {
                    @Override
                    protected RenderType getRenderType(CrystalGuardian g, MultiBufferSource buf) {
                        return GlowType.OF.apply(
                                AutoGlowingTexture.getEmissiveResource(getTextureResource(g)));
                    }
                });
    }

    @Override
    public RenderType getRenderType(
            CrystalGuardian g, ResourceLocation tex, MultiBufferSource buf, float pt) {
        return RenderType.entityCutoutNoCull(tex);
    }

    @Override
    protected float getDeathMaxRotation(CrystalGuardian g) {
        return 0;
    }

    // The wings reach far outside the hitbox.
    @Override
    public boolean shouldRender(CrystalGuardian g, Frustum f, double x, double y, double z) {
        return g.shouldRender(x, y, z) && f.isVisible(g.getBoundingBox().inflate(7, 5, 7));
    }
}
