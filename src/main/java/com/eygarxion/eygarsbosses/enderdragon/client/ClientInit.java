package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.ClientHooks;
import com.eygarxion.eygarsbosses.enderdragon.rig.AnimObserver;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientInit {
    private ClientInit() {}

    public static void init(IEventBus modBus, ModContainer container) {
        // the mod list's "Config" button opens NeoForge's configuration screen (texts come from the language files)
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ClientInit::renderers);
        modBus.addListener(ClientInit::particles);
        NeoForge.EVENT_BUS.addListener(DragonClientFx::onClientTick);
        NeoForge.EVENT_BUS.addListener(CameraShake::onClientTick);
        NeoForge.EVENT_BUS.addListener(CameraShake::onCamera);
        NeoForge.EVENT_BUS.addListener(BossBarRenderer::onBossProgress);
        NeoForge.EVENT_BUS.addListener(BossHitboxFrame::onFrame);
        ClientHooks.dragonTick = DragonClientFx::tick;
        AnimObserver.client = AnimObserverImpl::read;
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        // replaces vanilla's EnderDragonRenderer (the provider map is keyed by entity type)
        e.registerEntityRenderer(EntityType.ENDER_DRAGON, DragonRenderer::new);
        e.registerEntityRenderer(ModRegistry.ENDER_FIREBALL.get(), EnderFireballRenderer::new);
    }

    private static void particles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModRegistry.ENDER_FLAME.get(), EnderFlameParticle.Provider::new);
    }
}
