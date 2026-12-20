package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonHitboxes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * At the start of every frame (before the crosshair is resolved and before anything is drawn) the boss hitboxes are
 * rebuilt for that frame: interpolated position and animation time. So what you aim at, what F3+B shows and the
 * model on screen are the same moment.
 */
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
