package com.glow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/**
 * Everything is drawn by hand and clicks are read in render(), so the same
 * code works on every supported Minecraft version.
 */
public class MenuScreen extends Screen {
    private static final int W = 400, H = 220, PANEL = 0xF0140C22, CARD = 0xFF1F1433, LINE = 0xFF3A2860;
    private static final String[] TABS = {"MODS", "SETTINGS", "WAYPOINTS"};
    private static final String[] CATEGORIES = {"All", "HUD", "Movement", "Combat", "Render", "Utility"};
    private int tab, page;
    private String category = "All", dragging;
    private int dragX, dragY;
    private boolean editing, wasDown = true, clicked;
    private TextFieldWidget field;
    private DrawContext ctx;
    private int mx, my;

    public MenuScreen() { super(Text.literal("Glow Client")); }

    @Override
    protected void init() {
        String old = field == null ? "" : field.getText();
        field = new TextFieldWidget(textRenderer, (width - W) / 2 + 92, (height - H) / 2 + 36, 140, 16, Text.literal("Search"));
        field.setText(old);
        field.setChangedListener(s -> page = 0);
        field.visible = !editing && tab != 1;
        addDrawableChild(field);
    }

    // Both signatures, so the vanilla background is off on old and new versions.
    public void renderBackground(DrawContext c) { }

    public void renderBackground(DrawContext c, int x, int y, float delta) { }

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean button(String label, int x, int y, int w, int h, boolean active) {
        boolean hover = over(x, y, w, h);
        ctx.fill(x, y, x + w, y + h, active || hover ? Config.accent() : LINE);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, active ? Config.accent() : CARD);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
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

