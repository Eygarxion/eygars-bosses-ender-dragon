package com.eygarxion.eygarsbosses.enderdragon.boss;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.block.EnderFireBlock;
import com.eygarxion.eygarsbosses.enderdragon.compat.Downed;
import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;
import com.eygarxion.eygarsbosses.enderdragon.entity.EnderFireballEntity;
import com.eygarxion.eygarsbosses.enderdragon.mixin.EnderDragonAccessor;
import com.eygarxion.eygarsbosses.enderdragon.mixin.EnderDragonPartAccessor;
import com.eygarxion.eygarsbosses.enderdragon.rig.NeckStrike;
import com.eygarxion.eygarsbosses.enderdragon.world.EndIsland;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public class DragonBrain {
    static final int T_WAKE = 146, T_ROAR = 58, T_TAKEOFF = 50, T_LAND = 42, T_LAND_CONTACT = 17;
    static final int T_FIREBALL = 23, T_FIREBALL_SPAWN = 12, T_CHARGE = 52, T_BREATH_END = 23;
    static final int T_CLAW = 31, T_STOMP = 41, T_STOMP_HIT = 20, T_TAIL = 43, T_GROUND_ROAR = 55;
    static final int TAKEOFF_LIFT = 16, TAKEOFF_SLAM = 18;
    static final int T_CLAW_A = 13, T_CLAW_B = 17;
    static final int T_PIN = 63, T_PIN_HIT = 16, T_PIN_RELEASE = 46;
    static final int T_BITE = 33, T_BITE_LOCK = 10, T_BITE_A = 13, T_BITE_B = 15;
    static final int T_GRAB = 67, T_GRAB_THROW = 52;
    static final int T_TAIL_A = 13, T_TAIL_B = 23;
    static final int T_SLAM = 47, T_SLAM_HIT = 22;
    static final int T_STRAFE_START = 12;
    static final int T_ULT_RISE = 50, T_ULT_CHARGE = 120, T_ULT_BURST = 112, T_ULT_END = 38;

    private final EnderDragon d;
    private boolean initialised;
    private int state = DragonData.FLY, stateTicks, stateSeq;
    private int action = DragonData.NONE, actionTicks, actionSeq;
    private int savedState = -1;
    private LivingEntity target;
    private int noTargetTicks;
    private Vec3 waypoint;
    private Vec3 landingSpot;
    private boolean approachLanding;
    private Vec3 hoverPoint;
    private int attackTimer = 120;
    private int groundTicks, groundCooldown = 160, groundAttackTimer;
    private int glideTimer = 160;
    private boolean enraged;
    private Vec3 breathAim = new Vec3(0, 0, 1);
    private int breathTicksLeft;
    private double vy;
    private Vec3 sleepAnchor;
    private float sleepYaw;

    private int waypointTicks, approachTicks, tailStreak, biteStreak;
    private boolean returningHome;
    private int aloneTicks;
    private long lastPlayerTime = -1;

    private int spitsLeft, spitDelay;
    private Vec3 strafeA, strafeB;
    private int strafePhase;

    private Vec3 biteAt;
    private final PartyPower party = new PartyPower();
    private int partyTick, playersHere;

    private LivingEntity held;
    private Vec3 heldVel = Vec3.ZERO;

    private boolean ultUsed, ultPending;
    private Vec3 ultPoint;
    private Vec3 ultAim = new Vec3(0, -1, 0);
    private int ultTicksLeft;
    private int unlinkIn = 40;
    private final Set<Integer> hitThisAction = new HashSet<>();

    public DragonBrain(EnderDragon dragon) {
        this.d = dragon;
    }

    public int state() {
        return state;
    }

    public int action() {
        return action;
    }

    public LivingEntity target() {
        return target;
    }

    private static double sf() {
        return DragonConfig.scale() / 1.6;
    }

    private double aggression() {
        double hp = d.getHealth() / Math.max(1f, d.getMaxHealth());
        return 1.0 + (1.0 - hp) * DragonConfig.d(DragonConfig.AGGRESSION_SCALE, 1.0);
    }

    public static Vec3 forward(float yaw) {
        float r = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    public static Vec3 modelToWorld(EnderDragon d, float[] p, float yaw) {
        double s = DragonConfig.scale() / 16.0;
        double x = p[0] * s, y = p[1] * s, z = p[2] * s;
        double th = Math.toRadians(180.0 - yaw);
        double c = Math.cos(th), sn = Math.sin(th);
        return new Vec3(d.getX() + x * c + z * sn, d.getY() + y, d.getZ() - x * sn + z * c);
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(-(to.x - from.x), to.z - from.z) * Mth.RAD_TO_DEG);
    }

    /** How far the hits of the claws lie from the body, 1 is the animated paw itself. */
    public static double clawStretch() {
        return 1 + (DragonConfig.d(DragonConfig.CLAW_REACH, 9.0) - 9.0) / 7.6;
    }

    /** The same for the tail. */
    public static double tailStretch() {
        return 1 + (DragonConfig.d(DragonConfig.TAIL_REACH, 18.0) - 18.0) / 16.0;
    }

    /** Moves a point of the model away from the body, or closer to it. */
    public static Vec3 stretched(EnderDragon d, Vec3 p, double k) {
        if (k == 1) return p;
        return new Vec3(d.getX() + (p.x - d.getX()) * k, p.y, d.getZ() + (p.z - d.getZ()) * k);
    }

    private ServerLevel level() {
        return (ServerLevel) d.level();
    }

    private void setState(int s) {
        if (s == DragonData.SLEEP) {
            party.clear();
            applyParty();
        }
        partyTick = 0;
        state = s;
        stateTicks = 0;
        stateSeq++;
        d.getEntityData().set(DragonData.STATE, s | ((stateSeq & 0xFFFFFF) << 8));
    }

    private void setAction(int a) {
        hitThisAction.clear();
        if (a != DragonData.PIN && a != DragonData.GRAB) held = null;
        if ((action == DragonData.BREATH_FIRE
                        || action == DragonData.STRAFE_FIRE
                        || action == DragonData.BREATH_CHARGE)
                && a != DragonData.BREATH_FIRE
                && a != DragonData.STRAFE_FIRE
                && a != DragonData.BREATH_CHARGE
                && state != DragonData.ULT_FIRE) clearJet();
        action = a;
        actionTicks = 0;
        actionSeq++;
        d.getEntityData().set(DragonData.ACTION, a | ((actionSeq & 0xFFFFFF) << 8));
    }

    public void forceState(int s) {
        setAction(DragonData.NONE);
        if (DragonData.ultimate(s)) {
            ultUsed = false;
            startUltimate();
            return;
        }
        setState(s);
        if (s == DragonData.SLEEP) placeSleeping();
    }

    public void forceAction(int a) {
        setAction(a);
        if (a == DragonData.BREATH_FIRE)
            breathTicksLeft = DragonConfig.i(DragonConfig.BREATH_TICKS, 120);
    }

    private BlockPos origin() {
        BlockPos o = d.getFightOrigin();
        return o == null ? BlockPos.ZERO : o;
    }

    public static double groundAt(Level level, double x, double z, double y0) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        int top = Mth.floor(y0);
        for (int y = top; y > top - 64 && y > level.getMinBuildHeight(); y--) {
            mp.set(Mth.floor(x), y, Mth.floor(z));
            var st = level.getBlockState(mp);
            if (st.isAir()) continue;
            VoxelShape sh = st.getCollisionShape(level, mp);
            if (!sh.isEmpty()) return y + sh.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    private double surfaceY(double x, double z) {
        return level().getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    /** Someone the dragon may go after. Downed players are left to their friends. */
    private boolean validTarget(LivingEntity e) {
        return present(e) && !Downed.is(e);
    }

    private boolean present(LivingEntity e) {
        if (e == null || !e.isAlive() || e.level() != d.level()) return false;
        if (e instanceof Player p) {
            if (p.isSpectator()) return false;
            if (p.isCreative() && !DragonConfig.b(DragonConfig.TARGET_CREATIVE, false))
                return false;
        }
        return e.distanceToSqr(d) < 220 * 220;
    }

    // Spectators and creative players are left alone, as with the vanilla dragon. Downed players
    // are not aimed at, but what sweeps over the ground still hits them.
    private boolean hittable(LivingEntity e) {
        if (e instanceof EnderDragon || e instanceof CrystalGuardian) return false;
        return e instanceof Player ? present(e) : e.isAlive();
    }

    private LivingEntity findTarget(double maxDist) {
        LivingEntity best = null;
        double bd = maxDist * maxDist;
        for (ServerPlayer p : level().players()) {
            if (!validTarget(p)) continue;
            double dd = p.distanceToSqr(d);
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        return best;
    }

    private void sound(SoundEvent ev, float vol, float pitch) {
        level().playSound(null, d.getX(), d.getY(), d.getZ(), ev, SoundSource.HOSTILE, vol, pitch);
    }

    private void init() {
        initialised = true;
        double s = DragonConfig.scale() / 1.6;
        d.noPhysics = true;
        d.setNoGravity(true);
        EndDragonFight fight = ((EnderDragonAccessor) d).eygarsDragon$getFight();
        boolean firstDragon = fight == null || !fight.hasPreviouslyKilledDragon();

        boolean abandoned =
                savedState >= 0
                        && savedState != DragonData.DEATH
                        && savedState != DragonData.DEATH_FALL
                        && lastPlayerTime >= 0
                        && d.level().getGameTime() - lastPlayerTime > 600;
        if (abandoned) savedState = DragonData.SLEEP;
        if (savedState == DragonData.SLEEP) party.clear();
        // A dragon that was never saved starts with full health, any other keeps its share.
        if (savedState < 0) d.setHealth(d.getMaxHealth());
        applyParty();
        if (savedState == DragonData.SLEEP
                || (savedState < 0
                        && firstDragon
                        && DragonConfig.b(DragonConfig.SLEEP_ON_FIRST_FIGHT, true))) {
            setState(DragonData.SLEEP);
            placeSleeping();
        } else if (savedState >= 0
                && DragonData.onGround(savedState)
                && savedState != DragonData.DEATH) {
            setState(DragonData.GROUND);
        } else {
            setState(DragonData.FLY);
        }
    }

    /**
     * Sets the max health from the config and the players who fight. The share of health stays the
     * same, so somebody who joins late makes the rest of the fight longer but does not heal it.
     */
    private void applyParty() {
        var hp = d.getAttribute(Attributes.MAX_HEALTH);
        double want = DragonConfig.d(DragonConfig.MAX_HEALTH, 640.0) + partyHealth();
        if (hp == null || Math.abs(hp.getBaseValue() - want) < 1e-3) return;
        float frac = d.getHealth() / Math.max(1f, d.getMaxHealth());
        hp.setBaseValue(want);
        if (d.getHealth() > 0) d.setHealth(Math.max(1f, frac * d.getMaxHealth()));
    }

    private double partyHealth() {
        return DragonConfig.b(DragonConfig.PARTY_SCALING, true) ? party.bonusHealth() : 0;
    }

    /** Share of every hit the dragon shrugs off. */
    public double resistance() {
        return DragonConfig.b(DragonConfig.PARTY_SCALING, true) ? party.resistance() : 0;
    }

    /** Players on the island right now, and players counted for the strength of the dragon. */
    public int playersHere() {
        return playersHere;
    }

    public int partySize() {
        return party.size();
    }

    /** What one crystal gives back in a second. */
    public float crystalHeal() {
        return (float) DragonConfig.d(DragonConfig.CRYSTAL_HEAL, 4.0) * Math.max(1, playersHere);
    }

    private static final double ISLAND = 200;

    private void countParty() {
        if (--partyTick > 0) return;
        partyTick = 20;
        BlockPos o = origin();
        boolean stronger = false;
        int here = 0;
        for (ServerPlayer p : level().players()) {
            double dx = p.getX() - o.getX(), dz = p.getZ() - o.getZ();
            if (!present(p) || dx * dx + dz * dz > ISLAND * ISLAND) continue;
            here++;
            if (state != DragonData.SLEEP) stronger |= party.see(p);
        }
        playersHere = here;
        if (stronger) applyParty();
    }

    private void placeSleeping() {
        if (sleepAnchor == null) findSleepSpot();
        d.setPos(sleepAnchor);
        d.setYRot(sleepYaw);
        d.yRotO = sleepYaw;
        d.yBodyRot = sleepYaw;
        d.setDeltaMovement(Vec3.ZERO);
    }

    private void findSleepSpot() {
        if (EndIsland.isOurIsland(d.level())) {
            BlockPos n = EndIsland.nest(d.level());
            sleepAnchor = new Vec3(n.getX() + 0.5, n.getY(), n.getZ() + 0.5);
            sleepYaw = yawTo(sleepAnchor, new Vec3(0.5, 0, 0.5));
            return;
        }
        BlockPos o = origin();
        double ox = o.getX() + 0.5, oz = o.getZ() + 0.5;
        double best = Double.MAX_VALUE;
        Vec3 bestPos = null;
        float bestYaw = 90f;
        double sc = DragonConfig.scale() / 16.0;

        double[][] foot = {
            {0, 0},
            {0, 60},
            {0, -60},
            {-40, 0},
            {-40, 60},
            {40, 0},
            {70, 40},
            {90, -20},
            {60, 80},
            {20, -100},
            {-30, -80},
            {40, -60}
        };
        for (double r = 15; r <= 31; r += 4) {
            for (int a = 0; a < 16; a++) {
                double ang = a * Math.PI / 8;
                double cx = ox + Math.cos(ang) * r, cz = oz + Math.sin(ang) * r;
                double gy = surfaceY(cx, cz);
                if (gy < d.level().getMinBuildHeight() + 5) continue;
                float yawToPortal = yawTo(new Vec3(cx, 0, cz), new Vec3(ox, 0, oz));
                for (float dyaw : new float[] {0f, 40f, -40f}) {
                    float yaw = yawToPortal + dyaw;
                    double spread = 0;
                    boolean ok = true;
                    for (double[] f : foot) {
                        Vec3 w =
                                modelToWorldAt(
                                        cx,
                                        gy,
                                        cz,
                                        new float[] {(float) f[0], 0f, (float) -f[1]},
                                        yaw,
                                        sc);
                        double h = surfaceY(w.x, w.z);
                        if (h < d.level().getMinBuildHeight() + 5 || h > gy + 2.5) {
                            ok = false;
                            break;
                        }
                        spread = Math.max(spread, Math.abs(h - gy));
                    }
                    if (!ok) continue;
                    double score = spread * 4 + Math.abs(r - 19) * 0.3 + Math.abs(dyaw) * 0.01;
                    if (score < best) {
                        best = score;
                        bestPos = new Vec3(cx, gy, cz);
                        bestYaw = yaw;
                    }
                }
            }
        }
        if (bestPos == null) {
            double gx = ox + 17.0 * sf();
            bestPos = new Vec3(gx, surfaceY(gx, oz), oz);
            bestYaw = 90f;
        }
        sleepAnchor = bestPos;
        sleepYaw = bestYaw;
    }

    private static Vec3 modelToWorldAt(
            double px, double py, double pz, float[] p, float yaw, double s) {
        double x = p[0] * s, y = p[1] * s, z = p[2] * s;
        double th = Math.toRadians(180.0 - yaw);
        double c = Math.cos(th), sn = Math.sin(th);
        return new Vec3(px + x * c + z * sn, py + y, pz - x * sn + z * c);
    }

    // The Rted* keys come from Return to New Bosses. Renaming them would reset dragons
    // in old worlds, so they stay.
    public void save(CompoundTag tag) {
        tag.putInt("RtedState", DragonData.ultimate(state) ? DragonData.FLY : state);
        tag.putBoolean("RtedUltUsed", ultUsed);
        tag.putLong("RtedLastPlayer", lastPlayerTime);
        tag.put("EygarParty", party.save());
        if (sleepAnchor != null) {
            tag.putDouble("RtedNestX", sleepAnchor.x);
            tag.putDouble("RtedNestY", sleepAnchor.y);
            tag.putDouble("RtedNestZ", sleepAnchor.z);
            tag.putFloat("RtedNestYaw", sleepYaw);
        }
    }

    public void load(CompoundTag tag) {
        if (tag.contains("RtedState")) savedState = tag.getInt("RtedState");
        ultUsed = tag.getBoolean("RtedUltUsed");
        party.load(tag, "EygarParty");
        if (tag.contains("RtedLastPlayer")) lastPlayerTime = tag.getLong("RtedLastPlayer");
        if (tag.contains("RtedNestX")) {
            sleepAnchor =
                    new Vec3(
                            tag.getDouble("RtedNestX"),
                            tag.getDouble("RtedNestY"),
                            tag.getDouble("RtedNestZ"));
            sleepYaw = tag.getFloat("RtedNestYaw");
        }
    }

    public void onHurt(DamageSource src) {
        if (state == DragonData.SLEEP) {
            if (src.getEntity() instanceof LivingEntity le && validTarget(le)) target = le;
            setState(DragonData.WAKE);
        }
    }

    public boolean ultWarning() {
        if (d.isDeadOrDying() || state == DragonData.DEATH_FALL || state == DragonData.DEATH)
            return false;
        return ultPending
                || state == DragonData.ULT_RISE
                || state == DragonData.ULT_CHARGE
                || state == DragonData.ULT_FIRE;
    }

    public boolean invulnerable() {
        return state == DragonData.DEATH_FALL
                || state == DragonData.DEATH
                || DragonData.ultimate(state)
                || ultPending;
    }

    public void serverTick() {
        EnderDragonAccessor acc = (EnderDragonAccessor) d;

        if (acc.eygarsDragon$getFight() == null && d.level() instanceof ServerLevel sl) {
            EndDragonFight f = sl.getDragonFight();
            if (f != null && d.getUUID().equals(f.getDragonUUID())) acc.eygarsDragon$setFight(f);
        }
        if (!initialised) init();
        if (acc.eygarsDragon$getFight() != null) acc.eygarsDragon$getFight().updateDragon(d);
        if (d.isDeadOrDying()) {
            updateParts();
            return;
        }
        countParty();
        acc.eygarsDragon$checkCrystals();

        // A dragon saved in the middle of its ultimate leaves the crystals pointing at it. They
        // may load a little later than the dragon does.
        if (unlinkIn > 0 && --unlinkIn == 0 && !DragonData.ultimate(state)) linkCrystals(false);

        // Vanilla puts the dragon into DYING at zero health. If the ultimate is still
        // unused, cancel that and fire the ultimate first.
        boolean dying = d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        if (dying
                && !ultUsed
                && ultAllowed()
                && state != DragonData.DEATH_FALL
                && state != DragonData.DEATH) {
            d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            d.setHealth(Math.max(1f, d.getHealth()));
            startUltimate();
            dying = false;
        }
        if (!ultUsed
                && ultAllowed()
                && !DragonData.ultimate(state)
                && !ultPending
                && state != DragonData.SLEEP
                && state != DragonData.WAKE
                && d.getHealth() <= d.getMaxHealth() * DragonConfig.d(DragonConfig.ULT_HEALTH, 0.3)
                && action != DragonData.GRAB
                && action != DragonData.PIN) {
            startUltimate();
        }
        if (dying && state != DragonData.DEATH_FALL && state != DragonData.DEATH) {
            setAction(DragonData.NONE);
            vy = drift.y;
            if (isGrounded()) {
                vy = 0;
                setState(DragonData.DEATH);
                d.setHealth(0.0f);
            } else {
                setState(DragonData.DEATH_FALL);
            }
        }

        boolean anyone = false;
        for (ServerPlayer p : level().players())
            if (present(p) && p.distanceToSqr(d) < 250 * 250) {
                anyone = true;
                break;
            }
        if (anyone) {
            lastPlayerTime = d.level().getGameTime();
            aloneTicks = 0;
            returningHome = false;
        } else aloneTicks++;

        if (aloneTicks > 400
                && !returningHome
                && !DragonData.ultimate(state)
                && state != DragonData.SLEEP
                && state != DragonData.WAKE
                && state != DragonData.DEATH
                && state != DragonData.DEATH_FALL) {
            goHome();
        }
        if (target != null && !validTarget(target)) target = null;
        if (target == null && state != DragonData.SLEEP) target = findTarget(150);
        d.getEntityData().set(DragonData.TARGET, target == null ? -1 : target.getId());
        d.getEntityData()
                .set(
                        DragonData.HELD,
                        (action == DragonData.GRAB || action == DragonData.PIN) && held != null
                                ? held.getId()
                                : -1);
        if (target == null) noTargetTicks++;
        else noTargetTicks = 0;

        stateTicks++;
        if (action != DragonData.NONE) actionTicks++;
        switch (state) {
            case DragonData.SLEEP -> tickSleep();
            case DragonData.WAKE -> tickWake();
            case DragonData.ROAR -> tickRoar();
            case DragonData.TAKEOFF -> tickTakeoff();
            case DragonData.FLY, DragonData.GLIDE -> tickFly();
            case DragonData.HOVER -> tickHover();
            case DragonData.LAND -> tickLand();
            case DragonData.GROUND, DragonData.WALK -> tickGround();
            case DragonData.DEATH_FALL -> tickDeathFall();
            case DragonData.DEATH -> {
                if (d.getHealth() > 0) d.setHealth(0.0f);
            }
            case DragonData.ULT_RISE -> tickUltRise();
            case DragonData.ULT_CHARGE -> tickUltCharge();
            case DragonData.ULT_FIRE -> tickUltFire();
            case DragonData.ULT_END -> {
                if (stateTicks == 1) linkCrystals(false);
                hoverAt(ultPoint, 0.3);
                if (stateTicks >= T_ULT_END) {
                    attackTimer = 40;
                    setState(DragonData.FLY);
                }
            }
            default -> setState(DragonData.FLY);
        }
        tickAction();
        if (DragonData.onGround(state) || state == DragonData.LAND) pushOutEntities();
        d.yBodyRot = d.getYRot();
        d.yHeadRot = d.getYRot();
        // the position goes out every tick, every third one as usual looks jerky at this size
        d.hasImpulse = true;
        updateParts();
    }

    private boolean isGrounded() {
        double g = groundAt(d.level(), d.getX(), d.getZ(), d.getY() + 2);
        return !Double.isNaN(g) && d.getY() - g < 1.0;
    }

    private void tickSleep() {
        if (sleepAnchor == null) placeSleeping();
        d.setPos(sleepAnchor);
        d.setYRot(sleepYaw);
        double r = DragonConfig.d(DragonConfig.WAKE_RADIUS, 45.0);
        for (ServerPlayer p : level().players()) {
            if (!validTarget(p)) continue;
            double dx = p.getX() - d.getX(), dz = p.getZ() - d.getZ();
            if (dx * dx + dz * dz < r * r && Math.abs(p.getY() - d.getY()) < 48) {
                target = p;
                setState(DragonData.WAKE);
                break;
            }
        }
    }

    private void tickWake() {
        if (stateTicks == 100) sound(SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.55f);
        if (stateTicks >= 96 && target != null) turnTowards(target.position(), 1.6f);
        if (stateTicks >= T_WAKE) setState(DragonData.ROAR);
    }

    private void turnTowards(Vec3 p, float rate) {
        turnTo(yawTo(d.position(), p), rate);
    }

    private void turnTo(float want, float rate) {
        float left = Mth.wrapDegrees(want - d.getYRot());
        if (DragonData.onGround(state)) spin = Mth.clamp(left, -rate, rate);
        else spin += (Mth.clamp(left * 0.2f, -rate, rate) - spin) * 0.3f;
        d.setYRot(d.getYRot() + spin);
    }

    // What it moved and turned by in the last tick. In the air it has weight and does not change
    // its way from one tick to the next.
    private Vec3 drift = Vec3.ZERO;
    private float spin;

    private void soar(Vec3 want) {
        drift = drift.lerp(want, 0.2);
        d.move(MoverType.SELF, drift);
    }

    private void tickRoar() {
        if (target != null) turnTowards(target.position(), 2.0f);
        if (stateTicks == 16) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 8f, 0.75f);
            sound(SoundEvents.ENDER_DRAGON_AMBIENT, 6f, 0.5f);
        }
        if (stateTicks >= T_ROAR) setState(DragonData.TAKEOFF);
    }

    private static double strokePulse(int t, int from, int to) {
        if (t <= from || t >= to) return 0;
        double u = (t - from) / (double) (to - from);
        return Math.pow(Math.sin(Math.PI * u), 2);
    }

    private void tickTakeoff() {
        if (stateTicks == TAKEOFF_SLAM) {
            sound(SoundEvents.ENDER_DRAGON_FLAP, 8f, 0.6f);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 2.0f, 0.55f);

            for (LivingEntity le :
                    level().getEntitiesOfClass(
                                    LivingEntity.class,
                                    d.getBoundingBox().inflate(12 * sf()),
                                    this::hittable)) {
                Vec3 push =
                        le.position()
                                .subtract(d.position())
                                .multiply(1, 0, 1)
                                .normalize()
                                .scale(1.4)
                                .add(0, 0.5, 0);
                le.push(push.x, push.y, push.z);
                le.hurtMarked = true;
            }
        }
        if (stateTicks == TAKEOFF_SLAM && level() instanceof ServerLevel sl) {
            sl.sendParticles(
                    new BlockParticleOption(
                            ParticleTypes.BLOCK, Blocks.END_STONE.defaultBlockState()),
                    d.getX(),
                    d.getY() + 0.4,
                    d.getZ(),
                    70,
                    5.0 * sf(),
                    0.3,
                    5.0 * sf(),
                    0.35);
            sl.sendParticles(
                    ParticleTypes.POOF,
                    d.getX(),
                    d.getY() + 0.5,
                    d.getZ(),
                    24,
                    4.0 * sf(),
                    0.2,
                    4.0 * sf(),
                    0.12);
        }
        drift = Vec3.ZERO;
        spin = 0;
        if (stateTicks >= TAKEOFF_LIFT) {
            double k = Math.min(1.0, (stateTicks - TAKEOFF_LIFT) / 12.0);
            double p1 = strokePulse(stateTicks, 15, 26), p2 = strokePulse(stateTicks, 33, 43);
            Vec3 f = forward(d.getYRot()).scale(0.25 * k);
            drift = new Vec3(f.x, (0.30 * k + 0.78 * p1 + 0.66 * p2) * sf() + 0.03, f.z);
            d.move(MoverType.SELF, drift);
        }
        if (stateTicks >= T_TAKEOFF) {
            waypoint = null;
            attackTimer = (int) (40 / aggression());
            if (ultPending) {
                ultPending = false;
                beginUltRise();
                return;
            }
            setState(DragonData.FLY);
        }
    }

    private Vec3 pickWaypoint() {
        BlockPos o = origin();
        double ang = d.getRandom().nextDouble() * Math.PI * 2;
        double rad = (28 + d.getRandom().nextDouble() * 30) * Math.max(1.0, sf());
        double x = o.getX() + Math.cos(ang) * rad, z = o.getZ() + Math.sin(ang) * rad;
        if (target != null && d.getRandom().nextFloat() < 0.45f) {
            x = target.getX() + (d.getRandom().nextDouble() - 0.5) * 40;
            z = target.getZ() + (d.getRandom().nextDouble() - 0.5) * 40;
        }
        double y = Math.max(cruiseFloor(), surfaceY(x, z) + 22) + d.getRandom().nextDouble() * 12;
        return new Vec3(x, y, z);
    }

    private Vec3 flyLast;
    private float flyLastYaw;
    private int ourIsland = -1;

    private boolean onOurIsland() {
        if (ourIsland < 0) ourIsland = EndIsland.isOurIsland(d.level()) ? 1 : 0;
        return ourIsland == 1;
    }

    private double cruiseFloorCache = Double.NaN;

    private double cruiseFloor() {
        if (onOurIsland()) return -1.0e9;
        if (Double.isNaN(cruiseFloorCache) || d.tickCount % 1200 == 0) {
            BlockPos o = origin();
            double top = o.getY() + 60;
            for (int x = -72; x <= 72; x += 3)
                for (int z = -72; z <= 72; z += 3)
                    top = Math.max(top, surfaceY(o.getX() + x, o.getZ() + z));
            cruiseFloorCache = top + 10;
        }
        return cruiseFloorCache;
    }

    private double glideTo(Vec3 dest, double speed, double descendRadius) {
        Vec3 pos = d.position();
        double hd = Math.sqrt(Math.pow(dest.x - pos.x, 2) + Math.pow(dest.z - pos.z, 2));
        double wantY = hd > descendRadius ? Math.max(dest.y, cruiseFloor()) : dest.y;
        Vec3 to = new Vec3(dest.x - pos.x, wantY - pos.y, dest.z - pos.z);
        double len = to.length();
        if (len > 1e-3) {
            Vec3 step = to.scale(Math.min(speed / len, 0.12));
            soar(new Vec3(step.x, Mth.clamp(step.y, -1.1, 0.8), step.z));
            if (hd > 1.5) turnTo(yawTo(pos, dest), 5f);
        }
        return Math.sqrt(hd * hd + Math.pow(wantY - pos.y, 2));
    }

    private double flyTowards(Vec3 dest, double speed, float turnRate) {
        Vec3 pos = d.position();
        turnTo(yawTo(pos, dest), turnRate);
        Vec3 f = forward(d.getYRot()).scale(speed);
        soar(new Vec3(f.x, Mth.clamp((dest.y - pos.y) * 0.07, -0.55, 0.6), f.z));
        return Math.sqrt(Math.pow(dest.x - pos.x, 2) + Math.pow(dest.z - pos.z, 2));
    }

    private boolean waypointUnreachable(double speed, float turnRate) {
        if (waypoint == null) return true;
        double radius = speed / Math.toRadians(turnRate);
        double h =
                Math.sqrt(Math.pow(waypoint.x - d.getX(), 2) + Math.pow(waypoint.z - d.getZ(), 2));
        float diff = Math.abs(Mth.wrapDegrees(yawTo(d.position(), waypoint) - d.getYRot()));
        return h < radius * 1.1 && diff > 60;
    }

    private void tickFly() {
        double aggro = aggression();
        double speed =
                DragonConfig.d(DragonConfig.FLY_SPEED, 0.75)
                        * (1 + 0.25 * (aggro - 1))
                        * Math.max(1.0, sf());
        if (groundCooldown > 0) groundCooldown--;

        if (approachLanding && landingSpot != null) {
            if (returningHome) target = null;

            Vec3 above = landingSpot.add(0, 14 * sf(), 0);
            double dist = glideTo(above, speed * 1.0, 30 * sf());
            if (state != DragonData.FLY) setState(DragonData.FLY);
            approachTicks++;
            if (dist < 4 || approachTicks > 300) {
                approachLanding = false;
                approachTicks = 0;
                if (dist >= 4)
                    landingSpot = new Vec3(d.getX(), surfaceY(d.getX(), d.getZ()), d.getZ());
                setState(DragonData.LAND);
            }
            return;
        }
        if (strafePhase > 0) {
            tickStrafe(speed);
            return;
        }
        if (action == DragonData.FIREBALL && target != null) {
            turnTowards(target.position(), 4f);
            Vec3 f = forward(d.getYRot()).scale(speed * 0.55);
            soar(f.add(0, Mth.clamp((target.getY() + 24 - d.getY()) * 0.03, -0.3, 0.3), 0));
            return;
        }

        if (spitsLeft > 0 && action == DragonData.NONE && target != null) {
            if (--spitDelay <= 0) {
                spitsLeft--;
                if (state == DragonData.GLIDE) setState(DragonData.FLY);
                setAction(DragonData.FIREBALL);
            }
            turnTowards(target.position(), 3f);
            soar(forward(d.getYRot()).scale(speed * 0.7));
            return;
        }
        waypointTicks++;
        if (waypoint == null
                || d.position().distanceTo(waypoint) < 16
                || waypointTicks > 200
                || waypointUnreachable(speed, 2.6f)) {
            waypoint = pickWaypoint();
            waypointTicks = 0;
        }
        flyTowards(waypoint, speed, 2.6f);

        Vec3 vel = d.position().subtract(flyLast == null ? d.position() : flyLast);
        float yawRate = Math.abs(Mth.wrapDegrees(d.getYRot() - flyLastYaw));
        flyLast = d.position();
        flyLastYaw = d.getYRot();
        double hs = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
        boolean canGlide =
                hs > speed * 0.8
                        && vel.y < 0.05
                        && vel.y > -0.9
                        && yawRate < 1.6f
                        && action == DragonData.NONE;
        boolean keepGlide =
                hs > speed * 0.55 && vel.y < 0.14 && yawRate < 2.4f && action == DragonData.NONE;
        if (state == DragonData.FLY) {
            if (--glideTimer <= 0) {
                if (canGlide) {
                    setState(DragonData.GLIDE);
                    glideTimer = 40 + d.getRandom().nextInt(35);
                } else glideTimer = 15;
            }
        } else if (state == DragonData.GLIDE) {
            if (!keepGlide || --glideTimer <= 0) {
                setState(DragonData.FLY);
                glideTimer = 90 + d.getRandom().nextInt(80);
            }
        }

        if (target == null || action != DragonData.NONE) return;
        if (--attackTimer > 0) return;
        attackTimer =
                (int) (DragonConfig.i(DragonConfig.ATTACK_COOLDOWN, 70) / aggro)
                        + d.getRandom().nextInt(30);
        double dist = d.position().distanceTo(target.position());
        double wFire = (dist > 10 && dist < 85) ? 3.0 : 0;
        double wBreath = dist < 75 ? 2.0 : 0;
        double wStrafe = 1.6;
        double wLand = (groundCooldown <= 0 && target.onGround()) ? 6.0 : 0;
        double sum = wFire + wBreath + wStrafe + wLand;
        if (sum <= 0) return;
        double r = d.getRandom().nextDouble() * sum;
        if (r < wFire) {
            if (state == DragonData.GLIDE) setState(DragonData.FLY);
            spitsLeft =
                    DragonConfig.i(DragonConfig.FIREBALL_SPITS, 3)
                            - 1
                            + (d.getHealth() < d.getMaxHealth() * 0.5f ? 1 : 0);
            spitDelay = 8;
            setAction(DragonData.FIREBALL);
        } else if (r < wFire + wBreath) {
            hoverPoint = null;
            setState(DragonData.HOVER);
        } else if (r < wFire + wBreath + wStrafe) {
            planStrafe();
        } else {
            chooseLandingSpot();
        }
    }

    private void planStrafe() {
        BlockPos o = origin();
        Vec3 c = new Vec3(o.getX() + 0.5, 0, o.getZ() + 0.5);
        if (target != null) c = c.add(target.position().subtract(c).multiply(1, 0, 1).scale(0.6));
        double base =
                target != null
                        ? Math.atan2(target.getZ() - d.getZ(), target.getX() - d.getX())
                        : d.getRandom().nextDouble() * Math.PI * 2;
        double half = 42 * Math.max(1.0, sf());
        double ground = surfaceY(c.x, c.z);

        for (int i = 0; i < 16; i++) {
            double ang = base + (i == 0 ? 0 : (d.getRandom().nextDouble() - 0.5) * Math.PI * 2);
            Vec3 dir = new Vec3(Math.cos(ang), 0, Math.sin(ang));
            Vec3 a = c.subtract(dir.scale(half)), b = c.add(dir.scale(half));
            boolean clear = true;
            for (double t = -0.3; t <= 1.0 && clear; t += 0.03) {
                Vec3 p = a.add(b.subtract(a).scale(t));
                for (double side = -4; side <= 4; side += 4) {
                    double h = surfaceY(p.x - dir.z * side, p.z + dir.x * side);
                    if (h > ground + 6) {
                        clear = false;
                        break;
                    }
                }
            }
            if (clear) {
                strafeA = a;
                strafeB = b;
                strafePhase = 1;
                return;
            }
        }

        spitsLeft = 2;
        spitDelay = 8;
        setAction(DragonData.FIREBALL);
    }

    private double strafeHeight(Vec3 p) {
        return Math.max(surfaceY(p.x, p.z), origin().getY() + 60) + 15 * sf();
    }

    private void tickStrafe(double speed) {
        if (strafePhase == 1) {
            Vec3 dir = strafeB.subtract(strafeA).normalize();
            Vec3 pre = strafeA.subtract(dir.scale(22 * sf()));
            Vec3 dest = new Vec3(pre.x, strafeHeight(pre) + 6, pre.z);
            double h = glideTo(dest, speed * 1.05, 30 * sf());
            if (h < 3) strafePhase = 2;
            if (stateTicks > 400) strafePhase = 0;
            return;
        }

        Vec3 dir = strafeB.subtract(strafeA).multiply(1, 0, 1).normalize();
        float want = (float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG);
        turnTo(want, 4f);
        if (state != DragonData.FLY) setState(DragonData.FLY);
        double h = strafeHeight(d.position());
        Vec3 f = forward(d.getYRot()).scale(speed * 1.1);
        soar(new Vec3(f.x, Mth.clamp((h - d.getY()) * 0.1, -0.5, 0.5), f.z));
        Vec3 along = d.position().subtract(strafeA).multiply(1, 0, 1);
        double prog = along.dot(dir) / strafeB.subtract(strafeA).multiply(1, 0, 1).length();
        if (action == DragonData.NONE && prog > -0.08) setAction(DragonData.STRAFE_START);
        if (prog > 1.0 || stateTicks > 900) {
            strafePhase = 0;
            setAction(DragonData.BREATH_END);
            setState(DragonData.FLY);
            waypoint = null;
        }
    }

    private void tickStrafeFire() {
        Vec3 m = mouth();
        Vec3 aim = forward(d.getYRot()).scale(0.55).add(0, -1, 0).normalize();
        breathAim = aim;
        Jet j = castJet(m, aim, 40 * Math.max(1, sf()));
        if (j == null) return;
        if (actionTicks % 5 == 0)
            jetDamage(
                    j,
                    (float) DragonConfig.d(DragonConfig.STRAFE_DAMAGE, 7.0),
                    JET_R0,
                    JET_R1 * Math.max(1, sf()),
                    false);
        if (j.fireAt != null) scorch(j.fireAt, 3, 2, false);
        if (actionTicks % 12 == 0) sound(SoundEvents.ENDER_DRAGON_SHOOT, 3f, 0.45f);
    }

    private void goHome() {
        returningHome = true;
        setAction(DragonData.NONE);
        strafePhase = 0;
        spitsLeft = 0;
        if (sleepAnchor == null) findSleepSpot();
        if (DragonData.onGround(state) || state == DragonData.LAND) {
            setState(DragonData.TAKEOFF);
        }
        landingSpot = sleepAnchor;
        approachLanding = true;
        approachTicks = 0;
    }

    private void chooseLandingSpot() {
        Vec3 t = target.position();
        Vec3 away = d.position().subtract(t).multiply(1, 0, 1);
        if (away.lengthSqr() < 1) away = new Vec3(1, 0, 0);
        away = away.normalize();
        for (int tries = 0; tries < 8; tries++) {
            Vec3 c =
                    t.add(
                            away.yRot((float) ((d.getRandom().nextDouble() - 0.5) * 1.6))
                                    .scale((12 + tries) * sf()));
            double gy = surfaceY(c.x, c.z);

            double g1 = surfaceY(c.x + 5 * sf(), c.z),
                    g2 = surfaceY(c.x - 5 * sf(), c.z),
                    g3 = surfaceY(c.x, c.z + 5 * sf()),
                    g4 = surfaceY(c.x, c.z - 5 * sf());
            double spread =
                    Math.max(Math.max(g1, g2), Math.max(g3, g4))
                            - Math.min(Math.min(g1, g2), Math.min(g3, g4));
            BlockPos o = origin();
            boolean nearNest =
                    Math.pow(c.x - o.getX(), 2) + Math.pow(c.z - o.getZ(), 2)
                            < Math.pow(16 * sf(), 2);
            if (gy > d.level().getMinBuildHeight() + 2 && spread < 3.5 && !nearNest) {
                landingSpot = new Vec3(c.x, gy, c.z);
                approachLanding = true;
                approachTicks = 0;
                return;
            }
        }
        groundCooldown = 200;
    }

    private int hoverPhase;

    private void tickHover() {
        if (stateTicks == 1) hoverPhase = 0;
        if (target == null) {
            setAction(DragonData.NONE);
            setState(DragonData.FLY);
            return;
        }
        if (hoverPoint == null || (hoverPhase == 0 && stateTicks % 20 == 0)) {
            Vec3 away = d.position().subtract(target.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1) away = forward(d.getYRot()).scale(-1);
            away = away.normalize();
            hoverPoint = target.position().add(away.scale(17 * sf())).add(0, 10 * sf(), 0);
        }
        Vec3 toP = hoverPoint.subtract(d.position());
        double dist = toP.length();
        Vec3 mv =
                dist > 0.01
                        ? toP.normalize().scale(Math.min(hoverPhase == 0 ? 0.9 : 0.08, dist * 0.12))
                        : Vec3.ZERO;
        soar(mv.add(0, Math.sin(d.tickCount * 0.3) * 0.05, 0));
        turnTowards(target.position(), hoverPhase == 0 ? 5f : 1.6f);

        if (hoverPhase == 0 && (dist < 3.5 || stateTicks > 110)) {
            hoverPhase = 1;
            setAction(DragonData.BREATH_CHARGE);
            sound(SoundEvents.ENDER_DRAGON_GROWL, 6f, 0.45f);
        } else if (hoverPhase == 1 && action == DragonData.NONE) {
            setState(DragonData.FLY);
        }
    }

    private Vec3 landFrom, landSpeed;

    private void tickLand() {
        if (landingSpot == null)
            landingSpot = new Vec3(d.getX(), surfaceY(d.getX(), d.getZ()), d.getZ());
        if (stateTicks == 1) {
            landFrom = d.position();
            landSpeed = drift.scale(T_LAND_CONTACT);
            drift = Vec3.ZERO;
        }
        if (stateTicks <= T_LAND_CONTACT) {
            // comes in with the speed it has and touches down without any
            double k = stateTicks / (double) T_LAND_CONTACT;
            Vec3 p = landFrom.lerp(landingSpot, k * k * (3 - 2 * k));
            d.setPos(p.add(landSpeed.scale(k * (1 - k) * (1 - k))));
            if (target != null) turnTowards(target.position(), 2f);
        }
        if (stateTicks == T_LAND_CONTACT) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 2.5f, 0.5f);
            sound(SoundEvents.ENDER_DRAGON_FLAP, 6f, 0.5f);
            impactDamage(
                    d.position(),
                    8 * sf(),
                    (float) DragonConfig.d(DragonConfig.LANDING_DAMAGE, 10.0),
                    1.2);
        }
        if (stateTicks >= T_LAND) {
            groundTicks = 0;
            groundAttackTimer = 15;
            if (returningHome) {
                returningHome = false;
                setState(DragonData.SLEEP);
                placeSleeping();
                return;
            }
            setState(DragonData.GROUND);
        }
    }

    private void followGround() {
        double s = sf();
        float yaw = d.getYRot();
        Vec3 f = forward(yaw), r = new Vec3(-f.z, 0, f.x);
        double best = -1e9;
        Vec3 p = d.position();
        double[][] pts = {{0, 0}, {3.2, 0}, {-3.2, 0}, {0, 2.6}, {0, -2.6}};
        for (double[] q : pts) {
            Vec3 w = p.add(f.scale(q[0] * s)).add(r.scale(q[1] * s));
            double g = groundAt(d.level(), w.x, w.z, p.y + 2.5);
            if (!Double.isNaN(g)) best = Math.max(best, g);
        }
        if (best > -1e8) {
            double ny = Mth.clamp(best, p.y - 0.6, p.y + 0.45);
            d.setPos(p.x, ny, p.z);
        }
    }

    private boolean blockedAhead(float yaw) {
        double s = sf();
        Vec3 f = forward(yaw);
        Vec3 p = d.position();
        for (double dist = 4; dist <= 9; dist += 1.5) {
            for (double side = -2.4; side <= 2.4; side += 2.4) {
                for (double h = 2.2; h <= 5.5; h += 1.6) {
                    BlockPos bp =
                            BlockPos.containing(
                                    p.x + (f.x * dist - f.z * side) * s,
                                    p.y + h * s,
                                    p.z + (f.z * dist + f.x * side) * s);
                    if (!d.level().getBlockState(bp).getCollisionShape(d.level(), bp).isEmpty())
                        return true;
                }
            }
        }
        return false;
    }

    private void tickGround() {
        followGround();
        groundTicks++;
        double aggro = aggression();
        boolean leave =
                groundTicks
                                > DragonConfig.i(DragonConfig.GROUND_PHASE_TICKS, 600)
                                        / Math.sqrt(aggro)
                        || (target == null && noTargetTicks > 60)
                        || (target != null && target.distanceTo(d) > 55 * Math.max(1, sf()));
        if (returningHome) return;
        if (leave && action == DragonData.NONE) {
            groundCooldown = DragonConfig.i(DragonConfig.GROUND_PHASE_COOLDOWN, 700);
            setState(DragonData.TAKEOFF);
            return;
        }
        if (target == null) {
            if (state != DragonData.GROUND) setState(DragonData.GROUND);
            return;
        }
        if (!enraged && d.getHealth() < d.getMaxHealth() * 0.5f && action == DragonData.NONE) {
            enraged = true;
            if (state != DragonData.GROUND) setState(DragonData.GROUND);
            setAction(DragonData.GROUND_ROAR);
            return;
        }
        if (action != DragonData.NONE) return;

        float diff = Mth.wrapDegrees(yawTo(d.position(), target.position()) - d.getYRot());
        double s = sf();

        Vec3 fw = forward(d.getYRot()), rt = new Vec3(-fw.z, 0, fw.x);
        Vec3 rel = target.position().subtract(d.position()).multiply(1, 0, 1);
        double fwd = rel.dot(fw) / s, side = rel.dot(rt) / s;
        double dist = rel.length() / s;
        if (--groundAttackTimer <= 0) {
            int cd = (int) (18 / aggro) + d.getRandom().nextInt(12);
            int a = chooseGroundAttack(fwd, side, dist);
            boolean tailA = a == DragonData.TAIL_WHIP || a == DragonData.TAIL_SLAM;
            if (tailA && tailStreak >= 3) a = DragonData.NONE;
            // After two bites it comes closer and uses something else.
            if (a == DragonData.BITE && biteStreak >= 2) a = DragonData.NONE;
            if (a != DragonData.NONE) biteStreak = a == DragonData.BITE ? biteStreak + 1 : 0;
            tailStreak =
                    tailA && a != DragonData.NONE
                            ? tailStreak + 1
                            : (a != DragonData.NONE ? 0 : tailStreak);
            if (a != DragonData.NONE) {
                if (state != DragonData.GROUND) setState(DragonData.GROUND);
                setAction(a);
                groundAttackTimer =
                        cd
                                + (a == DragonData.PIN
                                                || a == DragonData.TAIL_WHIP
                                                || a == DragonData.TAIL_SLAM
                                        ? 8
                                        : 0);
                return;
            }
            groundAttackTimer = 3;
            if (dist > 24 && Math.abs(diff) < 30 && d.getRandom().nextFloat() < 0.08f) {
                if (state != DragonData.GROUND) setState(DragonData.GROUND);
                setAction(DragonData.FIREBALL);
                groundAttackTimer = cd + 20;
                return;
            }
        }

        double tail = tailStretch();
        boolean behind =
                (fwd < -2 || (fwd < 2 && Math.abs(side) > 5.5))
                        && Math.abs(side) < 14 * tail
                        && dist < 22 * tail
                        && tailStreak < 3;
        if (Math.abs(diff) < 30) tailStreak = 0;
        boolean needTurn = !behind && Math.abs(diff) > 12;
        boolean needWalk = !behind && fwd > Math.min(8.0, clawFar() - 1.8) && Math.abs(diff) < 60;
        if (needTurn || needWalk) {
            if (state != DragonData.WALK) setState(DragonData.WALK);
            d.setYRot(Mth.approachDegrees(d.getYRot(), d.getYRot() + diff, needWalk ? 3.5f : 5.0f));
            if (needWalk && !blockedAhead(d.getYRot())) {
                double spd =
                        DragonConfig.d(DragonConfig.WALK_SPEED, 0.16) * (1 + 0.2 * (aggro - 1)) * s;
                Vec3 f = forward(d.getYRot()).scale(spd);
                d.setPos(d.getX() + f.x, d.getY(), d.getZ() + f.z);
            }
        } else if (state != DragonData.GROUND) {
            setState(DragonData.GROUND);
        }
    }

    // The farthest a target may stand in front of the dragon to be clawed.
    private static double clawFar() {
        return DragonConfig.d(DragonConfig.CLAW_REACH, 9.0) + 0.8;
    }

    private int chooseGroundAttack(double fwd, double side, double dist) {
        float r = d.getRandom().nextFloat();
        double tail = tailStretch(), clawFar = clawFar();

        if (fwd < 2.0 && fwd > -24 * tail && Math.abs(side) < 14 * tail && dist < 24 * tail) {
            if (fwd < -2 || Math.abs(side) > 5.5) {
                boolean slamReach = Math.hypot(fwd + 13.5 * tail, side + 1.5) < 13.0;
                boolean whipReach =
                        dist < DragonConfig.d(DragonConfig.TAIL_REACH, 18.0)
                                && Math.abs(side) < 12.5 * tail;
                if (slamReach && (!whipReach || r < 0.45f)) return DragonData.TAIL_SLAM;
                if (whipReach) return DragonData.TAIL_WHIP;
            }
        }
        if (Math.abs(side) > 6) return DragonData.NONE;

        // Closer than this the neck would have to curl up to reach the ground, the claws do that.
        if (fwd >= 11 && fwd <= 15 && Math.abs(side) <= 5) return DragonData.BITE;

        if (fwd >= 5.5 && fwd <= 8.6 && Math.abs(side - 1.3) <= 2.6 && r < 0.3f)
            return DragonData.PIN;
        if (fwd >= Math.min(5.0, clawFar - 3.0) && fwd <= clawFar && Math.abs(side) <= 4.5)
            return side >= 0 ? DragonData.CLAW_R : DragonData.CLAW_L;

        if (fwd >= -1.0 && fwd < 5.0 && Math.abs(side) < 5.0) return DragonData.STOMP;
        return DragonData.NONE;
    }

    private void tickAction() {
        if (action == DragonData.NONE) return;
        int t = actionTicks;
        switch (action) {
            case DragonData.FIREBALL -> {
                if (t == T_FIREBALL_SPAWN) shootFireball();
                if (t >= T_FIREBALL) {
                    setAction(DragonData.NONE);
                    spitDelay = 6;
                }
            }
            case DragonData.BREATH_CHARGE -> {
                if (t == 30) sound(SoundEvents.ENDER_DRAGON_GROWL, 4f, 1.4f);
                {
                    Vec3 m = mouth();
                    if (t <= 1)
                        breathAim =
                                clampAim(
                                        forward(d.getYRot()).add(0, -0.15, 0).normalize(),
                                        62,
                                        -72,
                                        38);
                    trackBreathAim(m, 3.0);

                    Vec3 end =
                            m.add(
                                    breathAim.scale(
                                            DragonConfig.d(DragonConfig.BREATH_RANGE, 26.0)
                                                    * Math.max(1, sf())));
                    BlockHitResult bh =
                            d.level()
                                    .clip(
                                            new ClipContext(
                                                    m,
                                                    end,
                                                    ClipContext.Block.COLLIDER,
                                                    ClipContext.Fluid.NONE,
                                                    d));
                    Vec3 to = bh.getType() == HitResult.Type.BLOCK ? bh.getLocation() : end;
                    d.getEntityData()
                            .set(
                                    DragonData.JET,
                                    new Vector3f((float) to.x, (float) to.y, (float) to.z));
                }
                if (t >= T_CHARGE) {
                    breathTicksLeft = DragonConfig.i(DragonConfig.BREATH_TICKS, 90);
                    setAction(DragonData.BREATH_FIRE);
                }
            }
            case DragonData.BREATH_FIRE -> {
                tickBreath();
                if (--breathTicksLeft <= 0) setAction(DragonData.BREATH_END);
            }
            case DragonData.BREATH_END -> {
                if (t >= T_BREATH_END) setAction(DragonData.NONE);
            }
            case DragonData.STRAFE_START -> {
                if (t >= T_STRAFE_START) setAction(DragonData.STRAFE_FIRE);
            }
            case DragonData.STRAFE_FIRE -> {
                tickStrafeFire();
                if (strafePhase == 0) setAction(DragonData.BREATH_END);
            }
            case DragonData.CLAW_R, DragonData.CLAW_L -> {
                if (t == T_CLAW_A - 1) sound(SoundEvents.PLAYER_ATTACK_SWEEP, 4f, 0.45f);
                boolean right = action == DragonData.CLAW_R;
                if (t >= T_CLAW_A && t <= T_CLAW_B)
                    sweepHit(
                            right ? DragonPoses.TRACK_CLAW_R : DragonPoses.TRACK_CLAW_L,
                            t,
                            2.3,
                            clawStretch(),
                            (float) DragonConfig.d(DragonConfig.CLAW_DAMAGE, 23.0),
                            forward(d.getYRot() + (right ? -90 : 90))
                                    .scale(1.3)
                                    .add(forward(d.getYRot()).scale(0.7))
                                    .add(0, 0.45, 0));
                if (t >= T_CLAW) setAction(DragonData.NONE);
            }
            case DragonData.BITE -> tickBite(t);
            case DragonData.GRAB -> tickGrab(t);
            case DragonData.PIN -> tickPin(t);
            case DragonData.STOMP -> {
                if (t == T_STOMP_HIT) {
                    sound(SoundEvents.GENERIC_EXPLODE.value(), 3.0f, 0.45f);
                    Vec3 foot = track(DragonPoses.TRACK_STOMP, t);
                    impactDamage(
                            new Vec3(foot.x, d.getY(), foot.z),
                            DragonConfig.d(DragonConfig.STOMP_RADIUS, 11.0) * sf(),
                            (float) DragonConfig.d(DragonConfig.STOMP_DAMAGE, 20.0),
                            DragonConfig.d(DragonConfig.STOMP_KNOCKBACK, 2.2));
                }
                if (t >= T_STOMP) setAction(DragonData.NONE);
            }
            case DragonData.TAIL_WHIP -> {
                if (t == T_TAIL_A - 2) sound(SoundEvents.PLAYER_ATTACK_SWEEP, 4f, 0.35f);
                if (t >= T_TAIL_A && t <= T_TAIL_B) tailHit(t);
                if (t >= T_TAIL) setAction(DragonData.NONE);
            }
            case DragonData.TAIL_SLAM -> {
                if (t == 6) sound(SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.9f);
                if (t == T_SLAM_HIT) {
                    Vec3 tail = stretched(d, track(DragonPoses.TRACK_SLAM, t), tailStretch());
                    Vec3 c = new Vec3(tail.x, d.getY(), tail.z);
                    sound(SoundEvents.GENERIC_EXPLODE.value(), 4f, 0.4f);
                    sound(SoundEvents.ANVIL_LAND, 2f, 0.3f);
                    impactDamage(
                            c,
                            DragonConfig.d(DragonConfig.STOMP_RADIUS, 11.0) * 1.15 * sf(),
                            (float) DragonConfig.d(DragonConfig.TAIL_DAMAGE, 20.0),
                            DragonConfig.d(DragonConfig.STOMP_KNOCKBACK, 2.2) * 1.2);
                }
                if (t >= T_SLAM) setAction(DragonData.NONE);
            }
            case DragonData.GROUND_ROAR -> {
                if (t == 13) {
                    sound(SoundEvents.ENDER_DRAGON_GROWL, 8f, 0.7f);
                }
                if (t >= T_GROUND_ROAR) setAction(DragonData.NONE);
            }
            default -> setAction(DragonData.NONE);
        }
    }

    private Vec3 track(float[][] tr, int t) {
        return modelToWorld(d, tr[Mth.clamp(t, 0, tr.length - 1)], d.getYRot());
    }

    private static double segBoxDist(Vec3 a, Vec3 b, AABB bb) {
        double best = 1e9;
        for (int i = 0; i <= 8; i++) {
            Vec3 p = a.lerp(b, i / 8.0);
            double dx = Math.max(0, Math.max(bb.minX - p.x, p.x - bb.maxX));
            double dy = Math.max(0, Math.max(bb.minY - p.y, p.y - bb.maxY));
            double dz = Math.max(0, Math.max(bb.minZ - p.z, p.z - bb.maxZ));
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return best;
    }

    private LivingEntity sweepHit(
            float[][] tr, int t, double radiusBlocks, double stretch, float dmg, Vec3 push) {
        Vec3 a = track(tr, t - 1), b = track(tr, t);
        double r = radiusBlocks * sf();
        AABB box = new AABB(stretched(d, a, stretch), stretched(d, b, stretch)).inflate(r + 2);
        if (stretch > 1) box = box.minmax(new AABB(a, b).inflate(r + 2));
        LivingEntity first = null;
        for (LivingEntity le :
                d.level().getEntitiesOfClass(LivingEntity.class, box, this::hittable)) {
            if (hitThisAction.contains(le.getId())) continue;
            if (!swept(a, b, stretch, r, le.getBoundingBox())) continue;
            hitThisAction.add(le.getId());
            le.invulnerableTime = 0;
            le.hurt(d.damageSources().mobAttack(d), dmg);
            if (push.lengthSqr() > 0) {
                le.push(push.x, push.y, push.z);
                le.hurtMarked = true;
            }
            if (first == null) first = le;
        }
        return first;
    }

    // Beyond the limb the whole way out to the reach counts, not only its end.
    private boolean swept(Vec3 a, Vec3 b, double stretch, double r, AABB bb) {
        int n = 0;
        if (stretch > 1)
            n =
                    (int)
                            Math.ceil(
                                    Math.max(a.distanceTo(d.position()), b.distanceTo(d.position()))
                                            * (stretch - 1)
                                            / r);
        for (int i = 0; i <= n; i++) {
            double k = n == 0 ? stretch : 1 + (stretch - 1) * i / n;
            if (segBoxDist(stretched(d, a, k), stretched(d, b, k), bb) <= r) return true;
        }
        return false;
    }

    private void holdAt(LivingEntity v, Vec3 p) {
        // A rider would stay on the mount and only take the damage.
        if (v.isPassenger()) v.stopRiding();
        if (v instanceof ServerPlayer sp) {
            sp.connection.teleport(p.x, p.y, p.z, sp.getYRot(), sp.getXRot());
        } else {
            v.setPos(p.x, p.y, p.z);
        }
        v.setDeltaMovement(Vec3.ZERO);
        v.fallDistance = 0;
    }

    /** Where the jaws can get to, seen from the body. */
    private Vec3 biteReach(LivingEntity e) {
        double s = sf();
        Vec3 fw = forward(d.getYRot()), rt = new Vec3(-fw.z, 0, fw.x);
        Vec3 rel = e.position().add(0, e.getBbHeight() * 0.45, 0).subtract(d.position());
        double f = Math.max(0.1, rel.dot(fw)), side = rel.dot(rt);
        double ang = Mth.clamp(Math.atan2(side, f), -0.55, 0.55);
        double dist = Mth.clamp(Math.sqrt(f * f + side * side), 8.0 * s, 14.5 * s);
        double up = Mth.clamp(rel.y, 0.4 * s, 9.5 * s);
        return d.position()
                .add(fw.scale(Math.cos(ang) * dist))
                .add(rt.scale(Math.sin(ang) * dist))
                .add(0, up, 0);
    }

    private void tickBite(int t) {
        if (t <= T_BITE_LOCK || biteAt == null) {
            // The aim follows the target while the neck is drawn back and is fixed just before the
            // jaws come down, so a fast player can still get out of the way.
            if (target != null) {
                turnTowards(target.position(), 5f);
                giveRoom();
                biteAt = biteReach(target);
            } else if (biteAt == null || t <= 1) {
                biteAt = d.position().add(forward(d.getYRot()).scale(12 * sf())).add(0, 1, 0);
            }
            d.getEntityData()
                    .set(
                            DragonData.BITE_AT,
                            new Vector3f((float) biteAt.x, (float) biteAt.y, (float) biteAt.z));
        }
        if (t == T_BITE_A - 2) sound(SoundEvents.EVOKER_FANGS_ATTACK, 3f, 0.4f);
        if (t >= T_BITE_A && t <= T_BITE_B) {
            LivingEntity v = biteHit();
            if (v != null
                    && v.isAlive()
                    && !Downed.is(v)
                    && v.getBbHeight() < 3.5 * sf()
                    && d.getRandom().nextFloat() < 0.2f) {
                setAction(DragonData.GRAB);
                held = v;
                sound(SoundEvents.PLAYER_ATTACK_CRIT, 3f, 0.5f);
                return;
            }
        }
        if (t >= T_BITE) setAction(DragonData.NONE);
    }

    /** Shuffles back from somebody who stands right at its chest, there the neck can not bite. */
    private void giveRoom() {
        double s = sf();
        Vec3 fw = forward(d.getYRot());
        double gap = 11.5 * s - target.position().subtract(d.position()).dot(fw);
        if (gap <= 0) return;
        Vec3 p = d.position().subtract(fw.scale(Math.min(gap, 0.2 * s)));
        Vec3 heel = p.subtract(fw.scale(4.5 * s));
        double g = groundAt(d.level(), heel.x, heel.z, d.getY() + 2);
        if (Double.isNaN(g) || Math.abs(g - d.getY()) > 1.6) return;
        d.setPos(p.x, d.getY(), p.z);
        followGround();
    }

    private LivingEntity biteHit() {
        double r = 1.9 * sf();
        Vec3 from = biteAt.subtract(forward(d.getYRot()).scale(sf())).add(0, 1.6 * sf(), 0);
        LivingEntity first = null;
        for (LivingEntity le :
                d.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(from, biteAt).inflate(r + 1),
                                this::hittable)) {
            if (hitThisAction.contains(le.getId()) || Downed.is(le)) continue;
            if (segBoxDist(from, biteAt, le.getBoundingBox()) > r) continue;
            hitThisAction.add(le.getId());
            le.invulnerableTime = 0;
            le.hurt(
                    d.damageSources().mobAttack(d),
                    (float) DragonConfig.d(DragonConfig.BITE_DAMAGE, 27.0));
            if (first == null || le == target) first = le;
        }
        return first;
    }

    /** The clip starts at the end of a bite straight ahead, the prey starts where it was bitten. */
    private Vec3 grabPoint(int t) {
        Vec3 p = track(DragonPoses.TRACK_GRAB, t);
        double k = NeckStrike.grabWeight((t - 3) / 20f);
        return biteAt == null || k <= 0 ? p : p.lerp(biteAt, k);
    }

    private void tickGrab(int t) {
        if (held == null
                || !held.isAlive()
                || held.level() != d.level()
                || (t > 1 && Downed.is(held))) {
            held = null;
            if (t > 4) {
                setAction(DragonData.NONE);
            }
        }
        if (held != null) {
            Vec3 m = grabPoint(t);
            Vec3 prev = grabPoint(t - 1);
            if (t < T_GRAB_THROW) {
                if (held instanceof ServerPlayer) {
                    held.fallDistance = 0;
                    if (t <= 2) holdAt(held, m.subtract(0, held.getBbHeight() * 0.5, 0));
                } else holdAt(held, m.subtract(0, held.getBbHeight() * 0.5, 0));
                held.addEffect(
                        new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 9, false, false));
                held.addEffect(new MobEffectInstance(MobEffects.JUMP, 5, 128, false, false));
                if (t % 13 == 6) {
                    held.invulnerableTime = 0;
                    held.hurt(
                            d.damageSources().mobAttack(d),
                            (float) DragonConfig.d(DragonConfig.GRAB_DAMAGE, 12.5));
                    sound(SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, 2f, 0.5f);
                }
                heldVel = m.subtract(prev);
            } else if (t == T_GRAB_THROW) {
                double ang =
                        Math.toRadians(
                                d.getYRot() + 180 + (d.getRandom().nextDouble() - 0.5) * 260);
                Vec3 dir =
                        new Vec3(-Math.sin(ang), 0, Math.cos(ang))
                                .scale(DragonConfig.d(DragonConfig.THROW_STRENGTH, 2.6));
                if (dir.dot(forward(d.getYRot())) < 0) dir = dir.scale(-1);
                d.getEntityData().set(DragonData.HELD, -1);
                held.setDeltaMovement(dir.x, 0.95, dir.z);
                held.hurtMarked = true;
                sound(SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.9f);
                held = null;
            }
        }
        if (t >= T_GRAB) setAction(DragonData.NONE);
    }

    private void tickPin(int t) {
        if (t == T_PIN_HIT) {
            Vec3 paw = track(DragonPoses.TRACK_PIN, t);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 2.2f, 0.6f);
            double r = 2.6 * sf();
            LivingEntity best = null;
            double bd = 1e9;
            for (LivingEntity le :
                    d.level()
                            .getEntitiesOfClass(
                                    LivingEntity.class,
                                    new AABB(paw, paw).inflate(r + 1, 4, r + 1),
                                    this::hittable)) {
                double dd = le.position().subtract(paw).multiply(1, 0, 1).length();
                if (dd < r && Math.abs(le.getY() - d.getY()) < 3 && dd < bd && !Downed.is(le)) {
                    bd = dd;
                    best = le;
                }
            }
            if (best != null) {
                held = best;
                best.hurt(
                        d.damageSources().mobAttack(d),
                        (float) DragonConfig.d(DragonConfig.PIN_DAMAGE, 8.0) * 2f);
            }
            impactDamage(new Vec3(paw.x, d.getY(), paw.z), 5 * sf(), 3f, 0.8);
        }
        if (held != null && t > T_PIN_HIT && t < T_PIN_RELEASE) {
            if (!held.isAlive() || held.level() != d.level() || Downed.is(held)) {
                held = null;
            } else {
                // The paw stands on its claws, a player lies in the hollow under it and is
                // kept there by their own client.
                Vec3 paw = track(DragonPoses.TRACK_PIN, t);
                if (!(held instanceof ServerPlayer) || t <= T_PIN_HIT + 2)
                    holdAt(held, new Vec3(paw.x, d.getY(), paw.z));
                if (held instanceof Pinned p) p.eygarsDragon$pin();
                held.fallDistance = 0;
                held.addEffect(
                        new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 5, false, false));
                if (t % 10 == 6) {
                    held.invulnerableTime = 0;
                    held.hurt(
                            d.damageSources().mobAttack(d),
                            (float) DragonConfig.d(DragonConfig.PIN_DAMAGE, 8.0));
                }
            }
        }
        if (t == T_PIN_RELEASE && held != null) {
            Vec3 out =
                    held.position().subtract(d.position()).multiply(1, 0, 1).normalize().scale(0.8);
            held.setDeltaMovement(out.x, 0.3, out.z);
            held.hurtMarked = true;
            held = null;
        }
        if (t >= T_PIN) setAction(DragonData.NONE);
    }

    private void pushOutEntities() {
        double s = DragonConfig.scale() / 16.0;
        float yaw = d.getYRot();
        Vec3 f = forward(yaw), r = new Vec3(-f.z, 0, f.x);

        double halfW = 20 * s, front = 30 * s, back = 36 * s;
        AABB box =
                d.getBoundingBox()
                        .inflate(Math.max(front, back) + 2, 6 * sf(), Math.max(front, back) + 2);
        for (LivingEntity le :
                d.level().getEntitiesOfClass(LivingEntity.class, box, this::hittable)) {
            if (le == held) continue;
            if (le.getY() > d.getY() + 70 * s) continue;
            Vec3 v = le.position().subtract(d.position());
            double lf = v.dot(f), lr = v.dot(r);
            double w = halfW + le.getBbWidth() * 0.5;
            if (lf > front || lf < -back || Math.abs(lr) > w) continue;
            double sideOut = (lr >= 0 ? 1 : -1) * (w + 0.15) - lr;
            Vec3 out = r.scale(sideOut);
            if (le instanceof Player) {
                Vec3 pv = r.scale(Math.signum(sideOut) * 0.35);
                le.setDeltaMovement(pv.x, Math.max(0.1, le.getDeltaMovement().y), pv.z);
                le.hurtMarked = true;
            } else {
                le.setPos(le.getX() + out.x, le.getY(), le.getZ() + out.z);
            }
        }
    }

    public Vec3 mouth() {
        Vec3 m = hitboxes == null ? null : hitboxes.mouth();
        if (m != null) return m;
        float[][] tbl = poseTable();
        return modelToWorld(d, tbl[8], d.getYRot());
    }

    private float[][] poseTable() {
        return switch (state) {
            case DragonData.SLEEP, DragonData.DEATH -> DragonPoses.SLEEP;
            case DragonData.WAKE -> stateTicks < 60 ? DragonPoses.SLEEP : DragonPoses.GROUND;
            case DragonData.FLY ->
                    (action == DragonData.STRAFE_FIRE || action == DragonData.STRAFE_START)
                            ? DragonPoses.STRAFE
                            : DragonPoses.FLY;
            case DragonData.TAKEOFF, DragonData.DEATH_FALL -> DragonPoses.FLY;
            case DragonData.GLIDE ->
                    (action == DragonData.STRAFE_FIRE || action == DragonData.STRAFE_START)
                            ? DragonPoses.STRAFE
                            : DragonPoses.GLIDE;
            case DragonData.HOVER, DragonData.ULT_END -> DragonPoses.HOVER;
            case DragonData.ULT_RISE, DragonData.ULT_CHARGE -> DragonPoses.ULT;
            case DragonData.ULT_FIRE -> DragonPoses.ULT_FIRE;
            case DragonData.LAND ->
                    stateTicks < T_LAND_CONTACT ? DragonPoses.GLIDE : DragonPoses.GROUND;
            case DragonData.WALK -> DragonPoses.WALK;
            default -> DragonPoses.GROUND;
        };
    }

    static final float FAN = 7 * Mth.DEG_TO_RAD;

    private void shootFireball() {
        if (target == null) return;
        Vec3 m = mouth();
        double spd = DragonConfig.d(DragonConfig.FIREBALL_SPEED, 1.25);
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0);
        double flight = aim.distanceTo(m) / spd;
        aim = aim.add(target.getDeltaMovement().scale(flight * 0.8));
        Vec3 dir = aim.subtract(m).normalize().scale(spd);
        // The first one goes at the target, the others fly left and right of it.
        int count = DragonConfig.i(DragonConfig.FIREBALL_COUNT, 1);
        for (int i = 0; i < count; i++) {
            Vec3 to = i == 0 ? dir : dir.yRot((i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * FAN);
            EnderFireballEntity fb = new EnderFireballEntity(d.level(), d, to);
            fb.setPos(m.x, m.y - 0.5, m.z);
            fb.setDeltaMovement(to);
            d.level().addFreshEntity(fb);
        }
        sound(SoundEvents.ENDER_DRAGON_SHOOT, 6f, 0.8f + d.getRandom().nextFloat() * 0.15f);
    }

    static final double JET_R0 = 0.35, JET_R1 = 2.4;
    static final double ULT_R0 = 2.34, ULT_R1 = 6.5;
    static final int JET_DELAY = 3;

    private record Jet(Vec3 from, Vec3 to, BlockPos fireAt) {}

    private final ArrayDeque<Jet> jets = new ArrayDeque<>();
    private int lastJetTick = -100;

    private Vec3 clampAim(Vec3 want, double maxYaw, double minPitch, double maxPitch) {
        double yaw = Math.toDegrees(Math.atan2(-want.x, want.z));
        double pitch = Math.toDegrees(Math.asin(Mth.clamp(want.y, -1, 1)));
        double dy = Mth.clamp(Mth.wrapDegrees(yaw - d.getYRot()), -maxYaw, maxYaw);
        pitch = Mth.clamp(pitch, minPitch, maxPitch);
        double cp = Math.cos(Math.toRadians(pitch));
        return forward((float) (d.getYRot() + dy))
                .scale(cp)
                .add(0, Math.sin(Math.toRadians(pitch)), 0)
                .normalize();
    }

    private void trackBreathAim(Vec3 m, double degPerTick) {
        if (target == null) return;
        Vec3 want =
                clampAim(
                        target.position()
                                .add(0, target.getBbHeight() * 0.5, 0)
                                .subtract(m)
                                .normalize(),
                        62,
                        -72,
                        38);
        double ang = Math.acos(Mth.clamp(breathAim.dot(want), -1, 1));
        if (ang > 1e-4) {
            double k = Math.min(1.0, Math.toRadians(degPerTick) / ang);
            breathAim = breathAim.scale(1 - k).add(want.scale(k)).normalize();
        }
        breathAim = clampAim(breathAim, 62, -72, 38);
        turnTowards(target.position(), 1.6f);
    }

    private Jet castJet(Vec3 m, Vec3 aim, double range) {
        Vec3 end = m.add(aim.scale(range));
        BlockHitResult bh =
                d.level()
                        .clip(
                                new ClipContext(
                                        m,
                                        end,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        d));
        boolean hit = bh.getType() == HitResult.Type.BLOCK;
        Vec3 to = hit ? bh.getLocation() : end;
        d.getEntityData()
                .set(DragonData.JET, new Vector3f((float) to.x, (float) to.y, (float) to.z));
        if (d.tickCount - lastJetTick > 1) jets.clear();
        lastJetTick = d.tickCount;
        jets.addLast(new Jet(m, to, hit ? bh.getBlockPos().relative(bh.getDirection()) : null));
        if (jets.size() <= JET_DELAY) return null;
        return jets.removeFirst();
    }

    private void clearJet() {
        jets.clear();
        d.getEntityData().set(DragonData.JET, new Vector3f(0, DragonData.JET_NONE, 0));
    }

    private void scorch(BlockPos at, int tries, int spread, boolean longFire) {
        for (int i = 0; i < tries; i++) {
            BlockPos p =
                    at.offset(
                            d.getRandom().nextInt(spread * 2 + 1) - spread,
                            0,
                            d.getRandom().nextInt(spread * 2 + 1) - spread);

            if (!p.equals(at)
                    && d.level()
                                    .clip(
                                            new ClipContext(
                                                    Vec3.atCenterOf(at),
                                                    Vec3.atCenterOf(p),
                                                    ClipContext.Block.COLLIDER,
                                                    ClipContext.Fluid.NONE,
                                                    d))
                                    .getType()
                            != HitResult.Type.MISS) continue;
            for (int dy = 1; dy >= -2; dy--)
                if (longFire
                        ? EnderFireBlock.tryPlaceLong(d.level(), p.above(dy))
                        : EnderFireBlock.tryPlace(d.level(), p.above(dy))) break;
        }
    }

    private void jetDamage(Jet j, float dmg, double r0, double r1, boolean pierceCooldown) {
        Vec3 ax = j.to.subtract(j.from);
        double len = ax.length();
        if (len < 0.5) return;
        Vec3 aim = ax.scale(1 / len);
        AABB box = new AABB(j.from, j.to).inflate(r1 + 2);
        for (LivingEntity le :
                d.level().getEntitiesOfClass(LivingEntity.class, box, this::hittable)) {
            Vec3 c = le.position().add(0, le.getBbHeight() * 0.5, 0);
            double along = Mth.clamp(c.subtract(j.from).dot(aim), 0, len);
            double rad = r0 + (r1 - r0) * Math.sqrt(along / len);
            double a0 = Math.max(0, along - 1.5), a1 = Math.min(len, along + 1.5);
            if (segBoxDist(
                            j.from.add(aim.scale(a0)),
                            j.from.add(aim.scale(a1)),
                            le.getBoundingBox())
                    > rad) continue;
            BlockHitResult h =
                    d.level()
                            .clip(
                                    new ClipContext(
                                            j.from,
                                            le.getEyePosition(),
                                            ClipContext.Block.COLLIDER,
                                            ClipContext.Fluid.NONE,
                                            d));
            BlockHitResult h2 =
                    d.level()
                            .clip(
                                    new ClipContext(
                                            j.from,
                                            c,
                                            ClipContext.Block.COLLIDER,
                                            ClipContext.Fluid.NONE,
                                            d));
            if (h.getType() != HitResult.Type.MISS && h2.getType() != HitResult.Type.MISS) continue;
            if (pierceCooldown) le.invulnerableTime = 0;
            le.hurt(d.damageSources().indirectMagic(d, d), dmg);
        }
    }

    private void tickBreath() {
        Vec3 m = mouth();
        trackBreathAim(m, DragonConfig.d(DragonConfig.BREATH_TURN_RATE, 2.2));
        double range = DragonConfig.d(DragonConfig.BREATH_RANGE, 26.0) * Math.max(1, sf());
        Jet j = castJet(m, breathAim, range);
        if (actionTicks % 16 == 0) sound(SoundEvents.ENDER_DRAGON_SHOOT, 3f, 0.5f);
        if (j == null) return;
        if (actionTicks % 5 == 0)
            jetDamage(
                    j,
                    (float) DragonConfig.d(DragonConfig.BREATH_DAMAGE, 6.0),
                    JET_R0,
                    JET_R1 * Math.max(1, sf()),
                    false);
        if (j.fireAt != null && actionTicks % 3 == 0) scorch(j.fireAt, 2, 1, false);
        if (actionTicks % 10 == 0)
            level().playSound(
                            null,
                            j.to.x,
                            j.to.y,
                            j.to.z,
                            SoundEvents.FIRECHARGE_USE,
                            SoundSource.HOSTILE,
                            2f,
                            0.5f);
    }

    private void tailHit(int t) {
        double kb = DragonConfig.d(DragonConfig.TAIL_KNOCKBACK, 3.2);
        for (float[][] tr :
                new float[][][] {
                    DragonPoses.TRACK_TAIL_TIP,
                    DragonPoses.TRACK_TAIL_7,
                    DragonPoses.TRACK_TAIL_MID,
                    DragonPoses.TRACK_TAIL_3
                }) {
            Vec3 a = track(tr, t - 1), b = track(tr, t);
            Vec3 sweep = b.subtract(a).multiply(1, 0, 1);
            Vec3 dir = sweep.lengthSqr() > 1e-4 ? sweep.normalize() : forward(d.getYRot() - 90);
            sweepHit(
                    tr,
                    t,
                    2.4,
                    tailStretch(),
                    (float) DragonConfig.d(DragonConfig.TAIL_DAMAGE, 20.0),
                    dir.scale(kb).add(0, 0.85, 0));
        }
    }

    private boolean ultAllowed() {
        return DragonConfig.b(DragonConfig.ULT_ENABLED, true);
    }

    private void startUltimate() {
        ultUsed = true;
        setAction(DragonData.NONE);
        strafePhase = 0;
        approachLanding = false;
        spitsLeft = 0;
        if (DragonData.onGround(state) || state == DragonData.LAND) {
            ultPending = true;
            setState(DragonData.TAKEOFF);
        } else {
            beginUltRise();
        }
    }

    private void beginUltRise() {
        BlockPos o = origin();

        ultPoint =
                new Vec3(
                        o.getX() + 0.5,
                        Math.max(surfaceY(o.getX() + 0.5, o.getZ() + 0.5), o.getY() + 60)
                                + 30 * sf(),
                        o.getZ() + 0.5);
        setState(DragonData.ULT_RISE);
        sound(SoundEvents.ENDER_DRAGON_GROWL, 10f, 0.5f);
    }

    private void hoverAt(Vec3 p, double maxSpeed) {
        Vec3 to = p.subtract(d.position());
        soar(to.scale(Math.min(maxSpeed / Math.max(0.01, to.length()), 0.08)));
    }

    // Only runs every 5 ticks during the ultimate, so the wide search is fine.
    private void linkCrystals(boolean on) {
        Vec3 chest = modelToWorld(d, new float[] {0f, 70f, -30f}, d.getYRot());
        BlockPos tgt = on ? BlockPos.containing(chest) : null;
        boolean any = false;
        for (EndCrystal c :
                d.level().getEntitiesOfClass(EndCrystal.class, d.getBoundingBox().inflate(200))) {
            c.setBeamTarget(tgt);
            any = true;
        }
        if (on && any && stateTicks % 10 == 0 && d.getHealth() < d.getMaxHealth())
            d.heal(crystalHeal() * 0.5f);
    }

    private void tickUltRise() {
        hoverAt(ultPoint, 1.2);
        if (target != null) turnTowards(target.position(), 3f);
        if (stateTicks >= 20 && stateTicks % 5 == 0) linkCrystals(true);
        if (stateTicks >= T_ULT_RISE) setState(DragonData.ULT_CHARGE);
    }

    private void tickUltCharge() {
        hoverAt(ultPoint, 0.3);
        if (target == null) target = findTarget(200);
        if (target != null) turnTowards(target.position(), 2f);
        if (stateTicks % 5 == 0) linkCrystals(true);
        if (stateTicks % 20 == 0) sound(SoundEvents.BEACON_AMBIENT, 6f, 0.5f + stateTicks / 160f);
        if (stateTicks == 96) sound(SoundEvents.ENDER_DRAGON_GROWL, 10f, 0.4f);
        if (stateTicks == T_ULT_BURST) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 8f, 0.4f);
            sound(SoundEvents.WARDEN_SONIC_BOOM, 6f, 0.6f);
            Vec3 below = new Vec3(d.getX(), surfaceY(d.getX(), d.getZ()), d.getZ());
            double r = 34 * sf();
            for (LivingEntity le :
                    d.level()
                            .getEntitiesOfClass(
                                    LivingEntity.class,
                                    new AABB(below, below).inflate(r, 60, r),
                                    this::hittable)) {
                Vec3 v = le.position().subtract(below).multiply(1, 0, 1);
                double dist = v.length();
                if (dist > r) continue;
                double f = 1 - dist / r;
                le.hurt(d.damageSources().mobAttack(d), (float) (4 + 6 * f));
                Vec3 dir = dist > 0.01 ? v.normalize() : new Vec3(1, 0, 0);
                le.push(dir.x * (0.8 + 1.6 * f), 0.5 + 0.4 * f, dir.z * (0.8 + 1.6 * f));
                le.hurtMarked = true;
            }
        }
        if (stateTicks >= T_ULT_CHARGE) {
            linkCrystals(false);
            ultTicksLeft = DragonConfig.i(DragonConfig.ULT_TICKS, 180);
            ultAim =
                    target != null
                            ? target.getEyePosition().subtract(mouth()).normalize()
                            : new Vec3(0, -1, 0);
            setState(DragonData.ULT_FIRE);
        }
    }

    private void tickUltFire() {
        hoverAt(ultPoint, 0.2);
        Vec3 m = mouth();

        LivingEntity aimAt = null;
        double best = 1e9;
        for (ServerPlayer p : level().players()) {
            if (!validTarget(p)) continue;
            BlockHitResult h =
                    d.level()
                            .clip(
                                    new ClipContext(
                                            m,
                                            p.getEyePosition(),
                                            ClipContext.Block.COLLIDER,
                                            ClipContext.Fluid.NONE,
                                            d));
            boolean seen = h.getType() == HitResult.Type.MISS;
            double dd = p.distanceToSqr(d) + (seen ? 0 : 1e6);
            if (dd < best) {
                best = dd;
                aimAt = p;
            }
        }
        if (aimAt != null) {
            target = aimAt;
            Vec3 want = aimAt.position().add(0, 0.6, 0).subtract(m).normalize();
            double maxTurn = Math.toRadians(1.5);
            double ang = Math.acos(Mth.clamp(ultAim.dot(want), -1, 1));
            if (ang > 1e-4) {
                double k = Math.min(1.0, maxTurn / ang);
                ultAim = ultAim.scale(1 - k).add(want.scale(k)).normalize();
            }
            turnTowards(aimAt.position(), 1.0f);
        }
        breathAim = ultAim;
        double range = DragonConfig.d(DragonConfig.ULT_RANGE, 260.0) * Math.max(1, sf());
        Jet j = castJet(m, ultAim, range);
        if (stateTicks % 10 == 0) sound(SoundEvents.ENDER_DRAGON_SHOOT, 8f, 0.35f);
        if (j != null) {
            if (stateTicks % 4 == 0)
                jetDamage(
                        j,
                        (float) DragonConfig.d(DragonConfig.ULT_DAMAGE, 9.0),
                        ULT_R0,
                        ULT_R1 * Math.max(1, sf()),
                        true);
            if (j.fireAt != null && stateTicks % 2 == 0) scorch(j.fireAt, 4, 3, true);
            if (stateTicks % 8 == 0)
                level().playSound(
                                null,
                                j.to.x,
                                j.to.y,
                                j.to.z,
                                SoundEvents.GENERIC_EXPLODE.value(),
                                SoundSource.HOSTILE,
                                1.5f,
                                0.4f);
        }
        if (--ultTicksLeft <= 0) setState(DragonData.ULT_END);
    }

    public Vec3 breathAim() {
        return breathAim;
    }

    private void impactDamage(Vec3 c, double radius, float dmg, double kb) {
        for (LivingEntity le :
                d.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(c, c).inflate(radius, 4, radius),
                                this::hittable)) {
            Vec3 v = le.position().subtract(c).multiply(1, 0, 1);
            double dist = v.length();
            if (dist > radius) continue;
            if (!le.onGround() && le.getY() - c.y > 2.5) continue;
            double f = 1.0 - dist / radius;
            le.hurt(d.damageSources().mobAttack(d), (float) (dmg * (0.35 + 0.65 * f)));
            Vec3 dir = dist > 0.01 ? v.normalize() : new Vec3(1, 0, 0);
            le.push(dir.x * kb * (0.4 + f), 0.35 + 0.4 * f, dir.z * kb * (0.4 + f));
            le.hurtMarked = true;
        }
    }

    private void tickDeathFall() {
        vy = Math.max(vy - 0.06, -1.6);
        double g = groundAt(d.level(), d.getX(), d.getZ(), d.getY() + 1);
        double ny = d.getY() + vy;
        spin *= 0.92f;
        d.setYRot(d.getYRot() + spin);
        drift = drift.lerp(forward(d.getYRot()).scale(0.18), 0.2);
        if (!Double.isNaN(g) && ny <= g) {
            d.setPos(d.getX() + drift.x, g, d.getZ() + drift.z);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.4f);
            d.getEntityData().set(DragonData.CRASHED, true);
            setState(DragonData.DEATH);
            d.setHealth(0.0f);
        } else {
            d.setPos(d.getX() + drift.x, ny, d.getZ() + drift.z);
            if (stateTicks > 400) {
                setState(DragonData.DEATH);
                d.setHealth(0.0f);
            }
        }
    }

    public void deathMove() {
        if (d.level().isClientSide) return;
        if (state != DragonData.DEATH) setState(DragonData.DEATH);
        double g = groundAt(d.level(), d.getX(), d.getZ(), d.getY() + 1);
        if (!Double.isNaN(g) && d.getY() > g + 0.05) {
            vy = Math.max(vy - 0.06, -1.6);
            d.setPos(d.getX(), Math.max(g, d.getY() + vy), d.getZ());
        }
        updateParts();
    }

    private int lastSeenState = Integer.MIN_VALUE;

    public void clientTick() {
        int packed = d.getEntityData().get(DragonData.STATE);
        if (packed != lastSeenState) {
            lastSeenState = packed;
            state = DragonData.id(packed);
            stateTicks = 0;
        }
        stateTicks++;
        action = DragonData.id(d.getEntityData().get(DragonData.ACTION));
        updateParts();
    }

    private DragonHitboxes hitboxes;

    public DragonHitboxes hitboxes() {
        return hitboxes;
    }

    public void updateParts() {
        if (DragonConfig.b(DragonConfig.ANIMATED_HITBOXES, true)
                && d.getSubEntities().length == DragonHitboxes.PARTS) {
            if (hitboxes == null) hitboxes = new DragonHitboxes(d);
            if (hitboxes.update()) return;
        }
        EnderDragonPart[] parts = d.getSubEntities();
        float[][] tbl = poseTable();
        boolean ground = DragonData.onGround(state) || state == DragonData.LAND;

        int[] idx =
                ground ? new int[] {0, 1, 12, 3, 4, 11, 9, 10} : new int[] {0, 1, 2, 3, 4, 5, 6, 7};
        if (ground != partsGround || !partsSized) resizeParts(ground);
        for (int i = 0; i < parts.length && i < 8; i++) {
            EnderDragonPart p = parts[i];
            Vec3 old = p.position();
            float[] pt = tbl[Math.min(idx[i], tbl.length - 1)];
            Vec3 w = modelToWorld(d, pt, d.getYRot());
            double y = ground && (i == 2 || i >= 5) ? d.getY() : w.y - p.getBbHeight() * 0.5;
            p.setPos(w.x, y, w.z);
            p.xo = old.x;
            p.yo = old.y;
            p.zo = old.z;
            p.xOld = old.x;
            p.yOld = old.y;
            p.zOld = old.z;
        }
    }

    private boolean partsGround, partsSized;

    private void resizeParts(boolean ground) {
        partsGround = ground;
        partsSized = true;
        double s = DragonConfig.scale() / 1.6;
        float[][] sizes =
                ground
                        ? new float[][] {
                            {3.2f, 2.8f},
                            {3.6f, 3.6f},
                            {6.5f, 7.5f},
                            {3.8f, 3.4f},
                            {3.2f, 2.8f},
                            {6.0f, 5.5f},
                            {3.4f, 6.0f},
                            {3.4f, 6.0f}
                        }
                        : new float[][] {
                            {3.0f, 2.6f},
                            {3.6f, 3.6f},
                            {6.0f, 5.2f},
                            {3.6f, 3.2f},
                            {2.6f, 2.4f},
                            {1.8f, 1.8f},
                            {5.0f, 2.0f},
                            {5.0f, 2.0f}
                        };
        EnderDragonPart[] parts = d.getSubEntities();
        for (int i = 0; i < parts.length && i < sizes.length; i++) {
            ((EnderDragonPartAccessor) parts[i])
                    .eygarsDragon$setSize(
                            EntityDimensions.scalable(
                                    (float) (sizes[i][0] * s), (float) (sizes[i][1] * s)));
            parts[i].refreshDimensions();
        }
    }
}
