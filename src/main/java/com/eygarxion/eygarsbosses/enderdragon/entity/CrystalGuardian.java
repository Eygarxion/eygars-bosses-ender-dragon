package com.eygarxion.eygarsbosses.enderdragon.entity;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;
import com.eygarxion.eygarsbosses.enderdragon.compat.Downed;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * A small wyvern that breaks out of a destroyed end crystal and goes for the player who destroyed
 * it. It circles, dives with its talons, snaps from the front, and now and then picks its target up
 * and carries it off the island.
 */
public class CrystalGuardian extends Monster implements GeoEntity {
    /** Drawn size: a wingspan of 14.5 blocks, a quarter of the dragon's. */
    public static final float SIZE = 1.75f;

    public static final int SPAWN = 0, FLY = 1, HOVER = 2, DIVE = 3, CARRY = 4;
    private static final int SPAWN_TICKS = 30;

    /** Sneak presses that break the grip, and how long one of them counts. */
    public static final int PRESSES = 6, PRESS_TICKS = 24;

    /** Top of the talons to the feet of a player who hangs from them. */
    private static final double HANG = 1.9;

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(CrystalGuardian.class, EntityDataSerializers.INT);

    private static RawAnimation clip(String n, boolean loop) {
        String full = "animation.crystal_guardian." + n;
        return loop
                ? RawAnimation.begin().thenLoop(full)
                : RawAnimation.begin().thenPlayAndHold(full);
    }

    private static final RawAnimation[] MOVES = {
        clip("spawn", false),
        clip("fly", true),
        clip("hover", true),
        clip("dive", true),
        clip("carry", true)
    };
    private static final RawAnimation DEATH = clip("death", false);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private UUID quarry, dragon;
    private int modeTicks, attackTimer = 40, grabTimer = 60, retreat, dragonGone, idle;
    private double orbit;
    private int orbitDir = 1;
    private float carryHurt;
    private int presses, pressTimer, overVoid;
    private boolean sneaking;
    private Vec3 carryDir = Vec3.ZERO;
    private Vec3 goal = Vec3.ZERO, spot = Vec3.ZERO;
    private int wedged;

    /** Only for drawing: how far the body leans into a turn and up or down. */
    public float lean, leanO, pitch, pitchO;

