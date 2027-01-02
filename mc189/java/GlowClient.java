package com.glow;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.input.Keyboard;

public class GlowClient implements ClientModInitializer {
    private static boolean menuWas, zoomed, sprinting, sneaking, bright;
    private static float oldFov, oldGamma;

    @Override
    public void onInitializeClient() {
        Config.load();
    }

    public static void tick(MinecraftClient mc) {
        if (mc.currentScreen != null && mc.currentScreen.getClass() == TitleScreen.class) mc.setScreen(new GlowTitleScreen());

        boolean menu = Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        if (menu && !menuWas && mc.currentScreen == null && mc.player != null) mc.setScreen(new MenuScreen());
        menuWas = menu;

        boolean zoom = Config.on("Zoom") && mc.currentScreen == null && Keyboard.isKeyDown(Keyboard.KEY_C);
        if (zoom && !zoomed) {
            oldFov = mc.options.fov;
            mc.options.fov = oldFov / Config.zoom;
            zoomed = true;
        } else if (!zoom && zoomed) {
            mc.options.fov = oldFov;
            zoomed = false;
        }

        if (Config.on("Fullbright") && !bright) {
            oldGamma = Math.min(mc.options.gamma, 1.0F);
            mc.options.gamma = 100.0F;
            bright = true;
        } else if (!Config.on("Fullbright") && bright) {
            mc.options.gamma = oldGamma;
            bright = false;
        }

        if (mc.player == null) return;
        sprinting = hold(mc.options.sprintKey, Config.on("Toggle Sprint") && mc.currentScreen == null, sprinting);
        sneaking = hold(mc.options.sneakKey, Config.on("Toggle Sneak") && mc.currentScreen == null, sneaking);
    }

    private static boolean hold(KeyBinding key, boolean wanted, boolean held) {
        if (wanted) KeyBinding.setKeyPressed(key.getCode(), true);
        else if (held) KeyBinding.setKeyPressed(key.getCode(), false);
        return wanted;
    }
}
