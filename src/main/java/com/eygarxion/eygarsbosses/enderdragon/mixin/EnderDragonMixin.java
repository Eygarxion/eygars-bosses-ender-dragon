package com.eygarxion.eygarsbosses.enderdragon.mixin;

import com.eygarxion.eygarsbosses.enderdragon.ClientHooks;
import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonBrain;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonHitboxes;
import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin extends Mob implements DragonAccess {
    static {
        DragonData.STATE = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
        DragonData.ACTION =
                SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
        DragonData.HELD = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
        DragonData.TARGET =
                SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
        DragonData.JET =
                SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.VECTOR3);
        DragonData.DECAY = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
        DragonData.BITE_AT =
                SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.VECTOR3);
        DragonData.CRASHED =
                SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.BOOLEAN);
    }

    @Unique private DragonBrain eygarsDragon$brain;

    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    @org.spongepowered.asm.mixin.Mutable
    private EnderDragonPart[] subEntities;

    @Unique private int eygarsDragon$hitTick = -1;
    @Unique private DamageSource eygarsDragon$hitSrc;
    @Unique private Entity eygarsDragon$hitBy;
    @Unique private float eygarsDragon$deathYaw;
    @Unique private int eygarsDragon$deathExtra;

    @Override
    public int eygarsDragon$deathTicks() {
        EnderDragon self = (EnderDragon) (Object) this;
        return self.dragonDeathTime
                + (self.dragonDeathTime >= DragonAccess.DEATH_HOLD_AT
                        ? eygarsDragon$deathExtra
                        : 0);
    }

    protected EnderDragonMixin(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void eygarsDragon$moreParts(
            EntityType<? extends EnderDragon> type, Level level, CallbackInfo ci) {
        if (!DragonConfig.enabled() || !DragonConfig.b(DragonConfig.ANIMATED_HITBOXES, true))
            return;
        EnderDragon self = (EnderDragon) (Object) this;
        this.subEntities = DragonHitboxes.makeParts(self, this.subEntities);

        this.setId(
                EntityAccessor.eygarsDragon$counter().getAndAdd(this.subEntities.length + 1) + 1);
    }

    // The attribute stops at 1024, the maxHealth option goes higher. Modifiers of other mods
    // count the same way as in AttributeInstance.
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        AttributeInstance hp =
                DragonConfig.enabled() && attribute.equals(Attributes.MAX_HEALTH)
                        ? this.getAttribute(attribute)
                        : null;
        if (hp == null
                || !(attribute.value() instanceof RangedAttribute range)
                || hp.getBaseValue() <= range.getMaxValue())
            return super.getAttributeValue(attribute);
        double flat = hp.getBaseValue(), share = 1, total = 1;
        for (AttributeModifier m : hp.getModifiers()) {
            switch (m.operation()) {
                case ADD_VALUE -> flat += m.amount();
                case ADD_MULTIPLIED_BASE -> share += m.amount();
                case ADD_MULTIPLIED_TOTAL -> total *= 1 + m.amount();
            }
        }
        return Math.max(range.getMinValue(), flat * share * total);
    }

    @Override
    public DragonBrain eygarsDragon$brain() {
        if (eygarsDragon$brain == null)
            eygarsDragon$brain = new DragonBrain((EnderDragon) (Object) this);
        return eygarsDragon$brain;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        if (!DragonConfig.enabled()) return super.getBoundingBoxForCulling();
        double s = DragonConfig.scale() / 1.6;
        return this.getBoundingBox()
                .inflate(30 * s, 0, 30 * s)
                .expandTowards(0, 18 * s, 0)
                .expandTowards(0, -4, 0);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void eygarsDragon$defineData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(DragonData.STATE, DragonData.FLY);
        builder.define(DragonData.ACTION, DragonData.NONE);
        builder.define(DragonData.TARGET, -1);
        builder.define(DragonData.HELD, -1);
        builder.define(DragonData.DECAY, 0);
        builder.define(DragonData.JET, new Vector3f(0, DragonData.JET_NONE, 0));
        builder.define(DragonData.BITE_AT, new Vector3f(0, DragonData.JET_NONE, 0));
        builder.define(DragonData.CRASHED, false);
    }

    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$aiStep(CallbackInfo ci) {
        if (!DragonConfig.enabled()) return;
        EnderDragon self = (EnderDragon) (Object) this;
        if (this.level().isClientSide) {
            this.noCulling = true;
            if (this.lerpSteps > 0) {
                this.lerpPositionAndRotationStep(
                        this.lerpSteps,
                        this.lerpX,
                        this.lerpY,
                        this.lerpZ,
                        this.lerpYRot,
                        this.lerpXRot);
                --this.lerpSteps;
            }
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();

            ((EnderDragonAccessor) (Object) this).eygarsDragon$checkCrystals();
            eygarsDragon$brain().clientTick();
            if (ClientHooks.dragonTick != null) ClientHooks.dragonTick.accept(self);
        } else {
            eygarsDragon$brain().serverTick();
        }
        ci.cancel();
    }

    @Inject(
            method =
                    "hurt(Lnet/minecraft/world/entity/boss/EnderDragonPart;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void eygarsDragon$hurtPart(
            EnderDragonPart part,
            DamageSource src,
            float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (!DragonConfig.enabled() || this.level().isClientSide) return;
        if (eygarsDragon$brain().invulnerable()) {
            cir.setReturnValue(false);
            return;
        }

        if (this.tickCount == eygarsDragon$hitTick
                && (src == eygarsDragon$hitSrc
                        || (src.getDirectEntity() != null
                                && src.getDirectEntity() == eygarsDragon$hitBy))) {
            cir.setReturnValue(false);
            return;
        }
        eygarsDragon$hitTick = this.tickCount;
        eygarsDragon$hitSrc = src;
        eygarsDragon$hitBy = src.getDirectEntity();
        eygarsDragon$brain().onHurt(src);

        EnderDragon self = (EnderDragon) (Object) this;
        if (self.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING) {
            cir.setReturnValue(false);
            return;
        }
        float dmg = part == self.head ? amount : amount * 0.7f;
        dmg *= (float) (1 - eygarsDragon$brain().resistance());
        if (dmg < 0.01f) {
            cir.setReturnValue(false);
            return;
        }
        if (src.getEntity() instanceof Player
                || src.is(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS)) {
            ((EnderDragonAccessor) self).eygarsDragon$reallyHurt(src, dmg);
            if (self.isDeadOrDying()) {
                self.setHealth(1.0f);
                self.getPhaseManager().setPhase(EnderDragonPhase.DYING);
            }
        }
        cir.setReturnValue(true);
    }

    @Inject(method = "onCrystalDestroyed", at = @At("HEAD"))
    private void eygarsDragon$guardian(
            EndCrystal crystal, BlockPos pos, DamageSource src, CallbackInfo ci) {
        if (!DragonConfig.enabled()
                || !(this.level() instanceof ServerLevel level)
                || !(src.getEntity() instanceof Player breaker)
                || this.isDeadOrDying()
                || eygarsDragon$brain().state() == DragonData.DEATH_FALL) return;
        CrystalGuardian.awaken(level, crystal.position(), breaker, (EnderDragon) (Object) this);
    }

    @Inject(method = "tickDeath", at = @At("HEAD"), cancellable = true)
    private void eygarsDragon$deathHead(CallbackInfo ci) {
        eygarsDragon$deathYaw = this.getYRot();
        if (!DragonConfig.enabled()) return;
        EnderDragon self = (EnderDragon) (Object) this;
        if (!this.level().isClientSide)
            self.getEntityData().set(DragonData.DECAY, DragonAccess.deathTicks(self) + 1);

        if (self.dragonDeathTime == DragonAccess.DEATH_HOLD_AT
                && eygarsDragon$deathExtra < DragonAccess.DEATH_EXTRA) {
            eygarsDragon$deathExtra++;
            if (!this.level().isClientSide) eygarsDragon$brain().deathMove();
            ci.cancel();
        }
    }

    @Redirect(
            method = "tickDeath",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void eygarsDragon$deathMove(EnderDragon self, MoverType type, Vec3 delta) {
        if (!DragonConfig.enabled()) {
            self.move(type, delta);
            return;
        }
        eygarsDragon$brain().deathMove();
    }

    @Inject(method = "tickDeath", at = @At("TAIL"))
    private void eygarsDragon$deathTail(CallbackInfo ci) {
        if (!DragonConfig.enabled()) return;
        this.setYRot(eygarsDragon$deathYaw);
        this.yRotO = eygarsDragon$deathYaw;
        this.yBodyRot = eygarsDragon$deathYaw;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void eygarsDragon$save(CompoundTag tag, CallbackInfo ci) {
        eygarsDragon$brain().save(tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void eygarsDragon$load(CompoundTag tag, CallbackInfo ci) {
        eygarsDragon$brain().load(tag);
    }

    @org.spongepowered.asm.mixin.injection.ModifyConstant(
            method = "checkCrystals",
            constant = @org.spongepowered.asm.mixin.injection.Constant(doubleValue = 32.0))
    private double eygarsDragon$crystalRange(double r) {
        return DragonConfig.enabled() ? DragonConfig.d(DragonConfig.CRYSTAL_RANGE, 160.0) : r;
    }

    // Vanilla adds one point every 10 ticks, no matter how many players there are.
    @org.spongepowered.asm.mixin.injection.ModifyConstant(
            method = "checkCrystals",
            constant = @org.spongepowered.asm.mixin.injection.Constant(floatValue = 1.0f))
    private float eygarsDragon$crystalHeal(float heal) {
        return DragonConfig.enabled() && !this.level().isClientSide
                ? eygarsDragon$brain().crystalHeal() * 0.5f
                : heal;
    }
}
