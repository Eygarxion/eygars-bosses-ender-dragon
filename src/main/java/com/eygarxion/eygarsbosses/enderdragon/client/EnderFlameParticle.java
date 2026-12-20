package com.eygarxion.eygarsbosses.enderdragon.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public class EnderFlameParticle extends TextureSheetParticle {
    private final float baseSize;

    protected EnderFlameParticle(
            ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        super(level, x, y, z, vx, vy, vz);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.friction = 0.92f;
        this.gravity = -0.02f;
        this.lifetime = 10 + random.nextInt(14);
        this.baseSize = 0.25f + random.nextFloat() * 0.45f;
        this.quadSize = baseSize;
        this.hasPhysics = false;
        this.roll = random.nextFloat() * Mth.TWO_PI;
        this.oRoll = roll;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @Override
    public float getQuadSize(float pt) {
        float k = (age + pt) / lifetime;
        return baseSize * (k < 0.25f ? 0.6f + 1.6f * k : 1.0f - 0.7f * (k - 0.25f) / 0.75f) * 2.2f;
    }

    @Override
    public int getLightColor(float pt) {
        return 0xF000F0;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = roll;
        this.roll += 0.05f;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
                SimpleParticleType type,
                ClientLevel level,
                double x,
                double y,
                double z,
                double vx,
                double vy,
                double vz) {
            EnderFlameParticle p = new EnderFlameParticle(level, x, y, z, vx, vy, vz);
            p.pickSprite(sprites);
            return p;
        }
    }
}
