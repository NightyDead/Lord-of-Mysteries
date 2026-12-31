package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.block.ForageBlock;
import com.nightydead.lordofmysteries.block.ModBlocks;
import com.nightydead.lordofmysteries.pathway.impl.demoness.DemonessPathway;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** 刺客的鹰眼与暗视只改变本机画面，不改写视野设置或药水效果。 */
@EventBusSubscriber(modid = LordofMysteries.MODID, value = Dist.CLIENT)
public final class AssassinVision {
    private static int focusedAlertId = -1;

    /** 服务端确认敌意，客户端复核准星，移开视线时无需等待下次同步。 */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        focusedAlertId = -1;
        int alertedId = ClientDataCache.getAssassinState().alertedEntityId();
        if (alertedId < 0 || !hasAssassinView(mc)) return;
        var target = DemonessPathway.getFocusedMob(mc.player, power());
        if (target != null && target.getId() == alertedId) focusedAlertId = alertedId;
    }

    public static boolean isTargetAlerted() {
        return focusedAlertId >= 0 && focusedAlertId == ClientDataCache.getAssassinState().alertedEntityId();
    }

    static boolean hasAssassinView() {
        return hasAssassinView(Minecraft.getInstance());
    }

    private static boolean hasAssassinView(Minecraft mc) {
        return ClientDataCache.isAssassin() && mc.player != null && mc.getCameraEntity() == mc.player
                && mc.player.isAlive() && !mc.player.isSpectator();
    }

    private static float power() {
        return ClientDataCache.getAbilities().power("demoness", 9);
    }

    public static float nightVisionPower() {
        Minecraft mc = Minecraft.getInstance();
        return hasAssassinView(mc) && !ClientDataCache.isSpiritVisionActive()
                && !mc.player.hasEffect(MobEffects.NIGHT_VISION) && !mc.player.hasEffect(MobEffects.CONDUIT_POWER)
                && !mc.player.hasEffect(MobEffects.BLINDNESS) && !mc.player.hasEffect(MobEffects.DARKNESS)
                ? power() : 0;
    }

    private static boolean canFocus(Minecraft mc) {
        if (!hasAssassinView(mc) || mc.screen != null) return false;
        // 拾羽、调制和取回祭品都需要空手潜行，使用键和视野缩放一起让出。
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var state = mc.level.getBlockState(hit.getBlockPos());
            if (state.getBlock() instanceof ForageBlock || state.is(ModBlocks.ALCHEMY_CAULDRON.get())
                    || state.is(ModBlocks.RITUAL_ALTAR.get())) return false;
        }
        var player = mc.player;
        return player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()
                && player.isShiftKeyDown() && player.onGround() && !player.input.jumping
                && player.input.leftImpulse == 0 && player.input.forwardImpulse == 0
                && player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4;
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && canFocus(Minecraft.getInstance())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.usedConfiguredFov() || !mc.options.keyUse.isDown() || !canFocus(mc)) return;
        // 只缩放鹰眼的额外倍率，保留玩家自己的基础视野。
        double halfAngle = Math.toRadians(event.getFOV()) / 2;
        event.setFOV(2 * Math.toDegrees(Math.atan(Math.tan(halfAngle) / (1 + 0.5 * power()))));
    }
}
