package com.glow;

import java.util.ArrayDeque;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;

public final class Hud {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftWas, rightWas;

    public static boolean mouse(int button) {
        return Mouse.isButtonDown(button);
    }

    public static int[] size(String name) {
        if (name.equals("Keystrokes")) return new int[] {64, 66};
        if (name.equals("Armor Status")) return new int[] {60, 68};
        if (name.equals("Potion Effects") || name.equals("Waypoints")) return new int[] {110, 30};
        if (name.equals("Coordinates")) return new int[] {100, 10};
        return new int[] {60, 10};
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
        countClicks(mc);
        for (Map.Entry<String, int[]> e : Config.POS.entrySet()) {
            if (Config.on(e.getKey())) draw(ctx, mc, e.getKey(), e.getValue()[0], e.getValue()[1]);
        }
        if (Config.on("Crosshair") && mc.currentScreen == null) {
            int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
            ctx.rect(cx - 5, cy, cx - 1, cy + 1, Config.accent());
            ctx.rect(cx + 2, cy, cx + 6, cy + 1, Config.accent());
            ctx.rect(cx, cy - 5, cx + 1, cy - 1, Config.accent());
            ctx.rect(cx, cy + 2, cx + 1, cy + 6, Config.accent());
        }
    }

    private static void countClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.currentScreen == null && mouse(0), r = mc.currentScreen == null && mouse(1);
        if (l && !leftWas) LEFT.add(now);
        if (r && !rightWas) RIGHT.add(now);
        leftWas = l;
        rightWas = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    private static void text(DrawContext ctx, MinecraftClient mc, String s, int x, int y) {
        if (Config.hudBackground) ctx.rect(x - 2, y - 1, x + mc.textRenderer.getStringWidth(s) + 2, y + 9, 0x90100820);
        ctx.drawTextWithShadow(mc.textRenderer, s, x, y, Config.COLORS[Config.textColor]);
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, String name, int x, int y) {
        if (name.equals("FPS")) {
            text(ctx, mc, "FPS: " + MinecraftClient.getCurrentFps(), x, y);
        } else if (name.equals("CPS")) {
            text(ctx, mc, "CPS: " + LEFT.size() + " | " + RIGHT.size(), x, y);
        } else if (name.equals("Coordinates")) {
            text(ctx, mc, "XYZ: " + (int) Math.floor(mc.player.x) + " " + (int) Math.floor(mc.player.y)
                    + " " + (int) Math.floor(mc.player.z), x, y);
        } else if (name.equals("Compass")) {
            String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            float yaw = ((mc.player.yaw % 360) + 360) % 360;
            text(ctx, mc, "Facing: " + dirs[Math.round(yaw / 45) % 8], x, y);
        } else if (name.equals("Keystrokes")) {
            key(ctx, mc, "W", x + 22, y, 20, mc.options.forwardKey);
            key(ctx, mc, "A", x, y + 22, 20, mc.options.leftKey);
            key(ctx, mc, "S", x + 22, y + 22, 20, mc.options.backKey);
            key(ctx, mc, "D", x + 44, y + 22, 20, mc.options.rightKey);
            key(ctx, mc, "LMB", x, y + 44, 31, mc.options.attackKey);
            key(ctx, mc, "RMB", x + 33, y + 44, 31, mc.options.useKey);
        } else if (name.equals("Armor Status")) {
            ItemStack[] armor = mc.player.getArmorStacks();
            int row = y;
            for (int i = 3; i >= 0; i--) {
                ItemStack stack = armor[i];
                if (stack != null) {
                    ctx.drawItem(stack, x, row);
                    if (stack.isDamageable()) text(ctx, mc, "" + (stack.getMaxDamage() - stack.getDamage()), x + 19, row + 4);
                }
                row += 17;
            }
        } else if (name.equals("Potion Effects")) {
            int row = y;
            for (StatusEffectInstance s : mc.player.getStatusEffectInstances()) {
                int sec = s.getDuration() / 20;
                String label = I18n.translate(s.getTranslationKey()) + (s.getAmplifier() > 0 ? " " + (s.getAmplifier() + 1) : "");
                text(ctx, mc, label + " " + sec / 60 + ":" + String.format("%02d", sec % 60), x, row);
                row += 10;
            }
        } else if (name.equals("Waypoints")) {
            int row = y;
            for (String raw : Config.WAYPOINTS) {
                String[] w = raw.split(";", 5);
                if (!w[0].equals("" + mc.player.dimension)) continue;
                double dx = Integer.parseInt(w[1]) - mc.player.x, dz = Integer.parseInt(w[3]) - mc.player.z;
                text(ctx, mc, w[4] + ": " + (int) Math.sqrt(dx * dx + dz * dz) + "m", x, row);
                row += 10;
            }
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int w, KeyBinding k) {
        ctx.rect(x, y, x + w, y + 20, k.isPressed() ? Config.accent() : 0x90100820);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, s, x + w / 2, y + 6, 0xFFFFFFFF);
    }
}
