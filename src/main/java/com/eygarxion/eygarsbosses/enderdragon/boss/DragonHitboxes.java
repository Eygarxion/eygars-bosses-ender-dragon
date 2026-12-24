package com.eygarxion.eygarsbosses.enderdragon.boss;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.rig.AnimObserver;
import com.eygarxion.eygarsbosses.enderdragon.rig.BodyLean;
import com.eygarxion.eygarsbosses.enderdragon.rig.HeadAim;
import com.eygarxion.eygarsbosses.enderdragon.rig.HitShape;
import com.eygarxion.eygarsbosses.enderdragon.rig.HitShapeHolder;
import com.eygarxion.eygarsbosses.enderdragon.rig.NeckStrike;
import com.eygarxion.eygarsbosses.enderdragon.rig.Rig;
import com.eygarxion.eygarsbosses.enderdragon.rig.RigWorld;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

public final class DragonHitboxes {
    public static final String RIG = "dragon", ANIM_FILE = "ender_dragon.animation.json";

    public static final int PARTS = 38;

    private static final String P = "animation.ender_dragon.";
    private static final int LOOP = 0, HOLD = 1, ONCE = 2;

    private record Seq(String first, String then, int mode) {}

    private static Seq s(String a, int mode) {
        return new Seq(a, null, mode);
    }

    private static Seq s(String a, String b, int mode) {
        return new Seq(a, b, mode);
    }

    private static final Seq[] MOVE = {
        s("sleep", LOOP),
        s("wake", HOLD),
        s("roar", "idle", LOOP),
        s("takeoff", "fly", LOOP),
        s("fly", LOOP),
        s("glide", LOOP),
        s("hover", LOOP),
        s("land", "idle", LOOP),
        s("idle", LOOP),
        s("walk", LOOP),
        s("death_fall", LOOP),
        s("death", HOLD),
        s("ult_rise", "ult_charge", HOLD),
        s("ult_charge", HOLD),
        s("ult_fire", LOOP),
        s("ult_end", "hover", LOOP)
    };

    private static final Seq[] ACTION = {
        null,
        s("fireball", ONCE),
        s("breath_charge", HOLD),
        s("breath_fire", LOOP),
        s("breath_end", ONCE),
        s("claw_right", ONCE),
        s("claw_left", ONCE),
        s("stomp", ONCE),
        s("tail_whip", ONCE),
        s("roar", ONCE),
        s("pin", ONCE),
        s("bite", ONCE),
        s("grab_shake", ONCE),
        s("strafe_start", "strafe_fire", LOOP),
        s("strafe_fire", LOOP),
        s("tail_slam", ONCE)
    };

    private static final Seq DEATH_CRASH = s("death_crash", HOLD);
    private static final Seq SPIT_STANDING = s("fireball_ground", ONCE);

    /** How far one walk clip carries the dragon in model units, and how long the clip is. */
    public static final double STRIDE = 62.0, STRIDE_TICKS = 38.0;

    public static double walkSpeed(double perTick) {
        double base = STRIDE / 16.0 * DragonConfig.scale() / STRIDE_TICKS;
        return Mth.clamp(perTick / base, 0.5, 1.9);
    }

    public static double flapSpeed(double vy, double flat) {
        double v = 0.92 + Math.max(0.0, vy) * 0.7 - Math.max(0.0, -vy) * 0.25;
        return Mth.clamp(flat < 0.45 ? v + 0.22 : v, 0.8, 1.45);
    }

    private static Seq action(int act, int st) {
        return act == DragonData.FIREBALL && DragonData.onGround(st) ? SPIT_STANDING : ACTION[act];
    }

    private final EnderDragon d;
    private Rig.Pose pose;
    private final RigWorld world = new RigWorld();
    private int lastState = Integer.MIN_VALUE,
            lastAction = Integer.MIN_VALUE,
            lastTick = Integer.MIN_VALUE;
    private double moveT, actT, flapRate = 1.0;
    private final HeadAim aim = new HeadAim();
    private final BodyLean lean = new BodyLean();
    private float lastYaw = Float.NaN;
    private int[] aimBones;
    private int bHead = -1;
    private Rig.Anim held, let;
    private float[] heldRot, heldPos, letRot, letPos;
    private double letT = 9;
    private float bent;
    private NeckStrike strike;
    private final float[] strikeAt = new float[3];

    public DragonHitboxes(EnderDragon d) {
        this.d = d;
    }

    public static EnderDragonPart[] makeParts(EnderDragon d, EnderDragonPart[] vanilla) {
        EnderDragonPart[] out = new EnderDragonPart[PARTS];
        for (int i = 0; i < PARTS; i++)
            out[i] = i < vanilla.length ? vanilla[i] : new EnderDragonPart(d, "part" + i, 1f, 1f);
        return out;
    }

    private static Rig rig() {
        return Rig.get(RIG, ANIM_FILE);
    }

