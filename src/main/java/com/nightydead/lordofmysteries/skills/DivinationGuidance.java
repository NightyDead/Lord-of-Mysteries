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

@EventBusSubscriber(modid = LordofMysteries.MODID)
public final class DivinationGuidance {

    private static final DustParticleOptions GOLD_PARTICLE =
            new DustParticleOptions(new Vector3f(1.0f, 0.84f, 0.2f), 1.4f);
    private static final double TRAIL_SPACING = 0.3;
    private static final double MAX_TRAIL_LENGTH = 24;
    private static final int WAVE_INTERVAL_TICKS = 5;
    private static final int DURATION_TICKS = 40;
    private static final Map<ServerPlayer, Guide> activeGuides = new WeakHashMap<>();

    private DivinationGuidance() {}

    public static void show(ServerPlayer player, BlockPos target, Component message) {
        Guide guide = new Guide(player.serverLevel(), player.getEyePosition(), Vec3.atCenterOf(target),
                message, player.tickCount);
        activeGuides.put(player, guide);
        player.displayClientMessage(message, true);
        spawnWave(player, guide);
    }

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

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            activeGuides.remove(player);
        }
    }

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

    private record Guide(ServerLevel level, Vec3 start, Vec3 end, Component message, int startTick) {}
}
