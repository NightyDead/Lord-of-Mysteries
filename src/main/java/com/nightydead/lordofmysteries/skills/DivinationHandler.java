package com.nightydead.lordofmysteries.skills;

import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.MysticalCost;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.network.SyncDigestionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.*;

/**
 * 占卜结算、吉凶与矿物占卜
 * <p>
 * 玩家手持矿物类物品（矿石、粗矿、矿石块、锭、粒）时触发占卜，
 * 在 32 格半径内搜索对应的原矿，生成金色粒子轨迹指引方向
 */
public class DivinationHandler {
    private static final int FAILURE_SANITY_LOSS = 5;

    public static boolean tryPay(ServerPlayer player, PlayerData data, MysticalCost cost) {
        if (data.getSpirituality() < cost.spirituality()) {
            player.displayClientMessage(Component.translatable(
                    "message.lordofmysteries.divination.no_spirituality", cost.spirituality()), true);
            return false;
        }
        cost.applyAndSync(player, data);
        return true;
    }

    public static void penalizeFailedSearch(ServerPlayer player, PlayerData data) {
        MysticalCost.of(player, 0, FAILURE_SANITY_LOSS).applyAndSync(player, data);
    }

    public static void rewardSuccess(ServerPlayer player, PlayerData data) {
        data.addDigestion(PlayerData.getDigestionGain(data.getCurrentSequence()));
        PacketDistributor.sendToPlayer(player,
                new SyncDigestionPacket(data.getDigestion(), data.getEffectiveMaxDigestion()));
    }

