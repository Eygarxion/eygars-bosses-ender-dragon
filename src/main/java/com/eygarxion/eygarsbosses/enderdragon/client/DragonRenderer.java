package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;
import com.eygarxion.eygarsbosses.enderdragon.mixin.EnderDragonRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Vector3d;

import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.texture.AutoGlowingTexture;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

import java.util.HashMap;
import java.util.Map;

public class DragonRenderer extends GeoReplacedEntityRenderer<EnderDragon, DragonAnimatable> {
    static final ResourceLocation BEAM_TEX =
            EygarsEnderDragon.id("textures/entity/breath_beam.png");
    static final WingSkin SKIN = new WingSkin();
    private final EnderDragonRenderer vanilla;

    public static final Map<Integer, Vec3[]> MOUTH = new HashMap<>();

    public static final Map<Integer, Vec3> JET = new HashMap<>();

    public static final Map<Integer, Vec3[]> FEET = new HashMap<>();

    public DragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DragonGeoModel(), DragonAnimatable.INSTANCE);
        addRenderLayer(
                new AutoGlowingGeoLayer<>(this) {
                    @Override
                    protected RenderType getRenderType(DragonAnimatable a, MultiBufferSource buf) {
                        return GlowType.OF.apply(
                                AutoGlowingTexture.getEmissiveResource(getTextureResource(a)));
                    }

                    @Override
                    public void render(
                            PoseStack ps,
                            DragonAnimatable a,
                            BakedGeoModel model,
                            RenderType type,
                            MultiBufferSource buf,
                            VertexConsumer vc,
                            float pt,
                            int light,
                            int overlay) {
                        if (burn(pt) <= 0)
                            super.render(ps, a, model, type, buf, vc, pt, light, overlay);
                    }
                });
        float s = (float) DragonConfig.scale();
        withScale(s);
        this.shadowRadius = 3.2f * s / 1.6f;
        this.vanilla = new EnderDragonRenderer(ctx);
    }

    @Override
    protected float getDeathMaxRotation(DragonAnimatable animatable) {
        return 0f;
    }

    @Override
    public void renderRecursively(
            PoseStack ps,
            DragonAnimatable a,
            GeoBone bone,
            RenderType type,
            MultiBufferSource buf,
            VertexConsumer vc,
            boolean again,
            float pt,
            int light,
            int overlay,
            int color) {
        if (bone.getParent() == null) SKIN.draw(ps.last(), vc, light, overlay, color);
        super.renderRecursively(ps, a, bone, type, buf, vc, again, pt, light, overlay, color);
    }

    @Override
    public void renderCubesOfBone(
            PoseStack ps, GeoBone bone, VertexConsumer vc, int light, int overlay, int color) {
        if (!WingSkin.covers(bone)) super.renderCubesOfBone(ps, bone, vc, light, overlay, color);
    }

    @Override
    public boolean shouldRender(EnderDragon e, Frustum frustum, double x, double y, double z) {
        // The breath reaches far outside the body, keep drawing while it runs.
        if (e.getEntityData().get(DragonData.JET).y > DragonData.JET_NONE + 1) return true;
        double r = 34.0 * DragonConfig.scale() / 1.6;
        return frustum.isVisible(e.getBoundingBox().inflate(r, r * 0.6, r).expandTowards(0, -6, 0));
    }

    @Override
    public Color getRenderColor(DragonAnimatable a, float pt, int light) {
        if (burn(pt) > 0) return Color.ofRGBA(1f, 1f, 1f, 1f);
        EnderDragon e = this.currentEntity;
        int dt = e == null ? 0 : (int) DragonProcedural.deathClock(e, 0f);
        int from = DragonAccess.BURN_START - 45;
        if (e == null || dt <= from) return super.getRenderColor(a, pt, light);
        float k = Mth.clamp((dt + pt - from) / 150f, 0f, 0.2f);
        return Color.ofRGBA(1f - 0.62f * k, 1f - 0.68f * k, 1f - 0.55f * k, 1f);
    }

    @Override
    public boolean shouldShowName(EnderDragon e) {
        return false;
    }

    @Override
    public void render(
            EnderDragon e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (!DragonConfig.enabled()) {
            vanilla.render(e, yaw, pt, ps, buf, light);
            return;
        }
        AnimObserverImpl.drawn(e);
        HitboxDebug.draw(e, ps, buf);
        super.render(e, yaw, pt, ps, buf, light);
        float s = (float) DragonConfig.scale();
        Vec3 pos =
                new Vec3(
                        Mth.lerp(pt, e.xo, e.getX()),
                        Mth.lerp(pt, e.yo, e.getY()),
                        Mth.lerp(pt, e.zo, e.getZ()));
        captureBones(e);
        float bodyH = 66f / 16f * s;

        if (e.nearestCrystal != null) {
            ps.pushPose();
            ps.translate(0, bodyH, 0);
            float x = (float) (e.nearestCrystal.getX() - pos.x);
            float y = (float) (e.nearestCrystal.getY() - pos.y - bodyH);
            float z = (float) (e.nearestCrystal.getZ() - pos.z);
            EnderDragonRenderer.renderCrystalBeams(
                    x,
                    y + EndCrystalRenderer.getY(e.nearestCrystal, pt),
                    z,
                    pt,
                    e.tickCount,
                    ps,
                    buf,
                    light);
            ps.popPose();
        }

        float clock = DragonProcedural.deathClock(e, pt) - DragonAccess.BURN_START;
        if (clock > 0) {
            float prog = clock / (DragonAccess.DEATH_TOTAL - DragonAccess.BURN_START);
            ps.pushPose();
            ps.translate(0, 30f / 16f * s, 0);
            ps.scale(s / 1.4f, s / 1.4f, s / 1.4f);
            EnderDragonRendererInvoker.eygarsDragon$renderRays(
                    ps, prog, buf.getBuffer(RenderType.dragonRays()));
            EnderDragonRendererInvoker.eygarsDragon$renderRays(
                    ps, prog, buf.getBuffer(RenderType.dragonRaysDepth()));
            ps.popPose();
        }

        int act = DragonData.id(e.getEntityData().get(DragonData.ACTION));
        int st = DragonData.id(e.getEntityData().get(DragonData.STATE));
        Vec3[] m = MOUTH.get(e.getId());
        Vec3 jet = JET.get(e.getId());
        if (m != null && jet != null) {
            if (st == DragonData.ULT_FIRE) renderBreath(e, m[0], jet, pos, pt, ps, buf, 2.6f);
            else if (act == DragonData.BREATH_FIRE || act == DragonData.STRAFE_FIRE)
                renderBreath(e, m[0], jet, pos, pt, ps, buf, 1f);
        }
    }

    private void captureBones(EnderDragon e) {
        String[] feet = {"fleg_foot_r", "fleg_foot_l", "hleg_foot_r", "hleg_foot_l"};
        Vec3[] fp = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            GeoBone b = getGeoModel().getAnimationProcessor().getBone(feet[i]);
            if (b == null) return;
            Vector3d w = b.getWorldPosition();
            fp[i] = new Vec3(w.x, w.y, w.z);
        }
        FEET.put(e.getId(), fp);
    }

    private void renderBreath(
            EnderDragon e,
            Vec3 tip,
            Vec3 to,
            Vec3 pos,
            float pt,
            PoseStack ps,
            MultiBufferSource buf,
            float width) {
        Vec3 dir = to.subtract(tip);
        float len = (float) dir.length();
        if (len < 0.3f) return;
        dir = dir.scale(1.0 / len);
        float t = (e.tickCount + pt);
        ps.pushPose();
        ps.translate(tip.x - pos.x, tip.y - pos.y, tip.z - pos.z);

        float yaw = (float) Math.atan2(dir.x, dir.z);
        float pitch = (float) Math.asin(-dir.y);
        ps.mulPose(Axis.YP.rotation(yaw));
        ps.mulPose(Axis.XP.rotation(pitch));
        float sc = Math.max(1f, (float) DragonConfig.scale() / 1.6f);

        float[][] layers =
                width > 1f
                        ? new float[][] {
                            {0.9f, 6.5f, 0.55f, 0.04f, -0.16f},
                            {0.6f, 3.6f, 0.85f, 0.07f, -0.26f},
                            {0.3f, 1.4f, 1.0f, -0.05f, -0.34f}
                        }
                        : new float[][] {
                            {0.35f, 2.4f, 0.6f, 0.04f, -0.18f}, {0.18f, 1.0f, 1.0f, -0.05f, -0.3f}
                        };
        for (float[] L : layers) {
            VertexConsumer vc =
                    buf.getBuffer(
                            RenderType.energySwirl(BEAM_TEX, (t * L[3]) % 1f, (t * L[4]) % 1f));
            cone(
                    ps.last().pose(),
                    vc,
                    L[0] * width,
                    L[1] * sc * (width > 1f ? 1f : 1f),
                    len,
                    L[2],
                    12,
                    t);
        }
        ps.popPose();
    }

    private static void cone(
            Matrix4f m,
            VertexConsumer vc,
            float r0,
            float r1,
            float len,
            float bright,
            int sides,
            float t) {
        int segs = 8;
        for (int k = 0; k < segs; k++) {
            float z0 = len * k / segs, z1 = len * (k + 1) / segs;
            float f0 = (float) k / segs, f1 = (float) (k + 1) / segs;
            float ra = r0 + (r1 - r0) * (float) Math.sqrt(f0),
                    rb = r0 + (r1 - r0) * (float) Math.sqrt(f1);
            ra *= 1f + 0.08f * Mth.sin(t * 0.9f + k);
            rb *= 1f + 0.08f * Mth.sin(t * 0.9f + k + 1);
            int a0 = (int) (255 * bright * (1f - f0 * 0.75f)),
                    a1 = (int) (255 * bright * (1f - f1 * 0.75f));
            for (int i = 0; i < sides; i++) {
                float t0 = Mth.TWO_PI * i / sides, t1 = Mth.TWO_PI * (i + 1) / sides;
                float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
                float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
                vtx(vc, m, ra * c0, ra * s0, z0, u0, z0 / 6f, a0);
                vtx(vc, m, ra * c1, ra * s1, z0, u1, z0 / 6f, a0);
                vtx(vc, m, rb * c1, rb * s1, z1, u1, z1 / 6f, a1);
                vtx(vc, m, rb * c0, rb * s0, z1, u0, z1 / 6f, a1);
            }
        }
    }

    private static void vtx(
            VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int a) {
        vc.addVertex(m, x, y, z)
                .setColor(a, a, a, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(0, 1, 0);
    }

    float burn(float pt) {
        EnderDragon e = this.currentEntity;
        if (e == null) return 0f;
        return Math.min(0.999f, DragonProcedural.burnProgress(e, pt));
    }

    @Override
    public ResourceLocation getTextureLocation(DragonAnimatable a) {
        float p = burn(0f);
        if (p > 0) {
            ResourceLocation t = CorpseTexture.at(p);
            if (t != null) return t;
        }
        return super.getTextureLocation(a);
    }
}
