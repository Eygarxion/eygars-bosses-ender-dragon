package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class DragonGeoModel extends GeoModel<DragonAnimatable> {
    static final ResourceLocation MODEL = EygarsEnderDragon.id("geo/ender_dragon.geo.json");
    static final ResourceLocation TEXTURE = EygarsEnderDragon.id("textures/entity/ender_dragon.png");
    static final ResourceLocation ANIMS = EygarsEnderDragon.id("animations/ender_dragon.animation.json");

    @Override public ResourceLocation getModelResource(DragonAnimatable a) { return MODEL; }
    @Override public ResourceLocation getTextureResource(DragonAnimatable a) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(DragonAnimatable a) { return ANIMS; }

    /** cutout (wing membrane shapes come from texture alpha) with back-face culling:
     *  the zero-thickness membranes have separate top/bottom faces */
    @Override
    public RenderType getRenderType(DragonAnimatable a, ResourceLocation tex) {
        return RenderType.entityCutout(tex);
    }

    @Override
    public void setCustomAnimations(DragonAnimatable animatable, long instanceId, AnimationState<DragonAnimatable> state) {
        DragonProcedural.apply(this, state);
    }
}
