package com.eygarxion.eygarsbosses.enderdragon;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonHitboxes;
import com.eygarxion.eygarsbosses.enderdragon.client.ClientInit;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;
import com.eygarxion.eygarsbosses.enderdragon.rig.Rig;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

import org.slf4j.Logger;

import java.util.concurrent.CompletableFuture;

@Mod(EygarsEnderDragon.MODID)
public final class EygarsEnderDragon {
    public static final String MODID = "eygars_ender_dragon";

    public static final String LEGACY_NAMESPACE = "returntonewbosses";

    public static final Logger LOG = LogUtils.getLogger();

    public EygarsEnderDragon(IEventBus modBus, ModContainer container) {
        DragonData.init();

        modBus.addListener(
                (FMLCommonSetupEvent e) ->
                        CompletableFuture.runAsync(
                                () -> Rig.get(DragonHitboxes.RIG, DragonHitboxes.ANIM_FILE)));
        ModRegistry.register(modBus);
        modBus.addListener(DragonConfig::onLoad);
        container.registerConfig(ModConfig.Type.COMMON, DragonConfig.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, DragonConfig.CLIENT_SPEC);
        NeoForge.EVENT_BUS.addListener(DragonCommands::register);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInit.init(modBus, container);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static ResourceLocation legacyId(String path) {
        return ResourceLocation.fromNamespaceAndPath(LEGACY_NAMESPACE, path);
    }
}
