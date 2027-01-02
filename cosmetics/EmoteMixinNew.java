package com.glow.mixin;

import com.glow.Config;
import com.glow.Emotes;
import com.glow.GlowClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.21.2 and newer. */
@Mixin(PlayerEntityModel.class)
public class EmoteMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void glow$emote(PlayerEntityRenderState state, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (GlowClient.emoteTicks <= 0 || mc.player == null || state.id != mc.player.getId()) return;
        Emotes.apply((PlayerEntityModel) (Object) this, Config.emote, GlowClient.emoteTicks);
    }
}
