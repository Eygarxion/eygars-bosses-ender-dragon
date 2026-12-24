package com.eygarxion.eygarsbosses.enderdragon.boss;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.rig.AnimObserver;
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

    private final EnderDragon d;
    private Rig.Pose pose;
    private final RigWorld world = new RigWorld();
    private int lastState = Integer.MIN_VALUE,
            lastAction = Integer.MIN_VALUE,
            lastTick = Integer.MIN_VALUE;
    private double moveT, actT, flapRate = 1.0;
    private float aimYaw, aimPitch, bank, climb, lastYaw = Float.NaN;
    private int[] aimBones, bankTail;
    private int bHead = -1, bBody, bNeck2, bWingR, bWingL;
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
            bBody = r.bone("body");
            bNeck2 = r.bone("neck2");
            bWingR = r.bone("wing_r");
            bWingL = r.bone("wing_l");
            aimBones = new int[] {r.bone("neck4"), r.bone("neck5"), r.bone("neck6"), bHead};
            bankTail =
                    new int[] {r.bone("tail1"), r.bone("tail2"), r.bone("tail3"), r.bone("tail4")};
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
            double sp = Math.sqrt(Math.pow(d.getX() - d.xo, 2) + Math.pow(d.getZ() - d.zo, 2));
            double base = 34.0 / 16.0 * DragonConfig.scale() / 32.0;
            speed = Mth.clamp(sp / base, 0.55, 2.0);
        } else if (st == DragonData.FLY) {
            double vy = d.getY() - d.yo,
                    hs = Math.sqrt(Math.pow(d.getX() - d.xo, 2) + Math.pow(d.getZ() - d.zo, 2));
            double want =
                    Mth.clamp(
                            0.92
                                    + Math.max(0.0, vy) * 0.7
                                    + (hs < 0.45 ? 0.22 : 0.0)
                                    - Math.max(0.0, -vy) * 0.25,
                            0.8,
                            1.45);
            flapRate += (want - flapRate) * 0.2;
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
            actT = 0;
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
            if (acting) apply(r, pose, ACTION[act], Math.max(0.0, actT + pt / 20.0 - ACTION_BLEND));
        }
        pose.fk();
        procedural(st, act, newTick);
        float bite = acting ? strikeWeight(act, (float) (actT + pt / 20.0 - ACTION_BLEND)) : 0;
        if (bite > 0) {
            Vector3f at = d.getEntityData().get(DragonData.BITE_AT);
            world.set(
                    Mth.lerp(pt, d.xo, d.getX()),
                    Mth.lerp(pt, d.yo, d.getY()),
                    Mth.lerp(pt, d.zo, d.getZ()),
                    d.getYRot(),
                    DragonConfig.scale() / 16.0);
            world.model(at.x, at.y, at.z, strikeAt);
            strike.apply(pose, strikeAt, bite);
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

    private void procedural(int st, int act, boolean newTick) {
        boolean dirty = false;

        float y = d.getYRot();
        if (Float.isNaN(lastYaw)) lastYaw = y;
        float rate = Mth.wrapDegrees(y - lastYaw);
        if (newTick) lastYaw = y;
        if (!newTick) {
        } else if (DragonData.flying(st) && st != DragonData.TAKEOFF) {
            float want = Mth.clamp(-rate * 3f, -38f, 38f) * Mth.DEG_TO_RAD;
            bank += (want - bank) * 0.17f;
            float vy = (float) (d.getY() - d.yo);
            float wantClimb =
                    (st == DragonData.FLY || st == DragonData.GLIDE)
                            ? Mth.clamp(vy * 0.9f, -0.45f, 0.45f)
                            : 0f;
            climb += (wantClimb - climb) * 0.14f;
        } else {
            bank *= 0.7f;
            climb *= 0.7f;
        }
        if (Math.abs(bank) + Math.abs(climb) > 1e-3f) {
            pose.addRot(bBody, climb, 0, bank);
            pose.addRot(bNeck2, 0, -bank * 0.3f, 0);
            pose.addRot(bHead, 0, -bank * 0.25f, 0);
            for (int t : bankTail) pose.addRot(t, 0, bank * 0.16f, 0);
            pose.addRot(bWingR, 0, 0, bank * 0.22f);
            pose.addRot(bWingL, 0, 0, bank * 0.22f);
            dirty = true;
        }

        int tid = d.getEntityData().get(DragonData.TARGET);
        Entity t = tid >= 0 ? d.level().getEntity(tid) : null;
        boolean wantAim =
                t != null
                        && (act == DragonData.FIREBALL
                                || act == DragonData.BREATH_CHARGE
                                || act == DragonData.BREATH_FIRE
                                || st == DragonData.GROUND
                                || st == DragonData.WALK
                                || st == DragonData.HOVER
                                || st == DragonData.ROAR
                                || act == DragonData.GROUND_ROAR
                                || st == DragonData.ULT_FIRE
                                || st == DragonData.ULT_RISE);
        if (act == DragonData.CLAW_R
                || act == DragonData.CLAW_L
                || act == DragonData.TAIL_WHIP
                || act == DragonData.STOMP
                || act == DragonData.BITE
                || act == DragonData.GRAB
                || act == DragonData.PIN) wantAim = false;
        boolean ult = st == DragonData.ULT_FIRE;
        Vector3f jv = d.getEntityData().get(DragonData.JET);
        boolean firing =
                jv.y > DragonData.JET_NONE + 1
                        && (act == DragonData.BREATH_FIRE
                                || act == DragonData.STRAFE_FIRE
                                || act == DragonData.BREATH_CHARGE
                                || ult);
        Vec3 aimAt = firing ? new Vec3(jv.x, jv.y, jv.z) : (t != null ? t.getEyePosition() : null);
        if (firing) wantAim = true;
        float wy = 0, wp = 0;
        if (wantAim && aimAt != null && bHead >= 0) {
            if (dirty) {
                pose.fk();
                dirty = false;
            }
            world.set(d.getX(), d.getY(), d.getZ(), d.getYRot(), DragonConfig.scale() / 16.0);
            float[] hp = new float[3], tp = new float[3], fw = new float[3];
            pose.pivot(bHead, hp);
            world.model(aimAt.x, aimAt.y, aimAt.z, tp);
            pose.dir(bHead, 0, 0, -1, fw);
            float wx = tp[0] - hp[0], wyv = tp[1] - hp[1], wz = tp[2] - hp[2];
            wy =
                    Mth.wrapDegrees((yawOf(wx, wz) - yawOf(fw[0], fw[2])) * Mth.RAD_TO_DEG)
                            * Mth.DEG_TO_RAD;
            wp = pitchOf(wx, wyv, wz) - pitchOf(fw[0], fw[1], fw[2]);
            boolean air = DragonData.flying(st);
            float strength = (firing || act == DragonData.FIREBALL) ? 1f : 0.6f;
            if (Math.abs(wy) > (air ? 1.2f : 1.6f)) {
                wy = 0;
                wp = 0;
            } else {
                float lim = air && !ult ? 0.7f : 1.1f;
                wy = Mth.clamp(wy, -lim, lim) * strength;
                wp =
                        Mth.clamp(wp, ult ? -1.2f : (air ? -0.55f : -0.75f), air ? 0.4f : 0.6f)
                                * strength;
            }
        }
        float r = firing ? 0.27f : 0.15f;
        if (newTick) {
            aimYaw += Mth.clamp(wy - aimYaw, -r, r);
            aimPitch += Mth.clamp(wp - aimPitch, -r * 0.8f, r * 0.8f);
        }
        if (Math.abs(aimYaw) + Math.abs(aimPitch) > 1e-3f) {
            float[] share = {0.18f, 0.24f, 0.26f, 0.32f};
            for (int i = 0; i < aimBones.length; i++)
                pose.addRot(aimBones[i], aimPitch * share[i], aimYaw * share[i], 0);
            dirty = true;
        }
        if (dirty) pose.fk();
    }

    private static float yawOf(float x, float z) {
        return (float) Math.atan2(-x, -z);
    }

    private static float pitchOf(float x, float y, float z) {
        return (float) Math.atan2(y, Math.sqrt(x * x + z * z));
    }
}
