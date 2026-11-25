package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * 客户端灵视描边处理器
 * 当玩家开启灵视且生物处于周围一定范围内时，为其添加发光描边，
 * 实现“看到灵魂轮廓”的视觉效果。
 */
@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public final class VisionGlowHandler {
    /** 灵视生效范围（方块） */
    private static final double VISION_RANGE = 32.0D;

    /**
     * 判断指定实体是否应渲染灵视描边
     * 需同时满足：灵视已开启、玩家存活、实体非自身、为存活的生物、且位于灵视范围内。
     *
     * @param entity 待检查的实体
     * @return 是否需要描边
     */
    public static boolean shouldOutline(Entity entity) {
        if (!ClientDataCache.isSpiritVisionActive()) {
            return false;
        }

        var player = Minecraft.getInstance().player;
        return player != null && player.isAlive()
                && entity != player && entity instanceof LivingEntity && entity.isAlive()
                && player.getBoundingBox().inflate(VISION_RANGE).intersects(entity.getBoundingBox());
    }

    /**
     * 玩家退出世界时关闭灵视，避免状态残留到下一个存档
     *
     * @param event 客户端断线事件
     */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDataCache.setSpiritVisionActive(false);
    }
}
