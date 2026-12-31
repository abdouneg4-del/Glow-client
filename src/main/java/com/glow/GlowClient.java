package com.glow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class GlowClient implements ClientModInitializer {
    private static KeyBinding menuKey, zoomKey;
    private boolean sprinting, brightened;

    public static boolean zooming() {
        return Config.on("Zoom") && zoomKey != null && zoomKey.isPressed();
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = key("Open menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        zoomKey = key("Zoom", GLFW.GLFW_KEY_C);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> hud(ctx));
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, "Glow Client"));
    }

    private void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        if (mc.player == null) return;

        if (Config.on("Toggle Sprint")) {
            mc.options.sprintKey.setPressed(true);
            sprinting = true;
        } else if (sprinting) {
            mc.options.sprintKey.setPressed(false);
            sprinting = false;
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

    private void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int y = 4;
        if (Config.on("FPS")) {
            ctx.drawTextWithShadow(mc.textRenderer, "FPS: " + mc.getCurrentFps(), 4, y, 0xFFFFD54A);
            y += 11;
        }
        if (Config.on("Coordinates")) {
            String pos = String.format("XYZ: %d %d %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
            ctx.drawTextWithShadow(mc.textRenderer, pos, 4, y, 0xFFFFFFFF);
            y += 11;
        }
        if (Config.on("Keystrokes")) {
            y += 4;
            box(ctx, mc, "W", 26, y, 20, mc.options.forwardKey);
            box(ctx, mc, "A", 4, y + 22, 20, mc.options.leftKey);
            box(ctx, mc, "S", 26, y + 22, 20, mc.options.backKey);
            box(ctx, mc, "D", 48, y + 22, 20, mc.options.rightKey);
            box(ctx, mc, "LMB", 4, y + 44, 31, mc.options.attackKey);
            box(ctx, mc, "RMB", 37, y + 44, 31, mc.options.useKey);
        }
    }

    private static void box(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int w, KeyBinding k) {
        boolean down = k.isPressed();
        ctx.fill(x, y, x + w, y + 20, down ? 0xC0FFD54A : 0x80000000);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, s, x + w / 2, y + 6, 0xFFFFFFFF);
    }
}
