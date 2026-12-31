package com.glow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class GlowClient implements ClientModInitializer {
    private static KeyBinding menuKey, zoomKey;
    private boolean sprinting, sneaking, brightened;

    public static boolean zooming() {
        return Config.on("Zoom") && zoomKey != null && zoomKey.isPressed();
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = key("Open menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        zoomKey = key("Zoom", GLFW.GLFW_KEY_C);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> Hud.render(ctx));
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, "Glow Client"));
    }

    private void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        if (mc.currentScreen != null && mc.currentScreen.getClass() == net.minecraft.client.gui.screen.TitleScreen.class) {
            mc.setScreen(new GlowTitleScreen());
        }
        if (mc.player == null) return;

        if (Config.on("Toggle Sprint")) {
            mc.options.sprintKey.setPressed(true);
            sprinting = true;
        } else if (sprinting) {
            mc.options.sprintKey.setPressed(false);
            sprinting = false;
        }

        if (Config.on("Toggle Sneak") && mc.currentScreen == null) {
            mc.options.sneakKey.setPressed(true);
            sneaking = true;
        } else if (sneaking) {
            mc.options.sneakKey.setPressed(false);
            sneaking = false;
        }

        if (Config.on("Fullbright")) {
            if (!mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
                brightened = true;
            }
        } else if (brightened) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            brightened = false;
        }
    }
}
