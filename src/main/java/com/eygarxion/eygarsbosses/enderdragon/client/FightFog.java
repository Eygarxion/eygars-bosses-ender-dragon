package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.mojang.blaze3d.shaders.FogShape;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The boss bar fills the End with fog that ends after 96 blocks, less than this island is wide. */
final class FightFog {
    private FightFog() {}

    static void onFog(ViewportEvent.RenderFog e) {
        Minecraft mc = Minecraft.getInstance();
        if (!DragonConfig.enabled()
                || e.getType() != FogType.NONE
                || mc.level == null
                || mc.level.dimension() != Level.END
                || !mc.gui.getBossOverlay().shouldCreateWorldFog()) return;
        if (e.getCamera().getEntity() instanceof LivingEntity l
                && (l.hasEffect(MobEffects.BLINDNESS) || l.hasEffect(MobEffects.DARKNESS))) return;
        // closes before the last chunks do, or the island ends in a straight line
        float seen = mc.gameRenderer.getRenderDistance() - 12;
        float end = Math.min(seen, DragonConfig.ci(DragonConfig.FOG_DISTANCE, 288));
        e.setNearPlaneDistance(end * 0.35f);
        e.setFarPlaneDistance(end);
        e.setFogShape(FogShape.CYLINDER);
        e.setCanceled(true);
    }
}
