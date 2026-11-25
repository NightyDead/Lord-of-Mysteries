package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public final class VisionGlowHandler {
    private static final double VISION_RANGE = 32.0D;

    public static boolean shouldOutline(Entity entity) {
        if (!ClientDataCache.isSpiritVisionActive()) {
            return false;
        }

        var player = Minecraft.getInstance().player;
        return player != null && player.isAlive()
                && entity != player && entity instanceof LivingEntity && entity.isAlive()
                && player.getBoundingBox().inflate(VISION_RANGE).intersects(entity.getBoundingBox());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDataCache.setSpiritVisionActive(false);
    }
}
