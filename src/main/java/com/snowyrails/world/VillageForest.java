package com.snowyrails.world;

import com.snowyrails.world.StationBuilder.Canvas;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

/**
 * Classic worlds do not use the winter preset's spruce decorator. Supplement
 * them with the vanilla spruce configured feature around the actual route
 * origin. No individual tree is hard-coded and no occupied volume is cleared.
 */
final class VillageForest {
    private VillageForest() { }

    static void plantInClassicWorld(Canvas c) {
        if (SnowyPlainsChunkGenerator.isSnowyRailsWorld(c.level)) return;
        var features = c.level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var spruce = features.getHolder(TreeFeatures.SPRUCE);
        if (spruce.isEmpty()) return;
        Random rng = new Random(c.level.getSeed() ^ (long) c.ox * 341873128712L ^ (long) c.oz * 132897987541L ^ 0x5772CE20L);
        for (int gx = -100; gx <= 100; gx += 10) {
            for (int gz = -110; gz <= 110; gz += 10) {
                int x = gx + rng.nextInt(5) - 2;
                int z = gz + rng.nextInt(5) - 2;
                float density = VillageLayout.surroundingForestDensity(x, z);
                if (density < 0.28F || rng.nextFloat() >= density * 0.42F) continue;
                int wx = c.ox + x, wz = c.oz + z;
                int y = c.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
                // Avoid cliffs or an unrelated underground/sky base far from the station.
                if (Math.abs(y - c.by) > 16 || y + 14 >= c.level.getMaxBuildHeight()) continue;
                BlockPos origin = new BlockPos(wx, y, wz);
                // The crown, not just the trunk, must remain inside the world border.
                if (!c.level.getWorldBorder().isWithinBounds(origin.offset(-3, 0, -3))
                        || !c.level.getWorldBorder().isWithinBounds(origin.offset(3, 0, 3))
                        || !c.level.getBlockState(origin.below()).is(BlockTags.DIRT)
                        || !emptyTreeVolume(c, origin)) continue;
                spruce.get().value().place(c.level, c.level.getChunkSource().getGenerator(),
                        RandomSource.create(rng.nextLong()), origin);
            }
        }
    }

    private static boolean emptyTreeVolume(Canvas c, BlockPos origin) {
        // Vanilla spruce has a crown of radius <=3 and height <12. Reject any
        // blocks, including player inventories, instead of overwriting them.
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 12; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState existing = c.level.getBlockState(pos);
                    if (!existing.isAir() && !existing.is(Blocks.SNOW)) return false;
                }
            }
        }
        return true;
    }
}
