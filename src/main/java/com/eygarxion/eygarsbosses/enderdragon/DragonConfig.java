package com.eygarxion.eygarsbosses.enderdragon;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class DragonConfig {
    private DragonConfig() {}

    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue ANIMATED_HITBOXES;
    public static final ModConfigSpec.DoubleValue SCALE;
    public static final ModConfigSpec.BooleanValue CUSTOM_ISLAND;
    public static final ModConfigSpec.DoubleValue CRYSTAL_RANGE;
    public static final ModConfigSpec.DoubleValue MAX_HEALTH;
    public static final ModConfigSpec.DoubleValue WAKE_RADIUS;
    public static final ModConfigSpec.BooleanValue PARTY_SCALING;
    public static final ModConfigSpec.DoubleValue PARTY_HEALTH_MIN;
    public static final ModConfigSpec.DoubleValue PARTY_HEALTH_FULL;
    public static final ModConfigSpec.DoubleValue PARTY_RESISTANCE;
    public static final ModConfigSpec.DoubleValue PARTY_RESISTANCE_MAX;
    public static final ModConfigSpec.DoubleValue CRYSTAL_HEAL;
    public static final ModConfigSpec.BooleanValue GUARDIAN_ENABLED;
    public static final ModConfigSpec.IntValue GUARDIAN_LIMIT;
    public static final ModConfigSpec.DoubleValue GUARDIAN_HEALTH;
    public static final ModConfigSpec.DoubleValue GUARDIAN_DAMAGE;
    public static final ModConfigSpec.BooleanValue GUARDIAN_GRAB;
    public static final ModConfigSpec.BooleanValue TARGET_CREATIVE;
    public static final ModConfigSpec.BooleanValue SLEEP_ON_FIRST_FIGHT;
    public static final ModConfigSpec.DoubleValue FLY_SPEED;
    public static final ModConfigSpec.DoubleValue WALK_SPEED;
    public static final ModConfigSpec.DoubleValue AGGRESSION_SCALE;
    public static final ModConfigSpec.IntValue ATTACK_COOLDOWN;
    public static final ModConfigSpec.IntValue GROUND_PHASE_TICKS;
    public static final ModConfigSpec.IntValue GROUND_PHASE_COOLDOWN;
    public static final ModConfigSpec.DoubleValue FIREBALL_DAMAGE;
    public static final ModConfigSpec.IntValue FIREBALL_COUNT;
    public static final ModConfigSpec.IntValue FILE_VERSION;
    public static final ModConfigSpec.DoubleValue FIREBALL_SPEED;
    public static final ModConfigSpec.IntValue FIRE_LIFETIME_MIN;
    public static final ModConfigSpec.IntValue FIRE_LIFETIME_MAX;
    public static final ModConfigSpec.DoubleValue FIRE_DAMAGE;
    public static final ModConfigSpec.DoubleValue BREATH_DAMAGE;
    public static final ModConfigSpec.DoubleValue BREATH_RANGE;
    public static final ModConfigSpec.IntValue BREATH_TICKS;
    public static final ModConfigSpec.IntValue FIREBALL_SPITS;
    public static final ModConfigSpec.DoubleValue STRAFE_DAMAGE;
    public static final ModConfigSpec.DoubleValue BREATH_TURN_RATE;
    public static final ModConfigSpec.DoubleValue CLAW_DAMAGE;
    public static final ModConfigSpec.DoubleValue CLAW_REACH;
    public static final ModConfigSpec.DoubleValue STOMP_DAMAGE;
    public static final ModConfigSpec.DoubleValue STOMP_RADIUS;
    public static final ModConfigSpec.DoubleValue STOMP_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue TAIL_DAMAGE;
    public static final ModConfigSpec.DoubleValue TAIL_REACH;
    public static final ModConfigSpec.DoubleValue LANDING_DAMAGE;
    public static final ModConfigSpec.DoubleValue TAIL_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue BITE_DAMAGE;
    public static final ModConfigSpec.DoubleValue GRAB_DAMAGE;
    public static final ModConfigSpec.DoubleValue THROW_STRENGTH;
    public static final ModConfigSpec.DoubleValue PIN_DAMAGE;
    public static final ModConfigSpec.BooleanValue ULT_ENABLED;
    public static final ModConfigSpec.DoubleValue ULT_HEALTH;
    public static final ModConfigSpec.DoubleValue ULT_DAMAGE;
    public static final ModConfigSpec.IntValue ULT_TICKS;
    public static final ModConfigSpec.DoubleValue ULT_RANGE;
    public static final ModConfigSpec.IntValue ULT_FIRE_LIFETIME;
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE;
    public static final ModConfigSpec.BooleanValue LEG_IK;
    public static final ModConfigSpec.BooleanValue OBSTACLE_BENDING;
    public static final ModConfigSpec.IntValue PARTICLE_AMOUNT;
    public static final ModConfigSpec.IntValue FOG_DISTANCE;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();
        common.translation(key("general")).push("general");
        ENABLED =
                common.translation(key("general.enabled"))
                        .comment("Replace the vanilla Ender Dragon with the Eygar's Bosses dragon")
                        .define("enabled", true);
        ANIMATED_HITBOXES =
                common.translation(key("general.animatedHitboxes"))
                        .comment(
                                "Hitboxes follow the animated model (head, neck, body, legs, wings,"
                                        + " tail). Press F3+B to see them")
                        .define("animatedHitboxes", true);
        SCALE =
                common.translation(key("general.scale"))
                        .comment(
                                "Size of the dragon (1.0 = model size, 1.6 = shoulder about 7"
                                        + " blocks high). Affects visuals, hitboxes and reach")
                        .defineInRange("scale", 1.6, 0.5, 3.0);
        CUSTOM_ISLAND =
                common.translation(key("general.customIsland"))
                        .comment(
                                "Generate the dragon's own main End island (arena, nest, 16 claw"
                                    + " spires, bone arches). Only affects newly generated Ends")
                        .define("customIsland", true);
        CRYSTAL_RANGE =
                common.translation(key("general.crystalHealRange"))
                        .comment("How far an end crystal can heal the dragon from (vanilla 32)")
                        .defineInRange("crystalHealRange", 160.0, 8.0, 400.0);
        MAX_HEALTH =
                common.translation(key("general.maxHealth"))
                        .comment("Maximum health of the dragon (vanilla 200)")
                        .defineInRange("maxHealth", 640.0, 1.0, 100000.0);
        WAKE_RADIUS =
                common.translation(key("general.wakeRadius"))
                        .comment(
                                "Horizontal distance at which an approaching player wakes the"
                                        + " sleeping dragon")
                        .defineInRange("wakeRadius", 45.0, 8.0, 200.0);
        TARGET_CREATIVE =
                common.translation(key("general.targetCreative"))
                        .comment(
                                "Creative-mode players wake and are targeted by the dragon (useful"
                                        + " for testing)")
                        .define("targetCreative", false);
        SLEEP_ON_FIRST_FIGHT =
                common.translation(key("general.sleepOnFirstFight"))
                        .comment(
                                "A newly spawned dragon (the End's first dragon and every respawned"
                                        + " one) sleeps beside the exit portal until a player comes"
                                        + " near")
                        .define("sleepOnFirstFight", true);
        FILE_VERSION =
                common.translation(key("general.fileVersion"))
                        .comment("Set by the mod, please leave it alone")
                        .defineInRange("fileVersion", 0, 0, 2);
        common.pop();
        common.translation(key("party")).push("party");
        PARTY_SCALING =
                common.translation(key("party.enabled"))
                        .comment(
                                "The dragon gets stronger with every player who fights it on the"
                                        + " main End island and with the armour they wear")
                        .define("enabled", true);
        PARTY_HEALTH_MIN =
                common.translation(key("party.healthUnarmoured"))
                        .comment("Max health added by a player without armour")
                        .defineInRange("healthUnarmoured", 25.0, 0.0, 10000.0);
        PARTY_HEALTH_FULL =
                common.translation(key("party.healthArmoured"))
                        .comment(
                                "Max health added by a player in full netherite. Better modded"
                                        + " armour adds up to twice as much")
                        .defineInRange("healthArmoured", 200.0, 0.0, 10000.0);
        PARTY_RESISTANCE =
                common.translation(key("party.resistance"))
                        .comment(
                                "Share of the damage the dragon shrugs off for every player in"
                                        + " full netherite (0.08 = 8%). Less armour, less of it")
                        .defineInRange("resistance", 0.08, 0.0, 1.0);
        PARTY_RESISTANCE_MAX =
                common.translation(key("party.resistanceMax"))
                        .comment("The most damage the dragon can shrug off, however many fight it")
                        .defineInRange("resistanceMax", 0.6, 0.0, 0.95);
        CRYSTAL_HEAL =
                common.translation(key("party.crystalHeal"))
                        .comment(
                                "Health an end crystal gives back in a second, for every player"
                                        + " on the island")
                        .defineInRange("crystalHeal", 4.0, 0.0, 1000.0);
        common.pop();
        common.translation(key("guardian")).push("guardian");
        GUARDIAN_ENABLED =
                common.translation(key("guardian.enabled"))
                        .comment(
                                "A crystal guardian comes for the player who destroys an end"
                                        + " crystal during the dragon fight")
                        .define("enabled", true);
        GUARDIAN_LIMIT =
                common.translation(key("guardian.limit"))
                        .comment("The most crystal guardians alive at once")
                        .defineInRange("limit", 4, 1, 32);
        GUARDIAN_HEALTH =
                common.translation(key("guardian.health"))
                        .comment("Max health of a crystal guardian")
                        .defineInRange("health", 80.0, 1.0, 1024.0);
        GUARDIAN_DAMAGE =
                common.translation(key("guardian.damage"))
                        .comment("Damage of its bite and claws")
                        .defineInRange("damage", 9.0, 0.0, 200.0);
        GUARDIAN_GRAB =
                common.translation(key("guardian.grab"))
                        .comment(
                                "It may pick its target up and carry it off the island. Sneaking"
                                        + " several times or hitting it breaks the grip")
                        .define("grab", true);
        common.pop();
        common.translation(key("movement")).push("movement");
        FLY_SPEED =
                common.translation(key("movement.flySpeed"))
                        .comment("Cruise flight speed, blocks per tick")
                        .defineInRange("flySpeed", 0.75, 0.1, 3.0);
        WALK_SPEED =
                common.translation(key("movement.walkSpeed"))
                        .comment("Walking speed, blocks per tick")
                        .defineInRange("walkSpeed", 0.16, 0.02, 1.0);
        AGGRESSION_SCALE =
                common.translation(key("movement.aggressionScale"))
                        .comment(
                                "How much faster and angrier the dragon gets as its health drops (0"
                                        + " = constant)")
                        .defineInRange("aggressionScale", 1.0, 0.0, 4.0);
        ATTACK_COOLDOWN =
                common.translation(key("movement.attackCooldown"))
                        .comment("Base ticks between attacks (divided by aggression)")
                        .defineInRange("attackCooldown", 70, 10, 1200);
        GROUND_PHASE_TICKS =
                common.translation(key("movement.groundPhaseTicks"))
                        .comment("How long a ground phase lasts, in ticks")
                        .defineInRange("groundPhaseTicks", 900, 100, 6000);
        GROUND_PHASE_COOLDOWN =
                common.translation(key("movement.groundPhaseCooldown"))
                        .comment("Minimum ticks between two ground phases")
                        .defineInRange("groundPhaseCooldown", 260, 40, 12000);
        common.pop();
        common.translation(key("fire")).push("fire");
        FIREBALL_DAMAGE =
                common.translation(key("fire.fireballDamage"))
                        .comment("Damage of one fireball")
                        .defineInRange("fireballDamage", 12.0, 0.0, 200.0);
        FIREBALL_COUNT =
                common.translation(key("fire.fireballCount"))
                        .comment(
                                "Fireballs thrown with every shot. The first one flies at the"
                                        + " target, the others beside it")
                        .defineInRange("fireballCount", 1, 1, 8);
        FIREBALL_SPEED =
                common.translation(key("fire.fireballSpeed"))
                        .comment("Fireball speed, blocks per tick")
                        .defineInRange("fireballSpeed", 1.25, 0.2, 5.0);
        FIRE_LIFETIME_MIN =
                common.translation(key("fire.fireLifetimeMin"))
                        .comment("Purple fire burns at least this many ticks")
                        .defineInRange("fireLifetimeMin", 300, 10, 2400);
        FIRE_LIFETIME_MAX =
                common.translation(key("fire.fireLifetimeMax"))
                        .comment("Purple fire burns at most this many ticks")
                        .defineInRange("fireLifetimeMax", 400, 10, 2400);
        FIRE_DAMAGE =
                common.translation(key("fire.fireDamage"))
                        .comment("Damage per hit while standing in purple fire")
                        .defineInRange("fireDamage", 3.0, 0.0, 100.0);
        BREATH_DAMAGE =
                common.translation(key("fire.breathDamage"))
                        .comment("Breath damage, applied every 5 ticks while in the stream")
                        .defineInRange("breathDamage", 6.0, 0.0, 200.0);
        BREATH_RANGE =
                common.translation(key("fire.breathRange"))
                        .comment("Reach of the breath, in blocks")
                        .defineInRange("breathRange", 26.0, 4.0, 80.0);
        BREATH_TICKS =
                common.translation(key("fire.breathTicks"))
                        .comment("Duration of the continuous targeted breath (hovering), in ticks")
                        .defineInRange("breathTicks", 90, 20, 600);
        FIREBALL_SPITS =
                common.translation(key("fire.fireballSpits"))
                        .comment(
                                "Single fireballs spat one after another in a fireball attack (+1"
                                        + " below 50%)")
                        .defineInRange("fireballSpits", 3, 1, 8);
        STRAFE_DAMAGE =
                common.translation(key("fire.strafeDamage"))
                        .comment("Strafing-run breath damage every 5 ticks")
                        .defineInRange("strafeDamage", 7.0, 0.0, 200.0);
        BREATH_TURN_RATE =
                common.translation(key("fire.breathTurnRate"))
                        .comment("Maximum degrees per tick the breath follows the target")
                        .defineInRange("breathTurnRate", 2.2, 0.1, 20.0);
        common.pop();
        common.translation(key("melee")).push("melee");
        CLAW_DAMAGE =
                common.translation(key("melee.clawDamage"))
                        .comment("Damage of a claw strike")
                        .defineInRange("clawDamage", 23.0, 0.0, 200.0);
        CLAW_REACH =
                common.translation(key("melee.clawReach"))
                        .comment(
                                "How far in front of the dragon a claw strike hits at scale 1.6, in"
                                        + " blocks. Moves the hits, not the model")
                        .defineInRange("clawReach", 9.0, 4.0, 18.0);
        STOMP_DAMAGE =
                common.translation(key("melee.stompDamage"))
                        .comment("Damage of a stomp")
                        .defineInRange("stompDamage", 20.0, 0.0, 200.0);
        STOMP_RADIUS =
                common.translation(key("melee.stompRadius"))
                        .comment("Radius of the stomp shock wave, in blocks")
                        .defineInRange("stompRadius", 11.0, 1.0, 40.0);
        STOMP_KNOCKBACK =
                common.translation(key("melee.stompKnockback"))
                        .comment("Knockback of the stomp")
                        .defineInRange("stompKnockback", 2.2, 0.0, 10.0);
        TAIL_DAMAGE =
                common.translation(key("melee.tailDamage"))
                        .comment("Damage of a tail strike")
                        .defineInRange("tailDamage", 20.0, 0.0, 200.0);
        TAIL_REACH =
                common.translation(key("melee.tailReach"))
                        .comment(
                                "How far behind the dragon the tail strikes hit at scale 1.6, in"
                                        + " blocks. Moves the hits, not the model")
                        .defineInRange("tailReach", 18.0, 8.0, 36.0);
        LANDING_DAMAGE =
                common.translation(key("melee.landingDamage"))
                        .comment("Damage when the dragon lands next to you")
                        .defineInRange("landingDamage", 10.0, 0.0, 200.0);
        TAIL_KNOCKBACK =
                common.translation(key("melee.tailKnockback"))
                        .comment("Horizontal launch speed of the tail strike")
                        .defineInRange("tailKnockback", 3.2, 0.0, 10.0);
        BITE_DAMAGE =
                common.translation(key("melee.biteDamage"))
                        .comment("Damage of a bite")
                        .defineInRange("biteDamage", 27.0, 0.0, 200.0);
        GRAB_DAMAGE =
                common.translation(key("melee.grabDamage"))
                        .comment("Damage per shake while held in the jaws (4 shakes)")
                        .defineInRange("grabDamage", 12.5, 0.0, 200.0);
        THROW_STRENGTH =
                common.translation(key("melee.throwStrength"))
                        .comment("How far a grabbed player is thrown")
                        .defineInRange("throwStrength", 2.6, 0.0, 10.0);
        PIN_DAMAGE =
                common.translation(key("melee.pinDamage"))
                        .comment("Crush damage every 10 ticks while pinned under the paw")
                        .defineInRange("pinDamage", 8.0, 0.0, 200.0);
        common.pop();
        common.translation(key("ultimate")).push("ultimate");
        ULT_ENABLED =
                common.translation(key("ultimate.enabled"))
                        .comment(
                                "Once per dragon life: invulnerable, rises upright and pours an"
                                        + " enormous breath. Only blocks (pillars) stop it")
                        .define("enabled", true);
        ULT_HEALTH =
                common.translation(key("ultimate.healthFraction"))
                        .comment(
                                "Health fraction that triggers it (it is also used instead of the"
                                        + " killing blow if not used yet)")
                        .defineInRange("healthFraction", 0.3, 0.0, 1.0);
        ULT_DAMAGE =
                common.translation(key("ultimate.damage"))
                        .comment("Damage every 4 ticks inside the beam")
                        .defineInRange("damage", 9.0, 0.0, 500.0);
        ULT_TICKS =
                common.translation(key("ultimate.breathTicks"))
                        .comment("Length of the ultimate breath, in ticks")
                        .defineInRange("breathTicks", 180, 20, 1200);
        ULT_RANGE =
                common.translation(key("ultimate.range"))
                        .comment("Reach of the ultimate beam (covers the whole island)")
                        .defineInRange("range", 260.0, 10.0, 600.0);
        ULT_FIRE_LIFETIME =
                common.translation(key("ultimate.fireLifetime"))
                        .comment("Ticks the fire left by the ultimate burns")
                        .defineInRange("fireLifetime", 600, 20, 6000);
        common.pop();
        COMMON_SPEC = common.build();
        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        CAMERA_SHAKE =
                client.translation(key("cameraShake"))
                        .comment("Camera shake strength (0 disables)")
                        .defineInRange("cameraShake", 1.0, 0.0, 3.0);
        LEG_IK =
                client.translation(key("legIK"))
                        .comment(
                                "Procedural leg IK: feet follow the terrain and brace against"
                                        + " walls")
                        .define("legIK", true);
        OBSTACLE_BENDING =
                client.translation(key("obstacleBending"))
                        .comment(
                                "Tail and wings bend away from blocks instead of clipping through"
                                        + " them")
                        .define("obstacleBending", true);
        PARTICLE_AMOUNT =
                client.translation(key("particleAmount"))
                        .comment("0 = minimal, 1 = normal, 2 = lots")
                        .defineInRange("particleAmount", 1, 0, 2);
        FOG_DISTANCE =
                client.translation(key("fogDistance"))
                        .comment(
                                "How far you can see through the fog of the dragon fight, in blocks"
                                        + " (vanilla: 96)")
                        .defineInRange("fogDistance", 288, 48, 1024);
        CLIENT_SPEC = client.build();
    }

    /**
     * Defaults that changed between versions. A file keeps its own numbers, only the ones nobody
     * touched move on. fireballCount stood at 2 up to 1.0.1 but did nothing, the dragon threw one
     * at a time, so those files get the 1 that matches it.
     */
    static void onLoad(ModConfigEvent.Loading e) {
        if (e.getConfig().getSpec() != COMMON_SPEC || FILE_VERSION.get() > 1) return;
        if (FILE_VERSION.get() < 1 && FIREBALL_COUNT.get() == 2) FIREBALL_COUNT.set(1);
        if (FIRE_LIFETIME_MIN.get() == 100 && FIRE_LIFETIME_MAX.get() == 160) {
            FIRE_LIFETIME_MIN.set(300);
            FIRE_LIFETIME_MAX.set(400);
        }
        FILE_VERSION.set(2);
        COMMON_SPEC.save();
    }

    private static String key(String path) {
        return EygarsEnderDragon.MODID + ".configuration." + path;
    }

    public static double d(ModConfigSpec.DoubleValue v, double def) {
        // The config is not loaded yet during the first ticks of a world, use the default until
        // then.
        return COMMON_SPEC.isLoaded() ? v.get() : def;
    }

    public static int i(ModConfigSpec.IntValue v, int def) {
        return COMMON_SPEC.isLoaded() ? v.get() : def;
    }

    public static boolean b(ModConfigSpec.BooleanValue v, boolean def) {
        return COMMON_SPEC.isLoaded() ? v.get() : def;
    }

    public static double cd(ModConfigSpec.DoubleValue v, double def) {
        return CLIENT_SPEC.isLoaded() ? v.get() : def;
    }

    public static boolean cb(ModConfigSpec.BooleanValue v, boolean def) {
        return CLIENT_SPEC.isLoaded() ? v.get() : def;
    }

    public static int ci(ModConfigSpec.IntValue v, int def) {
        return CLIENT_SPEC.isLoaded() ? v.get() : def;
    }

    public static boolean enabled() {
        return b(ENABLED, true);
    }

    public static double scale() {
        return d(SCALE, 1.6);
    }
}
