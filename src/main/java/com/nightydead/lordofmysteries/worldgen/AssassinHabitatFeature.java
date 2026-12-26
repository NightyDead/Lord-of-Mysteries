package com.nightydead.lordofmysteries.worldgen;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.entity.ModEntities;
import com.nightydead.lordofmysteries.entity.SerpentBird;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 由数据包控制群系与密度。只在本区块内落点，避免相邻区块重复放巢。 */
public final class AssassinHabitatFeature extends Feature<BlockStateConfiguration> {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, LordofMysteries.MODID);
    static {
        FEATURES.register("assassin_habitat", AssassinHabitatFeature::new);
    }

    public AssassinHabitatFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        WorldGenLevel level = context.level();
        var state = context.config().state;
        var random = context.random();
        boolean nest = state.is(ModBlocks.SERPENT_BIRD_NEST.get());
        boolean buttercup = state.is(ModBlocks.BUTTERCUP.get());
        boolean needsShade = !nest && !buttercup;
        int count = buttercup ? 3 : state.is(ModBlocks.SHADOW_POISON_FLOWER.get()) ? 2 : 1;
        int placed = 0;
        for (int i = 0; i < 12 && placed < count; i++) {
            BlockPos sample = context.origin().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            if ((sample.getX() >> 4) != (context.origin().getX() >> 4)
                    || (sample.getZ() >> 4) != (context.origin().getZ() >> 4)) continue;
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sample);
            if (level.isOutsideBuildHeight(pos) || !state.canSurvive(level, pos)) continue;
            var previous = level.getBlockState(pos);
            if (!previous.isAir() && !previous.is(Blocks.SHORT_GRASS) && !(nest && previous.is(Blocks.SNOW))) continue;
            boolean covered = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY();
            if (covered != needsShade || (nest && !onLedge(level, pos))) continue;
            if (!level.setBlock(pos, state, 2)) continue;
            if (nest) {
                SerpentBird bird = new SerpentBird(ModEntities.SERPENT_BIRD.get(), level.getLevel());
                bird.bindToNest(pos);
                bird.moveTo(pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, random.nextFloat() * 360, 0);
                level.addFreshEntity(bird);
            }
            placed++;
        }
        return placed > 0;
    }

    private static boolean onLedge(WorldGenLevel level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var edge = pos.relative(direction, 4);
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, edge.getX(), edge.getZ()) <= pos.getY() - 2) {
                return true;
            }
        }
        return false;
    }
}
