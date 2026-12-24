package com.eygarxion.eygarsbosses.enderdragon;

import com.eygarxion.eygarsbosses.enderdragon.boss.DragonAccess;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonBrain;
import com.eygarxion.eygarsbosses.enderdragon.boss.DragonData;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Comparator;

public final class DragonCommands {
    private DragonCommands() {}

    static final String ROOT = "eygarsbosses";

    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher()
                .register(
                        Commands.literal(ROOT)
                                .requires(s -> s.hasPermission(2))
                                .then(
                                        Commands.literal("dragon")
                                                .then(
                                                        Commands.literal("info")
                                                                .executes(DragonCommands::info))
                                                .then(
                                                        Commands.literal("state")
                                                                .then(
                                                                        Commands.argument(
                                                                                        "name",
                                                                                        StringArgumentType
                                                                                                .word())
                                                                                .suggests(
                                                                                        (c, b) ->
                                                                                                SharedSuggestionProvider
                                                                                                        .suggest(
                                                                                                                Arrays
                                                                                                                        .asList(
                                                                                                                                DragonData
                                                                                                                                        .STATE_NAMES),
                                                                                                                b))
                                                                                .executes(
                                                                                        c ->
                                                                                                force(
                                                                                                        c,
                                                                                                        true))))
                                                .then(
                                                        Commands.literal("action")
                                                                .then(
                                                                        Commands.argument(
                                                                                        "name",
                                                                                        StringArgumentType
                                                                                                .word())
                                                                                .suggests(
                                                                                        (c, b) ->
                                                                                                SharedSuggestionProvider
                                                                                                        .suggest(
                                                                                                                Arrays
                                                                                                                        .asList(
                                                                                                                                DragonData
                                                                                                                                        .ACTION_NAMES),
                                                                                                                b))
                                                                                .executes(
                                                                                        c ->
                                                                                                force(
                                                                                                        c,
                                                                                                        false))))));
    }

    private static <T extends Entity> T nearest(
            CommandSourceStack src, Class<T> type, double range) {
        return src
                .getLevel()
                .getEntitiesOfClass(
                        type, new AABB(src.getPosition(), src.getPosition()).inflate(range))
                .stream()
                .min(Comparator.comparingDouble(d -> d.distanceToSqr(src.getPosition())))
                .orElse(null);
    }

    private static int index(String[] names, String name) {
        return Arrays.asList(names).indexOf(name);
    }

    private static Component msg(String key, Object... args) {
        return Component.translatable("commands." + EygarsEnderDragon.MODID + "." + key, args);
    }

    private static final double RANGE = 400;

    private static int info(CommandContext<CommandSourceStack> c) {
        EnderDragon d = nearest(c.getSource(), EnderDragon.class, RANGE);
        if (d == null) {
            c.getSource().sendFailure(msg("not_found", (int) RANGE));
            return 0;
        }
        DragonBrain b = ((DragonAccess) d).eygarsDragon$brain();
        c.getSource()
                .sendSuccess(
                        () ->
                                msg(
                                        "info",
                                        DragonData.STATE_NAMES[b.state()],
                                        DragonData.ACTION_NAMES[b.action()],
                                        Math.round(d.getHealth()),
                                        Math.round(d.getMaxHealth()),
                                        b.target() == null ? "-" : b.target().getName(),
                                        b.partySize(),
                                        b.playersHere(),
                                        Math.round(b.resistance() * 100),
                                        b.crystalHeal()),
                        false);
        return 1;
    }

    private static int force(CommandContext<CommandSourceStack> c, boolean state) {
        EnderDragon d = nearest(c.getSource(), EnderDragon.class, RANGE);
        if (d == null) {
            c.getSource().sendFailure(msg("not_found", (int) RANGE));
            return 0;
        }
        String name = StringArgumentType.getString(c, "name");
        int idx = index(state ? DragonData.STATE_NAMES : DragonData.ACTION_NAMES, name);
        if (idx < 0) {
            c.getSource().sendFailure(msg("unknown", name));
            return 0;
        }
        DragonBrain b = ((DragonAccess) d).eygarsDragon$brain();
        if (state) b.forceState(idx);
        else b.forceAction(idx);
        c.getSource().sendSuccess(() -> msg(state ? "state_set" : "action_set", name), true);
        return 1;
    }
}
