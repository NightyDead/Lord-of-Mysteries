package com.nightydead.lordofmysteries.skills;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * 结构占卜处理器
 * 在指定范围内查找距离最近的目标结构，用于占卜类技能的定位逻辑。
 */
public final class StructureDivinationHandler {

    /** 结构放置网格搜索的最大圈数，防止远距离搜索卡滞 */
    private static final int MAX_PLACEMENT_RINGS = 32;

    private StructureDivinationHandler() {}

    /**
     * 查找距离起点最近的目标结构
     * 根据结构的随机放置参数换算搜索圈数，并对结果做最终距离校验。
     *
     * @param level       服务端世界
     * @param origin      搜索起点（通常为玩家位置）
     * @param structureId 目标结构 ID
     * @param radius      最大搜索半径（方块）
     * @return 最近结构的位置；未找到或超出半径时返回 null
     */
    public static BlockPos findNearestStructure(ServerLevel level, BlockPos origin, ResourceLocation structureId, int radius) {
        var structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var target = structureRegistry.getHolder(ResourceKey.<Structure>create(Registries.STRUCTURE, structureId));
        if (target.isEmpty()) {
            return null;
        }

        var chunkSource = level.getChunkSource();
        int placementRings = 0;
        for (var placement : chunkSource.getGeneratorState().getPlacementsForStructure(target.get())) {
            if (placement instanceof RandomSpreadStructurePlacement randomSpread) {
                // 原版随机结构定位按放置网格而非方块计数。额外一圈覆盖当前网格之外的边界。
                long spacing = (long) randomSpread.spacing() * SectionPos.SECTION_SIZE;
                long rings = Math.ceilDiv(radius, spacing) + 1;
                placementRings = Math.max(placementRings, (int) Math.min(MAX_PLACEMENT_RINGS, rings));
            }
        }

        var result = chunkSource.getGenerator().findNearestMapStructure(
                level, HolderSet.direct(target.get()), origin, placementRings, false);
        // 结果可能超出请求半径，需做最终距离校验
        if (result == null || origin.distSqr(result.getFirst()) > (double) radius * radius) {
            return null;
        }
        return result.getFirst();
    }
}
