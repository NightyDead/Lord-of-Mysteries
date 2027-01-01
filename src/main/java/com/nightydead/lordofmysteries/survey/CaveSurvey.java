package com.nightydead.lordofmysteries.survey;

import com.nightydead.lordofmysteries.worldgen.BlackstoneLakeFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import javax.annotation.Nullable;

/** 在已加载区块或存档快照内勘测。入口是地下可站立的位置，不假定地表有直达通道。 */
public final class CaveSurvey {
    private static final int MAX_GEODE_CHECKS = 96;

    public record Site(BlockPos entrance, BlockPos target) {}

    private CaveSurvey() {}

    @Nullable
    public static Site locate(ServerLevel level, LevelChunk chunk, boolean geothermal) {
        if (level.dimension() != Level.OVERWORLD) return null;
        return locate(SurveyChunk.loaded(chunk), geothermal);
    }

    @Nullable
    public static Site locate(SurveyChunk chunk, boolean geothermal) {
        int geodeChecks = 0;
        for (int i = chunk.getSectionCount() - 1; i >= 0; i--) {
            int base = chunk.getSectionYFromSectionIndex(i) << 4;
            if (geothermal) {
                // 湖心只可能落在区块中央四格。黑石和湖面位于同一高度。
                if (!chunk.maybeHas(i, s -> s.is(Blocks.BLACKSTONE))) continue;
                for (int y = base + 15; y >= base; y--) {
                    if (!BlackstoneLakeFeature.inHeightRange(y)) continue;
                    for (int x = 7; x <= 8; x++) for (int z = 7; z <= 8; z++) {
                        BlockPos center = chunk.getPos().getBlockAt(x, y, z);
                        if (!source(chunk, center) || !source(chunk, center.below())
                                || !chunk.getBlockState(center.above()).isAir()) continue;
                        Site lake = shore(chunk, center);
                        if (lake != null) return lake;
                    }
                }
            } else {
                if (!chunk.maybeHas(i, s -> s.is(Blocks.BUDDING_AMETHYST))) continue;
                BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
                int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
                for (int y = 15; y >= 0; y--) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    cursor.set(minX + x, base + y, minZ + z);
                    if (!chunk.getBlockState(cursor).is(Blocks.BUDDING_AMETHYST)) continue;
                    // 指令填满母岩的区块也只做有限次矿壳检查。
                    if (++geodeChecks > MAX_GEODE_CHECKS) return null;
                    Site geode = geode(chunk, cursor.immutable());
                    if (geode != null) return geode;
                }
            }
        }
        return null;
    }

    private static boolean source(SurveyChunk chunk, BlockPos pos) {
        BlockState state = chunk.getBlockState(pos);
        return state.is(Blocks.LAVA) && state.getFluidState().isSource();
    }

    @Nullable
    private static Site shore(SurveyChunk chunk, BlockPos center) {
        int lava = 0, rock = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, 0, -6), center.offset(6, 0, 6))) {
            if (source(chunk, pos)) lava++;
            else if (chunk.getBlockState(pos).is(Blocks.BLACKSTONE)) rock++;
        }
        if (lava < 16 || rock < 4) return null;

        // 从湖心沿原有洞穴向外找岸，避免将玩家引到熔岩上方或隔墙的另一条洞穴。
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos shore = null;
            for (int step = 1; step <= 7; step++) {
                BlockPos pos = center.relative(direction, step);
                if (shore == null && source(chunk, pos) && chunk.getBlockState(pos.above()).isAir()) continue;
                BlockState floor = chunk.getBlockState(pos);
                if (shore == null && !floor.is(Blocks.BLACKSTONE) && !floor.is(Blocks.BASALT)) break;
                BlockPos feet = chunk.getBlockState(pos.above()).isAir() ? pos.above() : pos.above(2);
                if (!canStand(chunk, feet)) break;
                shore = feet;
            }
            if (shore != null) return new Site(shore, center);
        }
        return null;
    }

    @Nullable
    private static Site geode(SurveyChunk chunk, BlockPos bud) {
        boolean amethyst = false, calcite = false;
        for (BlockPos pos : BlockPos.betweenClosed(bud.offset(-2, -2, -2), bud.offset(2, 2, 2))) {
            if (!inside(chunk, pos)) continue;
            BlockState state = chunk.getBlockState(pos);
            amethyst |= state.is(Blocks.AMETHYST_BLOCK);
            calcite |= state.is(Blocks.CALCITE);
            if (amethyst && calcite) break;
        }
        if (!amethyst || !calcite) return null;

        // 沿矿壳寻找附近的干燥通道。封闭晶洞允许开凿普通岩石，但不穿越流体、基岩或建筑。
        BlockPos inner = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int step = 1; step <= 6; step++) {
                BlockPos pos = bud.relative(direction, step);
                if (!inside(chunk, pos)) break;
                BlockState state = chunk.getBlockState(pos);
                if (!state.isAir() && !stone(state)) break;
                BlockState head = chunk.getBlockState(pos.above());
                if (!head.isAir() && !stone(head)) break;
                BlockPos feet = state.isAir() ? pos : pos.above();
                if (!canStand(chunk, feet)) continue;
                if (step > 2) return new Site(feet, bud);
                inner = feet;
            }
        }
        return inner == null ? null : new Site(inner, bud);
    }

    // 区块的 getBlockState 只用 X/Z 的低四位索引，跨边界前必须截断。
    private static boolean inside(SurveyChunk chunk, BlockPos pos) {
        return (pos.getX() >> 4) == chunk.getPos().x && (pos.getZ() >> 4) == chunk.getPos().z;
    }

    private static boolean stone(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.BLACKSTONE) || state.is(Blocks.BASALT)
                || state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.CALCITE) || state.is(Blocks.SMOOTH_BASALT);
    }

    private static boolean canStand(SurveyChunk chunk, BlockPos feet) {
        return !chunk.isOutsideBuildHeight(feet.above()) && stone(chunk.getBlockState(feet.below()))
                && chunk.getBlockState(feet).isAir() && chunk.getBlockState(feet.above()).isAir();
    }
}
