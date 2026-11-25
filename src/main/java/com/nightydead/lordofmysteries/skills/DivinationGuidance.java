package com.nightydead.lordofmysteries.skills;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 占卜指引特效管理器
 * 玩家使用定位类占卜（生物群系/结构）命中后，从视线起点向目标方向发射
 * 周期性金色粒子轨迹波，并在目标点附近生成粒子环提示。效果持续一段时间后自动结束。
 */
@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class DivinationGuidance {

    /** 指引轨迹使用的金色尘埃粒子 */
    private static final DustParticleOptions GOLD_PARTICLE =
            new DustParticleOptions(new Vector3f(1.0f, 0.84f, 0.2f), 1.4f);
    /** 轨迹相邻粒子点间距（方块） */
    private static final double TRAIL_SPACING = 0.3;
    /** 轨迹最大绘制长度（方块）：目标距离超过该值时只绘制朝向目标的前 24 格 */
    private static final double MAX_TRAIL_LENGTH = 24;
    /** 粒子波发射间隔（tick） */
    private static final int WAVE_INTERVAL_TICKS = 5;
    /** 指引特效总持续时长（tick） */
    private static final int DURATION_TICKS = 40;
    /** 各玩家当前激活的指引（弱引用键，玩家卸载后自动回收） */
    private static final Map<ServerPlayer, Guide> activeGuides = new WeakHashMap<>();

    private DivinationGuidance() {}

    /**
     * 开始一段占卜指引
     * 记录起点/终点并立即向玩家发送提示消息与首波粒子。
     *
     * @param player  使用占卜的玩家
     * @param target  指引目标位置
     * @param message 显示在快捷栏上方的提示文本
     */
    public static void show(ServerPlayer player, BlockPos target, Component message) {
        Guide guide = new Guide(player.serverLevel(), player.getEyePosition(), Vec3.atCenterOf(target),
                message, player.tickCount);
        activeGuides.put(player, guide);
        player.displayClientMessage(message, true);
        spawnWave(player, guide);
    }

    /**
     * 玩家每刻结束后处理指引特效的生命周期
     * 玩家死亡或跨维度时取消指引；到时后移除并再次发送提示，
     * 否则按间隔发射新的粒子波。
     *
     * @param event 玩家 tick 事件
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || activeGuides.isEmpty()) {
            return;
        }
        Guide guide = activeGuides.get(player);
        if (guide == null) {
            return;
        }
        if (!player.isAlive() || guide.level() != player.serverLevel()) {
            activeGuides.remove(player);
            return;
        }
        int elapsed = player.tickCount - guide.startTick();
        if (elapsed >= DURATION_TICKS) {
            activeGuides.remove(player);
            player.displayClientMessage(guide.message(), true);
        } else if (elapsed > 0 && elapsed % WAVE_INTERVAL_TICKS == 0) {
            spawnWave(player, guide);
        }
    }

    /**
     * 玩家退出服务器时清理其指引数据，防止残留
     *
     * @param event 玩家登出事件
     */
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            activeGuides.remove(player);
        }
    }

    /**
     * 向玩家发射一波指引粒子
     * 沿起点到目标的方向每 {@link #TRAIL_SPACING} 格取样绘制金色轨迹；
     * 若目标距离不超过 {@link #MAX_TRAIL_LENGTH} 格，再在目标点周围生成金色粒子环强调终点。
     *
     * @param player 接收粒子的玩家
     * @param guide  当前指引数据
     */
    private static void spawnWave(ServerPlayer player, Guide guide) {
        ServerLevel level = guide.level();
        Vec3 start = guide.start();
        Vec3 end = guide.end();
        Vec3 displacement = end.subtract(start);
        double totalDistance = displacement.length();
        Vec3 direction = displacement.normalize();
        double trailLength = Math.min(totalDistance, MAX_TRAIL_LENGTH);

        // 近处的短轨迹足以指示方向，远处目标仍在提示中显示实际距离。
        for (double distance = TRAIL_SPACING; distance < trailLength; distance += TRAIL_SPACING) {
            level.sendParticles(player, GOLD_PARTICLE, false,
                    start.x + direction.x * distance, start.y + direction.y * distance,
                    start.z + direction.z * distance, 1, 0.02, 0.02, 0.02, 0.01);
        }
        if (totalDistance <= MAX_TRAIL_LENGTH) {
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6;
                double x = end.x + Math.cos(angle) * 0.4;
                double z = end.z + Math.sin(angle) * 0.4;
                for (int ring = 0; ring < 3; ring++) {
                    level.sendParticles(player, GOLD_PARTICLE, false, x, end.y + 0.3 + ring * 0.5,
                            z, 1, 0, 0, 0, 0.02);
                }
            }
        }
    }

    /**
     * 单次指引的数据载体
     *
     * @param level     指引生效的维度
     * @param start     起点（玩家视线位置）
     * @param end       目标点位置
     * @param message   指引提示文本
     * @param startTick 开始时的玩家 tick 计数，用于计算剩余持续时间
     */
    private record Guide(ServerLevel level, Vec3 start, Vec3 end, Component message, int startTick) {}
}
