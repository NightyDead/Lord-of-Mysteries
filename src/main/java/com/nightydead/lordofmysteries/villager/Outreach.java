package com.nightydead.lordofmysteries.villager;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.Comparator;

/** 凡人探索一段时间后，优先指向附近已有的采购点。只在缺少服务时安排原版流浪商人。 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class Outreach {
    static final String TAG = LordofMysteries.MODID + ":outreach";
    private static final String NEXT_VISIT = "next_visit";
    private static final int MINUTE = 1200;
    private static final int RADIUS = 128;

    private Outreach() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && player.tickCount >= 3 * MINUTE && (player.tickCount + player.getId()) % 600 == 0) {
            check(player);
        }
    }

    public static void check(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || !player.isAlive() || player.isSpectator() || player.isCreative()
                || player.getData(ModAttachments.PLAYER_DATA).getCurrentSequence() < 10) return;
        var ledger = ApothecaryTrades.ledger(player);
        long now = level.getGameTime();
        if (ledger.getLong(NEXT_VISIT) > now) return;
        BlockPos origin = player.blockPosition();
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ())
                > origin.getY() + 2) return;

        var nearby = level.getEntitiesOfClass(AbstractVillager.class, player.getBoundingBox().inflate(RADIUS, 32, RADIUS),
                ApothecaryTrades::isSupplier).stream().min(Comparator.comparingDouble(player::distanceToSqr));
        if (nearby.isPresent()) {
            AbstractVillager trader = nearby.get();
            pointTo(player, trader);
            ledger.putLong(NEXT_VISIT, now + 5 * MINUTE);
            return;
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.getGameRules().getBoolean(GameRules.RULE_DO_TRADER_SPAWNING)) return;
        BlockPos pos = findGround(level, origin);
        if (pos == null) return;
        WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
        if (trader == null) return;
        trader.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot() + 180, 0);
        EventHooks.finalizeMobSpawn(trader, level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        trader.addTag(TAG);
        // 订单需要一个游戏日，留出取货时间。
        trader.setDespawnDelay(25 * MINUTE);
        trader.setWanderTarget(pos);
        trader.restrictTo(pos, 6);
        if (level.addFreshEntity(trader)) {
            ledger.putLong(NEXT_VISIT, now + 24_000);
            pointTo(player, trader);
        }
    }

    private static void pointTo(ServerPlayer player, AbstractVillager trader) {
        String key = trader instanceof WanderingTrader ? "wandering" : "nearby";
        player.displayClientMessage(Component.translatable("merchant.lordofmysteries.supply." + key,
                trader.getDisplayName(), trader.getBlockX(), trader.getBlockY(), trader.getBlockZ()), false);
    }

    @Nullable
    private static BlockPos findGround(ServerLevel level, BlockPos origin) {
        for (BlockPos column : BlockPos.spiralAround(origin, 16, Direction.EAST, Direction.SOUTH)) {
            int x = column.getX(), z = column.getZ();
            int dx = x - origin.getX(), dz = z - origin.getZ();
            if (dx * dx + dz * dz < 9 || dx * dx + dz * dz > 256) continue;
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) continue;
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
            if (Math.abs(y - origin.getY()) > 4 || y + 1 >= level.getMaxBuildHeight()) continue;
            BlockPos pos = new BlockPos(x, y, z);
            var below = chunk.getBlockState(pos.below());
            if (!level.getWorldBorder().isWithinBounds(pos) || !below.getFluidState().isEmpty()
                    || below.is(BlockTags.LEAVES) || below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.CACTUS)
                    || below.is(Blocks.CAMPFIRE) || below.is(Blocks.SOUL_CAMPFIRE)
                    || !below.isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            var feet = chunk.getBlockState(pos);
            if (!(feet.isAir() || feet.is(Blocks.SNOW) || feet.is(Blocks.SHORT_GRASS))
                    || !chunk.getBlockState(pos.above()).isAir()) continue;
            AABB space = EntityType.WANDERING_TRADER.getSpawnAABB(x + 0.5, y, z + 0.5);
            if (level.noCollision(space) && level.getEntities(null, space).isEmpty()) return pos;
        }
        return null;
    }
}
