package com.glow;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class GlowTitleScreen extends Screen {
    private boolean wasDown = true, clicked;
    private DrawContext ctx;
    private int mx, my;

    public GlowTitleScreen() { super(Text.literal("Glow Client")); }

    // Both signatures, so the vanilla background is off on old and new versions.
    public void renderBackground(DrawContext c) { }

    public void renderBackground(DrawContext c, int x, int y, float delta) { }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    private boolean button(String label, int x, int y, int w) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 20;
        int accent = Config.accent() & 0xFFFFFF;
        if (hover) ctx.fill(x - 2, y - 2, x + w + 2, y + 22, accent | 0x50000000);
        ctx.fill(x + 1, y, x + w - 1, y + 20, hover ? 0xFFC184FF : 0xFF443066);
        ctx.fill(x, y + 1, x + w, y + 19, hover ? 0xFFC184FF : 0xFF443066);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 19, hover ? Config.accent() : 0xE61A102E);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 6, 0xFFFFFFFF);
        if (hover && clicked) {
            clicked = false;
            return true;
        }
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ctx = context;
        mx = mouseX;
        my = mouseY;
        boolean down = Hud.mouse(0);
        clicked = down && !wasDown;
        wasDown = down;

        ctx.fillGradient(0, 0, width, height, 0xFF07041A, 0xFF3B1470);
        for (int i = 0; i < 90; i++) {
            int sx = Math.floorMod(i * 7919, width), sy = Math.floorMod(i * 104729, Math.max(1, height - 40));
            boolean bright = (System.currentTimeMillis() / 600 + i) % 7 == 0;
            ctx.fill(sx, sy, sx + 1, sy + 1, bright ? 0xFFFFFFFF : 0x80C9A6FF);
        }

        int cx = width / 2, top = height / 4 - 26;
        // crescent moon
        for (int i = 0; i < 24; i++) {
            double dy = i - 11.5;
            int outer = (int) Math.round(Math.sqrt(Math.max(0, 144 - dy * dy)));
            double cut = 100 - (dy + 2) * (dy + 2);
            int right = cut > 0 ? Math.min(outer, (int) Math.round(5 - Math.sqrt(cut))) : outer;
            ctx.fill(cx - outer, top + i, cx + right, top + i + 1, 0xFFC184FF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "\u00a7d\u00a7lGLOW \u00a7f\u00a7lCLIENT", cx, top + 30, 0xFFFFFFFF);

        int y = top + 48;
        if (button("Singleplayer", cx - 90, y, 180)) client.setScreen(new SelectWorldScreen(this));
        if (button("Multiplayer", cx - 90, y + 25, 180)) client.setScreen(new MultiplayerScreen(this));
        if (button("Glow Mods", cx - 90, y + 50, 180)) client.setScreen(new MenuScreen());
        if (button("Options", cx - 90, y + 75, 87)) client.setScreen(new OptionsScreen(this, client.options));
        if (button("Quit", cx + 3, y + 75, 87)) client.scheduleStop();

        ctx.drawTextWithShadow(textRenderer, "Glow Client", 4, height - 11, 0xFF9C88C4);
        String mojang = "Copyright Mojang AB. Do not distribute!";
        ctx.drawTextWithShadow(textRenderer, mojang, width - textRenderer.getWidth(mojang) - 4, height - 11, 0xFF9C88C4);
        super.render(context, mouseX, mouseY, delta);
    }
}
