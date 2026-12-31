package com.glow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class Hud {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftWas, rightWas;

    public static boolean mouse(int button) {
        return GLFW.glfwGetMouseButton(MinecraftClient.getInstance().getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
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

    /** Width and height of an element, used for dragging. */
    public static int[] size(String name) {
        return switch (name) {
            case "Keystrokes" -> new int[] {64, 66};
            case "Armor Status" -> new int[] {60, 68};
            case "Potion Effects" -> new int[] {110, 30};
            case "Coordinates" -> new int[] {100, 10};
            case "Waypoints" -> new int[] {110, 30};
            default -> new int[] {60, 10};
        };
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
        countClicks(mc);
        for (var e : Config.POS.entrySet()) {
            if (Config.on(e.getKey())) draw(ctx, mc, e.getKey(), e.getValue()[0], e.getValue()[1]);
        }
        if (Config.on("Crosshair") && mc.currentScreen == null) {
            int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
            ctx.fill(cx - 5, cy, cx - 1, cy + 1, Config.accent());
            ctx.fill(cx + 2, cy, cx + 6, cy + 1, Config.accent());
            ctx.fill(cx, cy - 5, cx + 1, cy - 1, Config.accent());
            ctx.fill(cx, cy + 2, cx + 1, cy + 6, Config.accent());
        }
    }

    private static void text(DrawContext ctx, MinecraftClient mc, String s, int x, int y) {
        if (Config.hudBackground) ctx.fill(x - 2, y - 1, x + mc.textRenderer.getWidth(s) + 2, y + 9, 0x90100820);
        ctx.drawTextWithShadow(mc.textRenderer, s, x, y, Config.COLORS[Config.textColor]);
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, String name, int x, int y) {
        switch (name) {
            case "FPS" -> text(ctx, mc, "FPS: " + mc.getCurrentFps(), x, y);
            case "CPS" -> text(ctx, mc, "CPS: " + LEFT.size() + " | " + RIGHT.size(), x, y);
            case "Coordinates" -> text(ctx, mc, "XYZ: " + mc.player.getBlockX() + " "
                    + mc.player.getBlockY() + " " + mc.player.getBlockZ(), x, y);
            case "Compass" -> {
                String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
                float yaw = ((mc.player.getYaw() % 360) + 360) % 360;
                text(ctx, mc, "Facing: " + dirs[Math.round(yaw / 45) % 8], x, y);
            }
            case "Keystrokes" -> {
                key(ctx, mc, "W", x + 22, y, 20, mc.options.forwardKey);
                key(ctx, mc, "A", x, y + 22, 20, mc.options.leftKey);
                key(ctx, mc, "S", x + 22, y + 22, 20, mc.options.backKey);
                key(ctx, mc, "D", x + 44, y + 22, 20, mc.options.rightKey);
                key(ctx, mc, "LMB", x, y + 44, 31, mc.options.attackKey);
                key(ctx, mc, "RMB", x + 33, y + 44, 31, mc.options.useKey);
            }
            case "Armor Status" -> {
                int row = y;
                for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack stack = mc.player.getEquippedStack(slot);
                    if (!stack.isEmpty()) {
                        ctx.drawItem(stack, x, row);
                        if (stack.isDamageable()) text(ctx, mc, "" + (stack.getMaxDamage() - stack.getDamage()), x + 19, row + 4);
                    }
                    row += 17;
                }
            }
            case "Potion Effects" -> {
                int row = y;
                for (StatusEffectInstance s : mc.player.getStatusEffects()) {
                    if (s.getDuration() < 0) continue;
                    int sec = s.getDuration() / 20;
                    String label = Text.translatable(s.getTranslationKey()).getString()
                            + (s.getAmplifier() > 0 ? " " + (s.getAmplifier() + 1) : "");
                    text(ctx, mc, label + " " + sec / 60 + ":" + String.format("%02d", sec % 60), x, row);
                    row += 10;
                }
            }
            case "Waypoints" -> {
                int row = y;
                String dim = mc.world.getRegistryKey().getValue().toString();
                for (String raw : Config.WAYPOINTS) {
                    String[] w = raw.split(";", 5);
                    if (!w[0].equals(dim)) continue;
                    double dx = Integer.parseInt(w[1]) - mc.player.getBlockX();
                    double dz = Integer.parseInt(w[3]) - mc.player.getBlockZ();
                    text(ctx, mc, w[4] + ": " + (int) Math.sqrt(dx * dx + dz * dz) + "m", x, row);
                    row += 10;
                }
            }
            default -> { }
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int w, KeyBinding k) {
        ctx.fill(x, y, x + w, y + 20, k.isPressed() ? Config.accent() : 0x90100820);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, s, x + w / 2, y + 6, 0xFFFFFFFF);
    }
}