        if (editing) {
            editHud(down);
        } else {
            menu();
        }
        super.render(context, mouseX, mouseY, delta);
    }

    private void editHud(boolean down) {
        ctx.fill(0, 0, width, height, 0x60000000);
        for (var e : Config.POS.entrySet()) {
            int[] p = e.getValue(), s = Hud.size(e.getKey());
            if (!Config.on(e.getKey())) continue;
            ctx.fill(p[0] - 1, p[1] - 1, p[0] + s[0] + 1, p[1] + s[1] + 1, 0x808B2CF5);
            ctx.drawTextWithShadow(textRenderer, e.getKey(), p[0] + 1, p[1] + 1, 0xFFFFFFFF);
            if (clicked && over(p[0], p[1], s[0], s[1])) {
                clicked = false;
                dragging = e.getKey();
                dragX = mx - p[0];
                dragY = my - p[1];
            }
        }
        if (dragging != null && down) {
            int[] p = Config.POS.get(dragging);
            p[0] = Math.max(0, Math.min(width - 10, mx - dragX));
            p[1] = Math.max(0, Math.min(height - 10, my - dragY));
        } else {
            dragging = null;
        }
        if (button("Done", width / 2 - 40, height / 2 - 10, 80, 20, true)) {
            editing = false;
            field.visible = tab != 1;
            Config.save();
        }
    }

    private void menu() {
        int x = (width - W) / 2, y = (height - H) / 2;
        if (Config.dim) ctx.fill(0, 0, width, height, 0x90080414);
        ctx.fill(x - 1, y - 1, x + W + 1, y + H + 1, LINE);
        ctx.fill(x, y, x + W, y + H, PANEL);
        ctx.fill(x, y + 30, x + W, y + 31, LINE);
        ctx.fill(x + 82, y + 31, x + 83, y + H, LINE);

        // crescent moon logo
        int[][] moon = {{4, 9}, {2, 7}, {1, 5}, {0, 4}, {0, 4}, {0, 4}, {0, 5}, {1, 7}, {2, 11}, {4, 9}};
        for (int i = 0; i < moon.length; i++)
            ctx.fill(x + 10 + moon[i][0], y + 10 + i, x + 10 + moon[i][1], y + 11 + i, Config.accent());
        ctx.drawTextWithShadow(textRenderer, "\u00a7d\u00a7lGlow \u00a7f\u00a7lClient", x + 27, y + 11, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            if (button(TABS[i], x + 116 + i * 80, y + 7, 74, 17, tab == i)) {
                tab = i;
                page = 0;
                field.setText("");
                field.visible = tab != 1;
            }
        }
        if (button("X", x + W - 24, y + 7, 17, 17, false)) {
            close();
            return;
        }

        if (tab == 0) {
            for (int i = 0; i < CATEGORIES.length; i++) {
                if (button(CATEGORIES[i], x + 5, y + 36 + i * 22, 72, 19, category.equals(CATEGORIES[i]))) {
                    category = CATEGORIES[i];
                    page = 0;
                }
            }
        }
        if (button("Edit HUD", x + 5, y + H - 24, 72, 19, false)) {
            editing = true;
            field.visible = false;
        }

        if (tab == 0) mods(x, y);
        else if (tab == 1) settings(x, y);
        else waypoints(x, y);
    }

    private static Item icon(String mod) {
        return switch (mod) {
            case "FPS" -> Items.CLOCK;
            case "CPS" -> Items.STONE_BUTTON;
            case "Coordinates" -> Items.FILLED_MAP;
            case "Keystrokes" -> Items.OAK_SIGN;
            case "Armor Status" -> Items.DIAMOND_CHESTPLATE;
            case "Potion Effects" -> Items.BREWING_STAND;
            case "Compass" -> Items.COMPASS;
            case "Waypoints" -> Items.LODESTONE;
            case "Zoom" -> Items.SPYGLASS;
            case "Fullbright" -> Items.GLOWSTONE;
            case "Crosshair" -> Items.TARGET;
            case "Toggle Sprint" -> Items.FEATHER;
            default -> Items.LEATHER_BOOTS;
        };
    }

    private void mods(int x, int y) {
        String query = field.getText().toLowerCase();
        List<String> list = new ArrayList<>();
        for (String n : Config.MODS.keySet()) {
            if ((category.equals("All") || Config.CATEGORY.get(n).equals(category)) && n.toLowerCase().contains(query)) list.add(n);
        }
        int pages = Math.max(1, (list.size() + 7) / 8);
        page = Math.min(page, pages - 1);
        for (int i = page * 8; i < Math.min(list.size(), page * 8 + 8); i++) {
            String n = list.get(i);
            int cx = x + 89 + (i % 4) * 77, cy = y + 58 + ((i % 8) / 4) * 79;
            ctx.fill(cx, cy, cx + 73, cy + 75, LINE);
            ctx.fill(cx + 1, cy + 1, cx + 72, cy + 74, CARD);
            ctx.drawItem(new ItemStack(icon(n)), cx + 28, cy + 12);
            ctx.drawCenteredTextWithShadow(textRenderer, n, cx + 36, cy + 38, 0xFFFFFFFF);
            boolean on = Config.on(n);
            ctx.fill(cx + 3, cy + 55, cx + 70, cy + 72, on ? Config.accent() : 0xFF8A1F45);
            ctx.drawCenteredTextWithShadow(textRenderer, on ? "ENABLED" : "DISABLED", cx + 36, cy + 60, 0xFFFFFFFF);
            if (clicked && over(cx, cy, 73, 75)) {
                clicked = false;
                Config.MODS.put(n, !on);
                Config.save();
            }
        }
        if (pages > 1) {
            if (button("<", x + W - 84, y + 36, 18, 16, false)) page = (page + pages - 1) % pages;
            ctx.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + pages, x + W - 46, y + 40, 0xFFFFFFFF);
            if (button(">", x + W - 26, y + 36, 18, 16, false)) page = (page + 1) % pages;
        }
    }

    private void row(String label, int x, int y) {
        ctx.fill(x + 90, y - 3, x + W - 8, y + 21, CARD);
        ctx.drawTextWithShadow(textRenderer, label, x + 98, y + 5, 0xFFFFFFFF);
    }

    private void settings(int x, int y) {
        row("Theme", x, y + 42);
        if (button(Config.THEMES[Config.theme], x + W - 90, y + 42, 76, 18, false)) {
            Config.theme = (Config.theme + 1) % Config.THEMES.length;
            Config.save();
        }
        row("Dim background", x, y + 70);
        if (button(Config.dim ? "ON" : "OFF", x + W - 90, y + 70, 76, 18, Config.dim)) {
            Config.dim = !Config.dim;
            Config.save();
        }
        row("Reset HUD positions", x, y + 98);
        if (button("Reset", x + W - 90, y + 98, 76, 18, false)) {
            String[] names = Config.POS.keySet().toArray(new String[0]);
            for (int i = 0; i < names.length; i++) {
                Config.POS.get(names[i])[0] = 4 + (i / 4) * 116;
                Config.POS.get(names[i])[1] = 4 + (i % 4) * 70;
            }
            Config.save();
        }
        ctx.drawTextWithShadow(textRenderer, "Change keys in Options > Controls", x + 98, y + 130, 0xFFB9A6E0);
    }

    private void waypoints(int x, int y) {
        ctx.drawTextWithShadow(textRenderer, "Type a name", x + 92, y + 56, 0xFFB9A6E0);
        if (button("+ Add here", x + W - 90, y + 35, 82, 18, true) && client.player != null) {
            String name = field.getText().isBlank() ? "Waypoint " + (Config.WAYPOINTS.size() + 1) : field.getText().trim();
            Config.WAYPOINTS.add(client.world.getRegistryKey().getValue() + ";" + client.player.getBlockX() + ";"
                    + client.player.getBlockY() + ";" + client.player.getBlockZ() + ";" + name);
            field.setText("");
            Config.save();
        }
        int pages = Math.max(1, (Config.WAYPOINTS.size() + 4) / 5);
        page = Math.min(page, pages - 1);
        for (int i = page * 5; i < Math.min(Config.WAYPOINTS.size(), page * 5 + 5); i++) {
            String[] w = Config.WAYPOINTS.get(i).split(";", 5);
            int ry = y + 71 + (i - page * 5) * 27;
            row(w[4] + "  " + w[1] + " " + w[2] + " " + w[3], x, ry);
            if (button("Delete", x + W - 62, ry, 48, 18, false)) {
                Config.WAYPOINTS.remove(i);
                Config.save();
                break;
            }
        }
        if (pages > 1 && button((page + 1) + "/" + pages + " >", x + 5, y + 36, 72, 19, false)) page = (page + 1) % pages;
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
