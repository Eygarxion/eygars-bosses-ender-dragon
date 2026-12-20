package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonHitboxes;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

public final class BossHitboxFrame {
    private BossHitboxFrame() {}

    public static void onFrame(RenderFrameEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        float pt = Math.max(1e-4f, e.getPartialTick().getGameTimeDeltaPartialTick(true));
        for (Entity en : mc.level.entitiesForRendering()) {
            if (en instanceof DragonAccess d) {
                DragonHitboxes hb = d.eygarsDragon$brain().hitboxes();
                if (hb != null) hb.update(pt);
            }
        }
    }
}
