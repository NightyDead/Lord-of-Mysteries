package com.nightydead.lordofmysteries.mixin;

import com.nightydead.lordofmysteries.client.VisionGlowHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void lordofmysteries$addSpiritVisionOutline(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && VisionGlowHandler.shouldOutline(entity)) {
            result.setReturnValue(true);
        }
    }
}
