package com.nightydead.lordofmysteries.mixin;

import com.nightydead.lordofmysteries.pathway.impl.fool.Seq9Seer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 药水效果实例 Mixin
 * 用于处理占卜家（愚者途径序列 9）被动夜视与外部夜视效果的替换规则。
 */
@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin {
    /**
     * 影子方法：将另一效果实例的细节（持续时间、倍率等）复制到当前实例
     *
     * @param effect 来源效果实例
     */
    @Shadow
    abstract void setDetailsFrom(MobEffectInstance effect);

    /**
     * 在效果合并（update）执行前拦截
     * 当外来夜视效果覆盖占卜家的被动夜视时，直接用外来效果覆盖当前实例，
     * 从而允许药水、草药和指令给予的夜视替换被动夜视（即使持续时间更短）。
     *
     * @param incoming 试图合并进来的新效果实例
     * @param result   原方法返回值回调，设为 true 表示合并已处理完毕
     */
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void replaceSeerNightVision(MobEffectInstance incoming, CallbackInfoReturnable<Boolean> result) {
        // 药水、草药和指令的夜视可替换被动夜视，即使持续时间更短。
        if (incoming.is(MobEffects.NIGHT_VISION)
                && !Seq9Seer.isSeerNightVision(incoming)
                && Seq9Seer.isSeerNightVision((MobEffectInstance) (Object) this)) {
            setDetailsFrom(incoming);
            result.setReturnValue(true);
        }
    }
}
