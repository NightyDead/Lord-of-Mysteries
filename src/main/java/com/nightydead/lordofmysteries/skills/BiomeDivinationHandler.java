package com.nightydead.lordofmysteries.skills;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;

public final class BiomeDivinationHandler {

    private static final int MIN_HORIZONTAL_STEP = 128;
    private static final int MAX_HORIZONTAL_RINGS = 48;
    private static final int MIN_VERTICAL_STEP = 64;
    private static final int MAX_VERTICAL_INTERVALS = 6;

    private BiomeDivinationHandler() {}

    public static BlockPos findNearestBiome(ServerLevel level, BlockPos center, ResourceLocation biomeId, int radius) {
        ResourceKey<Biome> target = ResourceKey.create(Registries.BIOME, biomeId);
        var biomeSource = level.getChunkSource().getGenerator().getBiomeSource();
        if (biomeSource.possibleBiomes().stream().noneMatch(biome -> biome.is(target))) {
            return null;
        }

        int horizontalStep = Math.max(MIN_HORIZONTAL_STEP, Math.ceilDiv(radius, MAX_HORIZONTAL_RINGS));
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 1;
        int verticalStep = Math.max(MIN_VERTICAL_STEP, Math.ceilDiv(maxY - minY, MAX_VERTICAL_INTERVALS));
        int[] heights = Mth.outFromOrigin(Mth.clamp(center.getY(), minY, maxY), minY, maxY, verticalStep).toArray();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        double nearestDistanceSquared = (double) radius * radius;
        for (BlockPos offset : BlockPos.spiralAround(BlockPos.ZERO, radius / horizontalStep, Direction.EAST, Direction.SOUTH)) {
            int dx = offset.getX() * horizontalStep;
            int dz = offset.getZ() * horizontalStep;
            int ringDistance = Math.max(Math.abs(dx), Math.abs(dz));
            if ((double) ringDistance * ringDistance > nearestDistanceSquared) {
                break;
            }

            double horizontalDistanceSquared = (double) dx * dx + (double) dz * dz;
            for (int y : heights) {
                double dy = (double) y - center.getY();
                double distanceSquared = horizontalDistanceSquared + dy * dy;
                if (distanceSquared > nearestDistanceSquared) {
                    break;
                }

                cursor.set(center.getX() + dx, y, center.getZ() + dz);
                if (level.getBiome(cursor).is(target)) {
                    if (distanceSquared == 0) {
                        return center;
                    }
                    nearest = cursor.immutable();
                    nearestDistanceSquared = distanceSquared;
                    break;
                }
            }
        }
        return nearest;
    }
}
