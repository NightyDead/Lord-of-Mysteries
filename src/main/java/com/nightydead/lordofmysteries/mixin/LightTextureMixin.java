package com.nightydead.lordofmysteries.mixin;

import com.nightydead.lordofmysteries.client.AssassinVision;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.FastColor.ABGR32;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 在写入光照贴图前提亮暗色，保留原版及维度已经计算好的色调。 */
@Mixin(LightTexture.class)
abstract class LightTextureMixin {
    @Unique
    private float lordofmysteries$brighten;

    @Inject(method = "updateLightTexture", at = @At("HEAD"))
    private void lordofmysteries$checkVision(float partialTicks, CallbackInfo ci) {
        lordofmysteries$brighten = AssassinVision.nightVisionPower();
    }

    @ModifyArg(method = "updateLightTexture", index = 2,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"))
    private int lordofmysteries$brightenShadows(int color) {
        if (lordofmysteries$brighten <= 0) return color;
        int r = ABGR32.red(color), g = ABGR32.green(color), b = ABGR32.blue(color);
        int peak = Math.max(r, Math.max(g, b));
        if (peak >= 128) return color;
        // 最暗处提高 30%，随亮度平滑减弱，避免暗部与正常光照之间出现断层。
        float scale = 1.0F + 0.3F * lordofmysteries$brighten * Math.min(1.0F, (128 - peak) / 64.0F);
        return ABGR32.color(ABGR32.alpha(color), Math.round(b * scale), Math.round(g * scale), Math.round(r * scale));
    }
}
