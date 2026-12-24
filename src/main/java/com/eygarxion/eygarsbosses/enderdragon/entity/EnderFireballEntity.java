package com.eygarxion.eygarsbosses.enderdragon.entity;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.block.EnderFireBlock;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class EnderFireballEntity extends AbstractHurtingProjectile {
    public EnderFireballEntity(EntityType<? extends EnderFireballEntity> type, Level level) {
        super(type, level);
    }

    public EnderFireballEntity(Level level, LivingEntity owner, Vec3 dir) {
        super(ModRegistry.ENDER_FIREBALL.get(), owner, dir, level);
        this.accelerationPower = 0.0;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected float getInertia() {
        return 1.0f;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ModRegistry.ENDER_FLAME.get();
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e)
                && !(e instanceof EnderDragon)
                && !(e instanceof EnderDragonPart)
                && !(e instanceof CrystalGuardian)
                && !(e instanceof EnderFireballEntity);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(
                                new DustParticleOptions(EnderFireBlock.PURPLE, 2.2f),
                                getX() + (random.nextDouble() - 0.5) * 0.8,
                                getY() + 0.5 + (random.nextDouble() - 0.5) * 0.8,
                                getZ() + (random.nextDouble() - 0.5) * 0.8,
                                0,
                                0,
                                0);
            }
            level().addParticle(ParticleTypes.PORTAL, getX(), getY() + 0.5, getZ(), 0, 0, 0);
        } else if (tickCount > 200) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide || isRemoved()) return;
        ServerLevel sl = (ServerLevel) level();
        Vec3 c = hit.getLocation();
        float dmg = (float) DragonConfig.d(DragonConfig.FIREBALL_DAMAGE, 12.0);
        Entity owner = getOwner();

        AABB box = new AABB(c, c).inflate(3.5);
        for (LivingEntity le :
                sl.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof EnderDragon))) {
            double d = le.position().add(0, le.getBbHeight() / 2, 0).distanceTo(c);
            float f = (float) Math.max(0.25, 1.0 - d / 4.0);
            if (hit instanceof EntityHitResult ehr && ehr.getEntity() == le) f = 1.0f;
            le.hurt(sl.damageSources().indirectMagic(this, owner), dmg * f);
        }

        BlockPos base = BlockPos.containing(c);
        for (int i = 0; i < 9; i++) {
            BlockPos p = base.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            for (int dy = 2; dy >= -2; dy--) {
                if (EnderFireBlock.tryPlace(sl, p.above(dy))) break;
            }
        }
        sl.sendParticles(ParticleTypes.DRAGON_BREATH, c.x, c.y + 0.4, c.z, 70, 1.4, 0.6, 1.4, 0.03);
        sl.sendParticles(
                new DustParticleOptions(EnderFireBlock.PURPLE, 3.0f),
                c.x,
                c.y + 0.5,
                c.z,
                40,
                1.2,
                0.8,
                1.2,
                0.0);
        sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
        sl.playSound(
                null,
                c.x,
                c.y,
                c.z,
                SoundEvents.DRAGON_FIREBALL_EXPLODE,
                SoundSource.HOSTILE,
                3.0f,
                0.8f + random.nextFloat() * 0.3f);
        discard();
    }
}
