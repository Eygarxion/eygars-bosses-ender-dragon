package com.eygarxion.eygarsbosses.enderdragon.compat;

import com.eygarxion.eygarsbosses.enderdragon.EygarsEnderDragon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Players who lie bleeding on the ground with PlayerRevive. They still count as alive, so without
 * this a boss keeps attacking them. The mod is optional, that is why it is asked by reflection.
 */
public final class Downed {
    private Downed() {}

    private static MethodHandle bleeding;
    private static boolean looked;

    private static void look() {
        looked = true;
        if (!ModList.get().isLoaded("playerrevive")) return;
        try {
            bleeding =
                    MethodHandles.publicLookup()
                            .findStatic(
                                    Class.forName(
                                            "team.creative.playerrevive.server.PlayerReviveServer"),
                                    "isBleeding",
                                    MethodType.methodType(boolean.class, Player.class));
            EygarsEnderDragon.LOG.info("PlayerRevive found, downed players are left alone");
        } catch (ReflectiveOperationException | LinkageError ex) {
            EygarsEnderDragon.LOG.warn("PlayerRevive is there but could not be asked", ex);
        }
    }

    public static boolean is(Entity e) {
        if (!(e instanceof Player p)) return false;
        if (!looked) look();
        if (bleeding == null) return false;
        try {
            return (boolean) bleeding.invokeExact(p);
        } catch (Throwable t) {
            bleeding = null;
            EygarsEnderDragon.LOG.warn("PlayerRevive stopped answering", t);
            return false;
        }
    }
}