    private static boolean apply(Rig r, Rig.Pose p, Seq q, double t) {
        if (q == null) return false;
        Rig.Anim a = r.anim(P + q.first);
        if (a == null) return false;
        if (q.then != null) {
            if (t < a.length) {
                p.apply(a, Math.min(t, a.length));
                return true;
            }
            Rig.Anim b = r.anim(P + q.then);
            if (b == null) {
                p.apply(a, a.length);
                return true;
            }
            double u = t - a.length;
            p.apply(b, q.mode == LOOP ? (b.length > 0 ? u % b.length : 0) : Math.min(u, b.length));
            return true;
        }
        if (q.mode == LOOP) {
            p.apply(a, a.length > 0 ? t % a.length : 0);
            return true;
        }
        if (q.mode == ONCE && t > a.length + 0.05) return false;
        p.apply(a, Math.min(t, a.length));
        return true;
    }

    /** How far the neck follows the bite target, t is the time in the clip in seconds. */
    public static float strikeWeight(int action, float t) {
        return action == DragonData.BITE
                ? NeckStrike.biteWeight(t)
                : action == DragonData.GRAB ? NeckStrike.grabWeight(t) : 0;
    }

    public static final double MOVE_BLEND = 6 / 20.0, ACTION_BLEND = 3 / 20.0;

    private void applySeen(Rig r, AnimObserver.Layer l) {
        if (l == null) return;
        Rig.Anim a = r.anim(l.anim());
        if (a != null) pose.apply(a, l.blending() ? 0.0 : l.tick() / 20.0);
    }

    public boolean update() {
        return update(0f);
    }

    private float lastSpeed = 1f;

    public boolean update(float pt) {
        Rig r = rig();
        if (r == null || r.parts.length != PARTS) return false;
        if (pose == null) {
            pose = r.newPose();
            strike = new NeckStrike(r);
            bHead = r.bone("head");
            aimBones = new int[HeadAim.BONES.length];
            for (int i = 0; i < aimBones.length; i++) aimBones[i] = r.bone(HeadAim.BONES[i]);
        }
        int packed = d.getEntityData().get(DragonData.STATE);
        int st = DragonData.id(packed);
        if (d.dragonDeathTime > 0) {
            st = DragonData.DEATH;
            packed = -11;
        }
        st = Mth.clamp(st, 0, MOVE.length - 1);

        boolean newTick = pt == 0f && d.tickCount != lastTick;
        if (newTick) lastTick = d.tickCount;
        double speed = 1.0;
        if (!newTick) {
        } else if (st == DragonData.WALK) {
            speed = walkSpeed(Math.hypot(d.getX() - d.xo, d.getZ() - d.zo));
        } else if (st == DragonData.FLY) {
            double flat = Math.hypot(d.getX() - d.xo, d.getZ() - d.zo);
            flapRate += (flapSpeed(d.getY() - d.yo, flat) - flapRate) * 0.2;
            speed = flapRate;
        }
        if (newTick) lastSpeed = (float) speed;
        if (packed != lastState) {
            lastState = packed;
            moveT = 0;
        } else if (newTick) moveT += speed / 20.0;
        int ap = d.getEntityData().get(DragonData.ACTION);
        int act = DragonData.id(ap);
        boolean acting = act != DragonData.NONE && act < ACTION.length && d.dragonDeathTime <= 0;
        if (ap != lastAction) {
            lastAction = ap;
            actT = letT = 0;
            let = held;
            letRot = heldRot;
            letPos = heldPos;
            held = null;
        } else if (newTick) actT += 1 / 20.0;
        pose.reset();
        // On the client, follow what GeckoLib is really drawing, blend included, so the
        // crosshair and F3+B match the model. The server has no model and replays the same
        // clips on its own clock, starting each one after the blend time.
        AnimObserver.Observed seen =
                d.level().isClientSide && AnimObserver.client != null
                        ? AnimObserver.client.apply(d)
                        : null;
        if (seen != null) {
            applySeen(r, seen.move());
            if (acting && seen.action() != null) applySeen(r, seen.action());
        } else {
            Seq move =
                    st == DragonData.DEATH && d.getEntityData().get(DragonData.CRASHED)
                            ? DEATH_CRASH
                            : MOVE[st];
            apply(r, pose, move, Math.max(0.0, moveT + pt * lastSpeed / 20.0 - MOVE_BLEND));
            if (acting)
                apply(r, pose, action(act, st), Math.max(0.0, actT + pt / 20.0 - ACTION_BLEND));
        }
        if (newTick) letT += 1 / 20.0;
        letGo(letT + pt / 20.0);
        if (acting) hold(r, action(act, st), actT);
        pose.fk();
        procedural(st, act, newTick);
        if (acting && (act == DragonData.BITE || act == DragonData.GRAB))
            bent = strikeWeight(act, (float) (actT + pt / 20.0 - ACTION_BLEND));
        else if (newTick) bent = Math.max(0, bent - 0.2f);
        if (bent > 0) {
            Vector3f at = d.getEntityData().get(DragonData.BITE_AT);
            world.set(
                    Mth.lerp(pt, d.xo, d.getX()),
                    Mth.lerp(pt, d.yo, d.getY()),
                    Mth.lerp(pt, d.zo, d.getZ()),
                    d.getYRot(),
                    DragonConfig.scale() / 16.0);
            world.model(at.x, at.y, at.z, strikeAt);
            strike.apply(pose, strikeAt, bent);
        }
        world.set(
                Mth.lerp(pt, d.xo, d.getX()),
                Mth.lerp(pt, d.yo, d.getY()),
                Mth.lerp(pt, d.zo, d.getZ()),
                d.getYRot(),
                DragonConfig.scale() / 16.0);
        EnderDragonPart[] parts = d.getSubEntities();
        int n = Math.min(parts.length, r.parts.length);
        for (int i = 0; i < n; i++) place(parts[i], r.parts[i]);
        return true;
    }

