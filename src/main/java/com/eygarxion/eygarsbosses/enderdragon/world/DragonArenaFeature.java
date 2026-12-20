package com.eygarxion.eygarsbosses.enderdragon.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Rebuilds the main End island, column by column, from {@link IslandShape} (runs first,
 * in the RAW_GENERATION step, for every chunk of the central island). Every column is a
 * pure function of its coordinates, so chunks join seamlessly. Below y=80 the column is
 * written exactly (vanilla terrain is replaced); above it only solid blocks are written, so
 * a chunk generated later can never cut into a spire or a cage built from its neighbour.
 */
public class DragonArenaFeature extends Feature<NoneFeatureConfiguration> {
    public DragonArenaFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!EndIsland.enabled()) return false;
        WorldGenLevel level = ctx.level();
        BlockPos o = ctx.origin();
        int cx0 = (o.getX() >> 4) << 4, cz0 = (o.getZ() >> 4) << 4;
        double near = Math.hypot(Math.max(Math.abs(cx0 + 8) - 8, 0), Math.max(Math.abs(cz0 + 8) - 8, 0));
        if (near > IslandShape.R_WRITE) return false;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        int ymin = Math.max(IslandShape.Y_MIN, level.getMinBuildHeight()), ymax = Math.min(IslandShape.Y_MAX, level.getMaxBuildHeight() - 1);
        for (int x = cx0; x < cx0 + 16; x++) {
            for (int z = cz0; z < cz0 + 16; z++) {
                double r = Math.hypot(x, z);
                if (r > IslandShape.R_WRITE) continue;
                double top = IslandShape.surface(x + 0.5, z + 0.5), bot = IslandShape.bottom(x + 0.5, z + 0.5);
                for (int y = ymin; y < ymax; y++) {
                    byte b = IslandShape.block(x, y, z, top, bot);
                    if (b == IslandShape.AIR) b = IslandShape.anySpire(x, y, z);
                    mp.set(x, y, z);
                    if (b != IslandShape.AIR) level.setBlock(mp, EndIsland.state(b), 2);
                    else if (y < 80 && !level.getBlockState(mp).isAir()) level.setBlock(mp, air, 2);
                }
            }
        }
        return true;
    }
}
