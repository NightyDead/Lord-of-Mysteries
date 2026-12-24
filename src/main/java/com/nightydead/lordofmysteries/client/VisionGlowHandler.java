package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.network.SyncDangerPacket;
import com.nightydead.lordofmysteries.pathway.impl.fool.FoolPathway;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Locale;

/**
 * 客户端灵视描边处理器
 * 当玩家开启灵视且生物处于周围一定范围内时，为其添加发光描边，
 * 实现“看到灵魂轮廓”的视觉效果。
 */
@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public final class VisionGlowHandler {
    /** 灵视生效范围（方块） */
    private static final double VISION_RANGE = 32.0D;
    private static final String[] DIRECTIONS = {
            "front", "front_right", "right", "back_right", "back", "back_left", "left", "front_left"
    };
    private static SyncDangerPacket warning;
    private static int warningTicks;
    private static Component aura;
    private static int auraColor;

    public static void warn(SyncDangerPacket packet) {
        warning = packet;
        warningTicks = 12;
    }

    /** 每个客户端游戏刻取一次准星目标。轮廓可以透墙，辨识气场需要视线通畅。 */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        var player = mc.player;
        aura = null;
        if (player == null || !player.isAlive() || player.isSpectator()
                || !FoolPathway.isSeer(ClientDataCache.getPathway(), ClientDataCache.getSequence())) {
            warning = null;
            return;
        }
        if (warning != null && --warningTicks <= 0) warning = null;
        if (!ClientDataCache.isSpiritVisionActive()) return;
        var eye = player.getEyePosition();
        var end = player.pick(VISION_RANGE, 1, false).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player, eye, end,
                player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(), eye.distanceToSqr(end));
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) return;

        float health = target.getHealth() / target.getMaxHealth();
        String state = health <= 0.25F ? "critical" : health < 0.75F ? "wounded" : "stable";
        auraColor = health <= 0.25F ? 0xFFFF7D72 : health < 0.75F ? 0xFFFFD283 : 0xFF91EAC5;
        String nature = target.getType().is(EntityTypeTags.UNDEAD) ? "undead" : "living";
        aura = Component.translatable("hud.lordofmysteries.aura." + nature,
                Component.translatable("hud.lordofmysteries.aura." + state));
    }

    public static void renderSenses(GuiGraphics graphics, Player player) {
        int center = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2;
        var font = Minecraft.getInstance().font;
        if (aura != null && ClientDataCache.isSpiritVisionActive()) {
            int half = font.width(aura) / 2 + 5;
            graphics.fill(center - half, y + 13, center + half, y + 26, 0x90091B26);
            graphics.drawCenteredString(font, aura, center, y + 15, auraColor);
        }
        if (warning == null) return;
        Component message = Component.translatable("hud.lordofmysteries.danger.omen");
        if (warning.kind() != SyncDangerPacket.Kind.OMEN
                && FoolPathway.isClown(ClientDataCache.getPathway(), ClientDataCache.getSequence())) {
            int index = Math.floorMod(Math.round(Mth.wrapDegrees(warning.bearing() - player.getYRot()) / 45F), 8);
            message = Component.translatable("hud.lordofmysteries.danger." + warning.kind().name().toLowerCase(Locale.ROOT),
                    Component.translatable("hud.lordofmysteries.direction." + DIRECTIONS[index]));
        }
        int half = font.width(message) / 2 + 6;
        graphics.fill(center - half, y - 31, center + half, y - 17, 0xB02E101B);
        graphics.drawCenteredString(font, message, center, y - 28, 0xFFFFB98B);
    }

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
                && !player.isSpectator() && !entity.isSpectator()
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
        warning = null;
        aura = null;
        ClientDataCache.setSpiritVisionActive(false);
    }
}
