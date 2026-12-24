package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonHitboxes;
import com.eygarxion.eygarsbosses.enderdragon.rig.AnimObserver;

import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;

import java.util.Arrays;
import java.util.List;

public final class AnimObserverImpl {
    private AnimObserverImpl() {}

    static final Int2LongOpenHashMap DRAWN = new Int2LongOpenHashMap();

    static void drawn(Entity e) {
        DRAWN.put(e.getId(), e.level().getGameTime());
    }

    public static AnimObserver.Observed read(Entity e) {
        if (!(e instanceof EnderDragon)) return null;
        long seen = DRAWN.getOrDefault(e.getId(), Long.MIN_VALUE);
        if (e.level().getGameTime() - seen > 3) return null;
        AnimatableManager<?> m =
                DragonAnimatable.INSTANCE.getAnimatableInstanceCache().getManagerForId(e.getId());
        if (m == null) return null;
        AnimObserver.Layer move = layer(m.getAnimationControllers().get("move"));
        if (move == null) return null;
        return new AnimObserver.Observed(move, layer(m.getAnimationControllers().get("action")));
    }

    static List<String> actionBones(EnderDragon d) {
        AnimatableManager<?> m =
                DragonAnimatable.INSTANCE.getAnimatableInstanceCache().getManagerForId(d.getId());
        AnimationController<?> c = m == null ? null : m.getAnimationControllers().get("action");
        if (c == null || c.getCurrentAnimation() == null) return List.of();
        return Arrays.stream(c.getCurrentAnimation().animation().boneAnimations())
                .map(b -> b.boneName())
                .toList();
    }

    /** 0 to 1 through the walk clip, NaN while it does not walk. */
    static double walkPhase(EnderDragon d) {
        AnimObserver.Observed o = read(d);
        if (o == null || o.move().blending() || !o.move().anim().endsWith(".walk"))
            return Double.NaN;
        return o.move().tick() / DragonHitboxes.STRIDE_TICKS;
    }

    private static AnimObserver.Layer layer(AnimationController<?> c) {
        if (c == null || c.getCurrentAnimation() == null) return null;
        AnimationController.State st = c.getAnimationState();
        if (st == AnimationController.State.STOPPED) return null;
        double t =
                c instanceof SmoothController<?> sc
                        ? sc.observedTick
                        : c instanceof ObservedController<?> oc ? oc.observedTick : Double.NaN;
        if (Double.isNaN(t)) return null;
        return new AnimObserver.Layer(
                c.getCurrentAnimation().animation().name(),
                t,
                st == AnimationController.State.TRANSITIONING);
    }
}