    /** 灵摆仅给出前路征兆，允许隔门探查，不加载未生成的区块。 */
    public static String readOmen(Player player) {
        int range = Math.round(12 * player.getData(ModAttachments.PLAYER_DATA).getAbilities().power("fool", 9));
        var level = player.level();
        var forward = Vec3.directionFromRotation(0, player.getYRot());
        var start = player.position();
        var area = player.getBoundingBox().expandTowards(forward.scale(range)).inflate(3);
        boolean danger = false;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area, m -> m.isAlive()
                && (m instanceof Enemy || m.getTarget() == player) && !m.isAlliedTo(player))) {
            var offset = mob.position().subtract(start);
            double along = offset.dot(forward);
            if (along < 0 || along > range || offset.lengthSqr() - along * along > 9) continue;
            if (mob.getTarget() == player || along <= 4) return "peril";
            danger = true;
        }
        for (int i = 1; i <= range; i++) {
            BlockPos pos = BlockPos.containing(start.add(forward.scale(i)));
            var chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                    SectionPos.blockToSectionCoord(pos.getZ()));
            if (chunk == null) return danger ? "danger" : "unclear";
            for (int y = -1; y <= 1; y++) {
                var state = chunk.getBlockState(pos.above(y));
                if (state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE)
                        || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.TRIPWIRE)) {
                    if (i <= 4) return "peril";
                    danger = true;
                }
            }
        }
        return danger ? "danger" : "quiet";
    }

    /** 占卜搜索半径（方块） */
    public static final int SEARCH_RADIUS = 32;
    /** 粒子轨迹间距（方块） */
    private static final double TRAIL_SPACING = 0.3;
    /** 粒子颜色 — 灵性金色 */
    private static final Vector3f PARTICLE_COLOR = new Vector3f(1.0f, 0.84f, 0.2f);
    /** 粒子大小 */
    private static final float PARTICLE_SIZE = 1.4f;

    /** 矿物物品 → 目标矿石块的映射表 */
    private static final Map<Item, List<Block>> MINERAL_TO_ORES = new HashMap<>();

    static {
        // ==================== 煤炭 ====================
        List<Block> coalOres = List.of(Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE);
        MINERAL_TO_ORES.put(Items.COAL, coalOres);
        MINERAL_TO_ORES.put(Items.COAL_ORE, coalOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_COAL_ORE, coalOres);
        MINERAL_TO_ORES.put(Items.COAL_BLOCK, coalOres);

        // ==================== 铁 ====================
        List<Block> ironOres = List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);
        MINERAL_TO_ORES.put(Items.IRON_INGOT, ironOres);
        MINERAL_TO_ORES.put(Items.RAW_IRON, ironOres);
        MINERAL_TO_ORES.put(Items.IRON_ORE, ironOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_IRON_ORE, ironOres);
        MINERAL_TO_ORES.put(Items.IRON_BLOCK, ironOres);
        MINERAL_TO_ORES.put(Items.IRON_NUGGET, ironOres);

        // ==================== 铜 ====================
        List<Block> copperOres = List.of(Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE);
        MINERAL_TO_ORES.put(Items.COPPER_INGOT, copperOres);
        MINERAL_TO_ORES.put(Items.RAW_COPPER, copperOres);
        MINERAL_TO_ORES.put(Items.COPPER_ORE, copperOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_COPPER_ORE, copperOres);
        MINERAL_TO_ORES.put(Items.COPPER_BLOCK, copperOres);

        // ==================== 金 ====================
        List<Block> goldOres = List.of(Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE);
        MINERAL_TO_ORES.put(Items.GOLD_INGOT, goldOres);
        MINERAL_TO_ORES.put(Items.RAW_GOLD, goldOres);
        MINERAL_TO_ORES.put(Items.GOLD_ORE, goldOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_GOLD_ORE, goldOres);
        MINERAL_TO_ORES.put(Items.NETHER_GOLD_ORE, goldOres);
        MINERAL_TO_ORES.put(Items.GOLD_BLOCK, goldOres);
        MINERAL_TO_ORES.put(Items.GOLD_NUGGET, goldOres);

        // ==================== 红石 ====================
        List<Block> redstoneOres = List.of(Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE);
        MINERAL_TO_ORES.put(Items.REDSTONE, redstoneOres);
        MINERAL_TO_ORES.put(Items.REDSTONE_ORE, redstoneOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_REDSTONE_ORE, redstoneOres);
        MINERAL_TO_ORES.put(Items.REDSTONE_BLOCK, redstoneOres);

        // ==================== 青金石 ====================
        List<Block> lapisOres = List.of(Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE);
        MINERAL_TO_ORES.put(Items.LAPIS_LAZULI, lapisOres);
        MINERAL_TO_ORES.put(Items.LAPIS_ORE, lapisOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_LAPIS_ORE, lapisOres);
        MINERAL_TO_ORES.put(Items.LAPIS_BLOCK, lapisOres);

        // ==================== 钻石 ====================
        List<Block> diamondOres = List.of(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
        MINERAL_TO_ORES.put(Items.DIAMOND, diamondOres);
        MINERAL_TO_ORES.put(Items.DIAMOND_ORE, diamondOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_DIAMOND_ORE, diamondOres);
        MINERAL_TO_ORES.put(Items.DIAMOND_BLOCK, diamondOres);

        // ==================== 绿宝石 ====================
        List<Block> emeraldOres = List.of(Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE);
        MINERAL_TO_ORES.put(Items.EMERALD, emeraldOres);
        MINERAL_TO_ORES.put(Items.EMERALD_ORE, emeraldOres);
        MINERAL_TO_ORES.put(Items.DEEPSLATE_EMERALD_ORE, emeraldOres);
        MINERAL_TO_ORES.put(Items.EMERALD_BLOCK, emeraldOres);

        // ==================== 下界石英 ====================
        List<Block> quartzOres = List.of(Blocks.NETHER_QUARTZ_ORE);
        MINERAL_TO_ORES.put(Items.QUARTZ, quartzOres);
        MINERAL_TO_ORES.put(Items.NETHER_QUARTZ_ORE, quartzOres);
        MINERAL_TO_ORES.put(Items.QUARTZ_BLOCK, quartzOres);

        // ==================== 远古残骸（下界合金） ====================
        List<Block> netheriteOres = List.of(Blocks.ANCIENT_DEBRIS);
        MINERAL_TO_ORES.put(Items.NETHERITE_INGOT, netheriteOres);
        MINERAL_TO_ORES.put(Items.NETHERITE_SCRAP, netheriteOres);
        MINERAL_TO_ORES.put(Items.ANCIENT_DEBRIS, netheriteOres);
        MINERAL_TO_ORES.put(Items.NETHERITE_BLOCK, netheriteOres);
    }

    /**
     * 获取手持物品对应的目标矿石类型列表
     *
     * @param item 玩家手持的物品
     * @return 对应的矿石方块列表，不匹配则返回 null
     */
    public static List<Block> getOreTargets(Item item) {
        return MINERAL_TO_ORES.get(item);
    }

    /**
     * 判断物品是否为可占卜的矿物类物品（矿石、粗矿、锭、粒、矿物块等）
     * 与 getOreTargets 共用同一映射表，保证客户端触发判定与服务端识别完全一致
     *
     * @param item 待判断的物品
     * @return 是矿物类物品返回 true，否则返回 false
     */
    public static boolean isMineralItem(Item item) {
        return MINERAL_TO_ORES.containsKey(item);
    }

    /**
     * 在玩家周围搜索最近的目标矿石
     *
     * @param player   执行占卜的玩家
     * @param targets  目标矿石方块列表
     * @param radius   搜索半径
     * @return 最近的矿石坐标，未找到返回 null
     */
    public static BlockPos findNearestOre(Player player, List<Block> targets, int radius) {
        BlockPos center = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    // 球形裁剪，减少无效搜索
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;

                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    var state = player.level().getBlockState(cursor);

                    if (targets.contains(state.getBlock())) {
                        double distSq = cursor.distSqr(center);
                        if (distSq < nearestDistSq) {
                            nearestDistSq = distSq;
                            nearest = cursor.immutable();
                        }
                    }
                }
            }
        }

        return nearest;
    }

    /**
     * 生成粒子轨迹 — 从玩家眼部位置到目标矿石中心的金色粒子链
     *
     * @param level  服务端世界
     * @param player 占卜玩家
     * @param target 目标矿石坐标
     */
    public static void spawnGuidanceTrail(ServerLevel level, Player player, BlockPos target) {
        spawnGuidanceTrail(level, player.getEyePosition(), target);
    }

    /**
     * 生成粒子轨迹 — 使用固定起点，用于延时波次避免玩家移动导致轨迹偏移
     *
     * @param level  服务端世界
     * @param start  固定的轨迹起点
     * @param target 目标坐标
     */
    public static void spawnGuidanceTrail(ServerLevel level, Vec3 start, BlockPos target) {
        Vec3 end = Vec3.atCenterOf(target);
        Vec3 dir = end.subtract(start);
        double totalDist = dir.length();
        Vec3 step = dir.normalize().scale(TRAIL_SPACING);

        var particle = new DustParticleOptions(PARTICLE_COLOR, PARTICLE_SIZE);

        // 沿路径均匀生成粒子
        for (double d = 0.3; d < totalDist; d += TRAIL_SPACING) {
            Vec3 pos = start.add(dir.normalize().scale(d));
            level.sendParticles(particle,
                    pos.x, pos.y, pos.z,
                    1, 0.02, 0.02, 0.02, 0.01);
        }

        // 目标矿石处额外生成多圈标记粒子（双层环 + 顶部标记）
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI * 2 / 12;
            double ox = Math.cos(angle) * 0.4;
            double oz = Math.sin(angle) * 0.4;
            level.sendParticles(particle,
                    end.x + ox, end.y + 0.3, end.z + oz,
                    1, 0, 0, 0, 0.02);
            level.sendParticles(particle,
                    end.x + ox, end.y + 0.8, end.z + oz,
                    1, 0, 0, 0, 0.02);
            level.sendParticles(particle,
                    end.x + ox, end.y + 1.3, end.z + oz,
                    1, 0, 0, 0, 0.02);
        }
    }
}