    public CrystalGuardian(EntityType<? extends CrystalGuardian> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 20;
        orbitDir = random.nextBoolean() ? 1 : -1;
        orbit = random.nextDouble() * Math.PI * 2;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 128);
    }

    /** Called when a player destroys an end crystal while the dragon lives. */
    public static void awaken(ServerLevel level, Vec3 at, Player breaker, EnderDragon dragon) {
        if (!DragonConfig.b(DragonConfig.GUARDIAN_ENABLED, true)
                || level.getDifficulty() == Difficulty.PEACEFUL
                || !fair(breaker)) return;
        int alive =
                level.getEntitiesOfClass(
                                CrystalGuardian.class,
                                new AABB(at, at).inflate(400),
                                LivingEntity::isAlive)
                        .size();
        if (alive >= DragonConfig.i(DragonConfig.GUARDIAN_LIMIT, 4)) return;
        CrystalGuardian g = ModRegistry.CRYSTAL_GUARDIAN.get().create(level);
        if (g == null) return;
        g.quarry = breaker.getUUID();
        g.dragon = dragon.getUUID();
        g.setPersistenceRequired();
        g.moveTo(at.x, at.y + 0.6, at.z, breaker.getYRot() + 180, 0);
        // the claws of a spire are too close together for it, and some have a cage as well
        g.noPhysics = true;
        g.turnTo(breaker.position(), 180);
        g.readConfig(true);
        level.addFreshEntity(g);
        level.playSound(
                null,
                at.x,
                at.y,
                at.z,
                SoundEvents.AMETHYST_CLUSTER_BREAK,
                SoundSource.HOSTILE,
                4f,
                0.6f);
    }

    private void readConfig(boolean heal) {
        var hp = getAttribute(Attributes.MAX_HEALTH);
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (hp != null) hp.setBaseValue(DragonConfig.d(DragonConfig.GUARDIAN_HEALTH, 80));
        if (dmg != null) dmg.setBaseValue(DragonConfig.d(DragonConfig.GUARDIAN_DAMAGE, 9));
        if (heal) setHealth(getMaxHealth());
    }

    private static boolean fair(Entity e) {
        return e instanceof Player p
                && p.isAlive()
                && !p.isSpectator()
                && (!p.isCreative() || DragonConfig.b(DragonConfig.TARGET_CREATIVE, false))
                && !Downed.is(p);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MODE, SPAWN);
    }

    public int mode() {
        return entityData.get(MODE);
    }

    private void setMode(int m) {
        entityData.set(MODE, m);
        modeTicks = 0;
    }

    @Override
    protected void registerGoals() {}

    private Player findQuarry() {
        if (quarry != null && level().getPlayerByUUID(quarry) instanceof Player p) {
            if (fair(p) && p.distanceToSqr(this) < 160 * 160) return p;
        }
        // The one who broke the crystal is down or gone, somebody else will do until they are back.
        Player best = null;
        double bd = 96 * 96;
        for (Player p : level().players()) {
            double d = p.distanceToSqr(this);
            if (d < bd && fair(p)) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        modeTicks++;
        if (grabTimer > 0) grabTimer--;
        if (retreat > 0) retreat--;
        if (tickCount == 1) readConfig(false);
        if (tickCount % 10 == 0 && dragonOver(sl)) {
            shatter();
            discard();
            return;
        }
        Player t = findQuarry();
        setTarget(t);
        idle = t == null ? idle + 1 : 0;
        if (idle > 2400) {
            shatter();
            discard();
            return;
        }
        if (mode() != SPAWN && noPhysics) {
            rise();
            return;
        }
        switch (mode()) {
            case SPAWN -> {
                // shoots up over the claws while it is still curled up
                steer(position().add(0, 3, 0), modeTicks < 12 ? 0.55 : 0.1, 0.3);
                if (t != null) turnTo(t.position(), 8);
                if (modeTicks == 15) {
                    voice(SoundEvents.PHANTOM_DEATH, 5f, 0.45f);
                    voice(SoundEvents.ENDER_DRAGON_GROWL, 2f, 1.7f);
                }
                if (modeTicks >= SPAWN_TICKS) setMode(FLY);
            }
            case HOVER -> snap(t);
            case DIVE -> dive(t);
            case CARRY -> carry(sl);
            default -> circle(t);
        }
        if (tickCount % 10 == 0) checkWedged();
    }

    /** Hangs between blocks instead of getting where it wants to be. */
    private void checkWedged() {
        boolean still = spot.distanceToSqr(position()) < 1;
        wedged = still && goal.distanceToSqr(position()) > 16 ? wedged + 1 : 0;
        spot = position();
        if (wedged < 3) return;
        wedged = 0;
        if (mode() == CARRY) letGo();
        noPhysics = true;
    }

    private void rise() {
        steer(position().add(0, 3, 0), 0.4, 0.2);
        if (!level().noCollision(this, getBoundingBox().inflate(1.5, 0.5, 1.5))) return;
        noPhysics = false;
        breakOff(15);
    }

    /** The guardians belong to the fight: no dragon, no guardians. */
    private boolean dragonOver(ServerLevel sl) {
        if (dragon == null) return false;
        Entity e = sl.getEntity(dragon);
        if (e instanceof EnderDragon d && d.isAlive() && !d.isDeadOrDying()) {
            dragonGone = 0;
            return false;
        }
        // The dragon's chunk may only be unloaded for a moment.
        return e != null || ++dragonGone > 12;
    }

    private void circle(Player t) {
        double r = retreat > 0 ? 19 : 14;
        orbit += orbitDir * 0.045;
        Vec3 c = t != null ? t.position() : new Vec3(0.5, 72, 0.5);
        Vec3 want =
                c.add(
                        Math.cos(orbit) * r,
                        (retreat > 0 ? 11 : 7) + Math.sin(tickCount * 0.09) * 1.2,
                        Math.sin(orbit) * r);
        steer(want, retreat > 0 ? 0.62 : 0.52, 0.09);
        turnAlong(9);
        if (t == null) return;
        if (retreat <= 0 && --attackTimer <= 0) {
            if (!sees(t)) {
                attackTimer = 15;
                orbitDir = -orbitDir;
                return;
            }
            if (random.nextFloat() < 0.35f) {
                setMode(HOVER);
            } else {
                setMode(DIVE);
                voice(SoundEvents.PHANTOM_SWOOP, 3f, 0.7f);
            }
        }
    }

    private boolean sees(Entity e) {
        return level().clip(
                                new ClipContext(
                                        getBoundingBox().getCenter(),
                                        e.getEyePosition(),
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this))
                        .getType()
                == HitResult.Type.MISS;
    }

    private void breakOff(int ticks) {
        retreat = ticks;
        attackTimer = 25 + random.nextInt(30);
        if (random.nextInt(3) == 0) orbitDir = -orbitDir;
        orbit = Math.atan2(getZ(), getX());
        if (getTarget() != null)
            orbit =
                    Math.atan2(getZ() - getTarget().getZ(), getX() - getTarget().getX())
                            + orbitDir * 0.8;
        setMode(FLY);
    }

    private void dive(Player t) {
        if (t == null || modeTicks > 60) {
            breakOff(20);
            return;
        }
        Vec3 aim =
                t.position()
                        .add(0, t.getBbHeight() * 0.6, 0)
                        .add(t.getDeltaMovement().multiply(4, 0, 4));
        steer(aim, 0.98, 0.16);
        turnAlong(16);
        if (!getBoundingBox().inflate(0.5, 0.5, 0.5).intersects(t.getBoundingBox())) return;
        if (grabTimer <= 0
                && random.nextFloat() < 0.6f
                && DragonConfig.b(DragonConfig.GUARDIAN_GRAB, true)
                && grab(t)) return;
        triggerAnim("attack", "claw");
        strike(t, 1f, 0.9);
        breakOff(35);
    }

    /** Holds still in front of the player and bites two or three times. */
    private void snap(Player t) {
        if (t == null || modeTicks > 95) {
            breakOff(30);
            return;
        }
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 0.01) away = new Vec3(1, 0, 0);
        Vec3 want = t.position().add(away.normalize().scale(4.4)).add(0, 0.2, 0);
        double gap = position().distanceTo(want);
        steer(want, Mth.clamp(gap * 0.2, 0.05, 0.6), 0.2);
        turnTo(t.position(), 14);
        int beat = modeTicks % 24;
        if (gap > 2.2 && beat < 4) return;
        if (beat == 6) triggerAnim("attack", "bite");
        if (beat == 11 && distanceTo(t) < 5.8 && sees(t)) {
            strike(t, 0.8f, 0.35);
            playSound(SoundEvents.PHANTOM_BITE, 1.5f, 0.7f);
        }
    }

    private void strike(LivingEntity t, float share, double knock) {
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * share;
        if (t.hurt(damageSources().mobAttack(this), dmg)) {
            Vec3 v = t.position().subtract(position()).multiply(1, 0, 1);
            v = v.lengthSqr() < 0.01 ? getLookAngle() : v.normalize();
            t.knockback(knock, -v.x, -v.z);
        }
    }

    private boolean grab(Player p) {
        if (p.isPassenger() || p.isVehicle() || p.isFallFlying()) return false;
        // Room for the wyvern above the head of the player, or they would both sit in a wall.
        Vec3 over = new Vec3(p.getX(), p.getY() + HANG, p.getZ());
        AABB room = getBoundingBox().move(over.subtract(position()));
        if (!level().noCollision(this, room.expandTowards(0, 1.5, 0))) return false;
        setPos(over.x, over.y, over.z);
        if (!p.startRiding(this, true)) return false;
        p.hurt(
                damageSources().mobAttack(this),
                (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5f);
        presses = 0;
        overVoid = 0;
        carryHurt = 0;
        sneaking = true;
        // Straight out to the nearest edge of the island, which is away from its middle.
        Vec3 out = new Vec3(getX(), 0, getZ());
        carryDir =
                out.lengthSqr() < 16
                        ? Vec3.directionFromRotation(0, random.nextFloat() * 360)
                        : out.normalize();
        setDeltaMovement(0, 0.4, 0);
        setMode(CARRY);
        voice(SoundEvents.PHANTOM_AMBIENT, 4f, 0.5f);
        voice(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 2f, 0.6f);
        tellGrip(p);
        return true;
    }

    private Player prey() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    private void letGo() {
        grabTimer = 260 + random.nextInt(140);
        Player p = prey();
        if (p != null) {
            p.stopRiding();
            p.fallDistance = 0;
            p.setDeltaMovement(getDeltaMovement().multiply(0.5, 0, 0.5));
            p.hurtMarked = true;
            if (p instanceof ServerPlayer sp) sp.displayClientMessage(Component.empty(), true);
        }
        breakOff(50);
    }

    private void carry(ServerLevel sl) {
        Player p = prey();
        if (p == null || !fair(p) || modeTicks > 360) {
            letGo();
            return;
        }
        if (pressTimer > 0 && --pressTimer == 0) presses = 0;
        if (modeTicks % 10 == 0) tellGrip(p);

        // The dragon's island has pillars, go around them instead of into them.
        Vec3 eye = getBoundingBox().getCenter();
        Vec3 dir = carryDir;
        for (float turn : new float[] {0, 0.5f, -0.5f, 1f, -1f, 1.5f, -1.5f}) {
            Vec3 d = carryDir.yRot(turn);
            if (free(eye, d, 12) && free(eye.subtract(0, 2.6, 0), d, 12)) {
                dir = d;
                break;
            }
        }
        double top = -1e9;
        for (double a = 0; a <= 12; a += 4) top = Math.max(top, ground(sl, dir, a));
        boolean land = ground(sl, dir, 0) > sl.getMinBuildHeight() + 1;
        overVoid = land ? 0 : overVoid + 1;
        // Low enough that breaking free above the ground hurts but does not kill.
        double y =
                top > sl.getMinBuildHeight() + 1
                        ? top + HANG + Math.min(8.5, 2 + modeTicks * 0.12)
                        : getY();
        double speed = Math.min(0.5, 0.12 + modeTicks * 0.008);
        steer(
                new Vec3(getX() + dir.x * 10, y, getZ() + dir.z * 10),
                speed,
                0.14,
                Mth.clamp((y - getY()) * 0.12, -0.3, 0.34));
        turnAlong(6);
        if (overVoid > 16) {
            voice(SoundEvents.PHANTOM_AMBIENT, 4f, 0.8f);
            letGo();
        }
    }

    private double ground(ServerLevel sl, Vec3 dir, double ahead) {
        BlockPos at = BlockPos.containing(getX() + dir.x * ahead, 0, getZ() + dir.z * ahead);
        return sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
    }

    private boolean free(Vec3 from, Vec3 dir, double far) {
        return level().clip(
                                new ClipContext(
                                        from,
                                        from.add(dir.scale(far)),
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this))
                        .getType()
                == HitResult.Type.MISS;
    }

    /**
     * Asked every tick by the player who hangs here, with the state of their sneak key. Holding it
     * does nothing, every new press loosens the grip.
     */
    public boolean struggle(Player p, boolean sneak) {
        boolean press = sneak && !sneaking;
        sneaking = sneak;
        if (!press || mode() != CARRY) return false;
        presses++;
        pressTimer = PRESS_TICKS;
        playSound(SoundEvents.CHAIN_STEP, 1.2f, 0.7f + presses * 0.12f);
        if (presses >= PRESSES) {
            playSound(SoundEvents.CHAIN_BREAK, 1.6f, 0.8f);
            letGo();
            return false;
        }
        tellGrip(p);
        return false;
    }

    private void tellGrip(Player p) {
        MutableComponent bar = Component.empty();
        for (int i = 0; i < PRESSES; i++)
            bar.append(
                    Component.literal("\u258c")
                            .withStyle(
                                    i < presses
                                            ? ChatFormatting.LIGHT_PURPLE
                                            : ChatFormatting.DARK_GRAY));
        p.displayClientMessage(
                Component.translatable(
                                EygarsEnderDragon.MODID + ".guardian.struggle",
                                Component.keybind("key.sneak"))
                        .append("  ")
                        .append(bar),
                true);
    }

    @Override
    protected void positionRider(Entity e, Entity.MoveFunction move) {
        Vec3 f = Vec3.directionFromRotation(0, yBodyRot).scale(-0.05);
        move.accept(e, getX() + f.x, getY() - HANG, getZ() + f.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        return e.position();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    // The player who is being carried can hit back.
    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    private void steer(Vec3 to, double speed, double grip) {
        steer(to, speed, grip, Double.NaN);
    }

    private void steer(Vec3 to, double speed, double grip, double climb) {
        goal = to;
        Vec3 d = to.subtract(position());
        double len = d.length();
        Vec3 want = len < 1e-3 ? Vec3.ZERO : d.scale(Math.min(speed, len) / len);
        if (!Double.isNaN(climb)) {
            Vec3 flat = d.multiply(1, 0, 1);
            flat = flat.lengthSqr() < 1e-6 ? Vec3.ZERO : flat.normalize().scale(speed);
            want = new Vec3(flat.x, climb, flat.z);
        } else if (mode() != SPAWN && !noPhysics && len > 4) {
            want = around(d.scale(1 / len)).scale(speed);
        }
        if (horizontalCollision) want = want.add(0, 0.25, 0);
        setDeltaMovement(getDeltaMovement().lerp(want, grip));
    }

    /** Past what is in the way, or over it. */
    private Vec3 around(Vec3 dir) {
        if (open(dir)) return dir;
        for (double up : new double[] {0.3, 1, 2.5})
            for (float turn : new float[] {0.7f, -0.7f, 1.5f, -1.5f}) {
                Vec3 v = dir.yRot(turn * orbitDir).add(0, up, 0).normalize();
                if (open(v)) return v;
            }
        return new Vec3(0, 1, 0);
    }

    private boolean open(Vec3 dir) {
        for (double far = 1.2; far < 5; far += 1.2)
            if (!level().noCollision(this, getBoundingBox().move(dir.scale(far)))) return false;
        return true;
    }

    private void turnTo(Vec3 p, float rate) {
        double dx = p.x - getX(), dz = p.z - getZ();
        if (dx * dx + dz * dz < 1e-4) return;
        face((float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG), rate);
    }

    private void turnAlong(float rate) {
        Vec3 v = getDeltaMovement();
        if (v.horizontalDistanceSqr() < 0.004) return;
        face((float) (Mth.atan2(-v.x, v.z) * Mth.RAD_TO_DEG), rate);
    }

    private void face(float yaw, float rate) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, rate));
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) return;
        if (isDeadOrDying()) {
            setDeltaMovement(getDeltaMovement().scale(0.94).add(0, -0.045, 0));
        }
        move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override
    protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.getEntity() instanceof EnderDragon
                || src.getEntity() instanceof CrystalGuardian
                || src.is(DamageTypeTags.IS_FALL)
                || src.is(net.minecraft.world.damagesource.DamageTypes.DRAGON_BREATH)
                || src.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
        // The crystal it comes out of has just exploded.
        if (tickCount < 20 && src.is(DamageTypeTags.IS_EXPLOSION)) return false;
        float before = getHealth();
        boolean hit = super.hurt(src, amount);
        if (hit && !level().isClientSide && mode() == CARRY && isAlive()) {
            carryHurt += before - getHealth();
            if (carryHurt >= getMaxHealth() * 0.25f) {
                playSound(SoundEvents.CHAIN_BREAK, 1.6f, 0.8f);
                letGo();
            }
        }
        return hit;
    }

    @Override
    public void die(DamageSource src) {
        noPhysics = false;
        ejectPassengers();
        super.die(src);
        voice(SoundEvents.GLASS_BREAK, 3f, 0.5f);
    }

    @Override
    protected void tickDeath() {
        if (deathTime == 18 && !level().isClientSide) shatter();
        super.tickDeath();
    }

    private void shatter() {
        ejectPassengers();
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 c = getBoundingBox().getCenter();
        sl.sendParticles(
                new BlockParticleOption(
                        ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()),
                c.x,
                c.y,
                c.z,
                90,
                0.9,
                0.6,
                0.9,
                0.25);
        sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, 0.5, 0.4, 0.5, 0.18);
        voice(SoundEvents.AMETHYST_CLUSTER_BREAK, 3f, 0.7f);
    }

    private void voice(SoundEvent s, float volume, float tone) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, volume, tone);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f + random.nextFloat() * 0.15f;
    }

    @Override
    protected float getSoundVolume() {
        return 1.6f;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        leanO = lean;
        pitchO = pitch;
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float turn = Mth.wrapDegrees(getYRot() - yRotO);
        boolean level = mode() == HOVER || mode() == SPAWN || isDeadOrDying();
        lean += (Mth.clamp(level ? 0 : turn * 5, -40, 40) - lean) * 0.2f;
        float up =
                level || flat + Math.abs(dy) < 0.05
                        ? 0
                        : (float) (Mth.atan2(dy, Math.max(flat, 0.12)) * Mth.RAD_TO_DEG);
        pitch += (Mth.clamp(up * (mode() == CARRY ? 0.4f : 1), -55, 45) - pitch) * 0.2f;
        if (isAlive()) {
            int beat =
                    switch (mode()) {
                        case FLY -> 24;
                        case HOVER -> 19;
                        case CARRY -> 17;
                        default -> 0;
                    };
            if (beat > 0 && tickCount % beat == 0)
                level().playLocalSound(
                                getX(),
                                getY(),
                                getZ(),
                                SoundEvents.PHANTOM_FLAP,
                                SoundSource.HOSTILE,
                                1.6f,
                                0.6f + random.nextFloat() * 0.1f,
                                false);
            if (random.nextInt(5) == 0)
                level().addParticle(
                                ParticleTypes.WITCH,
                                getRandomX(0.7),
                                getRandomY(),
                                getRandomZ(0.7),
                                0,
                                0,
                                0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (quarry != null) tag.putUUID("Quarry", quarry);
        if (dragon != null) tag.putUUID("Dragon", dragon);
        tag.putInt("GrabTimer", grabTimer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        quarry = tag.hasUUID("Quarry") ? tag.getUUID("Quarry") : null;
        dragon = tag.hasUUID("Dragon") ? tag.getUUID("Dragon") : null;
        grabTimer = Math.max(60, tag.getInt("GrabTimer"));
        if (dragon != null) setMode(FLY);
        setNoGravity(true);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar r) {
        r.add(
                new AnimationController<>(
                        this,
                        "move",
                        5,
                        s -> {
                            // Nothing to blend from when it comes out of the crystal.
                            s.getController().transitionLength(mode() == SPAWN ? 0 : 5);
                            return s.setAndContinue(
                                    isDeadOrDying()
                                            ? DEATH
                                            : MOVES[Mth.clamp(mode(), 0, MOVES.length - 1)]);
                        }));
        r.add(
                new AnimationController<>(this, "attack", 2, s -> PlayState.STOP)
                        .triggerableAnim(
                                "bite",
                                RawAnimation.begin().thenPlay("animation.crystal_guardian.bite"))
                        .triggerableAnim(
                                "claw",
                                RawAnimation.begin().thenPlay("animation.crystal_guardian.claw")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
