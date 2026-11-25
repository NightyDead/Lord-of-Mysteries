package com.nightydead.lordofmysteries.mixin;

import com.nightydead.lordofmysteries.client.VisionGlowHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 客户端主类 Mixin
 * 用于在实体发光描边判定中插入灵视（Spirit Vision）逻辑，
 * 使开启灵视的玩家能看到范围内生物的灵魂轮廓。
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    /**
     * 在实体是否发光描边的返回值处拦截
     * 若原版判定为不发光，但该实体处在灵视范围内，则强制返回 true 以渲染描边。
     *
     * @param entity 待判定的实体
     * @param result 原方法的返回值回调，可修改最终结果
     */
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void lordofmysteries$addSpiritVisionOutline(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && VisionGlowHandler.shouldOutline(entity)) {
            result.setReturnValue(true);
        }
    }
}
