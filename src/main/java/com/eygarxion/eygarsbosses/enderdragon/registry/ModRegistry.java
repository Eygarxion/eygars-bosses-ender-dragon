package com.eygarxion.eygarsbosses.enderdragon.registry;

import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.eygarxion.eygarsbosses.enderdragon.block.EnderFireBlock;
import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;
import com.eygarxion.eygarsbosses.enderdragon.entity.EnderFireballEntity;
import com.eygarxion.eygarsbosses.enderdragon.world.DragonArenaFeature;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    private ModRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(EygarsEnderDragon.MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, EygarsEnderDragon.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, EygarsEnderDragon.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EygarsEnderDragon.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ENDER_FLAME =
            PARTICLES.register("ender_flame", () -> new SimpleParticleType(false) {});

    public static final DeferredHolder<Feature<?>, DragonArenaFeature> DRAGON_ARENA =
            FEATURES.register(
                    "dragon_arena", () -> new DragonArenaFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredBlock<EnderFireBlock> ENDER_FIRE =
            BLOCKS.register(
                    "ender_fire",
                    () ->
                            new EnderFireBlock(
                                    BlockBehaviour.Properties.of()
                                            .mapColor(MapColor.COLOR_PURPLE)
                                            .replaceable()
                                            .noCollission()
                                            .instabreak()
                                            .lightLevel(s -> 13)
                                            .sound(SoundType.WOOL)
                                            .pushReaction(PushReaction.DESTROY)
                                            .noLootTable()));

    public static final DeferredHolder<EntityType<?>, EntityType<EnderFireballEntity>>
            ENDER_FIREBALL =
                    ENTITIES.register(
                            "ender_fireball",
                            () ->
                                    EntityType.Builder.<EnderFireballEntity>of(
                                                    EnderFireballEntity::new, MobCategory.MISC)
                                            .sized(1.0f, 1.0f)
                                            .clientTrackingRange(10)
                                            .updateInterval(1)
                                            .build("ender_fireball"));

    public static final DeferredHolder<EntityType<?>, EntityType<CrystalGuardian>>
            CRYSTAL_GUARDIAN =
                    ENTITIES.register(
                            "crystal_guardian",
                            () ->
                                    EntityType.Builder.<CrystalGuardian>of(
                                                    CrystalGuardian::new, MobCategory.MONSTER)
                                            .sized(1.9f, 1.9f)
                                            .eyeHeight(1.7f)
                                            .fireImmune()
                                            .clientTrackingRange(10)
                                            .updateInterval(1)
                                            .build("crystal_guardian"));

    public static void register(IEventBus modBus) {
        // Blocks and entities saved under the old returntonewbosses namespace load as ours.
        BLOCKS.addAlias(
                EygarsEnderDragon.legacyId("ender_fire"), EygarsEnderDragon.id("ender_fire"));
        ENTITIES.addAlias(
                EygarsEnderDragon.legacyId("ender_fireball"),
                EygarsEnderDragon.id("ender_fireball"));
        modBus.addListener(
                (EntityAttributeCreationEvent e) ->
                        e.put(CRYSTAL_GUARDIAN.get(), CrystalGuardian.attributes().build()));
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        PARTICLES.register(modBus);
        FEATURES.register(modBus);
    }
}