    private void place(EnderDragonPart part, Rig.Part def) {
        HitShape shape = ((HitShapeHolder) part).eygarsDragon$shape();
        shape.kind = def.kind;
        shape.ox = world.ox;
        shape.oy = world.oy;
        shape.oz = world.oz;
        Vec3 old = part.position();
        AABB bb = world.fill(pose, def, shape);
        shape.active = bb != null;
        if (bb == null) bb = new AABB(d.getX(), d.getY(), d.getZ(), d.getX(), d.getY(), d.getZ());
        double cx = (bb.minX + bb.maxX) * 0.5, cz = (bb.minZ + bb.maxZ) * 0.5;
        part.setPos(cx, bb.minY, cz);
        part.setBoundingBox(bb);
        part.xo = old.x;
        part.yo = old.y;
        part.zo = old.z;
        part.xOld = old.x;
        part.yOld = old.y;
        part.zOld = old.z;
    }

    public static final double LET_GO = 0.25;

    /** GeckoLib drops an action from one frame to the next, so its last pose is faded out. */
    private void hold(Rig r, Seq q, double t) {
        held = r.anim(P + q.first);
        if (held != null && q.then != null && t - ACTION_BLEND > held.length)
            held = r.anim(P + q.then);
        heldRot = pose.rot.clone();
        heldPos = pose.pos.clone();
    }

    private void letGo(double t) {
        if (let == null) return;
        if (t >= LET_GO) {
            let = null;
            return;
        }
        float w = 1 - (float) Mth.smoothstep(t / LET_GO);
        pose.blend(let, letRot, letPos, w);
    }

    /** Between the front teeth, null until the rig has run once. */
    public Vec3 mouth() {
        if (pose == null || bHead < 0) return null;
        float[] p = new float[3];
        pose.fromPivot(bHead, 0, -2.1f, -44f, p);
        world.set(d.getX(), d.getY(), d.getZ(), d.getYRot(), DragonConfig.scale() / 16.0);
        return world.world(p);
    }

    private void procedural(int st, int act, boolean newTick) {
        Rig r = pose.rig;
        float y = d.getYRot();
        if (Float.isNaN(lastYaw)) lastYaw = y;
        if (newTick) {
            lean.follow(st, Mth.wrapDegrees(y - lastYaw), (float) (d.getY() - d.yo), 0.05f);
            lastYaw = y;
        }
        lean.apply((b, x, yy, z) -> pose.addRot(r.bone(b), x, yy, z));
        if (!aim.idle())
            for (int i = 0; i < aimBones.length; i++)
                pose.addRot(
                        aimBones[i], aim.pitch * HeadAim.SHARE[i], aim.yaw * HeadAim.SHARE[i], 0);
        pose.fk();
        if (!newTick) return;

        int tid = d.getEntityData().get(DragonData.TARGET);
        Entity t = tid >= 0 ? d.level().getEntity(tid) : null;
        Vector3f jv = d.getEntityData().get(DragonData.JET);
        boolean firing = firing(st, act, jv);
        Vec3 at = firing ? new Vec3(jv.x, jv.y, jv.z) : t != null ? t.getEyePosition() : null;
        boolean on = at != null && (firing || HeadAim.wanted(st, act)) && d.dragonDeathTime == 0;
        float oy = 0, op = 0;
        if (on) {
            world.set(d.getX(), d.getY(), d.getZ(), y, DragonConfig.scale() / 16.0);
            float[] hp = new float[3], tp = new float[3], fw = new float[3];
            pose.pivot(bHead, hp);
            world.model(at.x, at.y, at.z, tp);
            pose.dir(bHead, 0, 0, -1, fw);
            float wx = tp[0] - hp[0], wy = tp[1] - hp[1], wz = tp[2] - hp[2];
            oy = HeadAim.yawOf(wx, wz) - HeadAim.yawOf(fw[0], fw[2]);
            op = HeadAim.pitchOf(wx, wy, wz) - HeadAim.pitchOf(fw[0], fw[1], fw[2]);
        }
        aim.follow(on, oy, op, st, act, firing, 0.05f);
    }

    public static boolean firing(int st, int act, Vector3f jet) {
        return jet.y > DragonData.JET_NONE + 1
                && (act == DragonData.BREATH_FIRE
                        || act == DragonData.STRAFE_FIRE
                        || act == DragonData.BREATH_CHARGE
                        || st == DragonData.ULT_FIRE);
    }
}
