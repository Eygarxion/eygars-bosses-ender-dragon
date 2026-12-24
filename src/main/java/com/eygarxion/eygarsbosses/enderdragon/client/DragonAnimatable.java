package com.eygarxion.eygarsbosses.enderdragon.client;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;

import it.unimi.dsi.fastutil.ints.Int2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class DragonAnimatable implements GeoReplacedEntity {
    public static final DragonAnimatable INSTANCE = new DragonAnimatable();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static RawAnimation loop(String n) {
        return RawAnimation.begin().thenLoop("animation.ender_dragon." + n);
    }

    private static RawAnimation once(String n) {
        return RawAnimation.begin().thenPlay("animation.ender_dragon." + n);
    }

    private static RawAnimation hold(String n) {
        return RawAnimation.begin().thenPlayAndHold("animation.ender_dragon." + n);
    }

    private static final RawAnimation SLEEP = loop("sleep"),
            WAKE = hold("wake"),
            ROAR =
                    RawAnimation.begin()
                            .thenPlay("animation.ender_dragon.roar")
                            .thenLoop("animation.ender_dragon.idle"),
            TAKEOFF =
                    RawAnimation.begin()
                            .thenPlay("animation.ender_dragon.takeoff")
                            .thenLoop("animation.ender_dragon.fly"),
            FLY = loop("fly"),
            GLIDE = loop("glide"),
            HOVER = loop("hover"),
            LAND =
                    RawAnimation.begin()
                            .thenPlay("animation.ender_dragon.land")
                            .thenLoop("animation.ender_dragon.idle"),
            IDLE = loop("idle"),
            WALK = loop("walk"),
            DEATH_FALL = loop("death_fall"),
            DEATH = hold("death"),
            DEATH_CRASH = hold("death_crash"),
            ULT_RISE =
                    RawAnimation.begin()
                            .thenPlay("animation.ender_dragon.ult_rise")
                            .thenPlayAndHold("animation.ender_dragon.ult_charge"),
            ULT_CHARGE = hold("ult_charge"),
            ULT_FIRE = loop("ult_fire"),
            ULT_END =
                    RawAnimation.begin()
                            .thenPlay("animation.ender_dragon.ult_end")
                            .thenLoop("animation.ender_dragon.hover");
    private static final RawAnimation[] STATE_ANIMS = {
        SLEEP,
        WAKE,
        ROAR,
        TAKEOFF,
        FLY,
        GLIDE,
        HOVER,
        LAND,
        IDLE,
        WALK,
        DEATH_FALL,
        DEATH,
        ULT_RISE,
        ULT_CHARGE,
        ULT_FIRE,
        ULT_END
    };
    private static final RawAnimation[] ACTION_ANIMS = {
        null,
        once("fireball"),
        hold("breath_charge"),
        loop("breath_fire"),
        once("breath_end"),
        once("claw_right"),
        once("claw_left"),
        once("stomp"),
        once("tail_whip"),
        once("roar"),
        once("pin"),
        once("bite"),
        once("grab_shake"),
        RawAnimation.begin()
                .thenPlay("animation.ender_dragon.strafe_start")
                .thenLoop("animation.ender_dragon.strafe_fire"),
        loop("strafe_fire"),
        once("tail_slam")
    };

    private final Int2IntOpenHashMap lastState = new Int2IntOpenHashMap();
    private final Int2IntOpenHashMap lastAction = new Int2IntOpenHashMap();
    private final Int2DoubleOpenHashMap flapRate = new Int2DoubleOpenHashMap();

    private DragonAnimatable() {}

    @Override
    public EntityType<?> getReplacingEntityType() {
        return EntityType.ENDER_DRAGON;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new SmoothController<>(this, "move", 6, this::move));
        controllers.add(new ObservedController<>(this, "action", 3, this::action));
    }

    private static EnderDragon dragon(AnimationState<DragonAnimatable> s) {
        Entity e = s.getData(DataTickets.ENTITY);
        return e instanceof EnderDragon d ? d : null;
    }

    private PlayState move(AnimationState<DragonAnimatable> s) {
        EnderDragon d = dragon(s);
        if (d == null) return PlayState.STOP;
        int packed = d.getEntityData().get(DragonData.STATE);
        int st = DragonData.id(packed);
        if (d.dragonDeathTime > 0) st = DragonData.DEATH;
        if (lastState.getOrDefault(d.getId(), Integer.MIN_VALUE) != packed) {
            lastState.put(d.getId(), packed);
            s.getController().forceAnimationReset();
        }
        if (st == DragonData.WALK) {
            double sp = Math.sqrt(Math.pow(d.getX() - d.xo, 2) + Math.pow(d.getZ() - d.zo, 2));
            double base = 34.0 / 16.0 * DragonConfig.scale() / 32.0;
            s.getController().setAnimationSpeed(Math.max(0.55, Math.min(2.0, sp / base)));
        } else if (st == DragonData.FLY) {
            double vy = d.getY() - d.yo;
            double hs = Math.sqrt(Math.pow(d.getX() - d.xo, 2) + Math.pow(d.getZ() - d.zo, 2));
            double want =
                    0.92
                            + Math.max(0.0, vy) * 0.7
                            + (hs < 0.45 ? 0.22 : 0.0)
                            - Math.max(0.0, -vy) * 0.25;
            want = Math.max(0.8, Math.min(1.45, want));
            double cur = flapRate.getOrDefault(d.getId(), 1.0);
            cur += (want - cur) * 0.08;
            flapRate.put(d.getId(), cur);
            s.getController().setAnimationSpeed(cur);
        } else {
            s.getController().setAnimationSpeed(1.0);
        }
        if (st == DragonData.DEATH && d.getEntityData().get(DragonData.CRASHED))
            return s.setAndContinue(DEATH_CRASH);
        return s.setAndContinue(STATE_ANIMS[Math.max(0, Math.min(STATE_ANIMS.length - 1, st))]);
    }

    private PlayState action(AnimationState<DragonAnimatable> s) {
        EnderDragon d = dragon(s);
        if (d == null || d.dragonDeathTime > 0) return PlayState.STOP;
        int packed = d.getEntityData().get(DragonData.ACTION);
        int a = DragonData.id(packed);
        if (a == DragonData.NONE || a >= ACTION_ANIMS.length) {
            lastAction.put(d.getId(), packed);
            return PlayState.STOP;
        }
        if (lastAction.getOrDefault(d.getId(), Integer.MIN_VALUE) != packed) {
            lastAction.put(d.getId(), packed);
            s.getController().forceAnimationReset();
        }
        return s.setAndContinue(ACTION_ANIMS[a]);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
