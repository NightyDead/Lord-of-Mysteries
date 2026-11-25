package com.nightydead.lordofmysteries.skills;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;

/**
 * 生物群系占卜处理器
 * 以螺旋采样方式在目标半径内寻找距离最近的目标生物群系，
 * 用于生物群系占卜类技能的定位逻辑。
 */
public final class BiomeDivinationHandler {

    /** 水平采样步长的最小值（方块） */
    private static final int MIN_HORIZONTAL_STEP = 128;
    /** 水平方向最大采样圈数 */
    private static final int MAX_HORIZONTAL_RINGS = 48;
    /** 垂直采样步长的最小值（方块） */
    private static final int MIN_VERTICAL_STEP = 64;
    /** 垂直方向最大采样层数 */
    private static final int MAX_VERTICAL_INTERVALS = 6;

    private BiomeDivinationHandler() {}

    /**
     * 查找距离起点最近的目标生物群系
     * 按水平螺旋 + 垂直分层采样，一旦某圈/某层距离已超过当前最近值即提前终止。
     *
     * @param level   服务端世界
     * @param center  搜索起点（通常为玩家位置）
     * @param biomeId 目标生物群系 ID
     * @param radius  最大搜索半径（方块）
     * @return 最近生物群系的采样点位置；未找到时返回 null
     */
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
                // 螺旋逐圈向外，本圈已超出当前最近距离则后续圈也不可能更近
                break;
            }

            double horizontalDistanceSquared = (double) dx * dx + (double) dz * dz;
            for (int y : heights) {
                double dy = (double) y - center.getY();
                double distanceSquared = horizontalDistanceSquared + dy * dy;
                if (distanceSquared > nearestDistanceSquared) {
                    // 垂直采样按由近及远排列，超出最近距离即可跳过本列剩余层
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
