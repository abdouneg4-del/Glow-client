package com.glow;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.util.Window;
import net.minecraft.item.ItemStack;

/** The few drawing calls Glow uses, on top of 1.8.9. */
public class DrawContext extends DrawableHelper {
    public void rect(int x1, int y1, int x2, int y2, int color) {
        DrawableHelper.fill(x1, y1, x2, y2, color);
    }

    public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        fillGradient(x1, y1, x2, y2, top, bottom);
    }

    public void drawTextWithShadow(TextRenderer font, String text, int x, int y, int color) {
        drawWithShadow(font, text, x, y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer font, String text, int x, int y, int color) {
        drawCenteredString(font, text, x, y, color);
    }

    public void drawItem(ItemStack stack, int x, int y) {
        DiffuseLighting.enable();
        MinecraftClient.getInstance().getItemRenderer().renderInGuiWithOverrides(stack, x, y);
        DiffuseLighting.disable();
    }

    public int getScaledWindowWidth() {
        return (int) new Window(MinecraftClient.getInstance()).getScaledWidth();
    }

    public int getScaledWindowHeight() {
        return (int) new Window(MinecraftClient.getInstance()).getScaledHeight();
    }
}
