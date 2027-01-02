package com.glow.mixin;

import com.glow.Config;
import com.glow.GlowClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class GameRendererMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void glow$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (GlowClient.zooming()) cir.setReturnValue(cir.getReturnValue() / Config.zoom);
    }
}
