package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.block.EnderFireBlock;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonBrain;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonPoses;
import com.eygarxion.eygarsbosses.enderdragon.boss.Pinned;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DragonClientFx {
    private DragonClientFx() {}

    static final class Track {
        int state = -1, action = -1;
        int stateT, actionT;
        double walk = Double.NaN;
    }

    // when a foot comes down in the walk clip: hind left, fore left, hind right, fore right
    private static final double[] STEPS = {0.0, 0.2, 0.5, 0.7};
    private static final int[] STEP_FEET = {3, 1, 2, 0};

    static final Map<Integer, Track> TRACK = new HashMap<>();
    static final Vector3f PURPLE = EnderFireBlock.PURPLE;
    static final Vector3f PURPLE_HOT = new Vector3f(1.0f, 0.62f, 1.0f);

    static void burnFx(EnderDragon d) {
        List<Vec3> pts = DragonProcedural.BURNING.get(d.getId());
        if (pts == null || pts.isEmpty()) return;
        Level lv = d.level();
        RandomSource r = d.getRandom();
        int amt = DragonConfig.ci(DragonConfig.PARTICLE_AMOUNT, 1);
        for (Vec3 p : pts) {
            for (int i = 0; i < 1 + amt; i++) {
                double ox = r.nextGaussian() * 0.6,
                        oy = r.nextGaussian() * 0.4,
                        oz = r.nextGaussian() * 0.6;
                lv.addParticle(
                        ModRegistry.ENDER_FLAME.get(),
                        p.x + ox,
                        p.y + oy,
                        p.z + oz,
                        0,
                        0.04 + r.nextDouble() * 0.05,
                        0);
            }
            if (r.nextInt(2) == 0)
                lv.addParticle(ParticleTypes.LARGE_SMOKE, p.x, p.y + 0.3, p.z, 0, 0.06, 0);
            for (int i = 0; i < 2; i++)
                lv.addParticle(
                        ParticleTypes.WHITE_ASH,
                        p.x + r.nextGaussian(),
                        p.y + r.nextDouble(),
                        p.z + r.nextGaussian(),
                        0,
                        0.02,
                        0);
            if (r.nextInt(5) == 0)
                lv.addParticle(
                        new DustParticleOptions(PURPLE_HOT, 1.4f),
                        p.x,
                        p.y,
                        p.z,
                        r.nextGaussian() * 0.1,
                        0.1,
                        r.nextGaussian() * 0.1);
        }
        if (d.tickCount % 12 == 0) local(d, SoundEvents.FIRE_AMBIENT, 2.5f, 0.6f);
    }

    public static void tick(EnderDragon d) {
        burnFx(d);

        if (d.dragonDeathTime > 0) headHit(d);
        Track tr = TRACK.computeIfAbsent(d.getId(), k -> new Track());
        int sp = d.getEntityData().get(DragonData.STATE),
                ap = d.getEntityData().get(DragonData.ACTION);
        if (sp != tr.state) {
            tr.state = sp;
            tr.stateT = 0;
        } else tr.stateT++;
        if (ap != tr.action) {
            tr.action = ap;
            tr.actionT = 0;
        } else tr.actionT++;
        int st = DragonData.id(sp), act = DragonData.id(ap);
        int t = tr.stateT, at = tr.actionT;
        carry(d, act, at);
        Level lv = d.level();
        RandomSource r = d.getRandom();
        double s = DragonConfig.scale() / 1.6;
        int amt = DragonConfig.ci(DragonConfig.PARTICLE_AMOUNT, 1);

        switch (st) {
            case DragonData.SLEEP -> {
                if (d.tickCount % 50 == 0) breathPuff(d, 3);
            }
            case DragonData.WAKE -> {
                if ((t == 50 || t == 58 || t == 74 || t == 83)) dustAround(d, 4.5 * s, 5, 0.4);
            }
            case DragonData.ROAR -> {
                if (t == 16) shakeAt(d, 1.0f);
                if (t > 16 && t < 46) roarBreath(d, amt);
            }
            case DragonData.TAKEOFF -> {
                if (t == 18) {
                    shakeAt(d, 0.8f);
                    dustRing(d.position(), 9 * s, 70 * (amt + 1));
                    CameraShake.ring(d.position(), 14 * s, 14);
                }
                if (t == 9) local(d, SoundEvents.ENDER_DRAGON_FLAP, 5f, 0.7f);
            }
            case DragonData.LAND -> {
                if (t == 17) {
                    shakeAt(d, 0.9f);
                    dustRing(d.position(), 8 * s, 60 * (amt + 1));
                    CameraShake.ring(d.position(), 11 * s, 12);
                }
            }
            case DragonData.FLY -> {
                if (t % 30 == 0)
                    local(d, SoundEvents.ENDER_DRAGON_FLAP, 4f, 0.75f + r.nextFloat() * 0.1f);
            }
            case DragonData.HOVER, DragonData.ULT_END -> {
                if (t % 22 == 0) local(d, SoundEvents.ENDER_DRAGON_FLAP, 4.5f, 0.7f);
                if (t % 22 == 2) downwash(d, s, amt);
            }
            case DragonData.ULT_RISE -> {
                if (t % 18 == 0) {
                    local(d, SoundEvents.ENDER_DRAGON_FLAP, 6f, 0.55f);
                    shakeAt(d, 0.3f);
                }
                if (t % 18 == 2) downwash(d, s, amt + 1);
            }
            case DragonData.ULT_CHARGE -> {
                if (t % 18 == 0) local(d, SoundEvents.ENDER_DRAGON_FLAP, 6f, 0.55f);
                if (t < 112) {
                    chargeFx(d, (int) (t * 0.45f), amt + 1);
                    ultSwirl(d, t, amt);
                    CameraShake.add(0.04f + 0.2f * Math.min(1f, t / 110f));
                }
                if (t == 112) {
                    shakeAt(d, 2.0f);
                    double gy = DragonBrain.groundAt(lv, d.getX(), d.getZ(), d.getY());
                    Vec3 g = new Vec3(d.getX(), Double.isNaN(gy) ? d.getY() - 30 : gy, d.getZ());
                    CameraShake.ring(g, 34 * s, 22);
                    CameraShake.ring(g, 20 * s, 14);
                    Vec3 c = d.position().add(0, 5 * s, 0);
                    for (int i = 0; i < 120 * (amt + 1); i++) {
                        Vec3 v =
                                new Vec3(r.nextGaussian(), r.nextGaussian() * 0.5, r.nextGaussian())
                                        .normalize()
                                        .scale(1.2 + r.nextDouble());
                        lv.addParticle(ModRegistry.ENDER_FLAME.get(), c.x, c.y, c.z, v.x, v.y, v.z);
                    }
                    for (int i = 0; i < 30; i++)
                        lv.addParticle(
                                ParticleTypes.EXPLOSION,
                                c.x + r.nextGaussian() * 4,
                                c.y + r.nextGaussian() * 3,
                                c.z + r.nextGaussian() * 4,
                                0,
                                0,
                                0);
                }
            }
            case DragonData.ULT_FIRE -> {
                if (t % 18 == 0) local(d, SoundEvents.ENDER_DRAGON_FLAP, 6f, 0.55f);
                streamFx(d, t, amt + 1, DragonConfig.d(DragonConfig.ULT_RANGE, 260.0));
                CameraShake.add(0.22f);
            }
            case DragonData.WALK -> {
                double was = tr.walk, now = tr.walk = AnimObserverImpl.walkPhase(d);
                for (int i = 0; i < 4; i++) {
                    double down = STEPS[i];
                    boolean over =
                            now >= was ? was < down && down <= now : down > was || down <= now;
                    if (!over || Double.isNaN(was + now)) continue;
                    shakeAt(d, 0.12f);
                    local(d, SoundEvents.RAVAGER_STEP, 2.2f, 0.45f + r.nextFloat() * 0.1f);
                    Vec3[] feet = DragonRenderer.FEET.get(d.getId());
                    if (feet == null) continue;
                    Vec3 f = feet[STEP_FEET[i]];
                    dustBurst(lv, new Vec3(f.x, d.getY(), f.z), 1.6 * s, 10 * (amt + 1));
                }
            }
            default -> {}
        }
        switch (act) {
            case DragonData.FIREBALL -> {
                if (at == 12) mouthBurst(d, 20);
            }
            case DragonData.BREATH_CHARGE -> chargeFx(d, at, amt);
            case DragonData.BREATH_FIRE ->
                    streamFx(d, at, amt, DragonConfig.d(DragonConfig.BREATH_RANGE, 26.0));
            case DragonData.STRAFE_FIRE -> streamFx(d, at, amt, 40.0);
            case DragonData.CLAW_R, DragonData.CLAW_L -> {
                if (at >= 13 && at <= 17) {
                    float[][] ctr =
                            act == DragonData.CLAW_R
                                    ? DragonPoses.TRACK_CLAW_R
                                    : DragonPoses.TRACK_CLAW_L;
                    Vec3 c =
                            DragonBrain.stretched(
                                    d,
                                    DragonBrain.modelToWorld(
                                            d, ctr[Math.min(at, ctr.length - 1)], d.getYRot()),
                                    DragonBrain.clawStretch());
                    lv.addParticle(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 0, 0, 0);
                    if (at == 14) shakeAt(d, 0.3f);
                }
            }
            case DragonData.PIN -> {
                if (at == 16) {
                    Vec3 c = DragonBrain.modelToWorld(d, DragonPoses.TRACK_PIN[16], d.getYRot());
                    shakeAt(d, 0.9f);
                    // around the paw, whoever lies under it should still see something
                    dustRing(new Vec3(c.x, d.getY(), c.z), 3.2 * s, 22 * (amt + 1));
                    CameraShake.ring(new Vec3(c.x, d.getY(), c.z), 5 * s, 10);
                    local(d, SoundEvents.ANVIL_LAND, 1.5f, 0.4f);
                }
                if (at > 16 && at < 46 && at % 10 == 6)
                    local(d, SoundEvents.RAVAGER_ATTACK, 2f, 0.5f);
            }
            case DragonData.BITE -> {
                if (at == 11) {
                    shakeAt(d, 0.35f);
                    local(d, SoundEvents.EVOKER_FANGS_ATTACK, 3f, 0.45f);
                }
            }
            case DragonData.GRAB -> {
                if (at > 9 && at < 41 && at % 9 == 4) {
                    shakeAt(d, 0.25f);
                    local(d, SoundEvents.RAVAGER_ROAR, 1.5f, 1.2f);
                }
                if (at == 52) shakeAt(d, 0.5f);
            }
            case DragonData.STOMP -> {
                if (at == 20) {
                    Vec3 foot =
                            DragonBrain.modelToWorld(d, new float[] {0f, 0f, -43f}, d.getYRot());
                    shakeAt(d, 1.2f);
                    dustBurst(lv, foot, 2.5 * s, 50 * (amt + 1));
                    CameraShake.ring(foot, DragonConfig.d(DragonConfig.STOMP_RADIUS, 11.0) * s, 14);
                }
            }
            case DragonData.TAIL_WHIP -> {
                if (at >= 13 && at <= 23) {
                    for (float[][] ttr :
                            new float[][][] {
                                DragonPoses.TRACK_TAIL_TIP, DragonPoses.TRACK_TAIL_7
                            }) {
                        Vec3 c =
                                DragonBrain.stretched(
                                        d,
                                        DragonBrain.modelToWorld(
                                                d, ttr[Math.min(at, ttr.length - 1)], d.getYRot()),
                                        DragonBrain.tailStretch());
                        lv.addParticle(ParticleTypes.SWEEP_ATTACK, c.x, c.y + 0.5, c.z, 0, 0, 0);
                        dustBurst(lv, new Vec3(c.x, d.getY(), c.z), 1.2 * s, 6 * (amt + 1));
                    }
                    if (at == 16) {
                        shakeAt(d, 0.5f);
                        local(d, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 3f, 0.4f);
                    }
                }
            }
            case DragonData.TAIL_SLAM -> {
                if (at == 22) {
                    Vec3 c =
                            DragonBrain.stretched(
                                    d,
                                    DragonBrain.modelToWorld(
                                            d, DragonPoses.TRACK_SLAM[22], d.getYRot()),
                                    DragonBrain.tailStretch());
                    Vec3 g = new Vec3(c.x, d.getY(), c.z);
                    shakeAt(d, 1.4f);
                    dustBurst(lv, g, 3.5 * s, 70 * (amt + 1));
                    CameraShake.ring(
                            g, DragonConfig.d(DragonConfig.STOMP_RADIUS, 11.0) * 1.15 * s, 16);
                    for (int i = 0; i < 12; i++)
                        lv.addParticle(
                                ParticleTypes.EXPLOSION,
                                g.x + r.nextGaussian() * 2,
                                g.y + 0.5,
                                g.z + r.nextGaussian() * 2,
                                0,
                                0,
                                0);
                }
            }
            case DragonData.GROUND_ROAR -> {
                if (at == 13) shakeAt(d, 1.0f);
                if (at > 13 && at < 44) roarBreath(d, amt);
            }
            default -> {}
        }
    }

    /** Whoever is in the jaws or under the paw goes where the model has them. */
    private static void carry(EnderDragon d, int act, int at) {
        var me = Minecraft.getInstance().player;
        if (me == null
                || d.getEntityData().get(DragonData.HELD) != me.getId()
                || d.dragonDeathTime > 0) return;
        Vec3 p;
        if (act == DragonData.PIN) {
            float[] paw = DragonPoses.TRACK_PIN[Math.min(at, DragonPoses.TRACK_PIN.length - 1)];
            p = DragonBrain.modelToWorld(d, paw, d.getYRot());
            p = new Vec3(p.x, d.getY(), p.z);
            ((Pinned) me).eygarsDragon$pin();
        } else {
            Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
            if (m == null) return;
            p = m[0].subtract(m[1].scale(0.9)).subtract(0, me.getBbHeight() * 0.5, 0);
        }
        me.setPos(p.x, p.y, p.z);
        me.setDeltaMovement(Vec3.ZERO);
        me.fallDistance = 0;
    }

    /** The head drops onto the ground and bounces once. */
    static void headHit(EnderDragon d) {
        int at =
                d.getEntityData().get(DragonData.CRASHED)
                        ? DragonAccess.HEAD_HIT_CRASH
                        : DragonAccess.HEAD_HIT_STAND;
        int t = DragonAccess.deathTicks(d);
        boolean first = t == at, second = t == at + 11;
        if (!first && !second) return;
        local(d, SoundEvents.GENERIC_EXPLODE.value(), first ? 2.2f : 0.9f, first ? 0.45f : 0.6f);
        if (first) local(d, SoundEvents.RAVAGER_STEP, 3f, 0.4f);
        shakeAt(d, first ? 0.7f : 0.25f);
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        Vec3 c = m == null ? d.position() : m[0].subtract(m[1].scale(2));
        double gy = DragonBrain.groundAt(d.level(), c.x, c.z, c.y + 2);
        if (!Double.isNaN(gy))
            dustBurst(
                    d.level(),
                    new Vec3(c.x, gy, c.z),
                    2.4 * DragonConfig.scale() / 1.6,
                    first ? 46 : 16);
    }

    static void local(EnderDragon d, SoundEvent ev, float vol, float pitch) {
        d.level()
                .playLocalSound(
                        d.getX(), d.getY(), d.getZ(), ev, SoundSource.HOSTILE, vol, pitch, false);
    }

    static void shakeAt(EnderDragon d, float strength) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        double dist = p.distanceTo(d);
        float f = (float) Math.max(0, 1.0 - dist / 70.0);
        CameraShake.add(strength * f * f);
    }

    static BlockState groundBlock(Level lv, Vec3 p) {
        BlockPos bp = BlockPos.containing(p.x, p.y - 0.5, p.z);
        BlockState bs = lv.getBlockState(bp);
        return bs.isAir() ? Blocks.END_STONE.defaultBlockState() : bs;
    }

    static void dustBurst(Level lv, Vec3 c, double r, int n) {
        BlockState bs = groundBlock(lv, c);
        RandomSource rnd = lv.random;
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, rr = rnd.nextDouble() * r;
            lv.addParticle(
                    new BlockParticleOption(ParticleTypes.BLOCK, bs),
                    c.x + Math.cos(a) * rr,
                    c.y + 0.1,
                    c.z + Math.sin(a) * rr,
                    Math.cos(a) * 0.3,
                    0.25 + rnd.nextDouble() * 0.3,
                    Math.sin(a) * 0.3);
            if (i % 3 == 0)
                lv.addParticle(
                        ParticleTypes.POOF,
                        c.x + Math.cos(a) * rr,
                        c.y + 0.3,
                        c.z + Math.sin(a) * rr,
                        Math.cos(a) * 0.12,
                        0.05,
                        Math.sin(a) * 0.12);
        }
    }

    static void dustRing(Vec3 c, double r, int n) {
        Level lv = Minecraft.getInstance().level;
        if (lv == null) return;
        BlockState bs = groundBlock(lv, c);
        for (int i = 0; i < n; i++) {
            double a = lv.random.nextDouble() * Math.PI * 2,
                    rr = r * (0.4 + lv.random.nextDouble() * 0.7);
            double gx = c.x + Math.cos(a) * rr, gz = c.z + Math.sin(a) * rr;
            double gy = DragonBrain.groundAt(lv, gx, gz, c.y + 3);
            if (Double.isNaN(gy)) continue;
            lv.addParticle(
                    new BlockParticleOption(ParticleTypes.BLOCK, bs),
                    gx,
                    gy + 0.1,
                    gz,
                    Math.cos(a) * 0.5,
                    0.3,
                    Math.sin(a) * 0.5);
            lv.addParticle(
                    ParticleTypes.CLOUD,
                    gx,
                    gy + 0.3,
                    gz,
                    Math.cos(a) * 0.25,
                    0.04,
                    Math.sin(a) * 0.25);
        }
    }

    static void dustAround(EnderDragon d, double r, int n, double up) {
        dustRing(d.position(), r, n);
    }

    static void downwash(EnderDragon d, double s, int amt) {
        double gy = DragonBrain.groundAt(d.level(), d.getX(), d.getZ(), d.getY());
        if (Double.isNaN(gy) || d.getY() - gy > 26) return;
        dustRing(new Vec3(d.getX(), gy, d.getZ()), 8 * s, 20 * (amt + 1));
    }

    static void breathPuff(EnderDragon d, int n) {
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        if (m == null) return;
        for (int i = 0; i < n; i++)
            d.level()
                    .addParticle(
                            ParticleTypes.DRAGON_BREATH,
                            m[0].x,
                            m[0].y,
                            m[0].z,
                            m[1].x * 0.03,
                            0.01,
                            m[1].z * 0.03);
    }

    static void mouthBurst(EnderDragon d, int n) {
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        if (m == null) return;
        RandomSource r = d.getRandom();
        for (int i = 0; i < n; i++) {
            Vec3 v =
                    m[1].scale(0.4 + r.nextDouble() * 0.4)
                            .add(
                                    r.nextGaussian() * 0.08,
                                    r.nextGaussian() * 0.08,
                                    r.nextGaussian() * 0.08);
            d.level()
                    .addParticle(
                            ModRegistry.ENDER_FLAME.get(), m[0].x, m[0].y, m[0].z, v.x, v.y, v.z);
            if (i % 3 == 0)
                d.level()
                        .addParticle(
                                ParticleTypes.LARGE_SMOKE,
                                m[0].x,
                                m[0].y,
                                m[0].z,
                                v.x * 0.5,
                                v.y * 0.5,
                                v.z * 0.5);
        }
    }

    static void roarBreath(EnderDragon d, int amt) {
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        if (m == null) return;
        RandomSource r = d.getRandom();
        for (int i = 0; i < 2 + amt * 2; i++) {
            Vec3 v =
                    m[1].scale(0.25 + r.nextDouble() * 0.2)
                            .add(
                                    r.nextGaussian() * 0.06,
                                    r.nextGaussian() * 0.04,
                                    r.nextGaussian() * 0.06);
            d.level()
                    .addParticle(
                            ParticleTypes.DRAGON_BREATH, m[0].x, m[0].y, m[0].z, v.x, v.y, v.z);
        }
    }

    static void chargeFx(EnderDragon d, int at, int amt) {
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        if (m == null) return;
        RandomSource r = d.getRandom();
        float k = Math.min(1f, at / 50f);
        int n = 1 + (int) (k * 5 * (amt + 1));
        for (int i = 0; i < n; i++) {
            Vec3 off =
                    new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian())
                            .normalize()
                            .scale(3 + r.nextDouble() * 3);
            Vec3 p = m[0].add(off);
            Vec3 v = off.scale(-0.12);
            d.level().addParticle(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, v.x, v.y, v.z);
        }
        if (at % 4 == 0)
            d.level()
                    .addParticle(
                            ParticleTypes.DRAGON_BREATH, m[0].x, m[0].y + 0.3, m[0].z, 0, 0.05, 0);
        if (at > 40) CameraShake.add(0.05f * k);
        if (at % 10 == 0) local(d, SoundEvents.BEACON_POWER_SELECT, 1.5f, 0.5f + k);
    }

    static void ultSwirl(EnderDragon d, int t, int amt) {
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        if (m == null) return;
        RandomSource r = d.getRandom();
        Vec3 c = d.position().add(0, 6 * DragonConfig.scale() / 1.6, 0);
        for (int i = 0; i < 4 + amt * 4; i++) {
            double a = r.nextDouble() * Math.PI * 2,
                    rad = 8 + r.nextDouble() * 10,
                    h = (r.nextDouble() - 0.3) * 10;
            Vec3 p = c.add(Math.cos(a) * rad, h, Math.sin(a) * rad);
            Vec3 v = c.subtract(p).scale(0.06).add(-Math.sin(a) * 0.3, 0, Math.cos(a) * 0.3);
            d.level()
                    .addParticle(
                            i % 2 == 0
                                    ? ParticleTypes.REVERSE_PORTAL
                                    : new DustParticleOptions(PURPLE_HOT, 2.2f),
                            p.x,
                            p.y,
                            p.z,
                            v.x,
                            v.y,
                            v.z);
        }
        if (t % 6 == 0) local(d, SoundEvents.BEACON_POWER_SELECT, 2f, 0.4f + t / 120f);
    }

    static void streamFx(EnderDragon d, int at, int amt, double baseRange) {
        Vec3[] m = DragonRenderer.MOUTH.get(d.getId());
        if (m == null) return;
        Level lv = d.level();
        RandomSource r = d.getRandom();
        Vec3 jet = DragonRenderer.JET.get(d.getId());
        if (jet == null) return;

        Vec3 jd = jet.subtract(m[0]);
        double len = jd.length();
        if (len < 0.3) return;
        m = new Vec3[] {m[0], jd.scale(1 / len)};
        boolean landed =
                lv.getBlockState(BlockPos.containing(jet.add(m[1].scale(0.3)))).isSolid()
                        || lv.getBlockState(BlockPos.containing(jet.x, jet.y - 0.3, jet.z))
                                .isSolid();

        int n = 10 + amt * 10;
        for (int i = 0; i < n; i++) {
            double tt = Math.pow(r.nextDouble(), 1.3) * len;

            double sc = Math.max(1, DragonConfig.scale() / 1.6);
            double rr =
                    baseRange > 100
                            ? 2.34 + (6.5 * sc - 2.34) * Math.sqrt(tt / len)
                            : 0.35 + (2.4 * sc - 0.35) * Math.sqrt(tt / len);
            double spread = rr * 0.45;
            Vec3 p =
                    m[0].add(m[1].scale(tt))
                            .add(
                                    r.nextGaussian() * spread,
                                    r.nextGaussian() * spread,
                                    r.nextGaussian() * spread);
            Vec3 v =
                    m[1].scale(0.9 + r.nextDouble() * 0.9)
                            .add(
                                    r.nextGaussian() * 0.05,
                                    r.nextGaussian() * 0.05,
                                    r.nextGaussian() * 0.05);
            lv.addParticle(ModRegistry.ENDER_FLAME.get(), p.x, p.y, p.z, v.x, v.y, v.z);
            if (i % 6 == 0)
                lv.addParticle(
                        ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, v.x * 0.3, 0.05, v.z * 0.3);
        }
        if (landed) {
            Vec3 h = jet;
            for (int i = 0; i < 6 + amt * 5; i++)
                lv.addParticle(
                        ModRegistry.ENDER_FLAME.get(),
                        h.x + r.nextGaussian() * 0.8,
                        h.y + 0.2,
                        h.z + r.nextGaussian() * 0.8,
                        r.nextGaussian() * 0.18,
                        0.1 + r.nextDouble() * 0.15,
                        r.nextGaussian() * 0.18);
            if (at % 2 == 0)
                lv.addParticle(ParticleTypes.LARGE_SMOKE, h.x, h.y + 0.5, h.z, 0, 0.08, 0);
        }
        CameraShake.add(0.06f);
        if (at % 6 == 0) local(d, SoundEvents.FIRE_AMBIENT, 3f, 0.5f);
    }

    public static void onClientTick(ClientTickEvent.Post e) {
        Level lv = Minecraft.getInstance().level;
        if (lv == null) return;

        TRACK.keySet().removeIf(id -> lv.getEntity(id) == null);
        DragonRenderer.MOUTH.keySet().removeIf(id -> lv.getEntity(id) == null);
        DragonRenderer.FEET.keySet().removeIf(id -> lv.getEntity(id) == null);
        DragonProcedural.SMOOTH.keySet().removeIf(id -> lv.getEntity(id) == null);
        DragonProcedural.BURNING.keySet().removeIf(id -> lv.getEntity(id) == null);
    }
}
