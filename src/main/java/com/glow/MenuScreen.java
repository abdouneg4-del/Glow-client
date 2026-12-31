package com.glow;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("Glow Client")); }

    private static Text label(String n) {
        return Text.literal(n + (Config.on(n) ? ": \u00a7aON" : ": \u00a7cOFF"));
    }

    @Override
    protected void init() {
        int y = height / 4;
        for (String n : Config.MODS.keySet()) {
            addDrawableChild(ButtonWidget.builder(label(n), b -> {
                Config.MODS.put(n, !Config.on(n));
                b.setMessage(label(n));
                Config.save();
            }).dimensions(width / 2 - 75, y, 150, 20).build());
            y += 24;
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 4 - 20, 0xFFFFD54A);
    }

    @Override
    public boolean shouldPause() { return false; }
}
