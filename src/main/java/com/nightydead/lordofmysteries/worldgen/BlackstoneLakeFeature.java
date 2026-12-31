package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.entity.LavaOctopusEntity;
import com.nightydead.lordofmysteries.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.event.EventHooks;

import java.util.Arrays;

/** 在天然洞穴的岩层中挖出浅湖，湖面比洞穴地面低一格。 */
public final class BlackstoneLakeFeature extends Feature<NoneFeatureConfiguration> {
    private static final int MIN_Y = -52;
    private static final int MAX_Y = -12;
    private static final int RADIUS = 6; // 含湖岸，最外侧再留一格检查洞穴通道

    public BlackstoneLakeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    public static boolean inHeightRange(int y) {
        return y >= MIN_Y && y <= MAX_Y;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) return false;

        BlockPos origin = context.origin();
        int top = Math.min(MAX_Y, Math.min(origin.getY(), level.getMaxBuildHeight() - 6));
        int bottom = Math.max(MIN_Y, level.getMinBuildHeight() + 3);
        for (int y = top; y >= bottom; y--) {
            BlockPos center = origin.atY(y);
            if (!level.isEmptyBlock(center.above(2)) || !level.getBlockState(center.above()).is(BlockTags.BASE_STONE_OVERWORLD)
                    || !level.isEmptyBlock(center.above(3)) || !level.isEmptyBlock(center.above(4))
                    || level.getHeight(Heightmap.Types.WORLD_SURFACE, center.getX(), center.getZ()) <= y + 5
                    || level.getBiome(center).is(Biomes.DEEP_DARK) || !opensIntoCave(level, center)) continue;

            int[][] depths = shape(context.random());
            if (!canCarve(level, center, depths) || hasNearbyWater(level, center)) continue;
            carve(level, center, depths, context.random());
            populate(level, center, context.random());
            return true;
        }
        return false;
    }

    /** 湖岸外至少有一条两格高的天然通道，一直延伸到本区块边界。 */
    private static boolean opensIntoCave(WorldGenLevel level, BlockPos center) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int local = direction.getAxis().choose(center.getX(), 0, center.getZ()) & 15;
            int edge = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 15 - local : local;
            if (edge <= RADIUS) continue;
            BlockPos.MutableBlockPos cursor = center.above(2).mutable();
            for (int distance = 1; distance <= edge; distance++) {
                cursor.move(direction);
                if (!level.isEmptyBlock(cursor) || !level.isEmptyBlock(cursor.above())) break;
                if (distance == edge) return true;
            }
        }
        return false;
    }

    /** -1 保留原地形，0 是连续一圈湖岸，正数为熔岩深度。 */
    private static int[][] shape(RandomSource random) {
        int[][] depths = new int[2 * RADIUS + 1][2 * RADIUS + 1];
        for (int[] row : depths) Arrays.fill(row, -1);
        double radiusX = 3.5 + random.nextDouble() * 1.5;
        double radiusZ = 3.5 + random.nextDouble() * 1.5;
        for (int x = 1; x < depths.length - 1; x++) {
            for (int z = 1; z < depths.length - 1; z++) {
                double dx = (x - RADIUS) / radiusX;
                double dz = (z - RADIUS) / radiusZ;
                double distance = dx * dx + dz * dz + (random.nextDouble() - 0.5) * 0.22;
                if (distance > 1) continue;
                depths[x][z] = distance < 0.32 ? 3 : distance < 0.72 ? 2 : 1;
                for (int i = x - 1; i <= x + 1; i++) {
                    for (int j = z - 1; j <= z + 1; j++) {
                        if (depths[i][j] < 0) depths[i][j] = 0;
                    }
                }
            }
        }
        return depths;
    }

    /** 先检查整片湖盆，再动方块。保留矿脉、遗迹和含水层，并封住深水区的侧壁。 */
    private static boolean canCarve(WorldGenLevel level, BlockPos center, int[][] depths) {
        for (int x = 0; x < depths.length; x++) {
            for (int z = 0; z < depths.length; z++) {
                int depth = depths[x][z];
                if (depth < 0) continue;
                BlockPos pos = center.offset(x - RADIUS, 0, z - RADIUS);
                var floor = level.getBlockState(pos.above());
                if (!floor.isAir() && !floor.is(BlockTags.BASE_STONE_OVERWORLD)) return false;
                var above = level.getBlockState(pos.above(2));
                if (!above.getFluidState().isEmpty()) return false;
                if (depth > 0 && !above.isAir() && !above.is(BlockTags.BASE_STONE_OVERWORLD)) return false;
                if (level.getBiome(pos).is(Biomes.DEEP_DARK)) return false;
                for (int down = 0; down <= Math.max(2, depth); down++) {
                    BlockPos below = pos.below(down);
                    var state = level.getBlockState(below);
                    if (down < Math.max(1, depth)) {
                        if (!state.is(BlockTags.BASE_STONE_OVERWORLD)) return false;
                    } else if (!state.isSolidRender(level, below)) return false;
                }
            }
        }
        return true;
    }

    /** 原版泉水生成后才选址。水源在区块开始更新后才会铺开，可能从岸外流入湖中。 */
    private static boolean hasNearbyWater(WorldGenLevel level, BlockPos center) {
        int top = Math.min(center.getY() + 16, level.getMaxBuildHeight() - 1);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-11, 1, -11), center.offset(11, 0, 11).atY(top))) {
            if (level.getFluidState(pos).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    private static void carve(WorldGenLevel level, BlockPos center, int[][] depths, RandomSource random) {
        for (int x = 0; x < depths.length; x++) {
            for (int z = 0; z < depths.length; z++) {
                int depth = depths[x][z];
                if (depth < 0) continue;
                BlockPos pos = center.offset(x - RADIUS, 0, z - RADIUS);
                if (depth == 0) {
                    Block rim = random.nextInt(6) == 0 ? Blocks.BASALT : Blocks.BLACKSTONE;
                    level.setBlock(pos, rim.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (!level.isEmptyBlock(pos.above())) {
                        level.setBlock(pos.above(), rim.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                } else {
                    level.setBlock(pos.above(), Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    for (int down = 0; down < depth; down++) {
                        level.setBlock(pos.below(down), Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void populate(WorldGenLevel level, BlockPos pos, RandomSource random) {
        if (!level.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        LavaOctopusEntity octopus = ModEntities.LAVA_OCTOPUS.get().create(level.getLevel());
        if (octopus == null) return;
        octopus.setPersistenceRequired();
        octopus.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
        EventHooks.finalizeMobSpawn(octopus, level, level.getCurrentDifficultyAt(pos), MobSpawnType.CHUNK_GENERATION, null);
        level.addFreshEntity(octopus);
    }
}
