package com.nightydead.lordofmysteries.villager;

import com.nightydead.lordofmysteries.block.AlchemyCauldronBlock;
import com.nightydead.lordofmysteries.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** 商人只在脚边的空地出借公用锅，原有锅和私人锅均不替换。 */
final class PublicCauldron {
    private static final String TEXT = "message.lordofmysteries.cauldron.";

    private PublicCauldron() {}

    static void borrow(ServerPlayer player, BlockPos origin) {
        ServerLevel level = player.serverLevel();
        var pot = ModBlocks.ALCHEMY_CAULDRON.get();
        for (BlockPos pos : BlockPos.withinManhattan(origin, 5, 2, 5)) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(pot) && state.getValue(AlchemyCauldronBlock.BORROWED)) {
                show(player, pos, "nearby");
                return;
            }
        }

        if (player.mayBuild()) {
            var borrowed = pot.defaultBlockState().setValue(AlchemyCauldronBlock.BORROWED, true);
            for (BlockPos candidate : BlockPos.withinManhattan(origin, 2, 1, 2)) {
                BlockPos pos = candidate.immutable();
                if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                        || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)
                        || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())
                        || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                        || !level.getEntities(null, new AABB(pos)).isEmpty()) continue;
                var snapshot = BlockSnapshot.create(level.dimension(), level, pos);
                if (!level.setBlockAndUpdate(pos, borrowed)) continue;
                if (EventHooks.onBlockPlace(player, snapshot, Direction.UP)) {
                    snapshot.restore();
                    break;
                }
                show(player, pos, "borrowed");
                return;
            }
        }
        player.displayClientMessage(Component.translatable(TEXT + "no_space"), true);
    }

    private static void show(ServerPlayer player, BlockPos pos, String message) {
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.25,
                pos.getZ() + 0.5, 18, 0.2, 0.35, 0.2, 0.01);
        player.displayClientMessage(Component.translatable(TEXT + message), true);
    }
}
