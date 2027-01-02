package com.glow.mixin;

import com.glow.Config;
import com.glow.Emotes;
import com.glow.GlowClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.21 and 1.21.1: the outer skin layers have to be moved with the limbs. */
@Mixin(PlayerEntityModel.class)
public class EmoteMixin {
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void glow$emote(LivingEntity entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
        if (GlowClient.emoteTicks <= 0 || entity != MinecraftClient.getInstance().player) return;
        PlayerEntityModel<?> m = (PlayerEntityModel<?>) (Object) this;
        Emotes.apply(m, Config.emote, GlowClient.emoteTicks);
        m.hat.copyTransform(m.head);
        m.jacket.copyTransform(m.body);
        m.rightSleeve.copyTransform(m.rightArm);
        m.leftSleeve.copyTransform(m.leftArm);
        m.rightPants.copyTransform(m.rightLeg);
        m.leftPants.copyTransform(m.leftLeg);
    }
}
