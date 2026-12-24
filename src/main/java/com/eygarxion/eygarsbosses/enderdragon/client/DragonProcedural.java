package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonBrain;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonHitboxes;
import com.eygarxion.eygarsbosses.enderdragon.rig.NeckStrike;
import com.eygarxion.eygarsbosses.enderdragon.rig.Rig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.RenderUtil;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DragonProcedural {
    private DragonProcedural() {}

    static final String[][] LEGS = {
        {"fleg_upper_r", "fleg_fore_r", "fleg_wrist_r", "fleg_foot_r"},
        {"fleg_upper_l", "fleg_fore_l", "fleg_wrist_l", "fleg_foot_l"},
        {"hleg_thigh_r", "hleg_shin_r", "hleg_meta_r", "hleg_foot_r"},
        {"hleg_thigh_l", "hleg_shin_l", "hleg_meta_l", "hleg_foot_l"}
    };
    static final String[] TAIL = {
        "tail1", "tail2", "tail3", "tail4", "tail5", "tail6", "tail7", "tail8", "tail9", "tail10"
    };

    static final class Smooth {
        float aimYaw, aimPitch, bank, bodyPitch, bodyRoll, drop, climb;
        float lastYaw = Float.NaN, yawRate;
        int yawTick;
        // Time since the last frame in 60ths of a second: the rates below are per frame at 60 fps
        // and must not make the head or the breath slower on a slow client.
        float step, lastTime = Float.NaN;
        Vec3 jet;
        int action = Integer.MIN_VALUE;
        float actionStart;
        Rig.Pose pose;
        NeckStrike strike;
    }

    static final Map<Integer, Smooth> SMOOTH = new HashMap<>();

    public static void apply(DragonGeoModel model, AnimationState<DragonAnimatable> state) {
        Entity e = state.getData(DataTickets.ENTITY);
        if (!(e instanceof EnderDragon d)) return;
        Smooth sm = SMOOTH.computeIfAbsent(d.getId(), k -> new Smooth());
        int st = DragonData.id(d.getEntityData().get(DragonData.STATE));
        int act = DragonData.id(d.getEntityData().get(DragonData.ACTION));
        float pt = state.getPartialTick();
        float time = d.tickCount + pt;
        sm.step = Float.isNaN(sm.lastTime) ? 1f : Mth.clamp((time - sm.lastTime) * 3f, 0f, 12f);
        sm.lastTime = time;
        Ctx c = new Ctx(model, d, pt);

        for (String b :
                new String[] {
                    "head", "mouth_glow", "fleg_foot_r", "fleg_foot_l", "hleg_foot_r", "hleg_foot_l"
                }) {
            c.bone(b).setTrackingMatrices(true);
        }

        blink(c, st, d);

        if (DragonData.flying(st) && st != DragonData.TAKEOFF) bank(c, sm, d);
        else sm.bank -= sm.bank * ease(0.1f, sm);
        aim(c, sm, d, st, act);
        boolean grounded =
                DragonData.onGround(st) || (st == DragonData.LAND) || (st == DragonData.TAKEOFF);
        if (grounded && st != DragonData.DEATH && DragonConfig.cb(DragonConfig.LEG_IK, true)) {
            Map<GeoBone, float[]> snap = new HashMap<>();
            for (GeoBone b : model.getAnimationProcessor().getRegisteredBones())
                snap.put(
                        b,
                        new float[] {
                            b.getRotX(),
                            b.getRotY(),
                            b.getRotZ(),
                            b.getPosX(),
                            b.getPosY(),
                            b.getPosZ()
                        });
            float bodyPitch = sm.bodyPitch, bodyRoll = sm.bodyRoll, drop = sm.drop;
            boolean okIk;
            try {
                terrainIK(c, sm, d, st);
                okIk = sane(c, d);
            } catch (RuntimeException ex) {
                okIk = false;
            }
            if (!okIk) {
                for (var en : snap.entrySet()) {
                    float[] v = en.getValue();
                    en.getKey().setRotX(v[0]);
                    en.getKey().setRotY(v[1]);
                    en.getKey().setRotZ(v[2]);
                    en.getKey().setPosX(v[3]);
                    en.getKey().setPosY(v[4]);
                    en.getKey().setPosZ(v[5]);
                }
                sm.bodyPitch = bodyPitch;
                sm.bodyRoll = bodyRoll;
                sm.drop = drop;
                if (!warnedIk) {
                    warnedIk = true;
                    EygarsEnderDragon.LOG.warn(
                            "terrain IK result rejected (kept the animated pose)");
                }
            }
        }
        if (DragonConfig.cb(DragonConfig.OBSTACLE_BENDING, true) && d.dragonDeathTime == 0) {
            bendTail(c);
            bendWings(c);
        }
        if (!grounded || st == DragonData.DEATH || !DragonConfig.cb(DragonConfig.LEG_IK, true)) {
            sm.drop -= sm.drop * ease(0.2f, sm);
            GeoBone root = c.bone("root");
            if (root != null) root.setPosY(sm.drop);
        }
        strike(c, sm, d, act, time);
        captureMouth(c, d);
        burn(c, model, d, pt);
        nanGuard(model, sm);
    }

    static final String[] CARRY = {"root", "body", "chest"};

    /** Same neck as in {@link DragonHitboxes}, on the bones that are drawn. */
    static void strike(Ctx c, Smooth sm, EnderDragon d, int act, float time) {
        int packed = d.getEntityData().get(DragonData.ACTION);
        if (packed != sm.action) {
            sm.action = packed;
            sm.actionStart = time;
        }
        if (d.dragonDeathTime > 0) return;
        float t = (time - sm.actionStart) / 20f - (float) DragonHitboxes.ACTION_BLEND;
        float w = DragonHitboxes.strikeWeight(act, t);
        if (w <= 0) return;
        if (sm.strike == null) {
            Rig rig = Rig.get(DragonHitboxes.RIG, DragonHitboxes.ANIM_FILE);
            if (rig == null) return;
            sm.pose = rig.newPose();
            sm.strike = new NeckStrike(rig);
        }
        Rig rig = sm.pose.rig;
        for (String n : CARRY) copy(c.bone(n), sm.pose, rig.bone(n));
        for (int b : sm.strike.bones()) copy(c.bone(rig.boneName(b)), sm.pose, b);
        sm.pose.fk();
        Vector3f at = d.getEntityData().get(DragonData.BITE_AT);
        Vector3f m = c.model(new Vec3(at.x, at.y, at.z)).mul(16f);
        sm.strike.apply(sm.pose, new float[] {m.x, m.y, m.z}, w);
        for (int b : sm.strike.bones()) {
            GeoBone g = c.bone(rig.boneName(b));
            if (g == null) continue;
            g.setRotX(sm.pose.rot[b * 3]);
            g.setRotY(sm.pose.rot[b * 3 + 1]);
        }
    }

    private static void copy(GeoBone g, Rig.Pose p, int b) {
        if (g == null || b < 0) return;
        p.rot[b * 3] = g.getRotX();
        p.rot[b * 3 + 1] = g.getRotY();
        p.rot[b * 3 + 2] = g.getRotZ();
        p.pos[b * 3] = g.getPosX();
        p.pos[b * 3 + 1] = g.getPosY();
        p.pos[b * 3 + 2] = g.getPosZ();
        p.scl[b * 3] = g.getScaleX();
        p.scl[b * 3 + 1] = g.getScaleY();
        p.scl[b * 3 + 2] = g.getScaleZ();
    }

    static float ease(float k, Smooth sm) {
        return 1f - (float) Math.pow(1f - k, sm.step);
    }

    static void captureMouth(Ctx c, EnderDragon d) {
        GeoBone head = c.bone("head");
        if (head == null) return;
        float px = head.getPivotX(), py = head.getPivotY(), pz = head.getPivotZ();
        Vec3 tip = c.world(c.point(head, px, py - 2.6f, pz - 45f));
        Vec3 back = c.world(c.point(head, px, py - 2.6f, pz - 18f));
        Vec3 dir = tip.subtract(back);
        if (dir.lengthSqr() < 1e-8 || !Double.isFinite(dir.x + dir.y + dir.z)) return;
        dir = dir.normalize();
        DragonRenderer.MOUTH.put(d.getId(), new Vec3[] {tip.add(dir.scale(0.3)), dir});
    }

    static boolean warnedIk;

    static boolean sane(Ctx c, EnderDragon d) {
        double lim = 40.0 * c.scale / 1.6;
        for (String n :
                new String[] {
                    "body", "head", "fleg_foot_r", "fleg_foot_l", "hleg_foot_r", "hleg_foot_l"
                }) {
            GeoBone b = c.bone(n);
            if (b == null) continue;
            Vec3 w = c.world(c.pivot(b));
            if (!Double.isFinite(w.x + w.y + w.z) || w.distanceTo(c.pos) > lim) return false;
        }
        return true;
    }

    static final int BURN_START = DragonAccess.BURN_START, BURN_TICKS = DragonAccess.BURN_TICKS;

    public static final Map<Integer, List<Vec3>> BURNING = new HashMap<>();

    static final Map<Integer, int[]> DECAY_SEEN = new HashMap<>();

    public static float deathClock(EnderDragon d, float pt) {
        int local = DragonAccess.deathTicks(d);
        int synced = d.getEntityData().get(DragonData.DECAY);
        if (synced <= 0) {
            DECAY_SEEN.remove(d.getId());
            return local > 0 ? local + pt : 0f;
        }
        int[] seen = DECAY_SEEN.computeIfAbsent(d.getId(), k -> new int[] {synced, d.tickCount, 0});
        if (seen[0] != synced) {
            seen[0] = synced;
            seen[1] = d.tickCount;
        }
        float est = synced + Math.min(6, d.tickCount - seen[1]) + pt;
        if (seen[2] == 0 && est > BURN_START) {
            seen[2] = 1;
            EygarsEnderDragon.LOG.info(
                    "dragon corpse decay starts: server clock {}, client death counter {}",
                    synced,
                    local);
        }
        return Math.max(est, local + pt);
    }

    public static float burnProgress(EnderDragon d, float pt) {
        float dt = deathClock(d, pt);
        if (dt <= BURN_START) return 0f;
        return Mth.clamp((dt - BURN_START) / BURN_TICKS, 0f, 1f);
    }

    static void burn(Ctx c, DragonGeoModel model, EnderDragon d, float pt) {
        float k = burnProgress(d, pt);

        List<Vec3> front = k > 0 && k < 0.97f ? new ArrayList<>() : null;
        int i = 0, pick = d.tickCount;
        for (GeoBone b : model.getAnimationProcessor().getRegisteredBones()) {
            if (b.isHidden()) b.setHidden(false);
            if (front != null
                    && ((i++ * 7 + pick) % 5 == 0)
                    && front.size() < 26
                    && !b.getName().contains("glow")) front.add(c.world(c.pivot(b)));
        }
        if (front != null) BURNING.put(d.getId(), front);
        else BURNING.remove(d.getId());
    }

    static boolean warned;

    static void nanGuard(DragonGeoModel model, Smooth sm) {
        boolean bad = false;
        for (GeoBone b : model.getAnimationProcessor().getRegisteredBones()) {
            if (!Float.isFinite(b.getRotX())
                    || !Float.isFinite(b.getRotY())
                    || !Float.isFinite(b.getRotZ())) {
                b.setRotX(0);
                b.setRotY(0);
                b.setRotZ(0);
                bad = true;
            }
            if (!Float.isFinite(b.getPosX())
                    || !Float.isFinite(b.getPosY())
                    || !Float.isFinite(b.getPosZ())) {
                b.setPosX(0);
                b.setPosY(0);
                b.setPosZ(0);
                bad = true;
            }
            if (!Float.isFinite(b.getScaleX())
                    || !Float.isFinite(b.getScaleY())
                    || !Float.isFinite(b.getScaleZ())) {
                b.setScaleX(1);
                b.setScaleY(1);
                b.setScaleZ(1);
                bad = true;
            }
        }
        if (!Float.isFinite(sm.aimYaw)
                || !Float.isFinite(sm.aimPitch)
                || !Float.isFinite(sm.bank)
                || !Float.isFinite(sm.bodyPitch)
                || !Float.isFinite(sm.bodyRoll)
                || !Float.isFinite(sm.drop)) {
            sm.aimYaw = sm.aimPitch = sm.bank = sm.bodyPitch = sm.bodyRoll = sm.drop = 0f;
            sm.lastYaw = Float.NaN;
            bad = true;
        }
        if (bad && !warned) {
            warned = true;
            EygarsEnderDragon.LOG.warn(
                    "non-finite bone transform repaired (model would have vanished)");
        }
    }

    static final class Ctx {
        final DragonGeoModel model;
        final EnderDragon d;
        final Level level;
        final Vec3 pos;
        final float yaw, scale;
        float pt;
        final Matrix4f toWorld, toModel;

        Ctx(DragonGeoModel m, EnderDragon d, float pt) {
            this.pt = pt;
            this.model = m;
            this.d = d;
            this.level = d.level();
            this.pos =
                    new Vec3(
                            Mth.lerp(pt, d.xo, d.getX()),
                            Mth.lerp(pt, d.yo, d.getY()),
                            Mth.lerp(pt, d.zo, d.getZ()));
            this.yaw = Mth.rotLerp(pt, d.yBodyRotO, d.yBodyRot);
            this.scale = (float) DragonConfig.scale();
            this.toWorld =
                    new Matrix4f()
                            .translation((float) pos.x, (float) pos.y, (float) pos.z)
                            .scale(scale)
                            .rotate(Axis.YP.rotationDegrees(180f - yaw));
            this.toModel = new Matrix4f(toWorld).invert();
        }

        GeoBone bone(String n) {
            return model.getAnimationProcessor().getBone(n);
        }

        Matrix4f matrix(GeoBone b) {
            ArrayDeque<GeoBone> chain = new ArrayDeque<>();
            for (GeoBone x = b; x != null; x = x.getParent()) chain.push(x);
            PoseStack ps = new PoseStack();
            for (GeoBone x : chain) RenderUtil.prepMatrixForBone(ps, x);
            return new Matrix4f(ps.last().pose());
        }

        Vector3f pivot(GeoBone b) {
            return matrix(b)
                    .transformPosition(
                            new Vector3f(
                                    b.getPivotX() / 16f, b.getPivotY() / 16f, b.getPivotZ() / 16f));
        }

        Vector3f point(GeoBone b, float x, float y, float z) {
            return matrix(b).transformPosition(new Vector3f(x / 16f, y / 16f, z / 16f));
        }

        Vec3 world(Vector3f m) {
            Vector3f w = toWorld.transformPosition(new Vector3f(m));
            return new Vec3(w.x, w.y, w.z);
        }

        Vector3f model(Vec3 w) {
            return toModel.transformPosition(new Vector3f((float) w.x, (float) w.y, (float) w.z));
        }
    }

    static Matrix3f normalise(Matrix3f m) {
        Vector3f c0 = new Vector3f(m.m00, m.m01, m.m02).normalize();
        Vector3f c1 = new Vector3f(m.m10, m.m11, m.m12).normalize();
        Vector3f c2 = new Vector3f(m.m20, m.m21, m.m22).normalize();
        return new Matrix3f(c0, c1, c2);
    }

    static Matrix3f local(GeoBone b) {
        return new Matrix3f().rotateZ(b.getRotZ()).rotateY(b.getRotY()).rotateX(b.getRotX());
    }

    static void setLocal(GeoBone b, Matrix3f m) {
        float y = (float) Math.asin(Mth.clamp(-m.m02, -1f, 1f));
        float x = (float) Math.atan2(m.m12, m.m22);
        float z = (float) Math.atan2(m.m01, m.m00);
        b.updateRotation(x, y, z);
    }

    static void rotateModelSpace(Ctx c, GeoBone b, Quaternionf q) {
        Matrix3f parent =
                b.getParent() == null ? new Matrix3f() : normalise(get3(c.matrix(b.getParent())));
        Matrix3f qm = new Matrix3f().rotation(q);
        Matrix3f pinv = new Matrix3f(parent).transpose();
        Matrix3f nl = pinv.mul(qm).mul(parent).mul(local(b));
        setLocal(b, nl);
    }

    static Matrix3f get3(Matrix4f m) {
        Matrix3f r = new Matrix3f();
        m.get3x3(r);
        return r;
    }

    static void blink(Ctx c, int st, EnderDragon d) {
        if (st == DragonData.SLEEP || st == DragonData.DEATH || d.dragonDeathTime > 0) return;
        int period = 70 + Math.floorMod(d.getId() * 31, 50);
        int t = d.tickCount % period;
        if (t < 3) {
            for (String s : new String[] {"eyelid_r", "eyelid_l"}) {
                GeoBone b = c.bone(s);
                if (b != null) b.updateScale(1, 1, 1);
            }
        }
    }

    static void flinch(Ctx c, EnderDragon d) {
        if (d.hurtTime <= 0) return;
        float k = d.hurtTime / 10f;
        float j = Mth.sin(d.hurtTime * 2.1f) * 0.12f * k;
        for (String n : new String[] {"neck4", "neck5", "head"}) {
            GeoBone b = c.bone(n);
            if (b != null) {
                b.setRotX(b.getRotX() + 0.10f * k);
                b.setRotY(b.getRotY() + j);
            }
        }
        GeoBone ch = c.bone("chest");
        if (ch != null) ch.setRotZ(ch.getRotZ() + j * 0.6f);
    }

    static void bank(Ctx c, Smooth sm, EnderDragon d) {
        if (d.tickCount != sm.yawTick) {
            float y = d.getYRot();
            sm.yawRate = Float.isNaN(sm.lastYaw) ? 0f : Mth.wrapDegrees(y - sm.lastYaw);
            sm.lastYaw = y;
            sm.yawTick = d.tickCount;
        }
        float want = Mth.clamp(-sm.yawRate * 9f, -38f, 38f) / 3f * Mth.DEG_TO_RAD;
        sm.bank += (want - sm.bank) * ease(0.06f, sm);

        float vyv = (float) (d.getY() - d.yo);
        int stNow = DragonData.id(d.getEntityData().get(DragonData.STATE));
        float wantClimb =
                (stNow == DragonData.FLY || stNow == DragonData.GLIDE)
                        ? Mth.clamp(vyv * 0.9f, -0.45f, 0.45f)
                        : 0f;
        sm.climb += (wantClimb - sm.climb) * ease(0.05f, sm);
        GeoBone body = c.bone("body");
        if (body != null) {
            body.setRotZ(body.getRotZ() + sm.bank);
            body.setRotX(body.getRotX() + sm.climb);
        }
        GeoBone neck = c.bone("neck2");
        if (neck != null) neck.setRotY(neck.getRotY() - sm.bank * 0.3f);

        GeoBone head = c.bone("head");
        if (head != null) head.setRotY(head.getRotY() - sm.bank * 0.25f);
        for (int i = 1; i <= 4; i++) {
            GeoBone tb = c.bone("tail" + i);
            if (tb != null) tb.setRotY(tb.getRotY() + sm.bank * 0.16f);
        }

        GeoBone wr = c.bone("wing_r"), wl = c.bone("wing_l");
        if (wr != null) wr.setRotZ(wr.getRotZ() + sm.bank * 0.22f);
        if (wl != null) wl.setRotZ(wl.getRotZ() + sm.bank * 0.22f);

        if (stNow == DragonData.GLIDE) {
            float tt = d.tickCount + c.pt;
            for (int k = 1; k <= 4; k++) {
                for (int sI = 0; sI < 2; sI++) {
                    GeoBone tip = c.bone("wing_f" + k + "t_" + (sI == 0 ? "r" : "l"));
                    if (tip == null) continue;
                    float fl =
                            0.035f * Mth.sin(tt * 0.9f + k * 1.3f + sI * 0.7f)
                                    + 0.02f * Mth.sin(tt * 2.3f + k * 2.1f);
                    tip.setRotZ(tip.getRotZ() + (sI == 0 ? fl : -fl));
                    tip.setRotX(tip.getRotX() + fl * 0.6f);
                }
            }
            float ride = 0.05f * Mth.sin(tt * 0.35f) - sm.climb * 0.35f;
            if (wr != null) wr.setRotZ(wr.getRotZ() + ride);
            if (wl != null) wl.setRotZ(wl.getRotZ() - ride);
        }
    }

    static void aim(Ctx c, Smooth sm, EnderDragon d, int st, int act) {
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
                                || (st == DragonData.ROAR)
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
        if (firing) {
            Vec3 now = new Vec3(jv.x, jv.y, jv.z);
            sm.jet =
                    sm.jet == null || sm.jet.distanceToSqr(now) > 60 * 60
                            ? now
                            : sm.jet.lerp(now, ease(0.3f, sm));
            if (act != DragonData.BREATH_CHARGE) DragonRenderer.JET.put(d.getId(), sm.jet);
            else DragonRenderer.JET.remove(d.getId());
            wantAim = true;
        } else {
            sm.jet = null;
            DragonRenderer.JET.remove(d.getId());
        }
        float strength = (firing || act == DragonData.FIREBALL) ? 1f : 0.6f;
        float wy = 0, wp = 0;
        GeoBone head = c.bone("head");
        if (wantAim && head != null) {
            Vector3f hp = c.pivot(head);
            Vector3f tp = c.model(firing ? sm.jet : t.getEyePosition());
            Vector3f want = tp.sub(hp, new Vector3f()).normalize();
            Vector3f fwd = normalise(get3(c.matrix(head))).transform(new Vector3f(0, 0, -1));
            wy = yawOf(want) - yawOf(fwd);
            wp = pitchOf(want) - pitchOf(fwd);
            wy = Mth.wrapDegrees(wy * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            boolean air = DragonData.flying(st);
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
        float rate = (firing ? 0.09f : 0.05f) * sm.step;
        sm.aimYaw += Mth.clamp(wy - sm.aimYaw, -rate, rate);
        sm.aimPitch += Mth.clamp(wp - sm.aimPitch, -rate * 0.8f, rate * 0.8f);
        String[] bones = {"neck4", "neck5", "neck6", "head"};
        float[] share = {0.18f, 0.24f, 0.26f, 0.32f};
        for (int i = 0; i < bones.length; i++) {
            GeoBone b = c.bone(bones[i]);
            if (b == null) continue;
            b.setRotY(b.getRotY() + sm.aimYaw * share[i]);
            b.setRotX(b.getRotX() + sm.aimPitch * share[i]);
        }
    }

    static float yawOf(Vector3f v) {
        return (float) Math.atan2(-v.x, -v.z);
    }

    static float pitchOf(Vector3f v) {
        return (float) Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z));
    }

    static boolean solid(Level l, Vec3 p) {
        BlockPos bp = BlockPos.containing(p);
        var s = l.getBlockState(bp);
        if (s.isAir()) return false;
        var sh = s.getCollisionShape(l, bp);
        if (sh.isEmpty()) return false;
        double ly = p.y - bp.getY();
        return ly <= sh.max(Direction.Axis.Y) + 1e-3;
    }

    static final float ANKLE = 6.67f / 16f;

    static void terrainIK(Ctx c, Smooth sm, EnderDragon d, int st) {
        float s = c.scale;
        double baseY = c.pos.y;
        double[] dy = new double[4], lift = new double[4], ground = new double[4];
        boolean[] ok = new boolean[4];

        for (int i = 0; i < 4; i++) {
            GeoBone foot = c.bone(LEGS[i][3]);
            if (foot == null) return;
            Vec3 fw = c.world(c.pivot(foot));
            lift[i] = Math.max(0.0, (fw.y - baseY) - ANKLE * s);
            double g = DragonBrain.groundAt(c.level, fw.x, fw.z, baseY + 3.0 * s);
            if (Double.isNaN(g) || g < baseY - 3.5 * s) continue;
            ok[i] = true;
            ground[i] = g;
            dy[i] = Mth.clamp(g - baseY, -2.5 * s, 2.0 * s);
        }

        double front = avg(dy, ok, 0, 1),
                hind = avg(dy, ok, 2, 3),
                right = avg(dy, ok, 0, 2),
                left = avg(dy, ok, 1, 3);
        double len = 52.0 / 16.0 * s, width = 38.0 / 16.0 * s;
        float wantPitch = (float) Mth.clamp(Math.atan2(front - hind, len), -0.32, 0.32);
        float wantRoll = (float) Mth.clamp(Math.atan2(right - left, width), -0.25, 0.25);
        float wantDrop = (float) Mth.clamp(Math.min(0.0, (front + hind) * 0.5) / s * 16.0, -20, 0);

        if (st == DragonData.SLEEP || st == DragonData.WAKE) {
            wantPitch = 0;
            wantRoll = 0;
        }
        float follow =
                (st == DragonData.SLEEP || st == DragonData.WAKE || st == DragonData.ROAR)
                        ? 0.03f
                        : 0.08f;
        sm.bodyPitch += (wantPitch - sm.bodyPitch) * ease(follow, sm);
        sm.bodyRoll += (wantRoll - sm.bodyRoll) * ease(follow, sm);
        sm.drop += (wantDrop - sm.drop) * ease(st == DragonData.WAKE ? 0.03f : 0.2f, sm);
        GeoBone body = c.bone("body"), root = c.bone("root");
        if (body != null) {
            body.setRotX(body.getRotX() + sm.bodyPitch);
            body.setRotZ(body.getRotZ() + sm.bodyRoll);
        }

        if (root != null) root.setPosY(sm.drop);

        for (int i = 0; i < 4; i++) {
            if (!ok[i]) continue;
            GeoBone up = c.bone(LEGS[i][0]),
                    mid = c.bone(LEGS[i][1]),
                    low = c.bone(LEGS[i][2]),
                    foot = c.bone(LEGS[i][3]);
            if (up == null || mid == null || low == null) continue;
            Matrix3f footRotBefore = normalise(get3(c.matrix(foot)));
            Vector3f H = c.pivot(up);
            Vec3 fw = c.world(c.pivot(foot));
            double wantAnkleY = ground[i] + ANKLE * s + lift[i];
            Vec3 targetW = new Vec3(fw.x, wantAnkleY, fw.z);

            Vec3 probe = new Vec3(fw.x, wantAnkleY + 0.25, fw.z);
            if (solid(c.level, probe) || ground[i] - baseY > 1.6 * s) {
                Vec3 hw = c.world(H);
                Vec3 dir = new Vec3(fw.x - hw.x, 0, fw.z - hw.z);
                double L = dir.length();
                if (L > 1e-3) {
                    dir = dir.scale(1 / L);
                    double braceY = baseY + 1.1 * s;
                    double t = 0;
                    for (; t < L + 1.0; t += 0.15) {
                        if (solid(c.level, new Vec3(hw.x + dir.x * t, braceY, hw.z + dir.z * t)))
                            break;
                    }
                    double back = Math.max(0, t - 0.5);
                    targetW = new Vec3(hw.x + dir.x * back, braceY, hw.z + dir.z * back);
                }
            }
            twoBone(c, up, mid, foot, H, c.model(targetW));

            Matrix3f parentNow = normalise(get3(c.matrix(low)));
            setLocal(foot, new Matrix3f(parentNow).transpose().mul(footRotBefore));
        }
    }

    static double avg(double[] v, boolean[] ok, int a, int b) {
        double s = 0;
        int n = 0;
        if (ok[a]) {
            s += v[a];
            n++;
        }
        if (ok[b]) {
            s += v[b];
            n++;
        }
        return n == 0 ? 0 : s / n;
    }

    static void twoBone(Ctx c, GeoBone up, GeoBone mid, GeoBone end, Vector3f H, Vector3f T) {
        Vector3f K = c.pivot(mid);
        Vector3f F = c.pivot(end);
        float a = K.distance(H), b = F.distance(K);
        float dist = Mth.clamp(T.distance(H), Math.abs(a - b) + 1e-3f, a + b - 1e-3f);
        Vector3f hk = new Vector3f(K).sub(H), kf = new Vector3f(F).sub(K);
        Vector3f n = new Vector3f(hk).cross(kf);
        if (n.lengthSquared() < 1e-8f) n.set(1, 0, 0);
        else n.normalize();
        float cur = angle(new Vector3f(H).sub(K), kf);
        float want =
                (float) Math.acos(Mth.clamp((a * a + b * b - dist * dist) / (2 * a * b), -1f, 1f));
        float delta = cur - want;
        if (Math.abs(delta) > 1e-4f)
            rotateModelSpace(c, mid, new Quaternionf().rotateAxis(delta, n));
        Vector3f F2 = c.pivot(end);
        Vector3f from = new Vector3f(F2).sub(H).normalize(),
                to = new Vector3f(T).sub(H).normalize();
        Quaternionf q = new Quaternionf().rotationTo(from, to);
        rotateModelSpace(c, up, q);
    }

    static float angle(Vector3f a, Vector3f b) {
        float d = a.dot(b) / Math.max(1e-6f, a.length() * b.length());
        return (float) Math.acos(Mth.clamp(d, -1f, 1f));
    }

    static void bendTail(Ctx c) {
        for (int i = 1; i < TAIL.length; i++) {
            GeoBone seg = c.bone(TAIL[i - 1]);
            GeoBone next = c.bone(TAIL[i]);
            if (seg == null || next == null) continue;
            if (!solid(c.level, c.world(c.pivot(next)))) continue;
            float baseY = seg.getRotY(), baseX = seg.getRotX();
            boolean freed = false;
            for (int k = 1; k <= 6 && !freed; k++) {
                float a = k * 0.12f;
                for (float sign : new float[] {1f, -1f}) {
                    seg.setRotY(baseY + sign * a);
                    if (!solid(c.level, c.world(c.pivot(next)))) {
                        freed = true;
                        break;
                    }
                }
                if (!freed) {
                    seg.setRotY(baseY);
                    seg.setRotX(baseX - a);
                    if (!solid(c.level, c.world(c.pivot(next)))) freed = true;
                    else seg.setRotX(baseX);
                }
            }
        }
    }

    static void bendWings(Ctx c) {
        for (String side : new String[] {"r", "l"}) {
            GeoBone root = c.bone("wing_" + side);
            if (root == null) continue;
            String[] probes = {
                "wing_hand_" + side,
                "wing_f1t_" + side,
                "wing_f2t_" + side,
                "wing_f3t_" + side,
                "wing_f4t_" + side,
                "wing_fore_" + side
            };
            float sg = side.equals("r") ? 1f : -1f;
            float base = root.getRotZ();
            for (int k = 0; k <= 7; k++) {
                root.setRotZ(base + sg * k * 0.11f);
                boolean hit = false;
                for (String p : probes) {
                    GeoBone b = c.bone(p);
                    if (b != null && solid(c.level, c.world(c.pivot(b)))) {
                        hit = true;
                        break;
                    }
                }
                if (!hit) break;
            }
        }
    }
}
