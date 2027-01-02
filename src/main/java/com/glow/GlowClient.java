package com.glow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.lwjgl.glfw.GLFW;

public class GlowClient implements ClientModInitializer {
    private static KeyBinding menuKey, zoomKey, emoteKey;
    /** Ticks left of the running emote. */
    public static int emoteTicks;
    private static Perspective before;

    /** Starts the chosen emote and turns the camera around to show it. */
    public static void playEmote(MinecraftClient mc) {
        emoteTicks = 80;
        if (before == null) before = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
    }
    private boolean sprinting, sneaking, brightened;

    public static boolean zooming() {
        return Config.on("Zoom") && zoomKey != null && zoomKey.isPressed();
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = key("Open menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        zoomKey = key("Zoom", GLFW.GLFW_KEY_C);
        emoteKey = key("Emotes and cosmetics", GLFW.GLFW_KEY_B);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> Hud.render(ctx));
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, "Glow Client"));
    }

    private void cosmetics(MinecraftClient mc) {
        while (emoteKey.wasPressed()) mc.setScreen(new CosmeticsScreen());
        boolean walking = mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
                || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed() || mc.options.jumpKey.isPressed();
        if (emoteTicks > 0) emoteTicks = walking ? 0 : emoteTicks - 1;
        if (emoteTicks == 0 && before != null) {
            mc.options.setPerspective(before);
            before = null;
        }

        // particles are hidden in first person so they don't block the view
        ParticleEffect effect = particle(Config.particle);
        if (effect == null || mc.isPaused() || mc.options.getPerspective().isFirstPerson() || mc.player.age % 3 != 0) return;
        double angle = mc.player.age * 0.35;
        mc.particleManager.addParticle(effect, mc.player.getX() + Math.cos(angle) * 0.7,
                mc.player.getY() + 0.2 + (mc.player.age % 30) / 20.0, mc.player.getZ() + Math.sin(angle) * 0.7, 0, 0.02, 0);
    }

    private static ParticleEffect particle(String id) {
        return switch (id) {
            case "purple_flames" -> ParticleTypes.WITCH;
            case "galaxy" -> ParticleTypes.PORTAL;
            case "heart" -> ParticleTypes.HEART;
            case "snow" -> ParticleTypes.SNOWFLAKE;
            case "end" -> ParticleTypes.REVERSE_PORTAL;
            case "fireworks" -> ParticleTypes.FIREWORK;
            case "magic" -> ParticleTypes.END_ROD;
            case "cloud" -> ParticleTypes.CLOUD;
            default -> null;
        };
    }

    private void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        if (mc.currentScreen != null && mc.currentScreen.getClass() == net.minecraft.client.gui.screen.TitleScreen.class) {
            mc.setScreen(new GlowTitleScreen());
        }
        if (mc.player == null) return;
        cosmetics(mc);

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
