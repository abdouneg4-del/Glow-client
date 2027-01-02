package com.glow;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class GlowClient implements ClientModInitializer {
    private static KeyMapping menuKey, zoomKey;
    private boolean sprinting, sneaking, brightened;

    public static boolean zooming() {
        return Config.on("Zoom") && zoomKey != null && zoomKey.isDown();
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("glowclient", "main"));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Open menu", InputConstants.KEY_RSHIFT, category));
        zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Zoom", InputConstants.KEY_C, category));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("glowclient", "hud"), (HUD_ARGS) -> Hud.render(ctx));
    }

    private void tick(Minecraft mc) {
        while (menuKey.consumeClick()) Compat.setScreen(new MenuScreen());
        if (Compat.screen() != null && Compat.screen().getClass() == TitleScreen.class) Compat.setScreen(new GlowTitleScreen());
        if (mc.player == null) return;

        if (Config.on("Toggle Sprint")) {
            mc.options.keySprint.setDown(true);
            sprinting = true;
        } else if (sprinting) {
            mc.options.keySprint.setDown(false);
            sprinting = false;
        }

        if (Config.on("Toggle Sneak") && Compat.screen() == null) {
            mc.options.keyShift.setDown(true);
            sneaking = true;
        } else if (sneaking) {
            mc.options.keyShift.setDown(false);
            sneaking = false;
        }

        if (Config.on("Fullbright")) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                brightened = true;
            }
        } else if (brightened) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            brightened = false;
        }
    }
}
