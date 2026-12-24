package com.eygarxion.eygarsbosses.enderdragon.world;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;

import java.util.ArrayList;
import java.util.List;

public final class EndIsland {
    private EndIsland() {}

    public static boolean enabled() {
        return DragonConfig.enabled() && DragonConfig.b(DragonConfig.CUSTOM_ISLAND, true);
    }

    public static BlockState state(byte b) {
        return switch (b) {
            case IslandShape.END_STONE -> Blocks.END_STONE.defaultBlockState();
            case IslandShape.OBSIDIAN -> Blocks.OBSIDIAN.defaultBlockState();
            case IslandShape.CRYING -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            case IslandShape.BONE -> Blocks.BONE_BLOCK.defaultBlockState();
            case IslandShape.BRICKS -> Blocks.END_STONE_BRICKS.defaultBlockState();
            case IslandShape.AMETHYST -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case IslandShape.AMETHYST_CLUSTER ->
                    Blocks.AMETHYST_CLUSTER
                            .defaultBlockState()
                            .setValue(AmethystClusterBlock.FACING, Direction.UP);
            case IslandShape.PURPUR ->
                    Blocks.PURPUR_PILLAR
                            .defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            case IslandShape.POLISHED_BLACKSTONE ->
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            case IslandShape.LODESTONE -> Blocks.LODESTONE.defaultBlockState();
            case IslandShape.PURPUR_BLOCK -> Blocks.PURPUR_BLOCK.defaultBlockState();
            case IslandShape.BLACKSTONE -> Blocks.BLACKSTONE.defaultBlockState();
            case IslandShape.BRICK_SLAB -> Blocks.END_STONE_BRICK_SLAB.defaultBlockState();
            case IslandShape.PURPUR_SLAB -> Blocks.PURPUR_SLAB.defaultBlockState();
            case IslandShape.END_ROD ->
                    Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    private static List<SpikeFeature.EndSpike> SPIKES;

    public static List<SpikeFeature.EndSpike> spikes() {
        if (SPIKES == null) {
            List<SpikeFeature.EndSpike> l = new ArrayList<>();
            for (int i = 0; i < IslandShape.SPIKES; i++) {
                int[] c = IslandShape.spireCenter(i);
                l.add(
                        new SpikeFeature.EndSpike(
                                c[0],
                                c[1],
                                4,
                                IslandShape.spireHeight(i),
                                IslandShape.spireGuarded(i)));
            }
            SPIKES = List.copyOf(l);
        }
        return SPIKES;
    }

    static int indexOf(SpikeFeature.EndSpike sp) {
        for (int i = 0; i < IslandShape.SPIKES; i++) {
            int[] c = IslandShape.spireCenter(i);
            if (c[0] == sp.getCenterX() && c[1] == sp.getCenterZ()) return i;
        }
        return -1;
    }

    public static void placeSpire(
            ServerLevelAccessor level,
            RandomSource random,
            SpikeConfiguration config,
            SpikeFeature.EndSpike sp) {
        int i = indexOf(sp);
        int cx = sp.getCenterX(), cz = sp.getCenterZ(), h = sp.getHeight();
        double ground = i >= 0 ? IslandShape.spireGround(i) : 64;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        int[] top = IslandShape.spireTop(cx, cz);
        int far = IslandShape.SPIRE_REACH;
        for (int x = cx - far; x <= cx + far; x++) {
            for (int z = cz - far; z <= cz + far; z++) {
                for (int y = (int) ground - 9; y <= h + 12; y++) {
                    byte b = IslandShape.spireBlock(cx, cz, h, ground, x, y, z);
                    mp.set(x, y, z);
                    if (b != IslandShape.AIR) level.setBlock(mp, state(b), 3);
                    else if (y > h && Math.abs(x - top[0]) <= 3 && Math.abs(z - top[1]) <= 3)
                        level.setBlock(mp, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        BlockPos seat = new BlockPos(top[0], h, top[1]);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                level.setBlock(seat.offset(dx, -1, dz), Blocks.OBSIDIAN.defaultBlockState(), 3);
        for (int[] o : new int[][] {{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            level.setBlock(seat.offset(o[0], 0, o[1]), Blocks.OBSIDIAN.defaultBlockState(), 3);
            level.setBlock(
                    seat.offset(o[0], 1, o[1]), Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
        }
        if (sp.isGuarded()) {
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int dy = 0; dy <= 3; dy++) {
                        boolean edgeX = Math.abs(dx) == 2, edgeZ = Math.abs(dz) == 2;
                        if (edgeX || edgeZ || dy == 3) {
                            BlockPos p = seat.offset(dx, dy + 1, dz);
                            BlockState bars =
                                    Blocks.IRON_BARS
                                            .defaultBlockState()
                                            .setValue(IronBarsBlock.NORTH, edgeX && dz != -2)
                                            .setValue(IronBarsBlock.SOUTH, edgeX && dz != 2)
                                            .setValue(IronBarsBlock.WEST, edgeZ && dx != -2)
                                            .setValue(IronBarsBlock.EAST, edgeZ && dx != 2);
                            level.setBlock(p, bars, 3);
                        }
                    }
        }
        EndCrystal crystal = EntityType.END_CRYSTAL.create(level.getLevel());
        if (crystal != null) {
            crystal.setBeamTarget(config.getCrystalBeamTarget());
            crystal.setInvulnerable(config.isCrystalInvulnerable());
            crystal.moveTo(top[0] + 0.5, h + 1, top[1] + 0.5, random.nextFloat() * 360.0f, 0.0f);
            level.addFreshEntity(crystal);
        }
        level.setBlock(seat, Blocks.BEDROCK.defaultBlockState(), 3);
        level.setBlock(seat.above(), BaseFireBlock.getState(level, seat.above()), 3);
    }

    public static BlockPos nest(LevelAccessor level) {
        int y =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        IslandShape.NEST_X,
                        IslandShape.NEST_Z);
        return new BlockPos(IslandShape.NEST_X, y, IslandShape.NEST_Z);
    }

    public static boolean isOurIsland(LevelAccessor level) {
        if (!enabled()) return false;
        if (level instanceof Level lv && lv.dimension() != Level.END) return false;
        if (level.getBlockState(
                        new BlockPos(
                                IslandShape.DAIS_X, IslandShape.DAIS_Y - 1, IslandShape.DAIS_Z))
                .is(Blocks.LODESTONE)) return true;

        BlockPos n = nest(level);
        var st =
                level.getBlockState(
                        new BlockPos(IslandShape.NEST_X + 13, n.getY() - 1, IslandShape.NEST_Z));
        return st.is(Blocks.BONE_BLOCK) || st.is(Blocks.END_STONE_BRICKS);
    }

    // While the End generates, the island is being written right now. Later only an End that has
    // the island gets the spires, an older one keeps its vanilla pillars.
    public static boolean hasSpires(LevelAccessor level) {
        return enabled() && (!(level instanceof Level) || isOurIsland(level));
    }

    public static boolean hasDais(LevelAccessor level) {
        return enabled()
                && level.getBlockState(
                                new BlockPos(
                                        IslandShape.DAIS_X,
                                        IslandShape.DAIS_Y - 1,
                                        IslandShape.DAIS_Z))
                        .is(Blocks.LODESTONE);
    }
}
