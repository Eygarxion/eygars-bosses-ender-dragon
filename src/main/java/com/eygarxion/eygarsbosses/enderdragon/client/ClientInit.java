package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.ClientHooks;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;
import com.eygarxion.eygarsbosses.enderdragon.rig.AnimObserver;

import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientInit {
    private ClientInit() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ClientInit::renderers);
        modBus.addListener(ClientInit::particles);
        NeoForge.EVENT_BUS.addListener(DragonClientFx::onClientTick);
        NeoForge.EVENT_BUS.addListener(CameraShake::onClientTick);
        NeoForge.EVENT_BUS.addListener(CameraShake::onCamera);
        NeoForge.EVENT_BUS.addListener(FightFog::onFog);
        NeoForge.EVENT_BUS.addListener(BossBarRenderer::onBossProgress);
        NeoForge.EVENT_BUS.addListener(BossHitboxFrame::onFrame);
        NeoForge.EVENT_BUS.addListener(ClientInit::onLogout);
        ClientHooks.dragonTick = DragonClientFx::tick;
        AnimObserver.client = AnimObserverImpl::read;
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(EntityType.ENDER_DRAGON, DragonRenderer::new);
        e.registerEntityRenderer(ModRegistry.ENDER_FIREBALL.get(), EnderFireballRenderer::new);
        e.registerEntityRenderer(ModRegistry.CRYSTAL_GUARDIAN.get(), GuardianRenderer::new);
    }

    private static void particles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModRegistry.ENDER_FLAME.get(), EnderFlameParticle.Provider::new);
    }

    // Entity ids start over in the next world, so per-entity state must not outlive this one.
    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        DragonClientFx.TRACK.clear();
        DragonRenderer.MOUTH.clear();
        DragonRenderer.JET.clear();
        DragonRenderer.FEET.clear();
        DragonProcedural.SMOOTH.clear();
        DragonProcedural.BURNING.clear();
        DragonProcedural.DECAY_SEEN.clear();
        AnimObserverImpl.DRAWN.clear();
        BossBarRenderer.LAG.clear();
        CameraShake.RINGS.clear();
    }
}
