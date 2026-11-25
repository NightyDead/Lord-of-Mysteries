package com.nightydead.lordofmysteries.mixin;

import com.nightydead.lordofmysteries.pathway.impl.fool.Seq9Seer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin {
    @Shadow
    abstract void setDetailsFrom(MobEffectInstance effect);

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
