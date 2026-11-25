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

public final class StructureDivinationHandler {

    private static final int MAX_PLACEMENT_RINGS = 32;

    private StructureDivinationHandler() {}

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
        if (result == null || origin.distSqr(result.getFirst()) > (double) radius * radius) {
            return null;
        }
        return result.getFirst();
    }
}
